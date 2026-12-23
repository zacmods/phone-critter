package com.critter.prototype

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The Android side of the battery and smoothness readout (Readout.kt). Everything runs on the main thread,
 * only while the critter's screen is up: nothing runs in the background, so the readout costs nothing then.
 * Saved in its own small preferences file. It holds no personal data: battery levels, frame times and body names.
 */
object ReadoutKeeper {
    private const val PREFS = "critter_readout"
    private const val KEY = "readout"

    /** What the testing screen shows. Updated once a minute, and when the screen asks. */
    var readout by mutableStateOf(Readout())
        private set

    private var loaded = false

    // Gathered between saves in plain fields, so the frame loop doesn't build a new readout every frame.
    private val frames = HashMap<String, FrameTally>()
    private val tourFrames = HashMap<String, FrameTally>()

    /** Set by the smoothness tour while it runs: frames also count toward its own results. */
    var touring = false
    private var aboutMs = 0L
    private var asleepMs = 0L
    private var awayMs = 0L

    private fun load(context: Context) {
        if (loaded) return
        // Loaded once each time the app starts, so this counts the starts (0.27.3).
        readout = decodeReadout(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)).appStarted()
        loaded = true
    }

    private fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, readout.encode()).apply()
    }

    /** The battery now, or null if the phone won't say. */
    private fun battery(context: Context): BatteryReading? {
        val status = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (e: RuntimeException) {
            null
        } ?: return null
        val level = status.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        if (level < 0 || scale <= 0) return null
        val plugged = status.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val counter = try {
            context.getSystemService(BatteryManager::class.java)
                ?.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                ?.takeIf { it > 0L && it != Long.MIN_VALUE } ?: 0L
        } catch (e: RuntimeException) {
            0L
        }
        return BatteryReading(System.currentTimeMillis(), level * 100 / scale, counter, plugged)
    }

    /** Folds in what the frame loop gathered since the last time. */
    private fun gather() {
        var r = readout.withFrames(frames).withTourFrames(tourFrames)
        tourFrames.clear()
        r = r.spent(RoamState.About, aboutMs).spent(RoamState.Asleep, asleepMs).spent(RoamState.Away, awayMs)
        frames.clear()
        aboutMs = 0L
        asleepMs = 0L
        awayMs = 0L
        readout = r
    }

    private fun reading(context: Context, was: Stretch, next: Stretch) {
        load(context)
        gather()
        battery(context)?.let { readout = readout.read(it, was, next) }
        save(context)
    }

    /**
     * The critter's screen came up. The time since it went was spent elsewhere: as the screen signals said,
     * or not known. A saved Home or Skip here means the app was stopped while its screen was up, so what came
     * after isn't known either. Deep sleep isn't counted.
     */
    fun cameBack(context: Context, deepSleep: Boolean) {
        load(context)
        val was = when (readout.lastStretch) {
            Stretch.ScreenOn, Stretch.ScreenOff, Stretch.Elsewhere -> readout.lastStretch
            else -> Stretch.Elsewhere
        }
        reading(context, was, if (deepSleep) Stretch.Skip else Stretch.Home)
    }

    /** Elsewhere, as best it can tell: screen on or off when the screen signals are heard, else not known. */
    private fun elsewhere(context: Context): Stretch {
        if (!RoutineKeeper.phoneSignals) return Stretch.Elsewhere
        val interactive = try {
            context.getSystemService(PowerManager::class.java)?.isInteractive
        } catch (e: RuntimeException) {
            null
        } ?: return Stretch.Elsewhere
        return if (interactive) Stretch.ScreenOn else Stretch.ScreenOff
    }

    /** Once a minute while its screen is up. */
    fun tick(context: Context, deepSleep: Boolean) =
        reading(context, readout.lastStretch, if (deepSleep) Stretch.Skip else Stretch.Home)

    /** Its screen went (another app, or the screen off). */
    fun went(context: Context) = reading(context, readout.lastStretch, elsewhere(context))

    /**
     * The screen went on or off (RoutineKeeper's screen signals, 0.27.2). While the critter's screen is up,
     * its own readings count that time, so this only changes what an elsewhere stretch is.
     */
    fun screenChanged(context: Context, on: Boolean) {
        load(context)
        val critterUp = readout.lastStretch == Stretch.Home || readout.lastStretch == Stretch.Skip
        // The screen coming on with the critter's screen already counting changes nothing. Going off closes
        // the critter's stretch here; what follows is screen off.
        if (critterUp && on) return
        reading(context, readout.lastStretch, if (on) Stretch.ScreenOn else Stretch.ScreenOff)
    }

    /** For the testing screen: up to date now, without waiting for the next minute. */
    fun refresh(context: Context) {
        load(context)
        gather()
    }

    fun reset(context: Context) {
        load(context)
        gather()
        readout = readout.reset(System.currentTimeMillis())
        save(context)
    }

    // ---- From the frame loop (RoamView.kt). Cheap: a field or a small map entry each.

    fun spent(state: RoamState, ms: Long) {
        if (ms <= 0L || ms > 5_000L) return
        when (state) {
            RoamState.About -> aboutMs += ms
            RoamState.Asleep -> asleepMs += ms
            RoamState.Away -> awayMs += ms
        }
    }

    fun frame(body: String, intervalNs: Long, hz: Float) {
        frames[body] = (frames[body] ?: FrameTally()).frame(intervalNs, hz)
        if (touring) tourFrames[body] = (tourFrames[body] ?: FrameTally()).frame(intervalNs, hz)
    }

    /** A smoothness tour starts: the last one's results go. */
    fun tourStarted(context: Context) {
        load(context)
        gather()
        tourFrames.clear()
        readout = readout.tourStarted(System.currentTimeMillis())
        save(context)
    }

    /** How long [body] has been seen about in this tour, in nanoseconds. */
    fun tourNs(body: String): Long = (readout.tour[body]?.ns ?: 0L) + (tourFrames[body]?.ns ?: 0L)

    /** The tour ended: keep what it found. */
    fun tourEnded(context: Context) {
        load(context)
        gather()
        save(context)
    }

    /** Notification access started listening for the screen signals (RoutineKeeper, 0.27.3). */
    fun listenerStarted(context: Context) {
        load(context)
        readout = readout.listenerStarted()
        save(context)
    }

    fun drew(body: String, spentNs: Long) {
        frames[body] = (frames[body] ?: FrameTally()).drew(spentNs)
        if (touring) tourFrames[body] = (tourFrames[body] ?: FrameTally()).drew(spentNs)
    }
}
