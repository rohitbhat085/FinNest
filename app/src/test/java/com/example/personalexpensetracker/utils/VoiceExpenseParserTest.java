package com.example.personalexpensetracker.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class VoiceExpenseParserTest {

    @Test
    public void tc01_voiceLunchUpiToday() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Lunch 250 rupees by UPI today");

        assertEquals(Double.valueOf(250d), result.getAmount());
        assertEquals("Food", result.getCategory());
        assertEquals("UPI", result.getPaymentMode());
        assertEquals(DateUtils.today(), result.getDate());
        assertNull(result.getTime());
        assertEquals("Lunch", result.getNote());
    }

    @Test
    public void tc02_voiceTaxiYesterdayCardTime() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Taxi 180 by card yesterday at 7 30 pm");

        assertEquals(Double.valueOf(180d), result.getAmount());
        assertEquals("Travel", result.getCategory());
        assertEquals("Card", result.getPaymentMode());
        assertEquals(DateUtils.yesterday(), result.getDate());
        assertEquals("19:30", result.getTime());
        assertEquals("Taxi", result.getNote());
    }

    @Test
    public void tc03_voiceBooksWithoutPaymentMode() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Bought books for 350 rupees");

        assertEquals(Double.valueOf(350d), result.getAmount());
        assertEquals("Books", result.getCategory());
        assertNull(result.getPaymentMode());
        assertFalse(result.hasPaymentMode());
        assertEquals("Books", result.getNote());
    }

    @Test
    public void tc04_voiceRechargePhonePe() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Mobile recharge of 199 using PhonePe");

        assertEquals(Double.valueOf(199d), result.getAmount());
        assertEquals("Recharge", result.getCategory());
        assertEquals("UPI", result.getPaymentMode());
        assertEquals("Mobile recharge", result.getNote());
    }

    @Test
    public void tc05_voiceAmountMissing() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Lunch at cafe with cash");

        assertNull(result.getAmount());
        assertFalse(result.hasAmount());
        assertEquals("Food", result.getCategory());
        assertEquals("Cash", result.getPaymentMode());
        assertEquals("Lunch at cafe", result.getNote());
    }

    @Test
    public void tc06_voiceEmptyTranscript() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse("   ");

        assertNull(result.getAmount());
        assertNull(result.getCategory());
        assertNull(result.getPaymentMode());
        assertNull(result.getDate());
        assertNull(result.getTime());
        assertNull(result.getNote());
    }

    @Test
    public void tc07_voiceCategoryMissing() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Spent 450 at the shop with card");

        assertEquals(Double.valueOf(450d), result.getAmount());
        assertNull(result.getCategory());
        assertEquals("Card", result.getPaymentMode());
    }

    @Test
    public void tc08_voiceScaledAmount() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Petrol 2.5k by card");

        assertEquals(Double.valueOf(2500d), result.getAmount());
        assertEquals("Travel", result.getCategory());
        assertEquals("Card", result.getPaymentMode());
    }

    @Test
    public void tc09_voiceExplicitDate() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Train ticket 500 on 15 March 2026 using UPI");

        assertEquals(Double.valueOf(500d), result.getAmount());
        assertEquals("Travel", result.getCategory());
        assertEquals("UPI", result.getPaymentMode());
        assertEquals("2026-03-15", result.getDate());
    }

    @Test
    public void tc10_voiceRelevantFieldsDetected() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "Coffee 120 rupees at Starbucks with cash");

        assertTrue(result.hasAmount());
        assertTrue(result.hasCategory());
        assertTrue(result.hasPaymentMode());
        assertEquals("Coffee at starbucks", result.getNote());
    }

    @Test
    public void tc01_requestedSentence_lunch() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I spent 150 rupees on lunch.");

        assertEquals(Double.valueOf(150d), result.getAmount());
        assertEquals("Food", result.getCategory());
        assertEquals("Lunch", result.getNote());
    }

    @Test
    public void tc02_requestedSentence_travelling() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I spent 200 rupees on travelling.");

        assertEquals(Double.valueOf(200d), result.getAmount());
        assertEquals("Travel", result.getCategory());
        assertEquals("Travelling", result.getNote());
    }

    @Test
    public void tc03_requestedSentence_book() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I bought a book for 350 rupees.");

        assertEquals(Double.valueOf(350d), result.getAmount());
        assertEquals("Books", result.getCategory());
        assertEquals("Book", result.getNote());
    }

    @Test
    public void tc04_requestedSentence_mobileRecharge() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I spent 500 rupees on mobile recharge.");

        assertEquals(Double.valueOf(500d), result.getAmount());
        assertEquals("Recharge", result.getCategory());
        assertEquals("Mobile recharge", result.getNote());
    }

    @Test
    public void tc05_requestedSentence_petrolUpi() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I paid 100 rupees for petrol using UPI.");

        assertEquals(Double.valueOf(100d), result.getAmount());
        assertEquals("Travel", result.getCategory());
        assertEquals("UPI", result.getPaymentMode());
        assertEquals("Petrol", result.getNote());
    }

    @Test
    public void tc06_requestedSentence_tea() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I spent 75 rupees on tea.");

        assertEquals(Double.valueOf(75d), result.getAmount());
        assertEquals("Food", result.getCategory());
        assertEquals("Tea", result.getNote());
    }

    @Test
    public void tc07_requestedSentence_shopping() {
        VoiceExpenseParser.Result result = VoiceExpenseParser.parse(
                "I spent 1200 rupees on shopping.");

        assertEquals(Double.valueOf(1200d), result.getAmount());
        assertNull(result.getCategory());
        assertEquals("Shopping", result.getNote());
    }
}
