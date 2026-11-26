package com.example.personalexpensetracker.models;

import com.example.personalexpensetracker.utils.DateUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Challenge {

    public static final String STATUS_ACTIVE = "Active";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_CANCELLED = "Cancelled";

    private long challengeId;
    private long userId;
    private String challengeName;
    private String startDate;
    private String endDate;
    private double dailyAllowance;
    private String description;
    private String status;
    private String createdAt;

    public Challenge() {
    }

    public long getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(long challengeId) {
        this.challengeId = challengeId;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getChallengeName() {
        return challengeName;
    }

    public void setChallengeName(String challengeName) {
        this.challengeName = challengeName;
    }

    public String getStartDate() {
        return startDate;
    }

    public void setStartDate(String startDate) {
        this.startDate = startDate;
    }

    public String getEndDate() {
        return endDate;
    }

    public void setEndDate(String endDate) {
        this.endDate = endDate;
    }

    public double getDailyAllowance() {
        return dailyAllowance;
    }

    public void setDailyAllowance(double dailyAllowance) {
        this.dailyAllowance = dailyAllowance;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isCancelled() {
        return STATUS_CANCELLED.equals(status);
    }

    public int getDurationDays() {
        Date start = parse(startDate);
        Date end = parse(endDate);
        if (start == null || end == null) {
            return 0;
        }
        long diff = end.getTime() - start.getTime();
        return (int) (diff / (24L * 60L * 60L * 1000L)) + 1;
    }

    private Date parse(String date) {
        try {
            return new SimpleDateFormat(DateUtils.DB_DATE_PATTERN, Locale.US).parse(date);
        } catch (ParseException | NullPointerException e) {
            return null;
        }
    }
}
