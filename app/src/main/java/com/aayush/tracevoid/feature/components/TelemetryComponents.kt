package com.aayush.tracevoid.feature.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aayush.tracevoid.domain.model.ConnectionRecord
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.model.ThreatLevel
import com.aayush.tracevoid.ui.theme.SurfaceContainer
import com.aayush.tracevoid.ui.theme.SurfaceContainerHigh
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LOG_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())

fun formatTimestamp(timestampMs: Long): String {
    return if (timestampMs <= 0L) "--:--:--" else LOG_TIME_FORMATTER.format(Instant.ofEpochMilli(timestampMs))
}

/**
 * Border-first Obsidian Telemetry container with `0.dp` shadow elevation, `1.dp` hairline border,
 * and optional `0.985f` press detent when clickable.
 */
@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color = SurfaceContainer,
    borderColor: Color = TraceVoidThemeTokens.colors.cardBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "card_press_scale",
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val mono = TraceVoidThemeTokens.mono
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.uppercase(),
            style = mono.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = mono.caption,
                color = TraceVoidThemeTokens.colors.cyanAccent,
            )
        }
    }
}

@Composable
fun ThreatLevelBadge(
    threatLevel: ThreatLevel,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val (label, fg, bg) = when (threatLevel) {
        ThreatLevel.SAFE -> Triple("SAFE", tokens.safe, tokens.safeTint)
        ThreatLevel.SUSPICIOUS -> Triple("WARN", tokens.warn, tokens.warnTint)
        ThreatLevel.BLOCKED -> Triple("BLOCKED", tokens.blocked, tokens.blockedTint)
    }

    StatusPill(text = label, foreground = fg, background = bg, modifier = modifier)
}

@Composable
fun PrivacyGradeBadge(
    grade: PrivacyGrade,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val (fg, bg) = when (grade) {
        PrivacyGrade.A, PrivacyGrade.B -> tokens.safe to tokens.safeTint
        PrivacyGrade.C -> tokens.warn to tokens.warnTint
        PrivacyGrade.D, PrivacyGrade.F -> tokens.blocked to tokens.blockedTint
    }

    Box(
        modifier = modifier
            .background(color = bg, shape = RoundedCornerShape(8.dp))
            .border(1.dp, fg.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = grade.name,
            style = mono.metricMedium,
            color = fg,
        )
    }
}

@Composable
fun ProtocolBadge(
    protocol: String,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    StatusPill(
        text = protocol,
        foreground = tokens.neutral,
        background = tokens.neutralTint,
        modifier = modifier,
    )
}

@Composable
fun StatusPill(
    text: String,
    foreground: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val mono = TraceVoidThemeTokens.mono
    Box(
        modifier = modifier
            .background(color = background, shape = RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = mono.badge,
            color = foreground,
            maxLines = 1,
        )
    }
}

@Composable
fun ConnectionRowCard(
    record: ConnectionRecord,
    modifier: Modifier = Modifier,
    isFreshBlocked: Boolean = false,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    var expanded by remember(record.id) { mutableStateOf(false) }
    var highlightActive by remember(record.id, isFreshBlocked) { mutableStateOf(isFreshBlocked) }

    LaunchedEffect(record.id, isFreshBlocked) {
        if (isFreshBlocked) {
            delay(60L)
            highlightActive = false
        }
    }

    val animatedBg by animateColorAsState(
        targetValue = if (highlightActive) {
            tokens.blocked.copy(alpha = 0.16f)
        } else {
            SurfaceContainer
        },
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "fresh_blocked_decay",
    )

    val borderColor = when {
        record.threatLevel == ThreatLevel.BLOCKED -> tokens.blocked.copy(alpha = 0.35f)
        record.threatLevel == ThreatLevel.SUSPICIOUS -> tokens.warn.copy(alpha = 0.30f)
        else -> tokens.cardBorder
    }

    ObsidianCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)),
        containerColor = animatedBg,
        borderColor = borderColor,
        onClick = { expanded = !expanded },
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = record.domain ?: "${record.destinationIp}:${record.destinationPort}",
                    style = mono.domain,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                ThreatLevelBadge(threatLevel = record.threatLevel)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = record.appName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ProtocolBadge(protocol = record.protocol)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTimestamp(record.timestampMs),
                    style = mono.endpoint,
                    color = tokens.quietOutline,
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = tokens.cardBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailLine(label = "PACKAGE", value = record.packageName)
                    DetailLine(
                        label = "ENDPOINT",
                        value = "${record.destinationIp}:${record.destinationPort}",
                    )
                    DetailLine(
                        label = "CATEGORY",
                        value = record.trackerCategory ?: "Unclassified",
                    )
                    DetailLine(
                        label = "BYTES",
                        value = "${record.bytesTransferred} B",
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val mono = TraceVoidThemeTokens.mono
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = mono.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = mono.endpoint,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun EmptyTelemetryState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    ObsidianCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = SurfaceContainerHigh.copy(alpha = 0.45f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
