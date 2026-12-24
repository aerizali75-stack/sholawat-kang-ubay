package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.prefs.ThemeMode

private val SholawatDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF031F14),
    primaryContainer = EmeraldPrimaryMuted,
    onPrimaryContainer = EmeraldPrimaryBright,
    secondary = GoldAccent,
    onSecondary = Color(0xFF211A03),
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldBright,
    tertiary = EmeraldPrimaryBright,
    onTertiary = Color(0xFF042116),
    background = EmeraldNight,
    onBackground = TextPrimaryDark,
    surface = EmeraldSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = EmeraldNight,
    surfaceContainerLow = EmeraldDeep,
    surfaceContainer = EmeraldSurface,
    surfaceContainerHigh = EmeraldCard,
    surfaceContainerHighest = EmeraldCardElevated,
    outline = EmeraldOutline,
    outlineVariant = EmeraldOutlineSoft,
    error = ErrorCoral,
    onError = Color(0xFF2E0808),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFD6D6)
)

private val SholawatLightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEEE0),
    onPrimaryContainer = Color(0xFF053827),
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = GoldLightContainer,
    onSecondaryContainer = Color(0xFF3E2D02),
    tertiary = EmeraldPrimary,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = TextPrimaryLight,
    surface = AlabasterSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = AlabasterCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterCard,
    surfaceContainerHigh = AlabasterCardHigh,
    surfaceContainerHighest = Color(0xFFD5E1DA),
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFD8E4DD),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val SholawatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SholawatProTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) SholawatDarkColorScheme else SholawatLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SholawatShapes,
        content = content
    )
}
