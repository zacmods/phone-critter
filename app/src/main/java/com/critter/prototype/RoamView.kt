package com.critter.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// Runs the behavior engine (Roam.kt) on the home screen's main look and draws whichever body the owner
// picked (from 0.26; it replaces the shuffled visits of RunVisits). It only runs while the home screen
// is showing. While the critter is away, it ticks a couple of times a second; asleep, about fifteen; on
// the move, every frame.

/**
 * Asks for the critter from elsewhere. "Call it over" (Controls), coming back after a while away, or the
 * phone being carried about bump [calls], and the critter comes to see you instead of its face popping up
 * (from 0.27 the face is for things it has to tell you).
 */
object RoamRequests {
    var calls by mutableIntStateOf(0)
}

/** The engine, the body's drawing and the frame counter the layers redraw on. One per home screen. */
class RoamHolder(seed: Long) {
    val roamer = Roamer(seed)
    var form: Form = Form.Classic
        private set
    var art: FormArt? = null
        private set
    private val artSeed = seed xor 0x5DEECE66DL
    var world = RoamWorld(h = 844f)
        private set
    var tick by mutableIntStateOf(0)
    var lastDt = 0.016f
        private set

    // The dog, cat or fox.
    val bridge = ClassicBridge()
    val motion = VisitorMotion()
    var classicPose by mutableStateOf<VisitPose?>(null)
    var dog by mutableStateOf<DogPose?>(null)

    fun wear(to: Form) {
        if (to == form && (art != null || to == Form.Classic)) return
        val changed = to != form
        form = to
        // Seeded the same as its talking face (BodyFace), so the kitsune has as many tails in both.
        art = newArt(to, Random(artSeed))
        // A new body: it comes to show you.
        if (changed) roamer.lookedBack()
    }

    fun see(w: RoamWorld) { world = w }

    /** The body's name in the readout: the dog, cat or fox by species. */
    fun bodyName(species: Species): String = if (form == Form.Classic) species.label else form.label

    /** Time spent drawing its background this frame, added to the body's drawing time in the readout. */
    var denNs = 0L

    fun step(dt: Float) {
        lastDt = dt
        roamer.update(dt, world)
        tick++
    }
}

/** What's on the home screen, in the engine's units. Null until the screen has been laid out. */
private fun worldNow(askBox: androidx.compose.ui.geometry.Rect?): Pair<RoamWorld, Float>? {
    val a = VisitMarks.area ?: return null
    if (a.width <= 0f || a.height <= 0f) return null
    val s = a.width / ROAM_WIDTH
    fun box(r: androidx.compose.ui.geometry.Rect) = RoamBox((r.left - a.left) / s, (r.top - a.top) / s, r.width / s, r.height / s)
    val tops = listOfNotNull(VisitMarks.pileTop, VisitMarks.rowTop)
    val apps = if (tops.isEmpty()) null else RoamBox(40f, (tops.min() - a.top) / s, ROAM_WIDTH - 80f, 48f)
    val ask = askBox?.let { box(it) }?.takeIf { it.y > 0f }
    return RoamWorld(h = a.height / s, clock = VisitMarks.clock?.let { box(it) }, apps = apps, ask = ask) to s
}

/**
 * Keeps the engine going while the home screen shows. [enabled] false (its face is up, privacy mode, Let me
 * be, bedtime, a nearly flat battery) pauses it, and the layer fades it out; when it comes back, the
 * critter comes to see you.
 */
