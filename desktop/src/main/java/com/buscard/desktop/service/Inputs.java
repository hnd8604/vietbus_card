package com.buscard.desktop.service;

import com.buscard.common.CardConstants;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.PassengerProfile;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Kiểm tra những gì người vận hành đã nhập; lỗi là {@link ServiceException} kèm thông báo để hiển thị. */
public final class Inputs {

    public static final long MIN_TOP_UP = 1_000;
    public static final long MAX_TOP_UP = 5_000_000;

    private Inputs() {
    }

    public static long topUpAmount(String text) {
        long amount = nonNegativeNumber("Số tiền", text);
        if (amount < MIN_TOP_UP || amount > MAX_TOP_UP) {
            throw new ServiceException("Số tiền nạp phải từ " + Money.format(MIN_TOP_UP) + " đến "
                    + Money.format(MAX_TOP_UP));
        }
        return amount;
    }

    /** Số nguyên; chấp nhận dấu chấm, dấu phẩy và khoảng trắng làm dấu phân cách hàng nghìn ("100.000"). */
    public static long nonNegativeNumber(String field, String text) {
        String digits = trim(text);
        if (digits.matches("\\d{1,3}([., ]\\d{3})+")) {
            digits = digits.replaceAll("[., ]", "");
        }
        if (!digits.matches("\\d{1,10}")) {
            throw new ServiceException(field + " phải là số nguyên không âm");
        }
        return Long.parseLong(digits);
    }

    public static int years(String text) {
        String t = trim(text);
        int years = t.matches("\\d{1,2}") ? Integer.parseInt(t) : 0;
        if (years < 1 || years > 20) {
            throw new ServiceException("Số năm phải là số nguyên từ 1 đến 20");
        }
        return years;
    }

    public static String pin(String text) {
        if (text == null || !text.matches("\\d{4,8}")) {
            throw new ServiceException("Mã PIN phải gồm 4-8 chữ số");
        }
        return text;
    }

    public static String cardId(String text) {
        String id = trim(text);
        if (!id.matches("[A-Za-z0-9_-]{1," + CardConstants.CARD_ID_LEN + "}")) {
            throw new ServiceException("Mã thẻ phải gồm 1-16 chữ cái không dấu, chữ số, '-' hoặc '_'");
        }
        return id;
    }

    /** Cách viết ngày quen thuộc với người Việt, dùng để hiển thị trong ô nhập. */
    private static final DateTimeFormatter VN_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    /** Nhận cả dd/MM/yyyy (cho phép d/M/yyyy) và yyyy-MM-dd. */
    public static LocalDate date(String field, String text) {
        String t = trim(text);
        try {
            if (t.contains("/")) {
                String[] p = t.split("/");
                if (p.length == 3) {
                    t = String.format("%s/%s/%s", pad(p[0]), pad(p[1]), p[2]);
                }
                return LocalDate.parse(t, VN_DATE);
            }
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new ServiceException(field + " phải đúng định dạng dd/MM/yyyy (ví dụ 15/05/2003)");
        }
    }

    private static String pad(String part) {
        String s = part.trim();
        return s.length() == 1 ? "0" + s : s;
    }

    /** Ngày theo dd/MM/yyyy; chuỗi rỗng khi null. */
    public static String formatDate(LocalDate date) {
        return date == null ? "" : VN_DATE.format(date);
    }

    /** Chuỗi rỗng nghĩa là không có ngày. */
    public static LocalDate optionalDate(String field, String text) {
        return trim(text).isEmpty() ? null : date(field, text);
    }

    public static String reason(String text) {
        String reason = trim(text);
        if (reason.isEmpty()) {
            throw new ServiceException("Vui lòng nhập lý do");
        }
        return reason;
    }

    /** Hồ sơ vừa với thẻ. */
    public static PassengerProfile profile(String fullName, String dob, String phone, Category category) {
        String name = trim(fullName);
        if (name.isEmpty() || name.getBytes(StandardCharsets.UTF_8).length > 150) {
            throw new ServiceException("Họ tên không được để trống và không quá 150 byte");
        }
        LocalDate birth = date("Ngày sinh", dob);
        if (birth.isAfter(LocalDate.now()) || birth.getYear() < 1900) {
            throw new ServiceException("Ngày sinh không hợp lệ");
        }
        String tel = trim(phone);
        if (!tel.matches("0\\d{9,10}")) {
            throw new ServiceException("Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0");
        }
        if (category == null) {
            throw new ServiceException("Chưa chọn đối tượng");
        }
        return new PassengerProfile(name, birth, tel, category);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
