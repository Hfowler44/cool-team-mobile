package com.example.prototypeapp;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;

import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.time.LocalDate;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link EditTask#newInstance} factory method to
 * create an instance of this fragment.
 */
public class EditTask extends Fragment {

    private static final String ARG_TASK_ID = "arg_task_id";
    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_COURSE = "arg_course";
    private static final String ARG_DUE = "arg_due";
    private static final String ARG_DIFFICULTY = "arg_difficulty";
    private static final String ARG_PRIORITY = "arg_priority";

    private String taskId;
    private String title;
    private String course;
    private String due;
    private int difficulty;
    private int priority;

    public EditTask() {
        // Required empty public constructor
    }

    public static EditTask newInstance(String taskId, String title, String course, String due, int difficulty, int priority) {
        EditTask fragment = new EditTask();
        Bundle args = new Bundle();
        args.putString(ARG_TASK_ID, taskId);
        args.putString(ARG_TITLE, title);
        args.putString(ARG_COURSE, course);
        args.putString(ARG_DUE, due);
        args.putInt(ARG_DIFFICULTY, difficulty);
        args.putInt(ARG_PRIORITY, priority);
        fragment.setArguments(args);
        return fragment;
    }

    public static EditTask newInstance() {
        return new EditTask();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            taskId = getArguments().getString(ARG_TASK_ID);
            title = getArguments().getString(ARG_TITLE);
            course = getArguments().getString(ARG_COURSE);
            due = getArguments().getString(ARG_DUE);
            difficulty = getArguments().getInt(ARG_DIFFICULTY);
            priority = getArguments().getInt(ARG_PRIORITY);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_edit_task, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        View view = getView();
        if (view == null || getContext() == null) return;

        FloatingActionButton closeBtn = view.findViewById(R.id.floatingActionButton3);
        if (closeBtn != null) {
            closeBtn.setOnClickListener(v -> {
                if (getParentFragmentManager() != null) {
                    getParentFragmentManager().popBackStack();
                }
            });
        }

        EditText nameText = view.findViewById(R.id.nameText);
        Spinner courseSpinner = view.findViewById(R.id.courseSpinner);
        EditText dueText = view.findViewById(R.id.dueText);
        SeekBar difficultyBar = view.findViewById(R.id.difficultyBar);
        SeekBar priorityBar = view.findViewById(R.id.priorityBar);
        EditText notesText = view.findViewById(R.id.notesText);

        if (title != null && nameText != null) nameText.setText(title);
        if (due != null && dueText != null) dueText.setText(due);
        if (difficultyBar != null) difficultyBar.setProgress(difficulty);
        if (priorityBar != null) priorityBar.setProgress(priority);

        Context context = getContext();

        PlannerDatabase.worker.execute(() -> {
            PlannerDatabase db = PlannerDatabase.get(context);
            List<PlannerDatabase.Course> coursesList = db.courses();
            PlannerDatabase.TaskDetails details = taskId != null ? db.getTask(Long.parseLong(taskId)) : null;

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (courseSpinner != null) {
                        ArrayAdapter<PlannerDatabase.Course> adapter = new ArrayAdapter<>(
                                requireContext(),
                                android.R.layout.simple_spinner_item,
                                coursesList
                        );
                        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                        courseSpinner.setAdapter(adapter);

                        if (details != null) {
                            if (course == null) course = details.courseName;
                            if (title == null) title = details.title;
                            if (due == null) due = details.dueDate.toString();
                            if (notesText != null && details.notes != null) {
                                notesText.setText(details.notes);
                            }
                        }

                        if (course != null) {
                            for (int i = 0; i < coursesList.size(); i++) {
                                if (coursesList.get(i).name.equalsIgnoreCase(course)) {
                                    courseSpinner.setSelection(i);
                                    break;
                                }
                            }
                        }
                    }
                });
            }
        });

        Button saveButton = view.findViewById(R.id.saveButton);
        if (saveButton != null) {
            saveButton.setOnClickListener(v -> {
                if (nameText == null || courseSpinner == null || dueText == null) return;

                String nameStr = nameText.getText().toString().trim();
                String dueStr = dueText.getText().toString().trim();

                if (nameStr.isEmpty()) {
                    nameText.setError("Task name cannot be empty");
                    nameText.requestFocus();
                    return;
                }

                PlannerDatabase.Course selectedCourse = (PlannerDatabase.Course) courseSpinner.getSelectedItem();
                if (selectedCourse == null) {
                    return;
                }
                long courseId = selectedCourse.id;

                if (dueStr.isEmpty()) {
                    dueText.setError("Due date cannot be empty");
                    dueText.requestFocus();
                    return;
                }

                LocalDate dueDate;
                try {
                    dueDate = LocalDate.parse(dueStr);
                } catch (Exception e) {
                    dueText.setError("Invalid date format (use YYYY-MM-DD)");
                    dueText.requestFocus();
                    return;
                }

                int diffVal = difficultyBar.getProgress();
                int priVal = priorityBar.getProgress();
                String notesStr = notesText != null ? notesText.getText().toString() : "";

                PlannerDatabase.worker.execute(() -> {
                    try {
                        PlannerDatabase db = PlannerDatabase.get(context);
                        if (taskId != null) {
                            long idLong = Long.parseLong(taskId);
                            PlannerDatabase.TaskDetails details = db.getTask(idLong);
                            PlannerDatabase.TaskType type = details != null ? details.type : PlannerDatabase.TaskType.GENERAL;

                            db.updateTask(idLong, courseId, nameStr, dueDate, diffVal, priVal, type, notesStr);
                        }

                        if (isAdded() && getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                if (getParentFragmentManager() != null) {
                                    getParentFragmentManager().popBackStack();
                                }
                            });
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            });
        }
    }
}