@Composable
fun RunRoam(
    holder: RoamHolder,
    enabled: Boolean,
    form: Form,
    temper: Temperament,
    presence: Presence,
    sleepy: Boolean,
    species: Species,
) {
    holder.wear(form)
    holder.roamer.temper = temper
    holder.roamer.presence = presence
    val currentSleepy by rememberUpdatedState(sleepy)
    val currentSpecies by rememberUpdatedState(species)
    val view = LocalView.current

    WhileOnScreen(key = enabled) {
        if (!enabled) {
            Pokes.set(null)
            return@WhileOnScreen
        }
        holder.roamer.lookedBack()
        var touched = Attention.touchedAt
        var calls = RoamRequests.calls
        var last = System.nanoTime()
        var lastFrame = 0L
        // The screen's rate, looked at once a second: some phones drop to 60 Hz in power saving (0.27.3).
        var hz = 0f
        var hzAt = 0L
        try {
            while (true) {
                val r = holder.roamer
                // How often to move it on: every frame when it's about; less when there's little to see.
                val state = when {
                    r.away -> RoamState.Away
                    r.speed < 1f && r.sleepy > 0.8f -> RoamState.Asleep
                    else -> RoamState.About
                }
                var frameAt = 0L
                when (state) {
                    RoamState.Away -> delay(450L)
                    RoamState.Asleep -> delay(66L)
                    RoamState.About -> frameAt = withFrameNanos { it }
                }
                val now = System.nanoTime()
                // The readout on Controls → For testing (0.27.1): where it was, and how far apart the frames came.
                ReadoutKeeper.spent(state, (now - last) / 1_000_000L)
                if (now - hzAt > 1_000_000_000L) {
                    hz = try { view.display?.refreshRate ?: 0f } catch (e: RuntimeException) { 0f }
                    hzAt = now
                }
                if (frameAt > 0L && lastFrame > 0L) ReadoutKeeper.frame(holder.bodyName(currentSpecies), frameAt - lastFrame, hz)
                lastFrame = frameAt
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.5f)
                last = now
                val seen = worldNow(VisitMarks.ask)
                if (seen != null) holder.see(seen.first)
                if (currentSleepy) r.energy = minOf(r.energy, 0.35f)
                // A touch on the screen: it looks up, and may come over (Roam.kt decides).
                if (Attention.touchedAt != touched) {
                    touched = Attention.touchedAt
                    val at = Attention.touchAt
                    val a = VisitMarks.area
                    if (at != null && a != null && seen != null) r.tap((at.x - a.left) / seen.second, (at.y - a.top) / seen.second, holder.world)
                }
                if (RoamRequests.calls != calls) {
                    calls = RoamRequests.calls
                    r.lookedBack()
                }
                holder.step(dt)
                // Playing with the clock or an app: it wobbles (MainActivity.kt and AppDrawer.kt read Pokes).
                val wob = if (r.pokeT > 0f) sin(r.t * 22f) * r.pokeT else 0f
                Pokes.clock = if (r.pokeAt == RoamMark.Clock) wob else 0f
                if (r.pokeAt == RoamMark.Apps && VisitMarks.icons.isNotEmpty()) {
                    val a = VisitMarks.area
                    val sx = if (a != null && seen != null) a.left + r.x * seen.second else 0f
                    Pokes.iconKey = VisitMarks.icons.minByOrNull { abs((it.value.left + it.value.right) / 2f - sx) }?.key
                    Pokes.icon = wob
                } else if (Pokes.icon != 0f) {
                    Pokes.icon = 0f
                }
                if (holder.form == Form.Classic) {
                    val pose = holder.bridge.pose(r, holder.world)
                    if (pose != null) {
                        holder.motion.advance(pose, dt, currentSleepy || r.sleepy > 0.5f)
                        holder.dog = holder.motion.dogPose(pose, currentSleepy, currentSpecies)
                    }
                    holder.classicPose = pose
                }
            }
        } finally {
            Pokes.set(null)
        }
    }
}

/**
 * The body's own background, when the owner has it on. Drawn behind everything in the main look; it moves
 * a little (water, snow, mist), so it redraws with the engine.
 */
@Composable
fun RoamDen(holder: RoamHolder, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        holder.tick
        val art = holder.art ?: return@Canvas
        val s = size.width / ROAM_WIDTH
        val t0 = System.nanoTime()
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.scale(s, s)
            art.den(Ctx(AndroidPen(nc)), holder.roamer, ROAM_WIDTH, size.height / s)
            nc.restore()
        }
        holder.denNs = System.nanoTime() - t0
    }
}

