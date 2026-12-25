package com.critter.prototype

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

/** Saved settings that must survive the phone restarting. */
class CritterPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("critter", Context.MODE_PRIVATE)

    var deepSleep: Boolean
        get() = prefs.getBoolean("deep_sleep", false)
        set(value) = prefs.edit().putBoolean("deep_sleep", value).apply()

    var letMeBeUntil: Long
        get() = prefs.getLong("let_me_be_until", 0L)
        set(value) = prefs.edit().putLong("let_me_be_until", value).apply()

    /** Privacy mode ends at this time. 0 means off; UNTIL_TURNED_OFF means no end time. */
    var privacyUntil: Long
        get() = prefs.getLong("privacy_until", 0L)
        set(value) = prefs.edit().putLong("privacy_until", value).apply()

    /** Used by the parts that run without the screen (notifications, calls, fetch). */
    fun privacyActive(): Boolean = isStillOn(privacyUntil, System.currentTimeMillis())

    /** What the owner named their critter. */
    var name: String
        get() = prefs.getString("name", null) ?: DEFAULT_NAME
        set(value) = prefs.edit().putString("name", value).apply()

    /** True once the owner has been through the welcome screen. */
    var welcomed: Boolean
        get() = prefs.getBoolean("welcomed", false)
        set(value) = prefs.edit().putBoolean("welcomed", value).apply()

    /** True: the phone's own wallpaper is the backdrop. False: the critter's sky. */
    var wallpaperBackdrop: Boolean
        get() = prefs.getBoolean("wallpaper_backdrop", false)
        set(value) = prefs.edit().putBoolean("wallpaper_backdrop", value).apply()

    /** True: calls from numbers that aren't in the user's contacts don't ring. */
    var silenceUnknownCallers: Boolean
        get() = prefs.getBoolean("silence_unknown_callers", false)
        set(value) = prefs.edit().putBoolean("silence_unknown_callers", value).apply()

    /** Pinned apps, in order. Each entry is an AppTarget.key. */
    var favorites: List<String>
        get() = (prefs.getString("favorites", "") ?: "").split('\n').filter { it.isNotEmpty() }
        set(value) = prefs.edit().putString("favorites", value.joinToString("\n")).apply()

    /** The owner's switch for the AI brain. */
    var brainOn: Boolean
        get() = prefs.getBoolean("brain_on", true)
        set(value) = prefs.edit().putBoolean("brain_on", value).apply()

    /**
     * True while the brain is loading or thinking. If the app dies in the middle, this is still
     * true on the next start, and the brain switches itself off. Saved with commit(), not apply(),
     * because a crash can come right after.
     */
    var brainWorking: Boolean
        get() = prefs.getBoolean("brain_working", false)
        set(value) {
            prefs.edit().putBoolean("brain_working", value).commit()
        }

    /** Which wording of the actions the brain file was trained on (a BrainWording id). */
    var brainWording: String?
        get() = prefs.getString("brain_wording", null)
        set(value) = prefs.edit().putString("brain_wording", value).apply()

    /**
     * True when the owner set the action list with the v3 / v2 / v1 buttons (0.25). Until then the
     * critter keeps the list in step with the file's name, so an app update that learns a new
     * version name fixes an older pick by itself.
     */
    var brainWordingByHand: Boolean
        get() = prefs.getBoolean("brain_wording_by_hand", false)
        set(value) = prefs.edit().putBoolean("brain_wording_by_hand", value).apply()

    /** The name the phone gave the brain file when it was picked, shown so a wrong guess can be spotted. */
    var brainFileName: String?
        get() = prefs.getString("brain_file_name", null)
        set(value) = prefs.edit().putString("brain_file_name", value).apply()

    /** How the brain runs: a BrainSetting id. Picked by the speed test. */
    var brainSetting: String?
        get() = prefs.getString("brain_setting", null)
        set(value) = prefs.edit().putString("brain_setting", value).apply()

    /** Settings that closed the app during a speed test. They're skipped from then on. */
    var brainBadSettings: Set<String>
        get() = prefs.getStringSet("brain_bad_settings", emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet("brain_bad_settings", value).commit()
        }

    /**
     * The setting the speed test is trying right now, or null. Like [brainWorking], it's saved
     * with commit(), so if that setting closes the app, the next start knows which one it was.
     */
    /** What happened the last time the app stopped while the brain was working, for Controls → For testing (0.27.4). */
    var brainLastStop: String?
        get() = prefs.getString("brain_last_stop", null)
        set(value) {
            prefs.edit().putString("brain_last_stop", value).apply()
        }

    var speedTestTrying: String?
        get() = prefs.getString("speed_test_trying", null)
        set(value) {
            prefs.edit().putString("speed_test_trying", value).commit()
        }

    /** The owner's switch for the daily rituals: morning greeting, goodnight, glad to see you. */
    var ritualsOn: Boolean
        get() = prefs.getBoolean("rituals_on", true)
        set(value) = prefs.edit().putBoolean("rituals_on", value).apply()

    /** True: the morning greeting mentions the first thing on today's calendar. Needs calendar access. */
    var calendarInGreeting: Boolean
        get() = prefs.getBoolean("calendar_in_greeting", false)
        set(value) = prefs.edit().putBoolean("calendar_in_greeting", value).apply()

    /**
     * True: warnings (a message or caller that smells off) also show as notifications, so they
     * reach the owner in any app. Off until the owner switches it on in the guard panel.
     */
    var warnAnywhere: Boolean
        get() = prefs.getBoolean("warn_anywhere", false)
        set(value) = prefs.edit().putBoolean("warn_anywhere", value).apply()

    /** How much it speaks aloud: a TalkLevel id. Silent until the owner chooses otherwise. */
    var talkLevel: String?
        get() = prefs.getString("talk_level", null)
        set(value) = prefs.edit().putString("talk_level", value).apply()

    /**
     * True once the owner agreed to use the phone's speech service for listening, on a phone that
     * can't listen on its own. That service may send their voice to Google.
     */
    var speechServiceOk: Boolean
        get() = prefs.getBoolean("speech_service_ok", false)
        set(value) = prefs.edit().putBoolean("speech_service_ok", value).apply()

    /** How it shows itself: a CritterLook id. The main look unless the owner chose the play area. */
    var look: String?
        get() = prefs.getString("look", null)
        set(value) = prefs.edit().putString("look", value).apply()

    /** Which face it wears to talk: a FaceStyle id. */
    var faceStyle: String?
        get() = prefs.getString("face_style", null)
        set(value) = prefs.edit().putString("face_style", value).apply()

    /** Which body it wears for visits and in the play area: a Species id (from 0.24). The dog unless changed. */
    var body: String?
        get() = prefs.getString("body", null)
        set(value) = prefs.edit().putString("body", value).apply()

    /** Where the ask bar sits: an AskSpot id (from 0.25). At the bottom unless moved. */
    var askSpot: String?
        get() = prefs.getString("ask_spot", null)
        set(value) = prefs.edit().putString("ask_spot", value).apply()

    /** False: no face while it talks, just its words (from 0.25). */
    var showFace: Boolean
        get() = prefs.getBoolean("show_face", true)
        set(value) = prefs.edit().putBoolean("show_face", value).apply()

    /** The app drawer (from 0.25): a DrawerPaging id, columns, a SearchSpot id, and how it opens. */
    var drawerPaging: String?
        get() = prefs.getString("drawer_paging", null)
        set(value) = prefs.edit().putString("drawer_paging", value).apply()

    var drawerColumns: Int
        get() = prefs.getInt("drawer_columns", DRAWER_COLUMNS_DEFAULT)
        set(value) = prefs.edit().putInt("drawer_columns", value).apply()

    var drawerSearch: String?
        get() = prefs.getString("drawer_search", null)
        set(value) = prefs.edit().putString("drawer_search", value).apply()

    var swipeUpApps: Boolean
        get() = prefs.getBoolean("swipe_up_apps", true)
        set(value) = prefs.edit().putBoolean("swipe_up_apps", value).apply()

    var appsButton: Boolean
        get() = prefs.getBoolean("apps_button", true)
        set(value) = prefs.edit().putBoolean("apps_button", value).apply()

    var swipeDownShade: Boolean
        get() = prefs.getBoolean("swipe_down_shade", true)
        set(value) = prefs.edit().putBoolean("swipe_down_shade", value).apply()

    /** True: it keeps the requests the owner makes, to suggest them again as they type (from 0.25). */
    var learnAsks: Boolean
        get() = prefs.getBoolean("learn_asks", true)
        set(value) = prefs.edit().putBoolean("learn_asks", value).apply()

    /** The body it wears in the main look: a Form id (0.26). "classic" is the dog, cat or fox in [body]. */
    var form: String?
        get() = prefs.getString("form", null)
        set(value) = prefs.edit().putString("form", value).apply()

    /** True: the body brings its own background (water, snow, a night sky) to the main look (0.26). */
    var formDen: Boolean
        get() = prefs.getBoolean("form_den", true)
        set(value) = prefs.edit().putBoolean("form_den", value).apply()

    /** True: when it talks, it shows its body's own face; false, one of the general faces (0.27). */
    var faceMatchesBody: Boolean
        get() = prefs.getBoolean("face_matches_body", true)
        set(value) = prefs.edit().putBoolean("face_matches_body", value).apply()

    /** How often it comes by: a Presence id (0.26). */
    var presence: String?
        get() = prefs.getString("presence", null)
        set(value) = prefs.edit().putString("presence", value).apply()

    /** This critter's own seed, so no two behave quite alike (0.26). Made once. */
    val roamSeed: Long
        get() {
            val have = prefs.getLong("roam_seed", 0L)
            if (have != 0L) return have
            val made = java.util.Random().nextLong().let { if (it == 0L) 1L else it }
            prefs.edit().putLong("roam_seed", made).apply()
            return made
        }

    /** The last speed test's results, so they're still there after closing Controls. */
    var speedResults: String?
        get() = prefs.getString("speed_results", null)
        set(value) = prefs.edit().putString("speed_results", value).apply()
}

