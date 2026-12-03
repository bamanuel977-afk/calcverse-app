package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class CalcverseExtendedColors(
    val success: Color,
    val successContainer: Color,
    val keyNumber: Color,
    val keyOperator: Color,
    val keyFunction: Color,
    val keyClear: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

val LocalCalcverseColors = staticCompositionLocalOf {
    CalcverseExtendedColors(
        success = SuccessGreenDark,
        successContainer = SuccessContainerDark,
        keyNumber = DarkKeySurface,
        keyOperator = DarkKeyOperator,
        keyFunction = DarkCardElevated,
        keyClear = ErrorContainerDark,
        cardBorder = DarkOutline,
        subtleSurface = DarkCardElevated
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletContainerDark,
    onPrimaryContainer = OnVioletContainerDark,
    secondary = CyanSecondary,
    onSecondary = Color(0xFF062329),
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = OnCyanContainerDark,
    tertiary = VioletPrimaryDark,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = Color(0xFF15171F),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkCardElevated,
    surfaceContainerHighest = Color(0xFF2B2E3D),
    outline = DarkOutline,
    outlineVariant = Color(0xFF252836),
    error = ErrorRedDark,
    onError = Color(0xFF3E0A0D),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightColorScheme = lightColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = VioletContainerLight,
    onPrimaryContainer = OnVioletContainerLight,
    secondary = CyanSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = OnCyanContainerLight,
    tertiary = VioletPrimary,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightCardElevated,
    surfaceContainerHighest = Color(0xFFE4E6F1),
    outline = LightOutline,
    outlineVariant = Color(0xFFE7E9F2),
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkExtendedColors = CalcverseExtendedColors(
    success = SuccessGreenDark,
    successContainer = SuccessContainerDark,
    keyNumber = DarkKeySurface,
    keyOperator = DarkKeyOperator,
    keyFunction = DarkCardElevated,
    keyClear = ErrorContainerDark,
    cardBorder = DarkOutline,
    subtleSurface = DarkCardElevated
)

private val LightExtendedColors = CalcverseExtendedColors(
    success = SuccessGreenLight,
    successContainer = SuccessContainerLight,
    keyNumber = LightKeySurface,
    keyOperator = LightKeyOperator,
    keyFunction = LightCardElevated,
    keyClear = ErrorContainerLight,
    cardBorder = LightOutline,
    subtleSurface = LightCardElevated
)

val CalcverseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode {
    SYSTEM, DARK, LIGHT
}

@Composable
fun CalcverseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalCalcverseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalcverseTypography,
            shapes = CalcverseShapes,
            content = content
        )
    }
}
