package com.f52123075.situgas.views;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.f52123075.situgas.R;
import com.f52123075.situgas.adapters.TaskAdapter;
import com.f52123075.situgas.controllers.TaskController;
import com.f52123075.situgas.models.Task;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment implements TaskAdapter.OnTaskClickListener {
    private RecyclerView recyclerView;
    private TaskAdapter taskAdapter;
    private FloatingActionButton fabAdd;
    private TaskController taskController;
    private List<Task> taskList;
    private View emptyView;
    private View loadingView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        taskController = new TaskController(requireContext());

        initViews(view);
        setupRecyclerView();
        setupListeners();


        loadTasks();

        return view;
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewTasks);
        fabAdd = view.findViewById(R.id.fabAddTask);
        emptyView = view.findViewById(R.id.emptyView);

    }

    private void setupRecyclerView() {
        taskList = new ArrayList<>();

        taskAdapter = new TaskAdapter(taskList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(taskAdapter);
    }

    private void setupListeners() {
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddTaskActivity.class);
            startActivity(intent);
        });
    }

    private void loadTasks() {

        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);

        taskController.getAllTasks(new TaskController.TaskDataStatus() {
            @Override
            public void onDataLoaded(List<Task> tasks) {

                if (loadingView != null) loadingView.setVisibility(View.GONE);

                taskList.clear();
                taskList.addAll(tasks);
                taskAdapter.notifyDataSetChanged();


                if (taskList.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    emptyView.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onDataInserted() { }
            @Override
            public void onDataUpdated() { }
            @Override
            public void onDataDeleted() { }

            @Override
            public void onError(String message) {
                if (loadingView != null) loadingView.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onTaskClick(Task task) {

        Intent intent = new Intent(requireContext(), AddTaskActivity.class);

        intent.putExtra("TASK_ID", task.getId());
        intent.putExtra("MODE", "EDIT");
        startActivity(intent);
    }

    @Override
    public void onTaskLongClick(Task task) {
        showTaskOptionsDialog(task);
    }

    private void showTaskOptionsDialog(Task task) {
        String[] options = {"Edit", "Ubah Status", "Hapus"};

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle(task.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            onTaskClick(task);
                            break;
                        case 1:
                            showStatusDialog(task);
                            break;
                        case 2:
                            showDeleteConfirmation(task);
                            break;
                    }
                })
                .show();
    }

    private void showStatusDialog(Task task) {
        String[] statuses = {"Pending", "In Progress", "Completed"};
        int currentStatus = task.getStatus();

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Ubah Status")
                .setSingleChoiceItems(statuses, currentStatus, (dialog, which) -> {

                    taskController.updateTaskStatus(task.getId(), which, new TaskController.TaskDataStatus() {
                        @Override
                        public void onDataUpdated() {
                            Toast.makeText(requireContext(), "Status diperbarui", Toast.LENGTH_SHORT).show();

                        }

                        @Override
                        public void onDataLoaded(List<Task> tasks) {}
                        @Override
                        public void onDataInserted() {}
                        @Override
                        public void onDataDeleted() {}
                        @Override
                        public void onError(String message) {
                            Toast.makeText(requireContext(), "Gagal: " + message, Toast.LENGTH_SHORT).show();
                        }
                    });

                    dialog.dismiss();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showDeleteConfirmation(Task task) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Hapus Tugas")
                .setMessage("Apakah Anda yakin ingin menghapus tugas \"" + task.getTitle() + "\"?")
                .setPositiveButton("Hapus", (dialog, which) -> {


                    taskController.deleteTask(task.getId(), new TaskController.TaskDataStatus() {
                        @Override
                        public void onDataDeleted() {
                            Toast.makeText(requireContext(), "Tugas dihapus", Toast.LENGTH_SHORT).show();

                        }

                        @Override
                        public void onDataLoaded(List<Task> tasks) {}
                        @Override
                        public void onDataInserted() {}
                        @Override
                        public void onDataUpdated() {}
                        @Override
                        public void onError(String message) {
                            Toast.makeText(requireContext(), "Gagal menghapus: " + message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}