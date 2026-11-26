package com.example.personalexpensetracker.utils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class VoiceExpenseParser {

    private static final String AMOUNT_PATTERN = "[0-9][0-9,]*(?:\\.[0-9]{1,2})?";
    private static final String MONTH_PATTERN =
            "january|february|march|april|may|june|july|august|september|sept|october|november|december";
    private static final String SUFFIX_PATTERN = "am|pm|a\\.m\\.|p\\.m\\.";

    private static final Pattern CURRENCY_BEFORE = Pattern.compile(
            "(?:₹|\\brs\\.?|\\brupees?|\\bbucks?)\\s*(" + AMOUNT_PATTERN + ")",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern CURRENCY_AFTER = Pattern.compile(
            "(" + AMOUNT_PATTERN + ")\\s*(?:rupees?|bucks?|rs\\.?)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SCALED_AMOUNT = Pattern.compile(
            "\\b(" + AMOUNT_PATTERN + ")\\s*(k|grand|thousand|lakh|lac|lakhs|lacs)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern AMOUNT_VERB = Pattern.compile(
            "\\b(?:spent|spend|paid|pay|cost|costs|for|amount|total|worth|price|of)\\s+"
                    + "(?:about\\s+|around\\s+|approximately\\s+)?"
                    + "(?:₹\\s*|\\brs\\.?\\s*|\\brupees?\\s+)?(" + AMOUNT_PATTERN + ")",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern STANDALONE_NUMBER = Pattern.compile(
            "\\b(" + AMOUNT_PATTERN + ")\\b");
    private static final Pattern DATE_MONTH_FIRST = Pattern.compile(
            "\\b(" + MONTH_PATTERN + ")\\s+(\\d{1,2})(?:st|nd|rd|th)?"
                    + "(?:,?\\s+((?:19|20)\\d{2}))?\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DATE_DAY_FIRST = Pattern.compile(
            "\\b(\\d{1,2})(?:st|nd|rd|th)?\\s+(?:of\\s+)?(" + MONTH_PATTERN + ")"
                    + "(?:,?\\s+((?:19|20)\\d{2}))?\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern DATE_NUMERIC = Pattern.compile(
            "\\b(\\d{1,2})[/-](\\d{1,2})[/-]((?:19|20)?\\d{2})\\b");
    private static final Pattern TIME_WITH_COLON = Pattern.compile(
            "\\b(\\d{1,2}):(\\d{2})(?:\\s*(" + SUFFIX_PATTERN + "))?",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_SPACED = Pattern.compile(
            "\\b(\\d{1,2})\\s+(\\d{2})\\s*(" + SUFFIX_PATTERN + ")\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_HOUR_ONLY = Pattern.compile(
            "\\b(\\d{1,2})\\s*(" + SUFFIX_PATTERN + ")\\b",
            Pattern.CASE_INSENSITIVE);

    private static final String[] TRAVEL_KEYWORDS = {
            "travel", "travelling", "traveling", "trip", "taxi", "cab", "bus", "train", "metro",
            "fuel", "petrol", "diesel", "uber", "ola", "auto", "flight", "airplane", "plane",
            "parking", "toll", "ticket", "ride"
    };
    private static final String[] FOOD_KEYWORDS = {
            "food", "lunch", "dinner", "breakfast", "brunch", "coffee", "tea", "snack",
            "groceries", "grocery", "restaurant", "cafe", "café", "pizza", "burger",
            "meal", "supermarket", "vegetables", "fruits", "swiggy", "zomato"
    };
    private static final String[] BOOKS_KEYWORDS = {
            "book", "books", "novel", "stationery", "exam", "course", "tuition",
            "library", "notebook", "pen"
    };
    private static final String[] RECHARGE_KEYWORDS = {
            "recharge", "mobile", "phone", "internet", "broadband", "data", "electricity",
            "bill", "netflix", "spotify", "subscription", "dth"
    };
    private static final String[] CASH_KEYWORDS = {"cash", "currency", "notes"};
    private static final String[] UPI_KEYWORDS = {
            "upi", "gpay", "g pay", "google pay", "phonepe", "phone pe", "paytm", "bhim"
    };
    private static final String[] CARD_KEYWORDS = {
            "card", "credit card", "debit card", "visa", "mastercard", "master card"
    };
    private static final String[] NOTE_FILLER = {
            "add", "record", "create", "save", "make", "enter", "expense", "i", "spent", "spend",
            "paid", "pay", "bought", "buy", "purchased", "purchase", "cost", "costs",
            "amount", "total", "worth", "price", "please", "with", "using", "via", "by",
            "for", "of", "on", "a", "an", "the", "some", "rs", "rupee", "rupees", "bucks",
            "payment", "mode", "and", "today", "tonight", "yesterday", "tomorrow", "morning",
            "afternoon", "evening", "night"
    };

    private VoiceExpenseParser() {
    }

    public static Result parse(String transcript) {
        String raw = transcript == null ? "" : transcript.trim().replaceAll("\\s+", " ");
        String text = raw.toLowerCase(Locale.US);
        return new Result(
                parseAmount(text),
                parseCategory(text),
                parsePaymentMode(text),
                parseDate(text),
                parseTime(text),
                parseNote(text));
    }

    private static Double parseAmount(String text) {
        String search = maskForAmount(text);
        List<AmountCandidate> candidates = new ArrayList<>();
        addCandidates(candidates, CURRENCY_BEFORE.matcher(search), 0, 1, false);
        addCandidates(candidates, CURRENCY_AFTER.matcher(search), 1, 1, false);
        addCandidates(candidates, SCALED_AMOUNT.matcher(search), 2, 1, true);
        addCandidates(candidates, AMOUNT_VERB.matcher(search), 3, 1, false);
        addCandidates(candidates, STANDALONE_NUMBER.matcher(search), 4, 1, false);

        AmountCandidate best = null;
        for (AmountCandidate candidate : candidates) {
            if (best == null || candidate.start < best.start
                    || (candidate.start == best.start && candidate.priority < best.priority)) {
                best = candidate;
            }
        }
        return best == null ? null : best.value;
    }

    private static void addCandidates(List<AmountCandidate> candidates, Matcher matcher,
                                      int priority, int group, boolean scaledAmount) {
        while (matcher.find()) {
            Double value = parseAmountValue(matcher.group(group));
            if (value != null) {
                double scale = scaledAmount ? scaleForKeyword(matcher.group(2)) : 1d;
                double scaled = Math.round(value * scale * 100d) / 100d;
                if (scaled > 0d && scaled <= 1_000_000_000d) {
                    candidates.add(new AmountCandidate(matcher.start(), priority, scaled));
                }
            }
        }
    }

    private static Double parseAmountValue(String value) {
        try {
            return Double.parseDouble(value.replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static double scaleForKeyword(String keyword) {
        String value = keyword.toLowerCase(Locale.US);
        if ("lakh".equals(value) || "lac".equals(value)
                || "lakhs".equals(value) || "lacs".equals(value)) {
            return 100_000d;
        }
        return 1_000d;
    }

    private static String maskForAmount(String text) {
        String masked = text.replace("₹", " rs ");
        masked = masked.replaceAll("\\b\\d{1,2}:\\d{2}(?::\\d{2})?\\b", " ");
        masked = masked.replaceAll("\\b\\d{1,2}\\s+\\d{2}\\s*(?:" + SUFFIX_PATTERN + ")\\b", " ");
        masked = masked.replaceAll("\\b\\d{1,2}\\s*(?:" + SUFFIX_PATTERN + ")\\b", " ");
        masked = masked.replaceAll("\\b(?:19|20)\\d{2}\\b", " ");
        masked = masked.replaceAll("\\b\\d{1,2}[/-]\\d{1,2}[/-](?:\\d{2}|\\d{4})\\b", " ");
        masked = DATE_MONTH_FIRST.matcher(masked).replaceAll(" ");
        masked = DATE_DAY_FIRST.matcher(masked).replaceAll(" ");
        return masked;
    }

    private static String parseCategory(String text) {
        if (containsAny(text, TRAVEL_KEYWORDS)) {
            return "Travel";
        }
        if (containsAny(text, FOOD_KEYWORDS)) {
            return "Food";
        }
        if (containsAny(text, BOOKS_KEYWORDS)) {
            return "Books";
        }
        if (containsAny(text, RECHARGE_KEYWORDS)) {
            return "Recharge";
        }
        return null;
    }

    private static String parsePaymentMode(String text) {
        if (containsAny(text, CASH_KEYWORDS)) {
            return "Cash";
        }
        if (containsAny(text, UPI_KEYWORDS)) {
            return "UPI";
        }
        if (containsAny(text, CARD_KEYWORDS)) {
            return "Card";
        }
        return null;
    }

    private static String parseDate(String text) {
        if (containsWord(text, "today") || containsWord(text, "tonight")) {
            return DateUtils.today();
        }
        if (containsWord(text, "yesterday")) {
            return DateUtils.yesterday();
        }
        if (containsWord(text, "tomorrow")) {
            return DateUtils.addDays(DateUtils.today(), 1);
        }

        Matcher monthFirst = DATE_MONTH_FIRST.matcher(text);
        if (monthFirst.find()) {
            String date = buildDate(monthFirst.group(3), monthNumber(monthFirst.group(1)),
                    monthFirst.group(2));
            if (date != null) {
                return date;
            }
        }

        Matcher dayFirst = DATE_DAY_FIRST.matcher(text);
        if (dayFirst.find()) {
            String date = buildDate(dayFirst.group(3), monthNumber(dayFirst.group(2)),
                    dayFirst.group(1));
            if (date != null) {
                return date;
            }
        }

        Matcher numeric = DATE_NUMERIC.matcher(text);
        if (numeric.find()) {
            try {
                String date = buildDate(numeric.group(3),
                        Integer.parseInt(numeric.group(2)), numeric.group(1));
                if (date != null) {
                    return date;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private static String buildDate(String rawYear, int month, String rawDay) {
        if (month < 1 || month > 12) {
            return null;
        }
        try {
            int year = rawYear == null ? Calendar.getInstance().get(Calendar.YEAR)
                    : Integer.parseInt(rawYear);
            if (year < 100) {
                year += year >= 70 ? 1900 : 2000;
            }
            int day = Integer.parseInt(rawDay);
            Calendar calendar = Calendar.getInstance();
            calendar.setLenient(false);
            calendar.clear();
            calendar.set(year, month - 1, day);
            calendar.getTime();
            return String.format(Locale.US, "%04d-%02d-%02d", year, month, day);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static int monthNumber(String rawMonth) {
        String month = rawMonth.toLowerCase(Locale.US);
        if (month.startsWith("jan")) {
            return 1;
        }
        if (month.startsWith("feb")) {
            return 2;
        }
        if (month.startsWith("mar")) {
            return 3;
        }
        if (month.startsWith("apr")) {
            return 4;
        }
        if ("may".equals(month)) {
            return 5;
        }
        if (month.startsWith("jun")) {
            return 6;
        }
        if (month.startsWith("jul")) {
            return 7;
        }
        if (month.startsWith("aug")) {
            return 8;
        }
        if (month.startsWith("sep")) {
            return 9;
        }
        if (month.startsWith("oct")) {
            return 10;
        }
        if (month.startsWith("nov")) {
            return 11;
        }
        if (month.startsWith("dec")) {
            return 12;
        }
        return -1;
    }

    private static String parseTime(String text) {
        Matcher colon = TIME_WITH_COLON.matcher(text);
        if (colon.find()) {
            return normalizeTime(Integer.parseInt(colon.group(1)),
                    Integer.parseInt(colon.group(2)), colon.group(3));
        }

        Matcher spaced = TIME_SPACED.matcher(text);
        if (spaced.find()) {
            return normalizeTime(Integer.parseInt(spaced.group(1)),
                    Integer.parseInt(spaced.group(2)), spaced.group(3));
        }

        Matcher hourOnly = TIME_HOUR_ONLY.matcher(text);
        if (hourOnly.find()) {
            return normalizeTime(Integer.parseInt(hourOnly.group(1)), 0, hourOnly.group(2));
        }

        if (containsWord(text, "noon")) {
            return "12:00";
        }
        if (containsWord(text, "midnight")) {
            return "00:00";
        }
        return null;
    }

    private static String normalizeTime(int hour, int minute, String suffix) {
        if (minute < 0 || minute > 59 || hour < 0 || hour > 23) {
            return null;
        }
        int normalizedHour = hour;
        if (suffix != null) {
            String value = suffix.toLowerCase(Locale.US).replace(".", "");
            if ("pm".equals(value) && normalizedHour < 12) {
                normalizedHour += 12;
            } else if ("am".equals(value) && normalizedHour == 12) {
                normalizedHour = 0;
            }
        }
        return String.format(Locale.US, "%02d:%02d", normalizedHour, minute);
    }

    private static String parseNote(String text) {
        if (text.isEmpty()) {
            return null;
        }
        String note = text.replace("₹", " rs ");
        note = TIME_WITH_COLON.matcher(note).replaceAll(" ");
        note = TIME_SPACED.matcher(note).replaceAll(" ");
        note = TIME_HOUR_ONLY.matcher(note).replaceAll(" ");
        note = DATE_MONTH_FIRST.matcher(note).replaceAll(" ");
        note = DATE_DAY_FIRST.matcher(note).replaceAll(" ");
        note = DATE_NUMERIC.matcher(note).replaceAll(" ");
        note = note.replaceAll("\\b(?:19|20)\\d{2}\\b", " ");
        note = CURRENCY_BEFORE.matcher(note).replaceAll(" ");
        note = CURRENCY_AFTER.matcher(note).replaceAll(" ");
        note = SCALED_AMOUNT.matcher(note).replaceAll(" ");
        note = AMOUNT_VERB.matcher(note).replaceAll(" ");
        note = STANDALONE_NUMBER.matcher(note).replaceAll(" ");
        note = replaceWords(note, CASH_KEYWORDS);
        note = replaceWords(note, UPI_KEYWORDS);
        note = replaceWords(note, CARD_KEYWORDS);
        note = replaceWords(note, NOTE_FILLER);
        note = note.replaceAll("[^\\p{L}\\p{N}\\s'-]", " ");
        note = note.replaceAll("\\s+", " ").trim();
        note = note.replaceAll("^(?:at|to|from|with|using|via|by|on)\\s+", "");
        note = note.replaceAll("\\s+(?:at|to|from|with|using|via|by|on)$", "");
        note = note.trim();
        if (note.isEmpty()) {
            return null;
        }
        return Character.toUpperCase(note.charAt(0)) + note.substring(1);
    }

    private static boolean containsAny(String text, String[] phrases) {
        for (String phrase : phrases) {
            if (boundaryPattern(phrase).matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsWord(String text, String phrase) {
        return boundaryPattern(phrase).matcher(text).find();
    }

    private static String replaceWords(String text, String[] phrases) {
        String result = text;
        for (String phrase : phrases) {
            result = boundaryPattern(phrase).matcher(result).replaceAll(" ");
        }
        return result;
    }

    private static Pattern boundaryPattern(String phrase) {
        String[] parts = phrase.trim().split("\\s+");
        StringBuilder regex = new StringBuilder("(?<![\\p{L}\\p{N}])");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                regex.append("\\s+");
            }
            regex.append(Pattern.quote(parts[i]));
        }
        regex.append("(?![\\p{L}\\p{N}])");
        return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public static final class Result {
        private final Double amount;
        private final String category;
        private final String paymentMode;
        private final String date;
        private final String time;
        private final String note;

        private Result(Double amount, String category, String paymentMode, String date,
                       String time, String note) {
            this.amount = amount;
            this.category = category;
            this.paymentMode = paymentMode;
            this.date = date;
            this.time = time;
            this.note = note;
        }

        public Double getAmount() {
            return amount;
        }

        public String getCategory() {
            return category;
        }

        public String getPaymentMode() {
            return paymentMode;
        }

        public String getDate() {
            return date;
        }

        public String getTime() {
            return time;
        }

        public String getNote() {
            return note;
        }

        public boolean hasAmount() {
            return amount != null;
        }

        public boolean hasCategory() {
            return category != null;
        }

        public boolean hasPaymentMode() {
            return paymentMode != null;
        }
    }

    private static final class AmountCandidate {
        private final int start;
        private final int priority;
        private final double value;

        private AmountCandidate(int start, int priority, double value) {
            this.start = start;
            this.priority = priority;
            this.value = value;
        }
    }
}
