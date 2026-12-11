package com.buscard.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.buscard.mobile.data.PortalRoute
import com.buscard.mobile.data.PortalRoutes
import com.buscard.mobile.ui.EmptyText
import com.buscard.mobile.ui.InfoRow
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.Pill
import com.buscard.mobile.ui.SectionCard
import com.buscard.mobile.ui.SectionTitle
import com.buscard.mobile.ui.Tone

/** Tra cứu tuyến: lọc theo mã, tên tuyến hoặc tên trạm; giá đã áp dụng ưu đãi theo đối tượng của hành khách. */
@Composable
fun RoutesScreen(data: PortalRoutes, onOpen: (PortalRoute) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) data.routes else data.routes.filter { r ->
        r.code.lowercase().contains(q) || r.name.lowercase().contains(q) || r.stations.any { it.name.lowercase().contains(q) }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Tìm tuyến hoặc trạm") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            SectionCard {
                Text("Giá của bạn: ${Labels.category(data.category)}", style = MaterialTheme.typography.titleMedium)
                Text(Labels.discount(data.category), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                InfoRow("Vé tháng liên tuyến", priceWithList(data.myInterlinePassPrice, data.interlinePassPrice))
            }
        }
        if (shown.isEmpty()) item { EmptyText(if (data.routes.isEmpty()) "Chưa có tuyến nào." else "Không tìm thấy tuyến phù hợp.") }
        items(shown, key = { it.routeId }) { route -> RouteRow(route) { onOpen(route) } }
    }
}

@Composable
private fun RouteRow(route: PortalRoute, onClick: () -> Unit) {
    SectionCard(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(route.code, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(route.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    "${route.stations.firstOrNull()?.name ?: "?"} ↔ ${route.stations.lastOrNull()?.name ?: "?"} · ${route.stations.size} trạm",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(fareSummary(route), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Chi tiết tuyến: bảng giá (niêm yết và giá của bạn) và danh sách trạm theo thứ tự. */
@Composable
fun RouteDetailScreen(route: PortalRoute, category: String) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(route.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Pill(Labels.routeMode(route.mode), Tone.Info)
        }
        SectionCard {
            SectionTitle("Giá vé")
            Text("Giá của bạn (${Labels.category(category)}); khi có ưu đãi, giá niêm yết ghi trong ngoặc",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            if (route.mode == "DISTANCE") {
                InfoRow("Giá cơ bản", priceWithList(route.myFare, route.baseFare))
                InfoRow("Cộng mỗi trạm", Labels.money(route.farePerStation) + if (route.myFare != route.baseFare) " (trước ưu đãi)" else "")
                InfoRow("Tối đa một chuyến", priceWithList(route.myMaxFare, route.maxFare))
                Spacer(Modifier.height(6.dp))
                Text("Tiền trừ khi quẹt xuống theo số trạm đã đi. Quên quẹt xuống sẽ bị tính giá tối đa.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                InfoRow("Giá một lượt", priceWithList(route.myFare, route.baseFare))
                Spacer(Modifier.height(6.dp))
                Text("Tiền trừ ngay khi quẹt lên xe.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            InfoRow("Vé tháng tuyến này", priceWithList(route.myMonthlyPassPrice, route.monthlyPassPrice))
        }
        SectionCard {
            SectionTitle("Các trạm (${route.stations.size})")
            Spacer(Modifier.height(8.dp))
            route.stations.forEachIndexed { i, s ->
                StationStop(s.name, first = i == 0, last = i == route.stations.lastIndex)
            }
        }
    }
}

@Composable
private fun StationStop(name: String, first: Boolean, last: Boolean) {
    val line = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(40.dp)) {
        Box(Modifier.width(24.dp).fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.width(3.dp).weight(1f).background(if (first) Color.Transparent else line))
                Box(Modifier.size(if (first || last) 14.dp else 10.dp).background(line, CircleShape))
                Box(Modifier.width(3.dp).weight(1f).background(if (last) Color.Transparent else line))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(name, style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (first || last) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private fun fareSummary(r: PortalRoute): String = when {
    r.mode == "DISTANCE" && r.myMaxFare == 0L -> "Miễn phí"
    r.mode == "DISTANCE" -> "${Labels.money(r.myFare)} – ${Labels.money(r.myMaxFare)} / chuyến"
    r.myFare == 0L -> "Miễn phí"
    else -> "${Labels.money(r.myFare)} / lượt"
}

private fun priceWithList(mine: Long, list: Long): String = when {
    mine == list -> Labels.money(mine)
    mine == 0L -> "Miễn phí (niêm yết ${Labels.money(list)})"
    else -> "${Labels.money(mine)} (niêm yết ${Labels.money(list)})"
}
