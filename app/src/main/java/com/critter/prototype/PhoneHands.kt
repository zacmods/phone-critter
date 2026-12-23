package com.critter.prototype

import android.app.NotificationManager
import android.app.SearchManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent

/**
 * The things the critter finishes on its own, without bringing up another app's screen (from 0.21):
 * timers and alarms, what's playing, the flashlight, the ringer and Do Not Disturb.
 *
 * Each one does the thing and returns a [Did]: what to say, and what to write in its list of what it
 * did (nothing, if it didn't happen). None of them needs a new permission. Do Not Disturb and silent
 * mode use the access the critter already has for notifications; without it, they open the page where
 * the owner can allow it.
 */
class Did(val say: String, val deed: String? = null)

object PhoneHands {
    private const val FAILED = "Hmm, that didn't work on this phone."

    /** Starts a timer in the phone's clock app, without showing it. */
    fun timer(context: Context, seconds: Int): Did {
        val length = formatDuration(seconds)
        val started = startActivitySafely(
            context,
            Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
        )
        return if (started) Did("Timer set for $length.", "Started a $length timer") else Did(FAILED)
    }

    /** Sets an alarm in the phone's clock app, without showing it. */
    fun alarm(context: Context, hour: Int, minute: Int): Did {
        val time = formatClock(hour, minute)
        val set = startActivitySafely(
            context,
            Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
        )
        return if (set) Did("Alarm set for $time.", "Set an alarm for $time") else Did(FAILED)
    }

    fun flashlight(context: Context, on: Boolean): Did {
        return try {
            val cameras = context.getSystemService(CameraManager::class.java) ?: return Did(FAILED)
            val withFlash = cameras.cameraIdList.filter { id ->
                cameras.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            // The one on the back, if there's a choice.
            val id = withFlash.firstOrNull { id ->
                cameras.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: withFlash.firstOrNull() ?: return Did("This phone doesn't have a flashlight.")
            cameras.setTorchMode(id, on)
            if (on) Did("Flashlight on.", "Turned the flashlight on") else Did("Flashlight off.", "Turned the flashlight off")
        } catch (e: Exception) {
            // Another app has the camera, or the phone refused.
            Did("I couldn't reach the flashlight. Something else may be using the camera.")
        }
    }

    /** How many apps have something to play or pause right now. Null when it isn't allowed to know. */
    private fun playing(context: Context): Int? = try {
        context.getSystemService(MediaSessionManager::class.java)
            ?.getActiveSessions(ComponentName(context, CritterNotificationListener::class.java))?.size
    } catch (e: SecurityException) {
        null // notification access is off
    }

    /** Presses a media button, the way a headset would. Whatever is playing (or last played) answers. */
    private fun press(context: Context, key: Int): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
        return true
    }

    private fun openMusicApp(context: Context): Boolean =
        startActivitySafely(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))

    /** Play, pause, next or previous, for whatever is playing. */
    fun media(context: Context, action: MediaAction): Did {
        val audio = context.getSystemService(AudioManager::class.java) ?: return Did(FAILED)
        val sessions = playing(context)
        val nothingThere = sessions == 0 && !audio.isMusicActive
        return when (action) {
            MediaAction.Pause -> when {
                !audio.isMusicActive -> Did("Nothing's playing.")
                press(context, KeyEvent.KEYCODE_MEDIA_PAUSE) -> Did("Paused.", "Paused what was playing")
                else -> Did(FAILED)
            }
            MediaAction.Play -> when {
                audio.isMusicActive -> Did("It's already playing.")
                // Nothing to resume: bring up the music app instead of pretending.
                nothingThere -> if (openMusicApp(context)) Did("Nothing was playing, so here's your music.", "Opened the music app") else Did("Nothing to play yet. Open a music app first.")
                press(context, KeyEvent.KEYCODE_MEDIA_PLAY) -> Did("Playing.", "Started playing again")
                else -> Did(FAILED)
            }
            MediaAction.Next -> when {
                nothingThere -> Did("Nothing's playing.")
                press(context, KeyEvent.KEYCODE_MEDIA_NEXT) -> Did("Skipped.", "Skipped to the next one")
                else -> Did(FAILED)
            }
            MediaAction.Previous -> when {
                nothingThere -> Did("Nothing's playing.")
                press(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) -> Did("Back one.", "Went back to the one before")
                else -> Did(FAILED)
            }
        }
    }

