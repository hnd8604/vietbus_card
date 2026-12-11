package com.buscard.mobile.domain

import com.buscard.mobile.data.PortalTx
import java.time.LocalDate
import java.time.YearMonth

/** Tổng hợp một tháng: số lượt lên xe và tiền đã chi, tính từ các bản ghi có chữ ký thẻ. */
data class MonthSummary(
    val month: YearMonth,
    val trips: Int,
    val rideSpend: Long,
    val passSpend: Long,
    val topUp: Long,
) {
    val totalSpend: Long get() = rideSpend + passSpend
}

object SpendingStats {

    /**
     * [months] tháng gần nhất tính tới tháng của [today], cũ trước mới sau, tháng không có giao dịch vẫn có mặt với
     * số 0. Mỗi lần quẹt lên (TAP_IN) là một lượt, kể cả lượt dùng vé tháng không mất tiền; tiền đi xe là tổng trừ
     * khi quẹt lên và quẹt xuống (tuyến theo chặng trừ khi xuống), tiền vé tháng là các bản ghi BUY_PASS.
     */
    fun monthly(txs: List<PortalTx>, months: Int, today: LocalDate): List<MonthSummary> {
        require(months > 0) { "months phải dương" }
        val last = YearMonth.from(today)
        val first = last.minusMonths((months - 1).toLong())
        val byMonth = txs.groupBy { YearMonth.from(it.txTime) }
        return (0 until months).map { i ->
            val month = first.plusMonths(i.toLong())
            val list = byMonth[month].orEmpty()
            MonthSummary(
                month = month,
                trips = list.count { it.txType == "TAP_IN" },
                rideSpend = list.filter { it.txType == "TAP_IN" || it.txType == "TAP_OUT" }.sumOf { it.amount },
                passSpend = list.filter { it.txType == "BUY_PASS" }.sumOf { it.amount },
                topUp = list.filter { it.txType == "TOP_UP" }.sumOf { it.amount },
            )
        }
    }

    /** Ngày đầu của tháng xa nhất cần tải để tính [months] tháng. */
    fun since(months: Int, today: LocalDate): LocalDate =
        YearMonth.from(today).minusMonths((months - 1).toLong()).atDay(1)
}
