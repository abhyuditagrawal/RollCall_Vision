package com.vision.rollcall_vision;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class SettingsActivity extends AppCompatActivity {

    private CardView notificationsCard, historyRetentionCard, aboutCard, deleteAccountCard;
    private SharedPreferences sharedPreferences;
    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Initialize
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        databaseHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        // Initialize views
        notificationsCard = findViewById(R.id.notificationsCard);
        historyRetentionCard = findViewById(R.id.historyRetentionCard);
        aboutCard = findViewById(R.id.aboutCard);
        deleteAccountCard = findViewById(R.id.deleteAccountCard);

        // Set click listeners
        notificationsCard.setOnClickListener(v -> showNotificationsDialog());
        historyRetentionCard.setOnClickListener(v -> showHistoryRetentionDialog());
        aboutCard.setOnClickListener(v -> showAboutDialog());
        deleteAccountCard.setOnClickListener(v -> showDeleteAccountWarning());
    }

    /**
     * Show notifications settings dialog
     */
    private void showNotificationsDialog() {
        boolean notificationsEnabled = sharedPreferences.getBoolean("notifications_enabled", true);

        new AlertDialog.Builder(this)
                .setTitle("Notifications")
                .setMessage("Enable or disable notifications")
                .setPositiveButton(notificationsEnabled ? "Disable" : "Enable", (dialog, which) -> {
                    boolean newState = !notificationsEnabled;
                    sharedPreferences.edit().putBoolean("notifications_enabled", newState).apply();
                    Toast.makeText(this,
                            newState ? "Notifications Enabled" : "Notifications Disabled",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Show history retention settings dialog
     */
    private void showHistoryRetentionDialog() {
        String[] options = {"7 Days", "15 Days", "30 Days", "90 Days", "Never Delete"};
        int currentSelection = sharedPreferences.getInt("history_retention_days", 2); // Default 30 days

        new AlertDialog.Builder(this)
                .setTitle("History Retention")
                .setSingleChoiceItems(options, currentSelection, (dialog, which) -> {
                    sharedPreferences.edit().putInt("history_retention_days", which).apply();
                    Toast.makeText(this, "History retention set to " + options[which], Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Show about app dialog
     */
    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("About RollCall Vision")
                .setMessage(
                        "Version: 1.0\n\n" +
                                "RollCall Vision is an AI-powered attendance management system using computer vision.\n\n" +
                                "Developed by: Your Team\n" +
                                "Contact: support@rollcallvision.com\n\n" +
                                "© 2025 RollCall Vision"
                )
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .setNeutralButton("Privacy Policy", (dialog, which) -> {
                    Toast.makeText(this, "Privacy Protected", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showDeleteAccountWarning() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Account Permanently?")
                .setMessage(
                        "This will permanently delete:\n\n" +
                                "• Your profile and login credentials\n" +
                                "• All attendance records\n" +
                                "• All timetables\n" +
                                "• All uploaded data\n\n" +
                                "This action CANNOT be undone.\n\n" +
                                "Are you sure you want to continue?"
                )
                .setPositiveButton("Continue", (dialog, which) -> showPasswordConfirmation())
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Show password confirmation dialog (Step 2)
     */
    private void showPasswordConfirmation() {
        FirebaseUser user = firebaseAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "User not found", Toast.LENGTH_SHORT).show();
            return;
        }

        final EditText passwordInput = new EditText(this);
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setHint("Enter your password");
        passwordInput.setPadding(50, 30, 50, 30);

        new AlertDialog.Builder(this)
                .setTitle("Confirm Your Identity")
                .setMessage("Please enter your password to continue")
                .setView(passwordInput)
                .setPositiveButton("Verify", (dialog, which) -> {
                    String password = passwordInput.getText().toString().trim();
                    if (password.isEmpty()) {
                        Toast.makeText(this, "Password cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    verifyPasswordAndShowFinalConfirmation(user, password);
                })
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .show();
    }

    /**
     * Verify password and show final confirmation (Step 3)
     */
    private void verifyPasswordAndShowFinalConfirmation(FirebaseUser user, String password) {
        String email = user.getEmail();
        if (email == null) {
            Toast.makeText(this, "Email not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Re-authenticate user
        AuthCredential credential = EmailAuthProvider.getCredential(email, password);
        user.reauthenticate(credential)
                .addOnSuccessListener(aVoid -> {
                    // Password correct, show final confirmation
                    showFinalConfirmation(user);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Incorrect password", Toast.LENGTH_SHORT).show();
                });
    }
    private void showFinalConfirmation(FirebaseUser user) {
        new AlertDialog.Builder(this)
                .setTitle("FINAL WARNING")
                .setMessage(
                        "Are you ABSOLUTELY SURE?\n\n" +
                                "This is your last chance to cancel.\n\n" +
                                "Once deleted, your account and all data will be permanently removed and CANNOT be recovered."
                )
                .setPositiveButton("DELETE MY ACCOUNT", (dialog, which) -> deleteAccount(user))
                .setNegativeButton("Cancel", (dialog, which) -> {
                    Toast.makeText(this, "Account deletion cancelled", Toast.LENGTH_SHORT).show();
                })
                .show();
    }
    private void deleteAccount(FirebaseUser user) {
        String userId = user.getUid();

        // Show progress
        Toast.makeText(this, "Deleting account...", Toast.LENGTH_SHORT).show();

        // Step 1: Delete Firestore data
        deleteFirestoreData(userId, () -> {
            // Step 2: Delete local database
            databaseHelper.deleteAllData();

            // Step 3: Clear SharedPreferences
            sharedPreferences.edit().clear().apply();
            sessionManager.logout();

            // Step 4: Delete Firebase Auth account
            user.delete()
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Account deleted successfully", Toast.LENGTH_LONG).show();

                        // Redirect to login
                        Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to delete account: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
        });
    }
    private void deleteFirestoreData(String userId, Runnable onComplete) {
        // Delete attendance sessions
        firestore.collection("attendance_sessions")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (var document : queryDocumentSnapshots) {
                        document.getReference().delete();
                    }

                    // Delete timetables
                    firestore.collection("timetables")
                            .whereEqualTo("userId", userId)
                            .get()
                            .addOnSuccessListener(timetableSnapshots -> {
                                for (var document : timetableSnapshots) {
                                    document.getReference().delete();
                                }

                                // Delete user profile
                                firestore.collection("users")
                                        .document(userId)
                                        .delete()
                                        .addOnSuccessListener(aVoid -> onComplete.run())
                                        .addOnFailureListener(e -> onComplete.run()); // Continue even if fails
                            })
                            .addOnFailureListener(e -> onComplete.run()); // Continue even if fails
                })
                .addOnFailureListener(e -> onComplete.run()); // Continue even if fails
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }
}
