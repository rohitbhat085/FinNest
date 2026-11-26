package com.example.personalexpensetracker.utils;

import com.example.personalexpensetracker.models.ScannedExpenseData;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class QrContentParser {

    public static final int FORMAT_UNKNOWN = 0;
    public static final int FORMAT_QR_CODE = 1;
    public static final int FORMAT_DATA_MATRIX = 2;
    public static final int FORMAT_UPC_A = 3;
    public static final int FORMAT_UPC_E = 4;
    public static final int FORMAT_EAN_8 = 5;
    public static final int FORMAT_EAN_13 = 6;
    public static final int FORMAT_CODE_128 = 7;
    public static final int FORMAT_CODE_39 = 8;
    public static final int FORMAT_CODE_93 = 9;
    public static final int FORMAT_CODABAR = 10;
    public static final int FORMAT_ITF = 11;
    public static final int FORMAT_PDF417 = 12;
    public static final int FORMAT_AZTEC = 13;

    private static final double MAX_AMOUNT = 1_000_000_000d;
    private static final int MAX_PAYLOAD_LENGTH = 8000;

    private static final Pattern SCHEME = Pattern.compile("(?i)^([a-z][a-z0-9+.-]*):");
    private static final Pattern DATE_YMD = Pattern.compile(
            "\\b(\\d{4})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})\\b");
    private static final Pattern DATE_DMY_Y = Pattern.compile(
            "\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{4})\\b");
    private static final Pattern DATE_DMY_YY = Pattern.compile(
            "\\b(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2})\\b");
    private static final Pattern TIME_PATTERN = Pattern.compile(
            "(?i)\\b([01]?\\d|2[0-3]):([0-5]\\d)(?::[0-5]\\d)?\\s*(am|pm)?\\b");
    private static final Pattern CURRENCY_BEFORE = Pattern.compile(
            "(?i)(?:₹|rs\\.?|rupees|inr)\\s*[:=-]?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    private static final Pattern CURRENCY_AFTER = Pattern.compile(
            "(?i)\\b([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:₹|rs\\.?|rupees|inr)\\b");
    private static final Pattern AMOUNT_LABEL = Pattern.compile(
            "(?i)\\b(grand\\s*total|final\\s*(?:amount|payable|total|price)|"
                    + "payable\\s*amount|amount\\s*payable|net\\s*amount|invoice\\s*total|"
                    + "total\\s*amount|amount\\s*paid|bill\\s*amount|amount\\s*due|"
                    + "total\\s*payable|total|amount)\\b\\s*[:=\\-]?\\s*"
                    + "(₹|rs\\.?|rupees|inr)?\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    private static final Pattern EXCLUDE_LABEL = Pattern.compile(
            "(?i)(phone|mobile|contact|invoice\\s*(no|number|#)|gstin|gst\\s*no|"
                    + "order\\s*(no|id)|transaction\\s*id|txn\\s*id|aadhaar|account\\s*no|"
                    + "upi\\s*id|items?\\s*(count|qty)|quantity|serial|imei|"
                    + "amount\\s*in\\s*words)");

    private static final String[] JSON_AMOUNT_HIGH = {
            "grandtotal", "finalamount", "totalamount", "payableamount",
            "amountpayable", "netamount", "invoicetotal", "finalpayable"
    };
    private static final String[] JSON_AMOUNT_MEDIUM = {
            "total", "amount", "amountpaid", "payable", "billamount", "topay"
    };
    private static final String[] URL_AMOUNT_KEYS = {
            "amount", "amt", "paymentamount", "payamount", "payableamount",
            "txnamount", "totalamount", "grandtotal", "payable"
    };
    private static final String[] MERCHANT_KEYS = {
            "merchant", "merchantname", "pn", "payee", "vendor", "business_name", "name"
    };
    private static final String[] NOTE_KEYS = {
            "note", "tn", "description", "desc", "memo"
    };
    private static final String[] CURRENCY_KEYS = {
            "currency", "currencycode", "cu"
    };
    private static final String[] DATE_KEYS = {
            "date", "transactiondate", "txndate", "billdate", "dt"
    };
    private static final String[] TIME_KEYS = {
            "time", "transactiontime", "txntime", "billtime"
    };
    private static final String[] CATEGORY_KEYS = {
            "category", "expensecategory", "cat"
    };
    private static final String[] PAYMENT_KEYS = {
            "paymentmode", "mode", "method", "payment"
    };
    private static final String[] REFERENCE_KEYS = {
            "tr", "reference", "txnref", "transactionref", "orderid"
    };

    private static final Set<String> KNOWN_AIS = buildKnownAis();
    private static final Map<String, Integer> FIXED_AI_LENGTHS = buildFixedAiLengths();
    private static final Map<String, String> ISO_CURRENCIES = buildIsoCurrencies();

    private QrContentParser() {
    }

    public static String formatName(int format) {
        switch (format) {
            case FORMAT_QR_CODE:
                return "QR Code";
            case FORMAT_DATA_MATRIX:
                return "Data Matrix";
            case FORMAT_UPC_A:
                return "UPC-A";
            case FORMAT_UPC_E:
                return "UPC-E";
            case FORMAT_EAN_8:
                return "EAN-8";
            case FORMAT_EAN_13:
                return "EAN-13";
            case FORMAT_CODE_128:
                return "Code 128";
            case FORMAT_CODE_39:
                return "Code 39";
            case FORMAT_CODE_93:
                return "Code 93";
            case FORMAT_CODABAR:
                return "Codabar";
            case FORMAT_ITF:
                return "ITF";
            case FORMAT_PDF417:
                return "PDF417";
            case FORMAT_AZTEC:
                return "Aztec";
            default:
                return "Barcode";
        }
    }

    public static ScannedExpenseData parseExpenseAmount(String rawQrContent) {
        return parse(detectContentFormat(rawQrContent), rawQrContent);
    }

    private static int detectContentFormat(String rawValue) {
        if (isBlank(rawValue)) {
            return FORMAT_QR_CODE;
        }
        String value = rawValue.trim();
        if (value.startsWith("]d2") || value.startsWith("]e0") || value.startsWith("]C1")
                || value.indexOf('\u001d') >= 0 || value.startsWith("392")
                || value.startsWith("393")) {
            return FORMAT_CODE_128;
        }
        int length = value.length();
        if (isDigits(value) && (length == 8 || length == 13)) {
            return FORMAT_EAN_13;
        }
        if (isDigits(value) && (length == 12 || length == 14)) {
            return FORMAT_UPC_A;
        }
        return FORMAT_QR_CODE;
    }

    public static String formatScannedAmount(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public static ScannedExpenseData parse(int format, String rawValue) {
        ScannedExpenseData result = new ScannedExpenseData();
        result.setBarcodeFormat(formatName(format));
        result.setBarcodeContent(rawValue);
        result.setStatus(ScannedExpenseData.Status.UNSUPPORTED);
        if (isBlank(rawValue)) {
            return result;
        }
        String value = rawValue.trim();
        if (value.length() > MAX_PAYLOAD_LENGTH) {
            result.setNote("The code contents are too large to read safely.");
            return result;
        }
        try {
            if (isUpi(value)) {
                parseUpi(value, result);
            } else if (looksLikeEmv(value)) {
                parseEmv(value, result);
            } else if (looksLikeJson(value)) {
                parseJson(value, result);
            } else if (isHttpUrl(value)) {
                parseUrl(value, result);
            } else if (isGs1(format, value)) {
                parseGs1(value, result);
            } else {
                parsePlainText(value, result);
                if (isOneDimensional(format) && isDigits(value) && value.length() >= 8) {
                    result.setPayloadType("Barcode");
                    result.setProductName(value);
                }
            }
        } catch (RuntimeException e) {
            result.setAmount(null);
            result.setAmountCandidates(new ArrayList<String>());
            result.setStatus(ScannedExpenseData.Status.UNSUPPORTED);
            result.setNote("The code was read but its contents could not be interpreted.");
        }
        enrich(result);
        return result;
    }

    private static boolean isUpi(String value) {
        return value.regionMatches(true, 0, "upi:", 0, 4);
    }

    private static boolean isHttpUrl(String value) {
        Matcher matcher = SCHEME.matcher(value);
        if (!matcher.find()) {
            return false;
        }
        String scheme = matcher.group(1).toLowerCase(Locale.US);
        return "http".equals(scheme) || "https".equals(scheme);
    }

    private static boolean looksLikeJson(String value) {
        return value.startsWith("{") || value.startsWith("[");
    }

    private static void parseUpi(String value, ScannedExpenseData result) {
        Map<String, String> fields = parseQuery(value);
        result.setPayloadType("UPI");
        result.setPaymentMode("UPI");
        result.setMerchantName(firstValue(fields, MERCHANT_KEYS));
        result.setNote(firstValue(fields, NOTE_KEYS));
        result.setTransactionReference(firstValue(fields, REFERENCE_KEYS));
        result.setCurrency(normalizeCurrency(firstValue(fields, CURRENCY_KEYS)));
        if (result.getCurrency() == null) {
            result.setCurrency("INR");
        }
        result.setCategory(suggestCategory(joinNotes(result.getMerchantName(), result.getNote())));
        String amountValue = firstValue(fields, "am", "amount", "amt", "txnamount");
        String amountField = fields.get("am") != null ? "UPI am field" : "UPI amount field";
        applyExplicitAmount(parseAmountStrict(amountValue), amountField,
                ScannedExpenseData.Confidence.HIGH, result);
    }

    private static boolean looksLikeEmv(String value) {
        if (value.length() < 20 || !isAscii(value)) {
            return false;
        }
        Map<String, String> tlv = parseTlv(value);
        if (tlv == null || !"01".equals(tlv.get("00"))) {
            return false;
        }
        for (String tag : tlv.keySet()) {
            if (tag.length() == 2 && Character.isDigit(tag.charAt(0)) && tag.charAt(0) >= '2'
                    && tag.charAt(0) <= '5' && Character.isDigit(tag.charAt(1))) {
                return true;
            }
        }
        return tlv.containsKey("02");
    }

    private static void parseEmv(String value, ScannedExpenseData result) {
        Map<String, String> tlv = parseTlv(value);
        if (tlv == null) {
            result.setStatus(ScannedExpenseData.Status.UNSUPPORTED);
            return;
        }
        result.setPayloadType("EMVCo / Bharat QR");
        result.setMerchantName(firstNonBlank(tlv.get("59"), nestedValue(tlv, "02")));
        result.setTransactionReference(nestedValue(tlv, "05"));
        result.setCurrency(normalizeCurrencyCode(tlv.get("53")));
        String vpa = findVpa(tlv);
        if (vpa != null || result.getMerchantName() != null) {
            result.setPaymentMode("UPI");
        }
        String city = firstNonBlank(tlv.get("60"), tlv.get("58"));
        String mcc = tlv.get("52");
        result.setCategory(suggestCategory(joinNotes(result.getMerchantName(), city, mcc)));
        applyExplicitAmount(parseAmountStrict(tlv.get("54")), "EMVCo tag 54",
                ScannedExpenseData.Confidence.HIGH, result);
    }

    private static Map<String, String> parseTlv(String value) {
        Map<String, String> fields = new HashMap<>();
        int index = 0;
        while (index + 4 <= value.length()) {
            String tag = value.substring(index, index + 2);
            String lengthText = value.substring(index + 2, index + 4);
            if (!isDigits(tag) || !isDigits(lengthText)) {
                return null;
            }
            index += 4;
            int length;
            try {
                length = Integer.parseInt(lengthText);
            } catch (NumberFormatException e) {
                return null;
            }
            if (length < 0 || index + length > value.length()) {
                return null;
            }
            fields.put(tag, value.substring(index, index + length));
            index += length;
            if ("63".equals(tag)) {
                break;
            }
        }
        return index == value.length() || fields.containsKey("63") ? fields : null;
    }

    private static String nestedValue(Map<String, String> tlv, String nestedTag) {
        for (String tag : tlv.keySet()) {
            if (tag.length() != 2 || tag.charAt(0) < '2' || tag.charAt(0) > '9') {
                continue;
            }
            Map<String, String> nested = parseTlv(tlv.get(tag));
            if (nested != null && nested.get(nestedTag) != null) {
                return nested.get(nestedTag);
            }
        }
        return null;
    }

    private static String findVpa(Map<String, String> tlv) {
        for (String tag : tlv.keySet()) {
            if (tag.length() != 2 || tag.charAt(0) < '2' || tag.charAt(0) > '5') {
                continue;
            }
            Map<String, String> nested = parseTlv(tlv.get(tag));
            if (nested == null) {
                continue;
            }
            for (String value : nested.values()) {
                if (value.contains("@") && value.length() <= 80 && !value.contains(" ")) {
                    return value;
                }
            }
        }
        return null;
    }

    private static void parseJson(String value, ScannedExpenseData result) {
        Map<String, String> fields = new JsonReader(value).read();
        result.setPayloadType("JSON");
        result.setMerchantName(firstValue(fields, MERCHANT_KEYS));
        result.setNote(firstValue(fields, NOTE_KEYS));
        result.setCurrency(normalizeCurrency(firstValue(fields, CURRENCY_KEYS)));
        result.setDate(normalizeDate(firstValue(fields, DATE_KEYS)));
        result.setTime(normalizeTime(firstValue(fields, TIME_KEYS)));
        result.setCategory(normalizeCategory(firstValue(fields, CATEGORY_KEYS)));
        result.setPaymentMode(normalizePaymentMode(firstValue(fields, PAYMENT_KEYS)));
        List<Candidate> candidates = new ArrayList<>();
        addJsonCandidates(fields, JSON_AMOUNT_HIGH, 3, candidates);
        addJsonCandidates(fields, JSON_AMOUNT_MEDIUM, 2, candidates);
        String source = firstKeyPresent(fields, JSON_AMOUNT_HIGH);
        if (source == null) {
            source = firstKeyPresent(fields, JSON_AMOUNT_MEDIUM);
        }
        applyCandidates(candidates, source == null ? "JSON amount field" : "JSON " + source,
                ScannedExpenseData.Confidence.HIGH, result);
    }

    private static void addJsonCandidates(Map<String, String> fields, String[] keys,
                                          int priority, List<Candidate> candidates) {
        for (String key : keys) {
            String raw = lookup(fields, key);
            Double amount = parseAmountStrict(raw);
            if (amount != null) {
                candidates.add(new Candidate(amount, priority, "JSON " + key));
            }
        }
    }

    private static String firstKeyPresent(Map<String, String> fields, String[] keys) {
        for (String key : keys) {
            if (lookup(fields, key) != null) {
                return key;
            }
        }
        return null;
    }

    private static void parseUrl(String value, ScannedExpenseData result) {
        Map<String, String> fields = parseQuery(value);
        result.setPayloadType("URL");
        result.setMerchantName(firstValue(fields, MERCHANT_KEYS));
        result.setNote(firstValue(fields, NOTE_KEYS));
        result.setCurrency(normalizeCurrency(firstValue(fields, CURRENCY_KEYS)));
        result.setCategory(normalizeCategory(firstValue(fields, CATEGORY_KEYS)));
        String amountText = firstValue(fields, URL_AMOUNT_KEYS);
        applyExplicitAmount(parseAmountStrict(amountText), "URL payment amount parameter",
                ScannedExpenseData.Confidence.HIGH, result);
    }

    private static boolean isGs1(int format, String value) {
        if (value.startsWith("]d2") || value.startsWith("]e0") || value.startsWith("]C1")
                || value.indexOf('\u001d') >= 0) {
            return true;
        }
        if (!isOneDimensional(format)) {
            return false;
        }
        if (value.length() >= 16 && value.startsWith("01")) {
            return isDigits(value.substring(2, 16));
        }
        if (value.length() >= 6 && (value.startsWith("392") || value.startsWith("393"))) {
            return true;
        }
        return false;
    }

    private static boolean isOneDimensional(int format) {
        return format == FORMAT_EAN_13 || format == FORMAT_EAN_8 || format == FORMAT_UPC_A
                || format == FORMAT_UPC_E || format == FORMAT_CODE_128
                || format == FORMAT_CODE_39 || format == FORMAT_CODE_93
                || format == FORMAT_CODABAR || format == FORMAT_ITF;
    }

    private static void parseGs1(String value, ScannedExpenseData result) {
        String data = value.replace("]d2", "").replace("]e0", "").replace("]C1", "")
                .replace("\u001d", "");
        result.setPayloadType("GS1");
        result.setPaymentMode(null);
        List<Candidate> candidates = new ArrayList<>();
        String product = null;
        String reference = null;
        int index = 0;
        while (index < data.length()) {
            String ai = null;
            for (int length = 4; length >= 2; length--) {
                if (index + length <= data.length()
                        && KNOWN_AIS.contains(data.substring(index, index + length))) {
                    ai = data.substring(index, index + length);
                    break;
                }
            }
            if (ai == null) {
                break;
            }
            index += ai.length();
            int end = findAiEnd(data, index, ai);
            if (end <= index || end > data.length()) {
                break;
            }
            String field = data.substring(index, end);
            index = end;
            if ("01".equals(ai) || "02".equals(ai)) {
                if (isDigits(field)) {
                    product = field;
                }
            } else if ("10".equals(ai) || "21".equals(ai)) {
                reference = field;
            } else if (ai.startsWith("392") || ai.startsWith("393")) {
                String currencyText = null;
                if (ai.startsWith("393") && field.length() > 3) {
                    currencyText = field.substring(0, 3);
                    field = field.substring(3);
                }
                int decimals = Character.getNumericValue(ai.charAt(3));
                Double amount = parseImpliedAmount(field, decimals);
                if (amount != null) {
                    candidates.add(new Candidate(amount, 3, "GS1 AI " + ai));
                    if (currencyText != null) {
                        result.setCurrency(normalizeCurrencyCode(currencyText));
                    }
                }
            }
        }
        if (product == null && isDigits(data) && data.length() >= 8) {
            product = data;
        }
        result.setProductName(product);
        result.setTransactionReference(reference);
        result.setCategory(suggestCategory(joinNotes(product, reference)));
        applyCandidates(candidates, candidates.isEmpty() ? null : candidates.get(0).source,
                ScannedExpenseData.Confidence.MEDIUM, result);
    }

    private static int findAiEnd(String data, int from, String ai) {
        Integer fixed = FIXED_AI_LENGTHS.get(ai);
        if (fixed != null && from + fixed <= data.length()) {
            return from + fixed;
        }
        int separator = data.indexOf('\u001d', from);
        if (ai.startsWith("392") || ai.startsWith("393")) {
            return separator >= 0 ? separator : data.length();
        }
        int limit = separator >= 0 ? separator : data.length();
        for (int i = from + 1; i < limit; i++) {
            for (int length = 4; length >= 2; length--) {
                if (i + length <= limit && KNOWN_AIS.contains(data.substring(i, i + length))) {
                    return i;
                }
            }
        }
        return limit;
    }

    private static void parsePlainText(String value, ScannedExpenseData result) {
        result.setPayloadType("Plain text");
        String[] lines = value.split("\\r?\\n");
        if (lines.length > 0) {
            String first = lines[0].trim();
            if (first.length() >= 3 && first.length() <= 60 && !isDigits(first)
                    && !EXCLUDE_LABEL.matcher(first).find() && !isHttpUrl(first)
                    && !first.contains("@")) {
                result.setMerchantName(first);
            }
        }
        result.setDate(normalizeDate(value));
        result.setTime(normalizeTime(value));
        result.setCurrency(detectCurrency(value));
        result.setCategory(suggestCategory(value));
        List<Candidate> candidates = new ArrayList<>();
        for (String line : lines) {
            boolean excluded = EXCLUDE_LABEL.matcher(line).find();
            if (!excluded) {
                Matcher labelled = AMOUNT_LABEL.matcher(line);
                while (labelled.find()) {
                    Double amount = parseAmountStrict(labelled.group(3));
                    if (amount != null) {
                        int priority = labelPriority(labelled.group(1));
                        candidates.add(new Candidate(amount, priority,
                                "Text label: " + labelled.group(1).trim()));
                    }
                }
            }
            if (candidates.isEmpty()) {
                Matcher before = CURRENCY_BEFORE.matcher(line);
                while (before.find()) {
                    Double amount = parseAmountStrict(before.group(1));
                    if (amount != null) {
                        candidates.add(new Candidate(amount, 1, "Currency amount in text"));
                    }
                }
                Matcher after = CURRENCY_AFTER.matcher(line);
                while (after.find()) {
                    Double amount = parseAmountStrict(after.group(1));
                    if (amount != null) {
                        candidates.add(new Candidate(amount, 1, "Currency amount in text"));
                    }
                }
            }
        }
        applyCandidates(candidates, null, ScannedExpenseData.Confidence.MEDIUM, result);
    }

    private static void enrich(ScannedExpenseData result) {
        if (result.getCategory() == null) {
            String suggested = suggestCategory(joinNotes(result.getMerchantName(),
                    result.getNote(), result.getBarcodeContent()));
            result.setCategory(suggested == null ? CategoryUtils.OTHER : suggested);
        }
        if (result.getDate() == null && result.getBarcodeContent() != null) {
            result.setDate(normalizeDate(result.getBarcodeContent()));
        }
        if (result.getTime() == null && result.getBarcodeContent() != null) {
            result.setTime(normalizeTime(result.getBarcodeContent()));
        }
        String note = result.getNote();
        if (isBlank(note)) {
            note = joinNotes(result.getMerchantName(), result.getProductName(),
                    result.getTransactionReference());
        }
        if (isBlank(note) && ("Plain text".equals(result.getPayloadType())
                || "Barcode".equals(result.getPayloadType()))) {
            note = "Barcode (" + result.getBarcodeFormat() + "): "
                    + truncate(result.getBarcodeContent(), 60);
        }
        result.setNote(note == null ? null : truncate(note, 200));
    }

    private static void applyExplicitAmount(Double amount, String source,
                                            ScannedExpenseData.Confidence confidence,
                                            ScannedExpenseData result) {
        List<Candidate> candidates = new ArrayList<>();
        if (amount != null) {
            candidates.add(new Candidate(amount, 3, source));
        }
        applyCandidates(candidates, source, confidence, result);
    }

    private static void applyCandidates(List<Candidate> candidates, String defaultSource,
                                        ScannedExpenseData.Confidence confidence,
                                        ScannedExpenseData result) {
        if (candidates == null || candidates.isEmpty()) {
            result.setStatus(ScannedExpenseData.Status.PARTIAL);
            result.setAmount(null);
            result.setAmountConfidence(ScannedExpenseData.Confidence.NONE);
            return;
        }
        int bestPriority = -1;
        for (Candidate candidate : candidates) {
            bestPriority = Math.max(bestPriority, candidate.priority);
        }
        List<Candidate> best = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (candidate.priority == bestPriority) {
                best.add(candidate);
            }
        }
        List<Candidate> distinct = distinctCandidates(best);
        if (distinct.size() == 1) {
            Candidate winner = distinct.get(0);
            result.setAmount(winner.amount);
            result.setAmountSource(winner.source);
            result.setAmountConfidence(confidence);
            result.setStatus(ScannedExpenseData.Status.CONFIRMED);
            return;
        }
        result.setAmount(null);
        result.setAmountConfidence(ScannedExpenseData.Confidence.LOW);
        result.setStatus(ScannedExpenseData.Status.AMBIGUOUS);
        List<String> options = new ArrayList<>();
        for (Candidate candidate : distinct) {
            options.add(String.format(Locale.US, "%.2f", candidate.amount));
        }
        result.setAmountCandidates(options);
        result.setNote(joinNotes(result.getNote(), "Multiple amounts found - choose one"));
    }

    private static List<Candidate> distinctCandidates(List<Candidate> candidates) {
        List<Candidate> distinct = new ArrayList<>();
        for (Candidate candidate : candidates) {
            boolean duplicate = false;
            for (Candidate existing : distinct) {
                if (Math.abs(existing.amount - candidate.amount) < 0.005d) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate) {
                distinct.add(candidate);
            }
        }
        return distinct;
    }

    public static Double parseAmountStrict(String rawValue) {
        if (isBlank(rawValue)) {
            return null;
        }
        String text = rawValue.trim();
        if (text.length() > 40) {
            return null;
        }
        text = text.replace("₹", "").replace(",", "")
                .replaceAll("(?i)(rs\\.?|rupees|inr)", "")
                .replaceAll("\\s+", "");
        if (!text.matches("\\d+(?:\\.\\d+)?")) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(text).stripTrailingZeros();
            if (value.scale() > 2 || value.signum() <= 0
                    || value.compareTo(BigDecimal.valueOf(MAX_AMOUNT)) > 0) {
                return null;
            }
            return value.doubleValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseImpliedAmount(String digits, int decimals) {
        if (isBlank(digits) || !isDigits(digits) || digits.length() > 15) {
            return null;
        }
        StringBuilder builder = new StringBuilder(digits);
        while (builder.length() < decimals + 1) {
            builder.insert(0, '0');
        }
        if (decimals > 0) {
            builder.insert(builder.length() - decimals, '.');
        }
        return parseAmountStrict(builder.toString());
    }

    private static Map<String, String> parseQuery(String value) {
        Map<String, String> fields = new HashMap<>();
        int start = value.indexOf('?');
        if (start < 0) {
            return fields;
        }
        int end = value.indexOf('#', start);
        String query = end >= 0 ? value.substring(start + 1, end) : value.substring(start + 1);
        for (String pair : query.split("&")) {
            int equals = pair.indexOf('=');
            if (equals <= 0) {
                continue;
            }
            try {
                String key = URLDecoder.decode(pair.substring(0, equals), "UTF-8")
                        .toLowerCase(Locale.US).trim();
                String decoded = URLDecoder.decode(pair.substring(equals + 1), "UTF-8").trim();
                if (!key.isEmpty() && !decoded.isEmpty()) {
                    fields.put(key, decoded);
                }
            } catch (Exception ignored) {
            }
        }
        return fields;
    }

    private static String firstValue(Map<String, String> fields, String... keys) {
        for (String key : keys) {
            String value = lookup(fields, key);
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static String lookup(Map<String, String> fields, String key) {
        String direct = fields.get(key);
        if (direct != null) {
            return direct;
        }
        for (Map.Entry<String, String> entry : fields.entrySet()) {
            if (entry.getKey().endsWith("." + key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }

    public static String normalizeDate(String value) {
        if (isBlank(value)) {
            return null;
        }
        Matcher ymd = DATE_YMD.matcher(value);
        if (ymd.find()) {
            return buildDate(ymd.group(1), ymd.group(2), ymd.group(3));
        }
        Matcher dmy = DATE_DMY_Y.matcher(value);
        if (dmy.find()) {
            return buildDate(dmy.group(3), dmy.group(2), dmy.group(1));
        }
        Matcher dmyShort = DATE_DMY_YY.matcher(value);
        if (dmyShort.find()) {
            return buildDate(dmyShort.group(3), dmyShort.group(2), dmyShort.group(1));
        }
        return null;
    }

    private static String buildDate(String yearValue, String monthValue, String dayValue) {
        if (isBlank(yearValue) || isBlank(monthValue) || isBlank(dayValue)) {
            return null;
        }
        int year;
        try {
            year = Integer.parseInt(yearValue.trim());
            if (year < 100) {
                year += year >= 70 ? 1900 : 2000;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        int month;
        int day;
        try {
            month = Integer.parseInt(monthValue.trim());
            day = Integer.parseInt(dayValue.trim());
        } catch (NumberFormatException e) {
            return null;
        }
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        if (year < 2000 || year > currentYear + 1 || month < 1 || month > 12
                || day < 1 || day > 31) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        format.setLenient(false);
        try {
            String normalized = year + "-" + pad(month) + "-" + pad(day);
            format.parse(normalized);
            return normalized;
        } catch (ParseException e) {
            return null;
        }
    }

    public static String normalizeTime(String value) {
        if (isBlank(value)) {
            return null;
        }
        Matcher matcher = TIME_PATTERN.matcher(value);
        if (!matcher.find()) {
            return null;
        }
        int hour;
        int minute;
        try {
            hour = Integer.parseInt(matcher.group(1));
            minute = Integer.parseInt(matcher.group(2));
        } catch (NumberFormatException e) {
            return null;
        }
        String meridiem = matcher.group(3);
        if (meridiem != null) {
            boolean pm = "pm".equalsIgnoreCase(meridiem);
            if (hour == 12) {
                hour = pm ? 12 : 0;
            } else if (pm) {
                hour += 12;
            }
        }
        if (hour > 23 || minute > 59) {
            return null;
        }
        return pad(hour) + ":" + pad(minute);
    }

    public static String normalizeCurrency(String value) {
        if (isBlank(value)) {
            return null;
        }
        String text = value.trim().toLowerCase(Locale.US);
        if (text.contains("₹") || text.startsWith("rs") || text.contains("rupee")
                || text.equals("inr") || text.equals("356")) {
            return "INR";
        }
        if (text.matches("[a-z]{3}")) {
            return text.toUpperCase(Locale.US);
        }
        if (text.matches("\\d{3}")) {
            return normalizeCurrencyCode(text);
        }
        return null;
    }

    private static String normalizeCurrencyCode(String value) {
        if (isBlank(value)) {
            return null;
        }
        String code = value.trim();
        if (code.matches("\\d{3}")) {
            return ISO_CURRENCIES.get(code);
        }
        return normalizeCurrency(code);
    }

    private static String detectCurrency(String value) {
        String lower = value.toLowerCase(Locale.US);
        if (lower.contains("₹") || lower.matches("(?s).*\\brs\\.?\\b.*")
                || lower.contains("rupee") || lower.matches("(?s).*\\binr\\b.*")) {
            return "INR";
        }
        if (lower.contains("$") || lower.matches("(?s).*\\busd\\b.*")) {
            return "USD";
        }
        if (lower.contains("€") || lower.matches("(?s).*\\beur\\b.*")) {
            return "EUR";
        }
        return null;
    }

    private static int labelPriority(String label) {
        String value = label.toLowerCase(Locale.US).replaceAll("\\s+", " ").trim();
        if (value.contains("grand total") || value.contains("final")
                || value.contains("payable") || value.contains("net amount")
                || value.contains("invoice total")) {
            return 3;
        }
        if (value.contains("total") || value.contains("bill amount")
                || value.contains("due") || value.contains("paid")) {
            return 2;
        }
        return 1;
    }

    private static String normalizeCategory(String value) {
        if (isBlank(value)) {
            return null;
        }
        String cleaned = value.trim();
        String capitalized = cleaned.substring(0, 1).toUpperCase(Locale.US)
                + cleaned.substring(1).toLowerCase(Locale.US);
        String normalized = CategoryUtils.normalize(capitalized);
        return CategoryUtils.OTHER.equals(normalized) ? null : normalized;
    }

    private static String normalizePaymentMode(String value) {
        if (isBlank(value)) {
            return null;
        }
        String mode = value.toLowerCase(Locale.US);
        if (containsAny(mode, "upi", "phonepe", "phone pe", "gpay", "google pay", "paytm")) {
            return "UPI";
        }
        if (containsAny(mode, "card", "visa", "master", "credit", "debit")) {
            return "Card";
        }
        if (mode.contains("cash")) {
            return "Cash";
        }
        return null;
    }

    private static String suggestCategory(String text) {
        if (isBlank(text)) {
            return null;
        }
        String value = text.toLowerCase(Locale.US);
        if (containsAny(value, "restaurant", "cafe", "coffee", "hotel", "kitchen", "pizza",
                "burger", "bakery", "grocer", "supermarket", "food", "dhaba", "canteen",
                "swiggy", "zomato", "dominos")) {
            return CategoryUtils.FOOD;
        }
        if (containsAny(value, "petrol", "diesel", "fuel", "uber", "ola", "taxi", "cab",
                "bus", "train", "railway", "airline", "flight", "metro", "parking", "toll")) {
            return CategoryUtils.TRAVEL;
        }
        if (containsAny(value, "book", "stationery", "publisher", "library", "notebook")) {
            return CategoryUtils.BOOKS;
        }
        if (containsAny(value, "recharge", "prepaid", "postpaid", "airtel", "jio",
                "broadband")) {
            return CategoryUtils.RECHARGE;
        }
        return null;
    }

    private static boolean containsAny(String value, String... words) {
        for (String word : words) {
            if (value.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static String joinNotes(String... values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (isBlank(value)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(" - ");
            }
            builder.append(value.trim());
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private static String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isDigits(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < '0' || value.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    private static boolean isAscii(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) > 127) {
                return false;
            }
        }
        return true;
    }

    private static String pad(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private static Set<String> buildKnownAis() {
        Set<String> ais = new HashSet<>();
        String[] fixed = {"00", "01", "02", "11", "12", "13", "15", "17", "20", "31", "32",
                "33", "34", "35", "36", "10", "21", "22", "240", "241", "242", "243",
                "250", "251", "255", "400", "401", "402", "403", "410", "411", "412",
                "413", "414", "415", "416", "417", "420", "421", "422", "426",
                "8001", "8002", "8003", "8004", "8005", "8018", "8020", "8100", "8101",
                "8102"};
        ais.addAll(Arrays.asList(fixed));
        for (int i = 0; i <= 9; i++) {
            ais.add("392" + i);
            ais.add("393" + i);
        }
        for (int i = 1; i <= 20; i++) {
            ais.add("70" + pad(i));
        }
        return ais;
    }

    private static Map<String, Integer> buildFixedAiLengths() {
        Map<String, Integer> lengths = new HashMap<>();
        String[] eighteen = {"00"};
        String[] fourteen = {"01", "02"};
        String[] six = {"11", "12", "13", "15", "17", "31", "32", "33", "34", "35", "36"};
        String[] two = {"20"};
        for (String ai : eighteen) {
            lengths.put(ai, 18);
        }
        for (String ai : fourteen) {
            lengths.put(ai, 14);
        }
        for (String ai : six) {
            lengths.put(ai, 6);
        }
        for (String ai : two) {
            lengths.put(ai, 2);
        }
        return lengths;
    }

    private static Map<String, String> buildIsoCurrencies() {
        Map<String, String> currencies = new HashMap<>();
        currencies.put("356", "INR");
        currencies.put("840", "USD");
        currencies.put("978", "EUR");
        currencies.put("392", "JPY");
        currencies.put("826", "GBP");
        currencies.put("360", "IDR");
        currencies.put("764", "THB");
        currencies.put("702", "SGD");
        currencies.put("036", "AUD");
        currencies.put("124", "CAD");
        return currencies;
    }

    private static final class Candidate {
        final double amount;
        final int priority;
        final String source;

        Candidate(double amount, int priority, String source) {
            this.amount = amount;
            this.priority = priority;
            this.source = source;
        }
    }

    private static final class JsonReader {
        private final String text;
        private int index;
        private int depth;

        JsonReader(String text) {
            this.text = text;
        }

        Map<String, String> read() {
            Map<String, String> values = new HashMap<>();
            readObject("", values);
            return values;
        }

        private void readObject(String prefix, Map<String, String> values) {
            if (++depth > 4) {
                throw new IllegalArgumentException("JSON nested too deeply");
            }
            skipWhitespace();
            expect('{');
            skipWhitespace();
            if (peek('}')) {
                index++;
                depth--;
                return;
            }
            while (index < text.length()) {
                skipWhitespace();
                String key = readString().toLowerCase(Locale.US);
                skipWhitespace();
                expect(':');
                skipWhitespace();
                if (peek('{')) {
                    readObject(prefix + key + ".", values);
                } else if (peek('[')) {
                    skipArray();
                } else if (peek('"')) {
                    values.put(prefix + key, readString());
                } else {
                    values.put(prefix + key, readToken());
                }
                skipWhitespace();
                if (peek(',')) {
                    index++;
                    continue;
                }
                expect('}');
                break;
            }
            depth--;
        }

        private String readString() {
            expect('"');
            StringBuilder builder = new StringBuilder();
            while (index < text.length()) {
                char current = text.charAt(index++);
                if (current == '"') {
                    return builder.toString();
                }
                if (current == '\\' && index < text.length()) {
                    char escaped = text.charAt(index++);
                    switch (escaped) {
                        case 'n':
                            builder.append('\n');
                            break;
                        case 'r':
                            builder.append('\r');
                            break;
                        case 't':
                            builder.append('\t');
                            break;
                        case 'b':
                            builder.append('\b');
                            break;
                        case 'f':
                            builder.append('\f');
                            break;
                        case 'u':
                            if (index + 4 <= text.length()) {
                                try {
                                    builder.append((char) Integer.parseInt(
                                            text.substring(index, index + 4), 16));
                                    index += 4;
                                } catch (NumberFormatException e) {
                                    builder.append('?');
                                }
                            }
                            break;
                        default:
                            builder.append(escaped);
                            break;
                    }
                } else {
                    builder.append(current);
                }
            }
            throw new IllegalArgumentException("Unterminated JSON string");
        }

        private String readToken() {
            int start = index;
            while (index < text.length()) {
                char current = text.charAt(index);
                if (current == ',' || current == '}' || Character.isWhitespace(current)) {
                    break;
                }
                index++;
            }
            if (start == index) {
                throw new IllegalArgumentException("Missing JSON value");
            }
            return text.substring(start, index);
        }

        private void skipArray() {
            expect('[');
            int nesting = 1;
            boolean inString = false;
            while (index < text.length() && nesting > 0) {
                char current = text.charAt(index++);
                if (current == '\\' && inString && index < text.length()) {
                    index++;
                } else if (current == '"') {
                    inString = !inString;
                } else if (!inString && current == '[') {
                    nesting++;
                } else if (!inString && current == ']') {
                    nesting--;
                }
            }
            if (nesting != 0) {
                throw new IllegalArgumentException("Unterminated JSON array");
            }
        }

        private void skipWhitespace() {
            while (index < text.length() && Character.isWhitespace(text.charAt(index))) {
                index++;
            }
        }

        private boolean peek(char expected) {
            return index < text.length() && text.charAt(index) == expected;
        }

        private void expect(char expected) {
            skipWhitespace();
            if (!peek(expected)) {
                throw new IllegalArgumentException("Malformed JSON");
            }
            index++;
        }
    }
}
