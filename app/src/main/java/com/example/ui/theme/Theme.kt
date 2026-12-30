package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = KidzoCobalt,
    onPrimary = Color.White,
    primaryContainer = KidzoDashboardBlue,
    onPrimaryContainer = KidzoInk,
    secondary = KidzoDriverAccent,
    onSecondary = Color.White,
    secondaryContainer = KidzoDriverOrangeSoft,
    onSecondaryContainer = KidzoDriverInk,
    tertiary = KidzoParentAccent,
    onTertiary = Color.White,
    tertiaryContainer = KidzoParentGreenSoft,
    onTertiaryContainer = KidzoParentInk,
    background = KidzoAdminBg,
    onBackground = KidzoInk,
    surface = KidzoWarmCard,
    onSurface = KidzoInk,
    surfaceVariant = KidzoAdminLine,
    onSurfaceVariant = KidzoInkMuted,
    outline = KidzoAdminLine,
    error = KidzoSosRed,
    onError = Color.White,
    errorContainer = KidzoSosRedSoft,
    onErrorContainer = KidzoSosRed,
)

private val DarkColorScheme = darkColorScheme(
    primary = KidzoDashboardBlue,
    onPrimary = KidzoInk,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = KidzoDriverOrange,
    onSecondary = KidzoDriverInk,
    secondaryContainer = KidzoDarkDriverCard,
    onSecondaryContainer = KidzoWarmCream,
    tertiary = KidzoParentGreen,
    onTertiary = KidzoParentInk,
    tertiaryContainer = KidzoDarkParentBg,
    onTertiaryContainer = KidzoParentGreenSoft,
    background = KidzoDarkBg,
    onBackground = KidzoDarkInk,
    surface = KidzoDarkCard,
    onSurface = KidzoDarkInk,
    surfaceVariant = KidzoDarkLine,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = KidzoDarkLine,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF7F1D1D),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
)

val KidzoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KidzoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Keep intentional Kidzo brand hues rather than overriding with dynamic wallpaper colors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = KidzoTypography,
        shapes = KidzoShapes,
        content = content,
    )
}
