package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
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
    private FirebaseHelper firebaseHelper;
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

        // ✅ FIXED: Changed to login() and OnAuthCompleteListener
        firebaseHelper.login(email, password, new FirebaseHelper.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String userId) {
                // Get user data from Firestore
                firebaseHelper.getUserData(userId, new FirebaseHelper.OnUserDataListener() {
                    @Override
                    public void onDataLoaded(String name, String email) {
                        // Create local session
                        sessionManager.createSession(userId, name, email);

                        Toast.makeText(LoginActivity.this,
                                "Welcome back, " + name + "!",
                                Toast.LENGTH_SHORT).show();

                        navigateToMainApp();
                    }

                    @Override
                    public void onError(String error) {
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
