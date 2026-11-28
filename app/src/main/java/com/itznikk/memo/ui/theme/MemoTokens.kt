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
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassElevatedTop: Color,
    val glassElevatedBottom: Color,
    val glassRimLight: Color,
    val glassRimShadow: Color,
    val glassSpecular: Color,
    val glassSheet: Color,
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
    canvas = Color(0xFF060913),
    surface = Color(0x9E131A2E),
    surfaceElevated = Color(0xB81C2642),
    surfaceGlass = Color(0xBD141D34),
    glassFillTop = Color(0x36FFFFFF),
    glassFillBottom = Color(0x149BB8FF),
    glassElevatedTop = Color(0x47FFFFFF),
    glassElevatedBottom = Color(0x219BC4FF),
    glassRimLight = Color(0x66FFFFFF),
    glassRimShadow = Color(0x1863B3FF),
    glassSpecular = Color(0x2BFFFFFF),
    glassSheet = Color(0xE80F1629),
    hairline = Color(0x2EFFFFFF),
    textPrimary = Color(0xFFF5F8FF),
    textSecondary = Color(0xFFB3C0DC),
    textMuted = Color(0xFF7B89A8),
    auroraMint = Color(0xFF7CF7D4),
    auroraBlue = Color(0xFF63B3FF),
    auroraIris = Color(0xFFB88BFF),
    auroraRose = Color(0xFFF5A6E6),
    accentPrimary = Color(0xFF7CF7D4),
    onAccentPrimary = Color(0xFF051814),
    danger = Color(0xFFFF6B7A),
    warning = Color(0xFFFFB86B),
    success = Color(0xFF5EE8B5)
)

val LightMemoColors = MemoColors(
    isDark = false,
    canvas = Color(0xFFEAF0FB),
    surface = Color(0xB8FFFFFF),
    surfaceElevated = Color(0xD6FFFFFF),
    surfaceGlass = Color(0xCCFFFFFF),
    glassFillTop = Color(0xD8FFFFFF),
    glassFillBottom = Color(0x92EDF4FF),
    glassElevatedTop = Color(0xEEFFFFFF),
    glassElevatedBottom = Color(0xB5E6F0FF),
    glassRimLight = Color(0xFAFFFFFF),
    glassRimShadow = Color(0x243B6CB7),
    glassSpecular = Color(0x88FFFFFF),
    glassSheet = Color(0xEEFAFCFF),
    hairline = Color(0x30213A66),
    textPrimary = Color(0xFF0D1426),
    textSecondary = Color(0xFF435370),
    textMuted = Color(0xFF7585A3),
    auroraMint = Color(0xFF0FA87E),
    auroraBlue = Color(0xFF2878E8),
    auroraIris = Color(0xFF7A4BFF),
    auroraRose = Color(0xFFD956B5),
    accentPrimary = Color(0xFF0F9674),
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
    val chip = RoundedCornerShape(12.dp)
    val compact = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(24.dp)
    val dialog = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    val pill = RoundedCornerShape(100.dp)
}

object MemoMotion {
    val easeOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val snappySpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val expressiveSpring = spring<Float>(
        dampingRatio = 0.76f,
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
