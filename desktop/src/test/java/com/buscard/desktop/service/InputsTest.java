package com.buscard.desktop.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.buscard.common.CardConstants.Category;
import com.buscard.common.PassengerProfile;
import com.buscard.desktop.net.Api.Passenger;
import com.buscard.desktop.support.DesktopTest;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Kiểm tra dữ liệu nhập ở form hành khách (đặc tả 3). */
class InputsTest extends DesktopTest {

    private static String refused(String name, String dob, String phone, Category category) {
        return assertThrows(ServiceException.class, () -> Inputs.profile(name, dob, phone, category)).getMessage();
    }

    @Test
    void aValidFormIsTrimmed() {
        PassengerProfile p = Inputs.profile("  Nguyễn   Thị  An ", " 1990-02-03 ", " 0912345678 ", Category.NORMAL);
        assertEquals(new PassengerProfile("Nguyễn Thị An", LocalDate.of(1990, 2, 3), "0912345678", Category.NORMAL), p);
    }

    @Test
    void everyFieldIsCheckedWithItsOwnMessage() {
        String dob = "1990-02-03";
        String phone = "0912345678";
        assertTrue(refused("", dob, phone, Category.NORMAL).startsWith("Họ tên"));
        assertTrue(refused("Nguyễn Văn 1", dob, phone, Category.NORMAL).startsWith("Họ tên"));
        assertTrue(refused("An An", "03/02/1990", phone, Category.NORMAL).startsWith("Ngày sinh"));
        assertTrue(refused("An An", "1990-02-30", phone, Category.NORMAL).startsWith("Ngày sinh"));
        assertTrue(refused("An An", TODAY.plusDays(1).toString(), phone, Category.NORMAL).startsWith("Ngày sinh"));
        assertTrue(refused("An An", "1899-01-01", phone, Category.NORMAL).startsWith("Ngày sinh"));
        assertTrue(refused("An An", dob, "12345", Category.NORMAL).startsWith("Số điện thoại"));
        assertTrue(refused("An An", dob, phone, null).startsWith("Chưa chọn đối tượng"));
        assertTrue(refused("An An", TODAY.minusYears(20).toString(), phone, Category.ELDERLY).contains("60 tuổi"));
        assertTrue(refused("An An", TODAY.minusYears(3).toString(), phone, Category.STUDENT).contains("6 tuổi"));
    }

    @Test
    void aPhoneOfAnotherPassengerIsFoundButNotTheOwnersOwn() {
        Passenger a = app.admin.savePassenger(null, new PassengerProfile("Nguyễn An", LocalDate.of(1990, 2, 3),
                "0911000111", Category.NORMAL), null);
        assertEquals(1, app.admin.othersWithPhone("0911000111", null).size());
        assertEquals(a.id(), app.admin.othersWithPhone("0911000111", null).get(0).id());
        assertTrue(app.admin.othersWithPhone("0911000111", a.id()).isEmpty());
        assertTrue(app.admin.othersWithPhone("0911000112", null).isEmpty());
    }

    @Test
    void aCardAlreadyExpiredIsNotIssuedAndTheChipStaysBlank() {
        long p = server.addPassenger("Trần Bình", Category.NORMAL, null);
        var card = blank("BC01");
        assertThrows(ServiceException.class, () -> app.admin.issue(card, "BC01", TODAY.minusDays(1), p, FIRST_PIN));
        assertEquals(com.buscard.common.CardConstants.CardState.INSTALLED, info().state());
    }
}
