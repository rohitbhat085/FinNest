package com.example.personalexpensetracker.utils;

import com.example.personalexpensetracker.models.ScannedExpenseData;

import java.util.Arrays;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class QrContentParserTest {

    private static final String EMV_QR =
            "00020101021226290112merchant@upi0209ABC Store520454115303356"
                    + "5406250.005802IN5909ABC Store6009BENGALURU62120508ORDER123630404ABCD";

    @Test
    public void tc01_standardUpiWithAmount() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "upi://pay?pa=merchant@upi&pn=ABC%20Store&am=250.00&cu=INR&tn=Food%20Purchase");
        assertEquals(Double.valueOf(250.00d), result.getAmount());
        assertEquals("INR", result.getCurrency());
        assertEquals("UPI", result.getPaymentMode());
        assertEquals(ScannedExpenseData.Status.CONFIRMED, result.getStatus());
        assertEquals("UPI am field", result.getAmountSource());
    }

    @Test
    public void tc01b_centralizedAmountParserPreservesDecimals() {
        ScannedExpenseData result = QrContentParser.parseExpenseAmount(
                "upi://pay?pa=merchant@upi&pn=ABC%20Store&am=250.00&cu=INR&tn=Purchase");
        assertEquals(Double.valueOf(250.00d), result.getAmount());
        assertEquals("250.00", QrContentParser.formatScannedAmount(result.getAmount()));
        assertEquals("1250.50", QrContentParser.formatScannedAmount(1250.50d));
    }

    @Test
    public void tc02_upiWithoutAmountLeavesAmountEmpty() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "upi://pay?pa=merchant@upi&pn=ABC%20Store&cu=INR");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
        assertEquals("ABC Store", result.getMerchantName());
    }

    @Test
    public void tc03_upiMerchantAndNote() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "UPI://PAY?TN=Groceries&AM=450.50&PA=abc@bank&PN=ABC%20Store&TR=TXN908");
        assertEquals(Double.valueOf(450.50d), result.getAmount());
        assertEquals("ABC Store", result.getMerchantName());
        assertEquals("Groceries", result.getNote());
        assertEquals("TXN908", result.getTransactionReference());
    }

    @Test
    public void tc03b_upiAlternateAmountKey() {
        ScannedExpenseData result = QrContentParser.parseExpenseAmount(
                "upi://pay?pa=merchant@upi&amount=1250.50&cu=INR");
        assertEquals(Double.valueOf(1250.50d), result.getAmount());
        assertEquals("1250.50", QrContentParser.formatScannedAmount(result.getAmount()));
    }

    @Test
    public void tc04_emvCoTransactionAmount() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, EMV_QR);
        assertEquals(Double.valueOf(250.00d), result.getAmount());
        assertEquals("EMVCo tag 54", result.getAmountSource());
        assertEquals("INR", result.getCurrency());
        assertEquals("ABC Store", result.getMerchantName());
        assertEquals("ORDER123", result.getTransactionReference());
    }

    @Test
    public void tc04b_emvCoWithoutAmountIsPartial() {
        String payload = EMV_QR.replace("5406250.00", "");
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, payload);
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
    }

    @Test
    public void tc05_jsonAmount() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "{\"merchant\":\"ABC Store\",\"amount\":450.00,\"currency\":\"INR\","
                        + "\"date\":\"2026-11-20\",\"note\":\"Shopping\","
                        + "\"invoiceNumber\":\"INV-99001\"}");
        assertEquals(Double.valueOf(450.00d), result.getAmount());
        assertEquals("ABC Store", result.getMerchantName());
        assertEquals("Shopping", result.getNote());
        assertEquals("2026-11-20", result.getDate());
        assertFalse(result.getNote().contains("INV-99001"));
    }

    @Test
    public void tc05b_jsonIgnoresNonAmountFields() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "{\"phoneNumber\":9876543210,\"invoiceNumber\":\"INV-1\","
                        + "\"productId\":\"P-99\",\"transactionId\":\"TXN-1\"}");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
    }

    @Test
    public void tc06_urlAmountParameter() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "https://example.com/payment?amount=250&currency=INR");
        assertEquals(Double.valueOf(250d), result.getAmount());
        assertEquals("INR", result.getCurrency());
        assertEquals("URL payment amount parameter", result.getAmountSource());
    }

    @Test
    public void tc06b_urlWithoutPaymentParameter() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "https://example.com/product?id=9876543210&phone=9999999999");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
    }

    @Test
    public void tc07_plainTextGrandTotal() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "ABC Store\nTotal Amount: Rs. 750.00\nDate: 20-11-2026");
        assertEquals(Double.valueOf(750.00d), result.getAmount());
        assertEquals("2026-11-20", result.getDate());
        assertEquals("INR", result.getCurrency());
    }

    @Test
    public void tc07b_plainTextCurrencyFormats() {
        assertEquals(Double.valueOf(1250.50d),
                QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, "₹1,250.50").getAmount());
        assertEquals(Double.valueOf(1250.50d),
                QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, "Rs 1250.50").getAmount());
        assertEquals(Double.valueOf(1250.50d),
                QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, "INR 1250.50").getAmount());
        assertEquals(Double.valueOf(1250.50d),
                QrContentParser.parse(QrContentParser.FORMAT_QR_CODE, "1250.50 INR").getAmount());
    }

    @Test
    public void tc08_phoneAndInvoiceAreNotAmounts() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "ABC Store\nPhone: 9876543210\nInvoice No: INV-2026-001\nGSTIN: 27AAPFU0939F1ZV");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
    }

    @Test
    public void tc09_finalTotalIsPrioritized() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "Subtotal: ₹200.00\nTax: ₹18.00\nGrand Total: ₹218.00");
        assertEquals(Double.valueOf(218.00d), result.getAmount());
        assertEquals(ScannedExpenseData.Status.CONFIRMED, result.getStatus());
    }

    @Test
    public void tc09b_ambiguousAmountsAreNotSelected() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "Grand Total: ₹218.00\nGrand Total: ₹250.00");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.AMBIGUOUS, result.getStatus());
        assertEquals(2, result.getAmountCandidates().size());
    }

    @Test
    public void tc10_ean13ProductIdentifier() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_EAN_13,
                "8901234567890");
        assertEquals("8901234567890", result.getProductName());
        assertNull(result.getAmount());
        assertFalse(result.getStatus() == ScannedExpenseData.Status.CONFIRMED);
    }

    @Test
    public void tc11_ean8ProductIdentifier() {
        assertEquals("12345670", QrContentParser.parse(QrContentParser.FORMAT_EAN_8,
                "12345670").getProductName());
    }

    @Test
    public void tc12_upcAProductIdentifier() {
        assertEquals("036000291452", QrContentParser.parse(QrContentParser.FORMAT_UPC_A,
                "036000291452").getProductName());
    }

    @Test
    public void tc13_upcEProductIdentifier() {
        assertEquals("01234565", QrContentParser.parse(QrContentParser.FORMAT_UPC_E,
                "01234565").getProductName());
    }

    @Test
    public void tc14_code128Payload() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_CODE_128,
                "BATCH-ABC-2026");
        assertEquals("BATCH-ABC-2026", result.getBarcodeContent());
        assertNull(result.getAmount());
    }

    @Test
    public void tc15_gs1VariableMeasurePrice() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_CODE_128,
                "]d201012345678901233922125050");
        assertEquals(Double.valueOf(1250.50d), result.getAmount());
        assertEquals("01234567890123", result.getProductName());
        assertEquals(ScannedExpenseData.Status.CONFIRMED, result.getStatus());
    }

    @Test
    public void tc15b_gs1ForeignCurrencyIsNotInr() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_CODE_128,
                "]d201012345678901233932840001234");
        assertEquals(Double.valueOf(12.34d), result.getAmount());
        assertEquals("USD", result.getCurrency());
    }

    @Test
    public void tc15c_gsinWithoutPriceHasNoAmount() {
        ScannedExpenseData result = QrContentParser.parse(QrContentParser.FORMAT_EAN_13,
                "8901234567890");
        assertNull(result.getAmount());
        assertEquals(ScannedExpenseData.Status.PARTIAL, result.getStatus());
    }

    @Test
    public void tc17_multipleCodesWithDifferentAmountsStayAmbiguous() {
        ScannedExpenseData first = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "upi://pay?pa=a@upi&pn=Shop A&am=100.00&cu=INR");
        ScannedExpenseData second = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "upi://pay?pa=b@upi&pn=Shop B&am=200.00&cu=INR");
        ScannedExpenseData merged = ScannedExpenseData.merge(Arrays.asList(first, second));
        assertNull(merged.getAmount());
        assertEquals(ScannedExpenseData.Status.AMBIGUOUS, merged.getStatus());
        assertEquals(2, merged.getAmountCandidates().size());
        assertEquals(2, merged.getDetectedCodes().size());
    }

    @Test
    public void tc17b_multipleCodesWithOneAmountChooseThatAmount() {
        ScannedExpenseData first = QrContentParser.parse(QrContentParser.FORMAT_QR_CODE,
                "upi://pay?pa=a@upi&pn=Shop A&am=100.00&cu=INR");
        ScannedExpenseData second = QrContentParser.parse(QrContentParser.FORMAT_EAN_13,
                "8901234567890");
        ScannedExpenseData merged = ScannedExpenseData.merge(Arrays.asList(first, second));
        assertEquals(Double.valueOf(100.00d), merged.getAmount());
        assertEquals(ScannedExpenseData.Status.CONFIRMED, merged.getStatus());
        assertEquals(2, merged.getDetectedCodes().size());
    }

    @Test
    public void amountParserRejectsInvalidValues() {
        assertNull(QrContentParser.parseAmountStrict("-250"));
        assertNull(QrContentParser.parseAmountStrict("9876543210"));
        assertNull(QrContentParser.parseAmountStrict("INV-2026-001"));
        assertTrue(QrContentParser.parseAmountStrict("1,250.50") == 1250.50d);
        assertTrue(QrContentParser.parseAmountStrict("₹1,250.50") == 1250.50d);
        assertTrue(QrContentParser.parseAmountStrict("Rs. 1250.50") == 1250.50d);
        assertTrue(QrContentParser.parseAmountStrict("1250.500") == 1250.50d);
    }
}
