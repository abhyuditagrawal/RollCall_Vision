package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

public class SplashActivity extends AppCompatActivity {

    private ProgressBar progressBar;
    private TextView statusText, progressPercentage;
    private Handler handler = new Handler();
    private int progressStatus = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Handle the splash screen transition for Android 12+
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Initialize views
        progressBar = findViewById(R.id.progressBar);
        statusText = findViewById(R.id.statusText);
        progressPercentage = findViewById(R.id.progressPercentage);

        // Start the progress animation
        startProgressAnimation();
    }

    private void startProgressAnimation() {
        // Simulate loading process
        Thread progressThread = new Thread(new Runnable() {
            @Override
            public void run() {
                while (progressStatus < 100) {
                    progressStatus += 1;

                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            progressBar.setProgress(progressStatus);
                            progressPercentage.setText(progressStatus + "%");
                            updateStatusText(progressStatus);
                        }
                    });

                    try {
                        // Sleep for 35ms to create smooth animation (total ~3.5 seconds)
                        Thread.sleep(35);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }

                // Navigate to main activity after loading is complete
                handler.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        navigateToMainActivity();
                    }
                }, 500); // Small delay after completion
            }
        });

        progressThread.start();
    }

    private void updateStatusText(int progress) {
        if (progress < 25) {
            statusText.setText("Initializing RollCall Vision...");
        } else if (progress < 50) {
            statusText.setText("Loading Computer Vision Models...");
        } else if (progress < 75) {
            statusText.setText("Preparing Camera Interface...");
        } else if (progress < 95) {
            statusText.setText("Setting up Attendance System...");
        } else {
            statusText.setText("Ready to Launch!");
        }
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(SplashActivity.this, LoginActivity.class);  // Changed to LoginActivity
        startActivity(intent);
        finish();

        // Add smooth transition animation
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

}
