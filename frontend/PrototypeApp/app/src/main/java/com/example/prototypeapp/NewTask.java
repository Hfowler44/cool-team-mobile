package com.example.prototypeapp;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.time.LocalDate;
import java.util.List;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link NewTask#newInstance} factory method to
 * create an instance of this fragment.
 */
public class NewTask extends Fragment {

    public NewTask() {
        // Required empty public constructor
    }

    public static NewTask newInstance() {
        NewTask fragment = new NewTask();
        return fragment;
    }

    public static NewTask newInstance(String param1, String param2) {
        NewTask fragment = new NewTask();
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_new_task, container, false);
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
        EditText notesText = view.findViewById(R.id.notesText);

        SeekBar difficultyBar = view.findViewById(R.id.difficultyBar);
        SeekBar priorityBar = view.findViewById(R.id.priorityBar);

        Context context = getContext();

        PlannerDatabase.worker.execute(() -> {
            PlannerDatabase db = PlannerDatabase.get(context);
            List<PlannerDatabase.Course> coursesList = db.courses();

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
                String notesStr = notesText != null ? notesText.getText().toString().trim() : "";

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

                int difficulty = difficultyBar.getProgress();
                int priority = priorityBar.getProgress();

                PlannerDatabase.worker.execute(() -> {
                    try {
                        PlannerDatabase db = PlannerDatabase.get(context);
                        db.addTask(courseId, nameStr, dueDate, difficulty, priority, PlannerDatabase.TaskType.GENERAL, notesStr);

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
