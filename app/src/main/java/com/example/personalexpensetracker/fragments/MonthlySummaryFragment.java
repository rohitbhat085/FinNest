package com.example.personalexpensetracker.fragments;


import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.activities.MainActivity;
import com.example.personalexpensetracker.alerts.SmartAlertEngine;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.utils.BudgetAlertDialog;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.SessionManager;
import com.example.personalexpensetracker.utils.ThemeManager;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class MonthlySummaryFragment extends Fragment {

    private static final String TAG = "FinNestMonthlySummary";
    private static final double MAX_AMOUNT = 1_000_000_000d;
    private static final int YEARS_OF_HISTORY = 50;

    private TextView tvGreeting;
    private TextView tvSelectedMonth;
    private TextView tvSelectedYear;
    private TextView tvMonthBadge;
    private TextView tvTotalSpent;
    private TextView tvBudgetStatus;
    private TextView tvBudgetPercent;
    private TextView tvNoBudgetHint;
    private TextView tvNoExpensesHint;
    private TextView tvMonthlyBudget;
    private TextView tvRemainingBudget;
    private TextView tvWarningMessage;
    private TextView tvCategorySubtitle;
    private LinearProgressIndicator budgetProgress;
    private MaterialCardView cardBudgetWarning;
    private LinearLayout categoryContainer;

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private long userId;
    private int selectedMonth;
    private int selectedYear;
    private boolean initializingThemeToggle = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        Log.d(TAG, "MonthlySummaryFragment.onCreateView");
        return inflater.inflate(R.layout.fragment_monthly_summary, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "MonthlySummaryFragment.onViewCreated");
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        sessionManager = new SessionManager(requireContext());
        userId = sessionManager.getUserId();
        selectedMonth = sessionManager.getSelectedMonth();
        selectedYear = resolveSelectedYear();

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvSelectedMonth = view.findViewById(R.id.tvSelectedMonth);
        tvSelectedYear = view.findViewById(R.id.tvSelectedYear);
        tvMonthBadge = view.findViewById(R.id.tvMonthBadge);
        tvTotalSpent = view.findViewById(R.id.tvTotalSpent);
        tvBudgetStatus = view.findViewById(R.id.tvBudgetStatus);
        tvBudgetPercent = view.findViewById(R.id.tvBudgetPercent);
        tvNoBudgetHint = view.findViewById(R.id.tvNoBudgetHint);
        tvNoExpensesHint = view.findViewById(R.id.tvNoExpensesHint);
        tvMonthlyBudget = view.findViewById(R.id.tvMonthlyBudget);
        tvRemainingBudget = view.findViewById(R.id.tvRemainingBudget);
        tvWarningMessage = view.findViewById(R.id.tvWarningMessage);
        tvCategorySubtitle = view.findViewById(R.id.tvCategorySubtitle);
        budgetProgress = view.findViewById(R.id.budgetProgress);
        cardBudgetWarning = view.findViewById(R.id.cardBudgetWarning);
        categoryContainer = view.findViewById(R.id.categoryContainer);

        tvGreeting.setText(getString(R.string.greeting, sessionManager.getFullName()));

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).confirmLogout();
            }
        });
        setupThemeToggle(view);
        view.findViewById(R.id.cardMonth).setOnClickListener(v -> showMonthPicker());
        view.findViewById(R.id.cardYear).setOnClickListener(v -> showYearPicker());
        view.findViewById(R.id.btnSetBudget).setOnClickListener(v -> showBudgetDialog());
        view.findViewById(R.id.btnSmartAlerts).setOnClickListener(v ->
                startActivity(new Intent(requireContext(),
                        com.example.personalexpensetracker.alerts.SmartAlertsActivity.class)));

        updateMonthLabels();
    }

    private void setupThemeToggle(View view) {
        MaterialButtonToggleGroup themeToggle = view.findViewById(R.id.themeToggle);
        initializingThemeToggle = true;
        if (ThemeManager.isDarkTheme(requireContext())) {
            themeToggle.check(R.id.btnThemeDark);
        } else {
            themeToggle.check(R.id.btnThemeLight);
        }
        initializingThemeToggle = false;
        themeToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (initializingThemeToggle || !isChecked) {
                return;
            }
            String theme = checkedId == R.id.btnThemeDark
                    ? ThemeManager.THEME_DARK : ThemeManager.THEME_LIGHT;
            if (theme.equals(ThemeManager.getSavedTheme(requireContext()))) {
                return;
            }
            ThemeManager.setTheme(requireContext(), theme);
            requireActivity().recreate();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Log.d(TAG, "MonthlySummaryFragment.onStart");
    }

    @Override
    public void onResume() {
        super.onResume();
        Log.d(TAG, "MonthlySummaryFragment.onResume");
        refreshSummary();
    }

    @Override
    public void onPause() {
        Log.d(TAG, "MonthlySummaryFragment.onPause");
        super.onPause();
    }

    @Override
    public void onStop() {
        Log.d(TAG, "MonthlySummaryFragment.onStop");
        super.onStop();
    }

    @Override
    public void onDestroyView() {
        Log.d(TAG, "MonthlySummaryFragment.onDestroyView");
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "MonthlySummaryFragment.onDestroy");
        super.onDestroy();
    }

    public void refreshSummary() {
        Log.d(TAG, "MonthlySummaryFragment.refreshSummary");
        if (isAdded() && getView() != null && sessionManager != null) {
            selectedMonth = sessionManager.getSelectedMonth();
            selectedYear = resolveSelectedYear();
            updateMonthLabels();
            loadSummary();
        } else {
            Log.w(TAG, "MonthlySummaryFragment.refreshSummary skipped: view/session unavailable");
        }
    }

    private int resolveSelectedYear() {
        int savedYear = sessionManager.getSelectedYear();
        int currentYear = DateUtils.currentYear();
        if (savedYear > currentYear) {
            sessionManager.saveSelectedPeriod(currentYear, selectedMonth);
            return currentYear;
        }
        return savedYear;
    }

    private void updateMonthLabels() {
        tvSelectedMonth.setText(DateUtils.monthName(selectedMonth));
        tvSelectedYear.setText(String.valueOf(selectedYear));
        tvMonthBadge.setText(DateUtils.monthYear(selectedMonth, selectedYear));
        tvCategorySubtitle.setText(getString(R.string.category_breakdown_subtitle,
                DateUtils.monthName(selectedMonth), selectedYear));
    }

    private void loadSummary() {
        Log.d(TAG, "MonthlySummaryFragment.loadSummary:start");
        double total = databaseHelper.getMonthlyTotal(userId, selectedYear, selectedMonth);
        double budget = databaseHelper.getBudget(userId, selectedYear, selectedMonth);
        Log.d(TAG, "MonthlySummaryFragment.loadSummary:queries done");
        boolean hasBudget = budget > 0;

        tvTotalSpent.setText(CurrencyUtils.format(total));
        tvNoExpensesHint.setVisibility(total <= 0 ? View.VISIBLE : View.GONE);
        tvMonthlyBudget.setText(hasBudget ? CurrencyUtils.format(budget) : getString(R.string.not_set));

        if (hasBudget) {
            double remaining = budget - total;
            int percent = (int) Math.round((total / budget) * 100);

            tvBudgetStatus.setText(getString(R.string.of_budget, CurrencyUtils.format(budget)));
            tvRemainingBudget.setText(CurrencyUtils.format(remaining));
            tvRemainingBudget.setTextColor(ContextCompat.getColor(requireContext(),
                    remaining < 0 ? R.color.danger : R.color.success));

            tvBudgetPercent.setText(getString(R.string.budget_percent_format, percent));
            budgetProgress.setProgressCompat(Math.min(percent, 100), true);
            budgetProgress.setIndicatorColor(ContextCompat.getColor(requireContext(),
                    total > budget ? R.color.danger : R.color.accent));

            if (total > budget) {
                cardBudgetWarning.setVisibility(View.VISIBLE);
                tvWarningMessage.setText(getString(R.string.budget_exceeded_banner,
                        CurrencyUtils.format(total - budget)));
            } else {
                cardBudgetWarning.setVisibility(View.GONE);
            }

            tvNoBudgetHint.setVisibility(View.GONE);
        } else {
            tvBudgetStatus.setText(R.string.budget_status_prompt);
            tvRemainingBudget.setText(R.string.not_set);
            tvRemainingBudget.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            tvBudgetPercent.setText(getString(R.string.budget_percent_format, 0));
            budgetProgress.setProgressCompat(0, false);
            budgetProgress.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.accent));
            cardBudgetWarning.setVisibility(View.GONE);
            tvNoBudgetHint.setVisibility(View.VISIBLE);
        }

        loadCategoryCards(total);
        Log.d(TAG, "MonthlySummaryFragment.loadSummary:end");
    }

    private void loadCategoryCards(double total) {
        Log.d(TAG, "MonthlySummaryFragment.loadCategoryCards:start");
        Map<String, Double> totals = databaseHelper.getCategoryTotals(userId, selectedYear, selectedMonth);
        List<String> orderedCategories = new ArrayList<>(Arrays.asList(CategoryUtils.CATEGORIES));
        orderedCategories.sort((first, second) -> Double.compare(
                totals.getOrDefault(second, 0.0), totals.getOrDefault(first, 0.0)));
        categoryContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (String category : orderedCategories) {
            View itemView = inflater.inflate(R.layout.item_category_summary, categoryContainer, false);
            ImageView icon = itemView.findViewById(R.id.categoryIcon);
            TextView name = itemView.findViewById(R.id.tvCategoryName);
            TextView amount = itemView.findViewById(R.id.tvCategoryAmount);
            TextView share = itemView.findViewById(R.id.tvCategoryShare);
            LinearProgressIndicator progress = itemView.findViewById(R.id.categoryProgress);

            double categoryTotal = totals.containsKey(category) ? totals.get(category) : 0.0;
            int color = CategoryUtils.color(requireContext(), category);
            int sharePercent = total > 0 ? (int) Math.round((categoryTotal / total) * 100) : 0;

            icon.setImageResource(CategoryUtils.iconRes(category));
            ImageViewCompat.setImageTintList(icon, ColorStateList.valueOf(color));
            icon.setBackgroundTintList(ColorStateList.valueOf(
                    ColorUtils.setAlphaComponent(color, 46)));
            name.setText(category);
            amount.setText(CurrencyUtils.format(categoryTotal));
            share.setText(getString(R.string.percent_of_spending, sharePercent));
            progress.setIndicatorColor(color);
            progress.setProgressCompat(sharePercent, false);

            categoryContainer.addView(itemView);
        }
        Log.d(TAG, "MonthlySummaryFragment.loadCategoryCards:end");
    }

    private void showMonthPicker() {
        String[] months = getResources().getStringArray(R.array.month_names);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_month)
                .setSingleChoiceItems(months, selectedMonth - 1, (dialog, which) -> {
                    selectedMonth = which + 1;
                    sessionManager.saveSelectedPeriod(selectedYear, selectedMonth);
                    dialog.dismiss();
                    updateMonthLabels();
                    loadSummary();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showYearPicker() {
        selectedYear = resolveSelectedYear();
        int currentYear = DateUtils.currentYear();
        int firstYear = Math.min(currentYear - YEARS_OF_HISTORY, selectedYear);
        int lastYear = currentYear;
        int yearCount = lastYear - firstYear + 1;
        String[] years = new String[yearCount];
        for (int i = 0; i < years.length; i++) {
            years[i] = String.valueOf(firstYear + i);
        }
        int checkedIndex = selectedYear - firstYear;

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_year)
                .setSingleChoiceItems(years, checkedIndex, (d, which) -> {
                    selectedYear = firstYear + which;
                    sessionManager.saveSelectedPeriod(selectedYear, selectedMonth);
                    d.dismiss();
                    updateMonthLabels();
                    loadSummary();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.setOnShowListener(d -> {
            ListView list = dialog.getListView();
            if (list != null) {
                list.setSelection(checkedIndex);
            }
        });
        dialog.show();
    }

    private void showBudgetDialog() {
        Log.d(TAG, "MonthlySummaryFragment.showBudgetDialog");
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_set_budget, null, false);
        TextView message = dialogView.findViewById(R.id.tvBudgetDialogMessage);
        TextInputLayout amountLayout = dialogView.findViewById(R.id.tilBudgetAmount);
        EditText amountInput = dialogView.findViewById(R.id.etBudgetAmount);

        message.setText(getString(R.string.budget_dialog_message,
                DateUtils.monthName(selectedMonth), selectedYear));

        double existingBudget = databaseHelper.getBudget(userId, selectedYear, selectedMonth);
        if (existingBudget > 0) {
            amountInput.setText(CurrencyUtils.plain(existingBudget));
            amountInput.setSelection(amountInput.getText().length());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.budget_dialog_title)
                .setView(dialogView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    amountLayout.setError(null);
                    String rawValue = amountInput.getText() == null
                            ? "" : amountInput.getText().toString().trim();
                    if (rawValue.isEmpty()) {
                        amountLayout.setError(getString(R.string.budget_required));
                        return;
                    }

                    double amount;
                    try {
                        amount = CurrencyUtils.parse(rawValue);
                    } catch (NumberFormatException e) {
                        amountLayout.setError(getString(R.string.budget_invalid));
                        return;
                    }
                    if (amount <= 0) {
                        amountLayout.setError(getString(R.string.budget_positive));
                        return;
                    }
                    if (amount > MAX_AMOUNT) {
                        amountLayout.setError(getString(R.string.budget_invalid));
                        return;
                    }

                    if (databaseHelper.setBudget(userId, selectedYear, selectedMonth, amount)) {
                        Log.d(TAG, "MonthlySummaryFragment.budget saved");
                        Toast.makeText(requireContext(), R.string.budget_saved, Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadSummary();
                        double total = databaseHelper.getMonthlyTotal(userId, selectedYear, selectedMonth);
                        if (total > amount) {
                            BudgetAlertDialog.show(requireContext(), total, amount);
                        }
                        SmartAlertEngine.evaluateAsync(requireContext());
                    } else {
                        Toast.makeText(requireContext(), R.string.budget_save_failed,
                                Toast.LENGTH_LONG).show();
                    }
                }));

        dialog.show();
        amountInput.requestFocus();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }
    }
}
