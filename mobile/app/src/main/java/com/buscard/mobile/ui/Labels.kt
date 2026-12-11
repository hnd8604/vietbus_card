package com.buscard.mobile.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Định dạng tiền, ngày giờ và nhãn tiếng Việt cho các mã trạng thái của Backend. */
object Labels {

    private val vnd = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN"))
    private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun money(amount: Long): String = vnd.format(amount) + " đ"

    /** Tiền có dấu theo chiều giao dịch: nạp là cộng, còn lại là trừ (0 đ thì không dấu). */
    fun signedMoney(txType: String, amount: Long): String = when {
        amount == 0L -> money(0)
        txType == "TOP_UP" -> "+" + money(amount)
        else -> "−" + money(amount)
    }

    fun date(d: LocalDate?): String = d?.format(dateFmt) ?: "—"

    fun dateTime(t: LocalDateTime?): String = t?.format(dateTimeFmt) ?: "—"

    fun time(t: LocalDateTime?): String = t?.format(timeFmt) ?: "—"

    fun month(m: YearMonth): String = "T${m.monthValue}/${m.year % 100}"

    fun monthLong(m: YearMonth): String = "Tháng ${m.monthValue}/${m.year}"

    fun category(code: String): String = when (code) {
        "STUDENT" -> "Học sinh - Sinh viên"
        "ELDERLY" -> "Người cao tuổi"
        "DISABLED" -> "Người khuyết tật"
        else -> "Thông thường"
    }

    /** Ưu đãi giá vé lượt theo đối tượng, khớp FareService của Backend. */
    fun discount(code: String): String = when (code) {
        "STUDENT" -> "Giảm 50% vé lượt và vé tháng"
        "ELDERLY", "DISABLED" -> "Miễn phí vé lượt, giảm 50% vé tháng"
        else -> "Giá vé thông thường"
    }

    fun cardStatus(code: String): String = when (code) {
        "ACTIVE" -> "Đang hoạt động"
        "NOT_ACTIVATED" -> "Chưa kích hoạt"
        "EXPIRED" -> "Hết hạn"
        "LOCKED" -> "Bị khóa"
        "LOST" -> "Đã báo mất"
        "REVOKED" -> "Đã thu hồi"
        "REPLACED" -> "Đã thay thẻ mới"
        else -> code
    }

    fun txType(code: String): String = when (code) {
        "TOP_UP" -> "Nạp tiền"
        "TAP_IN" -> "Quẹt lên xe"
        "TAP_OUT" -> "Quẹt xuống xe"
        "BUY_PASS" -> "Mua vé tháng"
        else -> code
    }

    fun tripStatus(code: String): String = when (code) {
        "OPEN" -> "Đang trên xe"
        "UNCLOSED" -> "Quên quẹt xuống"
        else -> "Hoàn thành"
    }

    fun routeMode(code: String): String = if (code == "DISTANCE") "Theo chặng" else "Đồng giá theo lượt"

    fun passName(passType: String, routeCode: String?): String = when (passType) {
        "INTERLINE" -> "Vé tháng liên tuyến"
        "SINGLE_ROUTE" -> "Vé tháng tuyến ${routeCode ?: ""}".trim()
        else -> "Chưa có vé tháng"
    }

    /** Số ngày còn lại tới hết [until] (tính cả ngày cuối); âm khi đã qua. */
    fun daysLeft(until: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, until) + 1
}
