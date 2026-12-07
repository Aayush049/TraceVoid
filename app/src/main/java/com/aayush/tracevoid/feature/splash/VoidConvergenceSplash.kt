package com.aayush.tracevoid.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.aayush.tracevoid.ui.theme.TraceVoidThemeTokens
import com.aayush.tracevoid.ui.theme.VoidBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Cold-start **"Void Convergence"** animated splash overlay (~1.15s total):
 * 1. `0ms–450ms`: Geometric shield/void outline traces in `#22D3EE` via [PathMeasure].
 * 2. `450ms–850ms`: Outward hairline ripple (`0.25f -> 0f` alpha) + wordmark & caption fade-up (`6.dp`).
 * 3. `850ms–1150ms`: `250ms` crossfade handoff into the dashboard.
 */
@Composable
fun VoidConvergenceSplash(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = TraceVoidThemeTokens.colors
    val mono = TraceVoidThemeTokens.mono

    val strokeProgress = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val textProgress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Phase 1: 0ms - 450ms — Shield outline path trace
        strokeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        )

        // Phase 2: 450ms - 850ms — Hairline ripple + wordmark/caption fade-up
        val rippleJob = launch {
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            )
        }
        val textJob = launch {
            textProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            )
        }
        rippleJob.join()
        textJob.join()

        // Hold briefly before 250ms crossfade handoff (850ms - 1150ms)
        delay(50L)
        exitAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        )
        onSplashFinished()
    }

    val cyanColor = tokens.cyanAccent
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(exitAlpha.value)
            .background(VoidBackground)
            .testTag("void_convergence_splash"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(modifier = Modifier.size(112.dp)) {
                val width = size.width
                val height = size.height
                val center = Offset(width / 2f, height / 2f)

                val shieldPath = Path().apply {
                    moveTo(width * 0.50f, height * 0.14f)
                    lineTo(width * 0.80f, height * 0.27f)
                    lineTo(width * 0.80f, height * 0.52f)
                    cubicTo(
                        width * 0.80f,
                        height * 0.71f,
                        width * 0.67f,
                        height * 0.85f,
                        width * 0.50f,
                        height * 0.90f,
                    )
                    cubicTo(
                        width * 0.33f,
                        height * 0.85f,
                        width * 0.20f,
                        height * 0.71f,
                        width * 0.20f,
                        height * 0.52f,
                    )
                    lineTo(width * 0.20f, height * 0.27f)
                    close()
                }

                // Single faint hairline ripple radiating outward during phase 2
                val ripple = rippleProgress.value
                if (ripple > 0f && ripple < 1f) {
                    val rippleAlpha = 0.25f * (1f - ripple)
                    val radius = (width * 0.34f) + (width * 0.26f * ripple)
                    drawCircle(
                        color = cyanColor.copy(alpha = rippleAlpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }

                pathMeasure.setPath(shieldPath, forceClosed = false)
                val tracedPath = Path()
                pathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = pathMeasure.length * strokeProgress.value,
                    destination = tracedPath,
                    startWithMoveTo = true,
                )

                drawPath(
                    path = tracedPath,
                    color = cyanColor,
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Subtle void node at center once trace completes
                if (textProgress.value > 0f) {
                    drawCircle(
                        color = cyanColor.copy(alpha = 0.9f * textProgress.value),
                        radius = 3.dp.toPx(),
                        center = Offset(center.x, height * 0.52f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .alpha(textProgress.value)
                    .offset {
                        val yPx = ((1f - textProgress.value) * 6.dp.toPx()).roundToInt()
                        IntOffset(x = 0, y = yPx)
                    },
            ) {
                Text(
                    text = "TraceVoid",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "LOCAL NETWORK SENTRY",
                    style = mono.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
