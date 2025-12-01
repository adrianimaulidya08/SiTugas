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

        this.currentUserId = sessionManager.getUserId();

        // Setup Referensi Database: tasks -> user_id
        if (currentUserId != null) {
            this.dbRef = FirebaseDatabase.getInstance("https://situgas-6ddee-default-rtdb.firebaseio.com/")
                    .getReference("tasks")
                    .child(currentUserId);
        }
    }

    public void getAllTasks(final TaskDataStatus callback) {
        if (currentUserId == null) {
            callback.onError("User tidak terautentikasi (Session Null)");
            return;
        }

        dbRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Task> taskList = new ArrayList<>();

                for (DataSnapshot keyNode : snapshot.getChildren()) {
                    Task task = keyNode.getValue(Task.class);
                    if (task != null) {

                        task.setId(keyNode.getKey());
                        taskList.add(task);
                    }
                }

                callback.onDataLoaded(taskList);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public void createTask(String title, String description, String deadline, int status, final TaskDataStatus callback) {
        if (currentUserId == null) {
            callback.onError("User tidak terautentikasi");
            return;
        }

        if (title.isEmpty() || deadline.isEmpty()) {
            callback.onError("Judul dan Deadline tidak boleh kosong");
            return;
        }

        String key = dbRef.push().getKey();

        Task newTask = new Task(title, description, deadline, status, currentUserId);
        newTask.setId(key);

        // Simpan ke Firebase
        if (key != null) {
            dbRef.child(key).setValue(newTask)
                    .addOnSuccessListener(aVoid -> {


                        callback.onDataInserted();
                    })
                    .addOnFailureListener(e -> callback.onError(e.getMessage()));
        } else {
            callback.onError("Gagal membuat Key Database");
        }
    }

    public void updateTask(String taskId, String title, String description, String deadline, int status, final TaskDataStatus callback) {
        if (taskId == null) {
            callback.onError("ID Tugas tidak valid");
            return;
        }

        Task updatedTask = new Task(title, description, deadline, status, currentUserId);
        updatedTask.setId(taskId);

        dbRef.child(taskId).setValue(updatedTask)
                .addOnSuccessListener(aVoid -> {

                    callback.onDataUpdated();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void updateTaskStatus(String taskId, int status, final TaskDataStatus callback) {
        if (taskId == null) return;

        dbRef.child(taskId).child("status").setValue(status)
                .addOnSuccessListener(aVoid -> callback.onDataUpdated())
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void deleteTask(String taskId, final TaskDataStatus callback) {
        if (taskId == null) return;

        dbRef.child(taskId).removeValue()
                .addOnSuccessListener(aVoid -> {

                    callback.onDataDeleted();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }
}