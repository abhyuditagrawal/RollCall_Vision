package com.vision.rollcall_vision;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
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
    private Button retakeButton, continueButton;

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

        firebaseHelper = new FirebaseHelper();

        initViews();

        getDataFromIntent();

        displayResults();

        setupListeners();
    }

    private void initViews() {
        classPhotoImageView = findViewById(R.id.classPhotoImageView);
        detectedCountText = findViewById(R.id.detectedCountText);
        matchStatusText = findViewById(R.id.matchStatusText);
        resultCard = findViewById(R.id.resultCard);
        retakeButton = findViewById(R.id.retakeButton);
        continueButton = findViewById(R.id.saveButton);
    }

    private void getDataFromIntent() {
        Intent intent = getIntent();

        studentList = intent.getParcelableArrayListExtra("student_list");
        detectedCount = intent.getIntExtra("detected_count", 0);
        imageBase64 = intent.getStringExtra("image_base64");

        SessionManager sessionManager = new SessionManager(this);
        User currentUser = sessionManager.getCurrentUser();
        if (currentUser != null) {
            userId = currentUser.getId();
            userName = currentUser.getName();
        }

        if (studentList != null) {
            totalStudents = studentList.size();
        }

        isMatch = (detectedCount == totalStudents);

        Log.d(TAG, "Total: " + totalStudents + ", Detected: " + detectedCount + ", Match: " + isMatch);
    }

    private void displayResults() {
        if (imageBase64 != null && !imageBase64.isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(imageBase64, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                classPhotoImageView.setImageBitmap(bitmap);
            } catch (Exception e) {
                Log.e(TAG, "Error decoding image: " + e.getMessage());
            }
        }

        detectedCountText.setText("Detected: " + detectedCount + " / Total: " + totalStudents);

        if (isMatch) {
            matchStatusText.setText("✓ Perfect Match!");
            matchStatusText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            resultCard.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
        } else {
            matchStatusText.setText("✗ Mismatch - Manual Review Required");
            matchStatusText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            resultCard.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
        }
    }

    private void setupListeners() {
        retakeButton.setOnClickListener(v -> {
            finish();
        });

        continueButton.setOnClickListener(v -> {
            navigateToReviewScreen();
        });
    }

    private void navigateToReviewScreen() {
        Intent intent = getIntent();

        Intent reviewIntent = new Intent(this, AttendanceReviewActivity.class);

        reviewIntent.putParcelableArrayListExtra("student_list", new ArrayList<>(studentList));
        reviewIntent.putExtra("is_match", isMatch);
        reviewIntent.putExtra("total_students", totalStudents);
        reviewIntent.putExtra("detected_count", detectedCount);
        reviewIntent.putExtra("image_base64", imageBase64);
        reviewIntent.putExtra("user_id", userId);
        reviewIntent.putExtra("user_name", userName);

        reviewIntent.putExtra("lecture_course", intent.getStringExtra("lecture_course"));
        reviewIntent.putExtra("lecture_time", intent.getStringExtra("lecture_time"));
        reviewIntent.putExtra("lecture_room", intent.getStringExtra("lecture_room"));
        reviewIntent.putExtra("lecture_instructor", intent.getStringExtra("lecture_instructor"));

        startActivity(reviewIntent);
        finish();
    }
}
