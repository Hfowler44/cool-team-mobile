package com.example.prototypeapp;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import java.time.Instant;

// Helper class for initializing notification channels and scheduling system alarms.
public class NotificationHelper {

    // Setting up notification channel constants
    public static final String CHANNEL_ID = "task_reminders_channel";
    public static final String CHANNEL_NAME = "Task Reminders";
    public static final String CHANNEL_DESC = "Notifications for scheduled tasks and reminders";

    public static final String EXTRA_TITLE = "extra_reminder_title";
    public static final String EXTRA_MESSAGE = "extra_reminder_message";
    public static final String EXTRA_NOTIFICATION_ID = "extra_notification_id";


    // Initializing notification channel
    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    // --- Permissions Methods ---
    // If we attempt to set an alarm without clearance from the user it could throw an exception
    // Helper method to ensure alarms are permitted
    public static boolean canScheduleExactAlarms(Context context) {
        AlarmManager alarmManager =
                context.getSystemService(AlarmManager.class);

        return alarmManager != null
                && alarmManager.canScheduleExactAlarms();
    }

    // Check whether notifications are permitted
    public static boolean canPostNotifications(Context context) {
        return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    // Request permission to display notifications
    public static void requestNotificationPermission(Activity activity) {
        if (!canPostNotifications(activity)) {
            activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    // Request permission to schedule exact alarms
    public static void requestExactAlarmPermission(Activity activity) {
        if (!canScheduleExactAlarms(activity)) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            intent.setData(Uri.parse("package:" + activity.getPackageName()));
            activity.startActivity(intent);
        }
    }

    // Check and request the permissions needed for reminders (FOR TESTING PURPOSES)
    public static boolean checkReminderPermissions(Activity activity) {

        if (!canPostNotifications(activity)) {
            requestNotificationPermission(activity);
            return false;
        }

        if (!canScheduleExactAlarms(activity)) {
            requestExactAlarmPermission(activity);
            return false;
        }

        return true;
    }

    /**
     * Schedules an exact system notification alarm using AlarmManager.
     * Parameters:
     * context          Application context
     * title            Reminder title
     * message          Reminder body text
     * triggerAtMillis  Epoch timestamp in milliseconds when the alarm should trigger
     * notificationId   Unique notification ID
     */
    public static void scheduleNotification(Context context, String title, String message, long triggerAtMillis, int notificationId) {
        createNotificationChannel(context);

        // Create an alarm manager
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        // Creating intent for the broadcast receiver
        Intent intent = new Intent(context, ReminderBroadcastReceiver.class);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_MESSAGE, message);
        intent.putExtra(EXTRA_NOTIFICATION_ID, notificationId);

        // Pending intent allows for alarm to trigger even when app is off
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT
                        | PendingIntent.FLAG_IMMUTABLE
        );

        // Set the alarm
        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
        );
    }

    // Method for storing task reminder and scheduling notification
    public static long scheduleTaskReminder(
            Context context,
            long taskId,
            String title,
            Instant reminderTime) {

        // Exception checks
        if (!reminderTime.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Reminder must be scheduled in the future");
        }

        if (!canScheduleExactAlarms(context)) {
            throw new SecurityException(
                    "Exact alarm permission not granted"
            );
        }

        // Accessing database to add reminder
        PlannerDatabase database = PlannerDatabase.get(context);
        long reminderId = database.addReminder(taskId, reminderTime);

        try {
            scheduleNotification(
                    context,
                    title,
                    "You have a task coming up.",
                    reminderTime.toEpochMilli(),
                    Math.toIntExact(reminderId)
            );
        } catch (RuntimeException e) {
            database.removeReminder(reminderId);
            throw e;
        }

        return reminderId;
    }

    // Cancel a scheduled reminder and remove it from the database
    public static boolean cancelTaskReminder(Context context, long reminderId) {

        AlarmManager alarmManager =
                context.getSystemService(AlarmManager.class);

        if (alarmManager == null) {
            throw new IllegalStateException("AlarmManager unavailable");
        }

        Intent intent = new Intent(context, ReminderBroadcastReceiver.class);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                Math.toIntExact(reminderId),
                intent,
                PendingIntent.FLAG_NO_CREATE
                        | PendingIntent.FLAG_IMMUTABLE
        );

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }

        PlannerDatabase database = PlannerDatabase.get(context);

        return database.removeReminder(reminderId);
    }

}
