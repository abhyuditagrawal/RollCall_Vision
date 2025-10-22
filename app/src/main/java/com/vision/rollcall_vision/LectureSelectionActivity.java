package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class LectureSelectionActivity extends AppCompatActivity {

    private RecyclerView lecturesRecyclerView;
    private TextView emptyText;
    private LectureAdapter lectureAdapter;
    private DatabaseHelper databaseHelper;
    private List<ScheduleItem> todayLectures;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lecture_selection);

        // Initialize views
        lecturesRecyclerView = findViewById(R.id.lecturesRecyclerView);
        emptyText = findViewById(R.id.emptyText);

        // Initialize database helper
        databaseHelper = new DatabaseHelper(this);
        todayLectures = new ArrayList<>();

        // Setup RecyclerView
        lecturesRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Load today's lectures
        loadTodayLectures();
    }

    private void loadTodayLectures() {
        // Get current day
        Calendar calendar = Calendar.getInstance();
        int dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);
        String currentDay = getDayName(dayOfWeek);

        // Get all schedule items for today
        List<ScheduleItem> allSchedules = databaseHelper.getAllSchedules();

        for (ScheduleItem item : allSchedules) {
            if (item.getDay().equalsIgnoreCase(currentDay)) {
                todayLectures.add(item);
            }
        }

        if (todayLectures.isEmpty()) {
            emptyText.setVisibility(View.VISIBLE);
            lecturesRecyclerView.setVisibility(View.GONE);
            emptyText.setText("No lectures scheduled for today");
        } else {
            emptyText.setVisibility(View.GONE);
            lecturesRecyclerView.setVisibility(View.VISIBLE);

            // Setup adapter with click listener
            lectureAdapter = new LectureAdapter(todayLectures, this::onLectureSelected);
            lecturesRecyclerView.setAdapter(lectureAdapter);
        }
    }

    private void onLectureSelected(ScheduleItem selectedLecture) {
        // Pass selected lecture to RosterUploadActivity
        Intent intent = new Intent(this, RosterUploadActivity.class);
        intent.putExtra("lecture_course", selectedLecture.getCourse());
        intent.putExtra("lecture_time", selectedLecture.getTime());
        intent.putExtra("lecture_room", selectedLecture.getRoom());
        intent.putExtra("lecture_instructor", selectedLecture.getInstructor());
        startActivity(intent);
    }

    private String getDayName(int dayOfWeek) {
        switch (dayOfWeek) {
            case Calendar.MONDAY:
                return "Monday";
            case Calendar.TUESDAY:
                return "Tuesday";
            case Calendar.WEDNESDAY:
                return "Wednesday";
            case Calendar.THURSDAY:
                return "Thursday";
            case Calendar.FRIDAY:
                return "Friday";
            case Calendar.SATURDAY:
                return "Saturday";
            case Calendar.SUNDAY:
                return "Sunday";
            default:
                return "Monday";
        }
    }
}
