package com.vision.rollcall_vision;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TimetableUploadActivity extends AppCompatActivity {

    private static final String TAG = "TimetableUploadActivity";
    private static final int CAMERA_REQUEST_CODE = 100;

    // UI Components
    private ImageView uploadImageView, previewImageView;
    private Button selectImageButton, processButton, doneButton;
    private TextView statusText, instructionText;
    private RecyclerView scheduleRecyclerView;
    private LinearLayout uploadSection, previewSection, scheduleSection;

    // Data Components
    private ActivityResultLauncher<String> imagePickerLauncher;
    private Uri selectedImageUri;
    private Bitmap selectedImageBitmap;
    private ScheduleAdapter scheduleAdapter;
    private List<ScheduleItem> scheduleList;

    // Database and File Management
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private FileManager fileManager;
    private String userEmail;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timetable_upload);

        // Initialize database components
        initDatabaseComponents();

        // Initialize views
        initViews();

        // Setup components
        setupImagePicker();
        setupRecyclerView();
        setupListeners();

        // Setup modern back press handling
        setupBackPressHandler();

        Log.d(TAG, "TimetableUploadActivity initialized for user: " +
                (currentUser != null ? currentUser.getName() : "Unknown"));
    }

    private void initDatabaseComponents() {
        databaseHelper = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);
        fileManager = new FileManager(this);

        // Get user email from intent
        userEmail = getIntent().getStringExtra("user_email");
        if (userEmail != null) {
            currentUser = databaseHelper.getUserByEmail(userEmail);
            Log.d(TAG, "User loaded from database: " + currentUser);
        } else {
            Log.e(TAG, "No user email provided in intent");
        }

        // Validate user
        if (currentUser == null) {
            Toast.makeText(this, "User session error. Returning to login.", Toast.LENGTH_LONG).show();
            navigateToLogin();
        }
    }

    private void initViews() {
        uploadImageView = findViewById(R.id.uploadImageView);
        previewImageView = findViewById(R.id.previewImageView);
        selectImageButton = findViewById(R.id.selectImageButton);
        processButton = findViewById(R.id.processButton);
        doneButton = findViewById(R.id.doneButton);
        statusText = findViewById(R.id.statusText);
        instructionText = findViewById(R.id.instructionText);
        scheduleRecyclerView = findViewById(R.id.scheduleRecyclerView);
        uploadSection = findViewById(R.id.uploadSection);
        previewSection = findViewById(R.id.previewSection);
        scheduleSection = findViewById(R.id.scheduleSection);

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

    private void setupRecyclerView() {
        scheduleList = new ArrayList<>();
        scheduleAdapter = new ScheduleAdapter(scheduleList);
        scheduleRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        scheduleRecyclerView.setAdapter(scheduleAdapter);
    }

    private void setupListeners() {
        // Select image button
        selectImageButton.setOnClickListener(v -> showImagePickerDialog());

        // Process button
        processButton.setOnClickListener(v -> {
            if (selectedImageUri != null || selectedImageBitmap != null) {
                processTimeTable();
            } else {
                Toast.makeText(this, "Please select an image first", Toast.LENGTH_SHORT).show();
            }
        });

        // Done button
        doneButton.setOnClickListener(v -> {
            if (currentUser != null) {
                Toast.makeText(this, "Timetable setup complete! You can now log in.", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "User completed timetable setup: " + currentUser.getName());
            }

            // Navigate back to login page
            navigateToLogin();
        });

        // Upload section click (alternative way to select image)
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
                // Show confirmation dialog before leaving
                new AlertDialog.Builder(TimetableUploadActivity.this, R.style.AlertDialogTheme)
                        .setTitle("Leave Timetable Setup?")
                        .setMessage("Are you sure you want to leave? Your progress will be lost.")
                        .setPositiveButton("Leave", (dialog, which) -> {
                            Log.d(TAG, "User confirmed leaving timetable setup");
                            // Disable this callback and let the system handle back press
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

        // Add the callback to the dispatcher with lifecycle awareness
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
                    openCamera();
                })
                .setNeutralButton("Cancel", (dialog, which) -> {
                    Log.d(TAG, "User canceled image selection");
                    dialog.dismiss();
                })
                .show();
    }

    private void openCamera() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(cameraIntent, CAMERA_REQUEST_CODE);
        } else {
            Toast.makeText(this, "Camera not available", Toast.LENGTH_SHORT).show();
        }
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
        if (currentUser == null) {
            Toast.makeText(this, "User session error. Please try again.", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Starting timetable processing for user: " + currentUser.getName());
        statusText.setText("Processing timetable...");
        processButton.setEnabled(false);

        // Save image to internal storage
        String imagePath = null;
        if (selectedImageUri != null) {
            imagePath = fileManager.saveImageToInternalStorage(selectedImageUri, currentUser.getId());
        } else if (selectedImageBitmap != null) {
            imagePath = fileManager.saveImageToInternalStorage(selectedImageBitmap, currentUser.getId());
        }

        if (imagePath != null) {
            Log.d(TAG, "Image saved to: " + imagePath);
            // Simulate API call to your Python backend
            simulateProcessing(currentUser.getId(), imagePath);
        } else {
            Log.e(TAG, "Failed to save image to internal storage");
            Toast.makeText(this, "Failed to save image", Toast.LENGTH_SHORT).show();
            processButton.setEnabled(true);
        }
    }

    private void simulateProcessing(int userId, String imagePath) {
        Log.d(TAG, "Starting simulated OCR processing...");

        new Thread(() -> {
            try {
                // Simulate processing time (3 seconds)
                Thread.sleep(3000);

                // Create mock JSON response (this will be replaced with actual Python OCR API call)
                String mockJsonResponse = createMockJsonResponse();

                // Save timetable to database
                long result = databaseHelper.saveTimetable(userId, imagePath, mockJsonResponse);

                runOnUiThread(() -> {
                    if (result != -1) {
                        Log.d(TAG, "Timetable saved successfully to database with ID: " + result);
                        parseAndDisplaySchedule(mockJsonResponse);
                        showScheduleState();
                        Toast.makeText(this, "Timetable processed and saved successfully!", Toast.LENGTH_SHORT).show();
                    } else {
                        Log.e(TAG, "Failed to save timetable to database");
                        Toast.makeText(this, "Failed to save timetable. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                    processButton.setEnabled(true);
                });

            } catch (InterruptedException e) {
                Log.e(TAG, "Processing interrupted: " + e.getMessage());
                runOnUiThread(() -> {
                    Toast.makeText(this, "Processing interrupted", Toast.LENGTH_SHORT).show();
                    processButton.setEnabled(true);
                    statusText.setText("Processing failed. Please try again.");
                });
            }
        }).start();
    }

    private String createMockJsonResponse() {
        // This simulates the JSON response from your Python OCR processing
        // In real implementation, this will come from your Python backend
        String mockResponse = "{\n" +
                "  \"success\": true,\n" +
                "  \"schedule\": [\n" +
                "    {\"day\": \"Monday\", \"time\": \"09:00-10:00\", \"subject\": \"Mathematics\", \"room\": \"Room 101\", \"teacher\": \"Dr. Smith\"},\n" +
                "    {\"day\": \"Monday\", \"time\": \"10:00-11:00\", \"subject\": \"Physics\", \"room\": \"Lab 1\", \"teacher\": \"Prof. Johnson\"},\n" +
                "    {\"day\": \"Monday\", \"time\": \"11:15-12:15\", \"subject\": \"Chemistry\", \"room\": \"Lab 2\", \"teacher\": \"Dr. Wilson\"},\n" +
                "    {\"day\": \"Tuesday\", \"time\": \"09:00-10:00\", \"subject\": \"English\", \"room\": \"Room 205\", \"teacher\": \"Ms. Davis\"},\n" +
                "    {\"day\": \"Tuesday\", \"time\": \"10:00-11:00\", \"subject\": \"History\", \"room\": \"Room 301\", \"teacher\": \"Mr. Brown\"},\n" +
                "    {\"day\": \"Wednesday\", \"time\": \"09:00-10:00\", \"subject\": \"Computer Science\", \"room\": \"Lab 3\", \"teacher\": \"Dr. Lee\"},\n" +
                "    {\"day\": \"Wednesday\", \"time\": \"11:15-12:15\", \"subject\": \"Biology\", \"room\": \"Lab 4\", \"teacher\": \"Prof. Taylor\"},\n" +
                "    {\"day\": \"Thursday\", \"time\": \"10:00-11:00\", \"subject\": \"Mathematics\", \"room\": \"Room 101\", \"teacher\": \"Dr. Smith\"},\n" +
                "    {\"day\": \"Friday\", \"time\": \"09:00-10:00\", \"subject\": \"Physics\", \"room\": \"Lab 1\", \"teacher\": \"Prof. Johnson\"}\n" +
                "  ],\n" +
                "  \"confidence\": 0.95,\n" +
                "  \"processing_time\": 2.3\n" +
                "}";

        Log.d(TAG, "Mock JSON response created");
        return mockResponse;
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

                    // Add teacher if available
                    if (scheduleObj.has("teacher")) {
                        item.setTeacher(scheduleObj.getString("teacher"));
                    }

                    scheduleList.add(item);
                }

                scheduleAdapter.notifyDataSetChanged();
                statusText.setText("Timetable processed successfully! Review and edit if needed.");

                // Log confidence and processing time if available
                if (jsonObject.has("confidence")) {
                    Log.d(TAG, "OCR Confidence: " + jsonObject.getDouble("confidence"));
                }
                if (jsonObject.has("processing_time")) {
                    Log.d(TAG, "Processing time: " + jsonObject.getDouble("processing_time") + " seconds");
                }

                Log.d(TAG, "Successfully parsed " + scheduleList.size() + " schedule items");

            } else {
                throw new JSONException("Processing failed on server side");
            }

        } catch (JSONException e) {
            Log.e(TAG, "Error parsing schedule JSON: " + e.getMessage());
            Toast.makeText(this, "Error parsing schedule data. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showUploadState() {
        uploadSection.setVisibility(View.VISIBLE);
        previewSection.setVisibility(View.GONE);
        scheduleSection.setVisibility(View.GONE);
        statusText.setText("Upload your timetable image to get started");
        instructionText.setText("Take a clear photo of your timetable or select from gallery");
        Log.d(TAG, "Showing upload state");
    }

    private void showPreviewState() {
        uploadSection.setVisibility(View.GONE);
        previewSection.setVisibility(View.VISIBLE);
        scheduleSection.setVisibility(View.GONE);
        statusText.setText("Image selected successfully");
        instructionText.setText("Click 'Process Timetable' to extract schedule");
        Log.d(TAG, "Showing preview state");
    }

    private void showScheduleState() {
        uploadSection.setVisibility(View.GONE);
        previewSection.setVisibility(View.GONE);
        scheduleSection.setVisibility(View.VISIBLE);
        instructionText.setText("Review your schedule and make edits if needed. Click 'Done' when ready.");
        Log.d(TAG, "Showing schedule state");
    }

    private void navigateToLogin() {
        Intent intent = new Intent(TimetableUploadActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == CAMERA_REQUEST_CODE && resultCode == RESULT_OK) {
            Bundle extras = data.getExtras();
            if (extras != null) {
                selectedImageBitmap = (Bitmap) extras.get("data");
                selectedImageUri = null; // Clear URI since we're using bitmap
                Log.d(TAG, "Camera image captured successfully");
                showImagePreview();
            } else {
                Log.e(TAG, "Camera result extras are null");
                Toast.makeText(this, "Failed to capture image", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "TimetableUploadActivity destroyed");
    }
}
