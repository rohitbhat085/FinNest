package com.example.personalexpensetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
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
import com.example.personalexpensetracker.utils.SessionManager;
import com.example.personalexpensetracker.utils.SocialAuthManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_EMAIL = "extra_email";

    private TextInputLayout emailLayout;
    private TextInputLayout passwordLayout;
    private EditText emailInput;
    private EditText passwordInput;
    private MaterialButton loginButton;
    private MaterialButton signupLink;
    private MaterialButton googleButton;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private SocialAuthManager socialAuthManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            openMainScreen();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        InsetsHelper.apply(findViewById(R.id.rootLogin));

        databaseHelper = DatabaseHelper.getInstance(this);
        emailLayout = findViewById(R.id.tilLoginEmail);
        passwordLayout = findViewById(R.id.tilLoginPassword);
        emailInput = findViewById(R.id.etLoginEmail);
        passwordInput = findViewById(R.id.etLoginPassword);
        loginButton = findViewById(R.id.btnLogin);
        signupLink = findViewById(R.id.btnGoToSignup);
        googleButton = findViewById(R.id.btnGoogleLogin);

        setupSocialAuth();
        prefillEmail(getIntent());

        loginButton.setOnClickListener(v -> attemptLogin());
        signupLink.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, SignupActivity.class)));
        googleButton.setOnClickListener(v -> socialAuthManager.signInWithGoogle());
        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void setupSocialAuth() {
        socialAuthManager = new SocialAuthManager(this, new SocialAuthManager.Listener() {
            @Override
            public void onAuthenticated(User user) {
                hideKeyboard();
                Toast.makeText(LoginActivity.this,
                        getString(R.string.welcome_back_toast, user.getFullName()),
                        Toast.LENGTH_SHORT).show();
                openMainScreen();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onLoadingChanged(boolean loading) {
                setAuthControlsEnabled(!loading);
            }
        });
    }

    private void setAuthControlsEnabled(boolean enabled) {
        loginButton.setEnabled(enabled);
        signupLink.setEnabled(enabled);
        googleButton.setEnabled(enabled);
    }

    @Override
    protected void onDestroy() {
        if (socialAuthManager != null) {
            socialAuthManager.dispose();
        }
        super.onDestroy();
    }

    private void prefillEmail(Intent intent) {
        if (intent != null) {
            String email = intent.getStringExtra(EXTRA_EMAIL);
            if (!TextUtils.isEmpty(email)) {
                emailInput.setText(email);
                emailInput.setSelection(emailInput.getText().length());
            }
        }
    }

    private void attemptLogin() {
        emailLayout.setError(null);
        passwordLayout.setError(null);

        String email = emailInput.getText() == null ? "" : emailInput.getText().toString().trim();
        String password = passwordInput.getText() == null ? "" : passwordInput.getText().toString();

        boolean valid = true;
        if (email.isEmpty()) {
            emailLayout.setError(getString(R.string.invalid_email));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailLayout.setError(getString(R.string.invalid_email));
            valid = false;
        }
        if (password.isEmpty()) {
            passwordLayout.setError(getString(R.string.password_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        User user = databaseHelper.getUserByEmail(email);
        if (user == null || !PasswordUtils.verifyPassword(password, user.getPasswordHash())) {
            passwordLayout.setError(getString(R.string.login_error));
            passwordInput.requestFocus();
            return;
        }

        hideKeyboard();
        sessionManager.saveSession(user);
        Toast.makeText(this, getString(R.string.welcome_back_toast, user.getFullName()),
                Toast.LENGTH_SHORT).show();
        openMainScreen();
    }

    private void openMainScreen() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (manager != null && getCurrentFocus() != null) {
            manager.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }
}
