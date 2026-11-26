package com.example.personalexpensetracker.utils;

import android.content.Context;

import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.R;

/**
 * Palette for the Analytics donut chart. Kept separate from the shared
 * CategoryUtils accents so other screens keep their existing category colours.
 */
public final class FinPalette {

    private FinPalette() {
    }

    public static int categoryColorRes(String category) {
        if (CategoryUtils.FOOD.equals(category)) {
            return R.color.chart_coral;
        } else if (CategoryUtils.TRAVEL.equals(category)) {
            return R.color.chart_sky_blue;
        } else if (CategoryUtils.BOOKS.equals(category)) {
            return R.color.chart_purple;
        } else if (CategoryUtils.RECHARGE.equals(category)) {
            return R.color.chart_amber;
        } else if (CategoryUtils.OTHER.equals(category)) {
            return R.color.chart_mint;
        }
        return R.color.chart_pink;
    }

    public static int categoryColor(Context context, String category) {
        return ContextCompat.getColor(context, categoryColorRes(category));
    }
}
