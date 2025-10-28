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

        firebaseHelper = new FirebaseHelper();

        initViews();

        getIntentData();

        setupUI();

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
        countText.setText("Detected: " + detectedCount + " / Total: " + totalStudents);

        if (isMatch) {
            statusText.setText("✓ Match - All Present");
            statusText.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            instructionText.setText("All students marked present. Tap any student to mark them absent.");

            for (Student student : studentList) {
                student.setPresent(true);
            }
        } else {
            statusText.setText("✗ Mismatch - Review Required");
            statusText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            instructionText.setText("Please manually mark who is present by tapping on their names.");

            for (Student student : studentList) {
                student.setPresent(false);
            }
        }

        reviewAdapter = new AttendanceReviewAdapter(studentList, new AttendanceReviewAdapter.OnStudentClickListener() {
            @Override
            public void onStudentClicked(Student student, int position) {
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
        Intent intent = getIntent();
        String lectureCourse = intent.getStringExtra("lecture_course");
        String lectureTime = intent.getStringExtra("lecture_time");
        String lectureRoom = intent.getStringExtra("lecture_room");
        String lectureInstructor = intent.getStringExtra("lecture_instructor");

        AttendanceSession session = new AttendanceSession(
                userId,
                userName != null ? userName : "Unknown",
                System.currentTimeMillis(),
                totalStudents,
                detectedCount,
                isMatch,
                imageBase64,
                new ArrayList<>(studentList)
        );

        session.setLectureCourse(lectureCourse);
        session.setLectureTime(lectureTime);
        session.setLectureRoom(lectureRoom);
        session.setLectureInstructor(lectureInstructor);

        saveAttendanceButton.setEnabled(false);
        saveAttendanceButton.setText("Saving...");

        firebaseHelper.saveAttendanceSession(session, new FirebaseHelper.OnSaveListener() {
            @Override
            public void onSuccess() {
                Toast.makeText(AttendanceReviewActivity.this,
                        "Attendance saved successfully!", Toast.LENGTH_SHORT).show();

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
        finish();
    }
}
