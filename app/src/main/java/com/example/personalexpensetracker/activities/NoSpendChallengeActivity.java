package com.example.personalexpensetracker.activities;

import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.adapters.BadgeAdapter;
import com.example.personalexpensetracker.adapters.ChallengeCalendarAdapter;
import com.example.personalexpensetracker.adapters.ChallengeHistoryAdapter;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.AchievementBadge;
import com.example.personalexpensetracker.models.Challenge;
import com.example.personalexpensetracker.models.ChallengeDay;
import com.example.personalexpensetracker.utils.BadgeCatalog;
import com.example.personalexpensetracker.utils.ChallengeStats;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.InsetsHelper;
import com.example.personalexpensetracker.utils.SessionManager;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class NoSpendChallengeActivity extends AppCompatActivity {

    private static final int MAX_CHALLENGE_DAYS = 365;

    private DatabaseHelper databaseHelper;
    private long userId;
    private List<Challenge> challenges = new ArrayList<>();
    private ChallengeStats stats;
    private Challenge activeChallenge;

    private View noActiveCard;
    private View activeChallengeCard;
    private TextView tvStreakValue;
    private TextView tvLongestStreak;
    private TextView tvNoSpendDaysValue;
    private TextView tvMoneySavedValue;
    private TextView tvCompletedChallengesValue;
    private TextView tvActiveName;
    private TextView tvActiveDates;
    private TextView tvActiveProgressPercent;
    private TextView tvActiveProgress;
    private TextView tvActiveRemaining;
    private TextView tvActiveSaved;
    private TextView tvTodaySpend;
    private TextView tvBadgeCount;
    private TextView tvHistoryEmpty;
    private LinearProgressIndicator activeProgress;
    private ChallengeCalendarAdapter calendarAdapter;
    private BadgeAdapter badgeAdapter;
    private ChallengeHistoryAdapter historyAdapter;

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

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_no_spend_challenge);
        InsetsHelper.apply(findViewById(R.id.challengeRoot));

        bindViews();
        setupRecyclerViews();
        setupListeners();
    }

    private void bindViews() {
        noActiveCard = findViewById(R.id.noActiveCard);
        activeChallengeCard = findViewById(R.id.activeChallengeCard);
        tvStreakValue = findViewById(R.id.tvStreakValue);
        tvLongestStreak = findViewById(R.id.tvLongestStreak);
        tvNoSpendDaysValue = findViewById(R.id.tvNoSpendDaysValue);
        tvMoneySavedValue = findViewById(R.id.tvMoneySavedValue);
        tvCompletedChallengesValue = findViewById(R.id.tvCompletedChallengesValue);
        tvActiveName = findViewById(R.id.tvActiveName);
        tvActiveDates = findViewById(R.id.tvActiveDates);
        tvActiveProgressPercent = findViewById(R.id.tvActiveProgressPercent);
        tvActiveProgress = findViewById(R.id.tvActiveProgress);
        tvActiveRemaining = findViewById(R.id.tvActiveRemaining);
        tvActiveSaved = findViewById(R.id.tvActiveSaved);
        tvTodaySpend = findViewById(R.id.tvTodaySpend);
        tvBadgeCount = findViewById(R.id.tvBadgeCount);
        tvHistoryEmpty = findViewById(R.id.tvHistoryEmpty);
        activeProgress = findViewById(R.id.activeChallengeProgress);
    }

    private void setupRecyclerViews() {
        RecyclerView recyclerDays = findViewById(R.id.recyclerChallengeDays);
        calendarAdapter = new ChallengeCalendarAdapter();
        recyclerDays.setLayoutManager(new GridLayoutManager(this, 7));
        recyclerDays.setAdapter(calendarAdapter);
        calendarAdapter.setOnDayClickListener(this::showDayDetails);

        RecyclerView recyclerBadges = findViewById(R.id.recyclerBadges);
        badgeAdapter = new BadgeAdapter();
        recyclerBadges.setLayoutManager(new GridLayoutManager(this, 3));
        recyclerBadges.setAdapter(badgeAdapter);

        RecyclerView recyclerHistory = findViewById(R.id.recyclerHistory);
        historyAdapter = new ChallengeHistoryAdapter();
        recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        recyclerHistory.setAdapter(historyAdapter);
        historyAdapter.setOnChallengeActionListener(
                new ChallengeHistoryAdapter.OnChallengeActionListener() {
                    @Override
                    public void onChallengeClick(Challenge challenge) {
                        showChallengeDetails(challenge);
                    }

                    @Override
                    public void onChallengeCancel(Challenge challenge) {
                        confirmCancel(challenge);
                    }
                });
    }

    private void setupListeners() {
        findViewById(R.id.btnChallengeBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCreateChallenge)
                .setOnClickListener(v -> showCreateChallengeDialog());
        findViewById(R.id.btnCancelChallenge).setOnClickListener(v -> {
            if (activeChallenge != null) {
                confirmCancel(activeChallenge);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (databaseHelper != null) {
            loadChallenges();
        }
    }

    private void loadChallenges() {
        databaseHelper.markPastChallengesCompleted(userId, DateUtils.today());
        challenges = databaseHelper.getChallenges(userId);
        stats = ChallengeStats.compute(challenges, loadDailySpending(challenges));
        activeChallenge = databaseHelper.getLatestActiveChallenge(userId);

        updateDashboard();
        updateActiveChallenge();
        updateBadges();
        updateHistory();
    }

    private Map<String, Double> loadDailySpending(List<Challenge> challengeList) {
        String minStart = null;
        String maxEnd = null;
        for (Challenge challenge : challengeList) {
            String start = challenge.getStartDate();
            String end = challenge.getEndDate();
            if (start == null || end == null) {
                continue;
            }
            if (minStart == null || start.compareTo(minStart) < 0) {
                minStart = start;
            }
            if (maxEnd == null || end.compareTo(maxEnd) > 0) {
                maxEnd = end;
            }
        }
        if (minStart == null || maxEnd == null) {
            return Collections.emptyMap();
        }
        return databaseHelper.getFilteredDailyTotals(userId, minStart,
                DateUtils.addDays(maxEnd, 1), null, null);
    }

    private void updateDashboard() {
        tvStreakValue.setText(String.valueOf(stats.getCurrentStreak()));
        tvLongestStreak.setText(getString(R.string.challenge_best_streak,
                stats.getLongestStreak()));
        tvNoSpendDaysValue.setText(String.valueOf(stats.getTotalNoSpendDays()));
        tvMoneySavedValue.setText(CurrencyUtils.formatWhole(stats.getTotalSaved()));
        tvCompletedChallengesValue.setText(String.valueOf(stats.getCompletedChallenges()));
    }

    private void updateActiveChallenge() {
        ChallengeStats.ChallengeSummary summary = activeChallenge == null
                ? null : stats.getSummary(activeChallenge.getChallengeId());
        if (activeChallenge == null || summary == null) {
            activeChallenge = null;
            activeChallengeCard.setVisibility(View.GONE);
            noActiveCard.setVisibility(View.VISIBLE);
            calendarAdapter.setDays(Collections.emptyList());
            return;
        }

        noActiveCard.setVisibility(View.GONE);
        activeChallengeCard.setVisibility(View.VISIBLE);

        tvActiveName.setText(activeChallenge.getChallengeName());
        tvActiveDates.setText(getString(R.string.challenge_details_dates,
                DateUtils.toDisplayDate(activeChallenge.getStartDate()),
                DateUtils.toDisplayDate(activeChallenge.getEndDate())));

        int percent = summary.getProgressPercent();
        tvActiveProgressPercent.setText(getString(R.string.challenge_progress_percent, percent));
        activeProgress.setProgressCompat(percent, true);
        tvActiveProgress.setText(getString(R.string.challenge_completed_days,
                summary.noSpendDays, summary.durationDays));
        tvActiveRemaining.setText(getString(R.string.challenge_remaining_days,
                summary.remainingDays));
        tvActiveSaved.setText(getString(R.string.challenge_estimated_saved,
                CurrencyUtils.formatWhole(summary.saved)));

        ChallengeDay today = null;
        for (ChallengeDay day : summary.days) {
            if (day.getDate().equals(stats.getToday())) {
                today = day;
                break;
            }
        }
        if (today == null) {
            tvTodaySpend.setText(R.string.challenge_day_upcoming);
        } else {
            tvTodaySpend.setText(getString(R.string.challenge_today_spend,
                    CurrencyUtils.formatWhole(today.getSpent())));
        }

        calendarAdapter.setDays(summary.days);
    }

    private void updateBadges() {
        List<String> earned = BadgeCatalog.evaluate(
                stats.getTotalNoSpendDays(), stats.getLongestStreak());
        for (String code : earned) {
            databaseHelper.unlockBadge(userId, code);
        }

        Map<String, String> unlocked = databaseHelper.getUnlockedBadges(userId);
        List<AchievementBadge> badges = BadgeCatalog.buildBadges(this, unlocked);
        badgeAdapter.setBadges(badges);

        int unlockedCount = 0;
        for (AchievementBadge badge : badges) {
            if (badge.isUnlocked()) {
                unlockedCount++;
            }
        }
        tvBadgeCount.setText(getString(R.string.challenge_badge_count,
                unlockedCount, badges.size()));
    }

    private void updateHistory() {
        historyAdapter.setChallenges(challenges, stats.getSummaries());
        tvHistoryEmpty.setVisibility(challenges.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showCreateChallengeDialog() {
        View content = LayoutInflater.from(this)
                .inflate(R.layout.dialog_create_challenge, null, false);

        TextInputLayout tilName = content.findViewById(R.id.tilChallengeName);
        TextInputLayout tilAllowance = content.findViewById(R.id.tilAllowance);
        TextInputEditText etName = content.findViewById(R.id.etChallengeName);
        TextInputEditText etAllowance = content.findViewById(R.id.etAllowance);
        TextInputEditText etDescription = content.findViewById(R.id.etChallengeDescription);
        MaterialButtonToggleGroup toggleDuration = content.findViewById(R.id.toggleDuration);
        TextView tvStart = content.findViewById(R.id.tvChallengeStartValue);
        TextView tvEnd = content.findViewById(R.id.tvChallengeEndValue);
        TextView tvError = content.findViewById(R.id.tvChallengeError);

        String today = DateUtils.today();
        final String maxChallengeDate = DateUtils.addDays(today, MAX_CHALLENGE_DAYS - 1);
        final String[] startDate = {today};
        final String[] endDate = {DateUtils.addDays(today, 6)};

        toggleDuration.check(R.id.btnDur7);
        updateDateLabels(tvStart, tvEnd, startDate[0], endDate[0]);

        toggleDuration.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            tvError.setVisibility(View.GONE);
            int days = presetDuration(checkedId);
            if (days > 0) {
                endDate[0] = DateUtils.addDays(startDate[0], days - 1);
                updateDateLabels(tvStart, tvEnd, startDate[0], endDate[0]);
            }
        });

        content.findViewById(R.id.cardChallengeStart).setOnClickListener(v -> {
            pickDate(getString(R.string.challenge_start), startDate[0], today, maxChallengeDate,
                    picked -> {
                        startDate[0] = picked;
                        int presetDays = presetDuration(toggleDuration.getCheckedButtonId());
                        if (presetDays > 0) {
                            endDate[0] = DateUtils.addDays(picked, presetDays - 1);
                            tvError.setVisibility(View.GONE);
                        } else if (endDate[0].compareTo(picked) < 0) {
                            showDialogError(tvError, getString(R.string.challenge_invalid_dates));
                        } else {
                            tvError.setVisibility(View.GONE);
                        }
                        updateDateLabels(tvStart, tvEnd, startDate[0], endDate[0]);
                    });
        });

        content.findViewById(R.id.cardChallengeEnd).setOnClickListener(v -> {
            pickDate(getString(R.string.challenge_end), endDate[0], startDate[0], maxChallengeDate,
                    picked -> {
                        endDate[0] = picked;
                        toggleDuration.check(R.id.btnDurCustom);
                        if (endDate[0].compareTo(startDate[0]) < 0) {
                            showDialogError(tvError, getString(R.string.challenge_invalid_dates));
                        } else {
                            tvError.setVisibility(View.GONE);
                        }
                        updateDateLabels(tvStart, tvEnd, startDate[0], endDate[0]);
                    });
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.challenge_create_title)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.challenge_save, null)
                .create();

        dialog.setOnShowListener(ignored -> dialog
                .getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    tilName.setError(null);
                    tilAllowance.setError(null);
                    tvError.setVisibility(View.GONE);

                    String name = textOf(etName);
                    if (name.isEmpty()) {
                        tilName.setError(getString(R.string.challenge_name_required));
                        return;
                    }

                    double allowance;
                    try {
                        allowance = CurrencyUtils.parse(textOf(etAllowance));
                    } catch (NumberFormatException e) {
                        tilAllowance.setError(getString(R.string.challenge_allowance_invalid));
                        return;
                    }
                    if (allowance <= 0 || Double.isNaN(allowance) || Double.isInfinite(allowance)) {
                        tilAllowance.setError(getString(R.string.challenge_allowance_invalid));
                        return;
                    }

                    if (startDate[0].compareTo(today) < 0) {
                        showDialogError(tvError, getString(R.string.challenge_start_past));
                        return;
                    }
                    if (endDate[0].compareTo(startDate[0]) < 0) {
                        showDialogError(tvError, getString(R.string.challenge_invalid_dates));
                        return;
                    }

                    int days = challengeDurationDays(startDate[0], endDate[0]);
                    if (days < 1 || days > MAX_CHALLENGE_DAYS) {
                        showDialogError(tvError, getString(R.string.challenge_duration_invalid));
                        return;
                    }

                    if (databaseHelper.getLatestActiveChallenge(userId) != null) {
                        showDialogError(tvError, getString(R.string.challenge_limit_reached));
                        return;
                    }

                    long id = databaseHelper.createChallenge(userId, name, startDate[0],
                            endDate[0], allowance, textOf(etDescription));
                    if (id > 0) {
                        dialog.dismiss();
                        Toast.makeText(this, R.string.challenge_saved, Toast.LENGTH_SHORT).show();
                        loadChallenges();
                    } else {
                        showDialogError(tvError, getString(R.string.challenge_save_failed));
                    }
                }));

        dialog.show();
    }

    private static int presetDuration(int checkedId) {
        if (checkedId == R.id.btnDur1) {
            return 1;
        }
        if (checkedId == R.id.btnDur3) {
            return 3;
        }
        if (checkedId == R.id.btnDur7) {
            return 7;
        }
        if (checkedId == R.id.btnDur15) {
            return 15;
        }
        if (checkedId == R.id.btnDur30) {
            return 30;
        }
        return 0;
    }

    private static int challengeDurationDays(String startDate, String endDate) {
        return DateUtils.daysBetween(startDate, DateUtils.addDays(endDate, 1));
    }

    private void updateDateLabels(TextView tvStart, TextView tvEnd,
                                  String startDate, String endDate) {
        tvStart.setText(DateUtils.toDisplayDate(startDate));
        tvEnd.setText(DateUtils.toDisplayDate(endDate));
    }

    private void showDialogError(TextView tvError, String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private static String textOf(EditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }

    private void showDayDetails(ChallengeDay day) {
        StringBuilder message = new StringBuilder();
        message.append(dayStatusLabel(day)).append('\n');
        message.append(getString(R.string.challenge_spent_format,
                CurrencyUtils.formatWhole(day.getSpent()))).append('\n');
        message.append(getString(R.string.challenge_allowance_value,
                CurrencyUtils.formatWhole(day.getAllowance()))).append('\n');
        if (day.isEnded() && day.isNoSpend()) {
            message.append(getString(R.string.challenge_saved_format,
                    CurrencyUtils.formatWhole(day.getSaved())));
        } else if (ChallengeDay.STATUS_TODAY.equals(day.getStatus())
                || ChallengeDay.STATUS_SPENDING.equals(day.getStatus())) {
            if (message.length() > 0) {
                message.append('\n');
            }
            message.append(getString(R.string.challenge_day_today_detail));
        } else if (ChallengeDay.STATUS_UPCOMING.equals(day.getStatus())) {
            if (message.length() > 0) {
                message.append('\n');
            }
            message.append(getString(R.string.challenge_day_upcoming_detail));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(DateUtils.toDisplayDate(day.getDate()))
                .setMessage(message.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String dayStatusLabel(ChallengeDay day) {
        if (ChallengeDay.STATUS_COMPLETED.equals(day.getStatus())) {
            return getString(R.string.challenge_day_completed);
        }
        if (ChallengeDay.STATUS_SPENDING.equals(day.getStatus())) {
            return getString(R.string.challenge_day_spending);
        }
        if (ChallengeDay.STATUS_MISSED.equals(day.getStatus())) {
            return getString(R.string.challenge_day_missed);
        }
        if (ChallengeDay.STATUS_TODAY.equals(day.getStatus())) {
            return getString(R.string.challenge_day_today);
        }
        return getString(R.string.challenge_day_upcoming);
    }

    private void showChallengeDetails(Challenge challenge) {
        ChallengeStats.ChallengeSummary summary = stats.getSummary(challenge.getChallengeId());
        StringBuilder message = new StringBuilder();
        message.append(getString(R.string.challenge_details_dates,
                DateUtils.toDisplayDate(challenge.getStartDate()),
                DateUtils.toDisplayDate(challenge.getEndDate()))).append('\n');
        message.append(getString(R.string.challenge_details_duration,
                challenge.getDurationDays())).append('\n');
        message.append(getString(R.string.challenge_details_completed,
                summary == null ? 0 : summary.noSpendDays)).append('\n');
        message.append(getString(R.string.challenge_details_saved,
                CurrencyUtils.formatWhole(summary == null ? 0 : summary.saved))).append('\n');
        message.append(getString(R.string.challenge_allowance_value,
                CurrencyUtils.formatWhole(challenge.getDailyAllowance()))).append('\n');
        message.append(challengeStatusLabel(challenge)).append("\n\n");
        message.append(getString(R.string.challenge_details_description)).append('\n');
        message.append(TextUtils.isEmpty(challenge.getDescription())
                ? getString(R.string.challenge_no_description)
                : challenge.getDescription());

        new MaterialAlertDialogBuilder(this)
                .setTitle(challenge.getChallengeName())
                .setMessage(message.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private String challengeStatusLabel(Challenge challenge) {
        if (Challenge.STATUS_CANCELLED.equals(challenge.getStatus())) {
            return getString(R.string.challenge_status_cancelled);
        }
        if (Challenge.STATUS_COMPLETED.equals(challenge.getStatus())) {
            return getString(R.string.challenge_status_completed);
        }
        return getString(R.string.challenge_status_active);
    }

    private void confirmCancel(Challenge challenge) {
        if (challenge == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.challenge_cancel_title)
                .setMessage(R.string.challenge_cancel_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.challenge_cancel, (dialog, which) -> {
                    int rows = databaseHelper.cancelChallenge(
                            challenge.getChallengeId(), userId);
                    if (rows > 0) {
                        Toast.makeText(this, R.string.challenge_cancelled,
                                Toast.LENGTH_SHORT).show();
                        loadChallenges();
                    } else {
                        Toast.makeText(this, R.string.challenge_cancel_failed,
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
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
            long min = DateUtils.toCalendar(minDate).getTimeInMillis();
            long max = DateUtils.toCalendar(maxDate).getTimeInMillis();
            if (min <= max) {
                dialog.getDatePicker().setMinDate(min);
                dialog.getDatePicker().setMaxDate(max);
            }
        } catch (RuntimeException ignored) {
            // Keep the picker usable even if the platform rejects a bound.
        }
        dialog.create();
        int buttonTextColor = ContextCompat.getColor(this, R.color.date_picker_button_text);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(buttonTextColor);
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(buttonTextColor);
        dialog.show();
    }
}
