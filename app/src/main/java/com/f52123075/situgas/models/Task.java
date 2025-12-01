package com.f52123075.situgas.models;

import java.io.Serializable;

public class Task implements Serializable { // Serializable biar bisa dipass lewat Intent
    private String id;       // DULU int, SEKARANG String
    private String userId;   // DULU int, SEKARANG String
    private String title;
    private String description;
    private String deadline;
    private int status;

    // WAJIB ADA: Constructor Kosong untuk Firebase
    public Task() { }

    public Task(String title, String description, String deadline, int status, String userId) {
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.status = status;
        this.userId = userId;
    }

    // Getter Setter (Pastikan ID & UserID tipe String)
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    // Sisa getter setter lainnya sama...
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}