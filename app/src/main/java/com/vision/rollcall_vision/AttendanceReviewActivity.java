package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class AttendanceReviewActivity extends AppCompatActivity {

    private static final String TAG = "AttendanceReviewActivity";

    private TextView statusText, countText, instructionText;
    private RecyclerView studentRecyclerView;
    private Button saveAttendanceButton, retakeButton;

    private AttendanceReviewAdapter reviewAdapter;
    private List<Student> studentList;
    private boolean isMatch;
    private int totalStudents;
    private int detectedCount;
    private String imageBase64;
    private String userId;
    private String userName;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_review);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Initialize views
        initViews();

        // Get data from intent
        getIntentData();

        // Setup UI based on match/mismatch
        setupUI();

        // Setup listeners
        setupListeners();
    }

    private void initViews() {
        statusText = findViewById(R.id.statusText);
        countText = findViewById(R.id.countText);
        instructionText = findViewById(R.id.instructionText);
        studentRecyclerView = findViewById(R.id.studentRecyclerView);
        saveAttendanceButton = findViewById(R.id.saveAttendanceButton);
        retakeButton = findViewById(R.id.retakeButton);
    }

    private void getIntentData() {
        Intent intent = getIntent();
        studentList = intent.getParcelableArrayListExtra("student_list");
        isMatch = intent.getBooleanExtra("is_match", false);
        totalStudents = intent.getIntExtra("total_students", 0);
        detectedCount = intent.getIntExtra("detected_count", 0);
        imageBase64 = intent.getStringExtra("image_base64");
        userId = intent.getStringExtra("user_id");
        userName = intent.getStringExtra("user_name");

        if (studentList == null) {
            studentList = new ArrayList<>();
        }
    }

    private void setupUI() {
        // Show count
        countText.setText("Detected: " + detectedCount + " / Total: " + totalStudents);

        // Setup status and default attendance based on match/mismatch
        if (isMatch) {
            // MATCH - All students marked present (green) by default
            statusText.setText("✓ Match - All Present");
            statusText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            instructionText.setText("All students marked present. Tap any student to mark them absent.");

            // Mark all as present
            for (Student student : studentList) {
                student.setPresent(true);
            }
        } else {
            // MISMATCH - All students marked absent (red) by default
            statusText.setText("✗ Mismatch - Review Required");
            statusText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            instructionText.setText("Please manually mark who is present by tapping on their names.");

            // Mark all as absent
            for (Student student : studentList) {
                student.setPresent(false);
            }
        }

        // Setup RecyclerView
        reviewAdapter = new AttendanceReviewAdapter(studentList, new AttendanceReviewAdapter.OnStudentClickListener() {
            @Override
            public void onStudentClicked(Student student, int position) {
                // Toggle attendance
                student.setPresent(!student.isPresent());
                reviewAdapter.notifyItemChanged(position);

                Log.d(TAG, "Student " + student.getName() + " - Present: " + student.isPresent());
            }
        });

        studentRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        studentRecyclerView.setAdapter(reviewAdapter);
    }

    private void setupListeners() {
        saveAttendanceButton.setOnClickListener(v -> saveAttendance());
        retakeButton.setOnClickListener(v -> retakePhoto());
    }

    private void saveAttendance() {
        // Get lecture info from intent
        Intent intent = getIntent();
        String lectureCourse = intent.getStringExtra("lecture_course");
        String lectureTime = intent.getStringExtra("lecture_time");
        String lectureRoom = intent.getStringExtra("lecture_room");
        String lectureInstructor = intent.getStringExtra("lecture_instructor");

        // Create attendance session with current present/absent status
        AttendanceSession session = new AttendanceSession(
                userId,
                userName != null ? userName : "Unknown",
                System.currentTimeMillis(),
                totalStudents,
                detectedCount,
                isMatch,
                imageBase64,
                new ArrayList<>(studentList) // Use updated list with manual changes
        );

        // Set lecture info
        session.setLectureCourse(lectureCourse);
        session.setLectureTime(lectureTime);
        session.setLectureRoom(lectureRoom);
        session.setLectureInstructor(lectureInstructor);

        // Disable button and show loading
        saveAttendanceButton.setEnabled(false);
        saveAttendanceButton.setText("Saving...");

        // Save to Firebase
        firebaseHelper.saveAttendanceSession(session, new FirebaseHelper.OnSaveListener() {
            @Override
            public void onSuccess() {
                Toast.makeText(AttendanceReviewActivity.this,
                        "Attendance saved successfully!", Toast.LENGTH_SHORT).show();

                // Navigate to session detail or main activity
                Intent resultIntent = new Intent(AttendanceReviewActivity.this, MainActivity.class);
                resultIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(resultIntent);
                finish();
            }

            @Override
            public void onFailure(String error) {
                saveAttendanceButton.setEnabled(true);
                saveAttendanceButton.setText("Save Attendance");
                Toast.makeText(AttendanceReviewActivity.this,
                        "Error: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void retakePhoto() {
        // Go back to camera activity
        finish();
    }
}
