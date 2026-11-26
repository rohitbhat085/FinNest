package com.example.personalexpensetracker.utils;

import android.content.Context;

import java.util.Calendar;

/**
 * Immutable description of the currently selected Analytics period.
 * Dates use the existing yyyy-MM-dd database format.
 */
public final class AnalyticsPeriod {

    public enum Type {
        WEEK, MONTH, YEAR
    }

    private final Type type;
    private final String startDate;

    private AnalyticsPeriod(Type type, String canonicalStart) {
        this.type = type;
        this.startDate = canonicalStart;
    }

    public static AnalyticsPeriod current(Type type) {
        return new AnalyticsPeriod(type, canonical(type, DateUtils.today()));
    }

    public static AnalyticsPeriod fromStart(Type type, String rawStart) {
        return new AnalyticsPeriod(type, canonical(type, rawStart));
    }

    private static String canonical(Type type, String rawDate) {
        if (type == Type.WEEK) {
            return DateUtils.startOfWeek(rawDate);
        }
        int year = DateUtils.getYear(rawDate);
        if (type == Type.MONTH) {
            return DateUtils.startOfMonth(year, DateUtils.getMonth(rawDate));
        }
        return DateUtils.startOfYear(year);
    }

    public Type getType() {
        return type;
    }

    public String getStartDate() {
        return startDate;
    }

    /**
     * Exclusive end date, matching the SQL "date < ?" pattern used across the app.
     */
    public String getEndDateExclusive() {
        if (type == Type.WEEK) {
            return DateUtils.addDays(startDate, 7);
        }
        if (type == Type.MONTH) {
            return DateUtils.startOfNextMonth(getYear(), getMonth());
        }
        return DateUtils.startOfNextYear(getYear());
    }

    public int getTotalDays() {
        return DateUtils.daysBetween(startDate, getEndDateExclusive());
    }

    public int getYear() {
        return DateUtils.getYear(startDate);
    }

    public int getMonth() {
        return DateUtils.getMonth(startDate);
    }

    public AnalyticsPeriod shift(int delta) {
        if (type == Type.WEEK) {
            return new AnalyticsPeriod(type, DateUtils.addDays(startDate, delta * 7));
        }
        if (type == Type.MONTH) {
            Calendar calendar = DateUtils.toCalendar(startDate);
            calendar.add(Calendar.MONTH, delta);
            return new AnalyticsPeriod(type,
                    DateUtils.startOfMonth(calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH) + 1));
        }
        return new AnalyticsPeriod(type, DateUtils.startOfYear(getYear() + delta));
    }

    public boolean canGoToNext() {
        return shift(1).getStartDate().compareTo(DateUtils.today()) <= 0;
    }

    public boolean containsToday() {
        String today = DateUtils.today();
        return today.compareTo(startDate) >= 0
                && today.compareTo(getEndDateExclusive()) < 0;
    }

    public String label(Context context) {
        if (type == Type.WEEK) {
            String endInclusive = DateUtils.addDays(getEndDateExclusive(), -1);
            return context.getString(com.example.personalexpensetracker.R.string
                    .analytics_period_week_label, DateUtils.toDisplayDate(startDate))
                    + " – " + DateUtils.toDisplayDate(endInclusive);
        }
        if (type == Type.MONTH) {
            return DateUtils.fullMonthYear(getMonth(), getYear());
        }
        return String.valueOf(getYear());
    }
}
