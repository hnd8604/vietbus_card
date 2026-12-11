package com.buscard.mobile.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buscard.mobile.domain.MonthSummary
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.SectionCard
import com.buscard.mobile.ui.SectionTitle
import com.buscard.mobile.ui.theme.VietBusColors

/** Chi tiêu theo tháng: số liệu tháng đang chọn, biểu đồ cột 6 tháng và bảng số liệu đầy đủ. */
@Composable
fun StatsScreen(cardId: String?, months: List<MonthSummary>) {
    var selected by remember(months) { mutableIntStateOf(months.lastIndex) }
    val current = months.getOrNull(selected)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (cardId != null) {
            Text("Thẻ $cardId · ${months.size} tháng gần nhất", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (current != null) {
            SectionCard {
                Text(Labels.monthLong(current.month), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row {
                    Kpi("Tổng chi", Labels.money(current.totalSpend), Modifier.weight(1f))
                    Kpi("Số lượt đi", "${current.trips}", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    Kpi("Tiền đi xe", Labels.money(current.rideSpend), Modifier.weight(1f), small = true)
                    Kpi("Vé tháng", Labels.money(current.passSpend), Modifier.weight(1f), small = true)
                }
                Spacer(Modifier.height(12.dp))
                Kpi("Đã nạp", Labels.money(current.topUp), small = true)
            }
        }
        SectionCard {
            SectionTitle("Chi tiêu theo tháng")
            Text("Chạm vào một cột để xem chi tiết tháng đó.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            SpendBarChart(months, selected, onSelect = { selected = it })
        }
        SectionCard {
            SectionTitle("Bảng số liệu")
            Spacer(Modifier.height(8.dp))
            TableRow("Tháng", "Lượt", "Đi xe", "Vé tháng", header = true)
            months.asReversed().forEach { m ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow(Labels.month(m.month), "${m.trips}", Labels.money(m.rideSpend), Labels.money(m.passSpend))
            }
        }
        Text(
            "Số liệu tính từ các giao dịch có chữ ký thẻ đã đồng bộ về máy chủ; chuyến chưa đồng bộ sẽ được cộng sau.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Kpi(label: String, value: String, modifier: Modifier = Modifier, small: Boolean = false) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TableRow(a: String, b: String, c: String, d: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(a, style = style, color = color, modifier = Modifier.weight(0.8f))
        Text(b, style = style, color = color, modifier = Modifier.weight(0.6f), textAlign = TextAlign.End)
        Text(c, style = style, color = color, modifier = Modifier.weight(1.2f), textAlign = TextAlign.End)
        Text(d, style = style, color = color, modifier = Modifier.weight(1.2f), textAlign = TextAlign.End)
    }
}

/**
 * Biểu đồ cột một chuỗi (tổng chi mỗi tháng), không cần chú giải. Cột mảnh bo 4dp ở đầu, chạm đáy trục; lưới mờ;
 * chỉ ghi số trên cột đang chọn. Màu Sky-600 (nền sáng) / Sky-500 (nền tối) đã kiểm định độ tương phản.
 */
@Composable
private fun SpendBarChart(months: List<MonthSummary>, selected: Int, onSelect: (Int) -> Unit) {
    val dark = isSystemInDarkTheme()
    val bar = if (dark) Color(0xFF0EA5E9) else VietBusColors.Sky600
    val barMuted = bar.copy(alpha = 0.45f)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    val valueStyle = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
    val max = (months.maxOfOrNull { it.totalSpend } ?: 0L).coerceAtLeast(1L)
    val description = months.joinToString("; ") { "${Labels.monthLong(it.month)}: ${Labels.money(it.totalSpend)}" }

    Canvas(
        Modifier.fillMaxWidth().height(200.dp).testTag("spendChart")
            .semantics { contentDescription = "Biểu đồ chi tiêu. $description" }
            .pointerInput(months) {
                detectTapGestures { pos ->
                    if (months.isNotEmpty()) {
                        val slot = size.width / months.size
                        onSelect((pos.x / slot).toInt().coerceIn(0, months.lastIndex))
                    }
                }
            },
    ) {
        val labelH = 22.dp.toPx()
        val valueH = 20.dp.toPx()
        val plotTop = valueH
        val plotBottom = size.height - labelH
        val plotH = plotBottom - plotTop
        // lưới mờ: đáy và nửa giá trị lớn nhất
        listOf(0f, 0.5f, 1f).forEach { f ->
            val y = plotBottom - plotH * f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (months.isEmpty()) return@Canvas
        val slot = size.width / months.size
        val barW = (slot * 0.5f).coerceAtMost(28.dp.toPx())
        months.forEachIndexed { i, m ->
            val cx = slot * i + slot / 2
            val h = plotH * (m.totalSpend.toFloat() / max)
            if (h > 0f) {
                roundedTopBar(if (i == selected) bar else barMuted, cx - barW / 2, plotBottom - h, barW, h, 4.dp.toPx())
            }
            label(measurer, Labels.month(m.month), cx, plotBottom + 4.dp.toPx(),
                labelStyle.copy(color = if (i == selected) ink else muted))
            if (i == selected) {
                label(measurer, compactMoney(m.totalSpend), cx, (plotBottom - h - valueH).coerceAtLeast(0f),
                    valueStyle.copy(color = ink))
            }
        }
    }
}

/** Cột bo góc trên, đáy phẳng chạm trục. */
private fun DrawScope.roundedTopBar(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float) {
    val radius = r.coerceAtMost(h).coerceAtMost(w / 2)
    val path = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = x, top = y, right = x + w, bottom = y + h,
                topLeftCornerRadius = CornerRadius(radius), topRightCornerRadius = CornerRadius(radius),
                bottomLeftCornerRadius = CornerRadius.Zero, bottomRightCornerRadius = CornerRadius.Zero,
            ),
        )
    }
    drawPath(path, color)
}

private fun DrawScope.label(measurer: TextMeasurer, text: String, cx: Float, top: Float,
                            style: androidx.compose.ui.text.TextStyle) {
    val layout = measurer.measure(text, style)
    val x = (cx - layout.size.width / 2f).coerceIn(0f, (size.width - layout.size.width).coerceAtLeast(0f))
    drawText(layout, topLeft = Offset(x, top))
}

/** 125000 → "125k", 38500 → "38,5k", 1250000 → "1,25tr": nhãn ngắn trên cột. */
internal fun compactMoney(v: Long): String = when {
    v >= 1_000_000 -> String.format(java.util.Locale.forLanguageTag("vi-VN"), "%.2ftr", v / 1_000_000.0)
        .replace(",00tr", "tr")
    v >= 1_000 && v % 1_000 == 0L -> "${v / 1_000}k"
    v >= 1_000 -> String.format(java.util.Locale.forLanguageTag("vi-VN"), "%.1fk", v / 1_000.0)
    else -> "$v đ"
}

