package com.critter.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.random.Random

// The critter's space: a patch of ground it wanders around in.
// Far away is higher up and smaller; up close is lower and bigger.

/** How far it walks per second, as a fraction of the play area. */
private const val WALK_SPEED = 0.2f

/** Where the avatar is and what it's up to. Read while drawing, so moving doesn't rebuild the screen. */
class Wander {
    /** 0 is the left edge of the play area, 1 is the right edge. */
    var x by mutableFloatStateOf(0.5f)
        private set

    /** 0 is far away, 1 is up close. */
    var depth by mutableFloatStateOf(1f)
        private set

    var activity by mutableStateOf(Idle.Sitting)

    var facingRight by mutableStateOf(false)
        private set

    private var targetX = 0.5f
    private var targetDepth = 1f

    fun headTo(newX: Float, newDepth: Float) {
        targetX = newX.coerceIn(0f, 1f)
        targetDepth = newDepth.coerceIn(0f, 1f)
        facingRight = targetX > x
    }

    /** Moves toward the target. Returns true once it has arrived. */
    fun walk(distance: Float): Boolean {
        val next = stepToward(x, depth, targetX, targetDepth, distance)
        x = next.x
        depth = next.depth
        return next.arrived
    }
}

/** Sits, walks somewhere, sniffs around, and repeats until cancelled. A [lazy] critter mostly sits. */
private suspend fun roam(wander: Wander, lazy: Boolean) {
    while (true) {
        wander.activity = Idle.Sitting
        delay(Random.nextLong(3_000L, 9_000L) * (if (lazy) 2 else 1))

        val roll = Random.nextFloat()
        if (roll < (if (lazy) 0.3f else 0.6f)) {
            wander.headTo(Random.nextFloat(), Random.nextFloat())
            wander.activity = Idle.Walking
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = now
                if (wander.walk(dt * WALK_SPEED)) break
            }
        } else if (roll < 0.85f) {
            wander.activity = Idle.Sniffing
            delay(Random.nextLong(2_500L, 5_000L))
        }
    }
}

/**
 * The play area with the critter in it. It wanders only when it's awake and
 * nothing else is going on; eating, napping and being petted all happen on the spot.
 */
@Composable
fun PlayArea(
    mood: Mood,
    ink: Color,
    onPet: () -> Unit,
    modifier: Modifier = Modifier,
    gesture: Gesture? = null,
    gestureCount: Int = 0,
    species: Species = Species.Dog,
) {
    val wander = remember { Wander() }
    var area by remember { mutableStateOf(IntSize.Zero) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val currentOnPet by rememberUpdatedState(onPet)

    val canWander = mood == Mood.Happy || mood == Mood.Sleepy
    val lazy = mood == Mood.Sleepy
    WhileOnScreen(key = canWander to lazy) {
        if (canWander) {
            try {
                roam(wander, lazy)
            } finally {
                wander.activity = Idle.Sitting
            }
        } else {
            wander.activity = Idle.Sitting
        }
    }

    Box(
        modifier
            .onSizeChanged { area = it }
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        // A soft patch of ground, so near and far read as distance.
        Canvas(Modifier.fillMaxSize()) {
            drawOval(
                color = ink,
                topLeft = Offset(-size.width * 0.1f, size.height * 0.52f),
                size = Size(size.width * 1.2f, size.height * 0.62f),
                alpha = 0.07f,
            )
        }

        if (area.width > 0 && area.height > 0) {
            val areaWidth = area.width.toFloat()
            val areaHeight = area.height.toFloat()
            val biggest = with(density) { 300.dp.toPx() }
            val dogPx = minOf(areaWidth * 0.8f, areaHeight * 0.72f, biggest)
            val dogSize = with(density) { dogPx.toDp() }

            // Which way the owner's last touch was from the dog's head, wherever it has wandered to.
            val touchDirection = {
                Attention.touchAt?.let { at ->
                    val scale = depthScale(wander.depth)
                    val shown = dogPx * scale
                    val headX = origin.x + areaWidth / 2f + (wander.x - 0.5f) * (areaWidth - shown)
                    val headY = origin.y + areaHeight - shown * 0.55f - (1f - wander.depth) * areaHeight * 0.3f
                    towardTouch(at.x - headX, at.y - headY, shown * 0.8f)
                }
            }
            Dog(
                mood = mood,
                activity = wander.activity,
                facingRight = wander.facingRight,
                touchDirection = touchDirection,
                gesture = gesture,
                gestureCount = gestureCount,
                species = species,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(dogSize)
                    .graphicsLayer {
                        val scale = depthScale(wander.depth)
                        scaleX = scale
                        scaleY = scale
                        // Scale from the feet, so the dog stays planted on the ground.
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        translationX = (wander.x - 0.5f) * (areaWidth - dogPx * scale)
                        translationY = -(1f - wander.depth) * areaHeight * 0.3f
                    }
                    .pointerInput(Unit) { detectTapGestures { currentOnPet() } },
            )
        }
    }
}
