package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FlowxExtendedColors(
    val canvasBackground: Color,
    val sidebarBackground: Color,
    val cardBackground: Color,
    val elevatedBackground: Color,
    val glassBorder: Color,
    val dotGrid: Color,
    val neonCyan: Color,
    val neonPurple: Color,
    val neonBlue: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val brandGradient: Brush,
    val cyanPurpleGradient: Brush,
)

private val DarkExtendedColors = FlowxExtendedColors(
    canvasBackground = ObsidianVoid,
    sidebarBackground = ObsidianSurface,
    cardBackground = ObsidianCard,
    elevatedBackground = ObsidianElevated,
    glassBorder = GlassBorder,
    dotGrid = DotGridColor,
    neonCyan = NeonCyan,
    neonPurple = NeonPurple,
    neonBlue = NeonBlue,
    success = EmeraldSuccess,
    warning = AmberWarning,
    error = RoseError,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary,
    textMuted = TextMuted,
    brandGradient = Brush.linearGradient(listOf(NeonCyan, NeonBlue, NeonPurple)),
    cyanPurpleGradient = Brush.horizontalGradient(listOf(NeonCyan, DeepPurple)),
)

private val LightExtendedColors = FlowxExtendedColors(
    canvasBackground = LightCanvas,
    sidebarBackground = LightSurface,
    cardBackground = LightCard,
    elevatedBackground = Color(0xFFEFF3FA),
    glassBorder = LightBorder,
    dotGrid = Color(0xFFCBD5E1),
    neonCyan = Color(0xFF0891B2),
    neonPurple = DeepPurple,
    neonBlue = PrimaryBlue,
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    error = Color(0xFFDC2626),
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = Color(0xFF64748B),
    brandGradient = Brush.linearGradient(listOf(Color(0xFF0891B2), PrimaryBlue, DeepPurple)),
    cyanPurpleGradient = Brush.horizontalGradient(listOf(Color(0xFF0891B2), DeepPurple)),
)

val LocalFlowxColors = staticCompositionLocalOf { DarkExtendedColors }

private val FlowxDarkColorScheme = darkColorScheme(
    primary = NeonBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = NeonCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = Color(0xFF164E63),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = NeonPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4C1D95),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = Color(0xFF1E2638),
    error = RoseError,
    onError = Color.White,
)

private val FlowxLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = DeepPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = Color(0xFFF1F5F9),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val FlowxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FlowxTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FlowxDarkColorScheme else FlowxLightColorScheme
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalFlowxColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = FlowxShapes,
            content = content,
        )
    }
}
