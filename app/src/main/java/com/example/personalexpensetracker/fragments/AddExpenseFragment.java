package com.example.personalexpensetracker.fragments;

import android.Manifest;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.Log;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;

import com.example.personalexpensetracker.BuildConfig;
import com.example.personalexpensetracker.R;
import com.example.personalexpensetracker.alerts.SmartAlertEngine;
import com.example.personalexpensetracker.activities.BarcodeScannerActivity;
import com.example.personalexpensetracker.activities.MainActivity;
import com.example.personalexpensetracker.database.DatabaseHelper;
import com.example.personalexpensetracker.models.Expense;
import com.example.personalexpensetracker.models.ScannedExpenseData;
import com.example.personalexpensetracker.utils.BudgetAlertDialog;
import com.example.personalexpensetracker.utils.CategoryUtils;
import com.example.personalexpensetracker.utils.CurrencyUtils;
import com.example.personalexpensetracker.utils.DateUtils;
import com.example.personalexpensetracker.utils.QrContentParser;
import com.example.personalexpensetracker.utils.SessionManager;
import com.example.personalexpensetracker.utils.VoiceExpenseParser;
import com.example.personalexpensetracker.utils.VoiceRecognitionHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Calendar;
import java.util.List;

public class AddExpenseFragment extends Fragment {

    private static final String ARG_EXPENSE_ID = "arg_expense_id";
    private static final String TAG_VOICE = "FinNestVoice";
    private static final double MAX_AMOUNT = 1_000_000_000d;
    private static final int MAX_NOTE_LENGTH = 200;

    private NestedScrollView addExpenseScroll;
    private TextInputLayout tilAmount;
    private TextInputLayout tilNote;
    private EditText etAmount;
    private EditText etNote;
    private Spinner spinnerCategory;
    private RadioGroup radioGroupPayment;
    private TextView tvSelectedDate;
    private TextView tvSelectedTime;
    private TextView tvPaymentError;
    private TextView tvFormTitle;
    private TextView tvFormSubtitle;
    private TextView tvBudgetContext;
    private MaterialButton btnSaveExpense;
    private MaterialButton btnCancelEdit;
    private MaterialCardView cardVoiceExpense;
    private TextView tvVoiceStatus;

