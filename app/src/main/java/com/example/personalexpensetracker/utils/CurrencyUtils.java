package com.example.personalexpensetracker.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Central place for every money value shown in the app.
 * All amounts are Indian Rupees and use Indian digit grouping.
 */
public final class CurrencyUtils {

    private static final Locale INDIA = Locale.forLanguageTag("en-IN");

    private CurrencyUtils() {
    }

    /**
     * Formats a value like 150000 as ₹1,50,000.00 and 1250.5 as ₹1,250.50.
     */
    public static String format(double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(INDIA);
        formatter.setMinimumFractionDigits(2);
        formatter.setMaximumFractionDigits(2);
        return formatter.format(amount);
    }

    /**
     * Formats a value with Indian grouping and no decimal part, e.g. ₹1,50,000.
     */
    public static String formatWhole(double amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(INDIA);
        formatter.setMinimumFractionDigits(0);
        formatter.setMaximumFractionDigits(0);
        return formatter.format(amount);
    }

    /**
     * Compact Indian label for charts and tight spaces, e.g. ₹1.5K, ₹2.4L.
     */
    public static String formatShort(double amount) {
        double absolute = Math.abs(amount);
        if (absolute >= 10000000d) {
            return "₹" + trim(amount / 10000000d) + "Cr";
        }
        if (absolute >= 100000d) {
            return "₹" + trim(amount / 100000d) + "L";
        }
        if (absolute >= 1000d) {
            return "₹" + trim(amount / 1000d) + "K";
        }
        return formatWhole(amount);
    }

    private static String trim(double value) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat format = new DecimalFormat("0.#", symbols);
        return format.format(value);
    }

    /**
     * Plain number used to pre-fill an EditText (no symbol, no grouping).
     */
    public static String plain(double amount) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat format = new DecimalFormat("0.##", symbols);
        format.setGroupingUsed(false);
        return format.format(amount);
    }

    /**
     * Parses user input and rejects empty, huge and non-finite values.
     */
    public static double parse(String rawValue) {
        if (rawValue == null) {
            throw new NumberFormatException("Amount is empty");
        }
        String cleaned = rawValue.trim()
                .replace("₹", "")
                .replace(",", "")
                .replace(" ", "");
        if (cleaned.isEmpty()) {
            throw new NumberFormatException("Amount is empty");
        }
        double value = Double.parseDouble(cleaned);
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new NumberFormatException("Amount is not finite");
        }
        return value;
    }
}
