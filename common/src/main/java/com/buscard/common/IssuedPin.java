package com.buscard.common;

import com.buscard.common.CardConstants.Category;

/**
 * PIN ban đầu của thẻ, tự sinh theo mã thẻ và đọc được giống mã sinh viên: năm phát hành (2 số) + đối tượng (1 số)
 * + số thứ tự trong năm (5 số). Ví dụ thẻ {@code VB26H00042} có PIN ban đầu {@code 26100042}: phát hành 2026, học
 * sinh - sinh viên, thẻ thứ 42 của năm. Số đối tượng: 0 thông thường, 1 học sinh - sinh viên, 2 người cao tuổi,
 * 3 người khuyết tật.
 *
 * <p>Ai biết mã thẻ đều suy ra được PIN này, nên nó chỉ dùng để chủ thẻ đổi sang PIN của mình (cờ
 * {@code pinChangeRequired} trên chip).
 */
public final class IssuedPin {

    private static final int SEQUENCE_DIGITS = 5;

    private IssuedPin() {
    }

    /**
     * PIN ban đầu của thẻ {@code cardId}. Mã thẻ định dạng cũ không cho biết năm và đối tượng thì dùng
     * {@code category} và {@code year}, số thứ tự là 5 chữ số cuối có trong mã.
     */
    public static String of(String cardId, Category category, int year) {
        return CardIds.parse(cardId)
                .map(p -> format(p.year(), p.category(), String.valueOf(p.sequence())))
                .orElseGet(() -> format(year, category, cardId.replaceAll("[^0-9]", "")));
    }

    private static String format(int year, Category category, String sequence) {
        String padded = "0".repeat(SEQUENCE_DIGITS) + sequence;
        return String.format("%02d%d%s", Math.floorMod(year, 100), category.code,
                padded.substring(padded.length() - SEQUENCE_DIGITS));
    }

    /** Giải nghĩa từng cụm số, ví dụ "26 = năm 2026 · 1 = Học sinh - Sinh viên · 00042 = thẻ thứ 42". */
    public static String describe(String pin) {
        Category category = Category.of(pin.charAt(2) - '0');
        String sequence = pin.substring(3);
        return pin.substring(0, 2) + " = năm 20" + pin.substring(0, 2) + " · " + category.code + " = "
                + category.label + " · " + sequence + " = thẻ thứ " + Integer.parseInt(sequence);
    }
}
