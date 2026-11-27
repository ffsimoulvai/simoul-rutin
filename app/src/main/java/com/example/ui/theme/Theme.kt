package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val ShimulDarkColorScheme = darkColorScheme(
    primary = CyanGlow,
    onPrimary = MidnightNavy,
    primaryContainer = IndigoNebula,
    onPrimaryContainer = CyanGlow,
    secondary = ElectricBlue,
    onSecondary = CosmicAbyss,
    secondaryContainer = Color(0xFF172554),
    onSecondaryContainer = TextPrimary,
    tertiary = MagentaAura,
    onTertiary = CosmicAbyss,
    tertiaryContainer = DeepPlum,
    onTertiaryContainer = MagentaAura,
    background = CosmicAbyss,
    onBackground = TextPrimary,
    surface = MidnightNavy,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    error = CrimsonAlert,
    onError = Color.White
)

val ShimulShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ShimulDarkColorScheme,
        typography = Typography,
        shapes = ShimulShapes,
        content = content
    )
}
