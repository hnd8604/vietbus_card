package com.buscard.mobile.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.buscard.mobile.BuildConfig
import com.buscard.mobile.data.ApiClient
import com.buscard.mobile.data.ApiException
import com.buscard.mobile.data.PortalMe
import com.buscard.mobile.data.PortalRoutes
import com.buscard.mobile.data.PortalTx
import com.buscard.mobile.data.Session
import com.buscard.mobile.data.SessionStore
import com.buscard.mobile.data.Trip
import com.buscard.mobile.domain.MonthSummary
import com.buscard.mobile.domain.SpendingStats
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dữ liệu tải từ Backend: đang tải, có dữ liệu, hoặc lỗi kèm thông báo. */
sealed interface Load<out T> {
    data object Idle : Load<Nothing>
    data object Loading : Load<Nothing>
    data class Ready<T>(val value: T) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

/** Danh sách có phân trang, giữ các trang đã tải để nút "Tải thêm" nối tiếp. */
data class Paged<T>(val items: List<T> = emptyList(), val total: Long = 0, val loading: Boolean = false,
                    val error: String? = null) {
    val hasMore: Boolean get() = items.size < total
}

data class UiState(
    val server: String,
    val session: Session? = null,
    val restoring: Boolean = false,
    val loggingIn: Boolean = false,
    val loginError: String? = null,
    val me: Load<PortalMe> = Load.Idle,
    val selectedCardId: String? = null,
    val transactions: Paged<PortalTx> = Paged(),
    val trips: Paged<Trip> = Paged(),
    val stats: Load<List<MonthSummary>> = Load.Idle,
    val routes: Load<PortalRoutes> = Load.Idle,
    val message: String? = null,
)

/**
 * Trạng thái toàn ứng dụng. Mọi lệnh mạng chạy trên Dispatchers.IO; gặp 401 thì xóa phiên và quay về đăng nhập.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val store = SessionStore(app, BuildConfig.DEFAULT_SERVER)
    private var api = ApiClient(store.server)

    private val _state = MutableStateFlow(UiState(server = store.server))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        store.load()?.let { saved ->
            api = ApiClient(saved.server, saved.token)
            _state.update { it.copy(session = saved, restoring = true) }
            refreshAll()
        }
    }

    fun login(server: String, username: String, password: String) {
        if (username.isBlank() || password.isEmpty()) {
            _state.update { it.copy(loginError = "Nhập tên đăng nhập và mật khẩu") }
            return
        }
        _state.update { it.copy(loggingIn = true, loginError = null) }
        viewModelScope.launch {
            val client = ApiClient(server)
            try {
                val result = io { client.login(username.trim(), password) }
                client.token = result.token
                if (result.role != "PASSENGER") {
                    io { runCatching { client.logout() } }
                    throw ApiException(403, "Đây là tài khoản nhân viên. Ứng dụng này chỉ dành cho hành khách.")
                }
                val session = Session(client.baseUrl, result.token, result.username, result.fullName)
                store.save(session)
                api = client
                _state.update { it.copy(session = session, server = client.baseUrl, loggingIn = false) }
                refreshAll()
            } catch (e: ApiException) {
                _state.update { it.copy(loggingIn = false, loginError = e.message) }
            }
        }
    }

    fun logout() {
        val client = api
        viewModelScope.launch { io { runCatching { client.logout() } } }
        endSession(null)
    }

    /** Tải lại hồ sơ, thẻ, lịch sử và thống kê của thẻ đang chọn. */
    fun refreshAll() {
        viewModelScope.launch {
            _state.update { it.copy(me = if (it.me is Load.Ready) it.me else Load.Loading) }
            try {
                val me = io { api.me() }
                val keep = _state.value.selectedCardId?.takeIf { id -> me.cards.any { it.cardId == id } }
                val selected = keep ?: me.cards.firstOrNull()?.cardId
                _state.update { it.copy(me = Load.Ready(me), selectedCardId = selected, restoring = false) }
                loadHistory()
            } catch (e: ApiException) {
                if (!handleAuth(e)) _state.update { it.copy(me = Load.Failed(e.message ?: ""), restoring = false) }
            }
        }
    }

    fun selectCard(cardId: String) {
        if (cardId == _state.value.selectedCardId) return
        _state.update { it.copy(selectedCardId = cardId) }
        loadHistory()
    }

    private fun loadHistory() {
        _state.update { it.copy(transactions = Paged(loading = true), trips = Paged(loading = true)) }
        loadTransactions(append = false)
        loadTrips(append = false)
        loadStats()
    }

