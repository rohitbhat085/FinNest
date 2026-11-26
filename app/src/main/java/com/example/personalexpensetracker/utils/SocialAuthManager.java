package com.example.personalexpensetracker.utils;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.CancellationSignal;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.User;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import java.security.MessageDigest;
import java.util.Locale;

/**
 * Handles provider authentication, Firebase validation and mapping the provider
 * identity onto a local SQLite user. Provider IDs are stored separately from
 * the users table so multiple providers can be linked in future.
 */
public class SocialAuthManager {

    public interface Listener {
        void onAuthenticated(User user);

        void onError(String message);

        void onLoadingChanged(boolean loading);
    }

    private enum GoogleRequestMode {
        AUTHORIZED_ACCOUNTS,
        ALL_ACCOUNTS,
        SIGN_IN_BUTTON
    }

    private static final String TAG = "SocialAuthManager";

    private final Activity activity;
    private final Listener listener;
    private final DatabaseHelper databaseHelper;
    private final SessionManager sessionManager;
    private final CredentialManager credentialManager;

    private CancellationSignal cancellationSignal;
    private boolean busy;

    public SocialAuthManager(Activity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.databaseHelper = DatabaseHelper.getInstance(activity);
        this.sessionManager = new SessionManager(activity);
        this.credentialManager = CredentialManager.create(activity);
    }

    public boolean isBusy() {
        return busy;
    }

    public void signInWithGoogle() {
        if (busy) {
            return;
        }
        if (!AuthConfig.isGoogleConfigured(activity)) {
            String missing = AuthConfig.getMissingGoogleProperties(activity);
            Log.w(TAG, "Google sign-in configuration missing: " + missing);
            listener.onError(activity.getString(
                    R.string.social_google_not_configured, missing));
            return;
        }
        if (!hasNetworkConnection()) {
            Log.w(TAG, "Google sign-in blocked: no network connection");
            listener.onError(activity.getString(R.string.social_auth_network_error));
            return;
        }

        setBusy(true);
        logGoogleConfiguration();
        logApkSigningCertificate();
        requestGoogleCredential(GoogleRequestMode.AUTHORIZED_ACCOUNTS);
    }

