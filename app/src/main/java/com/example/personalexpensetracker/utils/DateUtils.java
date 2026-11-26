package com.example.personalexpensetracker.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * All dates are stored in SQLite as yyyy-MM-dd and times as HH:mm.
 * Display formats are kept separate so sorting always stays reliable.
 */
public final class DateUtils {

    public static final String DB_DATE_PATTERN = "yyyy-MM-dd";
    public static final String DB_TIME_PATTERN = "HH:mm";

    private static final String[] MONTH_NAMES = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    private static final String[] MONTH_SHORT_NAMES = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private DateUtils() {
    }

    public static String today() {
        return formatDate(new Date());
    }

    public static String currentTime() {
        return new SimpleDateFormat(DB_TIME_PATTERN, Locale.US).format(new Date());
    }

    public static String formatDate(Date date) {
        return new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).format(date);
    }

    public static String toDisplayDate(String dbDate) {
        try {
            Date date = new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).parse(dbDate);
            return new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(date);
        } catch (ParseException | NullPointerException e) {
            return dbDate == null ? "" : dbDate;
        }
    }

    public static String toDisplayTime(String dbTime) {
        try {
            Date date = new SimpleDateFormat(DB_TIME_PATTERN, Locale.US).parse(dbTime);
            return new SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(date);
        } catch (ParseException | NullPointerException e) {
            return dbTime == null ? "" : dbTime;
        }
    }

    public static String toDisplayDateTime(String dbDate, String dbTime) {
        return toDisplayDate(dbDate) + "  •  " + toDisplayTime(dbTime);
    }

    public static String monthName(int month) {
        if (month < 1 || month > 12) {
            return "";
        }
        return MONTH_NAMES[month - 1];
    }

    public static String monthShortName(int month) {
        if (month < 1 || month > 12) {
            return "";
        }
        return MONTH_SHORT_NAMES[month - 1];
    }

    public static String monthYear(int month, int year) {
        return monthShortName(month) + " " + year;
    }

    public static String fullMonthYear(int month, int year) {
        return monthName(month) + " " + year;
    }

    public static int currentMonth() {
        return Calendar.getInstance().get(Calendar.MONTH) + 1;
    }

    public static int currentYear() {
        return Calendar.getInstance().get(Calendar.YEAR);
    }

    public static int getYear(String dbDate) {
        try {
            return Integer.parseInt(dbDate.substring(0, 4));
        } catch (RuntimeException e) {
            return currentYear();
        }
    }

    public static int getMonth(String dbDate) {
        try {
            return Integer.parseInt(dbDate.substring(5, 7));
        } catch (RuntimeException e) {
            return currentMonth();
        }
    }

    public static String buildDbDate(int year, int month, int dayOfMonth) {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, dayOfMonth);
    }

    public static String buildDbTime(int hourOfDay, int minute) {
        return String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
    }

    public static String yesterday() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, -1);
        return formatDate(calendar.getTime());
    }

    public static String addDays(String dbDate, int days) {
        Calendar calendar = toCalendar(dbDate);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return formatDate(calendar.getTime());
    }

    /**
     * Number of calendar days from start (inclusive) to end (exclusive).
     */
    public static int daysBetween(String startDate, String endDateExclusive) {
        Calendar start = toCalendar(startDate);
        Calendar end = toCalendar(endDateExclusive);
        long diff = end.getTimeInMillis() - start.getTimeInMillis();
        return (int) Math.round(diff / (24d * 60d * 60d * 1000d));
    }

    public static int daysInMonth(int year, int month) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, 1);
        return calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
    }

    public static String startOfWeek(String dbDate) {
        Calendar calendar = toCalendar(dbDate);
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        return formatDate(calendar.getTime());
    }

    public static String startOfNextWeek(String dbDate) {
        return addDays(startOfWeek(dbDate), 7);
    }

    public static String startOfCurrentMonth() {
        return startOfMonth(currentYear(), currentMonth());
    }

    public static String startOfLastMonth() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        calendar.add(Calendar.MONTH, -1);
        return formatDate(calendar.getTime());
    }

    public static String startOfYear(int year) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, Calendar.JANUARY, 1);
        return formatDate(calendar.getTime());
    }

    public static String startOfNextYear(int year) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year + 1, Calendar.JANUARY, 1);
        return formatDate(calendar.getTime());
    }

    public static String startOfMonth(int year, int month) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, 1);
        return formatDate(calendar.getTime());
    }

    public static String startOfNextMonth(int year, int month) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, 1);
        calendar.add(Calendar.MONTH, 1);
        return formatDate(calendar.getTime());
    }

    public static String dateForPeriod(int year, int month) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, 1);
        int maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        int day = Math.min(Calendar.getInstance().get(Calendar.DAY_OF_MONTH), maxDay);
        calendar.set(Calendar.DAY_OF_MONTH, day);
        return formatDate(calendar.getTime());
    }

    public static Calendar toCalendar(String dbDate) {
        Calendar calendar = Calendar.getInstance();
        try {
            Date date = new SimpleDateFormat(DB_DATE_PATTERN, Locale.US).parse(dbDate);
            if (date != null) {
                calendar.setTime(date);
            }
        } catch (ParseException e) {
            // Keep today's date as a safe fallback.
        }
        return calendar;
    }
}
