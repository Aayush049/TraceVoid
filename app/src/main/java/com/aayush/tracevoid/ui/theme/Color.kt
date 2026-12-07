package com.aayush.tracevoid.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Obsidian Telemetry — Surface & Accent Tokens
val VoidBackground = Color(0xFF080B10)
val SurfaceContainerLow = Color(0xFF0F141C)
val SurfaceContainer = Color(0xFF151B26)
val SurfaceContainerHigh = Color(0xFF1C2432)
val OutlineVariant = Color(0xFF242E3E)
val OnSurfacePrimary = Color(0xFFE6EDF5)
val OnSurfaceSecondary = Color(0xFF8B98AB)
val OutlineQuiet = Color(0xFF526075)

val TelemetryCyan = Color(0xFF22D3EE)
val TelemetryCyanContainer = Color(0xFF0E3A47)
val SlateIce = Color(0xFF60A5FA)
val SlateIceContainer = Color(0xFF132843)

// Locked Semantic Status Tokens
val SafeEmerald = Color(0xFF10B981)
val SafeEmeraldTint = Color(0x2410B981) // ~14% alpha

val WarnAmber = Color(0xFFF59E0B)
val WarnAmberTint = Color(0x24F59E0B) // ~14% alpha

val ThreatRose = Color(0xFFF43F5E)
val ThreatRoseTint = Color(0x24F43F5E) // ~14% alpha

val NeutralSlate = Color(0xFF94A3B8)
val NeutralSlateTint = Color(0x1F94A3B8) // ~12% alpha

/**
 * Semantic color palette for threat levels, privacy grades, and Obsidian Telemetry borders.
 */
@Immutable
data class TraceVoidSemanticColors(
    val safe: Color = SafeEmerald,
    val safeTint: Color = SafeEmeraldTint,
    val warn: Color = WarnAmber,
    val warnTint: Color = WarnAmberTint,
    val blocked: Color = ThreatRose,
    val blockedTint: Color = ThreatRoseTint,
    val neutral: Color = NeutralSlate,
    val neutralTint: Color = NeutralSlateTint,
    val cardBorder: Color = OutlineVariant,
    val quietOutline: Color = OutlineQuiet,
    val cyanAccent: Color = TelemetryCyan,
    val cyanContainer: Color = TelemetryCyanContainer,
    val slateIce: Color = SlateIce,
)

val LocalTraceVoidColors = staticCompositionLocalOf { TraceVoidSemanticColors() }
