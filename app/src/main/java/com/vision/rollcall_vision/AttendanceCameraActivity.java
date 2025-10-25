package com.vision.rollcall_vision;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AttendanceCameraActivity extends AppCompatActivity {

    private static final String TAG = "AttendanceCamera";

    private Button takePhotoButton;
    private Button photoLibraryButton;
    private ProgressBar progressBar;
    private ArrayList<Student> studentList;

    // PyTorch student detector
    private StudentDetector studentDetector;

    // Activity Result Launchers
    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> storagePermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_camera);

        // Get student list from intent (optional now)
        studentList = getIntent().getParcelableArrayListExtra("student_list");

        // If no student list provided, create a default one
        if (studentList == null || studentList.isEmpty()) {
            Log.d(TAG, "No student list provided, using default");
            studentList = new ArrayList<>();
            // Add some default students
            for (int i = 1; i <= 10; i++) {
                studentList.add(new Student("STU" + i, "Student " + i));
            }
        }

        // Initialize views
        takePhotoButton = findViewById(R.id.takePhotoButton);
        photoLibraryButton = findViewById(R.id.photoLibraryButton);
        // progressBar = findViewById(R.id.progressBar);  // Commented out - not using progressBar

        // Hide progress bar initially
        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }

        // Initialize PyTorch student detector
        initializeStudentDetector();

        // Initialize activity result launchers
        initializeActivityLaunchers();

        // Initialize permission launchers
        initializePermissionLaunchers();

        // Set button click listeners
        takePhotoButton.setOnClickListener(v -> handleTakePhoto());
        photoLibraryButton.setOnClickListener(v -> handlePhotoLibrary());
    }

    /**
     * Initialize PyTorch student detector
     */
    private void initializeStudentDetector() {
        try {
            studentDetector = new StudentDetector(this);
            Log.d(TAG, "Student detector initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing student detector", e);
            Toast.makeText(this, "Error loading detection model", Toast.LENGTH_SHORT).show();
        }
    }

    private void initializeActivityLaunchers() {
        // Camera launcher using TakePicturePreview
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                result -> {
                    if (result != null) {
                        processImage(result);
                    } else {
                        Log.d(TAG, "No image captured from camera");
                        Toast.makeText(this, "No image captured", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        // Gallery launcher using GetContent (modern approach)
        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                result -> {
                    if (result != null) {
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(
                                    getContentResolver(), result);
                            processImage(bitmap);
                        } catch (IOException e) {
                            Log.e(TAG, "Error loading image: " + e.getMessage());
                            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.d(TAG, "No image selected from gallery");
                    }
                }
        );
    }

    private void initializePermissionLaunchers() {
        // Camera permission launcher
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        openCamera();
                    } else {
                        showPermissionDeniedDialog("Camera");
                    }
                }
        );

        // Storage permission launcher
        storagePermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        openGallery();
                    } else {
                        showPermissionDeniedDialog("Storage");
                    }
                }
        );
    }

    private void handleTakePhoto() {
        if (checkCameraPermission()) {
            openCamera();
        } else {
            requestCameraPermission();
        }
    }

    private void handlePhotoLibrary() {
        if (checkStoragePermission()) {
            openGallery();
        } else {
            requestStoragePermission();
        }
    }

    private boolean checkCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean checkStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ uses READ_MEDIA_IMAGES
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            // Below Android 13 uses READ_EXTERNAL_STORAGE
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestCameraPermission() {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void requestStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            storagePermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            storagePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
        }
    }

    private void openCamera() {
        cameraLauncher.launch(null);
    }

    private void openGallery() {
        galleryLauncher.launch("image/*");
    }

    private void showPermissionDeniedDialog(String permissionType) {
        new AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage(permissionType + " permission is required to continue. Please enable it in settings.")
                .setPositiveButton("OK", (dialog, which) -> dialog.dismiss())
                .setNegativeButton("Cancel", (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .show();
    }


    private void processImage(Bitmap bitmap) {
        Log.d(TAG, "Processing captured image with PyTorch detection");

        // Show progress toast
        Toast.makeText(this, "Detecting students...", Toast.LENGTH_SHORT).show();

        // Disable buttons during processing
        takePhotoButton.setEnabled(false);
        photoLibraryButton.setEnabled(false);

        // Run detection in background thread
        new Thread(() -> {
            try {
                // Perform PyTorch student detection
                StudentDetector studentDetector = new StudentDetector(this);
                List<StudentDetector.DetectionResult> detections = studentDetector.detectStudents(bitmap);

                Log.d(TAG, "Detected " + detections.size() + " students");

                //  Resize bitmap to reduce size (800x600 max)
                int maxWidth = 800;
                int maxHeight = 600;

                float scale = Math.min(
                        (float) maxWidth / bitmap.getWidth(),
                        (float) maxHeight / bitmap.getHeight()
                );

                int newWidth = Math.round(bitmap.getWidth() * scale);
                int newHeight = Math.round(bitmap.getHeight() * scale);

                Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);

                // Draw bounding boxes on resized image
                Bitmap annotatedBitmap = studentDetector.drawBoundingBoxes(resizedBitmap, detections);

                //  Convert bitmap to Base64 with lower quality (50%)
                String imageBase64 = bitmapToBase64Custom(annotatedBitmap, 50);

                //  Use student list from Intent - mark all as absent initially
                if (studentList != null && !studentList.isEmpty()) {
                    for (Student student : studentList) {
                        student.setPresent(false); // User will manually mark
                    }
                }

                // Get lecture info from intent
                Intent currentIntent = getIntent();
                String lectureCourse = currentIntent.getStringExtra("lecture_course");
                String lectureTime = currentIntent.getStringExtra("lecture_time");
                String lectureRoom = currentIntent.getStringExtra("lecture_room");
                String lectureInstructor = currentIntent.getStringExtra("lecture_instructor");

                // Navigate to result screen
                runOnUiThread(() -> {
                    Intent intent = new Intent(AttendanceCameraActivity.this, AttendanceResultActivity.class);
                    intent.putParcelableArrayListExtra("student_list", studentList);
                    intent.putExtra("detected_count", detections.size()); // Actual detection count
                    intent.putExtra("image_base64", imageBase64);

                    // Pass lecture info
                    intent.putExtra("lecture_course", lectureCourse);
                    intent.putExtra("lecture_time", lectureTime);
                    intent.putExtra("lecture_room", lectureRoom);
                    intent.putExtra("lecture_instructor", lectureInstructor);

                    startActivity(intent);
                    finish();
                });

                // Release detector
                studentDetector.release();

            } catch (Exception e) {
                Log.e(TAG, "Error processing image", e);
                runOnUiThread(() -> {
                    takePhotoButton.setEnabled(true);
                    photoLibraryButton.setEnabled(true);
                    Toast.makeText(this, "Error detecting students: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }


    private String bitmapToBase64Custom(Bitmap bitmap, int quality) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Release PyTorch model resources
        if (studentDetector != null) {
            studentDetector.release();
            studentDetector = null;
        }
    }
}
