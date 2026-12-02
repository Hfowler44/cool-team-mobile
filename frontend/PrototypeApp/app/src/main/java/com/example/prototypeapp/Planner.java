package com.example.prototypeapp;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

public class Planner extends Fragment {

    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    private String mParam1;
    private String mParam2;

    // Locally stored date tracking the Sunday of the currently viewed week
    private LocalDate selectedWeekSunday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));

    private TextView dateText;
    private FloatingActionButton prevWeekButton;
    private FloatingActionButton nextWeekButton;

    private TextView[] dayLabelTextViews;
    private TextView[] dayTaskTextViews;

    public Planner() {
        // Required empty public constructor
    }

    public static Planner newInstance(String param1, String param2) {
        Planner fragment = new Planner();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_planner, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Find header UI elements
        dateText = view.findViewById(R.id.PlannerDateText);
        prevWeekButton = view.findViewById(R.id.floatingActionButton);
        nextWeekButton = view.findViewById(R.id.floatingActionButton2);

        // Weekday label TextViews (Sunday to Saturday)
        dayLabelTextViews = new TextView[]{
                view.findViewById(R.id.textView5),  // Sunday (S)
                view.findViewById(R.id.textView6),  // Monday (M)
                view.findViewById(R.id.textView7),  // Tuesday (T)
                view.findViewById(R.id.textView11), // Wednesday (W)
                view.findViewById(R.id.textView14), // Thursday (T)
                view.findViewById(R.id.textView13), // Friday (F)
                view.findViewById(R.id.textView12)  // Saturday (S)
        };

        // Task display TextViews (Sunday to Saturday)
        dayTaskTextViews = new TextView[]{
                view.findViewById(R.id.textView15), // Sunday Task
                view.findViewById(R.id.textView16), // Monday Task
                view.findViewById(R.id.textView17), // Tuesday Task
                view.findViewById(R.id.textView18), // Wednesday Task
                view.findViewById(R.id.textView19), // Thursday Task
                view.findViewById(R.id.textView20), // Friday Task
                view.findViewById(R.id.textView21)  // Saturday Task
        };

        // Left arrow click listener (Previous Week)
        prevWeekButton.setOnClickListener(v -> {
            selectedWeekSunday = selectedWeekSunday.minusWeeks(1);
            updateWeekUI();
        });

        // Right arrow click listener (Next Week)
        nextWeekButton.setOnClickListener(v -> {
            selectedWeekSunday = selectedWeekSunday.plusWeeks(1);
            updateWeekUI();
        });

        // Initial UI render
        updateWeekUI();
    }

    @Override
    public void onStart() {
        super.onStart();
        updateWeekUI();
    }

    // Retrieve tasks for the currently selected week
    private void loadWeekTasks() {

        LocalDate firstDay = selectedWeekSunday;
        LocalDate lastDay = firstDay.plusDays(6);

        // Get current view
        View currentView = getView();
        if (currentView == null) return;

        // Database query
        PlannerDatabase database =
                PlannerDatabase.get(requireContext());

        // Run database query on background thread
        PlannerDatabase.worker.execute(() -> {

            List<PlannerDatabase.TaskDetails> tasks =
                    database.tasksDueBetween(firstDay, lastDay);

            // Update text views on UI thread
            currentView.post(() -> {
                // Ensure view hasn't changed
                if (getView() != currentView) return;
                // Ensure week hasn't changed
                if (!selectedWeekSunday.equals(firstDay)) return;
                displayWeekTasks(tasks, firstDay);
            });
        });
    }

    // Display retrieved tasks on their corresponding days
    private void displayWeekTasks(
            List<PlannerDatabase.TaskDetails> tasks, LocalDate firstDay) {

        // loop through each day of the week
        for (int i = 0; i < 7; i++) {
            LocalDate currentDay = firstDay.plusDays(i);
            StringBuilder sb = new StringBuilder();

            // check for tasks on the current day
            for (PlannerDatabase.TaskDetails task : tasks) {
                if (task.dueDate.equals(currentDay)) {
                    if (sb.length() > 0) {
                        sb.append(", ");
                    }
                    sb.append(task.title);
                }
            }

            if (sb.length() == 0) {
                dayTaskTextViews[i].setText("No task to report");
                dayTaskTextViews[i].setTextColor(Color.GRAY);
            } else {
                dayTaskTextViews[i].setText(sb.toString());
                dayTaskTextViews[i].setTextColor(Color.BLACK);
            }
        }
    }

    // Formats and updates the date header text, highlights today's weekday,
    // and populates task data for the current week.
    private void updateWeekUI() {
        if (dateText == null) return;

        LocalDate saturday = selectedWeekSunday.plusDays(6);
        LocalDate today = LocalDate.now();

        // 1. Update Header Text
        String startMonthStr = selectedWeekSunday.getMonth().toString().substring(0, 3);
        String endMonthStr = saturday.getMonth().toString().substring(0, 3);

        String headerText;
        if (startMonthStr.equals(endMonthStr)) {
            // Same month: e.g. "NOV 24 - 30"
            headerText = startMonthStr + " " + selectedWeekSunday.getDayOfMonth() + " - " + saturday.getDayOfMonth();
        } else {
            // Crosses months: e.g. "NOV 29 - DEC 5"
            headerText = startMonthStr + " " + selectedWeekSunday.getDayOfMonth() + " - " + endMonthStr + " " + saturday.getDayOfMonth();
        }

        dateText.setText(headerText);

        // 2. Highlight today
        for (int i = 0; i < 7; i++) {
            LocalDate currentDay = selectedWeekSunday.plusDays(i);
            if (dayLabelTextViews != null && i < dayLabelTextViews.length && dayLabelTextViews[i] != null) {
                if (currentDay.equals(today)) {
                    dayLabelTextViews[i].setTypeface(null, Typeface.BOLD);
                    dayLabelTextViews[i].setTextColor(Color.parseColor("#AB47BB")); // Highlight color
                } else {
                    dayLabelTextViews[i].setTypeface(null, Typeface.NORMAL);
                    dayLabelTextViews[i].setTextColor(Color.BLACK);
                }
            }

            // Clear previous week tasks
            dayTaskTextViews[i].setText("No task to report");
            dayTaskTextViews[i].setTextColor(Color.GRAY);
        }
        // 3. Load tasks for current week
        loadWeekTasks();
    }
}
