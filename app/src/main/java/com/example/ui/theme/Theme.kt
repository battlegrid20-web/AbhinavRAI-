package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class BookSemanticColors(
    val gaveRed: Color,
    val gaveRedContainer: Color,
    val gotGreen: Color,
    val gotGreenContainer: Color,
    val warningAmber: Color,
    val warningAmberContainer: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val cardBorder: Color
)

val LocalBookColors = staticCompositionLocalOf {
    BookSemanticColors(
        gaveRed = CreditRed,
        gaveRedContainer = CreditRedSoft,
        gotGreen = ReceivedGreen,
        gotGreenContainer = ReceivedGreenSoft,
        warningAmber = WarningAmber,
        warningAmberContainer = WarningAmberSoft,
        heroGradientStart = RoyalBlue,
        heroGradientEnd = RoyalBlueDeep,
        cardBorder = BorderSlate
    )
}

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueSoft,
    onPrimaryContainer = RoyalBlueDeep,
    secondary = RoyalBlueLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = RoyalBlueDark,
    tertiary = ReceivedGreen,
    onTertiary = Color.White,
    tertiaryContainer = ReceivedGreenSoft,
    onTertiaryContainer = ReceivedGreen,
    error = CreditRed,
    onError = Color.White,
    errorContainer = CreditRedSoft,
    onErrorContainer = CreditRed,
    background = IceBlueBg,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = TextSecondary,
    outline = BorderSlate,
    outlineVariant = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF0A192F),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = RoyalBlueLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = ReceivedGreenDarkText,
    onTertiary = Color(0xFF052E16),
    tertiaryContainer = ReceivedGreenDarkBg,
    onTertiaryContainer = ReceivedGreenDarkText,
    error = CreditRedDarkText,
    onError = Color(0xFF450A0A),
    errorContainer = CreditRedDarkBg,
    onErrorContainer = CreditRedDarkText,
    background = DarkBackground,
    onBackground = Color(0xFFF8FAFC),
    surface = DarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = DarkBorder,
    outlineVariant = Color(0xFF1E293B)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BookDigitalWorkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) {
        BookSemanticColors(
            gaveRed = CreditRedDarkText,
            gaveRedContainer = CreditRedDarkBg,
            gotGreen = ReceivedGreenDarkText,
            gotGreenContainer = ReceivedGreenDarkBg,
            warningAmber = WarningAmberDarkText,
            warningAmberContainer = WarningAmberDarkBg,
            heroGradientStart = Color(0xFF1E3A8A),
            heroGradientEnd = Color(0xFF0F172A),
            cardBorder = DarkBorder
        )
    } else {
        BookSemanticColors(
            gaveRed = CreditRed,
            gaveRedContainer = CreditRedSoft,
            gotGreen = ReceivedGreen,
            gotGreenContainer = ReceivedGreenSoft,
            warningAmber = WarningAmber,
            warningAmberContainer = WarningAmberSoft,
            heroGradientStart = RoyalBlue,
            heroGradientEnd = RoyalBlueDeep,
            cardBorder = BorderSlate
        )
    }

    CompositionLocalProvider(LocalBookColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