    fun loadTransactions(append: Boolean = true) {
        val cardId = _state.value.selectedCardId ?: return
        val current = _state.value.transactions
        val page = if (append) current.items.size / PAGE_SIZE else 0
        _state.update { it.copy(transactions = current.copy(loading = true, error = null)) }
        viewModelScope.launch {
            try {
                val p = io { api.transactions(cardId, page = page, size = PAGE_SIZE) }
                _state.update {
                    val items = if (append) it.transactions.items + p.items else p.items
                    it.copy(transactions = Paged(items, p.total))
                }
            } catch (e: ApiException) {
                if (!handleAuth(e)) _state.update { it.copy(transactions = it.transactions.copy(loading = false, error = e.message)) }
            }
        }
    }

    fun loadTrips(append: Boolean = true) {
        val cardId = _state.value.selectedCardId ?: return
        val current = _state.value.trips
        val page = if (append) current.items.size / PAGE_SIZE else 0
        _state.update { it.copy(trips = current.copy(loading = true, error = null)) }
        viewModelScope.launch {
            try {
                val p = io { api.trips(cardId, page = page, size = PAGE_SIZE) }
                _state.update {
                    val items = if (append) it.trips.items + p.items else p.items
                    it.copy(trips = Paged(items, p.total))
                }
            } catch (e: ApiException) {
                if (!handleAuth(e)) _state.update { it.copy(trips = it.trips.copy(loading = false, error = e.message)) }
            }
        }
    }

    /** Thống kê [STATS_MONTHS] tháng gần nhất từ các bản ghi giao dịch của thẻ đang chọn. */
    fun loadStats() {
        val cardId = _state.value.selectedCardId ?: return
        _state.update { it.copy(stats = Load.Loading) }
        viewModelScope.launch {
            try {
                val today = LocalDate.now()
                val from = SpendingStats.since(STATS_MONTHS, today)
                val all = io {
                    val acc = mutableListOf<PortalTx>()
                    var page = 0
                    do {
                        val p = api.transactions(cardId, from = from, page = page++, size = 500)
                        acc += p.items
                    } while (acc.size < p.total && p.items.isNotEmpty() && page < 20)
                    acc
                }
                _state.update { it.copy(stats = Load.Ready(SpendingStats.monthly(all, STATS_MONTHS, today))) }
            } catch (e: ApiException) {
                if (!handleAuth(e)) _state.update { it.copy(stats = Load.Failed(e.message ?: "")) }
            }
        }
    }

    fun loadRoutes(force: Boolean = false) {
        if (!force && _state.value.routes is Load.Ready) return
        _state.update { it.copy(routes = Load.Loading) }
        viewModelScope.launch {
            try {
                val r = io { api.routes() }
                _state.update { it.copy(routes = Load.Ready(r)) }
            } catch (e: ApiException) {
                if (!handleAuth(e)) _state.update { it.copy(routes = Load.Failed(e.message ?: "")) }
            }
        }
    }

    /** Tự báo mất: xác nhận bằng mật khẩu tài khoản. Trả lỗi qua [onDone] (null khi thành công). */
    fun reportLost(cardId: String, password: String, reason: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                io { api.reportLost(cardId, password, reason) }
                onDone(null)
                _state.update { it.copy(message = "Đã khóa thẻ $cardId. Ra quầy để được cấp lại thẻ và chuyển số dư.") }
                refreshAll()
            } catch (e: ApiException) {
                // Backend dùng chung câu "Mật khẩu hiện tại không đúng" với đổi mật khẩu; ở đây là mật khẩu tài khoản
                if (!handleAuth(e)) onDone(if (e.status == 400) "Mật khẩu tài khoản không đúng" else e.message)
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                io { api.changePassword(oldPassword, newPassword) }
                onDone(null)
                _state.update { it.copy(message = "Đã đổi mật khẩu. Các thiết bị khác đã bị đăng xuất.") }
            } catch (e: ApiException) {
                if (!handleAuth(e)) onDone(e.message)
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    /** 401 nghĩa là token hết hạn hoặc bị thu hồi (đổi mật khẩu nơi khác, tài khoản bị khóa): về màn đăng nhập. */
    private fun handleAuth(e: ApiException): Boolean {
        if (e.status != 401) return false
        endSession(e.message)
        return true
    }

    private fun endSession(reason: String?) {
        store.clear()
        api = ApiClient(store.server)
        _state.value = UiState(server = store.server, loginError = reason)
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object {
        const val PAGE_SIZE = 30
        const val STATS_MONTHS = 6
    }
}
