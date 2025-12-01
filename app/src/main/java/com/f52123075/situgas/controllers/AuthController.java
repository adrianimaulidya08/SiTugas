package com.f52123075.situgas.controllers;

import android.content.Context;
import androidx.annotation.NonNull;

import com.f52123075.situgas.models.User;
import com.f52123075.situgas.utils.SessionManager;
import com.f52123075.situgas.utils.ValidationHelper;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AuthController {
    private DatabaseReference usersRef;
    private SessionManager sessionManager;
    private Context context;

    // Interface Callback untuk komunikasi dengan Activity
    public interface AuthCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    public AuthController(Context context) {
        this.context = context;
        this.sessionManager = new SessionManager(context);
        // Referensi ke node "users"
        this.usersRef = FirebaseDatabase.getInstance("https://situgas-6ddee-default-rtdb.firebaseio.com/")
                .getReference("users");
    }

    // ==================================================================
    // REGISTER USER
    // ==================================================================
    public void register(String username, String email, String password, String confirmPassword, final AuthCallback callback) {
        // 1. Validasi Input (Lokal)
        String usernameError = ValidationHelper.getUsernameError(username);
        if (usernameError != null) { callback.onError(usernameError); return; }

        String emailError = ValidationHelper.getEmailError(email);
        if (emailError != null) { callback.onError(emailError); return; }

        String passwordError = ValidationHelper.getPasswordError(password);
        if (passwordError != null) { callback.onError(passwordError); return; }

        if (!password.equals(confirmPassword)) {
            callback.onError("Password dan konfirmasi password tidak sama");
            return;
        }

        // 2. Encode Email agar bisa jadi Key Firebase (Ganti . jadi _)
        String encodedEmail = email.replace(".", "_").replace("@", "_");

        // 3. Cek apakah email sudah ada di Firebase?
        usersRef.child(encodedEmail).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    callback.onError("Email sudah terdaftar!");
                } else {
                    // 4. Simpan User Baru
                    User newUser = new User(username, email, password);
                    newUser.setId(encodedEmail); // ID sekarang adalah encoded email (String)

                    usersRef.child(encodedEmail).setValue(newUser)
                            .addOnSuccessListener(aVoid -> callback.onSuccess(newUser))
                            .addOnFailureListener(e -> callback.onError("Registrasi gagal: " + e.getMessage()));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    // ==================================================================
    // LOGIN USER
    // ==================================================================
    public void login(String email, String password, final AuthCallback callback) {
        // Validasi dasar
        if (email == null || email.isEmpty()) { callback.onError("Email wajib diisi"); return; }
        if (password == null || password.isEmpty()) { callback.onError("Password wajib diisi"); return; }

        String encodedEmail = email.replace(".", "_").replace("@", "_");

        // Cek ke Database
        usersRef.child(encodedEmail).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Ambil data user
                    User user = snapshot.getValue(User.class);

                    if (user != null && user.getPassword() != null && user.getPassword().equals(password)) {
                        // Login Sukses
                        user.setId(encodedEmail); // Pastikan ID ter-set

                        // Simpan sesi login
                        sessionManager.createLoginSession(encodedEmail);

                        callback.onSuccess(user);
                    } else {
                        callback.onError("Password salah!");
                    }
                } else {
                    callback.onError("Email tidak ditemukan / belum terdaftar");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    // ==================================================================
    // UTILS
    // ==================================================================

    public void logout() {
        sessionManager.logoutUser(); // Pastikan method ini ada di SessionManager
    }

    public boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }

    // Mengambil String ID (Encoded Email)
    public String getCurrentUserId() {
        return sessionManager.getUserId();
    }

    // Update Foto Profil (Menyimpan path/url string ke database)
    public void updateProfilePhoto(String photoPath, final AuthCallback callback) {
        String userId = getCurrentUserId();
        if (userId == null) {
            callback.onError("User tidak login");
            return;
        }

        usersRef.child(userId).child("photoPath").setValue(photoPath)
                .addOnSuccessListener(aVoid -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError("Gagal update foto: " + e.getMessage()));
    }
}