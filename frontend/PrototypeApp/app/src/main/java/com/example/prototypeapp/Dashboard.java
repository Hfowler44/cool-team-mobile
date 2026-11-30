package com.example.prototypeapp;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class Dashboard extends Fragment {

    private RecyclerView recyclerViewTasks;
    private TaskAdapter taskAdapter;

    public Dashboard() {
        // Required empty public constructor
    }

    public static Dashboard newInstance() {
        return new Dashboard();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerViewTasks = view.findViewById(R.id.recyclerViewTasks);
        recyclerViewTasks.setLayoutManager(new LinearLayoutManager(getContext()));

        taskAdapter = new TaskAdapter();
        taskAdapter.setOnTaskDetailsClickListener(task -> {
            // TODO: Open Details page for task
            if (getContext() != null) {
                Toast.makeText(getContext(), "Selected task: " + task.getTitle(), Toast.LENGTH_SHORT).show();
            }
        });
        recyclerViewTasks.setAdapter(taskAdapter);

        loadUpcomingTasks();
    }

    private void loadUpcomingTasks() {
        List<Task> tasks = new ArrayList<>();

        // Random example tasks; remove for final product
        tasks.add(new Task("1", "Math Homework", 80, "Oct 26"));
        tasks.add(new Task("2", "Physics Lab Report", 45, "Oct 28"));

        // TODO: Database implementation
        Task databaseTask = fetchDatabaseTaskEntryStub();
        if (databaseTask != null) {
            tasks.add(databaseTask);
        }

        taskAdapter.setTasks(tasks);
    }

    private Task fetchDatabaseTaskEntryStub() {
        // TODO: Replace with real database call (e.g. database.getReference("tasks").get())
        return new Task("3", "Database Assignment Sync", 90, "Nov 01");
    }
}
