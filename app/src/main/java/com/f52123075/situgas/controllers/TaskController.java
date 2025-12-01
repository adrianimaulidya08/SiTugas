package com.f52123075.situgas.controllers;

import android.content.Context;
import androidx.annotation.NonNull;

import com.f52123075.situgas.models.Task;
import com.f52123075.situgas.utils.NotificationHelper;
import com.f52123075.situgas.utils.SessionManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class TaskController {
    private DatabaseReference dbRef;
    private SessionManager sessionManager;
    private NotificationHelper notificationHelper;
    private String currentUserId;
    private Context context;

    // ==================================================================
    // INTERFACE CALLBACK
    // Karena Firebase butuh waktu loading, kita pakai ini untuk memberi tahu
    // View (HomeFragment/Activity) saat data sudah siap atau selesai diproses.
    // ==================================================================
    public interface TaskDataStatus {
        void onDataLoaded(List<Task> tasks);
        void onDataInserted();
        void onDataUpdated();
        void onDataDeleted();
        void onError(String message);
    }

    public TaskController(Context context) {
        this.context = context;
        this.sessionManager = new SessionManager(context);
        this.notificationHelper = new NotificationHelper(context);

        // Ambil User ID (Encoded Email) dari Session
        this.currentUserId = sessionManager.getUserId();

        // Setup Referensi Database: tasks -> user_id
        if (currentUserId != null) {
            this.dbRef = FirebaseDatabase.getInstance("https://situgas-6ddee-default-rtdb.firebaseio.com/")
                    .getReference("tasks")
                    .child(currentUserId);
        }
    }

    // ==================================================================
    // READ (AMBIL SEMUA DATA)
    // ==================================================================
    public void getAllTasks(final TaskDataStatus callback) {
        if (currentUserId == null) {
            callback.onError("User tidak terautentikasi (Session Null)");
            return;
        }

        // addValueEventListener akan terus mendengarkan perubahan (Realtime)
        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Task> taskList = new ArrayList<>();

                for (DataSnapshot keyNode : snapshot.getChildren()) {
                    Task task = keyNode.getValue(Task.class);
                    if (task != null) {
                        // Set ID dari Key Firebase (String)
                        task.setId(keyNode.getKey());
                        taskList.add(task);
                    }
                }
                // Kirim list data ke HomeFragment
                callback.onDataLoaded(taskList);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    // ==================================================================
    // CREATE (TAMBAH DATA)
    // ==================================================================
    public void createTask(String title, String description, String deadline, int status, final TaskDataStatus callback) {
        if (currentUserId == null) {
            callback.onError("User tidak terautentikasi");
            return;
        }

        // Validasi Input Sederhana
        if (title.isEmpty() || deadline.isEmpty()) {
            callback.onError("Judul dan Deadline tidak boleh kosong");
            return;
        }

        // Generate Key Unik dari Firebase
        String key = dbRef.push().getKey();

        // Buat Object Task (ID user & ID task tipe String)
        Task newTask = new Task(title, description, deadline, status, currentUserId);
        newTask.setId(key); // Set ID task

        // Simpan ke Firebase
        if (key != null) {
            dbRef.child(key).setValue(newTask)
                    .addOnSuccessListener(aVoid -> {
                        // Optional: Set Notifikasi Lokal (Perlu penyesuaian di NotificationHelper karena ID sekarang String)
                        // notificationHelper.scheduleTaskNotification(newTask);

                        callback.onDataInserted();
                    })
                    .addOnFailureListener(e -> callback.onError(e.getMessage()));
        } else {
            callback.onError("Gagal membuat Key Database");
        }
    }

    // ==================================================================
    // UPDATE (UBAH DATA)
    // ==================================================================
    public void updateTask(String taskId, String title, String description, String deadline, int status, final TaskDataStatus callback) {
        if (taskId == null) {
            callback.onError("ID Tugas tidak valid");
            return;
        }

        Task updatedTask = new Task(title, description, deadline, status, currentUserId);
        updatedTask.setId(taskId);

        dbRef.child(taskId).setValue(updatedTask)
                .addOnSuccessListener(aVoid -> {
                    // notificationHelper.scheduleTaskNotification(updatedTask); // Optional update notif
                    callback.onDataUpdated();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // ==================================================================
    // UPDATE STATUS SAJA (Untuk Checkbox/Dialog)
    // ==================================================================
    public void updateTaskStatus(String taskId, int status, final TaskDataStatus callback) {
        if (taskId == null) return;

        dbRef.child(taskId).child("status").setValue(status)
                .addOnSuccessListener(aVoid -> callback.onDataUpdated())
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    // ==================================================================
    // DELETE (HAPUS DATA)
    // ==================================================================
    public void deleteTask(String taskId, final TaskDataStatus callback) {
        if (taskId == null) return;

        dbRef.child(taskId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    // notificationHelper.cancelTaskNotification(taskId); // Hapus notif jika ada
                    callback.onDataDeleted();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }
}