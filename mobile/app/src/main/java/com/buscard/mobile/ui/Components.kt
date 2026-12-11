package com.buscard.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.buscard.mobile.ui.theme.VietBusColors

/** Khung trắng bo góc dùng cho mọi khối nội dung. */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Mức độ của banner/huy hiệu: màu luôn đi kèm biểu tượng và chữ, không dùng màu đơn thuần. */
enum class Tone { Info, Success, Warning, Danger }

private fun Tone.fg(): Color = when (this) {
    Tone.Info -> VietBusColors.Sky700
    Tone.Success -> VietBusColors.Success
    Tone.Warning -> Color(0xFFB45309)
    Tone.Danger -> VietBusColors.Danger
}

private fun Tone.bg(): Color = when (this) {
    Tone.Info -> Color(0xFFE0F2FE)
    Tone.Success -> VietBusColors.SuccessBg
    Tone.Warning -> VietBusColors.WarningBg
    Tone.Danger -> VietBusColors.DangerBg
}

@Composable
fun Banner(tone: Tone, icon: ImageVector, title: String, body: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().background(tone.bg(), RoundedCornerShape(12.dp)).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icon, contentDescription = null, tint = tone.fg(), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, color = tone.fg(), style = MaterialTheme.typography.labelLarge)
            if (body != null) {
                Text(body, color = Color(0xFF334155), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun Pill(text: String, tone: Tone, modifier: Modifier = Modifier) {
    Text(
        text,
        color = tone.fg(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.background(tone.bg(), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

fun statusTone(status: String): Tone = when (status) {
    "ACTIVE" -> Tone.Success
    "NOT_ACTIVATED", "EXPIRED" -> Tone.Warning
    else -> Tone.Danger
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.CloudOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
        Spacer(Modifier.padding(6.dp))
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.padding(6.dp))
        Button(onClick = onRetry) { Text("Thử lại") }
    }
}

@Composable
fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Cuối danh sách phân trang: nút tải thêm, vòng quay khi đang tải, hoặc lỗi. */
@Composable
fun LoadMoreFooter(paged: Paged<*>, onLoadMore: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        when {
            paged.loading -> CircularProgressIndicator(Modifier.size(28.dp))
            paged.error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(paged.error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onLoadMore) { Text("Thử lại") }
            }
            paged.hasMore -> TextButton(onClick = onLoadMore) { Text("Tải thêm (${paged.items.size}/${paged.total})") }
        }
    }
}

/** Một dòng nhãn - giá trị trong các khối thông tin. */
@Composable
fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = TextAlign.End,
            modifier = Modifier.weight(1.4f))
    }
}
