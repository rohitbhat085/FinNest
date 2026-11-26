package com.example.personalexpensetracker.alerts;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.personalexpensetracker.utils.SessionManager;

/**
 * Smart Alert preferences are stored per user in the existing session
 * SharedPreferences file. They never touch expenses or budget records.
 */
public final class AlertPreferences {

    private static final String PREFIX = "smart_alert_";
    private static final String MASTER = "master_enabled";
    private static final String MONTHLY = "monthly_enabled";
    private static final String CATEGORY = "category_enabled";
    private static final String DAILY = "daily_enabled";
    private static final String UNUSUAL = "unusual_enabled";
    private static final String INCREASE = "increase_enabled";
    private static final String THRESHOLD_50 = "monthly_50";
    private static final String THRESHOLD_75 = "monthly_75";
    private static final String THRESHOLD_80 = "monthly_80";
    private static final String THRESHOLD_90 = "monthly_90";
    private static final String THRESHOLD_100 = "monthly_100";
    private static final String DAILY_LIMIT = "daily_limit";
    private static final String UNUSUAL_MULTIPLIER = "unusual_multiplier";
    private static final String INCREASE_PERCENT = "increase_percent";
    private static final String SOUND = "sound_enabled";
    private static final String VIBRATION = "vibration_enabled";
    private static final String SUMMARY_HOUR = "summary_hour";
    private static final String SUMMARY_MINUTE = "summary_minute";

    public static final double DEFAULT_DAILY_LIMIT = 500d;
    public static final double DEFAULT_UNUSUAL_MULTIPLIER = 2d;
    public static final double DEFAULT_INCREASE_PERCENT = 30d;
    public static final int DEFAULT_SUMMARY_HOUR = 20;
    public static final int DEFAULT_SUMMARY_MINUTE = 0;

    private AlertPreferences() {
    }

    private static String key(String name, long userId) {
        return PREFIX + name + "_" + userId;
    }

    private static SharedPreferences prefs(Context context) {
        return SessionManager.getPreferences(context);
    }

    public static boolean isMasterEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(MASTER, userId), false);
    }

    public static void setMasterEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(MASTER, userId), enabled).apply();
    }

    public static boolean isMonthlyEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(MONTHLY, userId), true);
    }

    public static void setMonthlyEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(MONTHLY, userId), enabled).apply();
    }

    public static boolean isCategoryEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(CATEGORY, userId), true);
    }

    public static void setCategoryEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(CATEGORY, userId), enabled).apply();
    }

    public static boolean isDailyEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(DAILY, userId), true);
    }

    public static void setDailyEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(DAILY, userId), enabled).apply();
    }

    public static boolean isUnusualEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(UNUSUAL, userId), true);
    }

    public static void setUnusualEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(UNUSUAL, userId), enabled).apply();
    }

    public static boolean isIncreaseEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(INCREASE, userId), true);
    }

    public static void setIncreaseEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(INCREASE, userId), enabled).apply();
    }

    public static boolean isMonthlyThresholdEnabled(Context context, long userId, int percent) {
        String name;
        switch (percent) {
            case 50:
                name = THRESHOLD_50;
                break;
            case 75:
                name = THRESHOLD_75;
                break;
            case 80:
                name = THRESHOLD_80;
                break;
            case 90:
                name = THRESHOLD_90;
                break;
            default:
                name = THRESHOLD_100;
                break;
        }
        return prefs(context).getBoolean(key(name, userId), true);
    }

    public static void setMonthlyThresholdEnabled(Context context, long userId, int percent,
                                                  boolean enabled) {
        String name;
        switch (percent) {
            case 50:
                name = THRESHOLD_50;
                break;
            case 75:
                name = THRESHOLD_75;
                break;
            case 80:
                name = THRESHOLD_80;
                break;
            case 90:
                name = THRESHOLD_90;
                break;
            default:
                name = THRESHOLD_100;
                break;
        }
        prefs(context).edit().putBoolean(key(name, userId), enabled).apply();
    }

    public static double getDailyLimit(Context context, long userId) {
        return prefs(context).getFloat(key(DAILY_LIMIT, userId), (float) DEFAULT_DAILY_LIMIT);
    }

    public static void setDailyLimit(Context context, long userId, double limit) {
        prefs(context).edit().putFloat(key(DAILY_LIMIT, userId), (float) limit).apply();
    }

    public static double getUnusualMultiplier(Context context, long userId) {
        return prefs(context).getFloat(key(UNUSUAL_MULTIPLIER, userId),
                (float) DEFAULT_UNUSUAL_MULTIPLIER);
    }

    public static void setUnusualMultiplier(Context context, long userId, double multiplier) {
        prefs(context).edit().putFloat(key(UNUSUAL_MULTIPLIER, userId), (float) multiplier).apply();
    }

    public static double getIncreasePercent(Context context, long userId) {
        return prefs(context).getFloat(key(INCREASE_PERCENT, userId),
                (float) DEFAULT_INCREASE_PERCENT);
    }

    public static void setIncreasePercent(Context context, long userId, double percent) {
        prefs(context).edit().putFloat(key(INCREASE_PERCENT, userId), (float) percent).apply();
    }

    public static boolean isSoundEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(SOUND, userId), true);
    }

    public static void setSoundEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(SOUND, userId), enabled).apply();
    }

    public static boolean isVibrationEnabled(Context context, long userId) {
        return prefs(context).getBoolean(key(VIBRATION, userId), true);
    }

    public static void setVibrationEnabled(Context context, long userId, boolean enabled) {
        prefs(context).edit().putBoolean(key(VIBRATION, userId), enabled).apply();
    }

    public static int getSummaryHour(Context context, long userId) {
        return prefs(context).getInt(key(SUMMARY_HOUR, userId), DEFAULT_SUMMARY_HOUR);
    }

    public static int getSummaryMinute(Context context, long userId) {
        return prefs(context).getInt(key(SUMMARY_MINUTE, userId), DEFAULT_SUMMARY_MINUTE);
    }

    public static void setSummaryTime(Context context, long userId, int hour, int minute) {
        prefs(context).edit()
                .putInt(key(SUMMARY_HOUR, userId), hour)
                .putInt(key(SUMMARY_MINUTE, userId), minute)
                .apply();
    }

    public static int activeTypeCount(Context context, long userId) {
        int count = 0;
        if (isMonthlyEnabled(context, userId)) {
            count++;
        }
        if (isCategoryEnabled(context, userId)) {
            count++;
        }
        if (isDailyEnabled(context, userId)) {
            count++;
        }
        if (isUnusualEnabled(context, userId)) {
            count++;
        }
        if (isIncreaseEnabled(context, userId)) {
            count++;
        }
        return count;
    }
}
