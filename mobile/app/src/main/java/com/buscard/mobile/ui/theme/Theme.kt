package com.buscard.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Cùng bảng màu với VietBus Desktop (UiTheme): xanh Sky-600 chủ đạo trên nền Slate. */
object VietBusColors {
    val Sky600 = Color(0xFF0284C7)
    val Sky700 = Color(0xFF0369A1)
    val Sky400 = Color(0xFF38BDF8)
    val Slate900 = Color(0xFF0F172A)
    val Slate500 = Color(0xFF64748B)
    val Slate200 = Color(0xFFE2E8F0)
    val Slate100 = Color(0xFFF1F5F9)
    val Success = Color(0xFF059669)
    val SuccessBg = Color(0xFFECFDF5)
    val Warning = Color(0xFFD97706)
    val WarningBg = Color(0xFFFFFBEB)
    val Danger = Color(0xFFDC2626)
    val DangerBg = Color(0xFFFEF2F2)
    val Amber = Color(0xFFD97706)
}

private val Light = lightColorScheme(
    primary = VietBusColors.Sky600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = VietBusColors.Sky700,
    secondary = VietBusColors.Slate500,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = VietBusColors.Sky700,
    background = VietBusColors.Slate100,
    onBackground = VietBusColors.Slate900,
    surface = Color.White,
    onSurface = VietBusColors.Slate900,
    surfaceVariant = VietBusColors.Slate100,
    onSurfaceVariant = VietBusColors.Slate500,
    outlineVariant = VietBusColors.Slate200,
    error = VietBusColors.Danger,
    errorContainer = VietBusColors.DangerBg,
)

private val Dark = darkColorScheme(
    primary = VietBusColors.Sky400,
    onPrimary = VietBusColors.Slate900,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    background = Color(0xFF020617),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0F172A),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155),
    error = Color(0xFFF87171),
)

private val AppTypography = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Cỡ chữ lớn cho số dư trên thẻ. */
val BalanceStyle = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)

@Composable
fun VietBusTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
}
