package com.example.prototypeapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {

    public interface OnTaskDetailsClickListener {
        void onTaskDetailsClick(Task task);
    }

    private final List<Task> taskList = new ArrayList<>();
    private OnTaskDetailsClickListener detailsClickListener;

    public void setOnTaskDetailsClickListener(OnTaskDetailsClickListener listener) {
        this.detailsClickListener = listener;
    }

    public void setTasks(List<Task> tasks) {
        this.taskList.clear();
        if (tasks != null) {
            this.taskList.addAll(tasks);
        }
        notifyDataSetChanged();
    }

    public void addTask(Task task) {
        if (task != null) {
            this.taskList.add(task);
            notifyItemInserted(taskList.size() - 1);
        }
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = taskList.get(position);
        holder.bind(task, position + 1, detailsClickListener);
    }

    @Override
    public int getItemCount() {
        return taskList.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        private final TextView taskIndex;
        private final TextView taskTitle;
        private final ProgressBar taskPriority;
        private final TextView taskDueDate;
        private final Button btnDetails;

        public TaskViewHolder(@NonNull View itemView) {
            super(itemView);
            taskIndex = itemView.findViewById(R.id.taskIndex);
            taskTitle = itemView.findViewById(R.id.taskTitle);
            taskPriority = itemView.findViewById(R.id.taskPriority);
            taskDueDate = itemView.findViewById(R.id.taskDueDate);
            btnDetails = itemView.findViewById(R.id.btnDetails);
        }

        public void bind(Task task, int index, OnTaskDetailsClickListener listener) {
            taskIndex.setText(String.valueOf(index));
            taskTitle.setText(task.getTitle());
            taskPriority.setProgress(task.getPriority());
            taskDueDate.setText(task.getDueDate() != null ? task.getDueDate() : "N/A");


            btnDetails.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTaskDetailsClick(task);
                }
            });
        }
    }
}
