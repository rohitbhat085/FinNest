package com.example.personalexpensetracker.utils;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.R;

/**
 * Shared category metadata so the spinner, adapter and summary cards
 * always use exactly the same names, icons and colours.
 */
public final class CategoryUtils {

    public static final String FOOD = "Food";
    public static final String TRAVEL = "Travel";
    public static final String BOOKS = "Books";
    public static final String RECHARGE = "Recharge";
    public static final String OTHER = "Other";

    public static final String[] CATEGORIES = {FOOD, TRAVEL, BOOKS, RECHARGE, OTHER};

    private CategoryUtils() {
    }

    public static int iconRes(String category) {
        if (FOOD.equals(category)) {
            return R.drawable.ic_food;
        } else if (TRAVEL.equals(category)) {
            return R.drawable.ic_travel;
        } else if (BOOKS.equals(category)) {
            return R.drawable.ic_books;
        } else if (RECHARGE.equals(category)) {
            return R.drawable.ic_recharge;
        }
        return R.drawable.ic_other;
    }

    public static int colorRes(String category) {
        if (FOOD.equals(category)) {
            return R.color.category_food;
        } else if (TRAVEL.equals(category)) {
            return R.color.category_travel;
        } else if (BOOKS.equals(category)) {
            return R.color.category_books;
        } else if (RECHARGE.equals(category)) {
            return R.color.category_recharge;
        }
        return R.color.category_other;
    }

    public static int color(Context context, String category) {
        return ContextCompat.getColor(context, colorRes(category));
    }

    public static int indexOf(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(category)) {
                return i;
            }
        }
        return CATEGORIES.length - 1;
    }

    public static String normalize(String category) {
        for (String known : CATEGORIES) {
            if (known.equals(category)) {
                return known;
            }
        }
        return OTHER;
    }
}
