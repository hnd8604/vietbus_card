package com.buscard.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** PIN ban đầu tự sinh theo mã thẻ: năm + đối tượng + số thứ tự. */
class IssuedPinTest {

    @ParameterizedTest
    @CsvSource({"VB26T00001,26000001", "VB26H00042,26100042", "VB27C00100,27200100", "VB26K99999,26399999"})
    void everyDigitGroupComesFromTheCardId(String cardId, String pin) {
        assertEquals(pin, IssuedPin.of(cardId, Category.NORMAL, 1999), "mã thẻ quyết định, không phải tham số dự phòng");
    }

    @ParameterizedTest
    @EnumSource(Category.class)
    void consecutiveCardsGetConsecutivePinsThatFitTheChip(Category category) {
        int first = Integer.parseInt(IssuedPin.of(CardIds.format(2026, category, 7), category, 2026));
        String next = IssuedPin.of(CardIds.format(2026, category, 8), category, 2026);
        assertEquals(first + 1, Integer.parseInt(next));
        assertTrue(next.matches("\\d{8}"), next);
        assertTrue(next.length() <= 8, "OwnerPIN trên chip nhận tối đa 8 số");
    }

    @ParameterizedTest
    @CsvSource({"VB26000001,26100001", "BC2026000123,26100123", "THE-7,26100007", "ABC,26100000"})
    void oldCardIdsFallBackToTheGivenCategoryAndYear(String cardId, String pin) {
        assertEquals(pin, IssuedPin.of(cardId, Category.STUDENT, 2026));
    }

    @Test
    void aSequenceOverFiveDigitsKeepsItsLastFive() {
        assertEquals("26023456", IssuedPin.of("VB26T123456", Category.NORMAL, 2026));
    }

    @Test
    void thePinCanBeExplained() {
        assertEquals("26 = năm 2026 · 1 = Học sinh - Sinh viên · 00042 = thẻ thứ 42", IssuedPin.describe("26100042"));
    }
}
