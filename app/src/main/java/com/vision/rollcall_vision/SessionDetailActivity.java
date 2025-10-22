package com.vision.rollcall_vision;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.apache.poi.ss.usermodel.Cell;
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
        exportButton.setOnClickListener(v -> exportToExcel());
        deleteButton.setOnClickListener(v -> showDeleteConfirmation());
    }

    private void exportToExcel() {
        try {
            // Create workbook
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("Attendance");

            // Header row
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Student ID");
            headerRow.createCell(1).setCellValue("Student Name");
            headerRow.createCell(2).setCellValue("Status");

            // Data rows
            int rowNum = 1;
            for (Student student : session.getStudentList()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(student.getStudentId());
                row.createCell(1).setCellValue(student.getName());
                row.createCell(2).setCellValue(student.isPresent() ? "Present" : "Absent");
            }

            // Auto-size columns
            for (int i = 0; i < 3; i++) {
                sheet.autoSizeColumn(i);
            }

            // Save file
            String fileName = "Attendance_" + System.currentTimeMillis() + ".xlsx";
            File file = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName);
            FileOutputStream outputStream = new FileOutputStream(file);
            workbook.write(outputStream);
            outputStream.close();
            workbook.close();

            // Share file
            shareExcelFile(file);

            Toast.makeText(this, "Exported successfully!", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void shareExcelFile(File file) {
        Uri fileUri = FileProvider.getUriForFile(
                this,
                getApplicationContext().getPackageName() + ".fileprovider",
                file
        );

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(shareIntent, "Share Attendance"));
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
                        deleteButton.setText("Delete Session");
                        Toast.makeText(SessionDetailActivity.this,
                                "Delete failed: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
