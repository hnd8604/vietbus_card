package com.buscard.mobile.data

import java.time.LocalDate
import java.time.LocalDateTime

/** Phiên đăng nhập đã lưu trên máy: địa chỉ Backend và token của tài khoản hành khách. */
data class Session(
    val server: String,
    val token: String,
    val username: String,
    val fullName: String?,
)

/** Kết quả `POST /api/auth/login`. */
data class LoginResult(
    val token: String,
    val username: String,
    val role: String,
    val fullName: String?,
    val mustChangePassword: Boolean,
    val passengerId: Long?,
)

/** Một thẻ của hành khách, số dư theo lần đối soát gần nhất (`balanceAsOf`). */
data class PortalCard(
    val cardId: String,
    val status: String,
    val statusReason: String?,
    val category: String,
    val cardExpiry: LocalDate?,
    val balance: Long,
    val lowBalance: Boolean,
    val balanceAsOf: LocalDateTime?,
    val passType: String,
    val passRoute: Int,
    val passRouteCode: String?,
    val passExpiry: LocalDate?,
    val passActive: Boolean,
    val replacedBy: String?,
    val canReportLost: Boolean,
)

data class PortalMe(
    val username: String,
    val fullName: String,
    val passengerId: Long,
    val category: String,
    val cards: List<PortalCard>,
)

/** Một bản ghi giao dịch có chữ ký thẻ; `amount` luôn dương, chiều cộng/trừ theo `txType`. */
data class PortalTx(
    val txCounter: Long,
    val txType: String,
    val amount: Long,
    val balanceAfter: Long,
    val routeId: Int,
    val routeCode: String?,
    val stationId: Int,
    val stationName: String?,
    val txTime: LocalDateTime,
)

data class Trip(
    val id: Long,
    val cardId: String,
    val routeId: Int,
    val routeCode: String?,
    val boardStationName: String?,
    val boardTime: LocalDateTime,
    val alightStationName: String?,
    val alightTime: LocalDateTime?,
    val stops: Int?,
    val fare: Long,
    val penalty: Long,
    val passUsed: Boolean,
    val status: String,
)

data class Station(val stationId: Int, val sequenceOrder: Int, val name: String)

/** Tuyến kèm giá niêm yết và giá đã áp dụng ưu đãi theo đối tượng của hành khách (`my*`). */
data class PortalRoute(
    val routeId: Int,
    val code: String,
    val name: String,
    val mode: String,
    val baseFare: Long,
    val farePerStation: Long,
    val maxFare: Long,
    val monthlyPassPrice: Long,
    val myFare: Long,
    val myMaxFare: Long,
    val myMonthlyPassPrice: Long,
    val stations: List<Station>,
)

data class PortalRoutes(
    val category: String,
    val interlinePassPrice: Long,
    val myInterlinePassPrice: Long,
    val routes: List<PortalRoute>,
)

data class Page<T>(val items: List<T>, val total: Long)
