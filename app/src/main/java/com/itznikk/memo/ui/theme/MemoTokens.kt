package com.itznikk.memo.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
data class MemoColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val auroraMint: Color,
    val auroraBlue: Color,
    val auroraIris: Color,
    val auroraRose: Color,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val danger: Color,
    val warning: Color,
    val success: Color
)

val DarkMemoColors = MemoColors(
    isDark = true,
    canvas = Color(0xFF080A11),
    surface = Color(0xFF0F131F),
    surfaceElevated = Color(0xFF161B2B),
    surfaceGlass = Color(0xCC151A2A),
    hairline = Color(0x18FFFFFF),
    textPrimary = Color(0xFFF2F5FF),
    textSecondary = Color(0xFF9BA6C0),
    textMuted = Color(0xFF66718B),
    auroraMint = Color(0xFF7CF7D4),
    auroraBlue = Color(0xFF63B3FF),
    auroraIris = Color(0xFFB88BFF),
    auroraRose = Color(0xFFF5A6E6),
    accentPrimary = Color(0xFF7CF7D4),
    onAccentPrimary = Color(0xFF061614),
    danger = Color(0xFFFF6B7A),
    warning = Color(0xFFFFB86B),
    success = Color(0xFF5EE8B5)
)

val LightMemoColors = MemoColors(
    isDark = false,
    canvas = Color(0xFFF4F6FB),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFECF1FA),
    surfaceGlass = Color(0xD9FFFFFF),
    hairline = Color(0x160E1526),
    textPrimary = Color(0xFF0E1422),
    textSecondary = Color(0xFF4E5B74),
    textMuted = Color(0xFF818CA3),
    auroraMint = Color(0xFF10B981),
    auroraBlue = Color(0xFF2B7AE8),
    auroraIris = Color(0xFF7C4DFF),
    auroraRose = Color(0xFFD956B5),
    accentPrimary = Color(0xFF129A78),
    onAccentPrimary = Color(0xFFFFFFFF),
    danger = Color(0xFFD93848),
    warning = Color(0xFFD97706),
    success = Color(0xFF0D9F6E)
)

val LocalMemoColors = staticCompositionLocalOf { DarkMemoColors }

object MemoSpacing {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 28.dp
    val xxl: Dp = 36.dp
}

object MemoShapes {
    val chip = RoundedCornerShape(10.dp)
    val compact = RoundedCornerShape(14.dp)
    val card = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val pill = RoundedCornerShape(100.dp)
}

object MemoMotion {
    val easeOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val snappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val expressiveSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow
    )
    fun <T> standardTween(durationMs: Int = 280) = tween<T>(
        durationMillis = durationMs,
        easing = easeOutExpo
    )
}

val MemoTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)
