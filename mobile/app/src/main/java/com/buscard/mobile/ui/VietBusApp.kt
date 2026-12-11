package com.buscard.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.buscard.mobile.data.PortalCard
import com.buscard.mobile.ui.screens.AccountScreen
import com.buscard.mobile.ui.screens.ChangePasswordScreen
import com.buscard.mobile.ui.screens.HelpScreen
import com.buscard.mobile.ui.screens.HistoryScreen
import com.buscard.mobile.ui.screens.HomeScreen
import com.buscard.mobile.ui.screens.LoginScreen
import com.buscard.mobile.ui.screens.ReportLostDialog
import com.buscard.mobile.ui.screens.RouteDetailScreen
import com.buscard.mobile.ui.screens.RoutesScreen
import com.buscard.mobile.ui.screens.StatsScreen

private enum class Tab(val label: String, val title: String, val icon: ImageVector, val selectedIcon: ImageVector) {
    Card("Thẻ", "Thẻ của tôi", Icons.Outlined.CreditCard, Icons.Filled.CreditCard),
    History("Lịch sử", "Lịch sử", Icons.Outlined.History, Icons.Filled.History),
    Stats("Chi tiêu", "Chi tiêu", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    Routes("Tuyến", "Tuyến & giá vé", Icons.Outlined.DirectionsBus, Icons.Filled.DirectionsBus),
    Account("Tài khoản", "Tài khoản", Icons.Outlined.Person, Icons.Filled.Person),
}

/** Màn hình con mở chồng lên tab, có nút quay lại. */
private sealed interface Sub {
    data class RouteDetail(val routeId: Int) : Sub
    data object ChangePassword : Sub
    data object Help : Sub
}

@Composable
fun VietBusApp(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val session = state.session
    if (session == null) {
        LoginScreen(state.server, state.loggingIn, state.loginError, vm::login)
        return
    }
    when (val me = state.me) {
        is Load.Ready -> MainShell(vm, state, me)
        is Load.Failed -> ErrorBox(me.message, onRetry = vm::refreshAll)
        else -> LoadingBox()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(vm: AppViewModel, state: UiState, me: Load.Ready<com.buscard.mobile.data.PortalMe>) {
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var sub by remember { mutableStateOf<Sub?>(null) }
    var lostCard by remember { mutableStateOf<PortalCard?>(null) }
    val tab = Tab.entries[tabIndex]
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }
    LaunchedEffect(tab) { if (tab == Tab.Routes) vm.loadRoutes() }
    BackHandler(enabled = sub != null) { sub = null }
    BackHandler(enabled = sub == null && tab != Tab.Card) { tabIndex = 0 }

    val routes = (state.routes as? Load.Ready)?.value
    val title = when (val s = sub) {
        is Sub.RouteDetail -> routes?.routes?.firstOrNull { it.routeId == s.routeId }?.let { "Tuyến ${it.code}" } ?: "Tuyến"
        Sub.ChangePassword -> "Đổi mật khẩu"
        Sub.Help -> "Hướng dẫn & liên hệ"
        null -> tab.title
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    if (sub != null) {
                        IconButton(onClick = { sub = null }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
                    }
                },
                actions = {
                    if (sub == null && tab != Tab.Account) {
                        IconButton(onClick = {
                            if (tab == Tab.Routes) vm.loadRoutes(force = true) else vm.refreshAll()
                        }) { Icon(Icons.Outlined.Refresh, "Làm mới") }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (sub == null) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Tab.entries.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = i == tabIndex,
                            onClick = { tabIndex = i },
                            icon = { Icon(if (i == tabIndex) t.selectedIcon else t.icon, null) },
                            label = { Text(t.label) },
                            modifier = Modifier.testTag("tab_${t.name}"),
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = sub) {
                is Sub.RouteDetail -> routes?.routes?.firstOrNull { it.routeId == s.routeId }
                    ?.let { RouteDetailScreen(it, routes.category) }
                Sub.ChangePassword -> ChangePasswordScreen(me.value.username, vm::changePassword, onDone = { sub = null })
                Sub.Help -> HelpScreen()
                null -> when (tab) {
                    Tab.Card -> HomeScreen(
                        me = me.value,
                        selectedCardId = state.selectedCardId,
                        trips = state.trips,
                        refreshing = false,
                        onRefresh = vm::refreshAll,
                        onSelectCard = vm::selectCard,
                        onSeeHistory = { tabIndex = Tab.History.ordinal },
                        onReportLost = { lostCard = it },
                    )
                    Tab.History -> HistoryScreen(
                        cardId = state.selectedCardId,
                        trips = state.trips,
                        transactions = state.transactions,
                        onRefresh = vm::refreshAll,
                        onMoreTrips = { vm.loadTrips() },
                        onMoreTransactions = { vm.loadTransactions() },
                    )
                    Tab.Stats -> when (val st = state.stats) {
                        is Load.Ready -> StatsScreen(state.selectedCardId, st.value)
                        is Load.Failed -> ErrorBox(st.message, onRetry = vm::loadStats)
                        else -> LoadingBox()
                    }
                    Tab.Routes -> when (val r = state.routes) {
                        is Load.Ready -> RoutesScreen(r.value, onOpen = { sub = Sub.RouteDetail(it.routeId) })
                        is Load.Failed -> ErrorBox(r.message, onRetry = { vm.loadRoutes(force = true) })
                        else -> LoadingBox()
                    }
                    Tab.Account -> AccountScreen(
                        me = me.value,
                        server = state.server,
                        onChangePassword = { sub = Sub.ChangePassword },
                        onHelp = { sub = Sub.Help },
                        onLogout = vm::logout,
                    )
                }
            }
        }
    }
    lostCard?.let { card ->
        ReportLostDialog(
            card = card,
            onConfirm = { pw, reason, done -> vm.reportLost(card.cardId, pw, reason, done) },
            onDismiss = { lostCard = null },
        )
    }
}
