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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TimetableUploadActivity extends AppCompatActivity {

    private static final String TAG = "TimetableUploadActivity";

    // UI Components
    private ImageView uploadImageView, previewImageView;
    private Button selectImageButton, processButton, doneButton, manualEntryButton;
    private TextView statusText, instructionText, uploadProgressText;
    private ProgressBar uploadProgressBar;
    private RecyclerView scheduleRecyclerView;
    private LinearLayout uploadSection, previewSection, scheduleSection;

    // Data Components
    private ActivityResultLauncher<String> imagePickerLauncher;
    private ActivityResultLauncher<Void> cameraLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;
    private Uri selectedImageUri;
    private Bitmap selectedImageBitmap;
    private ScheduleAdapter scheduleAdapter;
    private List<ScheduleItem> scheduleList;

    // Firebase
    private FirebaseHelper firebaseHelper;
    private String userId;
    private String userEmail;
    private String userName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable_upload);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Get user data from intent
        userId = getIntent().getStringExtra("user_id");
        userEmail = getIntent().getStringExtra("user_email");
        userName = getIntent().getStringExtra("user_name");

        // Validate user data
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "User session error. Returning to login.", Toast.LENGTH_LONG).show();
            navigateToLogin();
            return;
        }

        Log.d(TAG, "TimetableUploadActivity initialized for user: " + userName);

        // Initialize views
        initViews();

        // Setup components
        setupImagePicker();
        setupCameraLauncher();
        setupPermissionLauncher();
        setupRecyclerView();
        setupListeners();
        setupBackPressHandler();
    }

    private void initViews() {
        uploadImageView = findViewById(R.id.uploadImageView);
        previewImageView = findViewById(R.id.previewImageView);
        selectImageButton = findViewById(R.id.selectImageButton);
        processButton = findViewById(R.id.processButton);
        doneButton = findViewById(R.id.doneButton);
        manualEntryButton = findViewById(R.id.manualEntryButton);
        statusText = findViewById(R.id.statusText);
        instructionText = findViewById(R.id.instructionText);
        scheduleRecyclerView = findViewById(R.id.scheduleRecyclerView);
        uploadSection = findViewById(R.id.uploadSection);
        previewSection = findViewById(R.id.previewSection);
        scheduleSection = findViewById(R.id.scheduleSection);

        // Progress indicators
        uploadProgressBar = findViewById(R.id.uploadProgressBar);
        uploadProgressText = findViewById(R.id.uploadProgressText);

        // Initialize with upload state
        showUploadState();
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                result -> {
                    if (result != null) {
                        selectedImageUri = result;
                        Log.d(TAG, "Image selected from gallery: " + result.toString());
                        showImagePreview();
                    } else {
                        Log.d(TAG, "No image selected from gallery");
                    }
                }
        );
    }

    private void setupCameraLauncher() {
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                result -> {
                    if (result != null) {
                        selectedImageBitmap = result;
                        selectedImageUri = null;
                        Log.d(TAG, "Camera image captured successfully");
                        showImagePreview();
                    } else {
                        Log.d(TAG, "No image captured from camera");
                    }
                }
        );
    }

    private void setupPermissionLauncher() {
        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        Log.d(TAG, "Camera permission granted");
                        openCamera();
                    } else {
                        Log.d(TAG, "Camera permission denied");
                        Toast.makeText(this, "Camera permission is required to take photos", Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void setupRecyclerView() {
        scheduleList = new ArrayList<>();
        scheduleAdapter = new ScheduleAdapter(scheduleList);
        scheduleRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        scheduleRecyclerView.setAdapter(scheduleAdapter);
    }

    private void setupListeners() {
        selectImageButton.setOnClickListener(v -> showImagePickerDialog());

        processButton.setOnClickListener(v -> {
            if (selectedImageUri != null || selectedImageBitmap != null) {
                processTimeTable();
            } else {
                Toast.makeText(this, "Please select an image first", Toast.LENGTH_SHORT).show();
            }
        });

        doneButton.setOnClickListener(v -> {
            // Save schedule to local database
            if (scheduleList != null && !scheduleList.isEmpty()) {
                DatabaseHelper dbHelper = new DatabaseHelper(this);
                dbHelper.saveScheduleItems(scheduleList);
                Log.d(TAG, "Schedule saved to local database: " + scheduleList.size() + " items");

                // ✨ FIXED: Show saving toast first
                Toast.makeText(this, "Saving timetable...", Toast.LENGTH_SHORT).show();

                // Disable button to prevent double-click
                doneButton.setEnabled(false);

                // Save to cloud (async)
                firebaseHelper.saveTimetableToCloud(userId, scheduleList,
                        new FirebaseHelper.OnSaveListener() {
                            @Override
                            public void onSuccess() {
                                Log.d(TAG, "Timetable synced to cloud successfully");
                                runOnUiThread(() -> {
                                    Toast.makeText(TimetableUploadActivity.this,
                                            "Timetable saved & synced!", Toast.LENGTH_SHORT).show();
                                    navigateToMainActivity(); // ✅ Navigate on success
                                });
                            }

                            @Override
                            public void onFailure(String error) {
                                Log.e(TAG, "Cloud sync failed: " + error);
                                runOnUiThread(() -> {
                                    Toast.makeText(TimetableUploadActivity.this,
                                            "Saved locally (sync failed)", Toast.LENGTH_SHORT).show();
                                    navigateToMainActivity(); // ✅ Navigate anyway
                                });
                            }
                        });
            } else {
                Toast.makeText(this, "No schedule to save", Toast.LENGTH_SHORT).show();
            }
        });


        manualEntryButton.setOnClickListener(v -> {
            Intent intent = new Intent(TimetableUploadActivity.this, ManualTimetableActivity.class);
            intent.putExtra("user_id", userId);
            intent.putExtra("user_email", userEmail);
            intent.putExtra("user_name", userName);
            startActivity(intent);
            finish();
        });

        uploadSection.setOnClickListener(v -> {
            if (uploadSection.getVisibility() == View.VISIBLE) {
                showImagePickerDialog();
            }
        });
    }

    private void setupBackPressHandler() {
        OnBackPressedCallback onBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                new AlertDialog.Builder(TimetableUploadActivity.this, R.style.AlertDialogTheme)
                        .setTitle("Leave Timetable Setup?")
                        .setMessage("Are you sure you want to leave? Your progress will be lost.")
                        .setPositiveButton("Leave", (dialog, which) -> {
                            Log.d(TAG, "User confirmed leaving timetable setup");
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        })
                        .setNegativeButton("Stay", (dialog, which) -> {
                            Log.d(TAG, "User chose to stay in timetable setup");
                            dialog.dismiss();
                        })
                        .show();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, onBackPressedCallback);
    }

    private void showImagePickerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.AlertDialogTheme);
        builder.setTitle("Select Timetable Image")
                .setMessage("Choose how you want to select your timetable image")
                .setPositiveButton("Gallery", (dialog, which) -> {
                    Log.d(TAG, "User selected gallery option");
                    imagePickerLauncher.launch("image/*");
                })
                .setNegativeButton("Camera", (dialog, which) -> {
                    Log.d(TAG, "User selected camera option");
                    checkCameraPermissionAndOpen();
                })
                .setNeutralButton("Cancel", (dialog, which) -> {
                    Log.d(TAG, "User canceled image selection");
                    dialog.dismiss();
                })
                .show();
    }

    private void checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void openCamera() {
        cameraLauncher.launch(null);
    }

    private void showImagePreview() {
        try {
            if (selectedImageUri != null) {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), selectedImageUri);
                previewImageView.setImageBitmap(bitmap);
                selectedImageBitmap = bitmap;
                Log.d(TAG, "Image preview loaded successfully");
            } else if (selectedImageBitmap != null) {
                previewImageView.setImageBitmap(selectedImageBitmap);
                Log.d(TAG, "Camera image preview loaded successfully");
            }

            showPreviewState();
        } catch (IOException e) {
            Log.e(TAG, "Error loading image preview: " + e.getMessage());
            Toast.makeText(this, "Error loading image", Toast.LENGTH_SHORT).show();
        }
    }

    private void processTimeTable() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "User session error. Please try again.", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Starting timetable processing for user: " + userName);
        statusText.setText("Processing image...");
        processButton.setEnabled(false);
        uploadProgressBar.setVisibility(View.VISIBLE);
        uploadProgressText.setVisibility(View.VISIBLE);
        uploadProgressText.setText("Converting image...");

        new Thread(() -> {
            try {
                if (selectedImageBitmap != null) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    selectedImageBitmap.compress(Bitmap.CompressFormat.JPEG, 60, baos);
                    byte[] imageBytes = baos.toByteArray();
                    String base64Image = Base64.encodeToString(imageBytes, Base64.DEFAULT);

                    runOnUiThread(() -> {
                        uploadProgressBar.setProgress(50);
                        uploadProgressText.setText("Image converted: 50%");
                    });

                    Log.d(TAG, "Image converted to Base64 successfully");
                    processOCR(base64Image);
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
                        processButton.setEnabled(true);
                        uploadProgressBar.setVisibility(View.GONE);
                        uploadProgressText.setVisibility(View.GONE);
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Error processing image: " + e.getMessage());
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error processing image", Toast.LENGTH_SHORT).show();
                    processButton.setEnabled(true);
                    uploadProgressBar.setVisibility(View.GONE);
                    uploadProgressText.setVisibility(View.GONE);
                });
            }
        }).start();
    }

    private void processOCR(String base64Image) {
        runOnUiThread(() -> {
            statusText.setText("Processing timetable with OCR...");
            uploadProgressBar.setProgress(75);
            uploadProgressText.setText("Extracting schedule: 75%");
        });

        try {
            Thread.sleep(2000);
            String mockJsonResponse = createMockJsonResponse();

            runOnUiThread(() -> {
                uploadProgressBar.setProgress(100);
                uploadProgressText.setText("Saving to database: 100%");
            });

            firebaseHelper.saveTimetable(userId, base64Image, mockJsonResponse, new FirebaseHelper.OnAuthCompleteListener() {
                @Override
                public void onSuccess(String id) {
                    runOnUiThread(() -> {
                        Log.d(TAG, "Timetable saved successfully");
                        uploadProgressBar.setVisibility(View.GONE);
                        uploadProgressText.setVisibility(View.GONE);
                        parseAndDisplaySchedule(mockJsonResponse);
                        showScheduleState();
                        Toast.makeText(TimetableUploadActivity.this, "Timetable processed successfully!", Toast.LENGTH_SHORT).show();
                        processButton.setEnabled(true);
                    });
                }

                @Override
                public void onFailure(String error) {
                    runOnUiThread(() -> {
                        Log.e(TAG, "Failed to save timetable: " + error);
                        Toast.makeText(TimetableUploadActivity.this, "Failed to save: " + error, Toast.LENGTH_SHORT).show();
                        uploadProgressBar.setVisibility(View.GONE);
                        uploadProgressText.setVisibility(View.GONE);
                        processButton.setEnabled(true);
                    });
                }
            });
        } catch (InterruptedException e) {
            Log.e(TAG, "Processing interrupted");
            runOnUiThread(() -> {
                Toast.makeText(this, "Processing interrupted", Toast.LENGTH_SHORT).show();
                processButton.setEnabled(true);
                uploadProgressBar.setVisibility(View.GONE);
                uploadProgressText.setVisibility(View.GONE);
            });
        }
    }

    private String createMockJsonResponse() {
        return "{\n" +
                "  \"success\": true,\n" +
                "  \"schedule\": [\n" +
                "    {\"day\": \"Monday\", \"time\": \"09:00-10:00\", \"subject\": \"Mathematics\", \"room\": \"Room 101\", \"teacher\": \"Dr. Smith\"},\n" +
                "    {\"day\": \"Monday\", \"time\": \"10:00-11:00\", \"subject\": \"Physics\", \"room\": \"Lab 1\", \"teacher\": \"Prof. Johnson\"},\n" +
                "    {\"day\": \"Tuesday\", \"time\": \"09:00-10:00\", \"subject\": \"English\", \"room\": \"Room 205\", \"teacher\": \"Ms. Davis\"}\n" +
                "  ]\n" +
                "}";
    }

    private void parseAndDisplaySchedule(String jsonResponse) {
        try {
            JSONObject jsonObject = new JSONObject(jsonResponse);
            if (jsonObject.has("success") && jsonObject.getBoolean("success")) {
                JSONArray scheduleArray = jsonObject.getJSONArray("schedule");
                scheduleList.clear();

                for (int i = 0; i < scheduleArray.length(); i++) {
                    JSONObject scheduleObj = scheduleArray.getJSONObject(i);
                    ScheduleItem item = new ScheduleItem(
                            scheduleObj.getString("day"),
                            scheduleObj.getString("time"),
                            scheduleObj.getString("subject"),
                            scheduleObj.getString("room")
                    );
                    if (scheduleObj.has("teacher")) {
                        item.setTeacher(scheduleObj.getString("teacher"));
                    }
                    scheduleList.add(item);
                }

                scheduleAdapter.notifyDataSetChanged();
                statusText.setText("Timetable processed successfully!");
                Log.d(TAG, "Successfully parsed " + scheduleList.size() + " schedule items");
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing schedule JSON");
            Toast.makeText(this, "Error parsing schedule data", Toast.LENGTH_SHORT).show();
        }
    }

    private void showUploadState() {
        uploadSection.setVisibility(View.VISIBLE);
        previewSection.setVisibility(View.GONE);
        scheduleSection.setVisibility(View.GONE);
    }

    private void showPreviewState() {
        uploadSection.setVisibility(View.GONE);
        previewSection.setVisibility(View.VISIBLE);
        scheduleSection.setVisibility(View.GONE);
    }

    private void showScheduleState() {
        uploadSection.setVisibility(View.GONE);
        previewSection.setVisibility(View.GONE);
        scheduleSection.setVisibility(View.VISIBLE);
    }

    private void navigateToLogin() {
        Intent intent = new Intent(TimetableUploadActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(TimetableUploadActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
