package com.example.personalexpensetracker.models;

public class ChallengeDay {

    public static final String STATUS_COMPLETED = "completed";
    public static final String STATUS_SPENDING = "spending";
    public static final String STATUS_TODAY = "today";
    public static final String STATUS_UPCOMING = "upcoming";
    public static final String STATUS_MISSED = "missed";

    private final String date;
    private final double spent;
    private final double allowance;
    private final double saved;
    private final String status;
    private final boolean ended;

    public ChallengeDay(String date, double spent, double allowance, double saved,
                        String status, boolean ended) {
        this.date = date;
        this.spent = spent;
        this.allowance = allowance;
        this.saved = saved;
        this.status = status;
        this.ended = ended;
    }

    public String getDate() {
        return date;
    }

    public double getSpent() {
        return spent;
    }

    public double getAllowance() {
        return allowance;
    }

    public double getSaved() {
        return saved;
    }

    public String getStatus() {
        return status;
    }

    public boolean isEnded() {
        return ended;
    }

    public boolean isNoSpend() {
        return spent <= 0;
    }
}
