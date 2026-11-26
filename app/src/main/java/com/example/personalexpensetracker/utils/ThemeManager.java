package com.example.personalexpensetracker.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeManager {

    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";
    private static final String PREFERENCE_KEY_THEME = "selected_theme";

    private ThemeManager() {
    }

    public static void initialize(Context context) {
        AppCompatDelegate.setDefaultNightMode(toNightMode(getSavedTheme(context)));
    }

    public static String getSavedTheme(Context context) {
        return SessionManager.getPreferences(context)
                .getString(PREFERENCE_KEY_THEME, THEME_DARK);
    }

    public static boolean isDarkTheme(Context context) {
        return THEME_DARK.equals(getSavedTheme(context));
    }

    public static void setTheme(Context context, String theme) {
        String resolvedTheme = resolveTheme(theme);
        SharedPreferences preferences = SessionManager.getPreferences(context);
        preferences.edit().putString(PREFERENCE_KEY_THEME, resolvedTheme).apply();
        AppCompatDelegate.setDefaultNightMode(toNightMode(resolvedTheme));
    }

    public static void applyDarkMode(Context context) {
        setTheme(context, THEME_DARK);
    }

    public static void applyLightMode(Context context) {
        setTheme(context, THEME_LIGHT);
    }

    private static String resolveTheme(String theme) {
        return THEME_LIGHT.equals(theme) ? THEME_LIGHT : THEME_DARK;
    }

    private static int toNightMode(String theme) {
        return THEME_DARK.equals(theme)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO;
    }
}
