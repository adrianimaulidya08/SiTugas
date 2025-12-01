package com.f52123075.situgas.views;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.f52123075.situgas.R;
import com.f52123075.situgas.models.User;
import com.f52123075.situgas.utils.SessionManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class ProfileFragment extends Fragment {
    // Views
    private ImageView ivProfilePhoto;
    private TextView tvUsername, tvEmail;
    private TextView tvTotalTasks, tvCompletedTasks, tvInProgressTasks, tvPendingTasks;
    private View btnChangePhoto, btnLogout, btnEditProfile, btnAbout; // btnSettings DIHAPUS

    // Firebase & Session
    private SessionManager sessionManager;
    private DatabaseReference userRef, tasksRef;
    private StorageReference storageProfileRef; // Untuk Storage Gambar
    private String currentUserId;

    // Launcher untuk memilih foto dari galeri
    private ActivityResultLauncher<String> imagePickerLauncher;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        sessionManager = new SessionManager(requireContext());
        currentUserId = sessionManager.getUserId();

        if (currentUserId == null) {
            forceLogout();
            return view;
        }

        // Setup Firebase Database
        String dbUrl = "https://situgas-6ddee-default-rtdb.firebaseio.com/";
        userRef = FirebaseDatabase.getInstance(dbUrl).getReference("users").child(currentUserId);
        tasksRef = FirebaseDatabase.getInstance(dbUrl).getReference("tasks").child(currentUserId);

        // Setup Firebase Storage (Untuk Foto)
        storageProfileRef = FirebaseStorage.getInstance().getReference().child("Profile Pictures");

        initViews(view);
        setupImagePicker(); // Siapkan logic pilih foto
        setupListeners();

        loadUserData();
        loadStatistics();

        return view;
    }

    private void initViews(View view) {
        ivProfilePhoto = view.findViewById(R.id.ivProfilePhoto);
        tvUsername = view.findViewById(R.id.tvUsername);
        tvEmail = view.findViewById(R.id.tvEmail);

        tvTotalTasks = view.findViewById(R.id.tvTotalTasks);
        tvCompletedTasks = view.findViewById(R.id.tvCompletedTasks);
        tvInProgressTasks = view.findViewById(R.id.tvInProgressTasks);
        tvPendingTasks = view.findViewById(R.id.tvPendingTasks);

        btnChangePhoto = view.findViewById(R.id.btnChangePhoto);
        btnLogout = view.findViewById(R.id.btnLogout);
        btnEditProfile = view.findViewById(R.id.btnEditProfile); // Ini sekarang Edit Username
        btnAbout = view.findViewById(R.id.btnAbout);
    }

    // Logic untuk menangani hasil pemilihan foto dari galeri
    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        // Jika user memilih foto, langsung upload
                        uploadImageToFirebase(uri);
                    }
                }
        );
    }

    private void setupListeners() {
        // Edit Username
        btnEditProfile.setOnClickListener(v -> showEditNameDialog());

        // Klik foto/tombol ganti foto -> Buka Galeri
        btnChangePhoto.setOnClickListener(v -> imagePickerLauncher.launch("image/*"));

        btnAbout.setOnClickListener(v -> showAboutDialog());

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Logout")
                    .setMessage("Apakah Anda yakin ingin keluar?")
                    .setPositiveButton("Ya", (dialog, which) -> forceLogout())
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }

    // --- FITUR 1: EDIT USERNAME ---
    private void showEditNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Ganti Username");

        final EditText input = new EditText(requireContext());
        input.setText(tvUsername.getText()); // Isi dengan nama saat ini
        input.setPadding(50, 40, 50, 40);
        builder.setView(input);

        builder.setPositiveButton("Simpan", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                // Update ke Firebase Database
                userRef.child("username").setValue(newName)
                        .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Username diperbarui", Toast.LENGTH_SHORT).show())
                        .addOnFailureListener(e -> Toast.makeText(getContext(), "Gagal update: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });

        builder.setNegativeButton("Batal", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    // --- FITUR 2: UPLOAD FOTO ---
    private void uploadImageToFirebase(Uri imageUri) {
        ProgressDialog progressDialog = new ProgressDialog(getContext());
        progressDialog.setTitle("Mengupload Foto...");
        progressDialog.show();

        // Nama file di storage: users/[UserID].jpg
        StorageReference fileRef = storageProfileRef.child(currentUserId + ".jpg");

        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    // Jika sukses upload, ambil URL downloadnya
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String downloadUrl = uri.toString();

                        // Simpan URL ke Database User
                        userRef.child("photoPath").setValue(downloadUrl)
                                .addOnSuccessListener(aVoid -> {
                                    progressDialog.dismiss();
                                    Toast.makeText(getContext(), "Foto Profil Diperbarui!", Toast.LENGTH_SHORT).show();
                                    // Gambar akan otomatis berubah karena kita pasang listener di loadUserData
                                });
                    });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(getContext(), "Gagal upload: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void loadUserData() {
        userRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    User user = snapshot.getValue(User.class);
                    if (user != null) {
                        tvUsername.setText(user.getUsername());
                        tvEmail.setText(user.getEmail());

                        // Load Foto menggunakan GLIDE
                        // Cek apakah user punya foto (photoPath tidak null/kosong)
                        if (user.getPhotoPath() != null && !user.getPhotoPath().isEmpty()) {
                            if (getContext() != null) {
                                Glide.with(requireContext())
                                        .load(user.getPhotoPath())
                                        .placeholder(R.drawable.ic_profile_placeholder) // Gambar saat loading (pastikan ada)
                                        .into(ivProfilePhoto);
                            }
                        }
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadStatistics() {
        tasksRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int total = 0, completed = 0, inProgress = 0, pending = 0;

                for (DataSnapshot taskSnap : snapshot.getChildren()) {
                    total++;
                    Integer status = taskSnap.child("status").getValue(Integer.class);
                    if (status != null) {
                        if (status == 2) completed++;
                        else if (status == 1) inProgress++;
                        else pending++;
                    }
                }

                tvTotalTasks.setText(String.valueOf(total));
                tvCompletedTasks.setText(String.valueOf(completed));
                tvInProgressTasks.setText(String.valueOf(inProgress));
                tvPendingTasks.setText(String.valueOf(pending));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void forceLogout() {
        sessionManager.logoutUser();
        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Tentang SiTugas")
                .setMessage("SiTugas v1.0\n© 2025 SiTugas")
                .setPositiveButton("OK", null).show();
    }
}