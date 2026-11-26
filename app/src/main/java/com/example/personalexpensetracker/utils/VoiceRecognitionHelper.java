package com.example.personalexpensetracker.utils;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.TextUtils;

import com.example.personalexpensetracker.R;

import java.util.ArrayList;
import java.util.Locale;

public final class VoiceRecognitionHelper {

    public static final String PREFERRED_LANGUAGE = "en-IN";
    private static final String FALLBACK_LANGUAGE = "en-US";

    private VoiceRecognitionHelper() {
    }

    public interface LanguageCallback {
        void onLanguageResolved(String languageTag, boolean supportedLanguagesAvailable);
    }

    public static boolean isAvailable(Context context) {
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .resolveActivity(context.getPackageManager()) != null;
    }

    public static void resolveLanguage(Context context, LanguageCallback callback) {
        Intent detailsIntent = new Intent(RecognizerIntent.ACTION_GET_LANGUAGE_DETAILS);
        detailsIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, PREFERRED_LANGUAGE);
        try {
            context.sendOrderedBroadcast(detailsIntent, null, new BroadcastReceiver() {
                @Override
                public void onReceive(Context receiverContext, Intent intent) {
                    Bundle details = getResultExtras(true);
                    callback.onLanguageResolved(chooseLanguage(details), hasSupportedLanguages(details));
                }
            }, null, Activity.RESULT_OK, null, null);
        } catch (RuntimeException e) {
            callback.onLanguageResolved(PREFERRED_LANGUAGE, false);
        }
    }

    public static Intent createIntent(Context context, String languageTag) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                context.getString(R.string.voice_prompt));
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        return intent;
    }

    public static String bestResult(Intent data) {
        if (data == null) {
            return null;
        }
        ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (results == null) {
            return null;
        }
        for (String result : results) {
            if (result != null && !result.trim().isEmpty()) {
                return result.trim();
            }
        }
        return null;
    }

    public static int messageResForResultCode(int resultCode) {
        if (resultCode == RecognizerIntent.RESULT_NO_MATCH) {
            return R.string.voice_error_no_match;
        }
        if (resultCode == RecognizerIntent.RESULT_NETWORK_ERROR) {
            return R.string.voice_error_network;
        }
        if (resultCode == RecognizerIntent.RESULT_AUDIO_ERROR) {
            return R.string.voice_error_audio;
        }
        if (resultCode == RecognizerIntent.RESULT_CLIENT_ERROR
                || resultCode == RecognizerIntent.RESULT_SERVER_ERROR) {
            return R.string.voice_error_service;
        }
        return 0;
    }

    private static boolean hasSupportedLanguages(Bundle details) {
        return details != null
                && details.getStringArrayList(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES) != null
                && !details.getStringArrayList(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES).isEmpty();
    }

    private static String chooseLanguage(Bundle details) {
        ArrayList<String> supported = details == null
                ? null : details.getStringArrayList(RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES);
        if (supported == null || supported.isEmpty()) {
            return PREFERRED_LANGUAGE;
        }
        if (containsLanguage(supported, PREFERRED_LANGUAGE)) {
            return PREFERRED_LANGUAGE;
        }
        if (containsLanguage(supported, FALLBACK_LANGUAGE)) {
            return FALLBACK_LANGUAGE;
        }
        for (String language : supported) {
            if (!TextUtils.isEmpty(language)
                    && normalize(language).toLowerCase(Locale.US).startsWith("en-")) {
                return language;
            }
        }
        return supported.get(0);
    }

    private static boolean containsLanguage(ArrayList<String> supported, String target) {
        String normalizedTarget = normalize(target);
        for (String language : supported) {
            if (language != null && normalize(language).equalsIgnoreCase(normalizedTarget)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String language) {
        return language == null ? "" : language.trim().replace('_', '-');
    }
}
