package com.vision.rollcall_vision;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.ArrayList;
import java.util.List;

public class AttendanceResultActivity extends AppCompatActivity {

    private static final String TAG = "AttendanceResultActivity";

    private ImageView classPhotoImageView;
    private TextView detectedCountText, matchStatusText;
    private CardView resultCard;
    private Button retakeButton, saveButton;

    private String userId;
    private String userName;
    private int totalStudents;
    private int detectedCount;
    private String imageBase64;
    private List<Student> studentList;

    private boolean isMatch;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_result);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Get data from intent
        userId = getIntent().getStringExtra("user_id");
        userName = getIntent().getStringExtra("user_name");
        totalStudents = getIntent().getIntExtra("total_students", 0);
        detectedCount = getIntent().getIntExtra("detected_count", 0);
        imageBase64 = getIntent().getStringExtra("image_base64");
        studentList = getIntent().getParcelableArrayListExtra("student_list");

        // Check if it's a match
        isMatch = (detectedCount == totalStudents);

        Log.d(TAG, "Total students: " + totalStudents + ", Detected: " + detectedCount + ", Match: " + isMatch);

        // Initialize views
        initViews();

        // Display results
        displayResults();

        // Setup listeners
        setupListeners();
    }

    private void initViews() {
        classPhotoImageView = findViewById(R.id.classPhotoImageView);
        detectedCountText = findViewById(R.id.detectedCountText);
        matchStatusText = findViewById(R.id.matchStatusText);
        resultCard = findViewById(R.id.resultCard);
        retakeButton = findViewById(R.id.retakeButton);
        saveButton = findViewById(R.id.saveButton);
    }

    private void displayResults() {
        // Display the captured photo
        if (imageBase64 != null && !imageBase64.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(imageBase64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                classPhotoImageView.setImageBitmap(bitmap);
            } catch (Exception e) {
                Log.e(TAG, "Error decoding image: " + e.getMessage());
            }
        }

        // Display detected count and match status
        detectedCountText.setText(detectedCount + " students detected");

        if (isMatch) {
            // Match - Green UI
            matchStatusText.setText("Match");
            matchStatusText.setTextColor(getResources().getColor(R.color.successGreen));
            detectedCountText.setTextColor(getResources().getColor(R.color.successGreen));
            resultCard.setCardBackgroundColor(getResources().getColor(R.color.successGreenLight));
        } else {
            // Mismatch - Red UI
            matchStatusText.setText("Mismatch");
            matchStatusText.setTextColor(getResources().getColor(R.color.errorRed));
            detectedCountText.setTextColor(getResources().getColor(R.color.errorRed));
            resultCard.setCardBackgroundColor(getResources().getColor(R.color.errorRedLight));

            // Show discrepancy dialog
            showDiscrepancyDialog();
        }
    }

    private void showDiscrepancyDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Discrepancy")
                .setMessage("Students detected: " + detectedCount + "\n" +
                        "Students marked: " + totalStudents + "\n\n" +
                        "The number of detected students does not match the number of students marked in the attendance sheet.")
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void setupListeners() {
        retakeButton.setOnClickListener(v -> {
            // Go back to camera to retake photo
            finish(); // This will go back to AttendanceCameraActivity
        });

        saveButton.setOnClickListener(v -> {
            if (isMatch) {
                saveAttendanceSession();
            } else {
                // Ask for confirmation before saving mismatch
                new AlertDialog.Builder(this, R.style.AlertDialogTheme)
                        .setTitle("Save Attendance?")
                        .setMessage("There is a discrepancy between detected and expected students. Do you still want to save this session?")
                        .setPositiveButton("Save Anyway", (dialog, which) -> {
                            saveAttendanceSession();
                        })
                        .setNegativeButton("Cancel", (dialog, which) -> {
                            dialog.dismiss();
                        })
                        .show();
            }
        });
    }

    private void saveAttendanceSession() {
        // Create attendance session object
        AttendanceSession session = new AttendanceSession();
        session.setUserId(userId);
        session.setUserName(userName);
        session.setTimestamp(System.currentTimeMillis());
        session.setTotalStudents(totalStudents);
        session.setDetectedCount(detectedCount);
        session.setMatch(isMatch);
        session.setImageBase64(imageBase64);
        session.setStudentList(studentList);

        // Save to Firebase
        firebaseHelper.saveAttendanceSession(session, new FirebaseHelper.AuthCallback() {
            @Override
            public void onSuccess(String sessionId) {
                Log.d(TAG, "Attendance session saved: " + sessionId);
                Toast.makeText(AttendanceResultActivity.this,
                        "Attendance saved successfully!",
                        Toast.LENGTH_SHORT).show();

                // Navigate back to MainActivity
                navigateToMain();
            }

            @Override
            public void onFailure(String error) {
                Log.e(TAG, "Failed to save attendance: " + error);
                Toast.makeText(AttendanceResultActivity.this,
                        "Failed to save: " + error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void navigateToMain() {
        Intent intent = new Intent(AttendanceResultActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
