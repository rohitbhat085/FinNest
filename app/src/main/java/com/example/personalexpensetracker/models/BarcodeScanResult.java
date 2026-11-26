package com.example.personalexpensetracker.models;

import android.content.Intent;

public final class BarcodeScanResult {

    public static final String EXTRA_RESULT = "extra_barcode_scan_result";

    private static final String KEY_AMOUNT = "amount";
    private static final String KEY_DATE = "date";
    private static final String KEY_TIME = "time";
    private static final String KEY_CATEGORY = "category";
    private static final String KEY_PAYMENT_MODE = "payment_mode";
    private static final String KEY_NOTE = "note";
    private static final String KEY_BARCODE_FORMAT = "barcode_format";
    private static final String KEY_BARCODE_CONTENT = "barcode_content";
    private static final String KEY_MESSAGE = "message";

    private Double amount;
    private String date;
    private String time;
    private String category;
    private String paymentMode;
    private String note;
    private String barcodeFormat;
    private String barcodeContent;
    private String message;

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

    public void writeToIntent(Intent intent) {
        intent.putExtra(EXTRA_RESULT, true);
        intent.putExtra(KEY_DATE, date);
        intent.putExtra(KEY_TIME, time);
        intent.putExtra(KEY_CATEGORY, category);
        intent.putExtra(KEY_PAYMENT_MODE, paymentMode);
        intent.putExtra(KEY_NOTE, note);
        intent.putExtra(KEY_BARCODE_FORMAT, barcodeFormat);
        intent.putExtra(KEY_BARCODE_CONTENT, barcodeContent);
        intent.putExtra(KEY_MESSAGE, message);
        if (amount != null) {
            intent.putExtra(KEY_AMOUNT, amount);
        }
    }

    public static BarcodeScanResult fromIntent(Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_RESULT)) {
            return null;
        }
        BarcodeScanResult result = new BarcodeScanResult();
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
        return result;
    }
}
