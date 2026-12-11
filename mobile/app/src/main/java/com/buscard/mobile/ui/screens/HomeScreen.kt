package com.buscard.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buscard.mobile.data.PortalCard
import com.buscard.mobile.data.PortalMe
import com.buscard.mobile.data.Trip
import com.buscard.mobile.ui.Banner
import com.buscard.mobile.ui.EmptyText
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.Paged
import com.buscard.mobile.ui.Pill
import com.buscard.mobile.ui.SectionCard
import com.buscard.mobile.ui.SectionTitle
import com.buscard.mobile.ui.Tone
import com.buscard.mobile.ui.statusTone
import com.buscard.mobile.ui.theme.BalanceStyle
import com.buscard.mobile.ui.theme.VietBusColors
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    me: PortalMe,
    selectedCardId: String?,
    trips: Paged<Trip>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSelectCard: (String) -> Unit,
    onSeeHistory: () -> Unit,
    onReportLost: (PortalCard) -> Unit,
) {
    val card = me.cards.firstOrNull { it.cardId == selectedCardId }
    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text("Xin chào,", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(me.fullName, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                Pill(Labels.category(me.category), Tone.Info)
            }
            if (me.cards.size > 1) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    me.cards.forEach { c ->
                        FilterChip(
                            selected = c.cardId == selectedCardId,
                            onClick = { onSelectCard(c.cardId) },
                            label = { Text("${c.cardId} · ${Labels.cardStatus(c.status)}") },
                        )
                    }
                }
            }
            if (card == null) {
                SectionCard { EmptyText("Bạn chưa có thẻ nào gắn với tài khoản này.") }
                return@Column
            }
            BusCardVisual(card)
            CardAlerts(card)
            PassSection(card)
            RecentTrips(trips, onSeeHistory)
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Nạp tiền và mua vé tháng thực hiện tại quầy hoặc máy bán vé, cần thẻ và mã PIN. " +
                            "Ứng dụng chỉ để xem và báo mất thẻ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (card.canReportLost) {
                OutlinedButton(
                    onClick = { onReportLost(card) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reportLost"),
                    shape = RoundedCornerShape(12.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = VietBusColors.Danger),
                    border = androidx.compose.foundation.BorderStroke(1.dp, VietBusColors.Danger.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Outlined.ReportProblem, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Báo mất thẻ")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Mặt thẻ: mã thẻ, trạng thái, số dư theo lần đồng bộ gần nhất và hạn thẻ. */
@Composable
private fun BusCardVisual(card: PortalCard) {
    val active = card.status == "ACTIVE"
    val gradient = if (active) {
        Brush.linearGradient(listOf(VietBusColors.Sky600, Color(0xFF075985)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF334155)))
    }
    Box(Modifier.fillMaxWidth().background(gradient, RoundedCornerShape(20.dp)).padding(20.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("VIETBUS CARD", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f))
                Text(
                    Labels.cardStatus(card.status),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text("Số dư", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
            Text(Labels.money(card.balance), color = Color.White, style = BalanceStyle, modifier = Modifier.testTag("balance"))
            Text(
                if (card.balanceAsOf != null) "Theo lần đồng bộ gần nhất: ${Labels.dateTime(card.balanceAsOf)}"
                else "Chưa có giao dịch nào được đồng bộ",
                color = Color.White.copy(alpha = 0.75f),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(18.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Mã thẻ", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    Text(card.cardId, color = Color.White, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Hạn thẻ", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    Text(Labels.date(card.cardExpiry), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun CardAlerts(card: PortalCard) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (card.replacedBy != null) {
            Banner(Tone.Info, Icons.Outlined.SwapHoriz, "Thẻ này đã được thay bằng thẻ ${card.replacedBy}",
                "Số dư và vé tháng còn hạn được chuyển sang thẻ mới ở lần chạm đầu tiên tại quầy.")
        } else if (card.status != "ACTIVE") {
            Banner(statusTone(card.status), Icons.Outlined.Block, Labels.cardStatus(card.status), card.statusReason)
        } else if (card.statusReason != null) {
            Banner(Tone.Danger, Icons.Outlined.Block, card.statusReason)
        }
        if (card.status == "ACTIVE" && card.lowBalance) {
            Banner(Tone.Warning, Icons.Outlined.WarningAmber, "Số dư thấp",
                "Số dư dưới 20.000 đ. Hãy nạp thêm tại quầy hoặc máy bán vé để không bị từ chối khi lên xe.")
        }
    }
}

@Composable
private fun PassSection(card: PortalCard) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.ConfirmationNumber, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text("Vé tháng", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            when {
                card.passType == "NONE" -> Pill("Chưa có", Tone.Info)
                card.passActive -> Pill("Còn hạn", Tone.Success)
                else -> Pill("Hết hạn", Tone.Warning)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (card.passType == "NONE" || card.passExpiry == null) {
            Text("Mua vé tháng một tuyến hoặc liên tuyến tại máy bán vé để đi không giới hạn, quẹt thẻ không trừ tiền.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        Text(Labels.passName(card.passType, card.passRouteCode), style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium)
        val left = Labels.daysLeft(card.passExpiry, LocalDate.now())
        Text(
            if (card.passActive) "Hết hạn ${Labels.date(card.passExpiry)} · còn $left ngày"
            else "Đã hết hạn ngày ${Labels.date(card.passExpiry)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (card.passActive) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (left.coerceIn(0, 31) / 31f) },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (left <= 3) VietBusColors.Warning else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
            )
            if (left <= 3) {
                Spacer(Modifier.height(6.dp))
                Text("Vé sắp hết hạn, gia hạn tại máy bán vé.", style = MaterialTheme.typography.bodySmall,
                    color = VietBusColors.Warning)
            }
        }
    }
}

@Composable
private fun RecentTrips(trips: Paged<Trip>, onSeeHistory: () -> Unit) {
    SectionCard {
        SectionTitle("Chuyến đi gần đây") {
            TextButton(onClick = onSeeHistory) { Text("Xem tất cả") }
        }
        when {
            trips.items.isEmpty() && trips.loading -> EmptyText("Đang tải…")
            trips.items.isEmpty() -> EmptyText("Chưa có chuyến đi nào.")
            else -> trips.items.take(3).forEach { TripRow(it) }
        }
    }
}
