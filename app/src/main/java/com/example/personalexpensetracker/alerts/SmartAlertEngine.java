package com.example.personalexpensetracker.alerts;

import android.content.Context;
import android.util.Log;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.SessionManager;

import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Evaluates every enabled alert against the signed-in user's real SQLite data.
 * All calculations run off the main thread; a notification is only emitted
 * when the matching user/type/period/threshold row is newly inserted.
 */
public final class SmartAlertEngine {

    private static final String TAG = "SmartAlertEngine";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final int[] MONTHLY_THRESHOLDS = {50, 75, 80, 90, 100};
    private static final int MIN_HISTORY_DAYS = 7;
    private static final int HISTORY_WINDOW_DAYS = 30;

    private SmartAlertEngine() {
    }

    public static void evaluateAsync(Context context) {
        final Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                evaluate(app);
            } catch (Exception e) {
                Log.e(TAG, "Smart alert evaluation failed", e);
            }
        });
    }

    public static void evaluate(Context context) {
        SessionManager session = new SessionManager(context);
        if (!session.isLoggedIn()) {
            return;
        }
        long userId = session.getUserId();
        if (userId <= 0 || !AlertPreferences.isMasterEnabled(context, userId)) {
            return;
        }
        if (!SmartAlertNotifier.canPost(context)) {
            return;
        }

        DatabaseHelper db = DatabaseHelper.getInstance(context);
        int year = session.getSelectedYear();
        int month = session.getSelectedMonth();
        evaluateMonthly(context, db, userId, year, month);
        evaluateCategories(context, db, userId, year, month);
        evaluateDaily(context, db, userId);
        evaluateUnusual(context, db, userId);
        evaluateCategoryIncrease(context, db, userId, year, month);
    }

    private static void evaluateMonthly(Context context, DatabaseHelper db, long userId,
                                        int year, int month) {
        if (!AlertPreferences.isMonthlyEnabled(context, userId)) {
            return;
        }
        double budget = db.getBudget(userId, year, month);
        if (budget <= 0) {
            return;
        }
        double spent = db.getMonthlyTotal(userId, year, month);
        String period = period(year, month) + "|budget=" + amountKey(budget);

        for (int percent : MONTHLY_THRESHOLDS) {
            if (!AlertPreferences.isMonthlyThresholdEnabled(context, userId, percent)) {
                continue;
            }
            String key = period + "|threshold=" + percent;
            double moneyLeft = budget - spent;
            String message;
            if (percent == 90) {
                message = context.getString(R.string.smart_alert_monthly_remaining,
                        CurrencyUtils.formatWhole(Math.max(0, moneyLeft)));
            } else if (percent == 100) {
                message = context.getString(R.string.smart_alert_monthly_reached);
            } else {
                message = context.getString(R.string.smart_alert_monthly_used,
                        percent, CurrencyUtils.formatWhole(Math.max(0, moneyLeft)));
            }
            fire(context, db, userId, AlertTypes.MONTHLY, key, percent,
                    spent >= budget * percent / 100d, message, AlertTypes.TARGET_SUMMARY);
        }

        String overKey = period + "|threshold=over";
        String overMessage = context.getString(R.string.smart_alert_monthly_exceeded,
                CurrencyUtils.formatWhole(spent - budget));
        fire(context, db, userId, AlertTypes.MONTHLY, overKey, 101,
                spent > budget, overMessage, AlertTypes.TARGET_SUMMARY);
    }

    private static void evaluateCategories(Context context, DatabaseHelper db, long userId,
                                           int year, int month) {
        if (!AlertPreferences.isCategoryEnabled(context, userId)) {
            return;
        }
        Map<String, Double> budgets = db.getCategoryBudgets(userId, year, month);
        if (budgets.isEmpty()) {
            return;
        }
        Map<String, Double> totals = db.getCategoryTotals(userId, year, month);

        for (Map.Entry<String, Double> entry : budgets.entrySet()) {
            String category = CategoryUtils.normalize(entry.getKey());
            double budget = entry.getValue();
            if (budget <= 0) {
                continue;
            }
            double spent = totals.containsKey(category) ? totals.get(category) : 0d;
            String period = period(year, month) + "|" + category + "|budget=" + amountKey(budget);

            String eightyKey = period + "|threshold=80";
            String eightyMessage = context.getString(R.string.smart_alert_category_used,
                    category, CurrencyUtils.formatWhole(Math.max(0, budget - spent)));
            fire(context, db, userId, AlertTypes.CATEGORY, eightyKey, 80,
                    spent >= budget * 0.8d, eightyMessage, AlertTypes.TARGET_ANALYTICS);

            String reachedKey = period + "|threshold=100";
            fire(context, db, userId, AlertTypes.CATEGORY, reachedKey, 100,
                    spent >= budget, context.getString(R.string.smart_alert_category_reached,
                            category), AlertTypes.TARGET_ANALYTICS);

            String overKey = period + "|threshold=over";
            fire(context, db, userId, AlertTypes.CATEGORY, overKey, 101,
                    spent > budget, context.getString(R.string.smart_alert_category_exceeded,
                            category, CurrencyUtils.formatWhole(spent - budget)),
                    AlertTypes.TARGET_ANALYTICS);
        }
    }

    private static void evaluateDaily(Context context, DatabaseHelper db, long userId) {
        if (!AlertPreferences.isDailyEnabled(context, userId)) {
            return;
        }
        double limit = AlertPreferences.getDailyLimit(context, userId);
        if (limit <= 0) {
            return;
        }
        String today = DateUtils.today();
        double spent = db.getDailyTotal(userId, today);
        String period = today + "|limit=" + amountKey(limit);

        String eightyKey = period + "|threshold=80";
        String eightyMessage = context.getString(R.string.smart_alert_daily_used,
                Math.round(spent * 100d / limit),
                CurrencyUtils.formatWhole(Math.max(0, limit - spent)));
        fire(context, db, userId, AlertTypes.DAILY, eightyKey, 80,
                spent >= limit * 0.8d, eightyMessage, AlertTypes.TARGET_HISTORY);

        String overKey = period + "|threshold=over";
        fire(context, db, userId, AlertTypes.DAILY, overKey, 101,
                spent > limit, context.getString(R.string.smart_alert_daily_exceeded,
                        CurrencyUtils.formatWhole(spent - limit)), AlertTypes.TARGET_HISTORY);
    }

    private static void evaluateUnusual(Context context, DatabaseHelper db, long userId) {
        if (!AlertPreferences.isUnusualEnabled(context, userId)) {
            return;
        }
        double multiplier = AlertPreferences.getUnusualMultiplier(context, userId);
        if (multiplier < 1.5d) {
            multiplier = 1.5d;
        }
        String today = DateUtils.today();
        Calendar historyStart = DateUtils.toCalendar(today);
        historyStart.add(Calendar.DAY_OF_MONTH, -HISTORY_WINDOW_DAYS);
        double historicalTotal = db.getTotalForRange(userId,
                DateUtils.formatDate(historyStart.getTime()), today);
        int activeDays = db.getActiveDayCount(userId,
                DateUtils.formatDate(historyStart.getTime()), today);
        double spentToday = db.getDailyTotal(userId, today);

        String key = today + "|multiplier=" + amountKey(multiplier);
        boolean unusual = activeDays >= MIN_HISTORY_DAYS
                && historicalTotal > 0
                && spentToday > (historicalTotal / HISTORY_WINDOW_DAYS) * multiplier;
        double ratio = historicalTotal > 0
                ? spentToday / (historicalTotal / HISTORY_WINDOW_DAYS) : 0d;
        String message = context.getString(R.string.smart_alert_unusual,
                String.format(Locale.getDefault(), "%.1f", ratio));
        fire(context, db, userId, AlertTypes.UNUSUAL, key, multiplier,
                unusual, message, AlertTypes.TARGET_HISTORY);
    }

    private static void evaluateCategoryIncrease(Context context, DatabaseHelper db, long userId,
                                                 int year, int month) {
        if (!AlertPreferences.isIncreaseEnabled(context, userId)) {
            return;
        }
        double thresholdPercent = AlertPreferences.getIncreasePercent(context, userId);
        if (thresholdPercent <= 0) {
            return;
        }

        Calendar now = Calendar.getInstance();
        int elapsedDays = now.get(Calendar.DAY_OF_MONTH);
        int previousMonth = month == 1 ? 12 : month - 1;
        int previousYear = month == 1 ? year - 1 : year;
        Calendar previousCalendar = Calendar.getInstance();
        previousCalendar.clear();
        previousCalendar.set(previousYear, previousMonth - 1, 1);
        int comparedDays = Math.min(elapsedDays,
                previousCalendar.getActualMaximum(Calendar.DAY_OF_MONTH));

        String currentStart = DateUtils.startOfMonth(year, month);
        String currentEnd = DateUtils.dateForPeriod(year, month);
        Calendar endExclusive = DateUtils.toCalendar(currentEnd);
        endExclusive.add(Calendar.DAY_OF_MONTH, 1);

        String previousStart = DateUtils.startOfMonth(previousYear, previousMonth);
        Calendar previousEnd = DateUtils.toCalendar(previousStart);
        previousEnd.add(Calendar.DAY_OF_MONTH, comparedDays);

        Map<String, Double> currentTotals = db.getCategoryTotalsForRange(userId, currentStart,
                DateUtils.formatDate(endExclusive.getTime()));
        Map<String, Double> previousTotals = db.getCategoryTotalsForRange(userId, previousStart,
                DateUtils.formatDate(previousEnd.getTime()));

        for (String category : CategoryUtils.CATEGORIES) {
            double previous = previousTotals.containsKey(category) ? previousTotals.get(category) : 0d;
            double current = currentTotals.containsKey(category) ? currentTotals.get(category) : 0d;
            String key = period(year, month) + "|" + category
                    + "|percent=" + amountKey(thresholdPercent);
            int increase = previous > 0 ? (int) Math.round((current - previous) * 100d / previous) : 0;
            String message = context.getString(R.string.smart_alert_category_increase,
                    category, increase, comparedDays, DateUtils.monthName(previousMonth));
            fire(context, db, userId, AlertTypes.CATEGORY_INCREASE, key, thresholdPercent,
                    previous > 0 && current >= previous * (1d + thresholdPercent / 100d),
                    message, AlertTypes.TARGET_ANALYTICS);
        }
    }

    private static void fire(Context context, DatabaseHelper db, long userId, String type,
                             String key, double threshold, boolean reached, String message,
                             String target) {
        if (reached) {
            if (db.markAlertTriggered(userId, type, key, threshold, SmartAlertNotifier.TITLE,
                    message, target)) {
                SmartAlertNotifier.notify(context, type, key, message, target);
            }
        } else {
            db.clearAlertTracking(userId, type, key, threshold);
        }
    }

    private static String period(int year, int month) {
        return year + "-" + String.format(Locale.US, "%02d", month);
    }

    private static String amountKey(double value) {
        return String.format(Locale.US, "%.2f", value);
    }
}
