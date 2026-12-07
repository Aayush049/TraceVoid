package com.aayush.tracevoid.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val ObsidianColorScheme = darkColorScheme(
    primary = TelemetryCyan,
    onPrimary = VoidBackground,
    primaryContainer = TelemetryCyanContainer,
    onPrimaryContainer = OnSurfacePrimary,
    secondary = SlateIce,
    onSecondary = VoidBackground,
    secondaryContainer = SlateIceContainer,
    onSecondaryContainer = OnSurfacePrimary,
    tertiary = SafeEmerald,
    onTertiary = VoidBackground,
    background = VoidBackground,
    onBackground = OnSurfacePrimary,
    surface = VoidBackground,
    onSurface = OnSurfacePrimary,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = OnSurfaceSecondary,
    surfaceContainerLowest = VoidBackground,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHigh,
    outline = OutlineQuiet,
    outlineVariant = OutlineVariant,
    error = ThreatRose,
    onError = OnSurfacePrimary,
    errorContainer = ThreatRoseTint,
    onErrorContainer = ThreatRose,
)

val TraceVoidShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/**
 * Convenience accessor for TraceVoid semantic colors and tabular monospace typography.
 */
object TraceVoidThemeTokens {
    val colors: TraceVoidSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTraceVoidColors.current

    val mono: TraceVoidMonoTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalTraceVoidMonoTypography.current
}

/**
 * Applies the dark-first **Obsidian Telemetry** Material 3 theme.
 *
 * [dynamicColor] defaults to `false` so OS wallpaper palettes never clash with semantic
 * security colors (`#10B981`, `#F59E0B`, `#F43F5E`).
 */
@Composable
fun TraceVoidTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = true,
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalTraceVoidColors provides TraceVoidSemanticColors(),
        LocalTraceVoidMonoTypography provides TraceVoidMonoTypography(),
    ) {
        MaterialTheme(
            colorScheme = ObsidianColorScheme,
            typography = Typography,
            shapes = TraceVoidShapes,
            content = content,
        )
    }
}
