package com.example.personalexpensetracker.utils;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.alerts.SmartAlertEngine;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

public final class MandatoryBudgetDialog {

    private static final String TAG = "FinNestMonthlySummary";
    private static final double MAX_AMOUNT = 1_000_000_000d;
    private static AlertDialog activeDialog;

    private MandatoryBudgetDialog() {
    }

    public static boolean isShowing() {
        return activeDialog != null && activeDialog.isShowing();
    }

    public static void show(@NonNull FragmentActivity activity, long userId, int year, int month,
                            boolean welcome, @NonNull Runnable onSaved, @NonNull Runnable onCancelled) {
        if (activity.isFinishing() || activity.isDestroyed() || isShowing()) {
            Log.d(TAG, "MandatoryBudgetDialog.show skipped");
            return;
        }
        Log.d(TAG, "MandatoryBudgetDialog.show");

        View dialogView = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_mandatory_budget, null, false);
        TextView welcomeMessage = dialogView.findViewById(R.id.tvMandatoryBudgetWelcome);
        TextView period = dialogView.findViewById(R.id.tvMandatoryBudgetPeriod);
        TextInputLayout amountLayout = dialogView.findViewById(R.id.tilMandatoryBudgetAmount);
        EditText amountInput = dialogView.findViewById(R.id.etMandatoryBudgetAmount);

        welcomeMessage.setVisibility(welcome ? View.VISIBLE : View.GONE);
        period.setText(activity.getString(R.string.mandatory_budget_period,
                DateUtils.monthName(month), year));

        DatabaseHelper databaseHelper = DatabaseHelper.getInstance(activity);
        double existingBudget = databaseHelper.getBudget(userId, year, month);
        if (existingBudget > 0) {
            amountInput.setText(CurrencyUtils.plain(existingBudget));
            amountInput.setSelection(amountInput.getText().length());
        }

        final boolean[] saved = {false};
        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.mandatory_budget_title)
                .setView(dialogView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_budget, null)
                .setCancelable(true)
                .create();

        activeDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (activeDialog == d) {
                activeDialog = null;
            }
            if (!saved[0] && !activity.isFinishing() && !activity.isDestroyed()) {
                Log.d(TAG, "MandatoryBudgetDialog.dismiss cancelled");
                onCancelled.run();
            } else {
                Log.d(TAG, "MandatoryBudgetDialog.dismiss savedOrActivityGone");
            }
        });
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    amountLayout.setError(null);
                    String rawValue = amountInput.getText() == null
                            ? "" : amountInput.getText().toString().trim();
                    if (rawValue.isEmpty()) {
                        amountLayout.setError(activity.getString(R.string.mandatory_budget_required));
                        return;
                    }

                    double amount;
                    try {
                        amount = CurrencyUtils.parse(rawValue);
                    } catch (NumberFormatException e) {
                        amountLayout.setError(activity.getString(R.string.mandatory_budget_invalid));
                        return;
                    }
                    if (amount <= 0) {
                        amountLayout.setError(activity.getString(R.string.mandatory_budget_positive));
                        return;
                    }
                    if (amount > MAX_AMOUNT) {
                        amountLayout.setError(activity.getString(R.string.mandatory_budget_invalid));
                        return;
                    }

                    boolean persisted = databaseHelper.setBudget(userId, year, month, amount)
                            && databaseHelper.hasMonthlyBudget(userId, year, month);
                    if (!persisted) {
                        Log.w(TAG, "MandatoryBudgetDialog.save failed");
                        Toast.makeText(activity, R.string.budget_save_failed,
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    Log.d(TAG, "MandatoryBudgetDialog.save succeeded");
                    saved[0] = true;
                    dialog.dismiss();
                    Toast.makeText(activity, R.string.mandatory_budget_saved,
                            Toast.LENGTH_SHORT).show();

                    double total = databaseHelper.getMonthlyTotal(userId, year, month);
                    if (total > amount) {
                        BudgetAlertDialog.show(activity, total, amount);
                    }
                    SmartAlertEngine.evaluateAsync(activity);
                    if (!activity.isFinishing() && !activity.isDestroyed()) {
                        onSaved.run();
                    }
                }));

        dialog.show();
        amountInput.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }
}
