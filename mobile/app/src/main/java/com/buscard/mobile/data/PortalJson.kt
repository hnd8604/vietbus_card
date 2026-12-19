package com.buscard.mobile.data

import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONArray
import org.json.JSONObject

/** Đọc JSON của Backend thành model. Trường null hoặc thiếu trả về null thay vì chuỗi "null". */
object PortalJson {

    fun login(o: JSONObject) = LoginResult(
        token = o.getString("token"),
        username = o.getString("username"),
        role = o.getString("role"),
        fullName = o.str("fullName"),
        mustChangePassword = o.optBoolean("mustChangePassword"),
        passengerId = o.long("passengerId"),
    )

    fun me(o: JSONObject) = PortalMe(
        username = o.getString("username"),
        fullName = o.str("fullName") ?: "",
        passengerId = o.getLong("passengerId"),
        category = o.str("category") ?: "NORMAL",
        cards = o.optJSONArray("cards").objects().map(::card),
    )

    fun card(o: JSONObject) = PortalCard(
        cardId = o.getString("cardId"),
        status = o.getString("status"),
        statusReason = o.str("statusReason"),
        category = o.str("category") ?: "NORMAL",
        cardExpiry = o.str("cardExpiry")?.let(::date),
        balance = o.optLong("balance"),
        lowBalance = o.optBoolean("lowBalance"),
        balanceAsOf = o.str("balanceAsOf")?.let(::dateTime),
        passType = o.str("passType") ?: "NONE",
        passRoute = o.optInt("passRoute"),
        passRouteCode = o.str("passRouteCode"),
        passExpiry = o.str("passExpiry")?.let(::date),
        passActive = o.optBoolean("passActive"),
        replacedBy = o.str("replacedBy"),
        canReportLost = o.optBoolean("canReportLost"),
    )

    fun tx(o: JSONObject) = PortalTx(
        txCounter = o.getLong("txCounter"),
        txType = o.getString("txType"),
        amount = o.optLong("amount"),
        balanceAfter = o.optLong("balanceAfter"),
        routeId = o.optInt("routeId"),
        routeCode = o.str("routeCode"),
        stationId = o.optInt("stationId"),
        stationName = o.str("stationName"),
        txTime = dateTime(o.getString("txTime")),
    )

    fun trip(o: JSONObject) = Trip(
        id = o.optLong("id"),
        cardId = o.getString("cardId"),
        routeId = o.optInt("routeId"),
        routeCode = o.str("routeCode"),
        boardStationName = o.str("boardStationName"),
        boardTime = dateTime(o.getString("boardTime")),
        alightStationName = o.str("alightStationName"),
        alightTime = o.str("alightTime")?.let(::dateTime),
        stops = o.long("stops")?.toInt(),
        fare = o.optLong("fare"),
        penalty = o.optLong("penalty"),
        passUsed = o.optBoolean("passUsed"),
        status = o.str("status") ?: "COMPLETED",
    )

    fun routes(o: JSONObject) = PortalRoutes(
        category = o.str("category") ?: "NORMAL",
        interlinePassPrice = o.optLong("interlinePassPrice"),
        myInterlinePassPrice = o.optLong("myInterlinePassPrice"),
        routes = o.optJSONArray("routes").objects().map(::route),
    )

    fun route(o: JSONObject) = PortalRoute(
        routeId = o.getInt("routeId"),
        code = o.getString("code"),
        name = o.str("name") ?: "",
        mode = o.str("mode") ?: "FLAT",
        baseFare = o.optLong("baseFare"),
        farePerStation = o.optLong("farePerStation"),
        maxFare = o.optLong("maxFare"),
        monthlyPassPrice = o.optLong("monthlyPassPrice"),
        myFare = o.optLong("myFare"),
        myMaxFare = o.optLong("myMaxFare"),
        myMonthlyPassPrice = o.optLong("myMonthlyPassPrice"),
        stations = o.optJSONArray("stations").objects().map {
            Station(it.getInt("stationId"), it.optInt("sequenceOrder"), it.str("name") ?: "")
        },
    )

    fun <T> page(o: JSONObject, item: (JSONObject) -> T) =
        Page(o.optJSONArray("items").objects().map(item), o.optLong("total"))

    /** Thông báo lỗi tiếng Việt Backend gửi trong `{"error": "..."}`, nếu có. */
    fun error(body: String?): String? = try {
        body?.takeIf { it.isNotBlank() }?.let { JSONObject(it).str("error") }
    } catch (e: org.json.JSONException) {
        null
    }

    /** Jackson ghi thời điểm dạng ISO, đôi khi kèm phần lẻ giây. */
    fun dateTime(s: String): LocalDateTime = LocalDateTime.parse(s)

    fun date(s: String): LocalDate = LocalDate.parse(s)

    private fun JSONObject.str(key: String): String? = if (isNull(key)) null else getString(key)

    private fun JSONObject.long(key: String): Long? = if (isNull(key)) null else getLong(key)

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else List(length()) { getJSONObject(it) }
}