    private void requestGoogleCredential(GoogleRequestMode mode) {
        cancellationSignal = new CancellationSignal();

        try {
            GetCredentialRequest request;
            if (mode == GoogleRequestMode.SIGN_IN_BUTTON) {
                GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(
                        activity.getString(R.string.default_web_client_id)).build();
                request = new GetCredentialRequest.Builder()
                        .addCredentialOption(option)
                        .build();
            } else {
                GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(
                                mode == GoogleRequestMode.AUTHORIZED_ACCOUNTS)
                        .setServerClientId(activity.getString(R.string.default_web_client_id))
                        .setAutoSelectEnabled(false)
                        .build();
                request = new GetCredentialRequest.Builder()
                        .addCredentialOption(option)
                        .build();
            }

            Log.i(TAG, "Google stage 1/8: launching Credential Manager; mode=" + mode);
            credentialManager.getCredentialAsync(
                    activity,
                    request,
                    cancellationSignal,
                    ContextCompat.getMainExecutor(activity),
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override
                        public void onResult(GetCredentialResponse result) {
                            Credential credential = result == null
                                    ? null : result.getCredential();
                            Log.i(TAG, "Google stage 2/8: credential returned; mode=" + mode
                                    + ", type="
                                    + (credential == null ? "missing" : credential.getType()));
                            if (credential == null) {
                                failAndSignOut(activity.getString(
                                        R.string.social_google_unavailable));
                                return;
                            }
                            handleGoogleCredential(credential);
                        }

                        @Override
                        public void onError(GetCredentialException e) {
                            handleGoogleCredentialError(e, mode);
                        }
                    });
        } catch (Exception e) {
            setBusy(false);
            Log.e(TAG, "Google stage 1/8 failed: Credential Manager setup; mode=" + mode
                    + ", exception=" + e.getClass().getSimpleName(), e);
            listener.onError(activity.getString(R.string.social_google_config_error));
        }
    }

    private void handleGoogleCredentialError(GetCredentialException error,
                                             GoogleRequestMode mode) {
        if (error instanceof GetCredentialCancellationException) {
            setBusy(false);
            Log.i(TAG, "Google stage 2/8: cancelled by user; mode=" + mode);
            listener.onError(activity.getString(R.string.social_google_cancelled));
            return;
        }

        String exception = error == null ? "unknown" : error.getClass().getSimpleName();
        String message = error == null ? "none" : error.getMessage();
        String type = credentialErrorType(error);
        Log.w(TAG, "Google stage 2/8 failed; mode=" + mode + ", exception=" + exception
                + ", type=" + type + ", message=" + message, error);

        boolean noCredential = error instanceof NoCredentialException;
        boolean transactionTooLarge = hasTransactionTooLarge(error);

        if (mode != GoogleRequestMode.SIGN_IN_BUTTON && transactionTooLarge) {
            if (continueWithNextRequest(GoogleRequestMode.SIGN_IN_BUTTON,
                    "TransactionTooLargeException; switching to explicit button flow")) {
                return;
            }
            setBusy(false);
            return;
        }

        if (mode == GoogleRequestMode.AUTHORIZED_ACCOUNTS && noCredential) {
            if (continueWithNextRequest(GoogleRequestMode.ALL_ACCOUNTS,
                    "no authorized account returned; retrying with all accounts")) {
                return;
            }
            setBusy(false);
            return;
        }

        if (mode == GoogleRequestMode.ALL_ACCOUNTS && noCredential) {
            if (continueWithNextRequest(GoogleRequestMode.SIGN_IN_BUTTON,
                    "no account returned by bottom sheet; using explicit button flow")) {
                return;
            }
            setBusy(false);
            return;
        }

        setBusy(false);
        if (noCredential) {
            listener.onError(activity.getString(R.string.social_google_unavailable));
            return;
        }

        listener.onError(activity.getString(R.string.social_google_config_error));
    }

    private boolean continueWithNextRequest(GoogleRequestMode mode, String reason) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return false;
        }
        Log.i(TAG, "Google stage 1/8: " + reason);
        requestGoogleCredential(mode);
        return true;
    }

    private static String credentialErrorType(GetCredentialException error) {
        if (error == null) {
            return "unknown";
        }
        try {
            java.lang.reflect.Method method = error.getClass().getMethod("getType");
            Object value = method.invoke(error);
            return value == null ? "unknown" : value.toString();
        } catch (Exception ignored) {
            return "unavailable";
        }
    }

    private static boolean hasTransactionTooLarge(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof android.os.TransactionTooLargeException
                    || "android.os.TransactionTooLargeException".equals(current.getClass().getName())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public void dispose() {
        if (cancellationSignal != null) {
            cancellationSignal.cancel();
            cancellationSignal = null;
        }
    }

    private void handleGoogleCredential(Credential credential) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {
            Log.w(TAG, "Google stage 2/8 failed: unexpected credential type="
                    + credential.getType());
            failAndSignOut(activity.getString(R.string.social_google_config_error));
            return;
        }

        try {
            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(credential.getData());
            String idToken = googleCredential.getIdToken();
            if (TextUtils.isEmpty(idToken)) {
                Log.w(TAG, "Google stage 3/8 failed: empty ID token");
                failAndSignOut(activity.getString(R.string.social_google_config_error));
                return;
            }

            Log.i(TAG, "Google stage 3/8: ID token parsed; emailPresent="
                    + !TextUtils.isEmpty(googleCredential.getEmail())
                    + ", namePresent=" + !TextUtils.isEmpty(googleCredential.getDisplayName()));
            SocialIdentity identity = new SocialIdentity(
                    AuthConfig.PROVIDER_GOOGLE,
                    googleCredential.getId(),
                    googleCredential.getEmail(),
                    googleCredential.getDisplayName());
            authenticateWithFirebase(
                    GoogleAuthProvider.getCredential(idToken, null),
                    identity);
        } catch (Exception e) {
            Log.w(TAG, "Google stage 3/8 failed: ID token could not be parsed; exception="
                    + e.getClass().getSimpleName() + ", message=" + e.getMessage(), e);
            failAndSignOut(activity.getString(R.string.social_google_config_error));
        }
    }

    private void authenticateWithFirebase(AuthCredential credential,
                                          SocialIdentity providerIdentity) {
        FirebaseAuth auth = AuthConfig.getFirebaseAuth(activity);
        if (auth == null) {
            Log.e(TAG, "Firebase stage 4/8 failed: FirebaseAuth unavailable");
            failAndSignOut(activity.getString(R.string.social_firebase_init_failed));
            return;
        }

        Log.i(TAG, "Firebase stage 4/8: signInWithCredential started; provider="
                + providerIdentity.provider);
        auth.signInWithCredential(credential)
                .addOnCompleteListener(activity, task -> {
                    if (!task.isSuccessful()) {
                        Exception error = task.getException();
                        String errorCode = error instanceof FirebaseAuthException
                                ? ((FirebaseAuthException) error).getErrorCode() : "unknown";
                        Log.w(TAG, "Firebase stage 4/8 failed: provider="
                                + providerIdentity.provider + ", code=" + errorCode
                                + ", exception=" + (error == null
                                ? "unknown" : error.getClass().getSimpleName()));
                        failAndSignOut(firebaseErrorMessage(errorCode));
                        return;
                    }

                    FirebaseUser firebaseUser = task.getResult() == null
                            ? null : task.getResult().getUser();
                    if (firebaseUser == null) {
                        firebaseUser = auth.getCurrentUser();
                    }
                    if (firebaseUser == null) {
                        Log.e(TAG, "Firebase stage 5/8 failed: authenticated user missing");
                        failAndSignOut(activity.getString(R.string.social_auth_failed));
                        return;
                    }

                    String firebaseUid = firebaseUser.getUid();
                    Log.i(TAG, "Firebase stage 5/8: success; uidPresent="
                            + !TextUtils.isEmpty(firebaseUid)
                            + ", emailPresent="
                            + !TextUtils.isEmpty(firebaseUser.getEmail()));

                    String email = firstNonEmpty(firebaseUser.getEmail(),
                            providerIdentity.email);
                    String displayName = firstNonEmpty(firebaseUser.getDisplayName(),
                            providerIdentity.displayName);
                    SocialIdentity resolvedIdentity = new SocialIdentity(
                            providerIdentity.provider,
                            firstNonEmpty(firebaseUid, providerIdentity.providerUserId),
                            email,
                            displayName);

                    if (TextUtils.isEmpty(resolvedIdentity.email)) {
                        failAndSignOut(activity.getString(R.string.social_auth_no_email));
                        return;
                    }
                    completeLocalAuthentication(resolvedIdentity, auth);
                });
    }

    private void completeLocalAuthentication(SocialIdentity identity, FirebaseAuth auth) {
        Log.i(TAG, "Local account stage 6/8: checking provider mapping; provider="
                + identity.provider);
        User linkedUser = databaseHelper.getUserByProvider(
                identity.provider, identity.providerUserId);
        if (linkedUser != null) {
            Log.i(TAG, "Local account stage 6/8: existing provider mapping found");
            finishSuccess(linkedUser, identity.provider);
            return;
        }

        String email = PasswordUtils.normalizeEmail(identity.email);
        Log.i(TAG, "Local account stage 6/8: provider mapping absent; checking email");
        User existingUser = databaseHelper.getUserByEmail(email);
        if (existingUser != null) {
            Log.i(TAG, "Local account stage 6/8: existing local email requires linking");
            showLinkPasswordDialog(existingUser, identity, auth);
            return;
        }

        Log.i(TAG, "Local account stage 7/8: creating local social account");
        long userId = databaseHelper.createSocialUser(
                identity.displayName, email, identity.provider, identity.providerUserId);
        if (userId <= 0) {
            User concurrentUser = databaseHelper.getUserByProvider(
                    identity.provider, identity.providerUserId);
            if (concurrentUser != null) {
                Log.i(TAG, "Local account stage 7/8: concurrent account creation reused");
                finishSuccess(concurrentUser, identity.provider);
                return;
            }
            Log.e(TAG, "Local account stage 7/8 failed: createSocialUser returned "
                    + userId);
            failAndSignOut(activity.getString(R.string.social_local_account_failed));
            return;
        }

        String displayName = TextUtils.isEmpty(identity.displayName)
                ? email : identity.displayName;
        User newUser = databaseHelper.getUserById(userId);
        if (newUser == null) {
            newUser = new User(userId, displayName, email, null);
        }
        Log.i(TAG, "Local account stage 7/8: local account ready");
        finishSuccess(newUser, identity.provider);
    }

    private void showLinkPasswordDialog(User existingUser, SocialIdentity identity,
                                        FirebaseAuth auth) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            failAndSignOut(activity.getString(R.string.social_link_failed));
            return;
        }

        View content = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_link_social_account, null, false);
        TextInputLayout passwordLayout = content.findViewById(R.id.tilLinkPassword);
        EditText passwordInput = content.findViewById(R.id.etLinkPassword);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.social_link_title)
                .setMessage(activity.getString(
                        R.string.social_link_message,
                        activity.getString(R.string.auth_provider_google),
                        existingUser.getEmail()))
                .setView(content)
                .setNegativeButton(R.string.cancel, (d, which) -> {
                    AuthConfig.signOutProviders(activity);
                    setBusy(false);
                })
                .setPositiveButton(R.string.social_link_action, null)
                .create();
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnCancelListener(d -> {
            AuthConfig.signOutProviders(activity);
            setBusy(false);
        });
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            passwordLayout.setError(null);
            String password = passwordInput.getText() == null
                    ? "" : passwordInput.getText().toString();
            if (password.isEmpty()) {
                passwordLayout.setError(activity.getString(R.string.password_required));
                return;
            }
            if (!PasswordUtils.verifyPassword(password, existingUser.getPasswordHash())) {
                passwordLayout.setError(activity.getString(
                        R.string.social_link_wrong_password));
                return;
            }

            boolean linked = databaseHelper.addAuthProvider(
                    existingUser.getUserId(), identity.provider, identity.providerUserId);
            if (!linked) {
                dialog.dismiss();
                auth.signOut();
                failAndSignOut(activity.getString(R.string.social_link_failed));
                return;
            }

            dialog.dismiss();
            Log.i(TAG, "Local account stage 6/8: existing account linked");
            finishSuccess(existingUser, identity.provider);
        });
    }

    private void finishSuccess(User user, String provider) {
        sessionManager.saveSession(user, provider);
        Log.i(TAG, "Session stage 8/8: session saved; notifying UI to open dashboard");
        setBusy(false);
        if (!activity.isFinishing() && !activity.isDestroyed()) {
            listener.onAuthenticated(user);
        }
    }

    private void failAndSignOut(String message) {
        AuthConfig.signOutProviders(activity);
        setBusy(false);
        listener.onError(message);
    }

    private void setBusy(boolean loading) {
        busy = loading;
        listener.onLoadingChanged(loading);
    }

    private String firebaseErrorMessage(String errorCode) {
        if ("ERROR_NETWORK_REQUEST_FAILED".equals(errorCode)) {
            return activity.getString(R.string.social_auth_network_error);
        }
        if ("ERROR_USER_DISABLED".equals(errorCode)) {
            return activity.getString(R.string.social_auth_account_disabled);
        }
        if ("ERROR_TOO_MANY_REQUESTS".equals(errorCode)) {
            return activity.getString(R.string.social_auth_too_many_requests);
        }
        if ("ERROR_OPERATION_NOT_ALLOWED".equals(errorCode)
                || "ERROR_APP_NOT_AUTHORIZED".equals(errorCode)
                || "ERROR_INVALID_PROVIDER_ID".equals(errorCode)
                || "ERROR_INVALID_IDP_RESPONSE".equals(errorCode)) {
            return activity.getString(R.string.social_google_config_error);
        }
        return activity.getString(R.string.social_auth_failed);
    }

    private boolean hasNetworkConnection() {
        ConnectivityManager manager = (ConnectivityManager) activity
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return true;
        }
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private void logGoogleConfiguration() {
        try {
            com.google.firebase.FirebaseApp app = AuthConfig.getFirebaseApp(activity);
            String projectId = app == null ? "missing" : app.getOptions().getProjectId();
            String applicationId = app == null
                    ? "missing" : app.getOptions().getApplicationId();
            Log.i(TAG, "Google configuration: package=" + activity.getPackageName()
                    + ", firebaseProject=" + projectId
                    + ", firebaseAppId=" + applicationId
                    + ", webClientConfigured="
                    + !TextUtils.isEmpty(activity.getString(R.string.default_web_client_id)));
        } catch (RuntimeException e) {
            Log.w(TAG, "Google configuration could not be inspected; exception="
                    + e.getClass().getSimpleName());
        }
    }

    private void logApkSigningCertificate() {
        try {
            PackageManager packageManager = activity.getPackageManager();
            String packageName = activity.getPackageName();
            Signature[] signatures;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo packageInfo = packageManager.getPackageInfo(
                        packageName, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo signingInfo = packageInfo.signingInfo;
                if (signingInfo == null) {
                    Log.w(TAG, "Google APK signing: no signing information");
                    return;
                }
                signatures = signingInfo.hasMultipleSigners()
                        ? signingInfo.getApkContentsSigners()
                        : signingInfo.getSigningCertificateHistory();
            } else {
                PackageInfo packageInfo = packageManager.getPackageInfo(
                        packageName, PackageManager.GET_SIGNATURES);
                signatures = packageInfo.signatures;
            }

            if (signatures == null || signatures.length == 0) {
                Log.w(TAG, "Google APK signing: no certificate");
                return;
            }

            byte[] certificate = signatures[0].toByteArray();
            String sha1 = digest(certificate, "SHA-1");
            String sha256 = digest(certificate, "SHA-256");
            Log.i(TAG, "Google APK signing: SHA-1=" + sha1 + ", SHA-256=" + sha256);
        } catch (Exception e) {
            Log.w(TAG, "Google APK signing could not be inspected; exception="
                    + e.getClass().getSimpleName());
        }
    }

    private static String digest(byte[] data, String algorithm) throws Exception {
        byte[] hash = MessageDigest.getInstance(algorithm).digest(data);
        StringBuilder value = new StringBuilder(hash.length * 3);
        for (byte item : hash) {
            if (value.length() > 0) {
                value.append(':');
            }
            value.append(String.format(Locale.US, "%02X", item & 0xFF));
        }
        return value.toString();
    }

    private static String firstNonEmpty(String first, String second) {
        if (!TextUtils.isEmpty(first)) {
            return first;
        }
        return TextUtils.isEmpty(second) ? "" : second;
    }

    private static final class SocialIdentity {
        final String provider;
        final String providerUserId;
        final String email;
        final String displayName;

        SocialIdentity(String provider, String providerUserId, String email,
                       String displayName) {
            this.provider = provider;
            this.providerUserId = providerUserId;
            this.email = email;
            this.displayName = displayName;
        }
    }
}
