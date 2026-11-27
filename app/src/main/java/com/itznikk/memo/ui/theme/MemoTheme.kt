package com.itznikk.memo.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.itznikk.memo.data.preferences.ThemeMode

@Composable
fun MemoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val memoColors = if (isDark) DarkMemoColors else LightMemoColors
    val context = LocalContext.current

    val materialScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> darkColorScheme(
            primary = memoColors.accentPrimary,
            onPrimary = memoColors.onAccentPrimary,
            secondary = memoColors.auroraBlue,
            tertiary = memoColors.auroraIris,
            background = memoColors.canvas,
            onBackground = memoColors.textPrimary,
            surface = memoColors.surface,
            onSurface = memoColors.textPrimary,
            surfaceVariant = memoColors.surfaceElevated,
            onSurfaceVariant = memoColors.textSecondary,
            outline = memoColors.hairline,
            error = memoColors.danger
        )
        else -> lightColorScheme(
            primary = memoColors.accentPrimary,
            onPrimary = memoColors.onAccentPrimary,
            secondary = memoColors.auroraBlue,
            tertiary = memoColors.auroraIris,
            background = memoColors.canvas,
            onBackground = memoColors.textPrimary,
            surface = memoColors.surface,
            onSurface = memoColors.textPrimary,
            surfaceVariant = memoColors.surfaceElevated,
            onSurfaceVariant = memoColors.textSecondary,
            outline = memoColors.hairline,
            error = memoColors.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalMemoColors provides memoColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = MemoTypography,
            content = content
        )
    }
}
