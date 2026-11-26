package com.example.personalexpensetracker.fragments;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.activities.MainActivity;
import com.example.personalexpensetracker.alerts.SmartAlertEngine;
import com.example.personalexpensetracker.adapters.ExpenseAdapter;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.Expense;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class ExpenseListFragment extends Fragment {

    private static final String DATE_ALL = "all";
    private static final String DATE_TODAY = "today";
    private static final String DATE_YESTERDAY = "yesterday";
    private static final String DATE_THIS_WEEK = "this_week";
    private static final String DATE_THIS_MONTH = "this_month";
    private static final String DATE_LAST_MONTH = "last_month";
    private static final String DATE_CUSTOM = "custom";

    private static final String[] DATE_FILTERS = {
            DATE_ALL, DATE_TODAY, DATE_YESTERDAY, DATE_THIS_WEEK,
            DATE_THIS_MONTH, DATE_LAST_MONTH, DATE_CUSTOM
    };

    private static final String STATE_DATE_FILTER = "history_date_filter";
    private static final String STATE_CUSTOM_START = "history_custom_start";
    private static final String STATE_CUSTOM_END = "history_custom_end";
    private static final String STATE_CATEGORY = "history_category";
    private static final String STATE_PAYMENT = "history_payment";
    private static final String STATE_SEARCH = "history_search";
    private static final long SEARCH_DEBOUNCE_MS = 250L;

    private RecyclerView recyclerExpenses;
    private View emptyState;
    private TextView tvListSubtitle;
    private TextView tvFilterSummary;
    private TextView tvEmptyMessage;
    private TextInputEditText etSearch;
    private MaterialButton btnFilterDate;
    private MaterialButton btnFilterCategory;
    private MaterialButton btnFilterPayment;
    private MaterialButton btnClearFilters;

    private ExpenseAdapter adapter;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private long userId;

    private String dateFilter = DATE_ALL;
    private String customStartDate;
    private String customEndDate;
    private String filterCategory;
    private String filterPayment;
    private String searchQuery = "";
    private final Runnable searchRunnable = this::loadExpenses;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_expense_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        sessionManager = new SessionManager(requireContext());
        userId = sessionManager.getUserId();

        if (savedInstanceState != null) {
            dateFilter = savedInstanceState.getString(STATE_DATE_FILTER, DATE_ALL);
            customStartDate = savedInstanceState.getString(STATE_CUSTOM_START);
            customEndDate = savedInstanceState.getString(STATE_CUSTOM_END);
            filterCategory = savedInstanceState.getString(STATE_CATEGORY);
            filterPayment = savedInstanceState.getString(STATE_PAYMENT);
            searchQuery = savedInstanceState.getString(STATE_SEARCH, "");
        }

        recyclerExpenses = view.findViewById(R.id.recyclerExpenses);
        emptyState = view.findViewById(R.id.emptyState);
        tvListSubtitle = view.findViewById(R.id.tvListSubtitle);
        tvFilterSummary = view.findViewById(R.id.tvFilterSummary);
        tvEmptyMessage = view.findViewById(R.id.tvEmptyMessage);
        etSearch = view.findViewById(R.id.etSearch);
        btnFilterDate = view.findViewById(R.id.btnFilterDate);
        btnFilterCategory = view.findViewById(R.id.btnFilterCategory);
        btnFilterPayment = view.findViewById(R.id.btnFilterPayment);
        btnClearFilters = view.findViewById(R.id.btnClearFilters);

        adapter = new ExpenseAdapter(new ExpenseAdapter.OnExpenseActionListener() {
            @Override
            public void onEdit(Expense expense) {
                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).openEditExpense(expense.getExpenseId());
                }
            }

            @Override
            public void onDelete(Expense expense) {
                confirmDelete(expense);
            }
        });

        recyclerExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerExpenses.setAdapter(adapter);

        btnFilterDate.setOnClickListener(v -> showDateFilterDialog());
        btnFilterCategory.setOnClickListener(v -> showCategoryFilterDialog());
        btnFilterPayment.setOnClickListener(v -> showPaymentFilterDialog());
        btnClearFilters.setOnClickListener(v -> clearFilters());

        if (!TextUtils.isEmpty(searchQuery)) {
            etSearch.setText(searchQuery);
            etSearch.setSelection(searchQuery.length());
        }
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s == null ? "" : s.toString().trim();
                etSearch.removeCallbacks(searchRunnable);
                etSearch.postDelayed(searchRunnable, SEARCH_DEBOUNCE_MS);
            }
        });
    }

    @Override
    public void onDestroyView() {
        if (etSearch != null) {
            etSearch.removeCallbacks(searchRunnable);
        }
        super.onDestroyView();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (isAdded() && getView() != null) {
            loadExpenses();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_DATE_FILTER, dateFilter);
        outState.putString(STATE_CUSTOM_START, customStartDate);
        outState.putString(STATE_CUSTOM_END, customEndDate);
        outState.putString(STATE_CATEGORY, filterCategory);
        outState.putString(STATE_PAYMENT, filterPayment);
        outState.putString(STATE_SEARCH, searchQuery);
    }

    private void loadExpenses() {
        FilterRange range = resolveDateRange();
        List<Expense> expenses = databaseHelper.getFilteredExpenses(
                userId, range.startDate, range.endDateExclusive,
                filterCategory, filterPayment, searchQuery);

        adapter.setExpenses(expenses);
        tvFilterSummary.setText(buildFilterSummary(range));
        boolean hasCriteria = hasActiveCriteria();
        tvEmptyMessage.setText(emptyMessage(hasCriteria));

        boolean isEmpty = expenses.isEmpty();
        emptyState.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        recyclerExpenses.setVisibility(isEmpty ? View.GONE : View.VISIBLE);

        double total = 0;
        for (Expense expense : expenses) {
            total += expense.getAmount();
        }
        String countText = getResources().getQuantityString(
                R.plurals.expense_count, expenses.size(), expenses.size());
        tvListSubtitle.setText(getString(R.string.list_subtitle_format, countText,
                CurrencyUtils.format(total)));

        updateFilterButtons();
        if (!isEmpty) {
            recyclerExpenses.scrollToPosition(0);
        }
    }

    private FilterRange resolveDateRange() {
        String today = DateUtils.today();
        switch (dateFilter) {
            case DATE_TODAY:
                return new FilterRange(today, DateUtils.addDays(today, 1),
                        getString(R.string.today));
            case DATE_YESTERDAY:
                return new FilterRange(DateUtils.yesterday(), today,
                        getString(R.string.history_filter_yesterday));
            case DATE_THIS_WEEK:
                return new FilterRange(DateUtils.startOfWeek(today),
                        DateUtils.startOfNextWeek(today),
                        getString(R.string.history_filter_this_week));
            case DATE_THIS_MONTH:
                return new FilterRange(DateUtils.startOfCurrentMonth(),
                        DateUtils.startOfNextMonth(DateUtils.currentYear(),
                                DateUtils.currentMonth()),
                        getString(R.string.this_month));
            case DATE_LAST_MONTH:
                return new FilterRange(DateUtils.startOfLastMonth(),
                        DateUtils.startOfCurrentMonth(),
                        getString(R.string.history_filter_last_month));
            case DATE_CUSTOM:
                if (customStartDate != null && customEndDate != null) {
                    String label = customStartDate.equals(customEndDate)
                            ? DateUtils.toDisplayDate(customStartDate)
                            : getString(R.string.history_filter_range_summary,
                                    DateUtils.toDisplayDate(customStartDate),
                                    DateUtils.toDisplayDate(customEndDate));
                    return new FilterRange(customStartDate,
                            DateUtils.addDays(customEndDate, 1), label);
                }
                return new FilterRange(null, null,
                        getString(R.string.history_filter_all_time));
            default:
                return new FilterRange(null, null,
                        getString(R.string.history_filter_all_time));
        }
    }

    private String buildFilterSummary(FilterRange range) {
        List<String> parts = new ArrayList<>();
        parts.add(range.label);
        if (filterCategory != null) {
            parts.add(filterCategory);
        }
        if (filterPayment != null) {
            parts.add(filterPayment);
        }
        if (!TextUtils.isEmpty(searchQuery)) {
            parts.add(getString(R.string.history_filter_search_summary, searchQuery));
        }
        return TextUtils.join("  \u00B7  ", parts);
    }

    private int emptyMessage(boolean hasCriteria) {
        if (TextUtils.isEmpty(searchQuery) && filterCategory == null
                && filterPayment == null) {
            if (DATE_TODAY.equals(dateFilter)) {
                return R.string.empty_expenses_today;
            }
            if (DATE_THIS_MONTH.equals(dateFilter)) {
                return R.string.empty_expenses_month;
            }
        }
        return hasCriteria ? R.string.empty_expenses_filtered : R.string.empty_expenses_all;
    }

    private boolean hasActiveCriteria() {
        return !DATE_ALL.equals(dateFilter)
                || filterCategory != null
                || filterPayment != null
                || !TextUtils.isEmpty(searchQuery);
    }

    private void updateFilterButtons() {
        int idleColor = ContextCompat.getColor(requireContext(), R.color.text_secondary);
        int activeColor = ContextCompat.getColor(requireContext(), R.color.accent);

        btnFilterDate.setText(dateFilterButtonLabel());
        btnFilterDate.setTextColor(DATE_ALL.equals(dateFilter) ? idleColor : activeColor);

        boolean categoryActive = filterCategory != null;
        btnFilterCategory.setText(categoryActive
                ? filterCategory
                : getString(R.string.history_filter_category_button));
        btnFilterCategory.setTextColor(categoryActive ? activeColor : idleColor);

        boolean paymentActive = filterPayment != null;
        btnFilterPayment.setText(paymentActive
                ? filterPayment
                : getString(R.string.history_filter_payment_button));
        btnFilterPayment.setTextColor(paymentActive ? activeColor : idleColor);

        btnClearFilters.setVisibility(hasActiveCriteria() ? View.VISIBLE : View.GONE);
    }

    private String dateFilterButtonLabel() {
        switch (dateFilter) {
            case DATE_TODAY:
                return getString(R.string.today);
            case DATE_YESTERDAY:
                return getString(R.string.history_filter_yesterday);
            case DATE_THIS_WEEK:
                return getString(R.string.history_filter_this_week);
            case DATE_THIS_MONTH:
                return getString(R.string.this_month);
            case DATE_LAST_MONTH:
                return getString(R.string.history_filter_last_month);
            case DATE_CUSTOM:
                return getString(R.string.history_filter_custom_short);
            default:
                return getString(R.string.history_filter_all_time);
        }
    }

    private void showDateFilterDialog() {
        String[] labels = {
                getString(R.string.history_filter_all_time),
                getString(R.string.today),
                getString(R.string.history_filter_yesterday),
                getString(R.string.history_filter_this_week),
                getString(R.string.this_month),
                getString(R.string.history_filter_last_month),
                getString(R.string.history_filter_custom_range)
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.history_filter_date_title)
                .setSingleChoiceItems(labels, dateFilterIndex(), (dialog, which) -> {
                    dialog.dismiss();
                    if (which == DATE_FILTERS.length - 1) {
                        showCustomDateRangePicker();
                    } else {
                        dateFilter = DATE_FILTERS[which];
                        customStartDate = null;
                        customEndDate = null;
                        loadExpenses();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int dateFilterIndex() {
        for (int i = 0; i < DATE_FILTERS.length; i++) {
            if (DATE_FILTERS[i].equals(dateFilter)) {
                return i;
            }
        }
        return 0;
    }

    private void showCategoryFilterDialog() {
        String[] options = new String[CategoryUtils.CATEGORIES.length + 1];
        options[0] = getString(R.string.history_filter_all_categories);
        System.arraycopy(CategoryUtils.CATEGORIES, 0, options, 1,
                CategoryUtils.CATEGORIES.length);
        int checked = filterCategory == null
                ? 0
                : CategoryUtils.indexOf(filterCategory) + 1;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.history_filter_category_title)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    dialog.dismiss();
                    filterCategory = which == 0 ? null : CategoryUtils.CATEGORIES[which - 1];
                    loadExpenses();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showPaymentFilterDialog() {
        String[] options = {
                getString(R.string.history_filter_all_payments),
                "Cash",
                "UPI",
                "Card"
        };
        int checked;
        if ("Cash".equals(filterPayment)) {
            checked = 1;
        } else if ("UPI".equals(filterPayment)) {
            checked = 2;
        } else if ("Card".equals(filterPayment)) {
            checked = 3;
        } else {
            checked = 0;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.history_filter_payment_title)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) {
                        filterPayment = null;
                    } else if (which == 1) {
                        filterPayment = "Cash";
                    } else if (which == 2) {
                        filterPayment = "UPI";
                    } else {
                        filterPayment = "Card";
                    }
                    loadExpenses();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showCustomDateRangePicker() {
        String startInitial = customStartDate == null ? DateUtils.today() : customStartDate;
        pickDate(getString(R.string.history_filter_start_date), startInitial, null, startDate -> {
            String endInitial = customEndDate != null
                    && customEndDate.compareTo(startDate) >= 0
                    ? customEndDate
                    : startDate;
            pickDate(getString(R.string.history_filter_end_date), endInitial, startDate,
                    endDate -> {
                        customStartDate = startDate;
                        customEndDate = endDate;
                        dateFilter = DATE_CUSTOM;
                        loadExpenses();
                    });
        });
    }

    private void pickDate(String title, String initialDate, @Nullable String minDate,
                          OnDatePicked listener) {
        Calendar calendar = DateUtils.toCalendar(initialDate);
        DatePickerDialog dialog = new DatePickerDialog(requireContext(),
                (view, year, month, dayOfMonth) -> {
                    String picked = DateUtils.buildDbDate(year, month + 1, dayOfMonth);
                    if (minDate != null && picked.compareTo(minDate) < 0) {
                        Toast.makeText(requireContext(),
                                R.string.history_filter_range_invalid, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    listener.onDatePicked(picked);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle(title);
        if (minDate != null) {
            dialog.getDatePicker().setMinDate(DateUtils.toCalendar(minDate).getTimeInMillis());
        }

        dialog.create();
        int buttonTextColor = ContextCompat.getColor(
                requireContext(), R.color.date_picker_button_text);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(buttonTextColor);
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(buttonTextColor);
        dialog.show();
    }

    private void clearFilters() {
        dateFilter = DATE_ALL;
        customStartDate = null;
        customEndDate = null;
        filterCategory = null;
        filterPayment = null;
        searchQuery = "";
        if (!TextUtils.isEmpty(etSearch.getText())) {
            etSearch.setText("");
        } else {
            loadExpenses();
        }
    }

    private void confirmDelete(Expense expense) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_expense_title)
                .setMessage(getString(R.string.delete_expense_message)
                        + "\n\n" + CurrencyUtils.format(expense.getAmount())
                        + "  \u2022  " + expense.getCategory())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, which) -> deleteExpense(expense))
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(requireContext(), R.color.danger)));
        dialog.show();
    }

    private void deleteExpense(Expense expense) {
        int deleted = databaseHelper.deleteExpense(expense.getExpenseId(), userId);
        if (deleted > 0) {
            Toast.makeText(requireContext(), R.string.expense_deleted, Toast.LENGTH_SHORT).show();
            loadExpenses();
            SmartAlertEngine.evaluateAsync(requireContext());
        } else {
            Toast.makeText(requireContext(), R.string.expense_delete_failed, Toast.LENGTH_LONG).show();
        }
    }

    private interface OnDatePicked {
        void onDatePicked(String date);
    }

    private static final class FilterRange {
        final String startDate;
        final String endDateExclusive;
        final String label;

        FilterRange(String startDate, String endDateExclusive, String label) {
            this.startDate = startDate;
            this.endDateExclusive = endDateExclusive;
            this.label = label;
        }
    }
}
