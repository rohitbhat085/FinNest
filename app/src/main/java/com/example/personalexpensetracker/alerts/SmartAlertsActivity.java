package com.example.personalexpensetracker.alerts;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.activities.MainActivity;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.AlertHistoryItem;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.InsetsHelper;
import com.example.personalexpensetracker.utils.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Map;

public class SmartAlertsActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private long userId;
    private int year;
    private int month;
    private boolean initializing = true;

    private TextView tvStatus;
    private TextView tvActiveTypes;
    private TextView tvLastAlert;
    private TextView tvMonthlyUsage;
    private TextView tvDailySpending;
    private View cardPermission;
    private MaterialSwitch switchMaster;
    private MaterialSwitch switchMonthly;
    private MaterialSwitch switchCategory;
    private MaterialSwitch switchDaily;
    private MaterialSwitch switchUnusual;
    private MaterialSwitch switchIncrease;
    private MaterialSwitch switch50;
    private MaterialSwitch switch75;
    private MaterialSwitch switch80;
    private MaterialSwitch switch90;
    private MaterialSwitch switch100;
    private MaterialSwitch switchSound;
    private MaterialSwitch switchVibration;
    private EditText etDailyLimit;
    private EditText etUnusualMultiplier;
    private EditText etIncreasePercent;
    private TextView tvSummaryTime;
    private LinearLayout categoryBudgetContainer;
    private LinearLayout alertsContainer;
    private TextView tvEmptyAlerts;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    AlertPreferences.setMasterEnabled(this, userId, true);
                    syncPreferences();
                } else {
                    switchMaster.setChecked(false);
                    Toast.makeText(this, R.string.smart_alerts_permission_denied,
                            Toast.LENGTH_LONG).show();
                }
                updatePermissionCard();
                refreshDashboard();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_smart_alerts);
        InsetsHelper.apply(findViewById(R.id.smartAlertsRoot));

        sessionManager = new SessionManager(this);
        userId = sessionManager.getUserId();
        if (!sessionManager.isLoggedIn() || userId <= 0) {
            finish();
            return;
        }
        databaseHelper = DatabaseHelper.getInstance(this);
        year = sessionManager.getSelectedYear();
        month = sessionManager.getSelectedMonth();

        tvStatus = findViewById(R.id.tvSmartStatus);
        tvActiveTypes = findViewById(R.id.tvActiveTypes);
        tvLastAlert = findViewById(R.id.tvLastAlert);
        tvMonthlyUsage = findViewById(R.id.tvMonthlyUsage);
        tvDailySpending = findViewById(R.id.tvDailySpending);
        cardPermission = findViewById(R.id.cardNotificationPermission);
        switchMaster = findViewById(R.id.switchMaster);
        switchMonthly = findViewById(R.id.switchMonthly);
        switchCategory = findViewById(R.id.switchCategory);
        switchDaily = findViewById(R.id.switchDaily);
        switchUnusual = findViewById(R.id.switchUnusual);
        switchIncrease = findViewById(R.id.switchIncrease);
        switch50 = findViewById(R.id.switch50);
        switch75 = findViewById(R.id.switch75);
        switch80 = findViewById(R.id.switch80);
        switch90 = findViewById(R.id.switch90);
        switch100 = findViewById(R.id.switch100);
        switchSound = findViewById(R.id.switchSound);
        switchVibration = findViewById(R.id.switchVibration);
        etDailyLimit = findViewById(R.id.etDailyLimit);
        etUnusualMultiplier = findViewById(R.id.etUnusualMultiplier);
        etIncreasePercent = findViewById(R.id.etIncreasePercent);
        tvSummaryTime = findViewById(R.id.tvSummaryTime);
        categoryBudgetContainer = findViewById(R.id.categoryBudgetContainer);
        alertsContainer = findViewById(R.id.alertsContainer);
        tvEmptyAlerts = findViewById(R.id.tvEmptyAlerts);

        loadPreferenceValues();
        bindListeners();
        updatePermissionCard();
        refreshDashboard();
        renderCategoryBudgets();
        renderRecentAlerts();
        initializing = false;
    }

    private void loadPreferenceValues() {
        switchMaster.setChecked(AlertPreferences.isMasterEnabled(this, userId));
        switchMonthly.setChecked(AlertPreferences.isMonthlyEnabled(this, userId));
        switchCategory.setChecked(AlertPreferences.isCategoryEnabled(this, userId));
        switchDaily.setChecked(AlertPreferences.isDailyEnabled(this, userId));
        switchUnusual.setChecked(AlertPreferences.isUnusualEnabled(this, userId));
        switchIncrease.setChecked(AlertPreferences.isIncreaseEnabled(this, userId));
        switch50.setChecked(AlertPreferences.isMonthlyThresholdEnabled(this, userId, 50));
        switch75.setChecked(AlertPreferences.isMonthlyThresholdEnabled(this, userId, 75));
        switch80.setChecked(AlertPreferences.isMonthlyThresholdEnabled(this, userId, 80));
        switch90.setChecked(AlertPreferences.isMonthlyThresholdEnabled(this, userId, 90));
        switch100.setChecked(AlertPreferences.isMonthlyThresholdEnabled(this, userId, 100));
        switchSound.setChecked(AlertPreferences.isSoundEnabled(this, userId));
        switchVibration.setChecked(AlertPreferences.isVibrationEnabled(this, userId));
        etDailyLimit.setText(plain(AlertPreferences.getDailyLimit(this, userId)));
        etUnusualMultiplier.setText(plain(AlertPreferences.getUnusualMultiplier(this, userId)));
        etIncreasePercent.setText(plain(AlertPreferences.getIncreasePercent(this, userId)));
        updateSummaryTimeLabel();
    }

    private void bindListeners() {
        switchMaster.setOnCheckedChangeListener((button, checked) -> {
            if (initializing) {
                return;
            }
            if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
            AlertPreferences.setMasterEnabled(this, userId, checked);
            if (checked) {
                syncPreferences();
            }
            refreshDashboard();
        });

        bindToggle(switchMonthly, value -> AlertPreferences.setMonthlyEnabled(this, userId, value));
        bindToggle(switchCategory, value -> AlertPreferences.setCategoryEnabled(this, userId, value));
        bindToggle(switchDaily, value -> AlertPreferences.setDailyEnabled(this, userId, value));
        bindToggle(switchUnusual, value -> AlertPreferences.setUnusualEnabled(this, userId, value));
        bindToggle(switchIncrease, value -> AlertPreferences.setIncreaseEnabled(this, userId, value));
        bindToggle(switch50, value -> AlertPreferences.setMonthlyThresholdEnabled(this, userId, 50, value));
        bindToggle(switch75, value -> AlertPreferences.setMonthlyThresholdEnabled(this, userId, 75, value));
        bindToggle(switch80, value -> AlertPreferences.setMonthlyThresholdEnabled(this, userId, 80, value));
        bindToggle(switch90, value -> AlertPreferences.setMonthlyThresholdEnabled(this, userId, 90, value));
        bindToggle(switch100, value -> AlertPreferences.setMonthlyThresholdEnabled(this, userId, 100, value));
        bindToggle(switchSound, value -> AlertPreferences.setSoundEnabled(this, userId, value));
        bindToggle(switchVibration, value -> AlertPreferences.setVibrationEnabled(this, userId, value));

        bindNumber(etDailyLimit, AlertPreferences.DEFAULT_DAILY_LIMIT, value ->
                AlertPreferences.setDailyLimit(this, userId, value));
        bindNumber(etUnusualMultiplier, AlertPreferences.DEFAULT_UNUSUAL_MULTIPLIER, value ->
                AlertPreferences.setUnusualMultiplier(this, userId, value));
        bindNumber(etIncreasePercent, AlertPreferences.DEFAULT_INCREASE_PERCENT, value ->
                AlertPreferences.setIncreasePercent(this, userId, value));

        findViewById(R.id.btnSummaryTime).setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btnOpenNotificationSettings).setOnClickListener(v -> openNotificationSettings());
    }

    private void bindToggle(MaterialSwitch toggle, BooleanConsumer setter) {
        toggle.setOnCheckedChangeListener((button, checked) -> {
            if (initializing) {
                return;
            }
            setter.accept(checked);
            syncPreferences();
            refreshDashboard();
        });
    }

    private void bindNumber(EditText input, double fallback, DoubleConsumer setter) {
        input.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                return;
            }
            String raw = input.getText() == null ? "" : input.getText().toString().trim();
            double value;
            try {
                value = Double.parseDouble(raw);
                if (value < 0 || !Double.isFinite(value)) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                value = fallback;
                input.setText(plain(fallback));
                Toast.makeText(this, R.string.smart_alerts_invalid_number, Toast.LENGTH_SHORT).show();
            }
            setter.accept(value);
            syncPreferences();
        });
    }

    private void syncPreferences() {
        boolean sound = AlertPreferences.isSoundEnabled(this, userId);
        boolean vibration = AlertPreferences.isVibrationEnabled(this, userId);
        SmartAlertNotifier.syncChannel(this, sound, vibration);
        SmartAlertScheduler.schedule(this);
        if (AlertPreferences.isMasterEnabled(this, userId)) {
            SmartAlertEngine.evaluateAsync(this);
            refreshDashboard();
            renderRecentAlerts();
        }
    }

    private void showTimePicker() {
        int hour = AlertPreferences.getSummaryHour(this, userId);
        int minute = AlertPreferences.getSummaryMinute(this, userId);
        new TimePickerDialog(this, (view, hourOfDay, minuteOfHour) -> {
            AlertPreferences.setSummaryTime(this, userId, hourOfDay, minuteOfHour);
            updateSummaryTimeLabel();
            SmartAlertScheduler.schedule(this);
        }, hour, minute, true).show();
    }

    private void updateSummaryTimeLabel() {
        tvSummaryTime.setText(getString(R.string.smart_alerts_summary_time_format,
                AlertPreferences.getSummaryHour(this, userId),
                AlertPreferences.getSummaryMinute(this, userId)));
    }

    private void updatePermissionCard() {
        boolean blocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
        cardPermission.setVisibility(blocked ? View.VISIBLE : View.GONE);
    }

    private void openNotificationSettings() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", getPackageName(), null));
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    private void refreshDashboard() {
        boolean enabled = AlertPreferences.isMasterEnabled(this, userId);
        tvStatus.setText(enabled ? R.string.smart_alerts_status_on : R.string.smart_alerts_status_off);
        tvActiveTypes.setText(getString(R.string.smart_alerts_active_types,
                AlertPreferences.activeTypeCount(this, userId)));

        String last = databaseHelper.getLastAlertTime(userId);
        tvLastAlert.setText(last == null || last.isEmpty()
                ? getString(R.string.smart_alerts_never)
                : getString(R.string.smart_alerts_last_alert, last));

        double budget = databaseHelper.getBudget(userId, year, month);
        double spent = databaseHelper.getMonthlyTotal(userId, year, month);
        tvMonthlyUsage.setText(getString(R.string.smart_alerts_monthly_usage,
                CurrencyUtils.formatWhole(spent), CurrencyUtils.formatWhole(budget)));
        tvDailySpending.setText(getString(R.string.smart_alerts_daily_spending,
                CurrencyUtils.formatWhole(databaseHelper.getDailyTotal(userId, DateUtils.today()))));
    }

    private void renderCategoryBudgets() {
        categoryBudgetContainer.removeAllViews();
        Map<String, Double> budgets = databaseHelper.getCategoryBudgets(userId, year, month);
        for (String category : CategoryUtils.CATEGORIES) {
            Double value = budgets.get(category);
            String label = value == null || value <= 0
                    ? getString(R.string.smart_alerts_category_not_set, category)
                    : getString(R.string.smart_alerts_category_budget_format,
                    category, CurrencyUtils.formatWhole(value));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView text = new TextView(this);
            text.setText(label);
            text.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            text.setTextSize(13f);
            row.addView(text, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            MaterialButton button = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setText(R.string.smart_alerts_set_budget);
            button.setOnClickListener(v -> showCategoryBudgetDialog(category));
            row.addView(button);
            categoryBudgetContainer.addView(row);
        }
    }

    private void showCategoryBudgetDialog(String category) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_set_budget, null, false);
        TextView message = dialogView.findViewById(R.id.tvBudgetDialogMessage);
        TextInputLayout inputLayout = dialogView.findViewById(R.id.tilBudgetAmount);
        EditText input = dialogView.findViewById(R.id.etBudgetAmount);
        message.setText(getString(R.string.smart_alerts_category_dialog_message, category));
        double current = databaseHelper.getCategoryBudget(userId, category, year, month);
        if (current > 0) {
            input.setText(plain(current));
            input.setSelection(input.getText().length());
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.smart_alerts_category_dialog_title, category))
                .setView(dialogView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String raw = input.getText() == null ? "" : input.getText().toString().trim();
                    double amount;
                    try {
                        amount = Double.parseDouble(raw);
                    } catch (NumberFormatException e) {
                        inputLayout.setError(getString(R.string.smart_alerts_invalid_number));
                        return;
                    }
                    if (amount < 0) {
                        inputLayout.setError(getString(R.string.smart_alerts_invalid_number));
                        return;
                    }
                    if (databaseHelper.setCategoryBudget(userId, category, year, month, amount)) {
                        Toast.makeText(this, R.string.smart_alerts_saved, Toast.LENGTH_SHORT).show();
                        renderCategoryBudgets();
                        if (AlertPreferences.isMasterEnabled(this, userId)) {
                            SmartAlertEngine.evaluateAsync(this);
                        }
                    }
                });
        builder.show();
    }

    private void renderRecentAlerts() {
        List<AlertHistoryItem> alerts = databaseHelper.getRecentAlerts(userId, 10);
        tvEmptyAlerts.setVisibility(alerts.isEmpty() ? View.VISIBLE : View.GONE);
        alertsContainer.removeAllViews();
        for (AlertHistoryItem item : alerts) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_smart_alert,
                    alertsContainer, false);
            ((TextView) row.findViewById(R.id.tvAlertMessage)).setText(item.getMessage());
            ((TextView) row.findViewById(R.id.tvAlertDate))
                    .setText(getString(R.string.smart_alerts_alert_date, item.getCreatedAt()));
            row.setOnClickListener(v -> openTarget(item.getTargetScreen()));
            alertsContainer.addView(row);
        }
    }

    private void openTarget(String target) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(SmartAlertNotifier.EXTRA_TARGET_SCREEN,
                target == null ? AlertTypes.TARGET_SUMMARY : target);
        startActivity(intent);
        finish();
    }

    private static String plain(double value) {
        return CurrencyUtils.plain(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionCard();
        refreshDashboard();
        renderRecentAlerts();
    }

    interface BooleanConsumer {
        void accept(boolean value);
    }

    interface DoubleConsumer {
        void accept(double value);
    }
}
