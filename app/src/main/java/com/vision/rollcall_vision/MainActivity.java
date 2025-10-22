package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class MainActivity extends AppCompatActivity {

    private TextView welcomeText, emailText, userNameText;
    private Button logoutButton;
    private CardView timetableCard, attendanceCard, settingsCard;
    private ImageView profileImage;

    private SessionManager sessionManager;
    private FirebaseHelper firebaseHelper;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize session and Firebase
        sessionManager = new SessionManager(this);
        firebaseHelper = new FirebaseHelper();

        // Check if user is logged in
        if (!sessionManager.isLoggedIn()) {
            navigateToLogin();
            return;
        }

        // Get current user
        currentUser = sessionManager.getCurrentUser();
        if (currentUser == null) {
            navigateToLogin();
            return;
        }

        // Initialize views
        initViews();

        // Set user information
        setUserInfo();

        // Set click listeners
        setupListeners();

        // Setup modern back press handling
        setupBackPressHandler();
    }

    private void initViews() {
        // Header views
        welcomeText = findViewById(R.id.welcomeText);
        userNameText = findViewById(R.id.userNameText);
        emailText = findViewById(R.id.emailText);
        profileImage = findViewById(R.id.profileImage);
        logoutButton = findViewById(R.id.logoutButton);

        // Dashboard cards
        timetableCard = findViewById(R.id.timetableCard);
        attendanceCard = findViewById(R.id.attendanceCard);
        settingsCard = findViewById(R.id.settingsCard);
    }

    private void setUserInfo() {
        welcomeText.setText("Welcome back!");
        userNameText.setText(currentUser.getName());
        emailText.setText(currentUser.getEmail());

        // Set a default profile image
        profileImage.setImageResource(R.drawable.ic_person);
    }

    private void setupListeners() {
        // Logout button
        logoutButton.setOnClickListener(v -> {
            firebaseHelper.logoutUser();
            sessionManager.logout();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            navigateToLogin();
        });

        // Timetable card
        timetableCard.setOnClickListener(v -> {
            // Check if user has a timetable in Firestore
            firebaseHelper.getTimetable(currentUser.getId(), new FirebaseHelper.DataCallback() {
                @Override
                public void onSuccess(com.google.firebase.firestore.DocumentSnapshot document) {
                    if (document.exists()) {
                        Toast.makeText(MainActivity.this, "Opening your timetable...", Toast.LENGTH_SHORT).show();
                        // TODO: Navigate to timetable view activity
                        // Intent intent = new Intent(MainActivity.this, TimetableViewActivity.class);
                        // startActivity(intent);
                    } else {
                        Toast.makeText(MainActivity.this, "No timetable found. Please upload one first.", Toast.LENGTH_SHORT).show();
                        // Navigate to timetable upload
                        Intent intent = new Intent(MainActivity.this, TimetableUploadActivity.class);
                        intent.putExtra("user_id", currentUser.getId());
                        intent.putExtra("user_email", currentUser.getEmail());
                        intent.putExtra("user_name", currentUser.getName());
                        startActivity(intent);
                    }
                }

                @Override
                public void onFailure(String error) {
                    Toast.makeText(MainActivity.this, "No timetable found. Please upload one first.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(MainActivity.this, TimetableUploadActivity.class);
                    intent.putExtra("user_id", currentUser.getId());
                    intent.putExtra("user_email", currentUser.getEmail());
                    intent.putExtra("user_name", currentUser.getName());
                    startActivity(intent);
                }
            });
        });

        // Attendance card - NOW NAVIGATES TO ROSTER UPLOAD
        attendanceCard.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, RosterUploadActivity.class);
            intent.putExtra("user_id", currentUser.getId());
            intent.putExtra("user_name", currentUser.getName());
            intent.putExtra("user_email", currentUser.getEmail());
            startActivity(intent);
        });

        // Settings card - NOW OPENS SETTINGS DIALOG
        settingsCard.setOnClickListener(v -> {
            showSettingsDialog();
        });
    }

    /**
     * Show settings dialog with Delete Account option
     */
    private void showSettingsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Settings")
                .setMessage("Choose an option")
                .setPositiveButton("Delete Account", (dialog, which) -> {
                    showDeleteAccountConfirmation();
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .setNeutralButton("App Info", (dialog, which) -> {
                    Toast.makeText(MainActivity.this,
                            "RollCall Vision v1.0\nAttendance Management System",
                            Toast.LENGTH_LONG).show();
                })
                .show();
    }

    /**
     * Show confirmation dialog before deleting account
     */
    private void showDeleteAccountConfirmation() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Delete Account?")
                .setMessage("Are you sure you want to delete your account?\n\n" +
                        "This will permanently delete:\n" +
                        "• Your profile\n" +
                        "• Your timetable\n" +
                        "• All your data\n\n" +
                        "This action cannot be undone!")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteUserAccount();
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    /**
     * Delete user account
     */
    private void deleteUserAccount() {
        // Show loading dialog
        AlertDialog loadingDialog = new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                .setTitle("Deleting Account")
                .setMessage("Please wait...")
                .setCancelable(false)
                .create();
        loadingDialog.show();

        firebaseHelper.deleteUserAccount(new FirebaseHelper.AuthCallback() {
            @Override
            public void onSuccess(String userId) {
                loadingDialog.dismiss();

                // Clear local session
                sessionManager.logout();

                Toast.makeText(MainActivity.this,
                        "Account deleted successfully",
                        Toast.LENGTH_LONG).show();

                // Navigate to login
                navigateToLogin();
            }

            @Override
            public void onFailure(String error) {
                loadingDialog.dismiss();

                // Show error dialog
                new AlertDialog.Builder(MainActivity.this, R.style.AlertDialogTheme)
                        .setTitle("Deletion Failed")
                        .setMessage("Failed to delete account: " + error +
                                "\n\nYou may need to re-login and try again.")
                        .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                        .show();
            }
        });
    }

    private void setupBackPressHandler() {
        OnBackPressedCallback onBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Show exit confirmation
                Toast.makeText(MainActivity.this, "Press back again to exit", Toast.LENGTH_SHORT).show();

                // Disable callback temporarily to allow exit on second press
                setEnabled(false);

                // Re-enable after 2 seconds
                new android.os.Handler().postDelayed(() -> setEnabled(true), 2000);
            }
        };

        getOnBackPressedDispatcher().addCallback(this, onBackPressedCallback);
    }

    private void navigateToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check session on resume
        if (!sessionManager.isLoggedIn()) {
            navigateToLogin();
        }
    }
}
