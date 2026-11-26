package com.example.personalexpensetracker.utils;

import com.example.personalexpensetracker.models.BarcodeScanResult;
import com.example.personalexpensetracker.models.ScannedExpenseData;

public final class BarcodeContentParser {

    private BarcodeContentParser() {
    }

    public static String formatName(int format) {
        return QrContentParser.formatName(format);
    }

    public static BarcodeScanResult parse(int format, String rawValue) {
        ScannedExpenseData scanned = QrContentParser.parse(format, rawValue);
        BarcodeScanResult result = new BarcodeScanResult();
        result.setAmount(scanned.getAmount());
        result.setDate(scanned.getDate());
        result.setTime(scanned.getTime());
        result.setCategory(scanned.getCategory());
        result.setPaymentMode(scanned.getPaymentMode());
        result.setNote(scanned.getNote());
        result.setBarcodeFormat(scanned.getBarcodeFormat());
        result.setBarcodeContent(scanned.getBarcodeContent());
        return result;
    }

    public static String normalizeDate(String value) {
        return QrContentParser.normalizeDate(value);
    }

    public static String normalizeTime(String value) {
        return QrContentParser.normalizeTime(value);
    }
}
