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
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = SageContainer,
    onSecondaryContainer = OnSageContainer,
    tertiary = BrassAccent,
    onTertiary = Color.White,
    tertiaryContainer = BrassContainer,
    onTertiaryContainer = OnBrassContainer,
    background = TabletopCream,
    onBackground = WalnutDark,
    surface = TabletopSurface,
    onSurface = WalnutDark,
    surfaceVariant = TabletopSurfaceVariant,
    onSurfaceVariant = WalnutMedium,
    outline = WalnutLight,
    outlineVariant = MapleWood,
    surfaceContainerLowest = TabletopCard,
    surfaceContainerLow = TabletopSurface,
    surfaceContainer = TabletopSurfaceVariant,
    surfaceContainerHigh = MapleWood
)

private val DarkColorScheme = darkColorScheme(
    primary = TerracottaDarkPrimary,
    onPrimary = Color(0xFF470D05),
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = TerracottaContainer,
    secondary = Color(0xFF9ED4A5),
    onSecondary = Color(0xFF0A3815),
    secondaryContainer = Color(0xFF214E2A),
    onSecondaryContainer = SageContainer,
    tertiary = Color(0xFFF3C669),
    onTertiary = Color(0xFF3E2900),
    tertiaryContainer = Color(0xFF5A3D00),
    onTertiaryContainer = BrassContainer,
    background = StudyDarkBg,
    onBackground = StudyLightText,
    surface = StudyDarkSurface,
    onSurface = StudyLightText,
    surfaceVariant = StudyDarkSurfaceVariant,
    onSurfaceVariant = StudyMutedText,
    outline = Color(0xFF8C735B),
    outlineVariant = Color(0xFF4B3A2C),
    surfaceContainerLowest = Color(0xFF15100C),
    surfaceContainerLow = StudyDarkSurface,
    surfaceContainer = StudyDarkSurfaceVariant,
    surfaceContainerHigh = Color(0xFF403328)
)

val TabletopShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TabletopShapes,
        content = content
    )
}
