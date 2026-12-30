package com.boardverse.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BrandNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EAF8),
    onPrimaryContainer = BrandNavy,
    secondary = EmeraldAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F5EA),
    onSecondaryContainer = Color(0xFF003B29),
    tertiary = CoralAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7DF),
    onTertiaryContainer = Color(0xFF5D1D0D),
    background = BrandCream,
    onBackground = BrandNavy,
    surface = BrandSurface,
    onSurface = BrandNavy,
    surfaceVariant = BrandSurfaceVariant,
    onSurfaceVariant = Color(0xFF536076),
    outline = NeutralOutline,
    outlineVariant = Color(0xFFE8E4DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8AB4FF),
    onPrimary = DarkBackground,
    primaryContainer = Color(0xFF213558),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = Color(0xFF4CD7A9),
    onSecondary = Color(0xFF003322),
    secondaryContainer = Color(0xFF0F4C38),
    onSecondaryContainer = Color(0xFFCCF5E6),
    tertiary = Color(0xFFFF967D),
    onTertiary = Color(0xFF4E1406),
    tertiaryContainer = Color(0xFF6B2514),
    onTertiaryContainer = Color(0xFFFFE0D8),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = NeutralOutlineDark,
    outlineVariant = Color(0xFF283754),
)

val BoardVerseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BoardVerseTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BoardVerseTypography,
        shapes = BoardVerseShapes,
        content = content
    )
}
