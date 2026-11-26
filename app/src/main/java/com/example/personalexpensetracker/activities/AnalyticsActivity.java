package com.example.personalexpensetracker.activities;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.adapters.CategoryBreakdownAdapter;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.CategorySlice;
import com.example.personalexpensetracker.utils.AnalyticsPeriod;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.FinPalette;
import com.example.personalexpensetracker.utils.InsetsHelper;
import com.example.personalexpensetracker.utils.SessionManager;
import com.example.personalexpensetracker.views.BarChartView;
import com.example.personalexpensetracker.views.DonutChartView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AnalyticsActivity extends AppCompatActivity {

    private static final String STATE_PERIOD_TYPE = "period_type";
    private static final String STATE_PERIOD_START = "period_start";
    private static final String STATE_FILTER_CATEGORY = "filter_category";
    private static final String STATE_FILTER_PAYMENT = "filter_payment";
    private static final String STATE_FILTER_START = "filter_start";
    private static final String STATE_FILTER_END = "filter_end";

    private DatabaseHelper databaseHelper;
    private long userId;

    private AnalyticsPeriod.Type periodType = AnalyticsPeriod.Type.MONTH;
    private AnalyticsPeriod period;
    private String filterCategory;
    private String filterPayment;
    private String filterStartDate;
    private String filterEndExclusive;

    private MaterialButtonToggleGroup togglePeriod;
    private TextView tvPeriodLabel;
    private TextView tvPeriodRange;
    private ImageView btnNextPeriod;
    private TextView tvTotalExpenses;
    private TextView tvAverageDaily;
    private TextView tvHighestDay;
    private TextView tvHighestDayHint;
    private TextView tvTransactions;
    private TextView tvChartTitle;
    private BarChartView barChart;
    private DonutChartView donutChart;
    private RecyclerView recyclerCategories;
    private CategoryBreakdownAdapter categoryAdapter;
    private TextView tvCategoryEmpty;
    private View analyticsContent;
    private View analyticsEmptyState;
    private TextView tvEmptyTitle;
    private TextView tvEmptyBody;
    private MaterialButton btnEmptyClearFilters;
    private MaterialButton btnFilterCategory;
    private MaterialButton btnFilterPayment;
    private MaterialButton btnFilterDate;
    private TextView tvFilterSummary;

    private TextView tvComparisonCurrent;
    private TextView tvComparisonPrevious;
    private TextView tvComparisonDifference;
    private TextView tvComparisonPercent;
    private TextView tvCurrentMonthLabel;
    private TextView tvPreviousMonthLabel;
    private ImageView ivComparisonIcon;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }

        databaseHelper = DatabaseHelper.getInstance(this);
        userId = sessionManager.getUserId();
        restoreState(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_analytics);
        InsetsHelper.apply(findViewById(R.id.analyticsRoot));

        bindViews();
        setupPeriodToggle();
        setupListeners();
        updatePeriodLabels();
        loadAnalytics();
    }

    private void restoreState(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            period = AnalyticsPeriod.current(AnalyticsPeriod.Type.MONTH);
            return;
        }
        int typeIndex = savedInstanceState.getInt(STATE_PERIOD_TYPE,
                AnalyticsPeriod.Type.MONTH.ordinal());
        AnalyticsPeriod.Type[] types = AnalyticsPeriod.Type.values();
        periodType = types[Math.max(0, Math.min(types.length - 1, typeIndex))];
        String start = savedInstanceState.getString(STATE_PERIOD_START, DateUtils.today());
        period = AnalyticsPeriod.fromStart(periodType, start);
        filterCategory = savedInstanceState.getString(STATE_FILTER_CATEGORY);
        filterPayment = savedInstanceState.getString(STATE_FILTER_PAYMENT);
        filterStartDate = savedInstanceState.getString(STATE_FILTER_START);
        filterEndExclusive = savedInstanceState.getString(STATE_FILTER_END);
    }

    private void bindViews() {
        togglePeriod = findViewById(R.id.togglePeriod);
        tvPeriodLabel = findViewById(R.id.tvPeriodLabel);
        tvPeriodRange = findViewById(R.id.tvPeriodRange);
        btnNextPeriod = findViewById(R.id.btnNextPeriod);
        tvTotalExpenses = findViewById(R.id.tvTotalExpenses);
        tvAverageDaily = findViewById(R.id.tvAverageDaily);
        tvHighestDay = findViewById(R.id.tvHighestDay);
        tvHighestDayHint = findViewById(R.id.tvHighestDayHint);
        tvTransactions = findViewById(R.id.tvTransactions);
        tvChartTitle = findViewById(R.id.tvChartTitle);
        barChart = findViewById(R.id.barChart);
        donutChart = findViewById(R.id.donutChart);
        recyclerCategories = findViewById(R.id.recyclerCategories);
        tvCategoryEmpty = findViewById(R.id.tvCategoryEmpty);
        analyticsContent = findViewById(R.id.analyticsContent);
        analyticsEmptyState = findViewById(R.id.analyticsEmptyState);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptyBody = findViewById(R.id.tvEmptyBody);
        btnEmptyClearFilters = findViewById(R.id.btnEmptyClearFilters);
        btnFilterCategory = findViewById(R.id.btnFilterCategory);
        btnFilterPayment = findViewById(R.id.btnFilterPayment);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        tvFilterSummary = findViewById(R.id.tvFilterSummary);
        tvComparisonCurrent = findViewById(R.id.tvComparisonCurrent);
        tvComparisonPrevious = findViewById(R.id.tvComparisonPrevious);
        tvComparisonDifference = findViewById(R.id.tvComparisonDifference);
        tvComparisonPercent = findViewById(R.id.tvComparisonPercent);
        tvCurrentMonthLabel = findViewById(R.id.tvCurrentMonthLabel);
        tvPreviousMonthLabel = findViewById(R.id.tvPreviousMonthLabel);
        ivComparisonIcon = findViewById(R.id.ivComparisonIcon);

        categoryAdapter = new CategoryBreakdownAdapter();
        recyclerCategories.setLayoutManager(new LinearLayoutManager(this));
        recyclerCategories.setAdapter(categoryAdapter);
        recyclerCategories.setNestedScrollingEnabled(false);
    }

    private void setupPeriodToggle() {
        int checkedId = periodType == AnalyticsPeriod.Type.WEEK
                ? R.id.btnPeriodWeek
                : periodType == AnalyticsPeriod.Type.MONTH
                ? R.id.btnPeriodMonth : R.id.btnPeriodYear;
        togglePeriod.check(checkedId);
        togglePeriod.addOnButtonCheckedListener((group, buttonId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            AnalyticsPeriod.Type newType = buttonId == R.id.btnPeriodWeek
                    ? AnalyticsPeriod.Type.WEEK
                    : buttonId == R.id.btnPeriodMonth
                    ? AnalyticsPeriod.Type.MONTH : AnalyticsPeriod.Type.YEAR;
            if (newType == periodType) {
                return;
            }
            periodType = newType;
            period = AnalyticsPeriod.current(newType);
            filterStartDate = null;
            filterEndExclusive = null;
            updatePeriodLabels();
            loadAnalytics();
        });
    }

    private void setupListeners() {
        findViewById(R.id.btnAnalyticsBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnHeaderCalendar).setOnClickListener(v -> showDateRangePicker());
        findViewById(R.id.btnPreviousPeriod).setOnClickListener(v -> {
            period = period.shift(-1);
            filterStartDate = null;
            filterEndExclusive = null;
            updatePeriodLabels();
            loadAnalytics();
        });
        btnNextPeriod.setOnClickListener(v -> {
            if (!period.canGoToNext()) {
                return;
            }
            period = period.shift(1);
            filterStartDate = null;
            filterEndExclusive = null;
            updatePeriodLabels();
            loadAnalytics();
        });

        btnFilterCategory.setOnClickListener(v -> showCategoryFilter());
        btnFilterPayment.setOnClickListener(v -> showPaymentFilter());
        btnFilterDate.setOnClickListener(v -> showDateRangePicker());
        findViewById(R.id.btnClearFilters).setOnClickListener(v -> clearFilters());
        btnEmptyClearFilters.setOnClickListener(v -> clearFilters());
    }

    private void clearFilters() {
        filterCategory = null;
        filterPayment = null;
        filterStartDate = null;
        filterEndExclusive = null;
        loadAnalytics();
    }

    private void updatePeriodLabels() {
        tvPeriodLabel.setText(period.label(this));
        tvPeriodRange.setText(getString(R.string.analytics_range_value,
                DateUtils.toDisplayDate(period.getStartDate()),
                DateUtils.toDisplayDate(DateUtils.addDays(period.getEndDateExclusive(), -1))));
        btnNextPeriod.setEnabled(period.canGoToNext());
        btnNextPeriod.setAlpha(period.canGoToNext() ? 1f : 0.35f);
    }

    private String effectiveStart() {
        if (filterStartDate != null && filterStartDate.compareTo(period.getStartDate()) > 0) {
            return filterStartDate;
        }
        return period.getStartDate();
    }

    private String effectiveEndExclusive() {
        if (filterEndExclusive != null
                && filterEndExclusive.compareTo(period.getEndDateExclusive()) < 0) {
            return filterEndExclusive;
        }
        return period.getEndDateExclusive();
    }

    private void loadAnalytics() {
        String start = effectiveStart();
        String endExclusive = effectiveEndExclusive();
        if (endExclusive.compareTo(start) <= 0) {
            endExclusive = DateUtils.addDays(start, 1);
        }

        double total = databaseHelper.getFilteredExpenseTotal(
                userId, start, endExclusive, filterCategory, filterPayment);
        int transactionCount = databaseHelper.getFilteredExpenseCount(
                userId, start, endExclusive, filterCategory, filterPayment);
        Map<String, Double> dailyTotals = databaseHelper.getFilteredDailyTotals(
                userId, start, endExclusive, filterCategory, filterPayment);
        Map<String, Double> monthlyTotals = databaseHelper.getFilteredMonthlyTotals(
                userId, start, endExclusive, filterCategory, filterPayment);
        Map<String, Double> categoryTotals = databaseHelper.getFilteredCategoryTotals(
                userId, start, endExclusive, filterCategory, filterPayment);

        boolean hasExpenses = total > 0;
        boolean hasFilters = filterCategory != null || filterPayment != null
                || filterStartDate != null || filterEndExclusive != null;

        analyticsContent.setVisibility(hasExpenses ? View.VISIBLE : View.GONE);
        analyticsEmptyState.setVisibility(hasExpenses ? View.GONE : View.VISIBLE);
        if (!hasExpenses) {
            tvEmptyTitle.setText(getString(R.string.analytics_empty_title));
            tvEmptyBody.setText(hasFilters
                    ? getString(R.string.analytics_empty_filtered)
                    : getString(R.string.analytics_empty_body));
            btnEmptyClearFilters.setVisibility(hasFilters ? View.VISIBLE : View.GONE);
        }

        updateFilterButtons(hasFilters);
        if (!hasExpenses) {
            return;
        }

        tvTotalExpenses.setText(CurrencyUtils.formatWhole(total));
        int effectiveDays = Math.max(1, DateUtils.daysBetween(start, endExclusive));
        tvAverageDaily.setText(CurrencyUtils.formatWhole(total / effectiveDays));
        tvTransactions.setText(String.valueOf(transactionCount));

        List<BarChartView.BarEntry> entries = new ArrayList<>();
        List<String> entryKeys = new ArrayList<>();
        List<String> entryDescriptions = new ArrayList<>();
        buildChartData(entries, entryKeys, entryDescriptions, dailyTotals, monthlyTotals,
                start, endExclusive);
        barChart.setEntries(entries);
        tvChartTitle.setText(periodType == AnalyticsPeriod.Type.YEAR
                ? R.string.analytics_monthly_spending : R.string.analytics_daily_spending);
        updateHighestDay(entries, entryKeys, entryDescriptions);

        buildCategoryData(categoryTotals);
        buildComparison();
    }

    private void buildChartData(List<BarChartView.BarEntry> entries, List<String> keys,
                                List<String> descriptions, Map<String, Double> dailyTotals,
                                Map<String, Double> monthlyTotals, String start,
                                String endExclusive) {
        if (periodType == AnalyticsPeriod.Type.WEEK) {
            for (int i = 0; i < 7; i++) {
                String date = DateUtils.addDays(period.getStartDate(), i);
                double value = inRange(date, start, endExclusive)
                        ? dailyTotals.getOrDefault(date, 0.0) : 0;
                entries.add(new BarChartView.BarEntry(shortWeekday(date), value));
                keys.add(date);
                descriptions.add(DateUtils.toDisplayDate(date));
            }
        } else if (periodType == AnalyticsPeriod.Type.MONTH) {
            int days = DateUtils.daysInMonth(period.getYear(), period.getMonth());
            for (int day = 1; day <= days; day++) {
                String date = DateUtils.buildDbDate(period.getYear(), period.getMonth(), day);
                double value = inRange(date, start, endExclusive)
                        ? dailyTotals.getOrDefault(date, 0.0) : 0;
                entries.add(new BarChartView.BarEntry(String.valueOf(day), value));
                keys.add(date);
                descriptions.add(DateUtils.toDisplayDate(date));
            }
        } else {
            int year = period.getYear();
            for (int month = 1; month <= 12; month++) {
                String key = String.format(Locale.US, "%04d-%02d", year, month);
                double value = monthlyTotals.getOrDefault(key, 0.0);
                entries.add(new BarChartView.BarEntry(DateUtils.monthShortName(month), value));
                keys.add(key);
                descriptions.add(DateUtils.fullMonthYear(month, year));
            }
        }
    }

    private boolean inRange(String date, String start, String endExclusive) {
        return date.compareTo(start) >= 0 && date.compareTo(endExclusive) < 0;
    }

    private void updateHighestDay(List<BarChartView.BarEntry> entries, List<String> keys,
                                  List<String> descriptions) {
        int bestIndex = -1;
        double bestValue = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).value > bestValue) {
                bestValue = entries.get(i).value;
                bestIndex = i;
            }
        }
        if (bestIndex < 0 || bestValue <= 0) {
            tvHighestDay.setText(R.string.analytics_filter_none);
            tvHighestDayHint.setText(R.string.analytics_zero_day);
        } else {
            tvHighestDay.setText(CurrencyUtils.formatWhole(bestValue));
            tvHighestDayHint.setText(descriptions.get(bestIndex));
        }
    }

    private void buildCategoryData(Map<String, Double> categoryTotals) {
        double categoryTotal = 0;
        for (double value : categoryTotals.values()) {
            categoryTotal += value;
        }

        List<CategorySlice> slices = new ArrayList<>();
        for (String category : CategoryUtils.CATEGORIES) {
            double amount = categoryTotals.getOrDefault(category, 0.0);
            int percent = categoryTotal > 0
                    ? (int) Math.round((amount / categoryTotal) * 100) : 0;
            slices.add(new CategorySlice(category, amount, percent,
                    FinPalette.categoryColor(this, category)));
        }
        Collections.sort(slices, (first, second) ->
                Double.compare(second.getAmount(), first.getAmount()));

        categoryAdapter.setSlices(slices);
        donutChart.setData(slices, getString(R.string.analytics_center_total),
                CurrencyUtils.formatShort(categoryTotal));
        tvCategoryEmpty.setVisibility(categoryTotal > 0 ? View.GONE : View.VISIBLE);
        donutChart.setVisibility(categoryTotal > 0 ? View.VISIBLE : View.GONE);
    }

    private void buildComparison() {
        int currentMonth = DateUtils.currentMonth();
        int currentYear = DateUtils.currentYear();
        int previousMonth = currentMonth == 1 ? 12 : currentMonth - 1;
        int previousYear = currentMonth == 1 ? currentYear - 1 : currentYear;

        double currentTotal = databaseHelper.getFilteredExpenseTotal(userId,
                DateUtils.startOfMonth(currentYear, currentMonth),
                DateUtils.startOfNextMonth(currentYear, currentMonth),
                filterCategory, filterPayment);
        double previousTotal = databaseHelper.getFilteredExpenseTotal(userId,
                DateUtils.startOfMonth(previousYear, previousMonth),
                DateUtils.startOfNextMonth(previousYear, previousMonth),
                filterCategory, filterPayment);

        tvComparisonCurrent.setText(CurrencyUtils.formatWhole(currentTotal));
        tvComparisonPrevious.setText(CurrencyUtils.formatWhole(previousTotal));
        tvCurrentMonthLabel.setText(getString(R.string.analytics_current_month));
        tvPreviousMonthLabel.setText(getString(R.string.analytics_previous_month));

        double difference = previousTotal - currentTotal;
        int successColor = ContextCompat.getColor(this, R.color.fin_success);
        int warningColor = ContextCompat.getColor(this, R.color.fin_warning);
        int mutedColor = ContextCompat.getColor(this, R.color.fin_text_muted);

        if (Math.abs(difference) < 0.01) {
            tvComparisonDifference.setText(R.string.analytics_no_change);
            tvComparisonDifference.setTextColor(mutedColor);
            ivComparisonIcon.setImageResource(R.drawable.ic_trend_down);
            ivComparisonIcon.setColorFilter(mutedColor);
        } else if (difference > 0) {
            tvComparisonDifference.setText(getString(R.string.analytics_spent_less,
                    CurrencyUtils.formatWhole(difference)));
            tvComparisonDifference.setTextColor(successColor);
            ivComparisonIcon.setImageResource(R.drawable.ic_trend_down);
            ivComparisonIcon.setColorFilter(successColor);
        } else {
            tvComparisonDifference.setText(getString(R.string.analytics_spent_more,
                    CurrencyUtils.formatWhole(-difference)));
            tvComparisonDifference.setTextColor(warningColor);
            ivComparisonIcon.setImageResource(R.drawable.ic_trend_up);
            ivComparisonIcon.setColorFilter(warningColor);
        }

        if (previousTotal <= 0) {
            tvComparisonPercent.setText(R.string.analytics_previous_zero);
            tvComparisonPercent.setTextColor(mutedColor);
        } else {
            int percent = (int) Math.round((Math.abs(difference) / previousTotal) * 100);
            if (Math.abs(difference) < 0.01) {
                tvComparisonPercent.setText(R.string.analytics_no_change);
            } else if (difference > 0) {
                tvComparisonPercent.setText(getString(R.string.analytics_percent_less, percent));
            } else {
                tvComparisonPercent.setText(getString(R.string.analytics_percent_more, percent));
            }
            tvComparisonPercent.setTextColor(difference > 0 ? successColor : warningColor);
        }
    }

    private void updateFilterButtons(boolean hasFilters) {
        int activeColor = ContextCompat.getColor(this, R.color.fin_orange_highlight);
        int idleColor = ContextCompat.getColor(this, R.color.fin_text_secondary);

        btnFilterCategory.setText(filterCategory == null
                ? getString(R.string.analytics_all_categories) : filterCategory);
        btnFilterCategory.setTextColor(filterCategory == null ? idleColor : activeColor);

        btnFilterPayment.setText(filterPayment == null
                ? getString(R.string.analytics_all_payments) : filterPayment);
        btnFilterPayment.setTextColor(filterPayment == null ? idleColor : activeColor);

        if (filterStartDate == null || filterEndExclusive == null) {
            btnFilterDate.setText(R.string.analytics_filter_date);
            btnFilterDate.setTextColor(idleColor);
        } else {
            btnFilterDate.setText(getString(R.string.analytics_range_value,
                    DateUtils.toDisplayDate(filterStartDate),
                    DateUtils.toDisplayDate(DateUtils.addDays(filterEndExclusive, -1))));
            btnFilterDate.setTextColor(activeColor);
        }

        tvFilterSummary.setVisibility(hasFilters ? View.VISIBLE : View.GONE);
        if (hasFilters) {
            List<String> parts = new ArrayList<>();
            if (filterCategory != null) {
                parts.add(filterCategory);
            }
            if (filterPayment != null) {
                parts.add(filterPayment);
            }
            if (filterStartDate != null && filterEndExclusive != null) {
                parts.add(getString(R.string.analytics_filter_range_format,
                        DateUtils.toDisplayDate(filterStartDate),
                        DateUtils.toDisplayDate(DateUtils.addDays(filterEndExclusive, -1))));
            }
            tvFilterSummary.setText(TextUtils.join("  •  ", parts));
        }

        View clear = findViewById(R.id.btnClearFilters);
        clear.setEnabled(hasFilters);
        clear.setAlpha(hasFilters ? 1f : 0.4f);
    }

    private void showCategoryFilter() {
        final String[] options = new String[CategoryUtils.CATEGORIES.length + 1];
        options[0] = getString(R.string.analytics_all_categories);
        System.arraycopy(CategoryUtils.CATEGORIES, 0, options, 1,
                CategoryUtils.CATEGORIES.length);
        int checked = 0;
        if (filterCategory != null) {
            for (int i = 0; i < CategoryUtils.CATEGORIES.length; i++) {
                if (CategoryUtils.CATEGORIES[i].equals(filterCategory)) {
                    checked = i + 1;
                }
            }
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.analytics_filter_category)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    filterCategory = which == 0 ? null : CategoryUtils.CATEGORIES[which - 1];
                    dialog.dismiss();
                    loadAnalytics();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPaymentFilter() {
        final String[] options = {
                getString(R.string.analytics_all_payments),
                getString(R.string.cash), getString(R.string.upi), getString(R.string.card)
        };
        int checked = 0;
        if ("Cash".equals(filterPayment)) {
            checked = 1;
        } else if ("UPI".equals(filterPayment)) {
            checked = 2;
        } else if ("Card".equals(filterPayment)) {
            checked = 3;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.analytics_filter_payment)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    if (which == 0) {
                        filterPayment = null;
                    } else if (which == 1) {
                        filterPayment = "Cash";
                    } else if (which == 2) {
                        filterPayment = "UPI";
                    } else {
                        filterPayment = "Card";
                    }
                    dialog.dismiss();
                    loadAnalytics();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showDateRangePicker() {
        pickDate(getString(R.string.analytics_range_pick_start), period.getStartDate(),
                period.getStartDate(), DateUtils.addDays(period.getEndDateExclusive(), -1),
                startDate -> pickDate(getString(R.string.analytics_range_pick_end), startDate,
                        startDate, DateUtils.addDays(period.getEndDateExclusive(), -1),
                        endDate -> {
                            filterStartDate = startDate;
                            filterEndExclusive = DateUtils.addDays(endDate, 1);
                            loadAnalytics();
                        }));
    }

    private interface OnDatePicked {
        void onPicked(String date);
    }

    private void pickDate(String title, String initial, String minDate, String maxDate,
                          OnDatePicked callback) {
        Calendar calendar = DateUtils.toCalendar(initial);
        DatePickerDialog dialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> callback.onPicked(
                        DateUtils.buildDbDate(year, month + 1, dayOfMonth)),
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle(title);
        try {
            dialog.getDatePicker().setMinDate(DateUtils.toCalendar(minDate).getTimeInMillis());
            dialog.getDatePicker().setMaxDate(DateUtils.toCalendar(maxDate).getTimeInMillis());
        } catch (RuntimeException ignored) {
            // Keep the picker usable even if the platform rejects a bound.
        }

        dialog.create();
        int buttonTextColor = ContextCompat.getColor(this, R.color.date_picker_button_text);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(buttonTextColor);
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(buttonTextColor);
        dialog.show();
    }

    private String shortWeekday(String dbDate) {
        Calendar calendar = DateUtils.toCalendar(dbDate);
        return new SimpleDateFormat("EEE", Locale.ENGLISH).format(calendar.getTime());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (databaseHelper != null) {
            loadAnalytics();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PERIOD_TYPE, periodType.ordinal());
        outState.putString(STATE_PERIOD_START, period.getStartDate());
        outState.putString(STATE_FILTER_CATEGORY, filterCategory);
        outState.putString(STATE_FILTER_PAYMENT, filterPayment);
        outState.putString(STATE_FILTER_START, filterStartDate);
        outState.putString(STATE_FILTER_END, filterEndExclusive);
    }
}
