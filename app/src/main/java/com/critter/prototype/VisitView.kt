package com.critter.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Where things are on the home screen, in whole-screen pixels, so a visit can play with them. Each
 * one records itself when it's laid out (MainActivity.kt and FavoritesRow in AppDrawer.kt).
 * Read only when a visit is planned.
 */
object VisitMarks {
    /** The space the critter roams in. */
    var area: Rect? = null
    /** The time. */
    var clock: Rect? = null
    /** The pinned apps, by app. */
    val icons = LinkedHashMap<String, Rect>()
    /** The top of the pile chip (when it's showing) and of the pinned apps row. */
    var pileTop: Float? = null
    var rowTop: Float? = null
    /** The ask bar, wherever the owner put it (0.26: the critter can go and look at it). */
    var ask: Rect? = null

    /** The screen as fractions of the space, for planning (Visits.kt). */
    fun scene(): VisitScene {
        val a = area ?: return VisitScene()
        if (a.width <= 0f || a.height <= 0f) return VisitScene()
        fun spot(r: Rect) = Spot((r.left - a.left) / a.width, (r.top - a.top) / a.height, (r.right - a.left) / a.width, (r.bottom - a.top) / a.height)
        val tops = listOfNotNull(pileTop, rowTop)
        return VisitScene(
            aspect = a.height / a.width,
            clock = clock?.let { spot(it) },
            icons = icons.map { (key, r) -> IconSpot(key, spot(r)) }.filter { it.spot.top in 0f..1f },
            appsTop = if (tops.isEmpty()) 0.76f else (tops.min() - a.top) / a.height,
        )
    }
}

/** How hard the critter is pawing at something right now. Read while drawing the clock and icons. */
object Pokes {
    var clock by mutableFloatStateOf(0f)
    var iconKey by mutableStateOf<String?>(null)
    var icon by mutableFloatStateOf(0f)

    fun set(pose: VisitPose?) {
        val poke = pose?.poke
        val amount = if (pose == null) 0f else pokeNow(pose)
        clock = if (poke?.target == PokeTarget.Clock) amount else 0f
        if (poke?.target == PokeTarget.Icon) {
            iconKey = poke.key
            icon = amount
        } else if (icon != 0f) {
            icon = 0f
        }
    }
}

/** A visit asked for in Controls → Looks → Watch a visit, to come next instead of waiting. */
object VisitRequests {
    var kind: VisitKind? = null
        private set
    var count = 0
        private set

    fun ask(kind: VisitKind) {
        this.kind = kind
        count++
    }
}

/** The visit going on right now, shared by the layer behind the home screen and the one in front. */
class VisitorState {
    var visit by mutableStateOf<Visit?>(null)
    var pose by mutableStateOf<VisitPose?>(null)
    var dog by mutableStateOf<DogPose?>(null)
    val deck = VisitDeck(Random)
}

/**
 * Runs the main look's visits: now and then the critter comes into its space in its body (the dog, for
 * now), does something for a few seconds and goes. Plans come from Visits.kt, a different kind each
 * time. [enabled] false (its face is up, privacy mode, Let me be, bedtime, a flat battery) lets the
 * layers fade it out, and no new visit starts. [VisitorLayer] draws it.
 */
@Composable
fun RunVisits(
    state: VisitorState,
    enabled: Boolean,
    sleepy: Boolean,
    favourites: Set<VisitKind> = emptySet(),
    species: Species = Species.Dog,
) {
    var visits by remember { mutableIntStateOf(0) }
    val currentSleepy by rememberUpdatedState(sleepy)
    val currentFavourites by rememberUpdatedState(favourites)
    val currentSpecies by rememberUpdatedState(species)

    // Visits only happen while the home screen is showing, and never while it's switched off.
    WhileOnScreen(key = enabled) {
        if (!enabled) {
            // The one on screen fades (in the layers), then goes.
            delay(400L)
            state.visit = null
            state.pose = null
            Pokes.set(null)
            return@WhileOnScreen
        }
        state.visit = null
        state.pose = null
        var handled = VisitRequests.count
        try {
            while (true) {
                // Wait for the next one, unless one is asked for in Controls (then it comes in a couple of seconds).
                var waited = 0L
                val wait = nextVisitDelayMillis(Random, first = visits == 0)
                while (waited < wait && VisitRequests.count == handled) {
                    delay(250L)
                    waited += 250L
                }
                val asked = if (VisitRequests.count != handled) VisitRequests.kind else null
                handled = VisitRequests.count
                if (asked != null) delay(1_500L)
                val scene = VisitMarks.scene()
                val tired = currentSleepy
                val plan = planVisit(Random, asked ?: state.deck.next(scene, tired, currentFavourites), scene)
                val motion = VisitorMotion()
                var t = 0f
                var dt = 0f
                visits++
                var last = withFrameNanos { it }
                state.visit = plan
                // A visit asked for in Controls cuts this one short.
                while (t < plan.seconds && VisitRequests.count == handled) {
                    val pose = visitAt(plan, t)
                    motion.advance(pose, dt, tired)
                    state.dog = motion.dogPose(pose, tired, currentSpecies)
                    state.pose = pose
                    Pokes.set(pose)
                    val now = withFrameNanos { it }
                    dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    t += dt
                    last = now
                }
                state.visit = null
                state.pose = null
                Pokes.set(null)
            }
        } finally {
            Pokes.set(null)
        }
    }
}

/**
 * Draws the visit, if it belongs in this layer: [front] false is behind the clock and apps (the usual
 * place), true in front of them (while it's playing with them). Touches pass straight through to
 * what's underneath either way. The behind layer also measures the space for planning.
 */
@Composable
fun VisitorLayer(state: VisitorState, front: Boolean, enabled: Boolean, modifier: Modifier = Modifier) {
    var area by remember { mutableStateOf(IntSize.Zero) }
    val shown = fadeTo(if (enabled) 1f else 0f, perSecond = 4f)
    val density = LocalDensity.current
    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { area = it }
            .onGloballyPositioned { if (!front) VisitMarks.area = it.boundsInRoot() }
            .clipToBounds(),
    ) {
        val visit = state.visit
        val pose = state.pose
        val dog = state.dog
        if (visit != null && pose != null && dog != null && visit.front == front && area.width > 0 && area.height > 0) {
            val w = area.width.toFloat()
            val h = area.height.toFloat()
            val place = placeBody(pose, w, h)
            // Hidden below a line (behind the apps) by clipping to the part above it.
            val clipHeight = (visit.hideBelow ?: 1f).coerceIn(0f, 1f) * h
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { clipHeight.toDp() })
                    .clipToBounds(),
            ) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(with(density) { w.toDp() })
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(place.pivotX, place.pivotY)
                            scaleX = place.scale
                            scaleY = place.scale
                            rotationZ = place.rotation
                            translationX = place.translationX
                            translationY = place.translationY
                            alpha = shown
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) { drawDog(dog) }
                    if (pose.doing == VisitDoing.Nap || pose.doing == VisitDoing.Curl) {
                        for (i in 0..2) FloatingSymbol("z", Color(0xFF8FA3C7), i, { dog.t }, rise = 70f, drift = 30f + i * 14f)
                    }
                }
            }
        }
    }
}
