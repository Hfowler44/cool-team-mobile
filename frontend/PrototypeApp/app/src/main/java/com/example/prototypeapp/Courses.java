package com.example.prototypeapp;

import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import java.util.List;

public class Courses extends Fragment {
    private static final String[] PRIORITIES = {"Low", "Medium", "High"};

    private EditText nameInput;
    private Spinner priorityInput;
    private Button saveButton;
    private Button cancelButton;
    private LinearLayout courseList;
    private TextView listHeading;
    private CourseState model;
    private long editingId;

    public Courses() {
        super(R.layout.fragment_courses);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);

        nameInput = view.findViewById(R.id.courseName);
        priorityInput = view.findViewById(R.id.coursePriority);
        saveButton = view.findViewById(R.id.saveCourse);
        cancelButton = view.findViewById(R.id.cancelCourseEdit);
        courseList = view.findViewById(R.id.courseList);
        listHeading = view.findViewById(R.id.courseListHeading);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, PRIORITIES);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        priorityInput.setAdapter(adapter);
        priorityInput.setSelection(1);

        editingId = state == null ? 0 : state.getLong("editingId");
        updateButtons();

        PlannerDatabase db = PlannerDatabase.get(requireContext());
        model = new ViewModelProvider(this).get(CourseState.class);

        cancelButton.setOnClickListener(v -> clearForm());
        saveButton.setOnClickListener(v -> {
            String name = nameInput.getText().toString().trim();

            if (name.isEmpty()) {
                nameInput.setError("Enter a course name.");
                nameInput.requestFocus();
                return;
            }

            nameInput.setError(null);
            model.save(db, editingId, name, priorityInput.getSelectedItemPosition());
        });

        model.courses.observe(getViewLifecycleOwner(), this::showCourses);
        model.saveStatus.observe(getViewLifecycleOwner(), status -> {
            boolean enabled = status != CourseState.Status.SAVING;
            saveButton.setEnabled(enabled);
            cancelButton.setEnabled(enabled);
            nameInput.setEnabled(enabled);
            priorityInput.setEnabled(enabled);

            if (status == CourseState.Status.SAVED) {
                clearForm();
                Toast.makeText(requireContext(), "Course saved.", Toast.LENGTH_SHORT).show();
                model.saveStatus.setValue(CourseState.Status.READY);
            } else if (status == CourseState.Status.DUPLICATE) {
                nameInput.setError("A course with this name already exists.");
                nameInput.requestFocus();
            } else if (status == CourseState.Status.ERROR) {
                nameInput.setError("Could not save the course. Try again.");
            }
        });

        model.load(db);
    }

    private void showCourses(@Nullable List<PlannerDatabase.Course> courses) {
        courseList.removeAllViews();

        if (courses == null) {
            listHeading.setText("Could not load courses.");
            return;
        }

        if (courses.isEmpty()) {
            listHeading.setText("No saved courses yet.");
            return;
        }

        listHeading.setText("Saved courses · Tap to edit");

        for (PlannerDatabase.Course course : courses) {
            Button row = new Button(requireContext());
            row.setAllCaps(false);
            row.setText(course.name + " · " + PRIORITIES[course.priority] + " priority");

            row.setOnClickListener(v -> {
                if (model.saveStatus.getValue() == CourseState.Status.SAVING) return;

                editingId = course.id;
                nameInput.setError(null);
                nameInput.setText(course.name);
                priorityInput.setSelection(course.priority);
                updateButtons();
                ((ScrollView) requireView()).smoothScrollTo(0, 0);
            });

            courseList.addView(row);
        }
    }

    private void clearForm() {
        editingId = 0;
        nameInput.setText("");
        nameInput.setError(null);
        priorityInput.setSelection(1);
        updateButtons();
    }

    private void updateButtons() {
        boolean editing = editingId != 0;
        saveButton.setText(editing ? "Save Changes" : "Add Course");
        cancelButton.setVisibility(editing ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong("editingId", editingId);
    }

    public static class CourseState extends ViewModel {
        enum Status { READY, SAVING, SAVED, DUPLICATE, ERROR }

        final MutableLiveData<List<PlannerDatabase.Course>> courses = new MutableLiveData<>();
        final MutableLiveData<Status> saveStatus = new MutableLiveData<>(Status.READY);

        void load(PlannerDatabase db) {
            PlannerDatabase.worker.execute(() -> {
                try {
                    courses.postValue(db.courses());
                } catch (SQLiteException error) {
                    courses.postValue(null);
                }
            });
        }

        void save(PlannerDatabase db, long id, String name, int priority) {
            if (saveStatus.getValue() == Status.SAVING) return;

            saveStatus.setValue(Status.SAVING);
            PlannerDatabase.worker.execute(() -> {
                try {
                    db.saveCourse(id, name, priority);
                    saveStatus.postValue(Status.SAVED);
                    load(db);
                } catch (SQLiteConstraintException duplicate) {
                    saveStatus.postValue(Status.DUPLICATE);
                } catch (SQLiteException error) {
                    saveStatus.postValue(Status.ERROR);
                }
            });
        }
    }
}