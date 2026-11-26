package com.example.personalexpensetracker.models;

import android.content.Intent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ScannedExpenseData {

    public enum Status {
        CONFIRMED,
        PARTIAL,
        AMBIGUOUS,
        UNSUPPORTED
    }

    public enum Confidence {
        HIGH,
        MEDIUM,
        LOW,
        NONE
    }

    public static final String EXTRA_RESULT = "extra_barcode_scan_result";

    private static final String KEY_SCAN_ID = "scan_id";
    private static final String KEY_AMOUNT = "amount";
    private static final String KEY_DATE = "date";
    private static final String KEY_TIME = "time";
    private static final String KEY_CATEGORY = "category";
    private static final String KEY_PAYMENT_MODE = "payment_mode";
    private static final String KEY_NOTE = "note";
    private static final String KEY_BARCODE_FORMAT = "barcode_format";
    private static final String KEY_BARCODE_CONTENT = "barcode_content";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_STATUS = "status";
    private static final String KEY_CONFIDENCE = "confidence";
    private static final String KEY_AMOUNT_SOURCE = "amount_source";
    private static final String KEY_CURRENCY = "currency";
    private static final String KEY_PAYLOAD_TYPE = "payload_type";
    private static final String KEY_MERCHANT = "merchant";
    private static final String KEY_PRODUCT = "product";
    private static final String KEY_REFERENCE = "reference";
    private static final String KEY_CANDIDATES = "candidates";
    private static final String KEY_DETECTED = "detected";

    private long scanId;
    private Double amount;
    private String date;
    private String time;
    private String category;
    private String paymentMode;
    private String note;
    private String barcodeFormat;
    private String barcodeContent;
    private String message;
    private Status status = Status.PARTIAL;
    private Confidence amountConfidence = Confidence.NONE;
    private String amountSource;
    private String currency;
    private String payloadType;
    private String merchantName;
    private String productName;
    private String transactionReference;
    private ArrayList<String> amountCandidates = new ArrayList<>();
    private ArrayList<String> detectedCodes = new ArrayList<>();

    public long getScanId() {
        return scanId;
    }

    public void setScanId(long scanId) {
        this.scanId = scanId;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPaymentMode() {
        return paymentMode;
    }

    public void setPaymentMode(String paymentMode) {
        this.paymentMode = paymentMode;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getBarcodeFormat() {
        return barcodeFormat;
    }

    public void setBarcodeFormat(String barcodeFormat) {
        this.barcodeFormat = barcodeFormat;
    }

    public String getBarcodeContent() {
        return barcodeContent;
    }

    public void setBarcodeContent(String barcodeContent) {
        this.barcodeContent = barcodeContent;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status == null ? Status.PARTIAL : status;
    }

    public Confidence getAmountConfidence() {
        return amountConfidence;
    }

    public void setAmountConfidence(Confidence amountConfidence) {
        this.amountConfidence = amountConfidence == null ? Confidence.NONE : amountConfidence;
    }

    public String getAmountSource() {
        return amountSource;
    }

    public void setAmountSource(String amountSource) {
        this.amountSource = amountSource;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getPayloadType() {
        return payloadType;
    }

    public void setPayloadType(String payloadType) {
        this.payloadType = payloadType;
    }

    public String getMerchantName() {
        return merchantName;
    }

    public void setMerchantName(String merchantName) {
        this.merchantName = merchantName;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public List<String> getAmountCandidates() {
        return amountCandidates;
    }

    public void setAmountCandidates(List<String> amountCandidates) {
        this.amountCandidates = amountCandidates == null
                ? new ArrayList<>() : new ArrayList<>(amountCandidates);
    }

    public List<String> getDetectedCodes() {
        return detectedCodes;
    }

    public void setDetectedCodes(List<String> detectedCodes) {
        this.detectedCodes = detectedCodes == null
                ? new ArrayList<>() : new ArrayList<>(detectedCodes);
    }

    public boolean hasAmount() {
        return amount != null;
    }

    public void writeToIntent(Intent intent) {
        intent.putExtra(EXTRA_RESULT, true);
        intent.putExtra(KEY_SCAN_ID, scanId);
        intent.putExtra(KEY_DATE, date);
        intent.putExtra(KEY_TIME, time);
        intent.putExtra(KEY_CATEGORY, category);
        intent.putExtra(KEY_PAYMENT_MODE, paymentMode);
        intent.putExtra(KEY_NOTE, note);
        intent.putExtra(KEY_BARCODE_FORMAT, barcodeFormat);
        intent.putExtra(KEY_BARCODE_CONTENT, barcodeContent);
        intent.putExtra(KEY_MESSAGE, message);
        intent.putExtra(KEY_STATUS, status.name());
        intent.putExtra(KEY_CONFIDENCE, amountConfidence.name());
        intent.putExtra(KEY_AMOUNT_SOURCE, amountSource);
        intent.putExtra(KEY_CURRENCY, currency);
        intent.putExtra(KEY_PAYLOAD_TYPE, payloadType);
        intent.putExtra(KEY_MERCHANT, merchantName);
        intent.putExtra(KEY_PRODUCT, productName);
        intent.putExtra(KEY_REFERENCE, transactionReference);
        intent.putStringArrayListExtra(KEY_CANDIDATES, amountCandidates);
        intent.putStringArrayListExtra(KEY_DETECTED, detectedCodes);
        if (amount != null) {
            intent.putExtra(KEY_AMOUNT, amount);
        }
    }

    public static ScannedExpenseData fromIntent(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_RESULT)) {
            return null;
        }
        ScannedExpenseData result = new ScannedExpenseData();
        result.scanId = intent.getLongExtra(KEY_SCAN_ID, 0L);
        if (intent.hasExtra(KEY_AMOUNT)) {
            result.amount = intent.getDoubleExtra(KEY_AMOUNT, 0d);
        }
        result.date = intent.getStringExtra(KEY_DATE);
        result.time = intent.getStringExtra(KEY_TIME);
        result.category = intent.getStringExtra(KEY_CATEGORY);
        result.paymentMode = intent.getStringExtra(KEY_PAYMENT_MODE);
        result.note = intent.getStringExtra(KEY_NOTE);
        result.barcodeFormat = intent.getStringExtra(KEY_BARCODE_FORMAT);
        result.barcodeContent = intent.getStringExtra(KEY_BARCODE_CONTENT);
        result.message = intent.getStringExtra(KEY_MESSAGE);
        result.status = parseStatus(intent.getStringExtra(KEY_STATUS));
        result.amountConfidence = parseConfidence(intent.getStringExtra(KEY_CONFIDENCE));
        result.amountSource = intent.getStringExtra(KEY_AMOUNT_SOURCE);
        result.currency = intent.getStringExtra(KEY_CURRENCY);
        result.payloadType = intent.getStringExtra(KEY_PAYLOAD_TYPE);
        result.merchantName = intent.getStringExtra(KEY_MERCHANT);
        result.productName = intent.getStringExtra(KEY_PRODUCT);
        result.transactionReference = intent.getStringExtra(KEY_REFERENCE);
        ArrayList<String> candidates = intent.getStringArrayListExtra(KEY_CANDIDATES);
        if (candidates != null) {
            result.amountCandidates = candidates;
        }
        ArrayList<String> detected = intent.getStringArrayListExtra(KEY_DETECTED);
        if (detected != null) {
            result.detectedCodes = detected;
        }
        return result;
    }

    public static ScannedExpenseData merge(List<ScannedExpenseData> items) {
        ScannedExpenseData merged = new ScannedExpenseData();
        if (items == null || items.isEmpty()) {
            return merged;
        }
        ScannedExpenseData best = items.get(0);
        List<String> detected = new ArrayList<>();
        List<String> confirmedAmounts = new ArrayList<>();
        for (ScannedExpenseData item : items) {
            detected.add(String.format(Locale.US, "%s: %s", item.getBarcodeFormat(),
                    mask(item.getBarcodeContent())));
            if (item.getStatus() == Status.CONFIRMED && item.getAmount() != null) {
                String key = String.format(Locale.US, "%.2f", item.getAmount());
                if (!confirmedAmounts.contains(key)) {
                    confirmedAmounts.add(key);
                }
            }
            if (rank(item.getStatus()) > rank(best.getStatus())) {
                best = item;
            }
        }
        if (confirmedAmounts.size() > 1) {
            best.setStatus(Status.AMBIGUOUS);
            best.setAmount(null);
            best.setAmountConfidence(Confidence.LOW);
            best.setAmountCandidates(confirmedAmounts);
            best.setAmountSource(null);
        }
        best.setDetectedCodes(detected);
        return best;
    }

    private static int rank(Status status) {
        switch (status) {
            case CONFIRMED:
                return 3;
            case AMBIGUOUS:
                return 2;
            case PARTIAL:
                return 1;
            default:
                return 0;
        }
    }

    public static String mask(String rawValue) {
        if (rawValue == null || rawValue.isEmpty()) {
            return "(empty)";
        }
        if (rawValue.length() <= 8) {
            return "*** (" + rawValue.length() + " chars)";
        }
        return rawValue.substring(0, 4) + "... (" + rawValue.length() + " chars)";
    }

    private static Status parseStatus(String value) {
        if (value != null) {
            for (Status status : Status.values()) {
                if (status.name().equals(value)) {
                    return status;
                }
            }
        }
        return Status.PARTIAL;
    }

    private static Confidence parseConfidence(String value) {
        if (value != null) {
            for (Confidence confidence : Confidence.values()) {
                if (confidence.name().equals(value)) {
                    return confidence;
                }
            }
        }
        return Confidence.NONE;
    }
}
