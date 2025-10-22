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
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;

public class AttendanceCameraActivity extends AppCompatActivity {

    private static final String TAG = "AttendanceCamera";

    private Button takePhotoButton;
    private Button photoLibraryButton;
    private ArrayList<Student> studentList;

    // Activity Result Launchers
    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private ActivityResultLauncher<String> storagePermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance_camera);

        // Get student list from intent
        studentList = getIntent().getParcelableArrayListExtra("student_list");

        if (studentList == null || studentList.isEmpty()) {
            Toast.makeText(this, "No students loaded", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }



        // Initialize views
        takePhotoButton = findViewById(R.id.takePhotoButton);
        photoLibraryButton = findViewById(R.id.photoLibraryButton);

        // Initialize activity result launchers
        initializeActivityLaunchers();

        // Initialize permission launchers
        initializePermissionLaunchers();

        // Set button click listeners
        takePhotoButton.setOnClickListener(v -> handleTakePhoto());
        photoLibraryButton.setOnClickListener(v -> handlePhotoLibrary());
    }

    private void initializeActivityLaunchers() {
        // ✨ UPDATED: Camera launcher using TakePicturePreview
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                result -> {
                    if (result != null) {
                        processImage(result);
                    } else {
                        Log.d(TAG, "No image captured from camera");
                    }
                }
        );

        // ✨ UPDATED: Gallery launcher using GetContent (modern approach)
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

    // ✨ UPDATED: Simplified camera launch
    private void openCamera() {
        cameraLauncher.launch(null);
    }

    // ✨ UPDATED: Modern gallery picker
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
        Log.d(TAG, "Processing captured image");

        // Convert bitmap to Base64
        String imageBase64 = bitmapToBase64(bitmap);

        // Mock face detection
        int detectedCount = performFaceDetection(imageBase64);
        Log.d(TAG, "Detected " + detectedCount + " faces");

        // Get lecture info from intent
        Intent currentIntent = getIntent();
        String lectureCourse = currentIntent.getStringExtra("lecture_course");
        String lectureTime = currentIntent.getStringExtra("lecture_time");
        String lectureRoom = currentIntent.getStringExtra("lecture_room");
        String lectureInstructor = currentIntent.getStringExtra("lecture_instructor");

        // Navigate to result screen
        Intent intent = new Intent(this, AttendanceResultActivity.class);
        intent.putParcelableArrayListExtra("student_list", studentList);
        intent.putExtra("detected_count", detectedCount);
        intent.putExtra("image_base64", imageBase64);

        // Pass lecture info
        intent.putExtra("lecture_course", lectureCourse);
        intent.putExtra("lecture_time", lectureTime);
        intent.putExtra("lecture_room", lectureRoom);
        intent.putExtra("lecture_instructor", lectureInstructor);

        startActivity(intent);
        finish();
    }

    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    private int performFaceDetection(String imageBase64) {
        // Mock implementation - returns random number
        // In production: Send imageBase64 to Python backend for actual face detection
        //return (int) (Math.random() * 11) + 5; // Returns 5-15
        return 12;
    }
}
