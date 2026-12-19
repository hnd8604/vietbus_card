package com.buscard.mobile.data

import android.content.Context

/**
 * Lưu phiên đăng nhập và địa chỉ máy chủ trong SharedPreferences riêng của ứng dụng. Chỉ lưu token (hết hạn phía
 * Backend), không bao giờ lưu mật khẩu.
 */
class SessionStore(context: Context, private val defaultServer: String) {

    private val prefs = context.getSharedPreferences("vietbus_session", Context.MODE_PRIVATE)

    var server: String
        get() = prefs.getString(KEY_SERVER, null) ?: defaultServer
        set(value) = prefs.edit().putString(KEY_SERVER, value).apply()

    fun load(): Session? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        return Session(server, token, username, prefs.getString(KEY_FULL_NAME, null))
    }

    fun save(session: Session) {
        prefs.edit()
            .putString(KEY_SERVER, session.server)
            .putString(KEY_TOKEN, session.token)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_FULL_NAME, session.fullName)
            .apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_USERNAME).remove(KEY_FULL_NAME).apply()
    }

    private companion object {
        const val KEY_SERVER = "server"
        const val KEY_TOKEN = "token"
        const val KEY_USERNAME = "username"
        const val KEY_FULL_NAME = "fullName"
    }
}
