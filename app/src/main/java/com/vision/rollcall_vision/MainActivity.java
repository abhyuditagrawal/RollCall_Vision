package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class MainActivity extends AppCompatActivity {

    private TextView welcomeText, emailText, userNameText;
    private Button logoutButton;
    private CardView timetableCard, attendanceCard, settingsCard;
    private ImageView profileImage;

    private SessionManager sessionManager;
    private DatabaseHelper databaseHelper;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize session and database
        sessionManager = new SessionManager(this);
        databaseHelper = new DatabaseHelper(this);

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

        // Set a default profile image (you can enhance this later)
        profileImage.setImageResource(R.drawable.ic_person);
    }

    private void setupListeners() {
        // Logout button
        logoutButton.setOnClickListener(v -> {
            sessionManager.logout();
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();
            navigateToLogin();
        });

        // Timetable card
        timetableCard.setOnClickListener(v -> {
            // Check if user has a timetable
            Timetable timetable = databaseHelper.getUserTimetable(currentUser.getId());
            if (timetable != null) {
                Toast.makeText(this, "Opening your timetable...", Toast.LENGTH_SHORT).show();
                // TODO: Navigate to timetable view activity
                // Intent intent = new Intent(MainActivity.this, TimetableViewActivity.class);
                // startActivity(intent);
            } else {
                Toast.makeText(this, "No timetable found. Please upload one first.", Toast.LENGTH_SHORT).show();
                // Navigate to timetable upload
                Intent intent = new Intent(MainActivity.this, TimetableUploadActivity.class);
                intent.putExtra("user_email", currentUser.getEmail());
                startActivity(intent);
            }
        });

        // Attendance card
        attendanceCard.setOnClickListener(v -> {
            Toast.makeText(this, "Attendance feature coming soon!", Toast.LENGTH_SHORT).show();
            // TODO: Navigate to attendance activity
        });

        // Settings card
        settingsCard.setOnClickListener(v -> {
            Toast.makeText(this, "Settings feature coming soon!", Toast.LENGTH_SHORT).show();
            // TODO: Navigate to settings activity
        });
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

    @Override
    public void onBackPressed() {
        // Override back button to prevent going back to login
        // Show exit dialog or minimize app
        Toast.makeText(this, "Press back again to exit", Toast.LENGTH_SHORT).show();
        super.onBackPressed();
    }
}
