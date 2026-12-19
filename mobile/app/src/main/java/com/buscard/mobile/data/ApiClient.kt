package com.buscard.mobile.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import org.json.JSONObject

/** Lỗi từ Backend: [status] là mã HTTP (0 khi không kết nối được), [message] là câu tiếng Việt cho người dùng. */
class ApiException(val status: Int, message: String) : Exception(message)

/**
 * Gọi REST của cổng hành khách. Mọi hàm chạy đồng bộ, phải gọi ngoài luồng giao diện. Tài khoản hành khách chỉ đọc
 * được dữ liệu của chính mình và tự báo mất thẻ; không có lệnh nào đổi số dư hay mua vé.
 */
class ApiClient(baseUrl: String, var token: String? = null) {

    val baseUrl: String = normalize(baseUrl)

    fun login(username: String, password: String): LoginResult =
        PortalJson.login(call("POST", "/api/auth/login", JSONObject().put("username", username).put("password", password)))

    fun logout() {
        call("POST", "/api/auth/logout", null)
    }

    fun changePassword(oldPassword: String, newPassword: String) {
        call("POST", "/api/auth/change-password",
            JSONObject().put("oldPassword", oldPassword).put("newPassword", newPassword))
    }

    fun me(): PortalMe = PortalJson.me(call("GET", "/api/portal/me", null))

    fun transactions(cardId: String, from: LocalDate? = null, page: Int = 0, size: Int = 50): Page<PortalTx> =
        PortalJson.page(call("GET", "/api/portal/cards/${enc(cardId)}/transactions" +
            query("from" to from?.toString(), "page" to page.toString(), "size" to size.toString()), null), PortalJson::tx)

    fun trips(cardId: String?, page: Int = 0, size: Int = 50): Page<Trip> =
        PortalJson.page(call("GET", "/api/portal/trips" +
            query("cardId" to cardId, "page" to page.toString(), "size" to size.toString()), null), PortalJson::trip)

    fun routes(): PortalRoutes = PortalJson.routes(call("GET", "/api/portal/routes", null))

    fun reportLost(cardId: String, password: String, reason: String?): PortalCard =
        PortalJson.card(call("POST", "/api/portal/cards/${enc(cardId)}/report-lost",
            JSONObject().put("password", password).put("reason", reason?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)))

    private fun call(method: String, path: String, body: JSONObject?): JSONObject {
        val conn = try {
            URI(baseUrl + path).toURL().openConnection() as HttpURLConnection
        } catch (e: Exception) {
            throw ApiException(0, "Địa chỉ máy chủ không hợp lệ: $baseUrl")
        }
        try {
            conn.requestMethod = method
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("Accept", "application/json")
            token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(StandardCharsets.UTF_8)) }
            }
            val status = conn.responseCode
            val stream = if (status >= 400) conn.errorStream else conn.inputStream
            val text = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() } ?: ""
            if (status >= 400) {
                throw ApiException(status, PortalJson.error(text) ?: defaultMessage(status))
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(0, "Không kết nối được máy chủ $baseUrl. Kiểm tra mạng và địa chỉ máy chủ.")
        } catch (e: org.json.JSONException) {
            throw ApiException(0, "Máy chủ trả dữ liệu không đọc được")
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val TIMEOUT_MS = 10_000

        /** Thêm `http://` khi người dùng chỉ gõ IP:cổng, bỏ dấu `/` cuối. */
        fun normalize(url: String): String {
            val trimmed = url.trim().trimEnd('/')
            return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "http://$trimmed"
        }

        fun defaultMessage(status: Int): String = when (status) {
            401 -> "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"
            403 -> "Tài khoản không có quyền thực hiện thao tác này"
            404 -> "Không tìm thấy dữ liệu"
            429 -> "Nhập sai quá nhiều lần, vui lòng thử lại sau ít phút"
            else -> "Máy chủ báo lỗi ($status)"
        }

        private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

        private fun query(vararg params: Pair<String, String?>): String {
            val parts = params.filter { it.second != null }.map { "${it.first}=${enc(it.second!!)}" }
            return if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
        }
    }
}
