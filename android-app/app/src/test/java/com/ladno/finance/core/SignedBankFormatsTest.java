package com.ladno.finance.core;

import org.junit.Test;
import static org.junit.Assert.*;

/** Common KZ bank push shapes (Freedom/Halyk/Kaspi style): signed amounts, glued "тг", Kazakh words. */
public class SignedBankFormatsTest {
    private static ImportCandidate bank(String text) {
        return BankMessageParser.parse(text, 1793478600000L, "Asia/Almaty", true);
    }

    @Test public void signedAmountIsParsedAndGivesDirection() {
        ImportCandidate minus = bank("Halyk\n-2 500,00 ₸ MAGNUM CASH&CARRY");
        assertEquals("2500.00", minus.amount);
        assertEquals("KZT", minus.currency);
        assertEquals("expense", minus.kind);
        assertEquals("high", minus.confidence);

        ImportCandidate plus = bank("Freedom Bank\n+10 000 ₸");
        assertEquals("10000.00", plus.amount);
        assertEquals("income", plus.kind);

        assertEquals("expense", bank("−1 200 ₸ Glovo").kind);
        assertEquals("1200.00", bank("−1 200 ₸ Glovo").amount);
        assertEquals("expense", bank("Покупка: -3 990 KZT").kind);
    }

    @Test public void transferWithSignKeepsAmountAndDirectionForReview() {
        ImportCandidate out = bank("Перевод\n-5 000 ₸ Айгерим С.");
        assertEquals("5000.00", out.amount);
        assertEquals("expense", out.kind);
        assertNotEquals("high", out.confidence); // transfers stay reviewable

        ImportCandidate in = bank("Перевод\n+7 500 ₸ от Ерлан Б.");
        assertEquals("7500.00", in.amount);
        assertEquals("income", in.kind);
    }

    @Test public void conflictingSignAndWordOrOwnAccountsNeverGuessDirection() {
        ImportCandidate conflict = bank("Покупка +100 ₸");
        assertNull(conflict.kind);
        assertNotEquals("high", conflict.confidence);
        assertNull(bank("Перевод между своими счетами -100 ₸").kind);
    }

    @Test public void gluedTengeAndKazakhWords() {
        ImportCandidate glued = bank("Оплата 5000тг");
        assertEquals("5000.00", glued.amount);
        assertEquals("expense", glued.kind);
        assertEquals("expense", bank("Төлем 1 500 ₸").kind);
        assertEquals("income", bank("Шотыңыз толықтырылды 20 000 ₸").kind);
        assertEquals("income", bank("Зачисление 3 000 ₸").kind);
        assertEquals("income", bank("Поступление 3 000 ₸").kind);
        assertEquals("income", bank("Входящий перевод 3 000 ₸").kind);
    }

    @Test public void balanceBeforePurchaseOnSameLineDoesNotEraseIt() {
        ImportCandidate value = bank("Доступно: 120 000 ₸. Покупка 2 300 ₸ SMALL");
        assertEquals("2300.00", value.amount);
        assertEquals("expense", value.kind);
    }

    @Test public void commaAndDotThousandsAsInFreedomPushes() {
        ImportCandidate freedom = bank("Freedom Bank\nПокупка 1,500.00 KZT SMALL");
        assertEquals("1500.00", freedom.amount); assertEquals("expense", freedom.kind);
        assertEquals("12500.50", bank("Оплата -12,500.50 ₸").amount);
        assertEquals("1234567.00", bank("Зачисление 1,234,567 ₸").amount);
        assertEquals("2500.75", bank("Покупка 2.500,75 ₸").amount);
        assertEquals("1500.00", bank("Покупка 1,500 ₸").amount);
        assertEquals("15.50", bank("Покупка 15,50 ₸").amount);
        assertNull(bank("Paid 1.234 KWD").amount); // 3-decimal currencies stay ambiguous
    }

    @Test public void walletPushWithPlainAmountIsCardExpense() {
        ImportCandidate wallet = BankMessageParser.parse("Samsung Wallet\n₸1,500.00 MAGNUM", 1793478600000L, "Asia/Almaty", true,
            "com.samsung.android.spay");
        assertEquals("expense", wallet.kind); assertEquals("1500.00", wallet.amount); assertEquals("high", wallet.confidence);
        // The same text from an unknown app does not invent a direction.
        assertNull(BankMessageParser.parse("Samsung Wallet\n₸1,500.00 MAGNUM", 1793478600000L, "Asia/Almaty", true, "kz.other.app").kind);
        // Refunds through the wallet are never guessed as expenses.
        assertNull(BankMessageParser.parse("Возврат ₸1,500.00 MAGNUM", 1793478600000L, "Asia/Almaty", true,
            "com.samsung.android.spay").kind);
        assertEquals("12500.00", bank("KZT 12,500 SMALL").amount);
    }

    @Test public void phoneNumbersAndDatesAreNotSigns() {
        ImportCandidate value = bank("Покупка 1 000 ₸ 2026-10-31 +7 701 000 00 00");
        assertEquals("1000.00", value.amount);
        assertEquals("expense", value.kind);
        assertEquals("2026-10-31", value.date);
    }
}
