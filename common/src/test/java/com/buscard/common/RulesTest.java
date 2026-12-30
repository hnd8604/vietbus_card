package com.buscard.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.Category;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Quy tắc PIN tự chọn (đặc tả 2) và dữ liệu hành khách (đặc tả 3). */
class RulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 30);

    @ParameterizedTest
    @ValueSource(strings = {"0000", "1111", "99999999", "1234", "0123", "123456", "12345678", "7890", "4321", "9876",
            "3210", "87654321"})
    void repeatedOrConsecutiveDigitsAreWeak(String pin) {
        assertTrue(PinPolicy.isWeak(pin));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1112", "2111", "1235", "1243", "2468", "8642", "1357", "1212", "246810", "19283746"})
    void otherPinsAreAccepted(String pin) {
        assertFalse(PinPolicy.isWeak(pin));
    }

    @ParameterizedTest
    @ValueSource(strings = {"An", "Nguyễn Thị Minh Anh", "Đỗ Ý", "O'Brien", "Anne-Marie Lê", "Nguyễn Văn A",
            "Nguye\u0302\u0303n Va\u0306n An"})
    void realNamesPass(String name) {
        assertNull(PassengerRules.nameProblem(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A", "123", "Nguyễn Văn 1", "An@", "An <b>", "An_Bình", "-An", "An-", "An\nBình", "😀😀"})
    void otherNamesAreRefused(String name) {
        assertNotNull(PassengerRules.nameProblem(name));
    }

    @Test
    void aVeryLongNameIsCheckedInLinearTime() {
        assertNotNull(PassengerRules.nameProblem("a ".repeat(200) + "1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0912345678", "02838123456"})
    void vietnamesePhonesPass(String phone) {
        assertNull(PassengerRules.phoneProblem(phone));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "912345678", "091234567", "091234567890", "+84912345678", "0912 345 678",
            "1912345678"})
    void otherPhonesAreRefused(String phone) {
        assertNotNull(PassengerRules.phoneProblem(phone));
    }

    @Test
    void birthDateBounds() {
        assertNull(PassengerRules.birthProblem(LocalDate.of(1900, 1, 1), TODAY));
        assertNotNull(PassengerRules.birthProblem(LocalDate.of(1899, 12, 31), TODAY));
        assertNull(PassengerRules.birthProblem(TODAY.minusDays(1), TODAY));
        assertNotNull(PassengerRules.birthProblem(TODAY, TODAY));
        assertNotNull(PassengerRules.birthProblem(TODAY.plusDays(1), TODAY));
    }

    @Test
    void elderlyFromTheSixtiethBirthday() {
        assertNull(PassengerRules.categoryProblem(TODAY.minusYears(60), Category.ELDERLY, TODAY));
        assertNotNull(PassengerRules.categoryProblem(TODAY.minusYears(60).plusDays(1), Category.ELDERLY, TODAY));
        assertNotNull(PassengerRules.categoryProblem(TODAY.minusYears(20), Category.ELDERLY, TODAY));
    }

    @Test
    void studentsFromTheYearTheyTurnSix() {
        assertNull(PassengerRules.categoryProblem(LocalDate.of(2020, 12, 31), Category.STUDENT, TODAY));
        assertNotNull(PassengerRules.categoryProblem(LocalDate.of(2021, 1, 1), Category.STUDENT, TODAY));
    }

    @Test
    void otherCategoriesHaveNoAgeLimit() {
        assertNull(PassengerRules.categoryProblem(TODAY.minusYears(1), Category.NORMAL, TODAY));
        assertNull(PassengerRules.categoryProblem(TODAY.minusYears(1), Category.DISABLED, TODAY));
    }

    @Test
    void theLockMessageNamesTheRealLimit() {
        assertEquals(3, CardConstants.PIN_TRY_LIMIT);
        assertTrue(CardStatusException.describe(CardConstants.SW_PIN_BLOCKED).contains("3 lần"));
    }
}
