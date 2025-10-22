package com.vision.rollcall_vision;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ManualTimetableActivity extends AppCompatActivity {

    private ChipGroup dayChipGroup;
    private RecyclerView scheduleRecyclerView;
    private FloatingActionButton addLectureButton;
    private Button saveTimetableButton;

    private ScheduleAdapter scheduleAdapter;
    private Map<String, List<ScheduleItem>> weekSchedule;
    private String currentDay = "Monday";

    private DatabaseHelper databaseHelper;
    private FirebaseHelper firebaseHelper;
    private SessionManager sessionManager;

    private String userId;
    private String userEmail;
    private String userName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_timetable);

        // Get user data
        userId = getIntent().getStringExtra("user_id");
        userEmail = getIntent().getStringExtra("user_email");
        userName = getIntent().getStringExtra("user_name");

        // Initialize helpers
        databaseHelper = new DatabaseHelper(this);
        firebaseHelper = new FirebaseHelper();
        sessionManager = new SessionManager(this);

        // Initialize week schedule
        weekSchedule = new HashMap<>();
        initializeWeekSchedule();

        // Initialize views
        initViews();

        // Setup listeners
        setupListeners();

        // Setup swipe to delete
        setupSwipeToDelete();
    }

    private void initViews() {
        dayChipGroup = findViewById(R.id.dayChipGroup);
        scheduleRecyclerView = findViewById(R.id.scheduleRecyclerView);
        addLectureButton = findViewById(R.id.addLectureButton);
        saveTimetableButton = findViewById(R.id.saveTimetableButton);

        // Setup RecyclerView
        scheduleRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        scheduleAdapter = new ScheduleAdapter(weekSchedule.get(currentDay));
        scheduleRecyclerView.setAdapter(scheduleAdapter);
    }

    private void initializeWeekSchedule() {
        String[] days = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"};
        for (String day : days) {
            weekSchedule.put(day, new ArrayList<>());
        }
    }

    private void setupListeners() {
        // Day selection
        dayChipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            Chip selectedChip = findViewById(checkedId);
            if (selectedChip != null) {
                currentDay = selectedChip.getText().toString();
                scheduleAdapter.updateSchedule(weekSchedule.get(currentDay));
            }
        });

        // Add lecture button
        addLectureButton.setOnClickListener(v -> showAddLectureDialog());

        // Save timetable button
        saveTimetableButton.setOnClickListener(v -> saveTimetable());
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                List<ScheduleItem> currentSchedule = weekSchedule.get(currentDay);

                currentSchedule.remove(position);
                scheduleAdapter.notifyItemRemoved(position);

                Toast.makeText(ManualTimetableActivity.this, "Lecture removed", Toast.LENGTH_SHORT).show();
            }
        };

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(simpleCallback);
        itemTouchHelper.attachToRecyclerView(scheduleRecyclerView);
    }

    private void showAddLectureDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_lecture, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        // Get views from dialog
        TextInputEditText timeEditText = dialogView.findViewById(R.id.timeEditText);
        TextInputEditText subjectEditText = dialogView.findViewById(R.id.subjectEditText);
        TextInputEditText roomEditText = dialogView.findViewById(R.id.roomEditText);
        TextInputEditText teacherEditText = dialogView.findViewById(R.id.teacherEditText);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button addButton = dialogView.findViewById(R.id.addButton);

        // Time picker
        timeEditText.setOnClickListener(v -> showTimePicker(timeEditText));

        // Cancel button
        cancelButton.setOnClickListener(v -> dialog.dismiss());

        // Add button
        addButton.setOnClickListener(v -> {
            String time = timeEditText.getText().toString().trim();
            String subject = subjectEditText.getText().toString().trim();
            String room = roomEditText.getText().toString().trim();
            String teacher = teacherEditText.getText().toString().trim();

            if (time.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, "Time and Subject are required", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create new schedule item
            ScheduleItem newItem = new ScheduleItem(currentDay, time, subject, room);
            if (!teacher.isEmpty()) {
                newItem.setTeacher(teacher);
            }

            // Add to current day's schedule
            weekSchedule.get(currentDay).add(newItem);
            scheduleAdapter.notifyItemInserted(weekSchedule.get(currentDay).size() - 1);

            Toast.makeText(this, "Lecture added to " + currentDay, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.show();
    }

    private void showTimePicker(TextInputEditText timeEditText) {
        int startHour = 9, startMinute = 0;

        TimePickerDialog startTimePicker = new TimePickerDialog(this, R.style.AlertDialogTheme,
                (view, hourOfDay, minute) -> {
                    String startTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);

                    // Show end time picker
                    TimePickerDialog endTimePicker = new TimePickerDialog(this, R.style.AlertDialogTheme,
                            (view2, endHour, endMinute) -> {
                                String endTime = String.format(Locale.getDefault(), "%02d:%02d", endHour, endMinute);
                                timeEditText.setText(startTime + "-" + endTime);
                            }, hourOfDay + 1, minute, true);
                    endTimePicker.setTitle("Select End Time");
                    endTimePicker.show();
                }, startHour, startMinute, true);

        startTimePicker.setTitle("Select Start Time");
        startTimePicker.show();
    }

    private void saveTimetable() {
        // Collect all schedule items
        List<ScheduleItem> allItems = new ArrayList<>();
        for (List<ScheduleItem> daySchedule : weekSchedule.values()) {
            allItems.addAll(daySchedule);
        }

        if (allItems.isEmpty()) {
            Toast.makeText(this, "Please add at least one lecture", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to local database
        databaseHelper.saveScheduleItems(allItems);

        // Convert to JSON for Firebase
        String scheduleJson = convertScheduleToJson(allItems);

        // Save to Firebase
        firebaseHelper.saveTimetable(userId, "", scheduleJson, new FirebaseHelper.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String id) {
                Toast.makeText(ManualTimetableActivity.this, "Timetable saved successfully!", Toast.LENGTH_SHORT).show();

                // Navigate to MainActivity
                Intent intent = new Intent(ManualTimetableActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(ManualTimetableActivity.this, "Error saving: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String convertScheduleToJson(List<ScheduleItem> items) {
        StringBuilder json = new StringBuilder("{\"success\":true,\"schedule\":[");

        for (int i = 0; i < items.size(); i++) {
            ScheduleItem item = items.get(i);
            json.append("{");
            json.append("\"day\":\"").append(item.getDay()).append("\",");
            json.append("\"time\":\"").append(item.getTime()).append("\",");
            json.append("\"subject\":\"").append(item.getSubject()).append("\",");
            json.append("\"room\":\"").append(item.getRoom()).append("\"");
            if (item.getTeacher() != null && !item.getTeacher().isEmpty()) {
                json.append(",\"teacher\":\"").append(item.getTeacher()).append("\"");
            }
            json.append("}");
            if (i < items.size() - 1) {
                json.append(",");
            }
        }

        json.append("]}");
        return json.toString();
    }
}
