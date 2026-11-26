package com.example.personalexpensetracker.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.personalexpensetracker.models.User;

/**
 * Keeps the signed-in user's identity in SharedPreferences.
 * Only the user id, name and email are stored - never the password.
 */
public class SessionManager {

    private static final String PREFS_NAME = "expense_tracker_session";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_AUTH_PROVIDER = "auth_provider";
    private static final String KEY_SELECTED_MONTH = "selected_month";
    private static final String KEY_SELECTED_YEAR = "selected_year";

    public static final String PROVIDER_EMAIL = "email";

    private final SharedPreferences preferences;

    public SessionManager(Context context) {
        preferences = getPreferences(context);
    }

    public static SharedPreferences getPreferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(User user) {
        saveSession(user, PROVIDER_EMAIL);
    }

    public void saveSession(User user, String authProvider) {
        long previousUserId = preferences.getLong(KEY_USER_ID, -1L);
        SharedPreferences.Editor editor = preferences.edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putLong(KEY_USER_ID, user.getUserId())
                .putString(KEY_FULL_NAME, user.getFullName())
                .putString(KEY_EMAIL, user.getEmail())
                .putString(KEY_AUTH_PROVIDER,
                        authProvider == null || authProvider.isEmpty()
                                ? PROVIDER_EMAIL : authProvider);
        if (previousUserId != user.getUserId()) {
            editor.remove(KEY_SELECTED_MONTH);
            editor.remove(KEY_SELECTED_YEAR);
        }
        editor.apply();
    }

    public boolean isLoggedIn() {
        return preferences.getBoolean(KEY_LOGGED_IN, false)
                && preferences.getLong(KEY_USER_ID, -1L) > 0;
    }

    public long getUserId() {
        return preferences.getLong(KEY_USER_ID, -1L);
    }

    public String getFullName() {
        return preferences.getString(KEY_FULL_NAME, "");
    }

    public String getEmail() {
        return preferences.getString(KEY_EMAIL, "");
    }

    public String getAuthProvider() {
        return preferences.getString(KEY_AUTH_PROVIDER, PROVIDER_EMAIL);
    }

    public int getSelectedMonth() {
        int month = preferences.getInt(KEY_SELECTED_MONTH, 0);
        return month >= 1 && month <= 12 ? month : DateUtils.currentMonth();
    }

    public int getSelectedYear() {
        int year = preferences.getInt(KEY_SELECTED_YEAR, 0);
        return year > 0 ? year : DateUtils.currentYear();
    }

    public void saveSelectedPeriod(int year, int month) {
        preferences.edit()
                .putInt(KEY_SELECTED_MONTH, month)
                .putInt(KEY_SELECTED_YEAR, year)
                .apply();
    }

    public void logout() {
        preferences.edit()
                .remove(KEY_LOGGED_IN)
                .remove(KEY_USER_ID)
                .remove(KEY_FULL_NAME)
                .remove(KEY_EMAIL)
                .remove(KEY_AUTH_PROVIDER)
                .remove(KEY_SELECTED_MONTH)
                .remove(KEY_SELECTED_YEAR)
                .apply();
    }
}
