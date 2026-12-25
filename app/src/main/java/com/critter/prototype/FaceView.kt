package com.critter.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min

// Draws the face from FaceLook.kt. Everything about how it looks and moves is decided there;
// this file only turns its marks into pixels and keeps the clock running.

/**
 * The critter's face in [style], doing [state]. No head and no box: just the face, on whatever
 * is behind it, which is normally the face's own colour. [plate]: draws that colour behind it as a
 * rounded square, only for small previews and for sitting on a wallpaper. [lively] false draws a
 * few times a second instead of every frame, for small previews. [zoom] draws the face bigger
 * within its square, for when it has the whole screen. [voice]: its personality sets how fast it
 * moves and how much it smiles; previews of a face style leave it out.
 */
@Composable
fun Face(
    style: FaceStyle,
    state: FaceState,
    modifier: Modifier = Modifier,
    plate: Boolean = false,
    lively: Boolean = true,
    name: String = "The critter",
    zoom: Float = 1f,
    voice: Personality? = null,
    /** Its dials (0.31): when given, they set how fast the face moves and how much it smiles, in place of [voice]. */
    character: Character? = null,
) {
    val pose = remember { FacePose() }
    pose.tempo = character?.faceTempo ?: voice?.faceTempo ?: 1f
    pose.cheer = character?.faceCheer ?: voice?.faceCheer ?: 1f
    // Read while drawing, so a new frame redraws the face without rebuilding the screen around it.
    var frame by remember { mutableFloatStateOf(0f) }
    val currentState by rememberUpdatedState(state)
    val currentLively by rememberUpdatedState(lively)
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            // Fewer frames when nothing much is moving: asleep, eyes shut, or not showing.
            if (!currentLively || (pose.calm && currentState in quietStates)) delay(90L)
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
            pose.step(currentState, dt)
            frame = pose.time
        }
    }
    Canvas(modifier.semantics { contentDescription = "$name, ${state.spoken}" }) {
        if (frame < 0f) return@Canvas // never true; reading [frame] is what redraws each tick
        val side = min(size.width, size.height)
        val unit = side / 200f
        val left = (size.width - side) / 2f
        val top = (size.height - side) / 2f
        val ground = Color(style.ground)
        if (plate && pose.alpha > 0.01f) {
            drawRoundRect(
                color = ground,
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(side, side),
                cornerRadius = CornerRadius(side * 0.24f),
                alpha = pose.alpha,
            )
        }
        if (pose.alpha <= 0.01f) return@Canvas
        translate(left, top) {
            scale(pose.scale * zoom, pose.scale * zoom, pivot = Offset(side / 2f, side / 2f)) {
                for (mark in faceMarks(style, pose)) drawMark(mark, unit, pose.alpha)
            }
        }
    }
}

/**
 * A value that glides to [target] at [perSecond] (1 / perSecond seconds end to end), starting from
 * [from]. Used to fade the home screen out while the face speaks, and back in after.
 */
@Composable
fun fadeTo(target: Float, from: Float = target, perSecond: Float = 4f): Float {
    var value by remember { mutableFloatStateOf(from) }
    LaunchedEffect(target) {
        var last = withFrameNanos { it }
        while (value != target) {
            val now = withFrameNanos { it }
            val step = (now - last) / 1_000_000_000f * perSecond
            last = now
            value = if (value < target) min(target, value + step) else max(target, value - step)
        }
    }
    return value
}

private val quietStates = setOf(FaceState.Away, FaceState.Asleep, FaceState.Private, FaceState.Rest, FaceState.LowBattery)

private fun pathOf(contours: List<List<Pt>>, closed: Boolean, unit: Float, dx: Float = 0f, dy: Float = 0f): Path {
    val path = Path()
    for (c in contours) {
        if (c.isEmpty()) continue
        path.moveTo((c[0].x + dx) * unit, (c[0].y + dy) * unit)
        for (i in 1 until c.size) path.lineTo((c[i].x + dx) * unit, (c[i].y + dy) * unit)
        if (closed) path.close()
    }
    return path
}

private fun DrawScope.drawMark(mark: Mark, unit: Float, faceAlpha: Float) {
    when (mark) {
        is Mark.Shape -> {
            val path = pathOf(mark.contours, mark.closed, unit, mark.dx, mark.dy)
            val alpha = (mark.alpha * faceAlpha).coerceIn(0f, 1f)
            mark.fill?.let { drawPath(path, Color(it), alpha = alpha) }
            mark.stroke?.let {
                drawPath(
                    path,
                    Color(it),
                    alpha = alpha,
                    style = Stroke(width = mark.width * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
        is Mark.Dot -> {
            val center = Offset(mark.x * unit, mark.y * unit)
            val alpha = (mark.alpha * faceAlpha).coerceIn(0f, 1f)
            val draw: DrawScope.() -> Unit = {
                mark.fill?.let { drawCircle(Color(it), radius = mark.r * unit, center = center, alpha = alpha) }
                mark.stroke?.let {
                    drawCircle(Color(it), radius = mark.r * unit, center = center, alpha = alpha, style = Stroke(width = mark.width * unit))
                }
            }
            val clip = mark.clip
            if (clip != null) clipPath(pathOf(listOf(clip), true, unit)) { draw() } else draw()
        }
        is Mark.Glow -> {
            val center = Offset(mark.x * unit, mark.y * unit)
            val color = Color(mark.color)
            drawCircle(
                brush = Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = center, radius = mark.r * unit),
                radius = mark.r * unit,
                center = center,
                alpha = (mark.alpha * faceAlpha).coerceIn(0f, 1f),
            )
        }
    }
}
