package com.example.personalexpensetracker.utils;

import android.content.Context;
import android.text.TextUtils;

import com.example.personalexpensetracker.BuildConfig;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

/**
 * Uses the default Firebase app created by google-services.json through the
 * Google Services Gradle plugin. auth.properties is only used for the Google
 * Web OAuth client fallback.
 */
public final class AuthConfig {

    public static final String PROVIDER_GOOGLE = "google";

    private AuthConfig() {
    }

    public static boolean isFirebaseConfigured(Context context) {
        return getFirebaseApp(context) != null;
    }

    public static boolean isGoogleConfigured(Context context) {
        return getMissingGoogleProperties(context).isEmpty();
    }

    public static String getMissingGoogleProperties(Context context) {
        List<String> missing = new ArrayList<>();
        addMissingFirebaseConfiguration(context, missing);
        if (TextUtils.isEmpty(getGoogleWebClientId())) {
            missing.add("Google Web OAuth client ID "
                    + "(google.webClientId or google-services.json)");
        }
        return TextUtils.join(", ", missing);
    }

    private static void addMissingFirebaseConfiguration(Context context,
                                                        List<String> missing) {
        if (getFirebaseApp(context) == null) {
            missing.add("Firebase configuration (google-services.json)");
        }
    }

    public static String getGoogleWebClientId() {
        return BuildConfig.AUTH_GOOGLE_WEB_CLIENT_ID;
    }

    public static FirebaseApp getFirebaseApp(Context context) {
        try {
            return FirebaseApp.getInstance();
        } catch (IllegalStateException ignored) {
            // FirebaseInitProvider may not have initialized the default app yet.
        }

        try {
            return FirebaseApp.initializeApp(context.getApplicationContext());
        } catch (RuntimeException unavailable) {
            return null;
        }
    }

    public static FirebaseAuth getFirebaseAuth(Context context) {
        FirebaseApp app = getFirebaseApp(context);
        return app == null ? null : FirebaseAuth.getInstance(app);
    }

    public static void signOutProviders(Context context) {
        for (FirebaseApp app : FirebaseApp.getApps(context.getApplicationContext())) {
            try {
                FirebaseAuth.getInstance(app).signOut();
            } catch (RuntimeException ignored) {
                // A partially configured Firebase project must not block logout.
            }
        }
    }
}
