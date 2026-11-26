package com.example.personalexpensetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.User;
import com.example.personalexpensetracker.utils.InsetsHelper;
import com.example.personalexpensetracker.utils.PasswordUtils;
import com.example.personalexpensetracker.utils.SocialAuthManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

public class SignupActivity extends AppCompatActivity {

    private TextInputLayout nameLayout;
    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private TextInputLayout confirmLayout;
    private EditText nameInput;
    private EditText emailInput;
    private EditText passwordInput;
    private EditText confirmInput;
    private MaterialButton createButton;
    private MaterialButton loginLink;
    private MaterialButton googleButton;
    private DatabaseHelper databaseHelper;
    private SocialAuthManager socialAuthManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_signup);
        InsetsHelper.apply(findViewById(R.id.rootSignup));

        databaseHelper = DatabaseHelper.getInstance(this);
        nameLayout = findViewById(R.id.tilFullName);
        emailLayout = findViewById(R.id.tilSignupEmail);
        passwordLayout = findViewById(R.id.tilSignupPassword);
        confirmLayout = findViewById(R.id.tilConfirmPassword);
        nameInput = findViewById(R.id.etFullName);
        emailInput = findViewById(R.id.etSignupEmail);
        passwordInput = findViewById(R.id.etSignupPassword);
        confirmInput = findViewById(R.id.etConfirmPassword);
        createButton = findViewById(R.id.btnCreateAccount);
        loginLink = findViewById(R.id.btnGoToLogin);
        googleButton = findViewById(R.id.btnGoogleSignup);

        setupSocialAuth();
        createButton.setOnClickListener(v -> attemptSignup());
        loginLink.setOnClickListener(v -> finish());
        googleButton.setOnClickListener(v -> socialAuthManager.signInWithGoogle());
    }

    private void setupSocialAuth() {
        socialAuthManager = new SocialAuthManager(this, new SocialAuthManager.Listener() {
            @Override
            public void onAuthenticated(User user) {
                hideKeyboard();
                Toast.makeText(SignupActivity.this,
                        getString(R.string.welcome_back_toast, user.getFullName()),
                        Toast.LENGTH_SHORT).show();
                openMainScreen();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SignupActivity.this, message, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onLoadingChanged(boolean loading) {
                setAuthControlsEnabled(!loading);
            }
        });
    }

    private void setAuthControlsEnabled(boolean enabled) {
        createButton.setEnabled(enabled);
        loginLink.setEnabled(enabled);
        googleButton.setEnabled(enabled);
    }

    @Override
    protected void onDestroy() {
        if (socialAuthManager != null) {
            socialAuthManager.dispose();
        }
        super.onDestroy();
    }

    private void openMainScreen() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void attemptSignup() {
        nameLayout.setError(null);
        emailLayout.setError(null);
        passwordLayout.setError(null);
        confirmLayout.setError(null);

        String fullName = nameInput.getText() == null ? "" : nameInput.getText().toString().trim();
        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();
        String confirm = confirmInput.getText() == null ? "" : confirmInput.getText().toString();

        boolean valid = true;
        if (TextUtils.isEmpty(fullName)) {
            nameLayout.setError(getString(R.string.name_required));
            valid = false;
        }
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.invalid_email));
            valid = false;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.password_required));
            valid = false;
        } else if (password.length() < 6) {
            passwordLayout.setError(getString(R.string.password_short));
            valid = false;
        }
        if (!password.equals(confirm)) {
            confirmLayout.setError(getString(R.string.password_mismatch));
            valid = false;
        }
        if (!valid) {
            return;
        }

        if (databaseHelper.isEmailRegistered(email)) {
            emailLayout.setError(getString(R.string.email_exists));
            emailInput.requestFocus();
            return;
        }

        String passwordHash = PasswordUtils.hashPassword(password);
        long userId = databaseHelper.createUser(fullName, email, passwordHash);
        if (userId <= 0) {
            Toast.makeText(this, R.string.signup_failed, Toast.LENGTH_LONG).show();
            return;
        }

        hideKeyboard();
        Toast.makeText(this, R.string.account_created, Toast.LENGTH_LONG).show();

        Intent loginIntent = new Intent(this, LoginActivity.class);
        loginIntent.putExtra(LoginActivity.EXTRA_EMAIL, PasswordUtils.normalizeEmail(email));
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(loginIntent);
        finish();
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null && getCurrentFocus() != null) {
            manager.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }
}
