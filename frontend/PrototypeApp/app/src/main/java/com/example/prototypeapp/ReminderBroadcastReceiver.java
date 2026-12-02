package com.example.prototypeapp;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

// BroadcastReceiver triggered by AlarmManager when a scheduled task reminder is due.
// Constructs and displays a system notification to the user.

public class ReminderBroadcastReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;

        // Extracting info from intent
        String rawTitle = intent.getStringExtra(NotificationHelper.EXTRA_TITLE);
        String rawMessage = intent.getStringExtra(NotificationHelper.EXTRA_MESSAGE);
        int notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, 0);

        // Notification Text
        String title = (rawTitle != null && !rawTitle.isEmpty()) ? rawTitle : "Task Reminder";
        String message = (rawMessage != null && !rawMessage.isEmpty()) ? rawMessage : "You have a task scheduled now.";

        // Ensure notification channel exists
        NotificationHelper.createNotificationChannel(context);

        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, NotificationHelper.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setAutoCancel(true);

        // Check POST_NOTIFICATIONS permission
        if (ActivityCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            // Permission not granted; cannot post notification
            return;
        }

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(context);
        notificationManager.notify(notificationId, builder.build());
    }
}
