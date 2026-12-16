package com.kodersoft.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightArcadeColorScheme = lightColorScheme(
    primary = ArcadeCoral,
    onPrimary = Color.White,
    primaryContainer = ArcadeCoralContainer,
    onPrimaryContainer = ArcadeCoralDark,
    secondary = ArcadeAqua,
    onSecondary = Color.White,
    secondaryContainer = ArcadeAquaContainer,
    onSecondaryContainer = ArcadeAquaDark,
    tertiary = ArcadeGold,
    onTertiary = ArcadeNavy,
    tertiaryContainer = ArcadeGoldContainer,
    onTertiaryContainer = ArcadeNavy,
    background = ArcadeCream,
    onBackground = ArcadeNavy,
    surface = ArcadeSurface,
    onSurface = ArcadeNavy,
    surfaceVariant = ArcadeSurfaceWarm,
    onSurfaceVariant = ArcadeInkSecondary,
    surfaceContainerLowest = ArcadeSurface,
    surfaceContainerLow = ArcadeCream,
    surfaceContainer = ArcadeSurfaceWarm,
    surfaceContainerHigh = ArcadeSurfaceMuted,
    outline = ArcadeOutline,
    outlineVariant = ArcadeOutline
)

private val DarkArcadeColorScheme = darkColorScheme(
    primary = ArcadeCoral,
    onPrimary = Color.White,
    primaryContainer = ArcadeCoralDark,
    onPrimaryContainer = ArcadeCoralContainer,
    secondary = ArcadeAqua,
    onSecondary = ArcadeNavy,
    secondaryContainer = ArcadeAquaDark,
    onSecondaryContainer = ArcadeAquaContainer,
    tertiary = ArcadeGold,
    onTertiary = ArcadeNavy,
    tertiaryContainer = ArcadeGoldDark,
    onTertiaryContainer = ArcadeGoldContainer,
    background = DarkArcadeBg,
    onBackground = DarkArcadeOnSurface,
    surface = DarkArcadeSurface,
    onSurface = DarkArcadeOnSurface,
    surfaceVariant = DarkArcadeSurfaceHigh,
    onSurfaceVariant = Color(0xFFB5C4E3),
    surfaceContainer = DarkArcadeSurface,
    surfaceContainerHigh = DarkArcadeSurfaceHigh,
    outline = DarkArcadeOutline
)

val ArcadeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun StrikeMotionTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkArcadeColorScheme else LightArcadeColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ArcadeShapes,
        content = content
    )
}
