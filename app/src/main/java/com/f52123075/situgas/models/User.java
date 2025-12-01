package com.f52123075.situgas.models;

public class User {
    // UBAH DARI int MENJADI String
    private String id;

    private String username;
    private String email;
    private String password;
    private String photoPath;

    // Constructor Kosong (Wajib untuk Firebase)
    public User() {}

    public User(String username, String email, String password) {
        this.username = username;
        this.email = email;
        this.password = password;
    }

    // Getters and Setters

    // UBAH return type jadi String
    public String getId() {
        return id;
    }

    // UBAH parameter jadi String
    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }
}