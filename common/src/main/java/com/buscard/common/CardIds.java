package com.buscard.common;

import com.buscard.common.CardConstants.Category;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Id thẻ là ASCII in được, trên thẻ được đệm byte 0 bên phải đến 16 byte.
 *
 * <p>Thẻ phát hành mới có mã tự sinh theo thứ tự, đọc được giống mã sinh viên:
 * {@code VB} + năm phát hành (2 số) + chữ cái đối tượng lúc phát hành + số thứ tự trong năm (ít nhất 5 số).
 * Ví dụ {@code VB26H00042}: thẻ VietBus phát hành năm 2026 cho học sinh - sinh viên, thẻ thứ 42 của năm.
 * Chữ cái đối tượng: T thông thường, H học sinh - sinh viên, C người cao tuổi, K người khuyết tật. Số thứ tự đếm
 * chung mọi đối tượng nên nó cũng cho biết thứ tự phát hành trong năm. Mã cũ (ví dụ "BC2026000001") vẫn hợp lệ.
 */
public final class CardIds {

    public static final String PREFIX = "VB";
    private static final Pattern ISSUED = Pattern.compile("VB(\\d{2})([THCK])(\\d{5,})");

    /** Ý nghĩa của một mã thẻ theo định dạng tự sinh. */
    public record Parts(int year, Category category, int sequence) {
    }

    private CardIds() {
    }

    /** Chữ cái của đối tượng trong mã thẻ. */
    public static char letter(Category category) {
        return switch (category) {
            case NORMAL -> 'T';
            case STUDENT -> 'H';
            case ELDERLY -> 'C';
            case DISABLED -> 'K';
        };
    }

    private static Category ofLetter(char c) {
        for (Category category : Category.values()) {
            if (letter(category) == c) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unknown category letter " + c);
    }

    /** Mã thẻ cho năm phát hành (ví dụ 2026), đối tượng và số thứ tự (từ 1). */
    public static String format(int year, Category category, int sequence) {
        if (sequence < 1) {
            throw new IllegalArgumentException("Sequence must be positive: " + sequence);
        }
        return String.format("%s%02d%c%05d", PREFIX, Math.floorMod(year, 100), letter(category), sequence);
    }

    /** Tiền tố chung của mọi mã tự sinh trong một năm, ví dụ "VB26". */
    public static String yearPrefix(int year) {
        return String.format("%s%02d", PREFIX, Math.floorMod(year, 100));
    }

    /** Giải nghĩa mã thẻ tự sinh; mã theo định dạng khác thì rỗng. Năm trả về là năm đầy đủ (20xx). */
    public static Optional<Parts> parse(String cardId) {
        Matcher m = cardId == null ? null : ISSUED.matcher(cardId);
        if (m == null || !m.matches() || m.group(3).length() > 9) {
            return Optional.empty();
        }
        int sequence = Integer.parseInt(m.group(3));
        if (sequence < 1) {
            return Optional.empty();
        }
        return Optional.of(new Parts(2000 + Integer.parseInt(m.group(1)), ofLetter(m.group(2).charAt(0)), sequence));
    }

    /** Câu mô tả tiếng Việt cho mã tự sinh, ví dụ "Phát hành 2026 · Học sinh - Sinh viên · thẻ thứ 42 của năm". */
    public static Optional<String> describe(String cardId) {
        return parse(cardId).map(p -> "Phát hành " + p.year() + " · " + p.category().label + " · thẻ thứ "
                + p.sequence() + " của năm");
    }

    /** Từ chối id rỗng, dài hơn 16, hoặc chứa thứ gì khác ngoài ASCII in được (0x20..0x7E). */
    public static byte[] toBytes(String cardId) {
        if (cardId.isEmpty() || cardId.length() > CardConstants.CARD_ID_LEN
                || !cardId.chars().allMatch(c -> c >= 0x20 && c <= 0x7E)) {
            throw new IllegalArgumentException("Card id must be 1..16 printable ASCII chars: " + cardId);
        }
        byte[] ascii = cardId.getBytes(StandardCharsets.US_ASCII);
        return Arrays.copyOf(ascii, CardConstants.CARD_ID_LEN);
    }

    public static String toText(byte[] raw) {
        int n = 0;
        while (n < raw.length && raw[n] != 0) {
            n++;
        }
        return new String(raw, 0, n, StandardCharsets.US_ASCII);
    }
}