/** The app drawer's settings, together (0.25). */
data class DrawerSettings(
    val paging: DrawerPaging = DrawerPaging.Pages,
    val columns: Int = DRAWER_COLUMNS_DEFAULT,
    val search: SearchSpot = SearchSpot.Bottom,
    val swipeUp: Boolean = true,
    val button: Boolean = true,
    val swipeDownShade: Boolean = true,
) {
    fun saveTo(prefs: CritterPrefs) {
        prefs.drawerPaging = paging.id
        prefs.drawerColumns = columns
        prefs.drawerSearch = search.id
        prefs.swipeUpApps = swipeUp
        prefs.appsButton = button
        prefs.swipeDownShade = swipeDownShade
    }

    companion object {
        fun from(prefs: CritterPrefs) = DrawerSettings(
            paging = DrawerPaging.byId(prefs.drawerPaging),
            columns = prefs.drawerColumns.takeIf { it in DRAWER_COLUMN_CHOICES } ?: DRAWER_COLUMNS_DEFAULT,
            search = SearchSpot.byId(prefs.drawerSearch),
            swipeUp = prefs.swipeUpApps,
            // Never leave the owner with no way into their apps: no swipe means the button stays.
            button = prefs.appsButton || !prefs.swipeUpApps,
            swipeDownShade = prefs.swipeDownShade,
        )
    }
}

