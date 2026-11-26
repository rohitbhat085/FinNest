package com.example.personalexpensetracker;

import android.app.Application;

import com.example.personalexpensetracker.alerts.SmartAlertScheduler;
import com.example.personalexpensetracker.utils.ThemeManager;

public class FinNestApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.initialize(this);
        SmartAlertScheduler.schedule(this);
    }
}
