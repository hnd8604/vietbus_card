package com.buscard.mobile.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buscard.mobile.data.PortalTx
import com.buscard.mobile.data.Trip
import com.buscard.mobile.ui.EmptyText
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.LoadMoreFooter
import com.buscard.mobile.ui.Paged
import com.buscard.mobile.ui.Pill
import com.buscard.mobile.ui.Tone
import com.buscard.mobile.ui.theme.VietBusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    cardId: String?,
    trips: Paged<Trip>,
    transactions: Paged<PortalTx>,
    onRefresh: () -> Unit,
    onMoreTrips: () -> Unit,
    onMoreTransactions: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            if (cardId != null) {
                Text("Thẻ $cardId", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
            }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Chuyến đi", "Giao dịch").forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(label) }
                }
            }
        }
        val refreshing = if (tab == 0) trips.loading && trips.items.isEmpty() else transactions.loading && transactions.items.isEmpty()
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)) {
                if (tab == 0) {
                    if (trips.items.isEmpty() && !trips.loading && trips.error == null) item { EmptyText("Chưa có chuyến đi nào.") }
                    items(trips.items, key = { "t" + it.id }) { trip ->
                        TripRow(trip)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item { LoadMoreFooter(trips, onMoreTrips) }
                } else {
                    if (transactions.items.isEmpty() && !transactions.loading && transactions.error == null) {
                        item { EmptyText("Chưa có giao dịch nào.") }
                    }
                    items(transactions.items, key = { "x" + it.txCounter }) { tx ->
                        TxRow(tx)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    item { LoadMoreFooter(transactions, onMoreTransactions) }
                }
            }
        }
    }
}

/** Một chuyến: mã tuyến, trạm lên → trạm xuống, giờ, tiền vé (hoặc vé tháng) và trạng thái. */
@Composable
fun TripRow(trip: Trip) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        RouteBadge(trip.routeCode ?: "#${trip.routeId}")
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                tripPath(trip),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            val time = buildString {
                append(Labels.dateTime(trip.boardTime))
                trip.alightTime?.let { append(" – ").append(Labels.time(it)) }
                trip.stops?.let { append(" · $it trạm") }
            }
            Text(time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (trip.status != "COMPLETED") {
                Spacer(Modifier.height(4.dp))
                Pill(Labels.tripStatus(trip.status), if (trip.status == "OPEN") Tone.Info else Tone.Warning)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            if (trip.passUsed) {
                Text("Vé tháng", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = VietBusColors.Success)
            } else {
                Text(Labels.money(trip.fare + trip.penalty), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            if (trip.penalty > 0) {
                Text("gồm phạt ${Labels.money(trip.penalty)}", style = MaterialTheme.typography.labelSmall, color = VietBusColors.Warning)
            }
        }
    }
}

/** Tuyến đồng giá không quẹt xuống nên chỉ có trạm lên; tuyến theo chặng có đủ hai đầu. */
internal fun tripPath(trip: Trip): String {
    val board = trip.boardStationName ?: "trạm không rõ"
    return when {
        trip.alightStationName != null -> "$board → ${trip.alightStationName}"
        trip.status == "OPEN" -> "Lên tại $board · đang trên xe"
        else -> "Lên tại $board"
    }
}

@Composable
private fun RouteBadge(code: String) {
    Box(
        Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(code, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold)
    }
}

/** Một bản ghi giao dịch có chữ ký thẻ, kèm số dư sau giao dịch. */
@Composable
fun TxRow(tx: PortalTx) {
    val (icon, tint) = when (tx.txType) {
        "TOP_UP" -> Icons.Outlined.AccountBalanceWallet to VietBusColors.Success
        "BUY_PASS" -> Icons.Outlined.ConfirmationNumber to Color(0xFF7C3AED)
        "TAP_OUT" -> Icons.AutoMirrored.Outlined.Logout to VietBusColors.Sky600
        else -> Icons.AutoMirrored.Outlined.Login to VietBusColors.Sky600
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).background(tint.copy(alpha = 0.12f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Labels.txType(tx.txType), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            val where = listOfNotNull(tx.routeCode?.let { "Tuyến $it" }, tx.stationName).joinToString(" · ")
            Text(
                listOf(Labels.dateTime(tx.txTime), where).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                Labels.signedMoney(tx.txType, tx.amount),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                color = if (tx.txType == "TOP_UP") VietBusColors.Success else MaterialTheme.colorScheme.onSurface,
            )
            Text("Dư ${Labels.money(tx.balanceAfter)}", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