/** What the critter is doing with itself when nothing else is going on. */
enum class Idle { Sitting, Walking, Sniffing }

/** What happened when the user held an app to pin it. */
enum class PinResult { Pinned, Unpinned, Full }

/**
 * The critter's short-term state: moods that come and go, plus the user's controls.
 * Everything here is observable, so the screen updates by itself when it changes.
 */
class CritterBrain(private val prefs: CritterPrefs, private val traits: PersonalityStore) {

    var deepSleep by mutableStateOf(prefs.deepSleep)
        private set

    var letMeBeUntil by mutableLongStateOf(prefs.letMeBeUntil)
        private set

    var privacyUntil by mutableLongStateOf(prefs.privacyUntil)
        private set

    var name by mutableStateOf(prefs.name)
        private set

    var welcomed by mutableStateOf(prefs.welcomed)
        private set

    var excitedReason by mutableStateOf<String?>(null)
        private set

    /** The kind of reaction that goes with [excitedReason]. */
    var reaction by mutableStateOf(Reaction.Joy)
        private set

    var silenceUnknownCallers by mutableStateOf(prefs.silenceUnknownCallers)
        private set

    /** How long the current reaction stays up, in milliseconds. */
    var reactionMillis by mutableLongStateOf(3_500L)
        private set

    /** A one-off move going with a ritual (a stretch, a circle before bed), or null. */
    var gesture by mutableStateOf<Gesture?>(null)
        private set

