package com.critter.prototype

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Safety net first: if the critter has been crashing, this starts it switched off.
        CrashGuard.install(this)
        // Brings back held-back notifications from the critter's encrypted memory.
        NotificationShelf.remember(this)
        // Opened by tapping one of its warnings: note which panel to show.
        Summons.from(intent)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CritterHome()
            }
        }
    }

    // A warning was tapped while the critter was already running.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The Home button while the critter is already showing: like Samsung's, it closes what's open.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME) &&
            intent.getStringExtra(WarningPost.EXTRA_OPENS) == null
        ) {
            HomePress.count++
        }
        Summons.from(intent)
    }

    // Whenever the critter leaves the screen, its brain goes to sleep and frees its memory.
    override fun onStop() {
        super.onStop()
        BrainModel.sleepNow()
    }
}

/** Shown in the Controls panel, so it's easy to tell which build is running. */
const val PROTOTYPE_VERSION = "0.31"

/** Goes up each time the Home button is pressed while the critter's screen is up (0.25). */
object HomePress {
    var count by mutableIntStateOf(0)
}

private data class Sky(val top: Color, val bottom: Color, val ink: Color)

/** The background follows the time of day: morning sky, sunset, night. */
private fun skyFor(hour: Int): Sky = when (hour) {
    in 6..17 -> Sky(Color(0xFFBFE3F5), Color(0xFFF7E9D2), Color(0xFF2B2B33))
    in 18..21 -> Sky(Color(0xFF5B4B8A), Color(0xFFE79A6E), Color.White)
    else -> Sky(Color(0xFF0E1630), Color(0xFF243356), Color(0xFFE6E9F2))
}


/** How its face looks while it reacts. A warning stays wary; anything else is said, then felt. */
private fun faceForReaction(kind: Reaction, saying: Boolean): FaceState = when {
    kind == Reaction.Wary -> FaceState.Wary
    saying -> FaceState.Talking
    kind == Reaction.Joy -> FaceState.Happy
    kind == Reaction.Alert -> FaceState.Attention
    else -> FaceState.Rest
}

private fun formatTime(context: Context, millis: Long): String =
    DateFormat.getTimeFormat(context).format(Date(millis))

