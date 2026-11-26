package com.example.personalexpensetracker.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.alerts.SmartAlertNotifier;
import com.example.personalexpensetracker.alerts.SmartAlertScheduler;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.fragments.AddExpenseFragment;
import com.example.personalexpensetracker.fragments.ExpenseListFragment;
import com.example.personalexpensetracker.fragments.MonthlySummaryFragment;
import com.example.personalexpensetracker.utils.AuthConfig;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.MandatoryBudgetDialog;
import com.example.personalexpensetracker.utils.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FinNestMonthlySummary";
    private static final String STATE_LOGIN_PROMPT_SHOWN = "login_prompt_shown";
    private static final String STATE_PENDING_ADD = "pending_add_after_budget";
    private static final String STATE_PENDING_EDIT = "pending_edit_expense_id";
    private static final String STATE_SELECTED_TAB = "selected_tab";

    private BottomNavigationView bottomNavigation;
    private View navDivider;
    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private long pendingEditExpenseId = -1L;
    private boolean pendingAddAfterBudget = false;
    private boolean restoreTabOnBudgetCancel = false;
    private boolean loginBudgetPromptShown = false;
    private boolean selectingAddTabProgrammatically = false;
    private int lastSelectedTabId = R.id.nav_summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "MainActivity.onCreate restored=" + (savedInstanceState != null));

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            Log.w(TAG, "MainActivity.onCreate not logged in; redirecting to LoginActivity");
            openLoginScreen();
            return;
        }
        databaseHelper = DatabaseHelper.getInstance(this);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        bottomNavigation = findViewById(R.id.bottomNavigation);
        navDivider = findViewById(R.id.navDivider);
        applyMainWindowInsets(findViewById(R.id.mainRoot));

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_add) {
                if (selectingAddTabProgrammatically) {
                    return true;
                }
                requestAddExpense(true);
            } else if (itemId == R.id.nav_history) {
                lastSelectedTabId = itemId;
                showFragment(new ExpenseListFragment());
            } else if (itemId == R.id.nav_analytics) {
                startActivity(new Intent(this, AnalyticsActivity.class));
                return false;
            } else if (itemId == R.id.nav_challenge) {
                startActivity(new Intent(this, NoSpendChallengeActivity.class));
                return false;
            } else {
                lastSelectedTabId = itemId;
                Log.d(TAG, "MainActivity.showing MonthlySummaryFragment");
                showFragment(new MonthlySummaryFragment());
            }
            return true;
        });

        if (savedInstanceState != null) {
            loginBudgetPromptShown = savedInstanceState.getBoolean(STATE_LOGIN_PROMPT_SHOWN, false);
            pendingAddAfterBudget = savedInstanceState.getBoolean(STATE_PENDING_ADD, false);
            pendingEditExpenseId = savedInstanceState.getLong(STATE_PENDING_EDIT, -1L);
            bottomNavigation.getMenu()
                    .findItem(savedInstanceState.getInt(STATE_SELECTED_TAB, R.id.nav_summary))
                    .setChecked(true);
        }

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(R.id.nav_summary);
            maybeShowLoginBudgetPrompt();
        }
        SmartAlertScheduler.schedule(this);
        handleSmartAlertIntent(getIntent());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                Log.d(TAG, "MainActivity.back selected="
                        + bottomNavigation.getSelectedItemId());
                if (bottomNavigation.getSelectedItemId() != R.id.nav_summary) {
                    bottomNavigation.setSelectedItemId(R.id.nav_summary);
                } else {
                    Log.w(TAG, "MainActivity.back exiting from summary");
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void applyMainWindowInsets(View root) {
        final int initialLeft = root.getPaddingLeft();
        final int initialTop = root.getPaddingTop();
        final int initialRight = root.getPaddingRight();
        final int initialBottom = root.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
            boolean imeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());
            boolean addExpenseVisible = getSupportFragmentManager()
                    .findFragmentById(R.id.fragmentContainer) instanceof AddExpenseFragment;
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(bars.bottom,
                    imeVisible && addExpenseVisible ? ime.bottom : 0);
            view.setPadding(
                    initialLeft + bars.left,
                    initialTop + bars.top,
                    initialRight + bars.right,
                    initialBottom + bottomInset);

            int navigationVisibility = imeVisible && addExpenseVisible ? View.GONE : View.VISIBLE;
            bottomNavigation.setVisibility(navigationVisibility);
            navDivider.setVisibility(navigationVisibility);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_LOGIN_PROMPT_SHOWN, loginBudgetPromptShown);
        outState.putBoolean(STATE_PENDING_ADD, pendingAddAfterBudget);
        outState.putLong(STATE_PENDING_EDIT, pendingEditExpenseId);
        if (bottomNavigation != null) {
            outState.putInt(STATE_SELECTED_TAB, bottomNavigation.getSelectedItemId());
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleSmartAlertIntent(intent);
    }

    private void handleSmartAlertIntent(Intent intent) {
        if (intent == null || bottomNavigation == null) {
            return;
        }
        String target = intent.getStringExtra(SmartAlertNotifier.EXTRA_TARGET_SCREEN);
        if (target == null || target.isEmpty()) {
            return;
        }
        if ("analytics".equals(target)) {
            startActivity(new Intent(this, AnalyticsActivity.class));
        } else if ("history".equals(target)) {
            bottomNavigation.setSelectedItemId(R.id.nav_history);
        } else {
            bottomNavigation.setSelectedItemId(R.id.nav_summary);
        }
        intent.removeExtra(SmartAlertNotifier.EXTRA_TARGET_SCREEN);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "MainActivity.onStart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "MainActivity.onResume");
    }

    @Override
    protected void onPause() {
        Log.d(TAG, "MainActivity.onPause finishing=" + isFinishing());
        super.onPause();
    }

    @Override
    protected void onStop() {
        Log.d(TAG, "MainActivity.onStop finishing=" + isFinishing());
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        Log.d(TAG, "MainActivity.onDestroy finishing=" + isFinishing());
        super.onDestroy();
    }

    @Override
    public void onLowMemory() {
        Log.w(TAG, "MainActivity.onLowMemory");
        super.onLowMemory();
    }

    @Override
    public void onTrimMemory(int level) {
        Log.w(TAG, "MainActivity.onTrimMemory level=" + level);
        super.onTrimMemory(level);
    }

    private void showFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void maybeShowLoginBudgetPrompt() {
        if (loginBudgetPromptShown) {
            return;
        }
        loginBudgetPromptShown = true;
        int year = DateUtils.currentYear();
        int month = DateUtils.currentMonth();
        if (!databaseHelper.hasMonthlyBudget(sessionManager.getUserId(), year, month)) {
            Log.d(TAG, "MainActivity.login budget prompt required");
            restoreTabOnBudgetCancel = false;
            showBudgetSetup(year, month, true);
        }
    }

    private void requestAddExpense(boolean fromBottomNavigation) {
        int year = sessionManager.getSelectedYear();
        int month = sessionManager.getSelectedMonth();
        if (databaseHelper.hasMonthlyBudget(sessionManager.getUserId(), year, month)) {
            openAddExpenseFragment();
            return;
        }

        pendingAddAfterBudget = true;
        restoreTabOnBudgetCancel = fromBottomNavigation;
        if (fromBottomNavigation) {
            bottomNavigation.post(() -> {
                if (pendingAddAfterBudget && bottomNavigation.getSelectedItemId() == R.id.nav_add
                        && lastSelectedTabId != R.id.nav_add) {
                    bottomNavigation.setSelectedItemId(lastSelectedTabId);
                }
            });
        }
        showBudgetSetup(year, month, false);
    }

    public void requestBudgetForExpenseDate(int year, int month) {
        if (databaseHelper.hasMonthlyBudget(sessionManager.getUserId(), year, month)) {
            refreshBudgetViews();
            return;
        }
        restoreTabOnBudgetCancel = false;
        showBudgetSetup(year, month, false);
    }

    private void showBudgetSetup(int year, int month, boolean welcome) {
        if (MandatoryBudgetDialog.isShowing()) {
            Log.d(TAG, "MainActivity.budget setup already showing");
            return;
        }
        Log.d(TAG, "MainActivity.showBudgetSetup");
        MandatoryBudgetDialog.show(this, sessionManager.getUserId(), year, month, welcome,
                this::onMonthlyBudgetSaved, this::onMonthlyBudgetCancelled);
    }

    private void onMonthlyBudgetSaved() {
        Log.d(TAG, "MainActivity.onMonthlyBudgetSaved");
        refreshBudgetViews();
        if (pendingAddAfterBudget) {
            pendingAddAfterBudget = false;
            restoreTabOnBudgetCancel = false;
            openAddExpenseFragment();
        }
    }

    private void onMonthlyBudgetCancelled() {
        Log.d(TAG, "MainActivity.onMonthlyBudgetCancelled");
        pendingAddAfterBudget = false;
        pendingEditExpenseId = -1L;
        if (restoreTabOnBudgetCancel && bottomNavigation.getSelectedItemId() == R.id.nav_add
                && lastSelectedTabId != R.id.nav_add) {
            bottomNavigation.setSelectedItemId(lastSelectedTabId);
        }
        restoreTabOnBudgetCancel = false;
    }

    private void openAddExpenseFragment() {
        if (bottomNavigation.getSelectedItemId() != R.id.nav_add) {
            selectingAddTabProgrammatically = true;
            try {
                bottomNavigation.setSelectedItemId(R.id.nav_add);
            } finally {
                selectingAddTabProgrammatically = false;
            }
        }

        Fragment fragment;
        if (pendingEditExpenseId > 0) {
            fragment = AddExpenseFragment.newInstance(pendingEditExpenseId);
            pendingEditExpenseId = -1L;
        } else {
            fragment = new AddExpenseFragment();
        }
        pendingAddAfterBudget = false;
        showFragment(fragment);
    }

    private void refreshBudgetViews() {
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof MonthlySummaryFragment) {
                ((MonthlySummaryFragment) fragment).refreshSummary();
            } else if (fragment instanceof AddExpenseFragment) {
                ((AddExpenseFragment) fragment).refreshBudgetContext();
            }
        }
    }

    /**
     * Called from the history screen. The Add Expense tab opens with
     * the existing record pre-filled.
     */
    public void openEditExpense(long expenseId) {
        pendingEditExpenseId = expenseId;
        requestAddExpense(false);
    }

    public void openExpenseList() {
        if (bottomNavigation.getSelectedItemId() != R.id.nav_history) {
            bottomNavigation.setSelectedItemId(R.id.nav_history);
        }
    }

    public void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.log_out, (dialog, which) -> {
                    AuthConfig.signOutProviders(this);
                    new SessionManager(this).logout();
                    openLoginScreen();
                })
                .show();
    }

    private void openLoginScreen() {
        Log.w(TAG, "MainActivity.openLoginScreen", new Throwable());
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
