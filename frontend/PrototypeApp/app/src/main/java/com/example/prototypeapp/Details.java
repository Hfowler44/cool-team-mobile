package com.example.prototypeapp;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class Details extends Fragment {

    private static final String ARG_TASK_ID = "arg_task_id";
    private static final String ARG_TASK_TITLE = "arg_task_title";
    private static final String ARG_TASK_DUE = "arg_task_due";
    private static final String ARG_TASK_PRIORITY = "arg_task_priority";

    private String taskId;
    private String taskTitle;
    private String taskDue;
    private boolean isEditingNotes = false;

    public Details() {
        // Required empty public constructor
    }

    public static Details newInstance(Task task) {
        Details fragment = new Details();
        Bundle args = new Bundle();
        if (task != null) {
            args.putString(ARG_TASK_ID, task.getId());
            args.putString(ARG_TASK_TITLE, task.getTitle());
            args.putString(ARG_TASK_DUE, task.getDueDate());
            args.putInt(ARG_TASK_PRIORITY, task.getPriority());
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            taskId = getArguments().getString(ARG_TASK_ID);
            taskTitle = getArguments().getString(ARG_TASK_TITLE);
            taskDue = getArguments().getString(ARG_TASK_DUE);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        View closeBtn = view.findViewById(R.id.floatingActionButton4);
        if (closeBtn != null) {
            closeBtn.setOnClickListener(v -> {
                if (getParentFragmentManager() != null) {
                    getParentFragmentManager().popBackStack();
                }
            });
        }
        // Find the edit button and notes details
        Button editButton = view.findViewById(R.id.EditButton);
        EditText notesDetails = view.findViewById(R.id.notesDetails);
        Button addReminderButton = view.findViewById(R.id.addReminderButton);

        // Enable/disable notes editing based on the edit button click
        if (notesDetails != null) {
            notesDetails.setEnabled(false);
        }

        // Handle the edit button click
        if (editButton != null && notesDetails != null) {
            editButton.setOnClickListener(v -> {
                if (taskId == null) {
                    Toast.makeText(getContext(), "Task not loaded from database", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Toggle between editing and saving notes
                if (!isEditingNotes) {
                    isEditingNotes = true;
                    notesDetails.setEnabled(true);
                    notesDetails.requestFocus();
                    editButton.setText("Save");
                } else {
                    isEditingNotes = false;
                    notesDetails.setEnabled(false);
                    editButton.setText("Edit");

                    String newNotes = notesDetails.getText().toString();
                    // Save the new notes to the database
                    PlannerDatabase.worker.execute(() -> {
                        try {
                            long idLong = Long.parseLong(taskId);
                            PlannerDatabase db = PlannerDatabase.get(getContext());
                            PlannerDatabase.TaskDetails details = db.getTask(idLong);
                            if (details != null) {
                                db.updateTask(idLong, details.courseId, details.title, details.dueDate,
                                        details.difficulty, details.priority, details.type, newNotes);
                                if (isAdded() && getActivity() != null) {
                                    getActivity().runOnUiThread(() ->
                                            Toast.makeText(getContext(), "Notes saved", Toast.LENGTH_SHORT).show()
                                    );
                                }
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    });
                }
            });
        }

        if (addReminderButton != null) {
            addReminderButton.setOnClickListener(v -> {
                if (taskId == null || getContext() == null) {
                    Toast.makeText(getContext(), "Task not loaded", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (getActivity() != null && !NotificationHelper.checkReminderPermissions(getActivity())) {
                    Toast.makeText(getContext(), "Please grant reminder & notification permissions", Toast.LENGTH_LONG).show();
                    return;
                }

                PlannerDatabase.worker.execute(() -> {
                    try {
                        long idLong = Long.parseLong(taskId);
                        PlannerDatabase db = PlannerDatabase.get(getContext());
                        PlannerDatabase.TaskDetails details = db.getTask(idLong);
                        String title = details != null ? details.title : "Task Reminder";

                        // Schedule a reminder 1 hour from now for testing / practical use
                        Instant reminderTime = Instant.now().plus(Duration.ofHours(1));

                        NotificationHelper.scheduleTaskReminder(getContext(), idLong, title, reminderTime);

                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "Reminder added for 1 hour from now", Toast.LENGTH_SHORT).show();
                                loadTaskDetails(view);
                            });
                        }
                    } catch (SecurityException se) {
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), "Exact alarm permission required: " + se.getMessage(), Toast.LENGTH_LONG).show()
                            );
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), "Failed to add reminder: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                            );
                        }
                    }
                });
            });
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        View view = getView();
        if (view != null) {
            loadTaskDetails(view);
        }
    }

    private void loadTaskDetails(View view) {
        if (view == null || getContext() == null) return;

        TextView taskName = view.findViewById(R.id.taskName);
        TextView dueDate = view.findViewById(R.id.dueDate);
        ImageView difficultyLevel = view.findViewById(R.id.difficultyLevel);
        ImageView priorityLevel = view.findViewById(R.id.priorityLevel);
        TextView reminderDetails = view.findViewById(R.id.reminderDetails);
        EditText notesDetails = view.findViewById(R.id.notesDetails);

        if (taskId != null) {
            try {
                long idLong = Long.parseLong(taskId);
                PlannerDatabase db = PlannerDatabase.get(getContext());
                PlannerDatabase.TaskDetails details = db.getTask(idLong);

                if (details != null) {
                    if (taskName != null) taskName.setText(details.title + " (" + details.courseName + ")");
                    if (dueDate != null) dueDate.setText("Due: " + details.dueDate.toString());
                    if (notesDetails != null && !isEditingNotes) notesDetails.setText(details.notes);

                    if (difficultyLevel != null) {
                        switch (details.difficulty) {
                            case 0:
                                difficultyLevel.setImageResource(R.mipmap.onebar);
                                break;
                            case 1:
                                difficultyLevel.setImageResource(R.mipmap.twobar);
                                break;
                            case 2:
                                difficultyLevel.setImageResource(R.mipmap.threebar);
                                break;
                        }
                    }

                    if (priorityLevel != null) {
                        switch (details.priority) {
                            case 0:
                                priorityLevel.setImageResource(R.mipmap.onebar_round);
                                break;
                            case 1:
                                priorityLevel.setImageResource(R.mipmap.twobar_round);
                                break;
                            case 2:
                                priorityLevel.setImageResource(R.mipmap.threebar_round);
                                break;
                        }
                    }

                    if (reminderDetails != null) {
                        List<PlannerDatabase.Reminder> reminders = db.remindersForTask(idLong);
                        if (!reminders.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            for (PlannerDatabase.Reminder r : reminders) {
                                sb.append("• ").append(r.at.toString()).append("\n");
                            }
                            reminderDetails.setText(sb.toString().trim());
                        } else {
                            reminderDetails.setText("No reminders found");
                        }
                    }
                    return;
                }
            } catch (NumberFormatException ignored) {
            }
        }

        if (taskName != null && taskTitle != null) {
            taskName.setText(taskTitle);
        }
        if (dueDate != null && taskDue != null) {
            dueDate.setText(taskDue);
        }
    }
}