@Composable
fun CritterHome() {
    val context = LocalContext.current
    val brain = remember { CritterBrain(CritterPrefs(context.applicationContext), PersonalityStore(context.applicationContext)) }
    // The app drawer: how far up it is. It follows a swipe up, or glides up from the Apps button.
    val drawer = remember { DrawerMotion() }
    val showApps = drawer.isOpen
    val homeScope = rememberCoroutineScope()
    val openApps: () -> Unit = { homeScope.launch { drawer.glideTo(1f) } }
    var showControls by remember { mutableStateOf(false) }
    var showFetch by remember { mutableStateOf(false) }
    // True when the ask bar was opened by the phone's assistant shortcut: it starts listening at once.
    var fetchListens by remember { mutableStateOf(false) }
    var showBrought by remember { mutableStateOf(false) }
    var showGuard by remember { mutableStateOf(false) }

    // True when the critter put itself into deep sleep after crashing twice in a row.
    var crashNotice by remember { mutableStateOf(CrashGuard.hasNotice(context)) }
    // Twenty seconds without trouble counts as a healthy start.
    LaunchedEffect(Unit) {
        delay(20_000L)
        CrashGuard.markHealthy(context)
    }
    var guardCheckNow by remember { mutableStateOf(false) }

    // A tapped warning opens what it was about; the phone's assistant shortcut opens the ask bar.
    LaunchedEffect(Summons.count) {
        when (Summons.take()) {
            Summoned.Pile -> showBrought = true
            Summoned.Guard -> {
                guardCheckNow = false
                showGuard = true
            }
            Summoned.Ask -> {
                fetchListens = true
                showFetch = true
            }
            null -> Unit
        }
    }

    // Notifications the critter is holding. Empty until the user switches on notification access,
    // which is checked again every time they come back to this screen.
    val pile by NotificationShelf.pile.collectAsState()
    var noticeAccess by remember { mutableStateOf(false) }
    WhileOnScreen(key = Unit) { noticeAccess = isNotificationAccessOn(context) }

    // The battery readout (Controls → For testing, 0.27.1): a reading when this screen comes up, once a
    // minute while it's up, and one when it goes. Nothing runs while it's away.
    val deepSleeping = brain.deepSleep
    WhileOnScreen(key = deepSleeping) {
        ReadoutKeeper.cameBack(context, deepSleeping)
        try {
            while (true) {
                delay(60_000L)
                ReadoutKeeper.tick(context, deepSleeping)
            }
        } finally {
            ReadoutKeeper.went(context)
        }
    }

    // The Home button closes whatever is open, as on Samsung's home screen. The ask bar stays: it may
    // have been called up with the assistant shortcut.
    LaunchedEffect(HomePress.count) {
        if (HomePress.count > 0) {
            drawer.snapShut()
            showControls = false
            showBrought = false
            showGuard = false
        }
    }

    // The phone's apps, shared by the app drawer and fetch. Loaded at start and
    // refreshed whenever either one opens, so newly installed apps show up.
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    LaunchedEffect(showApps, showFetch) {
        if (apps == null || showApps || showFetch) {
            apps = withContext(Dispatchers.IO) { loadApps(context.applicationContext) }
        }
    }

    // Holding an app pins it to the home screen, or unpins it.
    val togglePin: (AppEntry) -> Unit = { app ->
        val message = when (brain.toggleFavorite(app.target.key)) {
            PinResult.Pinned -> "Pinned ${app.target.label}"
            PinResult.Unpinned -> "Unpinned ${app.target.label}"
            PinResult.Full -> "The row is full. Unpin one first."
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    val now = rememberMinuteClock()
    val hour = remember(now) { Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) }
    val timeText = formatTime(context, now)
    val dateText = remember(now) { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(now)) }

    // This is the home screen, so Back has nowhere to go. Open panels handle Back themselves.
    BackHandler { }

    Box(Modifier.fillMaxSize()) {
        if (brain.deepSleep) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                DeepSleepScreen(
                    name = brain.name,
                    crashNotice = crashNotice,
                    timeText = timeText,
                    dateText = dateText,
                    apps = apps,
                    pinned = brain.favorites,
                    onTogglePin = togglePin,
                    onOpenApps = openApps,
                    onWake = {
                        CrashGuard.clearNotice(context)
                        crashNotice = false
                        brain.changeDeepSleep(false)
                    },
                )
            }
        } else {
            // The backdrop is either the critter's sky or the phone's own wallpaper,
            // which shows through wherever this screen draws nothing solid.
            // In the main look, the space is the colour of the face the owner picked.
            val sky = skyFor(hour)
            val useWallpaper = brain.wallpaperBackdrop
            val mainLook = brain.look == CritterLook.Main
            val backdrop = when {
                useWallpaper -> Modifier.fillMaxSize().background(Color(0x40000000))
                mainLook -> Modifier.fillMaxSize().background(if (brain.shownDen) Color(brain.shownForm.ground) else Color(brain.faceStyle.ground))
                else -> Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
            }
            val ink = when {
                useWallpaper -> Color.White
                mainLook -> if (if (brain.shownDen) brain.shownForm.darkGround else brain.faceStyle.darkGround) Color(0xFFF2F4F7) else Color(0xFF15181C)
                else -> sky.ink
            }
            Box(backdrop) {
                AwakeScreen(
                    brain = brain,
                    apps = apps,
                    onTogglePin = togglePin,
                    now = now,
                    hour = hour,
                    ink = ink,
                    faceOnPlate = useWallpaper,
                    timeText = timeText,
                    dateText = dateText,
                    onOpenApps = openApps,
                    drawer = drawer,
                    onOpenControls = { showControls = true },
                    onOpenFetch = {
                        fetchListens = false
                        showFetch = true
                    },
                    pileLine = if (noticeAccess && !brain.isPrivate) pileSummary(pile) else null,
                    onOpenBrought = { showBrought = true },
                    onOpenGuard = {
                        guardCheckNow = false
                        showGuard = true
                    },
                )
            }
        }

        if (showControls) {
            ControlsPanel(brain = brain, noticeAccess = noticeAccess, onClose = { showControls = false })
        }
        if (showBrought && !brain.deepSleep) {
            BroughtPanel(pile = pile, apps = apps, onClose = { showBrought = false })
        }
        if (showGuard && !brain.deepSleep) {
            GuardPanel(brain = brain, apps = apps, checkNow = guardCheckNow, onClose = { showGuard = false })
        }

        // First run only: what this is, what it can see, and a name.
        if (!brain.welcomed && !brain.deepSleep) {
            Welcome(onDone = { typedName, style -> brain.finishWelcome(typedName, style) })
        }
        if (showFetch && !brain.deepSleep) {
            FetchPanel(
                apps = apps.orEmpty(),
                listenNow = fetchListens,
                faceStyle = brain.faceStyle,
                spot = brain.askSpot,
                showFace = brain.showFace,
                learn = brain.learnAsks,
                bodyForm = if (brain.bodyFace) brain.form else null,
                bodySeed = brain.roamSeed,
                personality = brain.personality,
                character = brain.character,
                name = brain.name,
                onOpenGuard = {
                    guardCheckNow = true
                    showGuard = true
                },
                onClose = {
                    showFetch = false
                    brain.interact()
                    // "Be more playful" and the like change its dials (0.31).
                    brain.refreshCharacter()
                },
            )
        }
        if (showApps) {
            AppDrawer(
                apps = apps,
                pinned = brain.favorites,
                settings = brain.drawer,
                motion = drawer,
                onTogglePin = togglePin,
            )
        }
    }
}

