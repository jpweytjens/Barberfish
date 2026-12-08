package com.jpweytjens.barberfish.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jpweytjens.barberfish.BuildConfig
import com.jpweytjens.barberfish.R
import com.jpweytjens.barberfish.datatype.shared.MutedTextGrey
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WaterFill = Color(0xFFEAF0F3)
private val WaterLine = Color(0xFFC9D3D8)

/** The water reaches below the back button, so the button floats over water, never over text. */
private val WATER_HEIGHT = 72.dp
private val FISH_SIZE = 34.dp

/** How far below the waterline the fish rests, so only its dorsal fin shows. */
private val FISH_SUBMERSION = 24.dp

private val RestingFishFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private const val RESTING_FISH_ALPHA = 0.45f
private const val QUIP_EVERY = 5
private const val QUIP_SHOWN_MS = 2800L
private const val QUIP_FADE_MS = 500
private const val LEAP_MS = 1400
private const val SWAY_MS = 2400

/** The leap's phases, as fractions of its progress: dive and swim left, arc out, swim back. */
private const val TAKE_OFF = 0.15f
private const val LANDING = 0.85f
private const val SPLASH_SPAN = 0.25f

internal val FOOTER_QUIPS =
    listOf(
        "Barberfish clean hammerheads. This one cleans yours.",
        "No hammerheads were harmed.",
        "Made a long way from any sea.",
        "Cleaning station open.",
    )

/** The one-liner a leap earns: every fifth leap, the next in [FOOTER_QUIPS], round and round. */
internal fun footerQuip(leaps: Int): String? =
    if (leaps > 0 && leaps % QUIP_EVERY == 0) {
        FOOTER_QUIPS[(leaps / QUIP_EVERY - 1) % FOOTER_QUIPS.size]
    } else {
        null
    }

/**
 * The config screen's sign-off: the version and maker, over a waterline from which the barberfish's
 * fin pokes. Screenshot mode leaves the version out, so shots do not change with each release.
 *
 * The fin sways only while the footer is on screen and leaps when tapped; every fifth leap a
 * one-liner fades in above the signature.
 */
