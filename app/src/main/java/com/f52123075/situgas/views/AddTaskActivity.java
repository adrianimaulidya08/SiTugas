package com.f52123075.situgas.views;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.f52123075.situgas.R;
import com.f52123075.situgas.controllers.TaskController;
import com.f52123075.situgas.models.Task;
import com.f52123075.situgas.utils.SessionManager;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddTaskActivity extends AppCompatActivity {
    private EditText etTitle, etDescription, etDeadline;
    private Spinner spinnerStatus;
    private Button btnSave;
    private ProgressBar progressBar;
    private Calendar calendar;

    private TaskController taskController;
    private SessionManager sessionManager;

    private String mode = "ADD"; // Default mode
    private String taskId = null; // Untuk mode EDIT

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_task);

        // Inisialisasi Controller & Session
        taskController = new TaskController(this);
        sessionManager = new SessionManager(this);

        calendar = Calendar.getInstance();

        initViews();
        setupToolbar();
        setupSpinner();
        setupListeners();
        checkIntentData(); // Cek apakah ini Edit Mode?
    }

    private void initViews() {
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        etDeadline = findViewById(R.id.etDeadline);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        btnSave = findViewById(R.id.btnSave);
        progressBar = findViewById(R.id.progressBar);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void setupSpinner() {
        String[] statuses = {"Pending", "In Progress", "Completed"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statuses);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(adapter);
    }

    private void setupListeners() {
        etDeadline.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> handleSaveTask());
    }

    // Cek apakah Activity dibuka untuk Edit atau Add
    private void checkIntentData() {
        if (getIntent().hasExtra("MODE")) {
            mode = getIntent().getStringExtra("MODE");
            if ("EDIT".equals(mode) && getIntent().hasExtra("TASK_ID")) {
                taskId = getIntent().getStringExtra("TASK_ID");
                if (getSupportActionBar() != null) {
                    getSupportActionBar().setTitle("Edit Tugas");
                }
                btnSave.setText("Update Tugas");

                // Ambil data lama untuk ditampilkan di form
                loadTaskData(taskId);
            }
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Tambah Tugas");
            }
        }
    }

    // Helper khusus untuk mengambil 1 data task buat ditampilkan di form edit
    private void loadTaskData(String id) {
        setLoading(true);
        String userId = sessionManager.getUserId();

        if (userId == null) return;

        // Kita panggil manual Firebase di sini hanya untuk membaca 1 data spesifik
        // (Atau bisa juga ditambahkan method getTaskById di Controller)
        DatabaseReference ref = FirebaseDatabase.getInstance("https://situgas-6ddee-default-rtdb.firebaseio.com/")
                .getReference("tasks").child(userId).child(id);

        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                setLoading(false);
                Task task = snapshot.getValue(Task.class);
                if (task != null) {
                    etTitle.setText(task.getTitle());
                    etDescription.setText(task.getDescription());
                    etDeadline.setText(task.getDeadline());
                    spinnerStatus.setSelection(task.getStatus());
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                setLoading(false);
                Toast.makeText(AddTaskActivity.this, "Gagal memuat data", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleSaveTask() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String deadline = etDeadline.getText().toString().trim();
        int status = spinnerStatus.getSelectedItemPosition();

        if (title.isEmpty() || deadline.isEmpty()) {
            Toast.makeText(this, "Judul dan Deadline wajib diisi!", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        // INTERFACE CALLBACK untuk menangani hasil dari TaskController
        TaskController.TaskDataStatus callback = new TaskController.TaskDataStatus() {
            @Override
            public void onDataInserted() {
                setLoading(false);
                Toast.makeText(AddTaskActivity.this, "Tugas berhasil ditambahkan", Toast.LENGTH_SHORT).show();
                finish(); // Tutup activity dan kembali ke Home
            }

            @Override
            public void onDataUpdated() {
                setLoading(false);
                Toast.makeText(AddTaskActivity.this, "Tugas berhasil diperbarui", Toast.LENGTH_SHORT).show();
                finish(); // Tutup activity dan kembali ke Home
            }

            @Override
            public void onDataLoaded(List<Task> tasks) {} // Tidak dipakai di sini
            @Override
            public void onDataDeleted() {} // Tidak dipakai di sini

            @Override
            public void onError(String message) {
                setLoading(false);
                Toast.makeText(AddTaskActivity.this, "Error: " + message, Toast.LENGTH_SHORT).show();
            }
        };

        // PILIH LOGIKA: ADD atau UPDATE
        if ("EDIT".equals(mode) && taskId != null) {
            // Update Data
            taskController.updateTask(taskId, title, description, deadline, status, callback);
        } else {
            // Create Data Baru
            taskController.createTask(title, description, deadline, status, callback);
        }
    }

    private void showDatePicker() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    calendar.set(Calendar.YEAR, year);
                    calendar.set(Calendar.MONTH, month);
                    calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDeadlineText();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void updateDeadlineText() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        etDeadline.setText(sdf.format(calendar.getTime()));
    }

    private void setLoading(boolean isLoading) {
        if (progressBar != null) progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!isLoading);
        etTitle.setEnabled(!isLoading);
        etDescription.setEnabled(!isLoading);
        etDeadline.setEnabled(!isLoading);
        spinnerStatus.setEnabled(!isLoading);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}