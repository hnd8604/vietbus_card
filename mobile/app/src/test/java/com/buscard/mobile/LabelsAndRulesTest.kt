package com.buscard.mobile

import com.buscard.mobile.data.ApiClient
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.screens.compactMoney
import com.buscard.mobile.data.Trip
import com.buscard.mobile.ui.screens.localPasswordError
import com.buscard.mobile.ui.screens.tripPath
import java.time.LocalDateTime
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelsAndRulesTest {

    @Test
    fun formatsMoneyTheVietnameseWay() {
        assertEquals("125.000 đ", Labels.money(125_000))
        assertEquals("+50.000 đ", Labels.signedMoney("TOP_UP", 50_000))
        assertEquals("−7.000 đ", Labels.signedMoney("TAP_IN", 7_000))
        assertEquals("0 đ", Labels.signedMoney("TAP_IN", 0))
        assertEquals("125k", compactMoney(125_000))
        assertEquals("38,5k", compactMoney(38_500))
        assertEquals("1,25tr", compactMoney(1_250_000))
        assertEquals("2tr", compactMoney(2_000_000))
    }

    @Test
    fun countsPassDaysInclusive() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals(1L, Labels.daysLeft(today, today))
        assertEquals(22L, Labels.daysLeft(LocalDate.of(2026, 12, 31), today))
        assertTrue(Labels.daysLeft(LocalDate.of(2026, 12, 1), today) <= 0)
    }

    @Test
    fun namesEveryCardStatusAndCategory() {
        listOf("NOT_ACTIVATED", "ACTIVE", "EXPIRED", "LOCKED", "LOST", "REVOKED", "REPLACED").forEach {
            assertTrue(it, Labels.cardStatus(it) != it)
        }
        assertEquals("Học sinh - Sinh viên", Labels.category("STUDENT"))
        assertEquals("Vé tháng tuyến 03", Labels.passName("SINGLE_ROUTE", "03"))
        assertEquals("Vé tháng liên tuyến", Labels.passName("INTERLINE", null))
    }

    @Test
    fun checksNewPasswordsLikeTheBackend() {
        assertEquals("Nhập mật khẩu hiện tại", localPasswordError("an", "", "matkhaumoi", "matkhaumoi"))
        assertEquals("Mật khẩu mới phải có ít nhất 8 ký tự", localPasswordError("an", "cu123456", "ngan", "ngan"))
        assertEquals("Mật khẩu mới không được trùng tên đăng nhập",
            localPasswordError("hk.an.01", "cu123456", "HK.AN.01", "HK.AN.01"))
        assertEquals("Mật khẩu mới phải khác mật khẩu cũ", localPasswordError("an", "cu123456", "cu123456", "cu123456"))
        assertEquals("Hai lần nhập mật khẩu mới không khớp", localPasswordError("an", "cu123456", "moi12345", "moi12346"))
        assertNull(localPasswordError("an", "cu123456", "moi12345", "moi12345"))
    }

    @Test
    fun describesTripsWithOrWithoutAnAlightingStop() {
        val t = Trip(1, "VB1", 32, "32", "Ga Hà Nội", LocalDateTime.of(2026, 12, 10, 6, 55), null, null, null,
            4_000, 0, false, "COMPLETED")
        assertEquals("Lên tại Ga Hà Nội", tripPath(t))
        assertEquals("Lên tại Ga Hà Nội · đang trên xe", tripPath(t.copy(status = "OPEN")))
        assertEquals("Ga Hà Nội → Cầu Giấy", tripPath(t.copy(alightStationName = "Cầu Giấy")))
    }

    @Test
    fun normalizesServerAddress() {
        assertEquals("http://192.168.1.5:8080", ApiClient.normalize(" 192.168.1.5:8080/ "))
        assertEquals("https://bus.example", ApiClient.normalize("https://bus.example/"))
    }
}