    /** Goes up every time a move starts, so the same move can play again. */
    var gestureCount by mutableIntStateOf(0)
        private set

    /** Plays a move, unless the critter is giving you space or not looking. */
    fun perform(move: Gesture) {
        if (deepSleep || isLetMeBe || isPrivate) return
        gesture = move
        gestureCount++
    }

    /** Goes up every time something exciting happens, so the "calm down" timer restarts. */
    var excitedCount by mutableIntStateOf(0)
        private set

    var napping by mutableStateOf(false)

    var wallpaperBackdrop by mutableStateOf(prefs.wallpaperBackdrop)
        private set

    var favorites by mutableStateOf(prefs.favorites)
        private set

    /** How it shows itself: the main look (its face, appearing to talk) or the play area (the pet). */
    var look by mutableStateOf(CritterLook.byId(prefs.look))
        private set

    /** The face it wears to talk with you. */
    var faceStyle by mutableStateOf(FaceStyle.byId(prefs.faceStyle))
        private set

    /** Its personality: how it words things, moves and sounds. Kept in its own store (PersonalityStore.kt). */
    var personality by mutableStateOf(traits.style)
        private set

    /** Its dials (0.31, Character.kt). [personality] is the style nearest them. */
    var character by mutableStateOf(traits.character)
        private set

    /** Its history of changes, newest last. */
    var characterNotes by mutableStateOf(traits.history)
        private set

    fun changePersonality(to: Personality) {
        traits.style = to
        refreshCharacter()
    }

    /** Reads the dials again: after asking ("be more playful"), and when drift may have moved them. */
    fun refreshCharacter() {
        traits.rollDay()
        character = traits.character
        personality = traits.style
        characterNotes = traits.history
    }

    /** A touch on the home screen, counted towards drift (at most once every 20 seconds). */
    fun notePlay() {
        traits.notePlay()
    }

    /** Turns a dial from Controls. */
    fun setDial(dial: Dial, value: Float) {
        val now = character.with(dial, value)
        traits.character = now
        traits.anchor = traits.anchor.with(dial, value)
        character = now
        personality = traits.style
    }

    /** After a dial is let go in Controls: one line in the history. */
    fun noteDialSet(dial: Dial) {
        traits.note("You set ${dial.label.lowercase()} to ${dialPercent(character.get(dial))} in Controls.")
        characterNotes = traits.history
    }

    /** The style picked last, which a reset goes back to. */
    val pickedStyle: Personality get() = traits.picked

    fun resetCharacter() {
        traits.reset()
        refreshCharacter()
    }

    fun changeLook(to: CritterLook) {
        look = to
        prefs.look = to.id
    }

    fun changeFaceStyle(to: FaceStyle) {
        faceStyle = to
        prefs.faceStyle = to.id
    }

    /** The body it wears: the dog, the cat or the fox, so far. */
    var body by mutableStateOf(Species.byId(prefs.body))
        private set

    fun changeBody(to: Species) {
        body = to
        prefs.body = to.id
        changeForm(Form.Classic)
    }

    /** The body it wears in the main look (0.26). Classic means the dog, cat or fox in [body]. */
    var form by mutableStateOf(Form.byId(prefs.form))
        private set

    fun changeForm(to: Form) {
        form = to
        prefs.form = to.id
    }

    /** Whether the body brings its own background (0.26). */
    var formDen by mutableStateOf(prefs.formDen)
        private set

    fun changeFormDen(on: Boolean) {
        formDen = on
        prefs.formDen = on
    }

