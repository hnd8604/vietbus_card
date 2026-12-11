package com.buscard.mobile

import com.buscard.mobile.data.ApiClient
import com.buscard.mobile.data.ApiException
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** ApiClient trên một HTTP server giả: đường dẫn, header, thân yêu cầu và cách đọc lỗi. */
class ApiClientTest {

    private lateinit var server: HttpServer
    private val requests = mutableListOf<Triple<String, String, String>>() // method, uri, body
    private val authHeaders = mutableListOf<String?>()
    private var status = 200
    private var reply = "{}"

    @Before
    fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { ex ->
            val body = ex.requestBody.readBytes().toString(StandardCharsets.UTF_8)
            requests += Triple(ex.requestMethod, ex.requestURI.toString(), body)
            authHeaders += ex.requestHeaders.getFirst("Authorization")
            val bytes = reply.toByteArray(StandardCharsets.UTF_8)
            if (status == 204) {
                ex.sendResponseHeaders(204, -1)
            } else {
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(status, bytes.size.toLong())
                ex.responseBody.use { it.write(bytes) }
            }
            ex.close()
        }
        server.start()
    }

    @After
    fun stop() = server.stop(0)

    private fun client(token: String? = null) = ApiClient("127.0.0.1:${server.address.port}", token)

    @Test
    fun loginPostsCredentialsAndReadsTheRole() {
        reply = """{"token":"t-1","username":"hk.an","role":"PASSENGER","expiresAt":"2026-12-11T00:00:00",
            "fullName":"Nguyễn Văn An","mustChangePassword":false,"routeId":null,"passengerId":7}"""
        val r = client().login("hk.an", "MatKhau#1")
        assertEquals("PASSENGER", r.role)
        assertEquals(7L, r.passengerId)
        val (method, uri, body) = requests.single()
        assertEquals("POST", method)
        assertEquals("/api/auth/login", uri)
        assertEquals("MatKhau#1", JSONObject(body).getString("password"))
        assertNull(authHeaders.single())
    }

    @Test
    fun portalCallsSendTheBearerTokenAndEncodeQueries() {
        reply = """{"items":[],"total":0}"""
        val api = client("tok")
        api.transactions("VB 26/1", from = java.time.LocalDate.of(2026, 7, 1), page = 2, size = 30)
        api.trips(null)
        assertEquals("/api/portal/cards/VB+26%2F1/transactions?from=2026-07-01&page=2&size=30", requests[0].second)
        assertEquals("/api/portal/trips?page=0&size=50", requests[1].second)
        assertTrue(authHeaders.all { it == "Bearer tok" })
    }

    @Test
    fun reportLostSendsPasswordAndOptionalReason() {
        reply = """{"cardId":"VB1","status":"LOST","balance":0,"canReportLost":false}"""
        val card = client("tok").reportLost("VB1", "MatKhau#1", "  ")
        assertEquals("LOST", card.status)
        val body = JSONObject(requests.single().third)
        assertEquals("MatKhau#1", body.getString("password"))
        assertTrue("lý do trống gửi null", body.isNull("reason"))
    }

    @Test
    fun changePasswordAcceptsAnEmpty204() {
        status = 204
        client("tok").changePassword("cu123456", "moi12345")
        assertEquals("/api/auth/change-password", requests.single().second)
    }

    @Test
    fun errorsCarryTheBackendMessageAndStatus() {
        status = 400
        reply = """{"error":"Mật khẩu không đúng"}"""
        val e = expectError { client("tok").reportLost("VB1", "sai", null) }
        assertEquals(400, e.status)
        assertEquals("Mật khẩu không đúng", e.message)

        status = 401
        reply = ""
        assertEquals(401, expectError { client("cu").me() }.status)
    }

    @Test
    fun unreachableServerIsStatusZeroWithAHint() {
        val port = ServerSocket(0).use { it.localPort } // cổng vừa đóng: không ai nghe
        val e = expectError { ApiClient("127.0.0.1:$port").me() }
        assertEquals(0, e.status)
        assertTrue(e.message!!.contains("Không kết nối được máy chủ"))
    }

    private fun expectError(block: () -> Unit): ApiException {
        try {
            block()
        } catch (e: ApiException) {
            return e
        }
        fail("phải ném ApiException")
        throw AssertionError()
    }
}
