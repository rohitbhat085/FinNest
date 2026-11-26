package com.example.personalexpensetracker.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.personalexpensetracker.models.AlertHistoryItem;
import com.example.personalexpensetracker.models.Challenge;
import com.example.personalexpensetracker.models.Expense;
import com.example.personalexpensetracker.models.User;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.PasswordUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Single SQLiteOpenHelper for the whole application.
 * Every expense and budget method takes a userId so records can never
 * leak between accounts.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String TAG = "DatabaseHelper";

    public static final String DATABASE_NAME = "PersonalExpenseTracker.db";
    public static final int DATABASE_VERSION = 5;

    public static final String TABLE_USERS = "users";
    public static final String TABLE_USER_AUTH_PROVIDERS = "user_auth_providers";
    public static final String TABLE_EXPENSES = "expenses";
    public static final String TABLE_BUDGETS = "budgets";
    public static final String TABLE_CHALLENGES = "no_spend_challenges";
    public static final String TABLE_BADGES = "no_spend_badges";
    public static final String TABLE_CATEGORY_BUDGETS = "category_budgets";
    public static final String TABLE_ALERT_TRACKING = "alert_tracking";
    public static final String TABLE_ALERT_HISTORY = "alert_history";

    public static final String COL_USER_ID = "user_id";
    public static final String COL_FULL_NAME = "full_name";
    public static final String COL_EMAIL = "email";
    public static final String COL_PASSWORD_HASH = "password_hash";

    public static final String COL_AUTH_ID = "auth_id";
    public static final String COL_AUTH_PROVIDER = "auth_provider";
    public static final String COL_PROVIDER_USER_ID = "provider_user_id";
    public static final String COL_AUTH_CREATED_AT = "auth_created_at";

    public static final String COL_EXPENSE_ID = "expense_id";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_CATEGORY = "category";
    public static final String COL_PAYMENT_MODE = "payment_mode";
    public static final String COL_EXPENSE_DATE = "expense_date";
    public static final String COL_EXPENSE_TIME = "expense_time";
    public static final String COL_NOTE = "note";
    public static final String COL_RECEIPT_IMAGE_PATH = "receipt_image_path";

    public static final String COL_BUDGET_ID = "budget_id";
    public static final String COL_MONTH = "month";
    public static final String COL_YEAR = "year";
    public static final String COL_BUDGET_AMOUNT = "budget_amount";

    public static final String COL_CHALLENGE_ID = "challenge_id";
    public static final String COL_CHALLENGE_NAME = "challenge_name";
    public static final String COL_START_DATE = "start_date";
    public static final String COL_END_DATE = "end_date";
    public static final String COL_DAILY_ALLOWANCE = "daily_allowance";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_STATUS = "status";
    public static final String COL_CREATED_AT = "created_at";

    public static final String COL_BADGE_ID = "badge_id";
    public static final String COL_BADGE_CODE = "badge_code";
    public static final String COL_UNLOCKED_AT = "unlocked_at";

    public static final String COL_CATEGORY_BUDGET_ID = "category_budget_id";
    public static final String COL_ALERT_ID = "alert_id";
    public static final String COL_ALERT_TYPE = "alert_type";
    public static final String COL_PERIOD_KEY = "period_key";
    public static final String COL_THRESHOLD_VALUE = "threshold_value";
    public static final String COL_TRIGGERED_AT = "triggered_at";
    public static final String COL_HISTORY_ID = "history_id";
    public static final String COL_TITLE = "title";
    public static final String COL_MESSAGE = "message";
    public static final String COL_TARGET_SCREEN = "target_screen";

    private static volatile DatabaseHelper instance;

    public static DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (DatabaseHelper.class) {
                if (instance == null) {
                    instance = new DatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_FULL_NAME + " TEXT NOT NULL, "
                + COL_EMAIL + " TEXT UNIQUE NOT NULL, "
                + COL_PASSWORD_HASH + " TEXT NOT NULL)");

        db.execSQL("CREATE TABLE " + TABLE_EXPENSES + " ("
                + COL_EXPENSE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_AMOUNT + " REAL NOT NULL, "
                + COL_CATEGORY + " TEXT NOT NULL, "
                + COL_PAYMENT_MODE + " TEXT NOT NULL, "
                + COL_EXPENSE_DATE + " TEXT NOT NULL, "
                + COL_EXPENSE_TIME + " TEXT NOT NULL, "
                + COL_NOTE + " TEXT, "
                + COL_RECEIPT_IMAGE_PATH + " TEXT, "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "))");

        db.execSQL("CREATE TABLE " + TABLE_BUDGETS + " ("
                + COL_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_MONTH + " INTEGER NOT NULL, "
                + COL_YEAR + " INTEGER NOT NULL, "
                + COL_BUDGET_AMOUNT + " REAL NOT NULL, "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "), "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_MONTH + ", " + COL_YEAR + "))");

        db.execSQL("CREATE INDEX idx_expenses_user_date ON " + TABLE_EXPENSES
                + "(" + COL_USER_ID + ", " + COL_EXPENSE_DATE + ")");
        db.execSQL("CREATE INDEX idx_budgets_user_period ON " + TABLE_BUDGETS
                + "(" + COL_USER_ID + ", " + COL_YEAR + ", " + COL_MONTH + ")");

        createChallengeTables(db);
        createAuthProviderTable(db);
        createSmartAlertTables(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Safe, additive migrations only. Existing users, expenses and budgets
        // must never be dropped or cleared.
        if (oldVersion < 2) {
            createChallengeTables(db);
        }
        if (oldVersion < 3) {
            createAuthProviderTable(db);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + TABLE_EXPENSES + " ADD COLUMN "
                    + COL_RECEIPT_IMAGE_PATH + " TEXT");
        }
        if (oldVersion < 5) {
            createSmartAlertTables(db);
        }
    }

    private void createSmartAlertTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CATEGORY_BUDGETS + " ("
                + COL_CATEGORY_BUDGET_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_CATEGORY + " TEXT NOT NULL, "
                + COL_MONTH + " INTEGER NOT NULL, "
                + COL_YEAR + " INTEGER NOT NULL, "
                + COL_BUDGET_AMOUNT + " REAL NOT NULL, "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "), "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_CATEGORY + ", "
                + COL_MONTH + ", " + COL_YEAR + "))");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_ALERT_TRACKING + " ("
                + COL_ALERT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_ALERT_TYPE + " TEXT NOT NULL, "
                + COL_PERIOD_KEY + " TEXT NOT NULL, "
                + COL_THRESHOLD_VALUE + " REAL, "
                + COL_TRIGGERED_AT + " TEXT NOT NULL, "
                + COL_STATUS + " TEXT NOT NULL DEFAULT 'triggered', "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "), "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_ALERT_TYPE + ", "
                + COL_PERIOD_KEY + "))");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_ALERT_HISTORY + " ("
                + COL_HISTORY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_ALERT_TYPE + " TEXT NOT NULL, "
                + COL_TITLE + " TEXT NOT NULL, "
                + COL_MESSAGE + " TEXT NOT NULL, "
                + COL_TARGET_SCREEN + " TEXT, "
                + COL_CREATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "))");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_category_budgets_period ON "
                + TABLE_CATEGORY_BUDGETS + "(" + COL_USER_ID + ", " + COL_YEAR + ", " + COL_MONTH + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_alert_tracking_user ON "
                + TABLE_ALERT_TRACKING + "(" + COL_USER_ID + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_alert_history_user ON "
                + TABLE_ALERT_HISTORY + "(" + COL_USER_ID + ", " + COL_CREATED_AT + ")");
    }

    private void createAuthProviderTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_USER_AUTH_PROVIDERS + " ("
                + COL_AUTH_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_AUTH_PROVIDER + " TEXT NOT NULL, "
                + COL_PROVIDER_USER_ID + " TEXT NOT NULL, "
                + COL_AUTH_CREATED_AT + " TEXT NOT NULL, "
                + "UNIQUE(" + COL_AUTH_PROVIDER + ", " + COL_PROVIDER_USER_ID + "), "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_AUTH_PROVIDER + "), "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + ") ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_auth_provider_user ON "
                + TABLE_USER_AUTH_PROVIDERS + "(" + COL_AUTH_PROVIDER + ", "
                + COL_PROVIDER_USER_ID + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_auth_user ON "
                + TABLE_USER_AUTH_PROVIDERS + "(" + COL_USER_ID + ")");
    }

    private void createChallengeTables(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CHALLENGES + " ("
                + COL_CHALLENGE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_CHALLENGE_NAME + " TEXT NOT NULL, "
                + COL_START_DATE + " TEXT NOT NULL, "
                + COL_END_DATE + " TEXT NOT NULL, "
                + COL_DAILY_ALLOWANCE + " REAL NOT NULL DEFAULT 0, "
                + COL_DESCRIPTION + " TEXT, "
                + COL_STATUS + " TEXT NOT NULL DEFAULT 'Active', "
                + COL_CREATED_AT + " TEXT NOT NULL, "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "))");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_BADGES + " ("
                + COL_BADGE_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_ID + " INTEGER NOT NULL, "
                + COL_BADGE_CODE + " TEXT NOT NULL, "
                + COL_UNLOCKED_AT + " TEXT NOT NULL, "
                + "UNIQUE(" + COL_USER_ID + ", " + COL_BADGE_CODE + "), "
                + "FOREIGN KEY (" + COL_USER_ID + ") REFERENCES "
                + TABLE_USERS + "(" + COL_USER_ID + "))");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_challenges_user_status ON "
                + TABLE_CHALLENGES + "(" + COL_USER_ID + ", " + COL_STATUS + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_badges_user ON "
                + TABLE_BADGES + "(" + COL_USER_ID + ")");
    }

    // ---------------------------------------------------------------------
    // Users
    // ---------------------------------------------------------------------

    public long createUser(String fullName, String email, String passwordHash) {
        ContentValues values = new ContentValues();
        values.put(COL_FULL_NAME, fullName);
        values.put(COL_EMAIL, PasswordUtils.normalizeEmail(email));
        values.put(COL_PASSWORD_HASH, passwordHash);
        try {
            return getWritableDatabase().insertOrThrow(TABLE_USERS, null, values);
        } catch (SQLiteException e) {
            Log.e(TAG, "createUser failed", e);
            return -1;
        }
    }

    public boolean isEmailRegistered(String email) {
        String sql = "SELECT 1 FROM " + TABLE_USERS + " WHERE " + COL_EMAIL + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{PasswordUtils.normalizeEmail(email)})) {
            return cursor.moveToFirst();
        } catch (SQLiteException e) {
            Log.e(TAG, "isEmailRegistered failed", e);
            return false;
        }
    }

    public User getUserByEmail(String email) {
        String sql = "SELECT " + COL_USER_ID + ", " + COL_FULL_NAME + ", "
                + COL_EMAIL + ", " + COL_PASSWORD_HASH
                + " FROM " + TABLE_USERS + " WHERE " + COL_EMAIL + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{PasswordUtils.normalizeEmail(email)})) {
            if (cursor.moveToFirst()) {
                return readUser(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUserByEmail failed", e);
        }
        return null;
    }

    public User getUserById(long userId) {
        String sql = "SELECT " + COL_USER_ID + ", " + COL_FULL_NAME + ", "
                + COL_EMAIL + ", " + COL_PASSWORD_HASH
                + " FROM " + TABLE_USERS + " WHERE " + COL_USER_ID + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return readUser(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUserById failed", e);
        }
        return null;
    }

    public User getUserByProvider(String provider, String providerUserId) {
        String sql = "SELECT u." + COL_USER_ID + ", u." + COL_FULL_NAME + ", u."
                + COL_EMAIL + ", u." + COL_PASSWORD_HASH
                + " FROM " + TABLE_USERS + " u"
                + " INNER JOIN " + TABLE_USER_AUTH_PROVIDERS + " a"
                + " ON a." + COL_USER_ID + " = u." + COL_USER_ID
                + " WHERE a." + COL_AUTH_PROVIDER + " = ?"
                + " AND a." + COL_PROVIDER_USER_ID + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{provider, providerUserId})) {
            if (cursor.moveToFirst()) {
                return readUser(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUserByProvider failed", e);
        }
        return null;
    }

    public boolean addAuthProvider(long userId, String provider, String providerUserId) {
        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, userId);
        values.put(COL_AUTH_PROVIDER, provider);
        values.put(COL_PROVIDER_USER_ID, providerUserId);
        values.put(COL_AUTH_CREATED_AT, DateUtils.today() + " " + DateUtils.currentTime());
        try {
            return getWritableDatabase().insertOrThrow(
                    TABLE_USER_AUTH_PROVIDERS, null, values) > 0;
        } catch (SQLiteException e) {
            Log.e(TAG, "addAuthProvider failed", e);
            return false;
        }
    }

    public long createSocialUser(String fullName, String email, String provider,
                                 String providerUserId) {
        String normalizedEmail = PasswordUtils.normalizeEmail(email);
        if (normalizedEmail.isEmpty() || provider == null || provider.isEmpty()
                || providerUserId == null || providerUserId.isEmpty()) {
            return -1;
        }

        String name = fullName == null ? "" : fullName.trim();
        if (name.isEmpty()) {
            int at = normalizedEmail.indexOf('@');
            name = at > 0 ? normalizedEmail.substring(0, at) : normalizedEmail;
        }

        // Social-only accounts receive an unguessable local password hash.
        // They cannot use the email/password form until a password-reset flow
        // explicitly sets one.
        String unusablePasswordHash = PasswordUtils.hashPassword(
                java.util.UUID.randomUUID().toString() + java.util.UUID.randomUUID());

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues userValues = new ContentValues();
            userValues.put(COL_FULL_NAME, name);
            userValues.put(COL_EMAIL, normalizedEmail);
            userValues.put(COL_PASSWORD_HASH, unusablePasswordHash);
            long userId = db.insertOrThrow(TABLE_USERS, null, userValues);

            ContentValues providerValues = new ContentValues();
            providerValues.put(COL_USER_ID, userId);
            providerValues.put(COL_AUTH_PROVIDER, provider);
            providerValues.put(COL_PROVIDER_USER_ID, providerUserId);
            providerValues.put(COL_AUTH_CREATED_AT,
                    DateUtils.today() + " " + DateUtils.currentTime());
            db.insertOrThrow(TABLE_USER_AUTH_PROVIDERS, null, providerValues);

            db.setTransactionSuccessful();
            return userId;
        } catch (SQLiteException e) {
            Log.e(TAG, "createSocialUser failed", e);
            return -1;
        } finally {
            db.endTransaction();
        }
    }

    private User readUser(Cursor cursor) {
        User user = new User();
        user.setUserId(cursor.getLong(0));
        user.setFullName(cursor.getString(1));
        user.setEmail(cursor.getString(2));
        user.setPasswordHash(cursor.getString(3));
        return user;
    }

    // ---------------------------------------------------------------------
    // Expenses
    // ---------------------------------------------------------------------

    public long addExpense(long userId, double amount, String category, String paymentMode,
                           String expenseDate, String expenseTime, String note) {
        return addExpense(userId, amount, category, paymentMode,
                expenseDate, expenseTime, note, null);
    }

    public long addExpense(long userId, double amount, String category, String paymentMode,
                           String expenseDate, String expenseTime, String note,
                           String receiptImagePath) {
        ContentValues values = expenseValues(userId, amount, category, paymentMode,
                expenseDate, expenseTime, note, receiptImagePath);
        try {
            return getWritableDatabase().insert(TABLE_EXPENSES, null, values);
        } catch (SQLiteException e) {
            Log.e(TAG, "addExpense failed", e);
            return -1;
        }
    }

    public int updateExpense(long expenseId, long userId, double amount, String category,
                             String paymentMode, String expenseDate, String expenseTime, String note) {
        return updateExpense(expenseId, userId, amount, category, paymentMode,
                expenseDate, expenseTime, note, null);
    }

    public int updateExpense(long expenseId, long userId, double amount, String category,
                             String paymentMode, String expenseDate, String expenseTime, String note,
                             String receiptImagePath) {
        ContentValues values = expenseValues(userId, amount, category, paymentMode,
                expenseDate, expenseTime, note, receiptImagePath);
        values.remove(COL_USER_ID);
        try {
            return getWritableDatabase().update(
                    TABLE_EXPENSES,
                    values,
                    COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{String.valueOf(expenseId), String.valueOf(userId)});
        } catch (SQLiteException e) {
            Log.e(TAG, "updateExpense failed", e);
            return 0;
        }
    }

    public int updateReceiptPath(long expenseId, long userId, String receiptImagePath) {
        ContentValues values = new ContentValues();
        values.put(COL_RECEIPT_IMAGE_PATH, receiptImagePath);
        try {
            return getWritableDatabase().update(
                    TABLE_EXPENSES,
                    values,
                    COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{String.valueOf(expenseId), String.valueOf(userId)});
        } catch (SQLiteException e) {
            Log.e(TAG, "updateReceiptPath failed", e);
            return 0;
        }
    }

    public int deleteExpense(long expenseId, long userId) {
        try {
            return getWritableDatabase().delete(
                    TABLE_EXPENSES,
                    COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{String.valueOf(expenseId), String.valueOf(userId)});
        } catch (SQLiteException e) {
            Log.e(TAG, "deleteExpense failed", e);
            return 0;
        }
    }

    public Expense getExpense(long expenseId, long userId) {
        String sql = "SELECT * FROM " + TABLE_EXPENSES
                + " WHERE " + COL_EXPENSE_ID + " = ? AND " + COL_USER_ID + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(expenseId), String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return readExpense(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getExpense failed", e);
        }
        return null;
    }

    public List<Expense> getAllExpenses(long userId) {
        String sql = "SELECT * FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " ORDER BY " + COL_EXPENSE_DATE + " DESC, "
                + COL_EXPENSE_TIME + " DESC, " + COL_EXPENSE_ID + " DESC";
        return queryExpenses(sql, new String[]{String.valueOf(userId)});
    }

    public List<Expense> getTodayExpenses(long userId, String today) {
        String sql = "SELECT * FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_EXPENSE_DATE + " = ?"
                + " ORDER BY " + COL_EXPENSE_TIME + " DESC, " + COL_EXPENSE_ID + " DESC";
        return queryExpenses(sql, new String[]{String.valueOf(userId), today});
    }

    public List<Expense> getMonthExpenses(long userId, int year, int month) {
        String sql = "SELECT * FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?"
                + " ORDER BY " + COL_EXPENSE_DATE + " DESC, "
                + COL_EXPENSE_TIME + " DESC, " + COL_EXPENSE_ID + " DESC";
        return queryExpenses(sql, new String[]{
                String.valueOf(userId),
                DateUtils.startOfMonth(year, month),
                DateUtils.startOfNextMonth(year, month)
        });
    }

    public List<Expense> getFilteredExpenses(long userId, String startDate,
                                             String endDateExclusive, String category,
                                             String paymentMode, String searchQuery) {
        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode, searchQuery);
        String sql = "SELECT * FROM " + TABLE_EXPENSES + filter.where
                + " ORDER BY " + COL_EXPENSE_DATE + " DESC, "
                + COL_EXPENSE_TIME + " DESC, " + COL_EXPENSE_ID + " DESC";
        return queryExpenses(sql, filter.argsArray());
    }
    /**
     * SUM() example used by every monthly total in the application.
     */
    public double getMonthlyTotal(long userId, int year, int month) {
        String sql = "SELECT COALESCE(SUM(" + COL_AMOUNT + "), 0) FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId),
                DateUtils.startOfMonth(year, month),
                DateUtils.startOfNextMonth(year, month)
        })) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getMonthlyTotal failed", e);
        }
        return 0;
    }

    /**
     * GROUP BY example for the five category cards.
     * All categories are returned, including zero-value ones.
     */
    public Map<String, Double> getCategoryTotals(long userId, int year, int month) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (String category : CategoryUtils.CATEGORIES) {
            totals.put(category, 0.0);
        }

        String sql = "SELECT " + COL_CATEGORY + ", SUM(" + COL_AMOUNT + ")"
                + " FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?"
                + " GROUP BY " + COL_CATEGORY;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId),
                DateUtils.startOfMonth(year, month),
                DateUtils.startOfNextMonth(year, month)
        })) {
            while (cursor.moveToNext()) {
                String category = CategoryUtils.normalize(cursor.getString(0));
                double existing = totals.containsKey(category) ? totals.get(category) : 0;
                totals.put(category, existing + cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getCategoryTotals failed", e);
        }
        return totals;
    }

    // ---------------------------------------------------------------------
    // Budgets
    // ---------------------------------------------------------------------

    public double getBudget(long userId, int year, int month) {
        String sql = "SELECT " + COL_BUDGET_AMOUNT + " FROM " + TABLE_BUDGETS
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_MONTH + " = ? AND " + COL_YEAR + " = ?"
                + " LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId),
                String.valueOf(month),
                String.valueOf(year)
        })) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getBudget failed", e);
        }
        return 0;
    }

    public boolean hasMonthlyBudget(long userId, int year, int month) {
        String sql = "SELECT 1 FROM " + TABLE_BUDGETS
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_MONTH + " = ? AND " + COL_YEAR + " = ?"
                + " AND " + COL_BUDGET_AMOUNT + " > 0 LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId),
                String.valueOf(month),
                String.valueOf(year)
        })) {
            return cursor.moveToFirst();
        } catch (SQLiteException e) {
            Log.e(TAG, "hasMonthlyBudget failed", e);
            return false;
        }
    }

    /**
     * Budgets are unique per user/month/year, so this performs an update
     * or insert inside one transaction.
     */
    public boolean setBudget(long userId, int year, int month, double amount) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(COL_BUDGET_AMOUNT, amount);

            int updated = db.update(
                    TABLE_BUDGETS,
                    values,
                    COL_USER_ID + " = ? AND " + COL_MONTH + " = ? AND " + COL_YEAR + " = ?",
                    new String[]{String.valueOf(userId), String.valueOf(month), String.valueOf(year)});

            if (updated == 0) {
                ContentValues insertValues = new ContentValues();
                insertValues.put(COL_USER_ID, userId);
                insertValues.put(COL_MONTH, month);
                insertValues.put(COL_YEAR, year);
                insertValues.put(COL_BUDGET_AMOUNT, amount);
                long result = db.insertOrThrow(TABLE_BUDGETS, null, insertValues);
                if (result == -1) {
                    return false;
                }
            }

            db.setTransactionSuccessful();
            return true;
        } catch (SQLiteException e) {
            Log.e(TAG, "setBudget failed", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    // ---------------------------------------------------------------------
    // Smart Spending Alerts - category budgets, alert tracking and history.
    // Every query is scoped to one user with bound parameters.
    // ---------------------------------------------------------------------

    public double getCategoryBudget(long userId, String category, int year, int month) {
        String sql = "SELECT " + COL_BUDGET_AMOUNT + " FROM " + TABLE_CATEGORY_BUDGETS
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ?"
                + " AND " + COL_MONTH + " = ? AND " + COL_YEAR + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), CategoryUtils.normalize(category),
                String.valueOf(month), String.valueOf(year)
        })) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getCategoryBudget failed", e);
        }
        return 0;
    }

    public Map<String, Double> getCategoryBudgets(long userId, int year, int month) {
        Map<String, Double> budgets = new LinkedHashMap<>();
        String sql = "SELECT " + COL_CATEGORY + ", " + COL_BUDGET_AMOUNT + " FROM "
                + TABLE_CATEGORY_BUDGETS
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_YEAR + " = ? AND " + COL_MONTH + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), String.valueOf(year), String.valueOf(month)
        })) {
            while (cursor.moveToNext()) {
                budgets.put(CategoryUtils.normalize(cursor.getString(0)), cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getCategoryBudgets failed", e);
        }
        return budgets;
    }

    public boolean setCategoryBudget(long userId, String category, int year, int month,
                                     double amount) {
        String normalized = CategoryUtils.normalize(category);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            if (amount <= 0) {
                db.delete(TABLE_CATEGORY_BUDGETS,
                        COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ? AND "
                                + COL_MONTH + " = ? AND " + COL_YEAR + " = ?",
                        new String[]{String.valueOf(userId), normalized,
                                String.valueOf(month), String.valueOf(year)});
                db.setTransactionSuccessful();
                return true;
            }

            ContentValues values = new ContentValues();
            values.put(COL_BUDGET_AMOUNT, amount);
            int updated = db.update(TABLE_CATEGORY_BUDGETS, values,
                    COL_USER_ID + " = ? AND " + COL_CATEGORY + " = ? AND "
                            + COL_MONTH + " = ? AND " + COL_YEAR + " = ?",
                    new String[]{String.valueOf(userId), normalized,
                            String.valueOf(month), String.valueOf(year)});
            if (updated == 0) {
                ContentValues insert = new ContentValues();
                insert.put(COL_USER_ID, userId);
                insert.put(COL_CATEGORY, normalized);
                insert.put(COL_MONTH, month);
                insert.put(COL_YEAR, year);
                insert.put(COL_BUDGET_AMOUNT, amount);
                if (db.insertWithOnConflict(TABLE_CATEGORY_BUDGETS, null, insert,
                        SQLiteDatabase.CONFLICT_REPLACE) == -1) {
                    return false;
                }
            }
            db.setTransactionSuccessful();
            return true;
        } catch (SQLiteException e) {
            Log.e(TAG, "setCategoryBudget failed", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Generic SUM() over an inclusive/exclusive date window. Used by daily,
     * unusual-spending and comparable-period alerts.
     */
    public double getTotalForRange(long userId, String startInclusive, String endExclusive) {
        String sql = "SELECT COALESCE(SUM(" + COL_AMOUNT + "), 0) FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), startInclusive, endExclusive
        })) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getTotalForRange failed", e);
        }
        return 0;
    }

    public Map<String, Double> getCategoryTotalsForRange(long userId, String startInclusive,
                                                        String endExclusive) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (String category : CategoryUtils.CATEGORIES) {
            totals.put(category, 0.0);
        }
        String sql = "SELECT " + COL_CATEGORY + ", SUM(" + COL_AMOUNT + ") FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?"
                + " GROUP BY " + COL_CATEGORY;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), startInclusive, endExclusive
        })) {
            while (cursor.moveToNext()) {
                String category = CategoryUtils.normalize(cursor.getString(0));
                double existing = totals.containsKey(category) ? totals.get(category) : 0;
                totals.put(category, existing + cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getCategoryTotalsForRange failed", e);
        }
        return totals;
    }

    public double getDailyTotal(long userId, String date) {
        Calendar calendar = DateUtils.toCalendar(date);
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        return getTotalForRange(userId, date, DateUtils.formatDate(calendar.getTime()));
    }

    /**
     * Number of distinct days with at least one expense in a date window.
     * Used to decide whether there is enough history for unusual-spending alerts.
     */
    public int getActiveDayCount(long userId, String startInclusive, String endExclusive) {
        String sql = "SELECT COUNT(DISTINCT " + COL_EXPENSE_DATE + ") FROM " + TABLE_EXPENSES
                + " WHERE " + COL_USER_ID + " = ?"
                + " AND " + COL_EXPENSE_DATE + " >= ?"
                + " AND " + COL_EXPENSE_DATE + " < ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), startInclusive, endExclusive
        })) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getActiveDayCount failed", e);
        }
        return 0;
    }

    public boolean hasAlertBeenTriggered(long userId, String alertType, String periodKey) {
        String sql = "SELECT 1 FROM " + TABLE_ALERT_TRACKING
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_ALERT_TYPE + " = ?"
                + " AND " + COL_PERIOD_KEY + " = ? LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), alertType, periodKey
        })) {
            return cursor.moveToFirst();
        } catch (SQLiteException e) {
            Log.e(TAG, "hasAlertBeenTriggered failed", e);
            return false;
        }
    }

    /**
     * Records a trigger and its visible history atomically. Returns true only
     * when this exact alert had not been recorded before.
     */
    public boolean markAlertTriggered(long userId, String alertType, String periodKey,
                                      double threshold, String title, String message,
                                      String targetScreen) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues tracking = new ContentValues();
            tracking.put(COL_USER_ID, userId);
            tracking.put(COL_ALERT_TYPE, alertType);
            tracking.put(COL_PERIOD_KEY, periodKey);
            tracking.put(COL_THRESHOLD_VALUE, threshold);
            tracking.put(COL_TRIGGERED_AT, DateUtils.today() + " " + DateUtils.currentTime());
            tracking.put(COL_STATUS, "triggered");
            long rowId = db.insertWithOnConflict(TABLE_ALERT_TRACKING, null, tracking,
                    SQLiteDatabase.CONFLICT_IGNORE);
            if (rowId == -1) {
                db.setTransactionSuccessful();
                return false;
            }

            ContentValues history = new ContentValues();
            history.put(COL_USER_ID, userId);
            history.put(COL_ALERT_TYPE, alertType);
            history.put(COL_TITLE, title);
            history.put(COL_MESSAGE, message);
            history.put(COL_TARGET_SCREEN, targetScreen);
            history.put(COL_CREATED_AT, DateUtils.today() + " " + DateUtils.currentTime());
            db.insert(TABLE_ALERT_HISTORY, null, history);
            db.setTransactionSuccessful();
            return true;
        } catch (SQLiteException e) {
            Log.e(TAG, "markAlertTriggered failed", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Re-arms a threshold when the underlying spending state genuinely drops
     * below it (for example after an expense edit or deletion).
     */
    public void clearAlertTracking(long userId, String alertType, String periodKey,
                                   double threshold) {
        try {
            getWritableDatabase().delete(TABLE_ALERT_TRACKING,
                    COL_USER_ID + " = ? AND " + COL_ALERT_TYPE + " = ?"
                            + " AND " + COL_PERIOD_KEY + " = ?"
                            + " AND " + COL_THRESHOLD_VALUE + " = ?",
                    new String[]{String.valueOf(userId), alertType, periodKey,
                            String.valueOf(threshold)});
        } catch (SQLiteException e) {
            Log.e(TAG, "clearAlertTracking failed", e);
        }
    }

    public List<AlertHistoryItem> getRecentAlerts(long userId, int limit) {
        List<AlertHistoryItem> items = new ArrayList<>();
        String sql = "SELECT " + COL_HISTORY_ID + ", " + COL_ALERT_TYPE + ", " + COL_TITLE
                + ", " + COL_MESSAGE + ", " + COL_TARGET_SCREEN + ", " + COL_CREATED_AT
                + " FROM " + TABLE_ALERT_HISTORY
                + " WHERE " + COL_USER_ID + " = ?"
                + " ORDER BY " + COL_HISTORY_ID + " DESC LIMIT ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), String.valueOf(limit)
        })) {
            while (cursor.moveToNext()) {
                items.add(new AlertHistoryItem(
                        cursor.getLong(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getString(4),
                        cursor.getString(5)));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getRecentAlerts failed", e);
        }
        return items;
    }

    public String getLastAlertTime(long userId) {
        String sql = "SELECT MAX(" + COL_CREATED_AT + ") FROM " + TABLE_ALERT_HISTORY
                + " WHERE " + COL_USER_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql,
                new String[]{String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getLastAlertTime failed", e);
        }
        return null;
    }

    // ---------------------------------------------------------------------
    // Analytics - all queries are scoped to one user with bound parameters
    // ---------------------------------------------------------------------

    public double getFilteredExpenseTotal(long userId, String startDate, String endDateExclusive,
                                          String category, String paymentMode) {
        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode);
        String sql = "SELECT COALESCE(SUM(" + COL_AMOUNT + "), 0) FROM "
                + TABLE_EXPENSES + filter.where;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, filter.argsArray())) {
            if (cursor.moveToFirst()) {
                return cursor.getDouble(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getFilteredExpenseTotal failed", e);
        }
        return 0;
    }

    public int getFilteredExpenseCount(long userId, String startDate, String endDateExclusive,
                                       String category, String paymentMode) {
        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode);
        String sql = "SELECT COUNT(*) FROM " + TABLE_EXPENSES + filter.where;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, filter.argsArray())) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getFilteredExpenseCount failed", e);
        }
        return 0;
    }

    /**
     * Returns a map of yyyy-MM-dd to the total spent on that date.
     * Dates with no expenses are absent from the map.
     */
    public Map<String, Double> getFilteredDailyTotals(long userId, String startDate,
                                                      String endDateExclusive, String category,
                                                      String paymentMode) {
        Map<String, Double> totals = new LinkedHashMap<>();
        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode);
        String sql = "SELECT " + COL_EXPENSE_DATE + ", SUM(" + COL_AMOUNT + ") FROM "
                + TABLE_EXPENSES + filter.where
                + " GROUP BY " + COL_EXPENSE_DATE
                + " ORDER BY " + COL_EXPENSE_DATE;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, filter.argsArray())) {
            while (cursor.moveToNext()) {
                totals.put(cursor.getString(0), cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getFilteredDailyTotals failed", e);
        }
        return totals;
    }

    /**
     * Returns a map of yyyy-MM to the total spent in that month.
     */
    public Map<String, Double> getFilteredMonthlyTotals(long userId, String startDate,
                                                        String endDateExclusive, String category,
                                                        String paymentMode) {
        Map<String, Double> totals = new LinkedHashMap<>();
        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode);
        String monthExpression = "substr(" + COL_EXPENSE_DATE + ", 1, 7)";
        String sql = "SELECT " + monthExpression + ", SUM(" + COL_AMOUNT + ") FROM "
                + TABLE_EXPENSES + filter.where
                + " GROUP BY " + monthExpression
                + " ORDER BY " + monthExpression;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, filter.argsArray())) {
            while (cursor.moveToNext()) {
                totals.put(cursor.getString(0), cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getFilteredMonthlyTotals failed", e);
        }
        return totals;
    }

    public Map<String, Double> getFilteredCategoryTotals(long userId, String startDate,
                                                         String endDateExclusive, String category,
                                                         String paymentMode) {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (String known : CategoryUtils.CATEGORIES) {
            totals.put(known, 0.0);
        }

        FilterQuery filter = expenseFilter(userId, startDate, endDateExclusive,
                category, paymentMode);
        String sql = "SELECT " + COL_CATEGORY + ", SUM(" + COL_AMOUNT + ") FROM "
                + TABLE_EXPENSES + filter.where
                + " GROUP BY " + COL_CATEGORY;
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, filter.argsArray())) {
            while (cursor.moveToNext()) {
                String known = CategoryUtils.normalize(cursor.getString(0));
                double existing = totals.containsKey(known) ? totals.get(known) : 0;
                totals.put(known, existing + cursor.getDouble(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getFilteredCategoryTotals failed", e);
        }
        return totals;
    }

    // ---------------------------------------------------------------------
    // No-Spend Challenge
    // ---------------------------------------------------------------------

    public long createChallenge(long userId, String name, String startDate, String endDate,
                                double dailyAllowance, String description) {
        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, userId);
        values.put(COL_CHALLENGE_NAME, name);
        values.put(COL_START_DATE, startDate);
        values.put(COL_END_DATE, endDate);
        values.put(COL_DAILY_ALLOWANCE, dailyAllowance);
        values.put(COL_DESCRIPTION, description == null ? "" : description);
        values.put(COL_STATUS, Challenge.STATUS_ACTIVE);
        values.put(COL_CREATED_AT, DateUtils.today() + " " + DateUtils.currentTime());
        try {
            return getWritableDatabase().insertOrThrow(TABLE_CHALLENGES, null, values);
        } catch (SQLiteException e) {
            Log.e(TAG, "createChallenge failed", e);
            return -1;
        }
    }

    public List<Challenge> getChallenges(long userId) {
        List<Challenge> challenges = new ArrayList<>();
        String sql = "SELECT * FROM " + TABLE_CHALLENGES
                + " WHERE " + COL_USER_ID + " = ?"
                + " ORDER BY CASE " + COL_STATUS
                + " WHEN 'Active' THEN 0 WHEN 'Completed' THEN 1 ELSE 2 END,"
                + " " + COL_START_DATE + " DESC, " + COL_CHALLENGE_ID + " DESC";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                challenges.add(readChallenge(cursor));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getChallenges failed", e);
        }
        return challenges;
    }

    public Challenge getLatestActiveChallenge(long userId) {
        String sql = "SELECT * FROM " + TABLE_CHALLENGES
                + " WHERE " + COL_USER_ID + " = ? AND " + COL_STATUS + " = ?"
                + " ORDER BY " + COL_START_DATE + " DESC, " + COL_CHALLENGE_ID + " DESC"
                + " LIMIT 1";
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, new String[]{
                String.valueOf(userId), Challenge.STATUS_ACTIVE})) {
            if (cursor.moveToFirst()) {
                return readChallenge(cursor);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getLatestActiveChallenge failed", e);
        }
        return null;
    }

    public int cancelChallenge(long challengeId, long userId) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, Challenge.STATUS_CANCELLED);
        try {
            return getWritableDatabase().update(
                    TABLE_CHALLENGES,
                    values,
                    COL_CHALLENGE_ID + " = ? AND " + COL_USER_ID + " = ?",
                    new String[]{String.valueOf(challengeId), String.valueOf(userId)});
        } catch (SQLiteException e) {
            Log.e(TAG, "cancelChallenge failed", e);
            return 0;
        }
    }

    public int markPastChallengesCompleted(long userId, String today) {
        ContentValues values = new ContentValues();
        values.put(COL_STATUS, Challenge.STATUS_COMPLETED);
        try {
            return getWritableDatabase().update(
                    TABLE_CHALLENGES,
                    values,
                    COL_USER_ID + " = ? AND " + COL_STATUS + " = ? AND " + COL_END_DATE + " < ?",
                    new String[]{String.valueOf(userId), Challenge.STATUS_ACTIVE, today});
        } catch (SQLiteException e) {
            Log.e(TAG, "markPastChallengesCompleted failed", e);
            return 0;
        }
    }

    public Set<String> getUnlockedBadgeCodes(long userId) {
        Set<String> codes = new HashSet<>();
        String sql = "SELECT " + COL_BADGE_CODE + " FROM " + TABLE_BADGES
                + " WHERE " + COL_USER_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                codes.add(cursor.getString(0));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUnlockedBadgeCodes failed", e);
        }
        return codes;
    }

    public Map<String, String> getUnlockedBadges(long userId) {
        Map<String, String> badges = new LinkedHashMap<>();
        String sql = "SELECT " + COL_BADGE_CODE + ", " + COL_UNLOCKED_AT + " FROM "
                + TABLE_BADGES + " WHERE " + COL_USER_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            while (cursor.moveToNext()) {
                badges.put(cursor.getString(0), cursor.getString(1));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUnlockedBadges failed", e);
        }
        return badges;
    }

    public boolean unlockBadge(long userId, String badgeCode) {
        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, userId);
        values.put(COL_BADGE_CODE, badgeCode);
        values.put(COL_UNLOCKED_AT, DateUtils.today() + " " + DateUtils.currentTime());
        try {
            long result = getWritableDatabase().insertWithOnConflict(
                    TABLE_BADGES, null, values, SQLiteDatabase.CONFLICT_IGNORE);
            return result != -1L;
        } catch (SQLiteException e) {
            Log.e(TAG, "unlockBadge failed", e);
            return false;
        }
    }

    public int getUnlockedBadgeCount(long userId) {
        String sql = "SELECT COUNT(*) FROM " + TABLE_BADGES + " WHERE " + COL_USER_ID + " = ?";
        try (Cursor cursor = getReadableDatabase().rawQuery(
                sql, new String[]{String.valueOf(userId)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "getUnlockedBadgeCount failed", e);
        }
        return 0;
    }

    private Challenge readChallenge(Cursor cursor) {
        Challenge challenge = new Challenge();
        challenge.setChallengeId(cursor.getLong(
                cursor.getColumnIndexOrThrow(COL_CHALLENGE_ID)));
        challenge.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)));
        challenge.setChallengeName(cursor.getString(
                cursor.getColumnIndexOrThrow(COL_CHALLENGE_NAME)));
        challenge.setStartDate(cursor.getString(cursor.getColumnIndexOrThrow(COL_START_DATE)));
        challenge.setEndDate(cursor.getString(cursor.getColumnIndexOrThrow(COL_END_DATE)));
        challenge.setDailyAllowance(cursor.getDouble(
                cursor.getColumnIndexOrThrow(COL_DAILY_ALLOWANCE)));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION));
        challenge.setDescription(description == null ? "" : description);
        challenge.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(COL_STATUS)));
        challenge.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
        return challenge;
    }

    // ---------------------------------------------------------------------
    // Helpers - every query uses bound parameters, never string concatenation
    // ---------------------------------------------------------------------

    private FilterQuery expenseFilter(long userId, String startDate, String endDateExclusive,
                                      String category, String paymentMode) {
        return expenseFilter(userId, startDate, endDateExclusive, category, paymentMode, null);
    }

    private FilterQuery expenseFilter(long userId, String startDate, String endDateExclusive,
                                      String category, String paymentMode, String searchQuery) {
        FilterQuery filter = new FilterQuery();
        filter.where = " WHERE " + COL_USER_ID + " = ?";
        filter.args.add(String.valueOf(userId));
        if (startDate != null && endDateExclusive != null) {
            filter.where += " AND " + COL_EXPENSE_DATE + " >= ?"
                    + " AND " + COL_EXPENSE_DATE + " < ?";
            filter.args.add(startDate);
            filter.args.add(endDateExclusive);
        }
        if (category != null && !category.isEmpty()) {
            filter.where += " AND " + COL_CATEGORY + " = ?";
            filter.args.add(category);
        }
        if (paymentMode != null && !paymentMode.isEmpty()) {
            filter.where += " AND " + COL_PAYMENT_MODE + " = ?";
            filter.args.add(paymentMode);
        }
        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String pattern = "%" + escapeLike(searchQuery.trim()) + "%";
            filter.where += " AND (" + COL_NOTE + " LIKE ? ESCAPE '\\'"
                    + " OR " + COL_CATEGORY + " LIKE ? ESCAPE '\\'"
                    + " OR CAST(" + COL_AMOUNT + " AS TEXT) LIKE ? ESCAPE '\\')";
            filter.args.add(pattern);
            filter.args.add(pattern);
            filter.args.add(pattern);
        }
        return filter;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static final class FilterQuery {
        String where;
        final List<String> args = new ArrayList<>();

        String[] argsArray() {
            return args.toArray(new String[0]);
        }
    }

    private ContentValues expenseValues(long userId, double amount, String category,
                                        String paymentMode, String expenseDate,
                                        String expenseTime, String note, String receiptImagePath) {
        ContentValues values = new ContentValues();
        values.put(COL_USER_ID, userId);
        values.put(COL_AMOUNT, amount);
        values.put(COL_CATEGORY, category);
        values.put(COL_PAYMENT_MODE, paymentMode);
        values.put(COL_EXPENSE_DATE, expenseDate);
        values.put(COL_EXPENSE_TIME, expenseTime);
        values.put(COL_NOTE, note == null ? "" : note);
        values.put(COL_RECEIPT_IMAGE_PATH, receiptImagePath);
        return values;
    }

    private List<Expense> queryExpenses(String sql, String[] args) {
        List<Expense> expenses = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                expenses.add(readExpense(cursor));
            }
        } catch (SQLiteException e) {
            Log.e(TAG, "queryExpenses failed", e);
        }
        return expenses;
    }

    private Expense readExpense(Cursor cursor) {
        Expense expense = new Expense();
        expense.setExpenseId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_EXPENSE_ID)));
        expense.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)));
        expense.setAmount(cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT)));
        expense.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY)));
        expense.setPaymentMode(cursor.getString(cursor.getColumnIndexOrThrow(COL_PAYMENT_MODE)));
        expense.setExpenseDate(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_DATE)));
        expense.setExpenseTime(cursor.getString(cursor.getColumnIndexOrThrow(COL_EXPENSE_TIME)));
        String note = cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE));
        expense.setNote(note == null ? "" : note);
        int receiptIndex = cursor.getColumnIndex(COL_RECEIPT_IMAGE_PATH);
        if (receiptIndex >= 0) {
            expense.setReceiptImagePath(cursor.getString(receiptIndex));
        }
        return expense;
    }
}
