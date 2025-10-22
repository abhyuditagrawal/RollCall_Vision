package com.vision.rollcall_vision;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.regex.Pattern;

public class SignUpActivity extends AppCompatActivity {

    private EditText fullNameEditText, emailEditText, passwordEditText, confirmPasswordEditText;
    private TextView passwordRequirementsText, backToLoginText;
    private Button signUpButton;
    private CheckBox termsCheckBox;

    // Firebase Helper
    private FirebaseHelper firebaseHelper;

    // Password validation pattern
    private static final String PASSWORD_PATTERN =
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*+=?-_()/\"\\.,<>~`;:])(?=\\S+$).{8,}$";

    private Pattern pattern;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Initialize pattern
        pattern = Pattern.compile(PASSWORD_PATTERN);

        // Initialize views
        initViews();

        // Set up listeners
        setupListeners();
    }

    private void initViews() {
        fullNameEditText = findViewById(R.id.fullNameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        passwordRequirementsText = findViewById(R.id.passwordRequirementsText);
        signUpButton = findViewById(R.id.signUpButton);
        termsCheckBox = findViewById(R.id.termsCheckBox);
        backToLoginText = findViewById(R.id.backToLoginText);
    }

    private void setupListeners() {
        // Password validation on text change
        passwordEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validatePasswordRequirements(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Sign up button click
        signUpButton.setOnClickListener(v -> attemptSignUp());

        // Back to login click
        backToLoginText.setOnClickListener(v -> finish());

        // Terms checkbox
        termsCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> updateSignUpButtonState());

        // Text change listeners for button state
        TextWatcher buttonStateWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                updateSignUpButtonState();
            }
        };

        fullNameEditText.addTextChangedListener(buttonStateWatcher);
        emailEditText.addTextChangedListener(buttonStateWatcher);
        passwordEditText.addTextChangedListener(buttonStateWatcher);
        confirmPasswordEditText.addTextChangedListener(buttonStateWatcher);
    }

    private void validatePasswordRequirements(String password) {
        StringBuilder requirements = new StringBuilder();

        boolean hasMinLength = password.length() >= 8;
        boolean hasUpperCase = password.matches(".*[A-Z].*");
        boolean hasLowerCase = password.matches(".*[a-z].*");
        boolean hasDigit = password.matches(".*[0-9].*");
        boolean hasSpecialChar = password.matches(".*[!@#$%^&*+=?\\-_()/\"\\.,<>~`;:].*");

        requirements.append("Password must contain:\n");
        requirements.append(hasMinLength ? "✓" : "✗").append(" At least 8 characters\n");
        requirements.append(hasUpperCase ? "✓" : "✗").append(" One uppercase letter\n");
        requirements.append(hasLowerCase ? "✓" : "✗").append(" One lowercase letter\n");
        requirements.append(hasDigit ? "✓" : "✗").append(" One number\n");
        requirements.append(hasSpecialChar ? "✓" : "✗").append(" One special character (!@#$%^&*...)");

        passwordRequirementsText.setText(requirements.toString());

        if (hasMinLength && hasUpperCase && hasLowerCase && hasDigit && hasSpecialChar) {
            passwordRequirementsText.setTextColor(getResources().getColor(R.color.successGreen, null));
        } else {
            passwordRequirementsText.setTextColor(getResources().getColor(R.color.hintColor, null));
        }
    }

    private void updateSignUpButtonState() {
        boolean allFieldsFilled = !TextUtils.isEmpty(fullNameEditText.getText().toString()) &&
                !TextUtils.isEmpty(emailEditText.getText().toString()) &&
                !TextUtils.isEmpty(passwordEditText.getText().toString()) &&
                !TextUtils.isEmpty(confirmPasswordEditText.getText().toString()) &&
                termsCheckBox.isChecked();

        signUpButton.setAlpha(allFieldsFilled ? 1.0f : 0.5f);
        signUpButton.setEnabled(allFieldsFilled);
    }

    private void attemptSignUp() {
        String fullName = fullNameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString();
        String confirmPassword = confirmPasswordEditText.getText().toString();

        // Validation
        if (TextUtils.isEmpty(fullName)) {
            fullNameEditText.setError("Full name is required");
            return;
        }

        if (TextUtils.isEmpty(email)) {
            emailEditText.setError("Email is required");
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Please enter a valid email address");
            return;
        }

        if (TextUtils.isEmpty(password)) {
            passwordEditText.setError("Password is required");
            return;
        }

        if (!pattern.matcher(password).matches()) {
            passwordEditText.setError("Password does not meet requirements");
            return;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordEditText.setError("Passwords do not match");
            return;
        }

        if (!termsCheckBox.isChecked()) {
            Toast.makeText(this, "Please accept the terms and conditions", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading
        signUpButton.setEnabled(false);
        signUpButton.setText("Creating Account...");

        // ✅ FIXED: Changed to signUp() and OnAuthCompleteListener
        firebaseHelper.signUp(email, password, fullName, new FirebaseHelper.OnAuthCompleteListener() {
            @Override
            public void onSuccess(String userId) {
                Toast.makeText(SignUpActivity.this, "Account created successfully!", Toast.LENGTH_SHORT).show();

                // Navigate to timetable upload
                Intent intent = new Intent(SignUpActivity.this, TimetableUploadActivity.class);
                intent.putExtra("user_id", userId);
                intent.putExtra("user_email", email);
                intent.putExtra("user_name", fullName);
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(SignUpActivity.this, "Sign up failed: " + error, Toast.LENGTH_LONG).show();
                signUpButton.setEnabled(true);
                signUpButton.setText("Create Account");
            }
        });
    }
}
