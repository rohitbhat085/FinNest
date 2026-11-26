package com.example.personalexpensetracker.alerts;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class SmartAlertWorker extends Worker {

    public SmartAlertWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        try {
            SmartAlertEngine.evaluate(getApplicationContext());
            return Result.success();
        } catch (Exception e) {
            return Result.failure();
        }
    }
}
