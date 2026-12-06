package com.buscard.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.Category;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Mã thẻ tự sinh: định dạng VB + năm + đối tượng + số thứ tự, và giải nghĩa ngược lại. */
class CardIdsTest {

    @Test
    void formatsYearCategoryAndSequenceLikeAStudentId() {
        assertEquals("VB26H00042", CardIds.format(2026, Category.STUDENT, 42));
        assertEquals("VB26T00001", CardIds.format(2026, Category.NORMAL, 1));
        assertEquals("VB27C12345", CardIds.format(2027, Category.ELDERLY, 12345));
        assertEquals("VB30K123456", CardIds.format(2030, Category.DISABLED, 123456));
        assertEquals("VB26", CardIds.yearPrefix(2026));
    }

    @ParameterizedTest
    @EnumSource(Category.class)
    void parseReadsBackWhatFormatWrote(Category category) {
        String id = CardIds.format(2026, category, 7);
        assertEquals(Optional.of(new CardIds.Parts(2026, category, 7)), CardIds.parse(id));
        assertEquals(10, id.length());
        CardIds.toBytes(id); // vừa ô 16 byte trên thẻ
    }

    @Test
    void describeExplainsTheId() {
        assertEquals("Phát hành 2026 · Học sinh - Sinh viên · thẻ thứ 42 của năm",
                CardIds.describe("VB26H00042").orElseThrow());
    }

    @ParameterizedTest
    @ValueSource(strings = {"BC2026000001", "VB26X00001", "VB26H0001", "VB26H00000", "vb26h00001", "VB2H00001",
        "VB26H00001X", ""})
    void otherIdsHaveNoMeaning(String id) {
        assertTrue(CardIds.parse(id).isEmpty(), id);
    }

    @Test
    void sequenceStartsAtOne() {
        assertThrows(IllegalArgumentException.class, () -> CardIds.format(2026, Category.NORMAL, 0));
    }
}
