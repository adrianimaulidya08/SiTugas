package com.f52123075.situgas.models;

import java.io.Serializable;

public class Task implements Serializable {
    private String id;
    private String userId;
    private String title;
    private String description;
    private String deadline;
    private int status;

    public Task() { }

    public Task(String title, String description, String deadline, int status, String userId) {
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.status = status;
        this.userId = userId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
}