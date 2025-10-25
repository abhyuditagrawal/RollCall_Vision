package com.vision.rollcall_vision;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SessionDetailActivity extends AppCompatActivity {

    private static final int STORAGE_PERMISSION_CODE = 100;

    private TextView dateText, timeText, courseText, roomText, instructorText;
    private TextView totalStudentsText, detectedCountText, statusText;
    private ImageView sessionImage;
    private RecyclerView studentListRecycler;
    private LinearLayout statusContainer;
    private Button exportButton, deleteButton;

    private AttendanceSession session;
    private FirebaseHelper firebaseHelper;
    private StudentListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_detail);

        // Get session from intent
        session = getIntent().getParcelableExtra("session");
        if (session == null) {
            Toast.makeText(this, "Error loading session", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize
        firebaseHelper = new FirebaseHelper();
        initializeViews();
        displaySessionData();
        setupButtons();
    }

    private void initializeViews() {
        dateText = findViewById(R.id.dateText);
        timeText = findViewById(R.id.timeText);
        courseText = findViewById(R.id.courseText);
        roomText = findViewById(R.id.roomText);
        instructorText = findViewById(R.id.instructorText);
        totalStudentsText = findViewById(R.id.totalStudentsText);
        detectedCountText = findViewById(R.id.detectedCountText);
        statusText = findViewById(R.id.statusText);
        sessionImage = findViewById(R.id.sessionImage);
        studentListRecycler = findViewById(R.id.studentListRecycler);
        statusContainer = findViewById(R.id.statusContainer);
        exportButton = findViewById(R.id.exportButton);
        deleteButton = findViewById(R.id.deleteButton);
    }

    private void displaySessionData() {
        // Format date and time
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        Date date = new Date(session.getTimestamp());

        dateText.setText(dateFormat.format(date));
        timeText.setText(timeFormat.format(date));

        // Lecture info
        courseText.setText(session.getLectureCourse() != null ?
                session.getLectureCourse() : "N/A");
        roomText.setText("Room: " + (session.getLectureRoom() != null ?
                session.getLectureRoom() : "N/A"));
        instructorText.setText(session.getLectureInstructor() != null ?
                session.getLectureInstructor() : "N/A");

        // Attendance counts
        totalStudentsText.setText(String.valueOf(session.getTotalStudents()));
        detectedCountText.setText(String.valueOf(session.getDetectedCount()));

        // Status
        if (session.isMatch()) {
            statusText.setText("Match");
            statusText.setTextColor(getResources().getColor(R.color.successGreen, null));
            statusContainer.setBackgroundColor(getResources().getColor(R.color.successGreenLight, null));
        } else {
            statusText.setText("Mismatch");
            statusText.setTextColor(getResources().getColor(R.color.errorRed, null));
            statusContainer.setBackgroundColor(getResources().getColor(R.color.errorRedLight, null));
        }

        // Load image
        if (session.getImageBase64() != null && !session.getImageBase64().isEmpty()) {
            try {
                byte[] decodedBytes = Base64.decode(session.getImageBase64(), Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
                sessionImage.setImageBitmap(bitmap);
            } catch (Exception e) {
                sessionImage.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        }

        // Student list
        if (session.getStudentList() != null && !session.getStudentList().isEmpty()) {
            studentListRecycler.setLayoutManager(new LinearLayoutManager(this));
            adapter = new StudentListAdapter(session.getStudentList());
            studentListRecycler.setAdapter(adapter);
        }
    }

    private void setupButtons() {
        exportButton.setOnClickListener(v -> checkPermissionAndExport());
        deleteButton.setOnClickListener(v -> showDeleteConfirmation());
    }

    /**
     * Check storage permission and export
     */
    private void checkPermissionAndExport() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+ doesn't need WRITE_EXTERNAL_STORAGE for app-specific directories
            exportToExcel();
        } else if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            // Request permission for Android 9 and below
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    STORAGE_PERMISSION_CODE);
        } else {
            // Permission already granted
            exportToExcel();
        }
    }
    private void exportToExcel() {
        try {
            // Show loading
            exportButton.setEnabled(false);
            exportButton.setText("Exporting...");

            // Create workbook
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Attendance");

            // Create header row with styling
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Roll Number");
            headerRow.createCell(1).setCellValue("Student Name");
            headerRow.createCell(2).setCellValue("Status");
            headerRow.createCell(3).setCellValue("Timestamp");

            // Add student data
            int rowNum = 1;
            if (session.getStudentList() != null && !session.getStudentList().isEmpty()) {
                SimpleDateFormat timestampFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
                String timestamp = timestampFormat.format(new Date(session.getTimestamp()));

                for (Student student : session.getStudentList()) {
                    Row row = sheet.createRow(rowNum++);
                    row.createCell(0).setCellValue(student.getStudentId() != null ? student.getStudentId() : "N/A");
                    row.createCell(1).setCellValue(student.getName() != null ? student.getName() : "Unknown");
                    row.createCell(2).setCellValue(student.isPresent() ? "Present" : "Absent");
                    row.createCell(3).setCellValue(timestamp);
                }
            }

            // REMOVED: Auto-size columns (causes crash on Android)
            // for (int i = 0; i < 4; i++) {
            //     sheet.autoSizeColumn(i);
            // }

            // INSTEAD: Set fixed column widths (works on Android)
            sheet.setColumnWidth(0, 4000);  // Roll Number column
            sheet.setColumnWidth(1, 6000);  // Student Name column
            sheet.setColumnWidth(2, 3000);  // Status column
            sheet.setColumnWidth(3, 5000);  // Timestamp column

            // Create filename with course name and timestamp
            String courseName = session.getLectureCourse() != null ?
                    session.getLectureCourse().replaceAll("[^a-zA-Z0-9]", "_") : "Attendance";
            SimpleDateFormat fileNameFormat = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            String fileName = "Attendance_" + courseName + "_" + fileNameFormat.format(new Date(session.getTimestamp())) + ".xlsx";

            // Save file to app-specific external directory (no permission needed on Android 10+)
            File file = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName);

            FileOutputStream outputStream = new FileOutputStream(file);
            workbook.write(outputStream);
            outputStream.close();
            workbook.close();

            // Reset button
            exportButton.setEnabled(true);
            exportButton.setText("EXPORT TO EXCEL");

            // Show success and offer to share
            Toast.makeText(this, "Exported successfully!", Toast.LENGTH_SHORT).show();
            shareExcelFile(file);

        } catch (Exception e) {
            e.printStackTrace();
            exportButton.setEnabled(true);
            exportButton.setText("EXPORT TO EXCEL");
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


    /**
     * Share Excel file using Android share sheet
     */
    private void shareExcelFile(File file) {
        try {
            Uri fileUri = FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".fileprovider",
                    file
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Attendance Report - " + session.getLectureCourse());
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(shareIntent, "Share Attendance Report"));
        } catch (Exception e) {
            Toast.makeText(this, "File saved at: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == STORAGE_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                exportToExcel();
            } else {
                Toast.makeText(this, "Storage permission denied. Cannot export.", Toast.LENGTH_SHORT).show();
            }
        }
    }
    private void showDeleteConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Session")
                .setMessage("Are you sure you want to delete this attendance session? This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteSession())
                .setNegativeButton("Cancel", null)
                .show();
    }
    private void deleteSession() {
        if (session.getSessionId() == null) {
            Toast.makeText(this, "Cannot delete session", Toast.LENGTH_SHORT).show();
            return;
        }

        deleteButton.setEnabled(false);
        deleteButton.setText("Deleting...");

        firebaseHelper.deleteAttendanceSession(session.getSessionId(),
                new FirebaseHelper.OnSaveListener() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(SessionDetailActivity.this,
                                "Session deleted successfully", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String error) {
                        deleteButton.setEnabled(true);
                        deleteButton.setText("DELETE SESSION");
                        Toast.makeText(SessionDetailActivity.this,
                                "Delete failed: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
