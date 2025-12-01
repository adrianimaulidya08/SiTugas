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
    private View loadingView; // Optional: Jika ada ProgressBar di layout

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        taskController = new TaskController(requireContext());

        initViews(view);
        setupRecyclerView();
        setupListeners();

        // Panggil ini sekali saja.
        // Karena pakai addValueEventListener, dia akan update otomatis jika ada perubahan data.
        loadTasks();

        return view;
    }

    private void initViews(View view) {
        recyclerView = view.findViewById(R.id.recyclerViewTasks);
        fabAdd = view.findViewById(R.id.fabAddTask);
        emptyView = view.findViewById(R.id.emptyView);
        // loadingView = view.findViewById(R.id.progressBar); // Aktifkan jika ada di XML
    }

    private void setupRecyclerView() {
        taskList = new ArrayList<>();
        // Pastikan TaskAdapter kamu sudah support List<Task> dengan ID String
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
        // Tampilkan loading jika ada
        if (loadingView != null) loadingView.setVisibility(View.VISIBLE);

        // Panggil Controller dengan Callback
        taskController.getAllTasks(new TaskController.TaskDataStatus() {
            @Override
            public void onDataLoaded(List<Task> tasks) {
                // Sembunyikan loading
                if (loadingView != null) loadingView.setVisibility(View.GONE);

                taskList.clear();
                taskList.addAll(tasks);
                taskAdapter.notifyDataSetChanged();

                // Cek apakah list kosong untuk menampilkan Empty State
                if (taskList.isEmpty()) {
                    emptyView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    emptyView.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onDataInserted() { } // Tidak dipakai di sini
            @Override
            public void onDataUpdated() { } // Tidak dipakai di sini
            @Override
            public void onDataDeleted() { } // Tidak dipakai di sini

            @Override
            public void onError(String message) {
                if (loadingView != null) loadingView.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onTaskClick(Task task) {
        // Buka detail/edit task
        Intent intent = new Intent(requireContext(), AddTaskActivity.class);
        // task.getId() sekarang mengembalikan String (Key Firebase)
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
                        case 0: // Edit
                            onTaskClick(task);
                            break;
                        case 1: // Ubah Status
                            showStatusDialog(task);
                            break;
                        case 2: // Hapus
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
                    // Panggil update status dengan callback
                    taskController.updateTaskStatus(task.getId(), which, new TaskController.TaskDataStatus() {
                        @Override
                        public void onDataUpdated() {
                            Toast.makeText(requireContext(), "Status diperbarui", Toast.LENGTH_SHORT).show();
                            // Tidak perlu loadTasks() karena listener realtime akan otomatis update UI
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

                    // Panggil delete dengan callback
                    taskController.deleteTask(task.getId(), new TaskController.TaskDataStatus() {
                        @Override
                        public void onDataDeleted() {
                            Toast.makeText(requireContext(), "Tugas dihapus", Toast.LENGTH_SHORT).show();
                            // UI otomatis update karena realtime listener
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

    // NOTE: onResume dihapus atau dikosongkan karena loadTasks()
    // sudah menggunakan listener yang selalu aktif.
}