package com.example.personalexpensetracker.alerts;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.activities.MainActivity;

/**
 * Single notification channel and one stable notification per alert/threshold.
 */
public final class SmartAlertNotifier {

    public static final String CHANNEL_ID = "finnest_smart_alerts";
    public static final String CHANNEL_NAME = "FinNest Smart Alerts";
    public static final String EXTRA_TARGET_SCREEN = "smart_alert_target_screen";
    public static final String TITLE = "FinNest Smart Alert";

    private SmartAlertNotifier() {
    }

    public static NotificationManager manager(Context context) {
        return (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static boolean canPost(Context context) {
        NotificationManager manager = manager(context);
        return manager != null && manager.areNotificationsEnabled();
    }

    /**
     * Creates the channel once; subsequent calls only update the user's
     * sound/vibration preferences for that same channel.
     */
    public static void syncChannel(Context context, boolean sound, boolean vibration) {
        NotificationManager manager = manager(context);
        if (manager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel existing = manager.getNotificationChannel(CHANNEL_ID);
        NotificationChannel channel = existing != null
                ? existing
                : new NotificationChannel(CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Budget, spending and category alerts from FinNest");
        channel.enableVibration(vibration);
        if (vibration) {
            channel.setVibrationPattern(new long[]{0, 180, 120, 180});
        } else {
            channel.setVibrationPattern(null);
        }
        if (sound) {
            channel.setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                    android.app.Notification.AUDIO_ATTRIBUTES_DEFAULT);
        } else {
            channel.setSound(null, null);
        }
        manager.createNotificationChannel(channel);
    }

    public static int notificationId(String alertType, String periodKey) {
        int hash = (alertType.hashCode() * 31 + periodKey.hashCode()) & 0x7fffffff;
        return hash % Integer.MAX_VALUE + 1;
    }

    public static void notify(Context context, String alertType, String periodKey,
                              String message, String targetScreen) {
        NotificationManager manager = manager(context);
        if (manager == null || !canPost(context)) {
            return;
        }

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(EXTRA_TARGET_SCREEN, targetScreen);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pendingIntent = PendingIntent.getActivity(context,
                notificationId(alertType, periodKey), intent, flags);

        boolean sound = AlertPreferences.isSoundEnabled(context, currentUserId(context));
        boolean vibration = AlertPreferences.isVibrationEnabled(context, currentUserId(context));
        syncChannel(context, sound, vibration);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_finnest_monochrome)
                .setContentTitle(TITLE)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true);
        if (!vibration) {
            builder.setVibrate(new long[0]);
        }
        if (!sound) {
            builder.setSound(null);
        }
        manager.notify(notificationId(alertType, periodKey), builder.build());
    }

    public static void cancel(Context context, String alertType, String periodKey) {
        NotificationManager manager = manager(context);
        if (manager != null) {
            manager.cancel(notificationId(alertType, periodKey));
        }
    }

    private static long currentUserId(Context context) {
        return new com.example.personalexpensetracker.utils.SessionManager(context).getUserId();
    }
}
