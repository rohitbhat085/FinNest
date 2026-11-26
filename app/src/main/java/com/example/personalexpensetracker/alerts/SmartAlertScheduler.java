package com.example.personalexpensetracker.alerts;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.personalexpensetracker.utils.SessionManager;

import java.util.Calendar;
import java.util.concurrent.TimeUnit;

/**
 * One unique daily job for the whole app. The worker itself always reads the
 * current SessionManager user, so a stale job can never alert for a previous
 * account and repeated app starts never create duplicate jobs.
 */
public final class SmartAlertScheduler {

    private static final String WORK_NAME = "finnest_smart_alerts_daily";

    private SmartAlertScheduler() {
    }

    public static void schedule(Context context) {
        long userId = new SessionManager(context).getUserId();
        int hour = AlertPreferences.getSummaryHour(context, userId);
        int minute = AlertPreferences.getSummaryMinute(context, userId);

        Calendar now = Calendar.getInstance();
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, hour);
        next.set(Calendar.MINUTE, minute);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (!next.after(now)) {
            next.add(Calendar.DAY_OF_MONTH, 1);
        }

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                SmartAlertWorker.class, 24, TimeUnit.HOURS)
                .setInitialDelay(next.getTimeInMillis() - now.getTimeInMillis(),
                        TimeUnit.MILLISECONDS)
                .build();
        WorkManager.getInstance(context.getApplicationContext()).enqueueUniquePeriodicWork(
                WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request);
    }
}
