package com.vision.rollcall_vision;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class SettingsActivity extends AppCompatActivity {

    private CardView notificationsCard, historyRetentionCard, aboutCard;
    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);

        // Initialize views (appearance card removed, no click listener)
        notificationsCard = findViewById(R.id.notificationsCard);
        historyRetentionCard = findViewById(R.id.historyRetentionCard);
        aboutCard = findViewById(R.id.aboutCard);

        // Set click listeners (only for interactive cards)
        notificationsCard.setOnClickListener(v -> showNotificationsDialog());
        historyRetentionCard.setOnClickListener(v -> showHistoryRetentionDialog());
        aboutCard.setOnClickListener(v -> showAboutDialog());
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
        int currentSelection = sharedPreferences.getInt("history_retention_days", 2);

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
                                "RollCall Vision is an attendance management system.\n\n" +
                                "© 2025 RollCall Vision"
                )
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .setNeutralButton("Privacy Policy", (dialog, which) -> {
                    Toast.makeText(this, "Privacy Protected", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finish();
    }
}
