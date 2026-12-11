package com.buscard.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.buscard.mobile.data.PortalCard
import com.buscard.mobile.data.PortalMe
import com.buscard.mobile.ui.Banner
import com.buscard.mobile.ui.InfoRow
import com.buscard.mobile.ui.Labels
import com.buscard.mobile.ui.SectionCard
import com.buscard.mobile.ui.SectionTitle
import com.buscard.mobile.ui.Tone
import com.buscard.mobile.ui.theme.VietBusColors

@Composable
fun AccountScreen(
    me: PortalMe,
    server: String,
    onChangePassword: () -> Unit,
    onHelp: () -> Unit,
    onLogout: () -> Unit,
) {
    var confirmLogout by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Text(initials(me.fullName), style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(me.fullName, style = MaterialTheme.typography.titleMedium)
                    Text("@${me.username}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            InfoRow("Đối tượng", Labels.category(me.category))
            InfoRow("Ưu đãi", Labels.discount(me.category))
            InfoRow("Số thẻ", "${me.cards.size}")
        }
        SectionCard {
            SectionTitle("Thẻ của tôi")
            me.cards.forEach { c ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(c.cardId, Labels.cardStatus(c.status) + (c.cardExpiry?.let { " · hạn ${Labels.date(it)}" } ?: ""))
            }
            Spacer(Modifier.height(4.dp))
            Text("Họ tên, ngày sinh, ảnh được mã hóa trên thẻ; xem và sửa tại máy bán vé bằng mã PIN.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionCard {
            MenuRow(Icons.Outlined.Key, "Đổi mật khẩu", onChangePassword)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuRow(Icons.AutoMirrored.Outlined.HelpOutline, "Hướng dẫn & liên hệ quầy", onHelp)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuRow(Icons.AutoMirrored.Outlined.Logout, "Đăng xuất", { confirmLogout = true }, danger = true)
        }
        Text("Máy chủ: $server", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Đăng xuất?") },
            text = { Text("Bạn sẽ cần nhập lại mật khẩu ở lần mở ứng dụng sau.") },
            confirmButton = { TextButton(onClick = { confirmLogout = false; onLogout() }) { Text("Đăng xuất") } },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Hủy") } },
        )
    }
}

@Composable
private fun MenuRow(icon: ImageVector, text: String, onClick: () -> Unit, danger: Boolean = false) {
    val color = if (danger) VietBusColors.Danger else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (danger) color else MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(text, color = color, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (!danger) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts ->
        when (parts.size) {
            0 -> "?"
            1 -> parts[0].take(1)
            else -> parts[parts.size - 2].take(1) + parts.last().take(1)
        }
    }.uppercase()

/** Đổi mật khẩu: 8-200 ký tự, khác mật khẩu cũ và tên đăng nhập (Backend kiểm tra lại). */
@Composable
fun ChangePasswordScreen(username: String, onSubmit: (String, String, (String?) -> Unit) -> Unit, onDone: () -> Unit) {
    var old by rememberSaveable { mutableStateOf("") }
    var new1 by rememberSaveable { mutableStateOf("") }
    var new2 by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard {
            PasswordField(old, { old = it }, "Mật khẩu hiện tại", "oldPassword")
            Spacer(Modifier.height(10.dp))
            PasswordField(new1, { new1 = it }, "Mật khẩu mới (ít nhất 8 ký tự)", "newPassword")
            Spacer(Modifier.height(10.dp))
            PasswordField(new2, { new2 = it }, "Nhập lại mật khẩu mới", "newPassword2")
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Banner(Tone.Danger, Icons.Outlined.ErrorOutline, error!!)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    error = localPasswordError(username, old, new1, new2)
                    if (error == null) {
                        busy = true
                        onSubmit(old, new1) { e -> busy = false; error = e; if (e == null) onDone() }
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Đổi mật khẩu")
            }
        }
        Text("Sau khi đổi, các thiết bị khác đang đăng nhập tài khoản này sẽ bị đăng xuất.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Kiểm tra trước khi gửi, cùng quy tắc với Backend (PasswordPolicy). */
internal fun localPasswordError(username: String, old: String, new1: String, new2: String): String? = when {
    old.isEmpty() -> "Nhập mật khẩu hiện tại"
    new1.length < 8 -> "Mật khẩu mới phải có ít nhất 8 ký tự"
    new1.length > 200 -> "Mật khẩu mới tối đa 200 ký tự"
    new1.equals(username, ignoreCase = true) -> "Mật khẩu mới không được trùng tên đăng nhập"
    new1 == old -> "Mật khẩu mới phải khác mật khẩu cũ"
    new1 != new2 -> "Hai lần nhập mật khẩu mới không khớp"
    else -> null
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, tag: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Outlined.Lock, null) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

/**
 * Báo mất: mất thẻ thì không còn thẻ và PIN, nên xác nhận bằng mật khẩu tài khoản. Thẻ bị khóa ngay và không mở lại
 * được trên app.
 */
@Composable
fun ReportLostDialog(card: PortalCard, onConfirm: (String, String, (String?) -> Unit) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        icon = { Icon(Icons.Outlined.ReportProblem, null, tint = VietBusColors.Danger) },
        title = { Text("Báo mất thẻ ${card.cardId}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Thẻ sẽ bị khóa ngay, không quẹt được nữa. Số dư ${Labels.money(card.balance)} vẫn được giữ; " +
                    "ra quầy để cấp thẻ mới và chuyển số dư. Hủy báo mất chỉ làm được tại quầy.",
                    style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = reason, onValueChange = { if (it.length <= 150) reason = it },
                    label = { Text("Lý do (không bắt buộc)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("Mật khẩu tài khoản") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true, modifier = Modifier.fillMaxWidth().testTag("lostPassword"),
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (password.isEmpty()) { error = "Nhập mật khẩu để xác nhận"; return@Button }
                    busy = true; error = null
                    onConfirm(password, reason) { e -> busy = false; error = e; if (e == null) onDismiss() }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = VietBusColors.Danger),
            ) { Text(if (busy) "Đang khóa…" else "Khóa thẻ") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Hủy") } },
    )
}

/** Hướng dẫn sử dụng và thông tin quầy (nội dung tĩnh cho bản demo). */
@Composable
fun HelpScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HelpItem(Icons.Outlined.AccountBalanceWallet, "Nạp tiền",
            "Tại quầy hoặc máy bán vé: chạm thẻ, nhập PIN, chọn số tiền. Số dư trên app cập nhật sau khi giao dịch " +
                "được đồng bộ về máy chủ.")
        HelpItem(Icons.Outlined.ConfirmationNumber, "Mua, gia hạn vé tháng",
            "Tại máy bán vé, trừ vào số dư trên thẻ. Vé một tuyến hoặc liên tuyến; khi vé còn hạn, quẹt thẻ chỉ ghi lượt, " +
                "không trừ tiền.")
        HelpItem(Icons.Outlined.ReportProblem, "Khi mất thẻ",
            "Vào Thẻ của tôi → Báo mất thẻ, nhập mật khẩu tài khoản. Thẻ bị khóa ngay. Ra quầy mang giấy tờ tùy thân " +
                "để được cấp thẻ mới; số dư và vé tháng còn hạn được chuyển sang.")
        HelpItem(Icons.Outlined.Lock, "Quên mã PIN hoặc thẻ bị khóa",
            "Nhập sai PIN 5 lần thẻ sẽ tự khóa. Mang thẻ ra quầy để được mở khóa và đặt lại PIN.")
        HelpItem(Icons.Outlined.Key, "Quên mật khẩu tài khoản",
            "Ra quầy, chạm thẻ và nhập PIN để đặt lại mật khẩu.")
        SectionCard {
            SectionTitle("Quầy VietBus")
            Spacer(Modifier.height(8.dp))
            ContactRow(Icons.Outlined.Place, "Quầy bán vé tại các bến đầu tuyến")
            ContactRow(Icons.Outlined.Schedule, "6:00 – 20:00, tất cả các ngày trong tuần")
            ContactRow(Icons.Outlined.Phone, "Tổng đài hỗ trợ: 1900 0000 (demo)")
        }
    }
}

@Composable
private fun HelpItem(icon: ImageVector, title: String, body: String) {
    SectionCard {
        Row(verticalAlignment = Alignment.Top) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ContactRow(icon: ImageVector, text: String) {
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
