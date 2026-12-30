package com.buscard.common;

import com.buscard.common.CardConstants.Category;
import java.time.LocalDate;
import java.util.regex.Pattern;

/**
 * Kiểm tra dữ liệu hành khách, dùng chung cho Desktop (báo ngay khi nhập) và Backend (nguồn quyết định). Mỗi hàm trả
 * về câu báo lỗi để hiển thị, hoặc null nếu hợp lệ. Chuỗi đưa vào đã được cắt khoảng trắng hai đầu.
 */
public final class PassengerRules {

    public static final int MIN_BIRTH_YEAR = 1900;
    /** Luật Người cao tuổi: công dân từ đủ 60 tuổi. */
    public static final int ELDERLY_MIN_AGE = 60;
    /** Vào lớp 1 trong năm tròn 6 tuổi, nên tính theo năm chứ không theo ngày sinh. */
    public static final int STUDENT_MIN_AGE = 6;

    /** Các cụm chữ cái (có dấu) cách nhau bởi khoảng trắng, chấm, nháy đơn hoặc gạch nối: "O'Brien", "Anne-Marie". */
    private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{M}]+(?:[ .'’-]+[\\p{L}\\p{M}]+)*");
    private static final Pattern PHONE = Pattern.compile("0\\d{9,10}");

    private PassengerRules() {
    }

    public static String nameProblem(String name) {
        return name.length() >= 2 && NAME.matcher(name).matches() ? null
                : "Họ tên phải có ít nhất 2 chữ cái và không chứa chữ số hay ký tự đặc biệt";
    }

    public static String phoneProblem(String phone) {
        return PHONE.matcher(phone).matches() ? null
                : "Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0";
    }

    public static String birthProblem(LocalDate birth, LocalDate today) {
        return birth.isBefore(today) && birth.getYear() >= MIN_BIRTH_YEAR ? null
                : "Ngày sinh phải trước hôm nay và từ năm " + MIN_BIRTH_YEAR;
    }

    /** Đối tượng ưu tiên theo tuổi phải khớp ngày sinh. */
    public static String categoryProblem(LocalDate birth, Category category, LocalDate today) {
        if (category == Category.ELDERLY && birth.plusYears(ELDERLY_MIN_AGE).isAfter(today)) {
            return "Đối tượng người cao tuổi phải đủ " + ELDERLY_MIN_AGE + " tuổi, hãy kiểm tra lại ngày sinh";
        }
        if (category == Category.STUDENT && today.getYear() - birth.getYear() < STUDENT_MIN_AGE) {
            return "Đối tượng học sinh - sinh viên phải từ " + STUDENT_MIN_AGE
                    + " tuổi, hãy kiểm tra lại ngày sinh";
        }
        return null;
    }
}
