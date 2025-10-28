package com.vision.rollcall_vision;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AttendanceCameraActivity extends AppCompatActivity {
    private static final String TAG = "AttendanceCamera";

    private static final int MAX_PHOTOS = 10;

    private Button takePhotoButton;
    private Button photoLibraryButton;
    private Button continueButton;

    private TextView photoCountText;
    private RecyclerView photoGallery;
    private LinearLayout emptyState;

    private ArrayList<Student> studentList;

    private ArrayList<Bitmap> capturedBitmaps = new ArrayList<>();

    private StudentDetector studentDetector;

    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> storagePermissionLauncher;

    private PhotoGalleryAdapter photoAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_camera);

        studentList = getIntent().getParcelableArrayListExtra("student_list");

        if (studentList == null || studentList.isEmpty()) {
            Log.e(TAG, "No students found. Please upload roster first.");
            new AlertDialog.Builder(this)
                    .setTitle("No Student Roster")
                    .setMessage("Please upload your student roster (Excel file) first before taking attendance.")
                    .setPositiveButton("OK", (dialog, which) -> finish())
                    .setCancelable(false)
                    .show();
            return;
        }

        Log.d(TAG, "Loaded " + studentList.size() + " students for attendance");

        initializeViews();

        setupPhotoGallery();

        initializeStudentDetector();

        initializeActivityLaunchers();

        initializePermissionLaunchers();

        takePhotoButton.setOnClickListener(v -> handleTakePhoto());
        photoLibraryButton.setOnClickListener(v -> handlePhotoLibrary());
        continueButton.setOnClickListener(v -> processAllImages());

        continueButton.setVisibility(View.GONE);
        updatePhotoCount();
    }

    private void initializeViews() {
        takePhotoButton = findViewById(R.id.takePhotoButton);
        photoLibraryButton = findViewById(R.id.photoLibraryButton);
        continueButton = findViewById(R.id.continueButton);
        photoCountText = findViewById(R.id.photoCountText);
        photoGallery = findViewById(R.id.photoGallery);
        emptyState = findViewById(R.id.emptyState);
    }

    private void setupPhotoGallery() {
        photoAdapter = new PhotoGalleryAdapter(capturedBitmaps, this::removePhoto);
        photoGallery.setLayoutManager(new GridLayoutManager(this, 3));
        photoGallery.setAdapter(photoAdapter);
    }

    private void updatePhotoCount() {
        photoCountText.setText(String.format("%d/%d", capturedBitmaps.size(), MAX_PHOTOS));

        if (capturedBitmaps.size() > 0) {
            emptyState.setVisibility(View.GONE);
            photoGallery.setVisibility(View.VISIBLE);
            continueButton.setVisibility(View.VISIBLE);
        } else {
            emptyState.setVisibility(View.VISIBLE);
            photoGallery.setVisibility(View.GONE);
            continueButton.setVisibility(View.GONE);
        }

        takePhotoButton.setEnabled(capturedBitmaps.size() < MAX_PHOTOS);

        if (capturedBitmaps.size() >= MAX_PHOTOS) {
            takePhotoButton.setText("📷  Maximum Photos Reached");
        } else {
            takePhotoButton.setText("📷  Take Photo");
        }
    }

    private void removePhoto(int position) {
        if (position >= 0 && position < capturedBitmaps.size()) {
            capturedBitmaps.remove(position);
            photoAdapter.notifyItemRemoved(position);
            photoAdapter.notifyItemRangeChanged(position, capturedBitmaps.size());
            updatePhotoCount();
            Toast.makeText(this, "Photo removed", Toast.LENGTH_SHORT).show();
        }
    }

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
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                result -> {
                    if (result != null) {
                        addCapturedImage(result);
                    } else {
                        Log.d(TAG, "No image captured from camera");
                        Toast.makeText(this, "No image captured", Toast.LENGTH_SHORT).show();
                    }
                });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                result -> {
                    if (result != null) {
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), result);
                            addCapturedImage(bitmap);
                        } catch (IOException e) {
                            Log.e(TAG, "Error loading image: " + e.getMessage());
                            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.d(TAG, "No image selected from gallery");
                    }
                });
    }

    private void addCapturedImage(Bitmap bitmap) {
        if (capturedBitmaps.size() >= MAX_PHOTOS) {
            Toast.makeText(this, "Maximum " + MAX_PHOTOS + " photos reached", Toast.LENGTH_SHORT).show();
            return;
        }

        capturedBitmaps.add(bitmap);
        photoAdapter.notifyItemInserted(capturedBitmaps.size() - 1);
        updatePhotoCount();

        String message = capturedBitmaps.size() == 1
                ? "Photo captured! Take more or press Continue"
                : "Photo " + capturedBitmaps.size() + " captured!";
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void processAllImages() {
        if (capturedBitmaps.isEmpty()) {
            Toast.makeText(this, "Please capture at least one photo", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Processing " + capturedBitmaps.size() + " images");
        Toast.makeText(this, "Detecting students from all photos...", Toast.LENGTH_SHORT).show();

        takePhotoButton.setEnabled(false);
        photoLibraryButton.setEnabled(false);
        continueButton.setEnabled(false);

        new Thread(() -> {
            try {
                int totalDetections = 0;
                List<StudentDetector.DetectionResult> allDetections = new ArrayList<>();

                for (int i = 0; i < capturedBitmaps.size(); i++) {
                    Bitmap bitmap = capturedBitmaps.get(i);
                    List<StudentDetector.DetectionResult> detections = studentDetector.detectStudents(bitmap);
                    totalDetections += detections.size();
                    allDetections.addAll(detections);

                    int imageNum = i + 1;
                    int detectionCount = detections.size();
                    Log.d(TAG, "Image " + imageNum + ": " + detectionCount + " students detected");
                }

                Log.d(TAG, "Total detections across all images: " + totalDetections);

                Bitmap firstBitmap = capturedBitmaps.get(0);

                List<StudentDetector.DetectionResult> firstDetections =
                        studentDetector.detectStudents(firstBitmap);

                Log.d(TAG, "First image detections (original): " + firstDetections.size());

                int maxWidth = 800;
                int maxHeight = 600;
                float scale = Math.min(
                        (float) maxWidth / firstBitmap.getWidth(),
                        (float) maxHeight / firstBitmap.getHeight()
                );
                int newWidth = Math.round(firstBitmap.getWidth() * scale);
                int newHeight = Math.round(firstBitmap.getHeight() * scale);

                Log.d(TAG, String.format("Resize scale: %.3f (Original: %dx%d → Resized: %dx%d)",
                        scale, firstBitmap.getWidth(), firstBitmap.getHeight(), newWidth, newHeight));

                Bitmap resizedBitmap = Bitmap.createScaledBitmap(firstBitmap, newWidth, newHeight, true);

                List<StudentDetector.DetectionResult> scaledDetections = new ArrayList<>();
                for (StudentDetector.DetectionResult detection : firstDetections) {
                    RectF scaledBox = new RectF(
                            detection.boundingBox.left * scale,
                            detection.boundingBox.top * scale,
                            detection.boundingBox.right * scale,
                            detection.boundingBox.bottom * scale
                    );
                    scaledDetections.add(new StudentDetector.DetectionResult(scaledBox, detection.confidence));

                    Log.d(TAG, String.format("Scaled box: (%.1f, %.1f, %.1f, %.1f) conf=%.2f",
                            scaledBox.left, scaledBox.top, scaledBox.right, scaledBox.bottom, detection.confidence));
                }

                Bitmap annotatedBitmap = studentDetector.drawBoundingBoxes(resizedBitmap, scaledDetections);
                String imageBase64 = bitmapToBase64Custom(annotatedBitmap, 50);

                Log.d(TAG, "Bounding boxes drawn successfully on resized image");

                if (studentList != null && !studentList.isEmpty()) {
                    for (Student student : studentList) {
                        student.setPresent(false);
                    }
                }

                Intent currentIntent = getIntent();
                String lectureCourse = currentIntent.getStringExtra("lecture_course");
                String lectureTime = currentIntent.getStringExtra("lecture_time");
                String lectureRoom = currentIntent.getStringExtra("lecture_room");
                String lectureInstructor = currentIntent.getStringExtra("lecture_instructor");

                int finalTotalDetections = totalDetections;
                runOnUiThread(() -> {
                    Intent intent = new Intent(AttendanceCameraActivity.this, AttendanceResultActivity.class);
                    intent.putParcelableArrayListExtra("student_list", studentList);
                    intent.putExtra("detected_count", finalTotalDetections);
                    intent.putExtra("image_base64", imageBase64);
                    intent.putExtra("total_photos", capturedBitmaps.size());

                    intent.putExtra("lecture_course", lectureCourse);
                    intent.putExtra("lecture_time", lectureTime);
                    intent.putExtra("lecture_room", lectureRoom);
                    intent.putExtra("lecture_instructor", lectureInstructor);

                    startActivity(intent);
                    finish();
                });

            } catch (Exception e) {
                Log.e(TAG, "Error processing images", e);
                runOnUiThread(() -> {
                    takePhotoButton.setEnabled(true);
                    photoLibraryButton.setEnabled(true);
                    continueButton.setEnabled(true);
                    Toast.makeText(this, "Error detecting students: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void initializePermissionLaunchers() {
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        openCamera();
                    } else {
                        showPermissionDeniedDialog("Camera");
                    }
                });

        storagePermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        openGallery();
                    } else {
                        showPermissionDeniedDialog("Storage");
                    }
                });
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
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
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

    private String bitmapToBase64Custom(Bitmap bitmap, int quality) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (studentDetector != null) {
            studentDetector.release();
            studentDetector = null;
        }

        if (capturedBitmaps != null) {
            capturedBitmaps.clear();
        }
    }
}
