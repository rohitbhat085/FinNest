package com.example.personalexpensetracker.utils;

import android.content.Context;

import com.example.personalexpensetracker.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Single place for the budget-exceeded popup so add, edit and budget
 * changes all present the same warning.
 */
public final class BudgetAlertDialog {

    private BudgetAlertDialog() {
    }

    public static void show(Context context, double total, double budget) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.budget_exceeded_title)
                .setMessage(context.getString(R.string.budget_exceeded_message,
                        CurrencyUtils.format(budget),
                        CurrencyUtils.format(total),
                        CurrencyUtils.format(total - budget)))
                .setPositiveButton(R.string.ok, null)
                .show();
    }
}