@Composable
private fun AwakeScreen(
    brain: CritterBrain,
    apps: List<AppEntry>?,
    onTogglePin: (AppEntry) -> Unit,
    now: Long,
    hour: Int,
    ink: Color,
    faceOnPlate: Boolean,
    timeText: String,
    dateText: String,
    onOpenApps: () -> Unit,
    drawer: DrawerMotion,
    onOpenControls: () -> Unit,
    onOpenFetch: () -> Unit,
    pileLine: String?,
    onOpenBrought: () -> Unit,
    onOpenGuard: () -> Unit,
) {
    val context = LocalContext.current
    val battery = rememberBatteryInfo()
    val letMeBe = brain.isLetMeBe
    val private = brain.isPrivate
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    // Its sense of night comes from the owner's learned routine, not fixed clock hours.
    val routine = RoutineKeeper.routine()
    val bedtime = isBedtime(minuteOfDay(now, TimeZone.getDefault()), routine)
    val mood = resolveMood(brain, battery, bedtime)
    val untilText = if (letMeBe) formatTime(context, brain.letMeBeUntil) else ""
    val status = statusLine(mood, brain, battery, untilText)

    // Say hello when the home screen first appears, once the owner has met it. From 0.27, in the main look
    // it comes over instead: its face is for things it has to tell you.
    LaunchedEffect(brain.welcomed) {
        if (brain.welcomed) {
            if (brain.look == CritterLook.PlayArea) brain.excite(firstHello(brain.personality, brain.name))
            else RoamRequests.calls++
        }
    }

    // When something new arrives, it tells you. Held-back apps never get here. In the main look its
    // face only comes up for what the owner chose to hear about (Important apps) and for warnings;
    // ordinary arrivals go quietly to the pile.
    val arrival by NotificationShelf.arrival.collectAsState()
    val arrivalSeenAtStart = remember { arrival?.id }
    LaunchedEffect(arrival?.id) {
        val news = arrival
        if (news != null && news.id != arrivalSeenAtStart) {
            if (news.watched) {
                // Someone the owner asked to hear about (0.28): the face always comes up for that.
                // The home screen only shows while the phone is unlocked, so it can name them.
                val kind = if (news.item.smell != null) Reaction.Wary else Reaction.Alert
                brain.excite(watchLine(news.item, locked = false, voice = brain.personality), kind)
            } else {
                val kind = arrivalReaction(news.item)
                if (brain.look == CritterLook.PlayArea || kind != Reaction.Joy) brain.excite(arrivalLine(news.item, brain.personality), kind)
            }
        }
    }

    // When a call comes in, it tells you who it thinks is calling.
    val call by CallShelf.latest.collectAsState()
    val callSeenAtStart = remember { call?.id }
    LaunchedEffect(call?.id) {
        val ringing = call
        if (ringing != null && ringing.id != callSeenAtStart) {
            brain.excite(callLine(ringing, brain.personality), callReaction(ringing.verdict))
        }
    }

    // A reaction fades after a few seconds. Warnings stay up a little longer so they can be read.
    // In the main look, its face says the line first: the mouth moves while the words appear.
    var saying by remember { mutableStateOf(false) }
    LaunchedEffect(brain.excitedCount) {
        val line = brain.excitedReason
        if (line != null) {
            saying = true
            delay(silentTalkMillis(line))
            saying = false
            delay((brain.reactionMillis - silentTalkMillis(line)).coerceAtLeast(1_000L))
            brain.calmDown()
        }
    }

    // Left alone for a minute or two, it dozes off.
    LaunchedEffect(brain.lastInteraction, letMeBe) {
        if (!letMeBe) {
            delay(Random.nextLong(60_000L, 150_000L))
            brain.napping = true
        }
    }

    // After a nap it wakes up on its own and goes back to pottering about.
    WhileOnScreen(key = brain.napping) {
        if (brain.napping) {
            delay(Random.nextLong(90_000L, 240_000L))
            brain.stir()
        }
    }

    // "Let me be" ends on its own when its time is up.
    LaunchedEffect(brain.letMeBeUntil, now) {
        val until = brain.letMeBeUntil
        if (until > 0L) {
            val wait = until - System.currentTimeMillis()
            if (wait > 0L) delay(wait)
            brain.callBack()
        }
    }

    // Privacy mode ends on its own if it was given an end time.
    LaunchedEffect(brain.privacyUntil, now) {
        val until = brain.privacyUntil
        if (until > 0L && until != UNTIL_TURNED_OFF) {
            val wait = until - System.currentTimeMillis()
            if (wait > 0L) delay(wait)
            brain.endPrivacy()
        }
    }

    // Senses. Motion is off while it's giving you space or not looking. In the main look, small
    // bumps and pickups are ignored (being carried isn't the owner talking to it), but a real swing
    // or a walk is something to react to. The play area's dog notices bumps too, as before.
    MotionSense(enabled = !letMeBe && !private) { moved ->
        when (moved) {
            // In the main look (0.27) being carried about isn't something to talk about: it comes to see instead.
            Moved.Swing -> if (brain.look == CritterLook.PlayArea) brain.excite(line(brain.personality, Cue.Swing)) else RoamRequests.calls++
            Moved.Walk -> if (brain.look == CritterLook.PlayArea) brain.excite(line(brain.personality, Cue.Walk)) else RoamRequests.calls++
            Moved.Jostle -> if (brain.look == CritterLook.PlayArea) brain.excite(line(brain.personality, Cue.Jostle))
        }
    }
    // Rituals. Each comes at most once a day, and never during Let me be or privacy mode.
    // In privacy mode it doesn't learn your routine either.
    val scope = rememberCoroutineScope()
    val prefs = remember { CritterPrefs(context.applicationContext) }
    val heldCount = NotificationShelf.pile.collectAsState().value.count { it.held }
    val goodnight = {
        if (!private && RoutineKeeper.goodnightNow(context, battery.plugged, quiet = letMeBe || !prefs.ritualsOn)) {
            brain.perform(Gesture.Circle)
            if (brain.look == CritterLook.PlayArea) brain.excite(line(brain.personality, Cue.Goodnight), Reaction.Calm, holdMillis = 6_000L)
        }
    }
    val greetMorning = {
        brain.perform(Gesture.Stretch)
        scope.launch {
            val (event, weather) = withContext(Dispatchers.IO) {
                RoutineKeeper.firstEventToday(context) to FetchedNews.todaysWeather(context)
            }
            val minute = minuteOfDay(System.currentTimeMillis(), TimeZone.getDefault())
            brain.excite(
                morningLine(minute, heldCount, battery.level, battery.plugged, event, weather, brain.personality),
                Reaction.Joy,
                holdMillis = 12_000L,
            )
        }
    }
    val showRitual = {
        if (!brain.isPrivate) {
            when (RoutineKeeper.onReturn(context, quiet = brain.isLetMeBe || !prefs.ritualsOn)) {
                Ritual.Morning -> greetMorning()
                Ritual.WelcomeBack -> if (brain.look == CritterLook.PlayArea) brain.excite(line(brain.personality, Cue.WelcomeBack)) else RoamRequests.calls++
                null -> goodnight()
            }
        }
    }
    AwayTracker(
        onLeave = { if (!brain.isPrivate) RoutineKeeper.onLeave(context) },
        onReturn = { _ ->
            brain.interact()
            brain.refreshCharacter() // a new day drifts its dials a little (0.31)
            showRitual()
        },
    )
    // "Preview the morning greeting" in Controls.
    LaunchedEffect(RoutineKeeper.preview) {
        if (RoutineKeeper.preview > 0) greetMorning()
    }
    // The phone was unlocked while this screen was already showing: give the greeting now.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(RoutineKeeper.nudge) {
        if (RoutineKeeper.nudge > 0 && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) showRitual()
    }
    // Plugged in at bedtime while it's on screen: it says goodnight and settles in.
    var wasPlugged by remember { mutableStateOf(battery.plugged) }
    LaunchedEffect(battery.plugged) {
        if (battery.plugged && !wasPlugged) goodnight()
        wasPlugged = battery.plugged
    }

    // The main look: when its face comes up to say something, the clock fades, the screen turns the
    // face's colour, and the face takes the screen. Everything at the bottom (the pile, pinned apps,
    // ask bar and buttons) stays, so the phone is never off limits while it talks.
    val mainLook = brain.look == CritterLook.Main
    val reason = brain.excitedReason
    val faceUp = mainLook && reason != null && !private && !letMeBe
    val up = fadeTo(if (faceUp) 1f else 0f)
    val homeAlpha = 1f - up
    val ground = Color(brain.talkGround)
    val faceInk = if (brain.talkGroundDark) Color(0xFFF2F4F7) else Color(0xFF15181C)
    // The bottom stays, so it takes the face's ink while the face's colour covers a wallpaper.
    val askInk = if (faceOnPlate && up > 0.5f) faceInk else ink

    // The behavior engine (Roam.kt, from 0.26): it decides what the critter does, where and how.
    val roam = remember { RoamHolder(brain.roamSeed) }
    val visiting = !faceUp && !private && !letMeBe && mood != Mood.Bedtime && !(battery.level <= 15 && !battery.plugged)

    // From 0.25 the ask bar can sit at the top, in the middle or at the bottom. The face takes whatever
    // room is left: above the bar, or between it and the pinned apps, whichever is bigger.
    val spot = brain.askSpot
    var barBox by remember { mutableStateOf<Rect?>(null) }
    var lowerTop by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current

    // Swipe up anywhere for the apps (the drawer follows the finger), swipe down for the notification
    // shade, as on Samsung's home screen. Each can be switched off in Controls → Apps screen.
    val drawerSettings = brain.drawer
    var screenHeight by remember { mutableFloatStateOf(0f) }
    val swipes = Modifier.pointerInput(drawerSettings) {
        if (!drawerSettings.swipeUp && !drawerSettings.swipeDownShade) return@pointerInput
        var moved = 0f
        detectVerticalDragGestures(
            onDragStart = { moved = 0f },
            onDragEnd = {
                when (swipeVerdict(moved, drawer.shown, 48.dp.toPx(), drawerSettings.swipeUp, drawerSettings.swipeDownShade)) {
                    Swipe.OpenApps -> scope.launch { drawer.glideTo(1f) }
                    Swipe.PullShade -> {
                        drawer.snapShut()
                        pullDownShade(context)
                    }
                    Swipe.Nothing -> scope.launch { drawer.glideTo(0f) }
                }
            },
            onDragCancel = { scope.launch { drawer.glideTo(0f) } },
            onVerticalDrag = { change, dy ->
                moved += dy
                if (drawerSettings.swipeUp) drawer.follow(drawerFollow(moved, screenHeight))
                change.consume()
            },
        )
    }

    // The face and what it's saying. With the face switched off (Controls → Looks), just the words.
    val talking: @Composable (Modifier) -> Unit = { modifier ->
        Box(modifier) {
            if (brain.showFace) {
                val state = if (faceUp) brain.personality.face(faceForReaction(brain.reaction, saying || Voice.speaking)) else FaceState.Away
                if (brain.bodyFace) {
                    BodyFace(brain.form, state, brain.roamSeed, Modifier.fillMaxSize())
                } else {
                    Face(
                        style = brain.faceStyle,
                        state = state,
                        name = brain.name,
                        zoom = 1.3f,
                        voice = brain.personality,
                        character = brain.character,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = reason.orEmpty(),
                color = faceInk,
                fontSize = if (brain.showFace) 20.sp else 26.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(if (brain.showFace) Alignment.BottomCenter else Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 24.dp)
                    .graphicsLayer { alpha = up },
            )
        }
    }

    val askBar: @Composable () -> Unit = {
        AskBar(ink = askInk, onOpen = onOpenFetch, onPlaced = { barBox = it; VisitMarks.ask = it })
    }

    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { screenHeight = it.height.toFloat() }
            .then(swipes),
    ) {
        // The body's own background (water, snow, a night sky...), when that's on (Controls → Looks).
        if (brain.shownDen) {
            // Edge to edge (0.27): the whole screen is its room, under the status and navigation bars too.
            RoamDen(roam, Modifier.fillMaxSize())
        }
        if (mainLook && up > 0.001f) {
            Spacer(Modifier.fillMaxSize().background(ground.copy(alpha = up)))
        }
        if (mainLook) {
            // Between conversations it comes and goes in its body, deciding for itself what to do, where and
            // how (Roam.kt). Behind everything; touches go through. Not while its face is up, in privacy mode
            // or Let me be, at bedtime, or on a nearly flat battery.
            RunRoam(
                roam,
                enabled = visiting,
                form = brain.shownForm,
                temper = brain.shownForm.temper.withCharacter(brain.character, brain.roamSeed),
                presence = brain.presence,
                sleepy = mood == Mood.Sleepy,
                species = brain.body,
            )
            // The whole screen, so it can walk off any edge and come back in, rather than vanishing at a line.
            RoamLayer(roam, enabled = visiting, modifier = Modifier.fillMaxSize())
            // The smoothness tour (Controls → For testing, 0.27.5): its clock, and a banner with Stop.
            TourDriver()
            val bar = barBox
            val room = if (spot != AskSpot.Bottom && bar != null && lowerTop > 0f) faceRoom(0f, bar.top, bar.bottom, lowerTop) else null
            if (spot == AskSpot.Bottom) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.weight(1f))
                    // The face takes the screen's width; what it's saying sits just under its mouth.
                    talking(Modifier.fillMaxWidth().aspectRatio(1f))
                    Spacer(Modifier.weight(1.6f))
                }
            } else if (room != null) {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(with(density) { room.first.toDp() }))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(with(density) { (room.second - room.first).toDp() })
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        talking(Modifier.aspectRatio(1f))
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                // Settled in for the night: the den dims. The clock and buttons stay readable.
                .background(if (mood == Mood.Bedtime) Color(0x66000000) else Color.Transparent)
                .onGloballyPositioned { screenOrigin = it.positionInRoot() }
                .pointerInput(Unit) {
                    // Any touch counts as company, so it doesn't nap while you're using the screen.
                    // It also looks up at your finger (Attention, in DogView.kt).
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        Attention.touched(screenOrigin + down.position)
                        brain.interact()
                        brain.notePlay() // counts towards drift, at most once every 20 seconds (0.31)
                    }
                }
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Column(Modifier.graphicsLayer { alpha = homeAlpha }) {
                Text(
                    timeText,
                    color = ink,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.Light,
                    // Visits can swat at the clock: it knows where it is, and wobbles when hit.
                    modifier = Modifier
                        .onGloballyPositioned { VisitMarks.clock = it.boundsInRoot() }
                        .graphicsLayer {
                            rotationZ = Pokes.clock * 7f
                            translationX = Pokes.clock * 6.dp.toPx()
                        },
                )
                Text(dateText, color = ink, fontSize = 18.sp)
                Text(
                    text = "Battery ${battery.level}%" + if (battery.plugged) " · charging" else "",
                    color = ink.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                )
            }

            if (spot == AskSpot.Top) {
                Spacer(Modifier.height(12.dp))
                askBar()
            }

            // Its quiet space. In privacy mode or Let me be, a tap calls it back. Otherwise (0.27) no face: the
            // touch itself (Attention, above) is what the critter notices, and it usually comes over to see.
            val tapSpace = {
                when {
                    private -> brain.endPrivacy()
                    letMeBe -> brain.callBack()
                    mainLook -> {}
                    else -> brain.excite(line(brain.personality, Cue.Hello))
                }
            }

            if (mainLook) {
                // In privacy mode a small face with its eyes shut shows its senses are closed; in Let me be,
                // a sleeping one in the corner.
                QuietSpace(weight = 1f, onTap = tapSpace) {
                    if (private) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Face(
                                style = brain.faceStyle,
                                state = FaceState.Private,
                                plate = faceOnPlate,
                                name = brain.name,
                                modifier = Modifier.size(140.dp),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(status, color = ink, fontSize = 16.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
                if (letMeBe) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { brain.callBack() },
                    ) {
                        Face(
                            style = brain.faceStyle,
                            state = FaceState.Asleep,
                            plate = faceOnPlate,
                            lively = false,
                            name = brain.name,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(status, color = ink.copy(alpha = 0.8f), fontSize = 14.sp)
                    }
                }
                if (spot == AskSpot.Middle) {
                    Spacer(Modifier.height(8.dp))
                    askBar()
                    QuietSpace(weight = 0.6f, onTap = tapSpace) { }
                }
                Spacer(Modifier.height(8.dp))
            } else if (private || !letMeBe) {
                // The critter's space. It wanders around in here; tap it to pet it.
                // In privacy mode it sits with its eyes covered, and a tap brings it back.
                PlayArea(
                    mood = mood,
                    ink = ink,
                    gesture = brain.gesture,
                    gestureCount = brain.gestureCount,
                    species = brain.body,
                    onPet = { if (private) brain.endPrivacy() else brain.excite(line(brain.personality, Cue.Pet)) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = status,
                    color = ink,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (spot == AskSpot.Middle) {
                    Spacer(Modifier.height(8.dp))
                    askBar()
                    Spacer(Modifier.weight(0.5f))
                }
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.weight(1f))
                // Giving you space: small and quiet in the corner. Tap to call it back.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dog(
                        mood = mood,
                        species = brain.body,
                        modifier = Modifier
                            .size(110.dp)
                            .clickable { brain.callBack() },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(status, color = ink.copy(alpha = 0.8f), fontSize = 14.sp)
                }
                if (spot == AskSpot.Middle) {
                    Spacer(Modifier.height(8.dp))
                    askBar()
                    Spacer(Modifier.weight(0.5f))
                }
                Spacer(Modifier.height(12.dp))
            }

            // The bottom: what it brought you, the pinned apps, the ask bar if it lives here, and the buttons.
            // Its top is where the face's room ends when the ask bar is higher up.
            Column(Modifier.fillMaxWidth().onGloballyPositioned { lowerTop = it.boundsInRoot().top }) {
                // What the critter has brought you. Tap to see the pile.
                SideEffect { if (pileLine == null) VisitMarks.pileTop = null }
                if (pileLine != null) {
                    Text(
                        text = pileLine,
                        color = askInk,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .onGloballyPositioned { VisitMarks.pileTop = it.boundsInRoot().top }
                            .clip(RoundedCornerShape(20.dp))
                            .background(askInk.copy(alpha = 0.12f))
                            .clickable(onClick = onOpenBrought)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                }

                FavoritesRow(apps = apps, pinned = brain.favorites, ink = askInk, onTogglePin = onTogglePin)
                Spacer(Modifier.height(8.dp))

                // The ask bar: tap it and tell the critter what to fetch. Works in "Let me be" too.
                if (spot == AskSpot.Bottom) {
                    askBar()
                    Spacer(Modifier.height(12.dp))
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Narrow side padding and one line each: on the Galaxy A15 "Controls" was wrapping its last letter.
                    val snug = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    if (drawerSettings.button) {
                        FilledTonalButton(onClick = onOpenApps, contentPadding = snug, modifier = Modifier.weight(1f)) { Text("Apps", maxLines = 1, softWrap = false) }
                    }
                    FilledTonalButton(onClick = onOpenGuard, contentPadding = snug, modifier = Modifier.weight(1f)) { Text("Guard", maxLines = 1, softWrap = false) }
                    FilledTonalButton(onClick = onOpenControls, contentPadding = snug, modifier = Modifier.weight(1f)) { Text("Controls", maxLines = 1, softWrap = false) }
                }
            }
        }

    }
}

