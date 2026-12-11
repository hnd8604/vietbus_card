package com.buscard.mobile

import com.buscard.mobile.data.PortalJson
import java.time.LocalDate
import java.time.LocalDateTime
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Đọc đúng JSON theo hợp đồng docs/API.md (cổng hành khách), kể cả trường null. */
class PortalJsonTest {

    @Test
    fun readsPortalMeWithNullableFields() {
        val me = PortalJson.me(JSONObject("""
            {"username":"hk.an","fullName":"Nguyễn Văn An","passengerId":7,"category":"STUDENT","cards":[
              {"cardId":"VB26H00042","status":"ACTIVE","statusReason":null,"category":"STUDENT",
               "cardExpiry":"2030-12-31","balance":15000,"lowBalance":true,"balanceAsOf":"2026-12-09T07:15:30.123",
               "passType":"SINGLE_ROUTE","passRoute":3,"passRouteCode":"03","passExpiry":"2027-01-05",
               "passActive":true,"replacedBy":null,"canReportLost":true},
              {"cardId":"VB25T00001","status":"REPLACED","statusReason":"Đã thay thẻ","category":"NORMAL",
               "cardExpiry":null,"balance":0,"lowBalance":true,"balanceAsOf":null,"passType":"NONE","passRoute":0,
               "passRouteCode":null,"passExpiry":null,"passActive":false,"replacedBy":"VB26H00042","canReportLost":false}
            ]}
        """))
        assertEquals("Nguyễn Văn An", me.fullName)
        assertEquals(7L, me.passengerId)
        assertEquals(2, me.cards.size)
        val c = me.cards[0]
        assertEquals(15_000L, c.balance)
        assertTrue(c.lowBalance)
        assertNull(c.statusReason)
        assertEquals(LocalDateTime.of(2026, 12, 9, 7, 15, 30, 123_000_000), c.balanceAsOf)
        assertEquals(LocalDate.of(2027, 1, 5), c.passExpiry)
        assertEquals("03", c.passRouteCode)
        val old = me.cards[1]
        assertNull(old.cardExpiry)
        assertNull(old.balanceAsOf)
        assertNull(old.passRouteCode)
        assertEquals("VB26H00042", old.replacedBy)
        assertFalse(old.canReportLost)
    }

    @Test
    fun readsTransactionAndTripPages() {
        val txs = PortalJson.page(JSONObject("""
            {"items":[{"txCounter":5,"txType":"TOP_UP","amount":50000,"balanceAfter":50000,"routeId":0,
              "routeCode":null,"stationId":0,"stationName":null,"txTime":"2026-12-01T08:00:00"}],"total":12}
        """), PortalJson::tx)
        assertEquals(12L, txs.total)
        assertEquals("TOP_UP", txs.items[0].txType)
        assertNull(txs.items[0].routeCode)

        val trips = PortalJson.page(JSONObject("""
            {"items":[{"id":3,"cardId":"VB1","routeId":2,"routeCode":"02","boardStation":1,"boardStationName":"Bến A",
              "boardTime":"2026-12-01T08:00:00","alightStation":null,"alightStationName":null,"alightTime":null,
              "stops":null,"fare":0,"penalty":0,"passUsed":false,"status":"OPEN"}],"total":1}
        """), PortalJson::trip)
        val t = trips.items[0]
        assertEquals("OPEN", t.status)
        assertNull(t.alightTime)
        assertNull(t.stops)
        assertEquals("Bến A", t.boardStationName)
    }

    @Test
    fun readsRoutesWithPersonalPrices() {
        val r = PortalJson.routes(JSONObject("""
            {"category":"STUDENT","interlinePassPrice":280000,"myInterlinePassPrice":140000,"routes":[
              {"routeId":9,"code":"D9","name":"Tuyến chặng","mode":"DISTANCE","baseFare":4000,"farePerStation":1000,
               "maxFare":9000,"monthlyPassPrice":150000,"myFare":2000,"myMaxFare":4500,"myMonthlyPassPrice":75000,
               "stations":[{"stationId":5,"sequenceOrder":1,"name":"Trạm Một"},{"stationId":7,"sequenceOrder":2,"name":"Trạm Hai"}]}]}
        """))
        assertEquals(140_000L, r.myInterlinePassPrice)
        val route = r.routes.single()
        assertEquals("DISTANCE", route.mode)
        assertEquals(4_500L, route.myMaxFare)
        assertEquals(listOf("Trạm Một", "Trạm Hai"), route.stations.map { it.name })
    }

    @Test
    fun extractsBackendErrorMessage() {
        assertEquals("Sai tên đăng nhập hoặc mật khẩu", PortalJson.error("""{"error":"Sai tên đăng nhập hoặc mật khẩu"}"""))
        assertNull(PortalJson.error("<html>502</html>"))
        assertNull(PortalJson.error(""))
        assertNull(PortalJson.error(null))
    }
}
