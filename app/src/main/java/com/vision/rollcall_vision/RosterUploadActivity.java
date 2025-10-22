package com.vision.rollcall_vision;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class RosterUploadActivity extends AppCompatActivity {

    private static final String TAG = "RosterUploadActivity";

    private CardView uploadRosterCard;
    private TextView rosterStatusText, headerTitle, headerSubtitle, instructionText;
    private Button continueButton;

    private String userId;
    private String userName;
    private Uri selectedExcelUri;
    private List<Student> studentList;
    private int totalStudents = 0;

    private ActivityResultLauncher<String> filePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_roster_upload);

        // Get user data from intent
        userId = getIntent().getStringExtra("user_id");
        userName = getIntent().getStringExtra("user_name");

        // Initialize views
        initViews();

        // Setup file picker
        setupFilePicker();

        // Setup listeners
        setupListeners();
    }

    private void initViews() {
        uploadRosterCard = findViewById(R.id.uploadRosterCard);
        rosterStatusText = findViewById(R.id.rosterStatusText);
        continueButton = findViewById(R.id.continueButton);
        headerTitle = findViewById(R.id.headerTitle);
        headerSubtitle = findViewById(R.id.headerSubtitle);
        instructionText = findViewById(R.id.instructionText);

        // Set header text
        headerTitle.setText("Roster");
        headerSubtitle.setText("Mapping Columns");
        instructionText.setText("Specify the corresponding columns in the Excel file.");

        // Initially disable continue button
        continueButton.setEnabled(false);
        continueButton.setAlpha(0.5f);
    }

    private void setupFilePicker() {
        filePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                result -> {
                    if (result != null) {
                        selectedExcelUri = result;
                        Log.d(TAG, "Excel file selected: " + result.toString());
                        showColumnMappingDialog();
                    }
                }
        );
    }

    private void setupListeners() {
        uploadRosterCard.setOnClickListener(v -> {
            // Launch file picker for Excel files
            filePickerLauncher.launch("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        });

        continueButton.setOnClickListener(v -> {
            if (studentList.isEmpty()) {
                Toast.makeText(this, "Please upload a roster file first", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get lecture info from intent
            Intent currentIntent = getIntent();
            String lectureCourse = currentIntent.getStringExtra("lecture_course");
            String lectureTime = currentIntent.getStringExtra("lecture_time");
            String lectureRoom = currentIntent.getStringExtra("lecture_room");
            String lectureInstructor = currentIntent.getStringExtra("lecture_instructor");

            Intent intent = new Intent(this, AttendanceCameraActivity.class);
            intent.putParcelableArrayListExtra("student_list", new ArrayList<>(studentList));

            // Pass lecture info
            intent.putExtra("lecture_course", lectureCourse);
            intent.putExtra("lecture_time", lectureTime);
            intent.putExtra("lecture_room", lectureRoom);
            intent.putExtra("lecture_instructor", lectureInstructor);

            startActivity(intent);
        });

    }

    private void showColumnMappingDialog() {
        // For now, we'll use default mapping: Column A = ID, Column B = Name
        // You can enhance this later with a custom dialog for column selection
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Column Mapping")
                .setMessage("The app will use:\n\n" +
                        "Column A: Student ID\n" +
                        "Column B: Student Name\n\n" +
                        "Make sure your Excel file follows this format.")
                .setPositiveButton("Parse File", (dialog, which) -> {
                    parseExcelFile();
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                })
                .show();
    }

    private void parseExcelFile() {
        try {
            InputStream inputStream = getContentResolver().openInputStream(selectedExcelUri);
            Workbook workbook = new XSSFWorkbook(inputStream);
            Sheet sheet = workbook.getSheetAt(0);

            studentList = new ArrayList<>();

            // Skip header row, start from row 1
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Cell idCell = row.getCell(0);
                    Cell nameCell = row.getCell(1);

                    if (idCell != null && nameCell != null) {
                        String studentId = getCellValueAsString(idCell);
                        String studentName = getCellValueAsString(nameCell);

                        if (!studentId.isEmpty() && !studentName.isEmpty()) {
                            Student student = new Student(studentId, studentName);
                            studentList.add(student);
                        }
                    }
                }
            }

            totalStudents = studentList.size();
            workbook.close();
            inputStream.close();

            Log.d(TAG, "Parsed " + totalStudents + " students from Excel");

            // Update UI
            runOnUiThread(() -> {
                rosterStatusText.setText("✓ " + totalStudents + " students loaded");
                rosterStatusText.setTextColor(getResources().getColor(R.color.successGreen));
                continueButton.setEnabled(true);
                continueButton.setAlpha(1.0f);
                Toast.makeText(this, "Roster loaded successfully!", Toast.LENGTH_SHORT).show();
            });

        } catch (Exception e) {
            Log.e(TAG, "Error parsing Excel file: " + e.getMessage());
            runOnUiThread(() -> {
                Toast.makeText(this, "Error reading Excel file: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        }
    }

    private String getCellValueAsString(Cell cell) {
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                return String.valueOf((int) cell.getNumericCellValue());
            default:
                return "";
        }
    }

    private void navigateToCamera() {
        Intent intent = new Intent(RosterUploadActivity.this, AttendanceCameraActivity.class);
        intent.putExtra("user_id", userId);
        intent.putExtra("user_name", userName);
        intent.putExtra("total_students", totalStudents);
        intent.putParcelableArrayListExtra("student_list", new ArrayList<>(studentList));
        startActivity(intent);
        finish(); // Finish this activity so back button doesn't return here
    }
}
