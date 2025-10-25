package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";
    private TextView welcomeText, emailText, userNameText;
    private Button logoutButton;
    private CardView timetableCard, attendanceCard, settingsCard, attendanceHistoryCard;
    private ImageView profileImage;
    private SessionManager sessionManager;
    private FirebaseHelper firebaseHelper;
    private DatabaseHelper databaseHelper;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize
        sessionManager = new SessionManager(this);
        firebaseHelper = new FirebaseHelper();
        databaseHelper = new DatabaseHelper(this);
        currentUser = sessionManager.getCurrentUser();

        if (currentUser == null) {
            navigateToLogin();
            return;
        }

        initializeViews();
        setupUserProfile();
        setupClickListeners();
        setupBackPress();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // ✨ AUTO-SYNC: Sync timetable from cloud when app resumes
        syncTimetableFromCloud();
    }

    private void initializeViews() {
        welcomeText = findViewById(R.id.welcomeText);
        emailText = findViewById(R.id.emailText);
        userNameText = findViewById(R.id.userNameText);
        logoutButton = findViewById(R.id.logoutButton);
        profileImage = findViewById(R.id.profileImage);

        timetableCard = findViewById(R.id.timetableCard);
        attendanceCard = findViewById(R.id.attendanceCard);
        settingsCard = findViewById(R.id.settingsCard);
        attendanceHistoryCard = findViewById(R.id.attendanceHistoryCard);
    }

    private void setupUserProfile() {
        if (currentUser != null) {
            userNameText.setText(currentUser.getName());
            emailText.setText(currentUser.getEmail());
            welcomeText.setText("Welcome back, " + currentUser.getName() + "!");
        }
    }

    private void setupClickListeners() {
        timetableCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ViewTimetableActivity.class);
            startActivity(intent);
        });

        attendanceCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LectureSelectionActivity.class);
            startActivity(intent);
        });

        attendanceHistoryCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AttendanceHistoryActivity.class);
            startActivity(intent);
        });

        settingsCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, SettingsActivity.class);
            startActivity(intent);
        });

        logoutButton.setOnClickListener(v -> showLogoutDialog());
    }

    // ============ ✨ NEW: MULTI-DEVICE SYNC LOGIC ============

    /**
     * Automatically syncs timetable from cloud when app opens
     * This ensures all devices have the latest timetable
     */
    private void syncTimetableFromCloud() {
        if (currentUser == null) {
            Log.d(TAG, "No user logged in, skipping sync");
            return;
        }

        Log.d(TAG, "Checking for timetable updates from cloud...");

        firebaseHelper.loadTimetableFromCloud(currentUser.getId(),
                new FirebaseHelper.OnTimetableLoadListener() {
                    @Override
                    public void onSuccess(List<ScheduleItem> cloudSchedule) {
                        Log.d(TAG, "Cloud timetable loaded: " + cloudSchedule.size() + " items");

                        // Get local timetable
                        List<ScheduleItem> localSchedule = databaseHelper.getAllSchedules();

                        // Check if we need to update
                        if (shouldUpdateLocal(localSchedule, cloudSchedule)) {
                            updateLocalTimetable(cloudSchedule);
                            Toast.makeText(MainActivity.this,
                                    "Timetable synced from cloud", Toast.LENGTH_SHORT).show();
                        } else {
                            Log.d(TAG, "Local timetable is up to date");
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        Log.d(TAG, "Cloud sync failed or no cloud data: " + error);
                        // Silently fail - user can still use local data
                    }
                });
    }

    /**
     * Check if local timetable needs to be updated
     */
    private boolean shouldUpdateLocal(List<ScheduleItem> local, List<ScheduleItem> cloud) {
        // If local is empty but cloud has data, update
        if ((local == null || local.isEmpty()) && !cloud.isEmpty()) {
            Log.d(TAG, "Local is empty, updating from cloud");
            return true;
        }

        // If sizes don't match, update
        if (local.size() != cloud.size()) {
            Log.d(TAG, "Schedule sizes differ, updating from cloud");
            return true;
        }

        // Compare contents (simple check)
        for (int i = 0; i < local.size(); i++) {
            ScheduleItem l = local.get(i);
            ScheduleItem c = cloud.get(i);

            if (!l.getSubject().equals(c.getSubject()) ||
                    !l.getDay().equals(c.getDay()) ||
                    !l.getTime().equals(c.getTime())) {
                Log.d(TAG, "Schedule content differs, updating from cloud");
                return true;
            }
        }

        return false;
    }

    /**
     * Update local database with cloud data
     */
    private void updateLocalTimetable(List<ScheduleItem> cloudSchedule) {
        Log.d(TAG, "Updating local timetable with " + cloudSchedule.size() + " items");

        // Clear local database
        databaseHelper.clearAllSchedules();

        // Insert cloud data
        for (ScheduleItem item : cloudSchedule) {
            databaseHelper.insertSchedule(
                    item.getSubject(),
                    item.getTeacher(),
                    item.getTime(),
                    item.getTime(), // Using same for start and end time
                    item.getDay()
            );
        }

        Log.d(TAG, "Local timetable updated successfully");
    }

    // ============ END SYNC LOGIC ============

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performLogout() {
        firebaseHelper.logout();
        sessionManager.clearSession();
        navigateToLogin();
        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void setupBackPress() {
        OnBackPressedCallback callback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Exit App")
                        .setMessage("Do you want to exit the app?")
                        .setPositiveButton("Yes", (dialog, which) -> finish())
                        .setNegativeButton("No", null)
                        .show();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, callback);
    }
}
