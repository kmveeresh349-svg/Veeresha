package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = PureWhite,
    primaryContainer = SoftIceBlue,
    onPrimaryContainer = DeepNavy,
    secondary = CobaltBlue,
    onSecondary = PureWhite,
    secondaryContainer = ColorTokens.SecondaryContainerLight,
    onSecondaryContainer = DeepNavy,
    tertiary = WarmGold,
    onTertiary = MidnightNavy,
    tertiaryContainer = SoftGoldBg,
    onTertiaryContainer = PendingAmber,
    background = MistSurface,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftIceBlue,
    onSurfaceVariant = InkSecondary,
    outline = BorderBlueTint,
    outlineVariant = BorderBlueTint,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonErrorBg,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = ColorTokens.LightBluePrimary,
    onPrimary = MidnightNavy,
    primaryContainer = RoyalNavy,
    onPrimaryContainer = PureWhite,
    secondary = WarmGold,
    onSecondary = MidnightNavy,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = PureWhite,
    tertiary = WarmGold,
    onTertiary = MidnightNavy,
    background = DarkBackground,
    onBackground = PureWhite,
    surface = DarkSurface,
    onSurface = PureWhite,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = ColorTokens.DarkOnSurfaceVariant,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ColorTokens.DarkError,
    onError = MidnightNavy
)

private object ColorTokens {
    val SecondaryContainerLight = androidx.compose.ui.graphics.Color(0xFFE0EAFF)
    val LightBluePrimary = androidx.compose.ui.graphics.Color(0xFF93C5FD)
    val DarkOnSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFCBD5E1)
    val DarkError = androidx.compose.ui.graphics.Color(0xFFFCA5A5)
}

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EbookStoreTheme(
    isKannada: Boolean = false,
    darkTheme: Boolean = false, // White & Dark Blue brand identity by default
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme && isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isKannada = isKannada),
        shapes = AppShapes,
        content = content
    )
}
