package com.buscard.mobile

import com.buscard.mobile.data.PortalTx
import com.buscard.mobile.domain.SpendingStats
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class SpendingStatsTest {

    private var counter = 0L

    private fun tx(type: String, amount: Long, time: String) =
        PortalTx(++counter, type, amount, 0, 1, "01", 1, "Bến", LocalDateTime.parse(time))

    @Test
    fun groupsSignedRecordsByMonthIncludingEmptyMonths() {
        val today = LocalDate.of(2026, 12, 10)
        val txs = listOf(
            tx("TOP_UP", 100_000, "2026-10-02T08:00:00"),
            tx("TAP_IN", 7_000, "2026-10-03T08:00:00"),      // tuyến đồng giá: trừ khi lên
            tx("TAP_IN", 0, "2026-12-01T07:00:00"),          // tuyến theo chặng: lên xe chưa trừ
            tx("TAP_OUT", 9_000, "2026-12-01T07:30:00"),     // trừ khi xuống
            tx("BUY_PASS", 140_000, "2026-12-02T09:00:00"),
            tx("TAP_IN", 0, "2026-12-03T07:00:00"),          // lượt dùng vé tháng: có lượt, không mất tiền
            tx("TAP_IN", 5_000, "2026-06-30T23:59:00"),      // ngoài khoảng 6 tháng: bỏ
        )
        val months = SpendingStats.monthly(txs, 6, today)
        assertEquals((7..12).map { YearMonth.of(2026, it) }, months.map { it.month })

        val oct = months.single { it.month == YearMonth.of(2026, 10) }
        assertEquals(1, oct.trips)
        assertEquals(7_000L, oct.rideSpend)
        assertEquals(100_000L, oct.topUp)

        val nov = months.single { it.month == YearMonth.of(2026, 11) }
        assertEquals(0, nov.trips)
        assertEquals(0L, nov.totalSpend)

        val dec = months.last()
        assertEquals(2, dec.trips)
        assertEquals(9_000L, dec.rideSpend)
        assertEquals(140_000L, dec.passSpend)
        assertEquals(149_000L, dec.totalSpend)
    }

    @Test
    fun sinceIsTheFirstDayOfTheOldestMonth() {
        assertEquals(LocalDate.of(2026, 7, 1), SpendingStats.since(6, LocalDate.of(2026, 12, 31)))
        assertEquals(LocalDate.of(2026, 12, 1), SpendingStats.since(1, LocalDate.of(2026, 12, 10)))
        assertEquals(LocalDate.of(2025, 8, 1), SpendingStats.since(6, LocalDate.of(2026, 1, 15)))
    }
}