@Composable
internal fun ConfigFooter(screenshotMode: Boolean) {
    val scope = rememberCoroutineScope()
    var onScreen by remember { mutableStateOf(false) }
    var leaps by remember { mutableIntStateOf(0) }
    var quip by remember { mutableStateOf("") }
    var quipShown by remember { mutableStateOf(false) }
    val quipAlpha by
        animateFloatAsState(if (quipShown) 1f else 0f, tween(QUIP_FADE_MS), label = "quip")
    val leap = remember { Animatable(0f) }
    val airborne = leap.isRunning
    val sway = rememberSway(active = onScreen && !screenshotMode && !airborne)

    Column(
        modifier =
            Modifier.fillMaxWidth().onGloballyPositioned {
                onScreen = !it.boundsInWindow().isEmpty
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Signature(quip, quipAlpha, screenshotMode)
        Pond(leap, sway) {
            // A tap while the fish is in the air is ignored, and not counted toward a one-liner.
            if (leap.isRunning) return@Pond
            leaps += 1
            footerQuip(leaps)?.let { line ->
                quip = line
                quipShown = true
                scope.launch {
                    delay(QUIP_SHOWN_MS)
                    quipShown = false
                }
            }
            scope.launch {
                leap.animateTo(1f, tween(LEAP_MS, easing = LinearEasing))
                leap.snapTo(0f)
            }
        }
    }
}

/**
 * The one-liner's slot, kept laid out while hidden so nothing jumps, over the version and maker.
 */
@Composable
private fun Signature(quip: String, quipAlpha: Float, screenshotMode: Boolean) {
    Text(
        quip,
        color = MutedTextGrey,
        fontSize = 12.sp,
        fontStyle = FontStyle.Italic,
        textAlign = TextAlign.Center,
        minLines = 2,
        modifier = Modifier.padding(horizontal = 16.dp).alpha(quipAlpha),
    )
    if (!screenshotMode) {
        Text(
            "${stringResource(R.string.extension_name)} ${BuildConfig.VERSION_NAME}",
            color = MutedTextGrey,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
    Text(
        "made by Johannes in the Flemish Ardennes",
        color = MutedTextGrey,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
    )
}

/**
 * The fish under the waterline, posed by [leap] progress and [sway]; [onTap] when its fin is hit.
 */
@Composable
private fun Pond(
    leap: Animatable<Float, AnimationVector1D>,
    sway: State<Float>,
    onTap: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().height(WATER_HEIGHT),
        contentAlignment = Alignment.TopCenter,
    ) {
        val lit = leap.isRunning && leap.value in TAKE_OFF..LANDING
        Image(
            painter = painterResource(R.drawable.ic_logo_bar),
            contentDescription = null,
            colorFilter = if (lit) null else RestingFishFilter,
            alpha = if (lit) 1f else RESTING_FISH_ALPHA,
            modifier =
                Modifier.offset(y = FISH_SUBMERSION).size(FISH_SIZE).graphicsLayer {
                    val pose = leapPose(leap.value)
                    translationX = (pose.x.dp + SWAY_DP.dp * sway.value).toPx()
                    translationY = pose.y.dp.toPx()
                    rotationZ = pose.rotation + SWAY_DEGREES * sway.value
                },
        )
        Waterline(Modifier.matchParentSize().padding(top = FISH_SIZE)) { leap.value }
        // A target wider than the fin, so the fin is easy to hit.
        val currentOnTap by rememberUpdatedState(onTap)
        Box(
            modifier =
                Modifier.size(width = 72.dp, height = 48.dp).pointerInput(Unit) {
                    detectTapGestures { currentOnTap() }
                }
        )
    }
}

private const val SWAY_DP = 4f
private const val SWAY_DEGREES = 3f

/** A slow back-and-forth in [-1, 1] while [active]; a still 0 otherwise, drawing no frames. */
@Composable
private fun rememberSway(active: Boolean): State<Float> {
    if (!active) return remember { mutableStateOf(0f) }
    return rememberInfiniteTransition(label = "sway")
        .animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    tween(SWAY_MS, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse,
                ),
            label = "sway",
        )
}

/** Where the fish is, in dp from its resting place, and its tilt in degrees. */
private data class Pose(val x: Float, val y: Float, val rotation: Float)

private const val LEAP_REACH = 40f
private const val LEAP_HEIGHT = 120f
private const val UNDERWATER = 14f

/**
 * The fish's pose at [progress] through a leap. It dives and swims left out of sight, arcs out of
 * the water to the right, then swims back under the surface and rises to its resting fin.
 */
private fun leapPose(progress: Float): Pose =
    when {
        progress <= 0f -> Pose(0f, 0f, 0f)
        progress < TAKE_OFF -> {
            val s = progress / TAKE_OFF
            Pose(-LEAP_REACH * s, UNDERWATER * s, -40f * s)
        }
        progress <= LANDING -> {
            val s = (progress - TAKE_OFF) / (LANDING - TAKE_OFF)
            Pose(
                x = -LEAP_REACH + 2 * LEAP_REACH * s,
                y = UNDERWATER - LEAP_HEIGHT * sin(PI.toFloat() * s),
                rotation = -40f + 90f * s,
            )
        }
        else -> {
            val s = (progress - LANDING) / (1f - LANDING)
            Pose(LEAP_REACH * (1 - s), UNDERWATER * (1 - s), 0f)
        }
    }

/**
 * A gentle wave along the top edge, filled below so whatever sits under it is hidden. A splash ring
 * spreads where the fish leaves the water and where it comes back in.
 */
@Composable
private fun Waterline(modifier: Modifier, leapProgress: () -> Float) {
    Canvas(modifier) {
        val crest = 3.dp.toPx()
        val waveLength = 40.dp.toPx()
        val wave =
            Path().apply {
                moveTo(0f, crest)
                var x = 0f
                while (x < size.width) {
                    quadraticTo(x + waveLength / 4, 0f, x + waveLength / 2, crest)
                    quadraticTo(x + waveLength * 3 / 4, 2 * crest, x + waveLength, crest)
                    x += waveLength
                }
            }
        val body =
            Path().apply {
                addPath(wave)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
        drawPath(body, WaterFill)
        drawPath(wave, WaterLine, style = Stroke(width = 1.2.dp.toPx()))

        val progress = leapProgress()
        for ((at, dx) in listOf(TAKE_OFF to -LEAP_REACH, LANDING to LEAP_REACH)) {
            val s = (progress - at) / SPLASH_SPAN
            if (s !in 0f..1f) continue
            val ring = Size(30.dp.toPx(), 6.dp.toPx()) * (0.4f + 1.4f * s)
            drawOval(
                color = WaterLine,
                topLeft =
                    Offset(size.width / 2 + dx.dp.toPx() - ring.width / 2, crest - ring.height / 2),
                size = ring,
                alpha = 1f - s,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
    }
}
