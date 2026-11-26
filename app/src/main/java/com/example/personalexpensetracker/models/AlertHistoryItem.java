package com.example.personalexpensetracker.models;

public class AlertHistoryItem {

    private final long id;
    private final String alertType;
    private final String title;
    private final String message;
    private final String targetScreen;
    private final String createdAt;

    public AlertHistoryItem(long id, String alertType, String title, String message,
                            String targetScreen, String createdAt) {
        this.id = id;
        this.alertType = alertType;
        this.title = title;
        this.message = message;
        this.targetScreen = targetScreen;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getAlertType() {
        return alertType;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getTargetScreen() {
        return targetScreen;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