    /** Whether its talking face is its body's own (0.27). The dog, cat and fox always use a general face. */
    var faceMatchesBody by mutableStateOf(prefs.faceMatchesBody)
        private set

    fun changeFaceMatchesBody(on: Boolean) {
        faceMatchesBody = on
        prefs.faceMatchesBody = on
    }

    /** True when the face it talks with is its body's own. */
    val bodyFace: Boolean get() = faceMatchesBody && form != Form.Classic

    /** The background its face talks on: the body's own colour with a body face, else the face style's. */
    val talkGround: Int get() = if (bodyFace) form.ground else (faceStyle.ground and 0xFFFFFFFFL).toInt()
    val talkGroundDark: Boolean get() = if (bodyFace) form.darkGround else faceStyle.darkGround

    /** How often it comes by (0.26). */
    var presence by mutableStateOf(Presence.byId(prefs.presence))
        private set

    fun changePresence(to: Presence) {
        presence = to
        prefs.presence = to.id
    }

    val roamSeed: Long get() = prefs.roamSeed

    /** True when the main look shows the body's own background instead of the face's colour. */
    val denShowing: Boolean get() = look == CritterLook.Main && formDen && form != Form.Classic && !wallpaperBackdrop

    /** The body on the home screen: the smoothness tour's while it runs (0.27.5), otherwise the owner's. */
    val shownForm: Form get() = SmoothnessTour.form ?: form

    /** Whether the body's background shows: during the tour, as the owner has it set for any body. */
    val shownDen: Boolean get() =
        if (SmoothnessTour.running) look == CritterLook.Main && formDen && !wallpaperBackdrop else denShowing

    /** Where the ask bar sits (0.25). */
    var askSpot by mutableStateOf(AskSpot.byId(prefs.askSpot))
        private set

    fun changeAskSpot(to: AskSpot) {
        askSpot = to
        prefs.askSpot = to.id
    }

    /** Whether its face shows while it talks (0.25). Its words show either way. */
    var showFace by mutableStateOf(prefs.showFace)
        private set

    fun changeShowFace(on: Boolean) {
        showFace = on
        prefs.showFace = on
    }

    /** True: it keeps requests to suggest again as the owner types (0.25). Switching it off forgets them. */
    var learnAsks by mutableStateOf(prefs.learnAsks)
        private set

    fun changeLearnAsks(on: Boolean) {
        learnAsks = on
        prefs.learnAsks = on
    }

    /** The app drawer's settings (0.25). */
    var drawer by mutableStateOf(DrawerSettings.from(prefs))
        private set

    fun changeDrawer(to: DrawerSettings) {
        drawer = to
        to.saveTo(prefs)
    }

    /** Last time the user touched the screen or came back to the critter. */
    var lastInteraction by mutableLongStateOf(SystemClock.elapsedRealtime())
        private set

    val isLetMeBe: Boolean
        get() = letMeBeUntil > System.currentTimeMillis()

    /** Privacy mode: the critter isn't looking at or listening to anything. */
    val isPrivate: Boolean
        get() = isStillOn(privacyUntil, System.currentTimeMillis())

    fun interact() {
        lastInteraction = SystemClock.elapsedRealtime()
        napping = false
    }

    /**
     * Makes the critter react. [kind] decides how it looks while it says [reason].
     * [holdMillis] keeps a longer line up long enough to read.
     */
    fun excite(reason: String, kind: Reaction = Reaction.Joy, holdMillis: Long? = null) {
        if (deepSleep || isLetMeBe || isPrivate) return
        interact()
        reaction = kind
        reactionMillis = holdMillis ?: if (kind == Reaction.Joy) 3_500L else 7_000L
        excitedReason = reason
        excitedCount++
    }

    /** Starts privacy mode. It stops reading notifications and calls and forgets what it was showing. */
    fun goPrivate(untilMillis: Long) {
        privacyUntil = untilMillis
        prefs.privacyUntil = untilMillis
        excitedReason = null
        NotificationShelf.refresh()
        NotificationShelf.takeWarningsDown()
        Voice.hush()
        BrainModel.sleepNow()
    }

