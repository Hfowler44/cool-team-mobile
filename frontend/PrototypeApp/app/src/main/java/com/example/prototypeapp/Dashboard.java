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
import android.widget.Button;

import java.time.LocalDate;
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
        if (recyclerViewTasks != null && getContext() != null) {
            recyclerViewTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        }

        taskAdapter = new TaskAdapter();
        taskAdapter.setOnTaskDetailsClickListener(task -> {
            Details detailsFragment = Details.newInstance(task);
            if (getActivity() != null) {
                getActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.frameLayout, detailsFragment)
                        .addToBackStack(null)
                        .commitAllowingStateLoss();
            }
        });
        if (recyclerViewTasks != null) {
            recyclerViewTasks.setAdapter(taskAdapter);
        }

        loadUpcomingTasks();

        Button addTaskButton = view.findViewById(R.id.newTaskButton);
        if (addTaskButton != null) {
            addTaskButton.setOnClickListener(v -> {
                if (getActivity() != null) {
                    getActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.frameLayout, NewTask.newInstance())
                            .addToBackStack(null)
                            .commitAllowingStateLoss();
                }
            });
        }
    }

    private void loadUpcomingTasks() {
        if (getContext() == null) return;

        PlannerDatabase.worker.execute(() -> {
            PlannerDatabase db = PlannerDatabase.get(getContext());
            List<Task> tasks = db.upcomingTasks(LocalDate.now());

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (taskAdapter != null) {
                        taskAdapter.setTasks(tasks);
                    }
                });
            }
        });
    }
}