/** The critter in its body. Touches pass straight through. Records the space it roams in. */
@Composable
fun RoamLayer(holder: RoamHolder, enabled: Boolean, modifier: Modifier = Modifier) {
    val shown = fadeTo(if (enabled) 1f else 0f, perSecond = 4f)
    val density = LocalDensity.current
    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { VisitMarks.area = it.boundsInRoot() }
            .clipToBounds()
            .graphicsLayer { alpha = shown },
    ) {
        if (holder.form == Form.Classic) {
            val pose = holder.classicPose
            val dog = holder.dog
            val area = VisitMarks.area
            if (pose != null && dog != null && area != null && area.width > 0f) {
                val w = area.width
                val h = area.height
                val place = placeBody(pose, w, h)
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
                        },
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val t0 = System.nanoTime()
                        drawDog(dog)
                        ReadoutKeeper.drew(dog.species.label, System.nanoTime() - t0)
                    }
                    if (pose.doing == VisitDoing.Nap) {
                        for (i in 0..2) FloatingSymbol("z", Color(0xFF8FA3C7), i, { dog.t }, rise = 70f, drift = 30f + i * 14f)
                    }
                }
            }
        } else {
            Canvas(Modifier.fillMaxSize()) {
                holder.tick
                val art = holder.art ?: return@Canvas
                if (holder.roamer.away) return@Canvas
                val s = size.width / ROAM_WIDTH
                val t0 = System.nanoTime()
                drawIntoCanvas { c ->
                    val nc = c.nativeCanvas
                    nc.save()
                    nc.scale(s, s)
                    art.body(Ctx(AndroidPen(nc)), holder.roamer, holder.lastDt)
                    nc.restore()
                }
                // Its background's drawing time this frame counts too (RoamDen draws first).
                ReadoutKeeper.drew(holder.form.label, System.nanoTime() - t0 + holder.denNs)
                holder.denNs = 0L
            }
        }
    }
}

/** A still picture of a form, for the Looks panel. */
@Composable
fun FormPreview(form: Form, modifier: Modifier = Modifier) {
    val art = remember(form) { newArt(form, Random(11)) }
    val still = remember(form) { stillRoamer(195f, 300f) }
    Canvas(modifier) {
        val a = art ?: return@Canvas
        // A window 130 units across, centred on it, on its own background.
        val s = size.width / 130f
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.clipRect(0f, 0f, size.width, size.height)
            nc.scale(s, s)
            nc.translate(-(195f - 65f), -(300f - 65f))
            val g = Ctx(AndroidPen(nc))
            a.den(g, still, ROAM_WIDTH, 844f)
            a.body(g, still, 0.016f)
            nc.restore()
        }
    }
}

/**
 * The body's own talking face (0.27), for when the owner picks "its body's face" in Controls → Looks.
 * Drawn from the same sketch as the body (Forms*.kt), filling the square it's given. It blinks, its mouth
 * moves while it talks, it looks up while it thinks, and it shuts its eyes asleep or in privacy mode.
 */
@Composable
fun BodyFace(form: Form, state: FaceState, seed: Long, modifier: Modifier = Modifier) {
    val art = remember(form, seed) { newArt(form, Random(seed xor 0x5DEECE66DL)) }
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0L) start = now
                t = (now - start) / 1_000_000_000f
            }
        }
    }
    val shown = fadeTo(if (state == FaceState.Away) 0f else 1f, perSecond = 4f)
    Canvas(modifier.graphicsLayer { alpha = shown }) {
        val a = art ?: return@Canvas
        val tt = t
        val shut = state == FaceState.Asleep || state == FaceState.Rest || state == FaceState.Private
        val blink = if (shut) 0.12f else if ((tt * 0.31f) % 1f < 0.035f) 0.1f else 1f
        val mouth = when (state) {
            FaceState.Talking -> maxOf(0f, sin(tt * 9.3f) * 0.6f + sin(tt * 14.7f + 1f) * 0.4f)
            FaceState.Happy -> 0.25f
            FaceState.Huh -> 0.15f
            else -> 0f
        }
        val look = when (state) {
            FaceState.Thinking -> RoamPt(FACE_CX + 60f, FACE_CY - 200f)
            FaceState.Huh, FaceState.Wary -> RoamPt(FACE_CX - 200f, FACE_CY)
            else -> null
        }
        val s = minOf(size.width, size.height) / 440f
        drawIntoCanvas { c ->
            val nc = c.nativeCanvas
            nc.save()
            nc.translate(size.width / 2f, size.height / 2f)
            nc.scale(s, s)
            nc.translate(-FACE_CX, -FACE_CY)
            a.face(Ctx(AndroidPen(nc)), FaceFrame(tt, blink, mouth, look))
            nc.restore()
        }
    }
}
