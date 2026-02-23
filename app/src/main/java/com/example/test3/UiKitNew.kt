// Shared UI kit: colors, Board, PalaceBackdrop, AnimatedNightSkyline, itd.
package com.example.test3

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas


/* =====================  PALETTE  ===================== */

val MintBg       = Color(0xFFD5EED9)
val BoardYellow  = Color(0xCCFFF7CC)
val BoardBorder  = Color(0xFF0F3D2E)
val Ink          = Color(0xFF111111)

// Night skyline palette
val NightBuilding = Color(0xFF0D1B2A)
val NightEdge     = Color(0xFF1B2A41)
val WindowOn      = Color(0xFFFFF5A8)
val WindowOff     = Color(0xFF13293D)

/* =====================  COMPOSABLES  ===================== */

/** Translucent “yellow board” with rounded corners and green outline. */
@Composable
fun Board(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .border(
                BorderStroke(3.dp, BoardBorder.copy(alpha = 0.85f)),
                RoundedCornerShape(12.dp)
            )
            .background(BoardYellow, RoundedCornerShape(12.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}

/** Big faint background image (e.g., Palace of Culture) that behaves like a watermark. */
@Composable
fun PalaceBackdrop(
    modifier: Modifier = Modifier,
    @DrawableRes res: Int,
    alpha: Float = 0.20f
) {
    Box(modifier) {
        Image(
            painter = painterResource(id = res),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .graphicsLayer(alpha = alpha)
        )
    }
}

/** Reusable header “Witajcie w / Warszawie”. */
@Composable
fun WarsawHeader(
    modifier: Modifier = Modifier,
    titleColor: Color = Color.Black,
    subtitleColor: Color = BoardBorder
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Witajcie w",
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Serif,
            color = subtitleColor
        )
        Text(
            "Warszawie",
            fontSize = 48.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Serif,
            color = titleColor
        )
    }
}

/**
 * Animated night skyline:
 * - Buildings grow up one-by-one with fade & slight rise
 * - Randomized width/height per building
 * - Window grid with ~litProbability lights on
 */
@Composable
fun AnimatedNightSkyline(
    modifier: Modifier = Modifier,
    buildingCount: Int = 8,
    maxHeight: Dp = 200.dp,
    minHeightFraction: Float = 0.45f,
    maxHeightFraction: Float = 0.95f,
    minWidthDp: Dp = 20.dp,
    maxWidthDp: Dp = 46.dp,
    windowWidthDp: Dp = 6.dp,
    windowHeightDp: Dp = 8.dp,
    windowGapXDp: Dp = 6.dp,
    windowGapYDp: Dp = 8.dp,
    litProbability: Float = 0.38f,         // ~38% of windows lit
    durationPer: Int = 650,
    delayBetween: Int = 120
) {
    val density = LocalDensity.current

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(buildingCount) { i ->
            val anim = remember { Animatable(0f) }
            val rng = remember(i) { java.util.Random(i * 13L + 7L) }

            // stable randomized size per building
            val hFrac = remember(i) {
                (minHeightFraction + rng.nextFloat() * (maxHeightFraction - minHeightFraction))
                    .coerceIn(0.3f, 1f)
            }
            val wDp = remember(i) {
                val w = minWidthDp.value + rng.nextFloat() * (maxWidthDp.value - minWidthDp.value)
                w.dp
            }

            LaunchedEffect(Unit) {
                delay((i * delayBetween).toLong())
                anim.animateTo(1f, animationSpec = tween(durationPer, easing = FastOutSlowInEasing))
            }

            val targetHeight = maxHeight * hFrac

            // Building container
            Box(
                Modifier
                    .width(wDp)
                    .height(targetHeight * anim.value)     // grows upward
                    .graphicsLayer {
                        alpha = anim.value
                        translationY = (1f - anim.value) * 28f
                    }
                    .background(NightBuilding, RoundedCornerShape(6.dp))
                    .border(BorderStroke(2.dp, NightEdge), RoundedCornerShape(6.dp))
                    .padding(6.dp) // inner padding for windows grid
            ) {
                // Windows grid via Canvas (efficient)
                Canvas(Modifier.fillMaxSize()) {
                    val winW = with(density) { windowWidthDp.toPx() }
                    val winH = with(density) { windowHeightDp.toPx() }
                    val gapX = with(density) { windowGapXDp.toPx() }
                    val gapY = with(density) { windowGapYDp.toPx() }

                    val cols = ((size.width + gapX) / (winW + gapX)).toInt().coerceAtLeast(1)
                    val rows = ((size.height + gapY) / (winH + gapY)).toInt().coerceAtLeast(1)

                    var y = 0f
                    repeat(rows) { r ->
                        var x = 0f
                        repeat(cols) { c ->
                            // deterministic randomness per window (stable across recompositions)
                            val seed = i * 10_007 + r * 503 + c * 97
                            val on = java.util.Random(seed.toLong()).nextFloat() < litProbability

                            // Off window (dark), then overlay "on" if lit
                            drawRoundRect(
                                color = WindowOff,
                                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                size = androidx.compose.ui.geometry.Size(winW, winH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                                alpha = 0.6f
                            )
                            if (on) {
                                drawRoundRect(
                                    color = WindowOn,
                                    topLeft = androidx.compose.ui.geometry.Offset(x, y),
                                    size = androidx.compose.ui.geometry.Size(winW, winH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f),
                                    alpha = 0.95f
                                )
                            }
                            x += winW + gapX
                        }
                        y += winH + gapY
                    }

                    // tiny rooftop for variety
                    if (rng.nextFloat() < 0.35f) {
                        val antennaW = size.width * (0.08f + rng.nextFloat() * 0.06f)
                        val antennaH = size.height * (0.08f + rng.nextFloat() * 0.10f)
                        drawRect(
                            color = NightEdge,
                            topLeft = androidx.compose.ui.geometry.Offset(
                                (size.width - antennaW) / 2f,
                                -antennaH * 0.25f
                            ),
                            size = androidx.compose.ui.geometry.Size(antennaW, antennaH),
                            alpha = 0.9f
                        )
                    }
                }
            }
        }
    }
}

/* =====================  SHORTHANDS  ===================== */

/** Convenience wrapper to drop a header with default styling. */
@Composable
fun WarsawHeaderBoarded() {
    Board {
        WarsawHeader()
    }
}
