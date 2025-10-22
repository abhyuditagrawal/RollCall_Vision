package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText emailEditText, passwordEditText;
    private Button loginButton;
    private TextView forgotPasswordText, signUpText;

    // Firebase and session management
    private FirebaseHelper firebaseHelper;  // Changed from DatabaseHelper
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase and session
        firebaseHelper = new FirebaseHelper();
        sessionManager = new SessionManager(this);

        // Check if user is already logged in
        if (sessionManager.isLoggedIn()) {
            navigateToMainApp();
            return;
        }

        // Initialize views
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        loginButton = findViewById(R.id.loginButton);
        forgotPasswordText = findViewById(R.id.forgotPasswordText);
        signUpText = findViewById(R.id.signUpText);

        // Set click listeners
        loginButton.setOnClickListener(v -> loginUser());

        forgotPasswordText.setOnClickListener(v -> {
            Toast.makeText(LoginActivity.this,
                    "Forgot Password functionality coming soon",
                    Toast.LENGTH_SHORT).show();
        });

        signUpText.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
            startActivity(intent);
        });
    }

    private void loginUser() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        // Validation
        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Email is required");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Password is required");
            return;
        }

        // Show loading state
        loginButton.setEnabled(false);
        loginButton.setText("Logging in...");

        // Login with Firebase
        firebaseHelper.loginUser(email, password, new FirebaseHelper.AuthCallback() {
            @Override
            public void onSuccess(String userId) {
                // Get user data from Firestore
                firebaseHelper.getUserData(userId, new FirebaseHelper.DataCallback() {
                    @Override
                    public void onSuccess(com.google.firebase.firestore.DocumentSnapshot document) {
                        if (document.exists()) {
                            String userName = document.getString("name");
                            String userEmail = document.getString("email");

                            // Create local session
                            sessionManager.createSession(userId, userName, userEmail);

                            Toast.makeText(LoginActivity.this,
                                    "Welcome back, " + userName + "!",
                                    Toast.LENGTH_SHORT).show();

                            navigateToMainApp();
                        } else {
                            Toast.makeText(LoginActivity.this,
                                    "User data not found",
                                    Toast.LENGTH_SHORT).show();
                            loginButton.setEnabled(true);
                            loginButton.setText("Login");
                        }
                    }

                    @Override
                    public void onFailure(String error) {
                        Toast.makeText(LoginActivity.this,
                                "Error loading user data: " + error,
                                Toast.LENGTH_SHORT).show();
                        loginButton.setEnabled(true);
                        loginButton.setText("Login");
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(LoginActivity.this,
                        "Login failed: " + error,
                        Toast.LENGTH_LONG).show();
                loginButton.setEnabled(true);
                loginButton.setText("Login");
            }
        });
    }

    private void navigateToMainApp() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Clear any error messages when returning to this activity
        if (emailEditText != null) emailEditText.setError(null);
        if (passwordEditText != null) passwordEditText.setError(null);
    }
}
