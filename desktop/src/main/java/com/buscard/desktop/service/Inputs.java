package com.buscard.desktop.service;

import com.buscard.common.CardConstants;
import com.buscard.common.CardConstants.Category;
import com.buscard.common.PassengerProfile;
import com.buscard.common.PassengerRules;
import com.buscard.common.PinPolicy;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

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

    /** PIN do chủ thẻ tự chọn: khác PIN đang dùng và không quá dễ đoán. */
    public static String ownPin(String oldPin, String newPin) {
        pin(newPin);
        if (newPin.equals(oldPin)) {
            throw new ServiceException("PIN mới phải khác PIN đang dùng");
        }
        if (PinPolicy.isWeak(newPin)) {
            throw new ServiceException("PIN quá dễ đoán: không dùng các chữ số giống nhau (1111) hoặc liên tiếp "
                    + "(1234, 4321)");
        }
        return newPin;
    }

    public static String cardId(String text) {
        String id = trim(text);
        if (!id.matches("[A-Za-z0-9_-]{1," + CardConstants.CARD_ID_LEN + "}")) {
            throw new ServiceException("Mã thẻ phải gồm 1-16 chữ cái không dấu, chữ số, '-' hoặc '_'");
        }
        return id;
    }

    public static LocalDate date(String field, String text) {
        try {
            return LocalDate.parse(trim(text));
        } catch (DateTimeParseException e) {
            throw new ServiceException(field + " phải đúng định dạng YYYY-MM-DD (ví dụ 2003-05-15)");
        }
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
        String name = trim(fullName).replaceAll("\\s+", " ");
        if (name.isEmpty() || name.getBytes(StandardCharsets.UTF_8).length > 150) {
            throw new ServiceException("Họ tên không được để trống và không quá 150 byte");
        }
        reject(PassengerRules.nameProblem(name));
        LocalDate birth = date("Ngày sinh", dob);
        LocalDate today = LocalDate.now();
        reject(PassengerRules.birthProblem(birth, today));
        String tel = trim(phone);
        reject(PassengerRules.phoneProblem(tel));
        if (category == null) {
            throw new ServiceException("Chưa chọn đối tượng");
        }
        reject(PassengerRules.categoryProblem(birth, category, today));
        return new PassengerProfile(name, birth, tel, category);
    }

    private static void reject(String problem) {
        if (problem != null) {
            throw new ServiceException(problem);
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