/** A tappable stretch of the critter's quiet space, taking [weight] of what's left. */
@Composable
private fun ColumnScope.QuietSpace(weight: Float, onTap: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .weight(weight)
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** The ask bar on the home screen: tap it to talk. [onPlaced] gets where it is, so the face can make room. */
@Composable
private fun AskBar(ink: Color, onOpen: () -> Unit, onPlaced: (Rect) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onPlaced(it.boundsInRoot()) }
            .clip(RoundedCornerShape(28.dp))
            .background(ink.copy(alpha = 0.12f))
            .clickable(onClick = onOpen)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text("Ask me to fetch something...", color = ink.copy(alpha = 0.8f), fontSize = 16.sp)
    }
}

@Composable
private fun DeepSleepScreen(
    name: String,
    crashNotice: Boolean,
    timeText: String,
    dateText: String,
    apps: List<AppEntry>?,
    pinned: List<String>,
    onTogglePin: (AppEntry) -> Unit,
    onOpenApps: () -> Unit,
    onWake: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(timeText, color = Color(0xFFBBBBBB), fontSize = 56.sp, fontWeight = FontWeight.Light)
        Text(dateText, color = Color(0xFFBBBBBB), fontSize = 18.sp)
        Spacer(Modifier.weight(1f))
        Text("$name is in deep sleep.", color = Color.White, fontSize = 20.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (crashNotice) {
                "It ran into a problem twice in a row, so it switched itself off. Your phone works as normal. " +
                    "You can wake it and try again, or leave it asleep."
            } else {
                "None of its senses or animations are running. Your phone works as normal."
            },
            color = Color(0xFF999999),
            fontSize = 14.sp,
        )
        Spacer(Modifier.weight(1f))
        FavoritesRow(apps = apps, pinned = pinned, ink = Color(0xFFBBBBBB), onTogglePin = onTogglePin)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = onOpenApps, modifier = Modifier.weight(1f)) { Text("Apps") }
            Button(onClick = onWake, modifier = Modifier.weight(1f)) { Text("Wake it up") }
        }
    }
}