    /**
     * "Play jazz", "play jazz on Spotify": asks a music app to find it and start. [appPackage] is the
     * app that was named, if any. This one does bring up the music app, which then plays.
     */
    fun playMusic(context: Context, what: String, appPackage: String?, appLabel: String?): Did {
        val where = if (appLabel != null) " in $appLabel" else ""
        // Found on the Galaxy A15 (Nov 16, 2026): Spotify ignores a direct request to play from an app
        // like this one, and only shows its search. So this hand doesn't claim the song is playing:
        // it brings the music app up with the request, and says so.
        if (playBySearchScreen(context, what, appPackage)) {
            return Did("I've asked for $what$where. If it only shows the search, tap the one you want.", "Asked for $what$where")
        }
        return playFallback(context, what, appPackage, appLabel)
    }

    private fun playBySearchScreen(context: Context, what: String, appPackage: String?): Boolean {
        val search = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
            .putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            .putExtra(SearchManager.QUERY, what)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (appPackage != null) search.setPackage(appPackage)
        return startActivitySafely(context, search)
    }

    private fun playFallback(context: Context, what: String, appPackage: String?, appLabel: String?): Did {
        // The named app doesn't take requests like this: open it, at least.
        if (appPackage != null) {
            val open = context.packageManager.getLaunchIntentForPackage(appPackage)
            if (open != null && startActivitySafely(context, open)) {
                return Did("$appLabel won't take a request from me, so here it is.", "Opened $appLabel")
            }
        }
        return if (openMusicApp(context)) Did("I couldn't ask for $what, so here's your music.", "Opened the music app")
        else Did("I couldn't find a music app to play $what.")
    }

    /** True when the critter may change Do Not Disturb. Having notification access is enough. */
    private fun mayQuiet(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

    private fun askToQuiet(context: Context, what: String): Did {
        val opened = startActivitySafely(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        return Did(
            if (opened) "I need Do Not Disturb access to $what. Turn it on for me here, then ask again."
            else "I need Do Not Disturb access to $what. It's in the phone's settings, under special app access.",
        )
    }

    fun doNotDisturb(context: Context, on: Boolean): Did {
        if (!mayQuiet(context)) return askToQuiet(context, "change Do Not Disturb")
        return try {
            val notifications = context.getSystemService(NotificationManager::class.java) ?: return Did(FAILED)
            notifications.setInterruptionFilter(
                if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL,
            )
            if (on) Did("Do Not Disturb is on.", "Turned Do Not Disturb on") else Did("Do Not Disturb is off.", "Turned Do Not Disturb off")
        } catch (e: SecurityException) {
            askToQuiet(context, "change Do Not Disturb")
        }
    }

    fun ringer(context: Context, mode: RingerMode): Did {
        val audio = context.getSystemService(AudioManager::class.java) ?: return Did(FAILED)
        return try {
            audio.ringerMode = when (mode) {
                RingerMode.Ring -> AudioManager.RINGER_MODE_NORMAL
                RingerMode.Vibrate -> AudioManager.RINGER_MODE_VIBRATE
                RingerMode.Silent -> AudioManager.RINGER_MODE_SILENT
            }
            when (mode) {
                RingerMode.Ring -> Did("Ringer on.", "Turned the ringer on")
                RingerMode.Vibrate -> Did("Ringer set to vibrate.", "Set the ringer to vibrate")
                RingerMode.Silent -> Did("Ringer silenced.", "Silenced the ringer")
            }
        } catch (e: SecurityException) {
            // Android guards silent mode the same way as Do Not Disturb.
            askToQuiet(context, "silence the ringer")
        }
    }
}

/** Writes down something the critter did, unless privacy mode is on (then it keeps nothing new). */
object DeedLog {
    fun record(context: Context, what: String?) {
        if (what.isNullOrBlank()) return
        val app = context.applicationContext
        if (CritterPrefs(app).privacyActive()) return
        MemoryVault.update(app) { it.copy(deeds = addDeed(it.deeds, Deed(System.currentTimeMillis(), what))) }
    }
}