    private final ActivityResultLauncher<Intent> scannerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    handleScanResult(result.getData());
                }
            });

    private final ActivityResultLauncher<String> voicePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                voiceLog("permission result=" + (granted ? "granted" : "denied"));
                if (granted) {
                    prepareVoiceRecognition();
                    return;
                }
                voiceListening = false;
                updateVoiceControls();
                showVoiceStatus(getString(R.string.voice_status_permission_denied), true);
            });

    private final ActivityResultLauncher<Intent> voiceLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                voiceListening = false;
                updateVoiceControls();
                int resultCode = result.getResultCode();
                int errorRes = VoiceRecognitionHelper.messageResForResultCode(resultCode);
                String transcript = VoiceRecognitionHelper.bestResult(result.getData());
                voiceLog("session completed resultCode=" + resultCode
                        + " transcript=" + (transcript == null ? "<none>" : transcript));
                if (resultCode == Activity.RESULT_OK) {
                    handleVoiceResult(transcript);
                } else if (errorRes != 0) {
                    voiceError("recognition failure resultCode=" + resultCode);
                    showVoiceStatus(getString(errorRes), true);
                } else {
                    showVoiceStatus(getString(R.string.voice_status_cancelled), false);
                }
            });

    private DatabaseHelper databaseHelper;
    private SessionManager sessionManager;
    private long userId;
    private long editingExpenseId = -1L;
    private Expense editingExpense;
    private String selectedDate;
    private String selectedTime;
    private boolean dateSelectedManually;
    private boolean timeSelectedManually;
    private boolean isSaving;
    private int categoryPositionAtScanStart;
    private long lastProcessedScanId;
    private boolean imeVisible;
    private boolean voiceListening;

    public static AddExpenseFragment newInstance(long expenseId) {
        AddExpenseFragment fragment = new AddExpenseFragment();
        Bundle args = new Bundle();
        args.putLong(ARG_EXPENSE_ID, expenseId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_expense, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        addExpenseScroll = view.findViewById(R.id.addExpenseScroll);
        databaseHelper = DatabaseHelper.getInstance(requireContext());
        sessionManager = new SessionManager(requireContext());
        userId = sessionManager.getUserId();
        selectedDate = DateUtils.dateForPeriod(
                sessionManager.getSelectedYear(), sessionManager.getSelectedMonth());
        selectedTime = DateUtils.currentTime();

        tilAmount = view.findViewById(R.id.tilAmount);
        tilNote = view.findViewById(R.id.tilNote);
        etAmount = view.findViewById(R.id.etAmount);
        etNote = view.findViewById(R.id.etNote);
        spinnerCategory = view.findViewById(R.id.spinnerCategory);
        radioGroupPayment = view.findViewById(R.id.radioGroupPayment);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        tvSelectedTime = view.findViewById(R.id.tvSelectedTime);
        tvPaymentError = view.findViewById(R.id.tvPaymentError);
        tvFormTitle = view.findViewById(R.id.tvFormTitle);
        tvFormSubtitle = view.findViewById(R.id.tvFormSubtitle);
        tvBudgetContext = view.findViewById(R.id.tvBudgetContext);
        btnSaveExpense = view.findViewById(R.id.btnSaveExpense);
        btnCancelEdit = view.findViewById(R.id.btnCancelEdit);
        cardVoiceExpense = view.findViewById(R.id.cardVoiceExpense);
        tvVoiceStatus = view.findViewById(R.id.tvVoiceStatus);

        ArrayAdapter<CharSequence> categoryAdapter = ArrayAdapter.createFromResource(
                requireContext(), R.array.expense_categories, R.layout.item_spinner);
        categoryAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinnerCategory.setAdapter(categoryAdapter);

        updateDateTimeLabels();

        view.findViewById(R.id.cardDate).setOnClickListener(v -> showDatePicker());
        view.findViewById(R.id.cardTime).setOnClickListener(v -> showTimePicker());
        view.findViewById(R.id.cardScanReceipt).setOnClickListener(v -> openScanner());
        cardVoiceExpense.setOnClickListener(v -> startVoiceEntry());
        btnSaveExpense.setOnClickListener(v -> saveExpense());
        btnCancelEdit.setOnClickListener(v -> {
            resetForm();
            Toast.makeText(requireContext(), R.string.cancel_edit, Toast.LENGTH_SHORT).show();
        });

        radioGroupPayment.setOnCheckedChangeListener((group, checkedId) ->
                tvPaymentError.setVisibility(View.GONE));

        etNote.setOnClickListener(v -> showKeyboard(v));
        setupImeVisibilityHandling();

        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilAmount.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        Bundle args = getArguments();
        if (args != null && args.getLong(ARG_EXPENSE_ID, -1L) > 0) {
            loadExpenseForEdit(args.getLong(ARG_EXPENSE_ID, -1L));
        }
    }

    private void openScanner() {
        if (isSaving) {
            return;
        }
        categoryPositionAtScanStart = spinnerCategory.getSelectedItemPosition();
        Intent intent = new Intent(requireContext(), BarcodeScannerActivity.class);
        scannerLauncher.launch(intent);
    }

    private void startVoiceEntry() {
        if (isSaving || voiceListening || !isAdded()) {
            return;
        }
        boolean available = VoiceRecognitionHelper.isAvailable(requireContext());
        voiceLog("service availability=" + available);
        if (!available) {
            showVoiceStatus(getString(R.string.voice_status_unavailable), true);
            return;
        }

        boolean permissionGranted =
                ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)
                        == PackageManager.PERMISSION_GRANTED;
        voiceLog("permission before start=" + (permissionGranted ? "granted" : "denied"));

        voiceListening = true;
        updateVoiceControls();
        showVoiceStatus(getString(R.string.voice_status_listening), false);

        if (permissionGranted) {
            prepareVoiceRecognition();
            return;
        }
        if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.voice_permission_title)
                    .setMessage(R.string.voice_permission_message)
                    .setPositiveButton(R.string.voice_permission_continue,
                            (dialog, which) -> voicePermissionLauncher.launch(
                                    Manifest.permission.RECORD_AUDIO))
                    .setNegativeButton(R.string.cancel, (dialog, which) -> {
                        voiceListening = false;
                        updateVoiceControls();
                        showVoiceStatus(
                                getString(R.string.voice_status_permission_denied), true);
                    })
                    .show();
            return;
        }
        voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
    }

    private void prepareVoiceRecognition() {
        if (!isAdded() || !voiceListening) {
            return;
        }
        VoiceRecognitionHelper.resolveLanguage(requireContext(), (languageTag, supportedAvailable) -> {
            voiceLog("language selected=" + languageTag
                    + " supportedListAvailable=" + supportedAvailable);
            launchVoiceRecognition(languageTag);
        });
    }

    private void launchVoiceRecognition(String languageTag) {
        if (!isAdded() || !voiceListening) {
            return;
        }
        try {
            voiceLog("session started language=" + languageTag);
            voiceLauncher.launch(VoiceRecognitionHelper.createIntent(requireContext(), languageTag));
        } catch (ActivityNotFoundException e) {
            voiceError("no recognizer activity: " + e.getMessage());
            voiceListening = false;
            updateVoiceControls();
            showVoiceStatus(getString(R.string.voice_status_unavailable), true);
        }
    }

    private void handleVoiceResult(String transcript) {
        if (transcript == null || transcript.trim().isEmpty()) {
            showVoiceStatus(getString(R.string.voice_status_no_speech), true);
            return;
        }

        VoiceExpenseParser.Result parsed = VoiceExpenseParser.parse(transcript);
        voiceLog("extraction amount=" + parsed.getAmount()
                + " category=" + parsed.getCategory()
                + " payment=" + parsed.getPaymentMode()
                + " note=" + parsed.getNote());
        boolean hasAnyField = parsed.hasAmount()
                || parsed.getCategory() != null
                || parsed.getPaymentMode() != null
                || parsed.getDate() != null
                || parsed.getTime() != null
                || parsed.getNote() != null;
        if (!hasAnyField) {
            showVoiceStatus(getString(R.string.voice_status_empty), true);
            return;
        }

        applyVoiceFields(parsed);
        updateDateTimeLabels();
        addExpenseScroll.smoothScrollTo(0, 0);
        showVoiceStatus(voiceResultMessage(parsed), false);
    }

    private void applyVoiceFields(VoiceExpenseParser.Result parsed) {
        boolean applied = false;
        if (parsed.hasAmount() && isEmpty(etAmount.getText())) {
            String amount = CurrencyUtils.plain(parsed.getAmount());
            etAmount.setText(amount);
            etAmount.setSelection(amount.length());
            applied = true;
        }
        if (parsed.getCategory() != null && spinnerCategory.getSelectedItemPosition() == 0) {
            spinnerCategory.setSelection(CategoryUtils.indexOf(parsed.getCategory()));
            applied = true;
        }
        if (parsed.getPaymentMode() != null
                && radioGroupPayment.getCheckedRadioButtonId() == -1) {
            if ("Cash".equals(parsed.getPaymentMode())) {
                radioGroupPayment.check(R.id.radioCash);
            } else if ("Card".equals(parsed.getPaymentMode())) {
                radioGroupPayment.check(R.id.radioCard);
            } else {
                radioGroupPayment.check(R.id.radioUpi);
            }
            applied = true;
        }
        if (parsed.getDate() != null && !dateSelectedManually) {
            selectedDate = parsed.getDate();
            dateSelectedManually = true;
            applied = true;
        }
        if (parsed.getTime() != null && !timeSelectedManually) {
            selectedTime = parsed.getTime();
            timeSelectedManually = true;
            applied = true;
        }
        if (parsed.getNote() != null && isEmpty(etNote.getText())) {
            etNote.setText(truncateForNote(parsed.getNote()));
            applied = true;
        }
        if (applied) {
            tilAmount.setError(null);
            tvPaymentError.setVisibility(View.GONE);
        }
    }

    private String voiceResultMessage(VoiceExpenseParser.Result parsed) {
        if (!parsed.hasAmount()) {
            return getString(R.string.voice_status_amount_missing);
        }
        if (!parsed.hasCategory()) {
            return getString(R.string.voice_status_category_missing);
        }
        if (!parsed.hasPaymentMode()) {
            return getString(R.string.voice_status_payment_missing);
        }
        return getString(R.string.voice_status_filled);
    }

    private void showVoiceStatus(String message, boolean error) {
        if (tvVoiceStatus == null) {
            return;
        }
        tvVoiceStatus.setText(message);
        tvVoiceStatus.setTextColor(ContextCompat.getColor(requireContext(),
                error ? R.color.danger : R.color.accent));
        tvVoiceStatus.setVisibility(View.VISIBLE);
    }

    private void updateVoiceControls() {
        if (cardVoiceExpense == null) {
            return;
        }
        boolean enabled = !voiceListening && !isSaving;
        cardVoiceExpense.setEnabled(enabled);
        cardVoiceExpense.setAlpha(enabled ? 1f : 0.6f);
    }

    private void handleScanResult(Intent data) {
        ScannedExpenseData result = ScannedExpenseData.fromIntent(data);
        if (result == null) {
            return;
        }
        if (result.getScanId() != 0L) {
            if (result.getScanId() == lastProcessedScanId) {
                return;
            }
            lastProcessedScanId = result.getScanId();
        }

        debugLog("Scan result received: scanId=" + result.getScanId()
                + " status=" + result.getStatus());
        debugLog("Payload type: " + result.getPayloadType());
        debugLog("Amount source: " + result.getAmountSource());
        debugLog("Parsed numeric amount: " + (result.getAmount() == null
                ? "none" : QrContentParser.formatScannedAmount(result.getAmount())));
        debugLog("Amount validation result: " + result.getStatus());

        boolean applied = applyScannedFields(result);
        String currency = result.getCurrency();
        boolean foreignCurrency = currency != null && !"INR".equalsIgnoreCase(currency);
        if (foreignCurrency) {
            Toast.makeText(requireContext(),
                    getString(R.string.scan_foreign_currency, currency), Toast.LENGTH_LONG).show();
        } else if (result.getStatus() == ScannedExpenseData.Status.CONFIRMED
                && result.getAmount() != null) {
            if (isEmpty(etAmount.getText())) {
                setScannedAmount(result.getAmount());
                applied = true;
            } else if (amountDiffers(result.getAmount())) {
                showReplaceAmountDialog(result.getAmount());
            }
        } else if (result.getStatus() == ScannedExpenseData.Status.AMBIGUOUS
                && !result.getAmountCandidates().isEmpty()) {
            showAmountChoiceDialog(result.getAmountCandidates());
        }

        updateDateTimeLabels();
        if (!foreignCurrency) {
            Toast.makeText(requireContext(), result.getMessage() != null
                            ? result.getMessage() : getString(R.string.scan_barcode_added),
                    Toast.LENGTH_LONG).show();
        }
        addExpenseScroll.smoothScrollTo(0, 0);
        if (applied) {
            tilAmount.setError(null);
            tvPaymentError.setVisibility(View.GONE);
        }
    }

    private boolean amountDiffers(double scannedAmount) {
        try {
            double current = CurrencyUtils.parse(etAmount.getText().toString());
            return Math.abs(current - scannedAmount) > 0.001d;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private void setScannedAmount(double amount) {
        String text = QrContentParser.formatScannedAmount(amount);
        etAmount.post(() -> {
            etAmount.setText(text);
            etAmount.setSelection(text.length());
            tilAmount.setError(null);
            debugLog("Amount EditText updated: " + text);
        });
    }

    private void showReplaceAmountDialog(final double scannedAmount) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.scan_replace_amount_title)
                .setMessage(getString(R.string.scan_replace_amount_message,
                        QrContentParser.formatScannedAmount(scannedAmount)))
                .setPositiveButton(R.string.scan_use_scanned,
                        (dialog, which) -> setScannedAmount(scannedAmount))
                .setNegativeButton(R.string.scan_keep_existing, null)
                .show();
    }

    private void debugLog(String message) {
        if (BuildConfig.DEBUG) {
            Log.d("FinNestScanner", message);
        }
    }

    private void voiceLog(String message) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG_VOICE, message);
        }
    }

    private void voiceError(String message) {
        Log.w(TAG_VOICE, message);
    }

    private boolean applyScannedFields(ScannedExpenseData result) {
        boolean applied = false;
        if (result.getCategory() != null
                && spinnerCategory.getSelectedItemPosition() == categoryPositionAtScanStart) {
            spinnerCategory.setSelection(CategoryUtils.indexOf(result.getCategory()));
            applied = true;
        }
        if (result.getPaymentMode() != null
                && radioGroupPayment.getCheckedRadioButtonId() == -1) {
            if ("Cash".equals(result.getPaymentMode())) {
                radioGroupPayment.check(R.id.radioCash);
            } else if ("Card".equals(result.getPaymentMode())) {
                radioGroupPayment.check(R.id.radioCard);
            } else {
                radioGroupPayment.check(R.id.radioUpi);
            }
            applied = true;
        }
        if (result.getDate() != null && !dateSelectedManually) {
            selectedDate = result.getDate();
            dateSelectedManually = true;
            applied = true;
        }
        if (result.getTime() != null && !timeSelectedManually) {
            selectedTime = result.getTime();
            timeSelectedManually = true;
            applied = true;
        }
        if (isEmpty(etNote.getText())) {
            String note = result.getNote();
            if (isEmpty(note) && result.getBarcodeFormat() != null
                    && result.getBarcodeContent() != null
                    && result.getStatus() != ScannedExpenseData.Status.UNSUPPORTED) {
                note = getString(R.string.scan_barcode_note, result.getBarcodeFormat(),
                        truncateForNote(result.getBarcodeContent()));
            }
            if (!isEmpty(note)) {
                etNote.setText(truncateForNote(note.trim()));
                applied = true;
            }
        }
        return applied;
    }

    private void showAmountChoiceDialog(final List<String> candidates) {
        CharSequence[] labels = new CharSequence[candidates.size()];
        for (int i = 0; i < candidates.size(); i++) {
            try {
                labels[i] = CurrencyUtils.format(Double.parseDouble(candidates.get(i)));
            } catch (NumberFormatException e) {
                labels[i] = candidates.get(i);
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.scan_choose_amount)
                .setItems(labels, (dialog, which) -> {
                    if (which < 0 || which >= candidates.size()) {
                        return;
                    }
                    try {
                        double chosen = Double.parseDouble(candidates.get(which));
                        if (chosen > 0) {
                            setScannedAmount(chosen);
                        }
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton(R.string.scan_manual_amount, null)
                .show();
    }

    private boolean isEmpty(CharSequence value) {
        return value == null || value.toString().trim().isEmpty();
    }

    private String truncateForNote(String value) {
        return value.length() <= MAX_NOTE_LENGTH
                ? value : value.substring(0, MAX_NOTE_LENGTH);
    }

    private void loadExpenseForEdit(long expenseId) {
        editingExpense = databaseHelper.getExpense(expenseId, userId);
        if (editingExpense == null) {
            editingExpenseId = -1L;
            editingExpense = null;
            Toast.makeText(requireContext(), R.string.expense_not_found, Toast.LENGTH_LONG).show();
            resetForm();
            return;
        }

        editingExpenseId = expenseId;
        etAmount.setText(CurrencyUtils.plain(editingExpense.getAmount()));
        etAmount.setSelection(etAmount.getText().length());
        spinnerCategory.setSelection(CategoryUtils.indexOf(editingExpense.getCategory()));
        etNote.setText(editingExpense.getNote());
        selectedDate = editingExpense.getExpenseDate();
        selectedTime = editingExpense.getExpenseTime();
        dateSelectedManually = true;
        timeSelectedManually = true;

        if ("Cash".equals(editingExpense.getPaymentMode())) {
            radioGroupPayment.check(R.id.radioCash);
        } else if ("Card".equals(editingExpense.getPaymentMode())) {
            radioGroupPayment.check(R.id.radioCard);
        } else {
            radioGroupPayment.check(R.id.radioUpi);
        }

        tvFormTitle.setText(R.string.edit_expense_title);
        tvFormSubtitle.setText(R.string.edit_expense_subtitle);
        btnSaveExpense.setText(R.string.update_expense);
        btnCancelEdit.setVisibility(View.VISIBLE);
        updateDateTimeLabels();
    }

    private void updateDateTimeLabels() {
        tvSelectedDate.setText(DateUtils.toDisplayDate(selectedDate));
        tvSelectedTime.setText(DateUtils.toDisplayTime(selectedTime));
        updateBudgetContext();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshBudgetContext();
    }

    public void refreshBudgetContext() {
        if (tvBudgetContext != null) {
            updateBudgetContext();
        }
    }

    private void updateBudgetContext() {
        int year = DateUtils.getYear(selectedDate);
        int month = DateUtils.getMonth(selectedDate);
        String monthLabel = DateUtils.fullMonthYear(month, year);
        double budget = databaseHelper.getBudget(userId, year, month);
        double total = databaseHelper.getMonthlyTotal(userId, year, month);

        if (budget <= 0) {
            tvBudgetContext.setText(getString(R.string.budget_context_none, monthLabel));
            tvBudgetContext.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        } else if (total > budget) {
            tvBudgetContext.setText(getString(R.string.budget_context_over, monthLabel,
                    CurrencyUtils.format(total), CurrencyUtils.format(budget),
                    CurrencyUtils.format(total - budget)));
            tvBudgetContext.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger));
        } else {
            tvBudgetContext.setText(getString(R.string.budget_context_ok, monthLabel,
                    CurrencyUtils.format(total), CurrencyUtils.format(budget),
                    CurrencyUtils.format(budget - total)));
            tvBudgetContext.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
        }
    }

    private void showKeyboard(View field) {
        InputMethodManager manager = (InputMethodManager) requireContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.showSoftInput(field, 0);
        }
        keepInputVisible(field);
    }

    private void setupImeVisibilityHandling() {
        ViewCompat.setOnApplyWindowInsetsListener(addExpenseScroll, (v, windowInsets) -> {
            boolean visible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());
            if (visible && !imeVisible) {
                View focused = addExpenseScroll.findFocus();
                if (focused != null) {
                    keepInputVisible(focused);
                }
            }
            imeVisible = visible;
            return windowInsets;
        });
    }

    private void keepInputVisible(View field) {
        addExpenseScroll.post(() -> {
            Rect bounds = new Rect();
            field.getDrawingRect(bounds);
            addExpenseScroll.offsetDescendantRectToMyCoords(field, bounds);
            int scrollY = addExpenseScroll.getScrollY();
            int viewportBottom = scrollY + addExpenseScroll.getHeight()
                    - addExpenseScroll.getPaddingBottom();
            if (bounds.bottom > viewportBottom) {
                addExpenseScroll.smoothScrollTo(0, bounds.bottom - addExpenseScroll.getHeight()
                        + addExpenseScroll.getPaddingBottom() + 16);
            } else if (bounds.top < scrollY) {
                addExpenseScroll.smoothScrollTo(0, Math.max(0, bounds.top - 16));
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = DateUtils.toCalendar(selectedDate);
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (view, year, month, dayOfMonth) -> {
                    selectedDate = DateUtils.buildDbDate(year, month + 1, dayOfMonth);
                    dateSelectedManually = true;
                    updateDateTimeLabels();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));

        dialog.create();
        int buttonTextColor = ContextCompat.getColor(
                requireContext(), R.color.date_picker_button_text);
        dialog.getButton(DialogInterface.BUTTON_NEGATIVE).setTextColor(buttonTextColor);
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(buttonTextColor);
        dialog.show();
    }

    private void showTimePicker() {
        int hour = 0;
        int minute = 0;
        try {
            String[] parts = selectedTime.split(":");
            hour = Integer.parseInt(parts[0]);
            minute = Integer.parseInt(parts[1]);
        } catch (RuntimeException ignored) {
            Calendar now = Calendar.getInstance();
            hour = now.get(Calendar.HOUR_OF_DAY);
            minute = now.get(Calendar.MINUTE);
        }

        TimePickerDialog dialog = new TimePickerDialog(
                requireContext(),
                (view, hourOfDay, minuteOfHour) -> {
                    selectedTime = DateUtils.buildDbTime(hourOfDay, minuteOfHour);
                    timeSelectedManually = true;
                    updateDateTimeLabels();
                },
                hour,
                minute,
                false);
        dialog.show();
    }

    private void saveExpense() {
        if (isSaving) {
            return;
        }
        isSaving = true;
        btnSaveExpense.setEnabled(false);
        updateVoiceControls();
        try {
            saveExpenseInternal();
        } finally {
            isSaving = false;
            btnSaveExpense.setEnabled(true);
            updateVoiceControls();
        }
    }

    private void saveExpenseInternal() {
        tilAmount.setError(null);
        tvPaymentError.setVisibility(View.GONE);

        String rawAmount = etAmount.getText() == null ? "" : etAmount.getText().toString().trim();
        if (rawAmount.isEmpty()) {
            tilAmount.setError(getString(R.string.amount_required));
            etAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = CurrencyUtils.parse(rawAmount);
        } catch (NumberFormatException e) {
            tilAmount.setError(getString(R.string.amount_invalid));
            etAmount.requestFocus();
            return;
        }
        if (amount <= 0) {
            tilAmount.setError(getString(R.string.amount_positive));
            etAmount.requestFocus();
            return;
        }
        if (amount > MAX_AMOUNT) {
            tilAmount.setError(getString(R.string.amount_invalid));
            etAmount.requestFocus();
            return;
        }

        int categoryPosition = spinnerCategory.getSelectedItemPosition();
        if (categoryPosition < 0) {
            Toast.makeText(requireContext(), R.string.category_required, Toast.LENGTH_SHORT).show();
            return;
        }
        String category = CategoryUtils.normalize(
                spinnerCategory.getSelectedItem() == null
                        ? CategoryUtils.OTHER
                        : spinnerCategory.getSelectedItem().toString());

        int checkedPaymentId = radioGroupPayment.getCheckedRadioButtonId();
        if (checkedPaymentId == -1) {
            tvPaymentError.setVisibility(View.VISIBLE);
            return;
        }
        String paymentMode;
        if (checkedPaymentId == R.id.radioCash) {
            paymentMode = "Cash";
        } else if (checkedPaymentId == R.id.radioCard) {
            paymentMode = "Card";
        } else {
            paymentMode = "UPI";
        }

        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        String savedDate = selectedDate;
        String savedTime = selectedTime;

        int expenseYear = DateUtils.getYear(savedDate);
        int expenseMonth = DateUtils.getMonth(savedDate);
        if (!databaseHelper.hasMonthlyBudget(userId, expenseYear, expenseMonth)) {
            if (requireActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).requestBudgetForExpenseDate(
                        expenseYear, expenseMonth);
            }
            return;
        }

        if (editingExpenseId > 0) {
            String existingReceiptPath = editingExpense == null
                    ? null : editingExpense.getReceiptImagePath();
            int updated = databaseHelper.updateExpense(editingExpenseId, userId, amount,
                    category, paymentMode, savedDate, savedTime, note, existingReceiptPath);

            if (updated > 0) {
                Toast.makeText(requireContext(), R.string.expense_updated, Toast.LENGTH_SHORT).show();
                resetForm();
                checkBudgetAfterSave(savedDate);
                SmartAlertEngine.evaluateAsync(requireContext());
                if (requireActivity() instanceof MainActivity) {
                    ((MainActivity) requireActivity()).openExpenseList();
                }
            } else {
                Toast.makeText(requireContext(), R.string.expense_update_failed, Toast.LENGTH_LONG).show();
            }
        } else {
            long expenseId = databaseHelper.addExpense(userId, amount, category, paymentMode,
                    savedDate, savedTime, note);

            if (expenseId > 0) {
                Toast.makeText(requireContext(),
                        getString(R.string.expense_saved, CurrencyUtils.format(amount)),
                        Toast.LENGTH_SHORT).show();
                resetForm();
                checkBudgetAfterSave(savedDate);
                SmartAlertEngine.evaluateAsync(requireContext());
            } else {
                Toast.makeText(requireContext(), R.string.expense_save_failed, Toast.LENGTH_LONG).show();
            }
        }
    }

    private void checkBudgetAfterSave(String date) {
        int year = DateUtils.getYear(date);
        int month = DateUtils.getMonth(date);
        double total = databaseHelper.getMonthlyTotal(userId, year, month);
        double budget = databaseHelper.getBudget(userId, year, month);

        if (budget > 0 && total > budget) {
            BudgetAlertDialog.show(requireContext(), total, budget);
        }
    }

    private void resetForm() {
        editingExpenseId = -1L;
        editingExpense = null;
        etAmount.setText("");
        etNote.setText("");
        spinnerCategory.setSelection(0);
        radioGroupPayment.clearCheck();
        tilAmount.setError(null);
        tilNote.setError(null);
        tvPaymentError.setVisibility(View.GONE);
        dateSelectedManually = false;
        timeSelectedManually = false;
        selectedDate = DateUtils.dateForPeriod(
                sessionManager.getSelectedYear(), sessionManager.getSelectedMonth());
        selectedTime = DateUtils.currentTime();
        updateDateTimeLabels();

        tvFormTitle.setText(R.string.add_expense_title);
        tvFormSubtitle.setText(R.string.add_expense_subtitle);
        btnSaveExpense.setText(R.string.save_expense);
        btnCancelEdit.setVisibility(View.GONE);
        voiceListening = false;
        updateVoiceControls();
        if (tvVoiceStatus != null) {
            tvVoiceStatus.setVisibility(View.GONE);
        }
    }
}
