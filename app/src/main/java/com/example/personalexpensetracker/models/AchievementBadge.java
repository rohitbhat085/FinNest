package com.example.personalexpensetracker.models;

public class AchievementBadge {

    private final String code;
    private final String title;
    private final String description;
    private final int iconRes;
    private final boolean unlocked;
    private final String unlockedAt;

    public AchievementBadge(String code, String title, String description, int iconRes,
                            boolean unlocked, String unlockedAt) {
        this.code = code;
        this.title = title;
        this.description = description;
        this.iconRes = iconRes;
        this.unlocked = unlocked;
        this.unlockedAt = unlockedAt;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getIconRes() {
        return iconRes;
    }

    public boolean isUnlocked() {
        return unlocked;
    }

    public String getUnlockedAt() {
        return unlockedAt;
    }
}
