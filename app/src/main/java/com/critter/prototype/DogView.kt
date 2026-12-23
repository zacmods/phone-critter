package com.critter.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

// The dog on screen: its clocks and where it looks. DogDrawing.kt draws it.

/** Where the owner last touched the screen (in whole-screen pixels) and when, for the critter to look at. */
object Attention {
    var touchAt by mutableStateOf<Offset?>(null)
        private set

    /** SystemClock.elapsedRealtime() of the last touch. */
    var touchedAt by mutableLongStateOf(-1L)
        private set

    fun touched(at: Offset) {
        touchAt = at
        touchedAt = SystemClock.elapsedRealtime()
    }
}

/** Animation clocks. Read only while drawing, so they redraw the dog without rebuilding the screen. */
private class DogMotion {
    var time by mutableFloatStateOf(0f)
    var wag by mutableFloatStateOf(0f)
    var breath by mutableFloatStateOf(0f)
    var stride by mutableFloatStateOf(0f)

    /** 0 facing you, 1 side-on (walking). Eases between the two. */
    var turn by mutableFloatStateOf(0f)

    /** Where it's looking, eased so its eyes and head glide rather than jump. */
    var lookX by mutableFloatStateOf(0f)
    var lookY by mutableFloatStateOf(0f)
    var lid by mutableFloatStateOf(0f)

    /** Seconds since the current move (stretch, circle) began. Starts long past, so nothing plays. */
    var gestureTime by mutableFloatStateOf(99f)
}

private fun wagSpeed(mood: Mood) = when (mood) {
    Mood.Excited -> 18f
    Mood.Alert -> 12f
    Mood.Wary -> 0f
    Mood.Happy -> 9f
    Mood.Eating -> 6f
    Mood.Sleepy -> 3f
    Mood.Napping, Mood.Bedtime, Mood.Resting, Mood.Private -> 0f
}

private fun breathSpeed(mood: Mood) = when (mood) {
    Mood.Napping, Mood.Bedtime, Mood.Resting -> 1.6f
    Mood.Sleepy -> 2.2f
    else -> 3f
}

private fun ease(value: Float, target: Float, rate: Float, dt: Float): Float =
    value + (target - value) * (rate * dt).coerceAtMost(1f)

@Composable
private fun rememberDogMotion(
    mood: Mood,
    walking: Boolean,
    running: Boolean,
    touchDirection: () -> Look?,
    gesture: Gesture?,
    gestureCount: Int,
): DogMotion {
    val motion = remember { DogMotion() }
    val currentMood by rememberUpdatedState(mood)
    val currentWalking by rememberUpdatedState(walking)
    val currentTouch by rememberUpdatedState(touchDirection)
    val currentGesture by rememberUpdatedState(gesture)
    LaunchedEffect(gestureCount) {
        if (gestureCount > 0) motion.gestureTime = 0f
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val m = currentMood
            val moving = currentGesture?.let { motion.gestureTime < it.seconds } == true
            // Fewer frames while it sleeps: looks the same, costs far less battery.
            if (sleeping(m) && !moving) delay(70L)
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
            motion.time += dt
            motion.wag += dt * wagSpeed(m)
            motion.breath += dt * breathSpeed(m)
            motion.gestureTime += dt
            if (currentWalking) motion.stride += dt * 9f
            // Turning to walk, or back to face you, takes about a fifth of a second.
            motion.turn = if (currentWalking) minOf(1f, motion.turn + dt * 5f) else maxOf(0f, motion.turn - dt * 5f)

            val sinceTouch = if (Attention.touchedAt < 0L) -1L else SystemClock.elapsedRealtime() - Attention.touchedAt
            val target = lookFor(
                sinceTouch = sinceTouch,
                touch = currentTouch(),
                t = motion.time,
                attentive = m == Mood.Excited || m == Mood.Alert || m == Mood.Wary,
                eating = m == Mood.Eating,
            )
            // Eyes follow a touch quickly; lids open quickly and close slowly.
            motion.lookX = ease(motion.lookX, target.x, 8f, dt)
            motion.lookY = ease(motion.lookY, target.y, 8f, dt)
            motion.lid = ease(motion.lid, target.lid, if (target.lid < motion.lid) 10f else 1.2f, dt)
        }
    }
    return motion
}

/**
 * The critter's avatar. [activity] is what it's doing when nothing else is going on,
 * and [facingRight] turns it around so its tail trails behind when it walks right.
 * [touchDirection] says which way the owner's last touch was from it (see PlayArea), and
 * [gesture] is a ritual move, started again each time [gestureCount] goes up.
 */
@Composable
fun Dog(
    mood: Mood,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    activity: Idle = Idle.Sitting,
    facingRight: Boolean = false,
    touchDirection: () -> Look? = { null },
    gesture: Gesture? = null,
    gestureCount: Int = 0,
    species: Species = Species.Dog,
) {
    val walking = activity == Idle.Walking
    val sniffing = activity == Idle.Sniffing && (mood == Mood.Happy || mood == Mood.Sleepy)
    val motion = rememberDogMotion(mood, walking, animate, touchDirection, gesture, gestureCount)

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val progress = if (gesture == null) 2f else motion.gestureTime / gesture.seconds
            val moving = gesture != null && progress < 1f
            val stretch = if (moving && gesture == Gesture.Stretch) stretchAmount(progress) else 0f
            val yawn = moving && gesture == Gesture.Stretch && yawning(progress)
            val circle = if (moving && gesture == Gesture.Circle) circleSqueeze(progress) else null
            val hop = if (walking) abs(sin(motion.stride)) * 0.5f else 0f
            drawDog(
                DogPose(
                    mood = mood, t = motion.time, wag = motion.wag, breath = motion.breath, stride = motion.stride,
                    turn = motion.turn, facingRight = facingRight, look = Look(motion.lookX, motion.lookY, motion.lid),
                    sniffing = sniffing, hop = hop, stretch = stretch, yawn = yawn, circle = circle, species = species,
                ),
            )
        }

        if (mood == Mood.Excited) {
            for (i in 0..2) FloatingSymbol("♥", Tongue, i, { motion.time }, rise = 90f, drift = (i - 1) * 34f)
        }
        if (mood == Mood.Alert) {
            FloatingSymbol("!", Tag, 2, { motion.time }, rise = 60f, drift = 0f)
        }
        if (mood == Mood.Wary) {
            for (i in 0..1) FloatingSymbol("grr", Collar, i, { motion.time }, rise = 50f, drift = (i * 2 - 1) * 40f)
        }
        if (mood == Mood.Napping || mood == Mood.Bedtime || mood == Mood.Resting) {
            for (i in 0..2) FloatingSymbol("z", Color(0xFF8FA3C7), i, { motion.time }, rise = 70f, drift = 30f + i * 14f)
        }
    }
}

/** Hearts, Z's, "!" or "grr" that float up and fade, looping. */
@Composable
internal fun FloatingSymbol(symbol: String, color: Color, index: Int, time: () -> Float, rise: Float, drift: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Text(
            text = symbol,
            color = color,
            fontSize = (18 + index * 4).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.graphicsLayer {
                val p = (time() * 0.45f + index / 3f) % 1f
                translationY = (60f - p * rise).dp.toPx()
                translationX = (drift * p).dp.toPx()
                alpha = 1f - p
            },
        )
    }
}