    fun endPrivacy() {
        privacyUntil = 0L
        prefs.privacyUntil = 0L
        interact()
        NotificationShelf.refresh()
    }

    fun rename(typed: String) {
        val cleaned = cleanCritterName(typed)
        name = cleaned
        prefs.name = cleaned
    }

    fun finishWelcome(typedName: String, style: Personality) {
        rename(typedName)
        changePersonality(style)
        welcomed = true
        prefs.welcomed = true
    }

    fun changeSilenceUnknown(on: Boolean) {
        silenceUnknownCallers = on
        prefs.silenceUnknownCallers = on
    }

    fun calmDown() {
        excitedReason = null
    }

    /** Wakes from a nap on its own, without counting as attention from the user. */
    fun stir() {
        interact()
    }

    fun changeBackdrop(useWallpaper: Boolean) {
        wallpaperBackdrop = useWallpaper
        prefs.wallpaperBackdrop = useWallpaper
    }

    /** Pins or unpins an app on the home screen. */
    fun toggleFavorite(key: String): PinResult {
        val wasPinned = key in favorites
        val updated = togglePinned(favorites, key) ?: return PinResult.Full
        favorites = updated
        prefs.favorites = updated
        return if (wasPinned) PinResult.Unpinned else PinResult.Pinned
    }

    fun letMeBe(untilMillis: Long) {
        letMeBeUntil = untilMillis
        prefs.letMeBeUntil = untilMillis
        excitedReason = null
    }

    fun callBack() {
        letMeBe(0L)
        interact()
    }

    fun changeDeepSleep(on: Boolean) {
        deepSleep = on
        prefs.deepSleep = on
        excitedReason = null
        if (on) {
            letMeBeUntil = 0L
            prefs.letMeBeUntil = 0L
            NotificationShelf.takeWarningsDown()
            Voice.hush()
            BrainModel.sleepNow()
        } else {
            interact()
            // Catch up on whatever arrived while it was off.
            NotificationShelf.refresh()
        }
    }
}

/** [bedtime] is the owner's learned bedtime window (Routines.kt), not fixed clock hours. */
fun resolveMood(
    brain: CritterBrain,
    battery: BatteryInfo,
    bedtime: Boolean,
): Mood = when {
    brain.isPrivate -> Mood.Private
    brain.isLetMeBe -> Mood.Resting
    brain.excitedReason != null && brain.reaction != Reaction.Calm -> when (brain.reaction) {
        Reaction.Joy -> Mood.Excited
        Reaction.Alert -> Mood.Alert
        Reaction.Wary, Reaction.Calm -> Mood.Wary
    }
    battery.plugged && bedtime -> Mood.Bedtime
    battery.plugged && battery.level < 100 -> Mood.Eating
    battery.plugged -> Mood.Napping
    brain.napping -> Mood.Napping
    battery.level <= 20 -> Mood.Sleepy
    bedtime -> Mood.Sleepy
    else -> Mood.Happy
}

fun statusLine(mood: Mood, brain: CritterBrain, battery: BatteryInfo, untilText: String): String =
    if (brain.excitedReason != null && brain.reaction == Reaction.Calm && mood != Mood.Private && mood != Mood.Resting) {
        brain.excitedReason ?: ""
    } else when (mood) {
        Mood.Private -> "Not looking, not listening. Tap me when you want me back."
        Mood.Resting -> "Giving you space until $untilText. Tap me to call me back."
        Mood.Excited, Mood.Alert, Mood.Wary -> brain.excitedReason ?: "Hi!"
        // The rest are worded by its personality.
        else -> moodCaption(brain.personality, mood, battery.level, battery.plugged).orEmpty()
    }

/** 7:00 AM tomorrow, or 7:00 AM today if it's still before that. */
fun nextMorningMillis(): Long {
    val c = Calendar.getInstance()
    if (c.get(Calendar.HOUR_OF_DAY) >= 7) c.add(Calendar.DAY_OF_YEAR, 1)
    c.set(Calendar.HOUR_OF_DAY, 7)
    c.set(Calendar.MINUTE, 0)
    c.set(Calendar.SECOND, 0)
    c.set(Calendar.MILLISECOND, 0)
    return c.timeInMillis
}
