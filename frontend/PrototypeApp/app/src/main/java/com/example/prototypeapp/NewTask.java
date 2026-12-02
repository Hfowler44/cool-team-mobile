package com.example.prototypeapp;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.time.LocalDate;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link NewTask#newInstance} factory method to
 * create an instance of this fragment.
 */
public class NewTask extends Fragment {

    public NewTask() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @return A new instance of fragment NewTask.
     */
    // TODO: Rename and change types and number of parameters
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
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_new_task, container, false);
    }

    @Override
    public void onStart() {
        super.onStart();
        View view = getView();
        if (view == null) return;

        FloatingActionButton closeBtn = view.findViewById(R.id.floatingActionButton3);
        if (closeBtn != null) {
            closeBtn.setOnClickListener(v -> {
                if (getParentFragmentManager() != null) {
                    getParentFragmentManager().popBackStack();
                }
            });
        }

        EditText nameText = view.findViewById(R.id.nameText);
        EditText courseText = view.findViewById(R.id.courseText);
        EditText dueText = view.findViewById(R.id.dueText);

        SeekBar difficultyBar = view.findViewById(R.id.difficultyBar);
        SeekBar priorityBar = view.findViewById(R.id.priorityBar);

        Button saveButton = view.findViewById(R.id.saveButton);
        if (saveButton != null) {
            saveButton.setOnClickListener(v -> {
                if (nameText == null || courseText == null || dueText == null) return;

                String nameStr = nameText.getText().toString().trim();
                String courseStr = courseText.getText().toString().trim();
                String dueStr = dueText.getText().toString().trim();

                if (nameStr.isEmpty()) {
                    nameText.setError("Task name cannot be empty");
                    nameText.requestFocus();
                    return;
                }
                if (courseStr.isEmpty()) {
                    courseText.setError("Course cannot be empty");
                    courseText.requestFocus();
                    return;
                }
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

                Context context = getContext();
                if (context == null) return;

                PlannerDatabase.worker.execute(() -> {
                    try {
                        PlannerDatabase db = PlannerDatabase.get(context);
                        long courseId = -1;
                        for (PlannerDatabase.Course c : db.courses()) {
                            if (c.name.equalsIgnoreCase(courseStr)) {
                                courseId = c.id;
                                break;
                            }
                        }
                        if (courseId == -1) {
                            db.saveCourse(0, courseStr, 1);
                            for (PlannerDatabase.Course c : db.courses()) {
                                if (c.name.equalsIgnoreCase(courseStr)) {
                                    courseId = c.id;
                                    break;
                                }
                            }
                        }

                        if (courseId != -1) {
                            db.addTask(courseId, nameStr, dueDate, difficulty, priority);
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
