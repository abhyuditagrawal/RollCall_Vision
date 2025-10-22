package com.vision.rollcall_vision;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ViewTimetableActivity extends AppCompatActivity {

    private static final String TAG = "ViewTimetableActivity";

    private ImageButton backButton, reuploadButton;
    private ChipGroup dayChipGroup;
    private RecyclerView scheduleRecyclerView;
    private LinearLayout emptyStateLayout;
    private FloatingActionButton addLectureButton;

    private EditableScheduleAdapter scheduleAdapter;
    private Map<String, List<ScheduleItem>> weekSchedule;
    private String currentDay = "Monday";

    private DatabaseHelper databaseHelper;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_timetable);

        databaseHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();
        sessionManager = new SessionManager(this);

        weekSchedule = new HashMap<>();
        initializeWeekSchedule();
        initViews();
        loadTimetable();
        setupListeners();

        // ✨ AUTO-SYNC: Load from cloud when activity opens
        syncFromCloudOnStart();
    }

    private void initViews() {
        backButton = findViewById(R.id.backButton);
        reuploadButton = findViewById(R.id.reuploadButton);
        dayChipGroup = findViewById(R.id.dayChipGroup);
        scheduleRecyclerView = findViewById(R.id.scheduleRecyclerView);
        emptyStateLayout = findViewById(R.id.emptyStateLayout);
        addLectureButton = findViewById(R.id.addLectureButton);

        scheduleRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        scheduleAdapter = new EditableScheduleAdapter(
                weekSchedule.get(currentDay),
                this::editLecture,
                this::deleteLecture
        );
        scheduleRecyclerView.setAdapter(scheduleAdapter);
    }

    private void initializeWeekSchedule() {
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
        for (String day : days) {
            weekSchedule.put(day, new ArrayList<>());
        }
    }

    private void loadTimetable() {
        // Clear existing data first
        for (String day : weekSchedule.keySet()) {
            weekSchedule.get(day).clear();
        }

        List<ScheduleItem> existingSchedule = databaseHelper.getAllSchedules();
        if (existingSchedule != null && !existingSchedule.isEmpty()) {
            for (ScheduleItem item : existingSchedule) {
                String day = item.getDay();
                if (weekSchedule.containsKey(day)) {
                    weekSchedule.get(day).add(item);
                }
            }
            updateDisplay();
        } else {
            showEmptyState();
        }
    }

    // ============ ✨ NEW: AUTO-SYNC ON ACTIVITY START ============

    /**
     * Automatically sync timetable from cloud when activity opens
     * Ensures user sees the latest timetable across all devices
     */
    private void syncFromCloudOnStart() {
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            Log.d(TAG, "No user logged in");
            return;
        }

        Log.d(TAG, "Syncing timetable from cloud...");

        firebaseHelper.loadTimetableFromCloud(currentUser.getId(),
                new FirebaseHelper.OnTimetableLoadListener() {
                    @Override
                    public void onSuccess(List<ScheduleItem> cloudSchedule) {
                        Log.d(TAG, "Cloud sync successful: " + cloudSchedule.size() + " items");

                        // Check if we need to update
                        List<ScheduleItem> localSchedule = databaseHelper.getAllSchedules();
                        if (shouldUpdateFromCloud(localSchedule, cloudSchedule)) {
                            // Update local database
                            databaseHelper.clearAllSchedules();
                            for (ScheduleItem item : cloudSchedule) {
                                databaseHelper.addScheduleItem(item);
                            }

                            // Reload UI
                            loadTimetable();
                            Toast.makeText(ViewTimetableActivity.this,
                                    "Timetable synced", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.d(TAG, "Local timetable is up to date");
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.d(TAG, "Cloud sync failed: " + error);
                        // Use local data - no toast to avoid annoying user
                    }
                });
    }

    /**
     * Check if local timetable should be updated from cloud
     */
    private boolean shouldUpdateFromCloud(List<ScheduleItem> local, List<ScheduleItem> cloud) {
        if (local == null || local.isEmpty()) {
            return !cloud.isEmpty();
        }

        if (local.size() != cloud.size()) {
            return true;
        }

        // Simple content comparison
        for (int i = 0; i < Math.min(local.size(), cloud.size()); i++) {
            ScheduleItem l = local.get(i);
            ScheduleItem c = cloud.get(i);
            if (!l.getSubject().equals(c.getSubject()) ||
                    !l.getDay().equals(c.getDay()) ||
                    !l.getTime().equals(c.getTime())) {
                return true;
            }
        }

        return false;
    }

    // ============ END SYNC LOGIC ============

    private void setupListeners() {
        backButton.setOnClickListener(v -> finish());
        reuploadButton.setOnClickListener(v -> showReuploadDialog());

        dayChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            Chip selectedChip = findViewById(checkedId);
            if (selectedChip != null) {
                currentDay = selectedChip.getText().toString();
                // Handle short names
                if (currentDay.equals("Mon")) currentDay = "Monday";
                else if (currentDay.equals("Tue")) currentDay = "Tuesday";
                else if (currentDay.equals("Wed")) currentDay = "Wednesday";
                else if (currentDay.equals("Thu")) currentDay = "Thursday";
                else if (currentDay.equals("Fri")) currentDay = "Friday";
                else if (currentDay.equals("Sat")) currentDay = "Saturday";

                updateDisplay();
            }
        });

        addLectureButton.setOnClickListener(v -> showAddLectureDialog());
    }

    private void showReuploadDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Update Timetable");
        String[] options = {"Upload New Image", "Manual Entry", "Clear All & Start Fresh"};

        builder.setItems(options, (dialog, which) -> {
            User currentUser = sessionManager.getCurrentUser();

            switch (which) {
                case 0: // Upload new image
                    Intent uploadIntent = new Intent(this, TimetableUploadActivity.class);
                    if (currentUser != null) {
                        uploadIntent.putExtra("user_id", currentUser.getId());
                        uploadIntent.putExtra("user_email", currentUser.getEmail());
                        uploadIntent.putExtra("user_name", currentUser.getName());
                    }
                    startActivity(uploadIntent);
                    finish();
                    break;

                case 1: // Manual entry
                    Intent manualIntent = new Intent(this, ManualTimetableActivity.class);
                    if (currentUser != null) {
                        manualIntent.putExtra("user_id", currentUser.getId());
                        manualIntent.putExtra("user_email", currentUser.getEmail());
                        manualIntent.putExtra("user_name", currentUser.getName());
                    }
                    startActivity(manualIntent);
                    finish();
                    break;

                case 2: // Clear all
                    showClearConfirmation();
                    break;
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showClearConfirmation() {
        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Clear Timetable")
                .setMessage("Delete your entire timetable? This cannot be undone.")
                .setPositiveButton("Clear All", (dialog, which) -> {
                    databaseHelper.clearSchedule();

                    // ✨ Delete from cloud
                    User currentUser = sessionManager.getCurrentUser();
                    if (currentUser != null) {
                        firebaseHelper.deleteTimetableFromCloud(currentUser.getId(),
                                new FirebaseHelper.OnSaveListener() {
                                    @Override
                                    public void onSuccess() {
                                        Log.d(TAG, "Timetable deleted from cloud");
                                    }

                                    @Override
                                    public void onFailure(String error) {
                                        Log.e(TAG, "Failed to delete from cloud: " + error);
                                    }
                                });
                    }

                    initializeWeekSchedule();
                    loadTimetable();
                    Toast.makeText(this, "Timetable cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateDisplay() {
        List<ScheduleItem> currentSchedule = weekSchedule.get(currentDay);
        if (currentSchedule == null || currentSchedule.isEmpty()) {
            showEmptyState();
        } else {
            hideEmptyState();
            scheduleAdapter.updateSchedule(currentSchedule);
        }
    }

    private void showEmptyState() {
        scheduleRecyclerView.setVisibility(View.GONE);
        emptyStateLayout.setVisibility(View.VISIBLE);
    }

    private void hideEmptyState() {
        scheduleRecyclerView.setVisibility(View.VISIBLE);
        emptyStateLayout.setVisibility(View.GONE);
    }

    private void showAddLectureDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_lecture, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextInputEditText timeEditText = dialogView.findViewById(R.id.timeEditText);
        TextInputEditText subjectEditText = dialogView.findViewById(R.id.subjectEditText);
        TextInputEditText roomEditText = dialogView.findViewById(R.id.roomEditText);
        TextInputEditText teacherEditText = dialogView.findViewById(R.id.teacherEditText);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button addButton = dialogView.findViewById(R.id.addButton);

        timeEditText.setOnClickListener(v -> showTimePicker(timeEditText));
        cancelButton.setOnClickListener(v -> dialog.dismiss());

        addButton.setOnClickListener(v -> {
            String time = timeEditText.getText().toString().trim();
            String subject = subjectEditText.getText().toString().trim();
            String room = roomEditText.getText().toString().trim();
            String teacher = teacherEditText.getText().toString().trim();

            if (time.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, "Time and Subject required", Toast.LENGTH_SHORT).show();
                return;
            }

            ScheduleItem newItem = new ScheduleItem(currentDay, time, subject, room);
            if (!teacher.isEmpty()) newItem.setTeacher(teacher);

            long result = databaseHelper.addScheduleItem(newItem);
            if (result > 0) {
                newItem.setId((int) result);
                weekSchedule.get(currentDay).add(newItem);
                updateDisplay();

                // ✨ Sync to cloud
                syncToCloud();

                Toast.makeText(this, "Lecture added", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });

        dialog.show();
    }

    private void editLecture(ScheduleItem item, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_lecture, null);
        builder.setView(dialogView);
        AlertDialog dialog = builder.create();

        TextInputEditText timeEditText = dialogView.findViewById(R.id.timeEditText);
        TextInputEditText subjectEditText = dialogView.findViewById(R.id.subjectEditText);
        TextInputEditText roomEditText = dialogView.findViewById(R.id.roomEditText);
        TextInputEditText teacherEditText = dialogView.findViewById(R.id.teacherEditText);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button addButton = dialogView.findViewById(R.id.addButton);

        // Pre-fill existing data
        timeEditText.setText(item.getTime());
        subjectEditText.setText(item.getSubject());
        roomEditText.setText(item.getRoom());
        if (item.getTeacher() != null) teacherEditText.setText(item.getTeacher());

        addButton.setText("Update");
        timeEditText.setOnClickListener(v -> showTimePicker(timeEditText));
        cancelButton.setOnClickListener(v -> dialog.dismiss());

        addButton.setOnClickListener(v -> {
            String time = timeEditText.getText().toString().trim();
            String subject = subjectEditText.getText().toString().trim();
            String room = roomEditText.getText().toString().trim();
            String teacher = teacherEditText.getText().toString().trim();

            if (time.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, "Time and Subject required", Toast.LENGTH_SHORT).show();
                return;
            }

            item.setTime(time);
            item.setSubject(subject);
            item.setRoom(room);
            item.setTeacher(teacher.isEmpty() ? null : teacher);

            databaseHelper.updateScheduleItem(item);
            updateDisplay();

            // ✨ Sync to cloud
            syncToCloud();

            Toast.makeText(this, "Lecture updated", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void deleteLecture(ScheduleItem item, int position) {
        new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Delete Lecture")
                .setMessage("Delete this lecture?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    databaseHelper.deleteScheduleItem(item);
                    weekSchedule.get(currentDay).remove(position);
                    updateDisplay();

                    // ✨ Sync to cloud
                    syncToCloud();

                    Toast.makeText(this, "Lecture deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Sync current timetable to cloud
     * Called after any local modification (add/edit/delete)
     */
    private void syncToCloud() {
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            Log.d(TAG, "No user logged in, skipping sync");
            return;
        }

        // Get all schedule items from database
        List<ScheduleItem> allSchedule = databaseHelper.getAllSchedules();
        if (allSchedule == null || allSchedule.isEmpty()) {
            Log.d(TAG, "No schedule to sync");
            return;
        }

        Log.d(TAG, "Syncing " + allSchedule.size() + " items to cloud...");

        firebaseHelper.saveTimetableToCloud(currentUser.getId(), allSchedule,
                new FirebaseHelper.OnSaveListener() {
                    @Override
                    public void onSuccess() {
                        Log.d(TAG, "Timetable synced to cloud successfully");
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.e(TAG, "Cloud sync failed: " + error);
                    }
                });
    }

    private void showTimePicker(TextInputEditText timeEditText) {
        TimePickerDialog startPicker = new TimePickerDialog(this, R.style.AlertDialogTheme,
                (view, hour, minute) -> {
                    String start = String.format(Locale.getDefault(), "%02d:%02d", hour, minute);
                    TimePickerDialog endPicker = new TimePickerDialog(this, R.style.AlertDialogTheme,
                            (v, h, m) -> {
                                String end = String.format(Locale.getDefault(), "%02d:%02d", h, m);
                                timeEditText.setText(start + "-" + end);
                            }, hour + 1, minute, true);
                    endPicker.setTitle("End Time");
                    endPicker.show();
                }, 9, 0, true);
        startPicker.setTitle("Start Time");
        startPicker.show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload timetable when returning to activity
        initializeWeekSchedule();
        loadTimetable();
    }
}
