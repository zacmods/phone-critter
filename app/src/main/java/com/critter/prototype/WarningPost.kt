package com.critter.prototype

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

// Shows the critter's warnings as notifications, so they reach the owner in any app.
//
// Until 0.13 a warning was only a line under the dog on the home screen. A scam text read in
// Messages, or a faked caller behind the call screen, was never seen. What may be posted is
// decided in Warnings.kt; this file only does the posting.
//
// Nothing is posted unless the owner switched "Warn me anywhere" on in the guard panel and
// Android allows Critter to show notifications.

object WarningPost {
    /**
     * Android keeps a channel's sound and vibration as first created, so a change to them
     * needs a new name here (critter_warnings_2, and delete the old one).
     */
    private const val CHANNEL = "critter_warnings_1"

    /** Marks the intent a tapped warning sends to MainActivity. The value is a WarningOpens name. */
    const val EXTRA_OPENS = "critter_warning_opens"

    /** How long a warning stays if it's never touched. */
    private const val STAYS_MILLIS = 2 * 60 * 60_000L

    /** The colour behind the face on a warning: amber, the wary colour. */
    private const val WARY_COLOR = 0xFFB55F00.toInt()

    private fun manager(context: Context): NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    /** True when Android lets Critter show notifications. On Android 13 and later the owner is asked first. */
    fun allowed(context: Context): Boolean =
        try {
            manager(context)?.areNotificationsEnabled() == true
        } catch (e: Exception) {
            false
        }

    /** True when the owner wants warnings outside the home screen and Android allows them. */
    fun isOn(context: Context): Boolean = CritterPrefs(context).warnAnywhere && allowed(context)

    /** A quiet channel: it pops up and gives one low buzz, with no sound. The message already made its own. */
    private fun ensureChannel(manager: NotificationManager) {
        if (manager.getNotificationChannel(CHANNEL) != null) return
        val channel = NotificationChannel(CHANNEL, "Warnings", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "Only when a message or a caller smells off. Critter never uses notifications for anything else."
        channel.setSound(null, null)
        channel.enableVibration(true)
        channel.vibrationPattern = longArrayOf(0L, 350L)
        channel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        channel.setShowBadge(false)
        manager.createNotificationChannel(channel)
    }

    /** Shows [warning] if warnings are on. Returns whether it was shown. Never throws. */
    fun post(context: Context, warning: Warning): Boolean {
        val app = context.applicationContext
        return try {
            if (!isOn(app)) return false
            val manager = manager(app) ?: return false
            ensureChannel(manager)

            // Tapping opens Critter on the pile or the guard panel. Each gets its own action name,
            // so Android keeps the two apart.
            val open = Intent(app, MainActivity::class.java)
                .setAction("com.critter.prototype.OPEN_" + warning.opens.name.uppercase())
                .putExtra(EXTRA_OPENS, warning.opens.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val tap = PendingIntent.getActivity(
                app, warning.opens.ordinal, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // What a locked phone shows when it's set to hide private notifications.
            val locked = Notification.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_face_wary)
                .setColor(WARY_COLOR)
                .setContentTitle(warning.title)
                .setContentText(warning.lockScreenText)
                .build()

            val notification = Notification.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_face_wary)
                .setColor(WARY_COLOR)
                .setContentTitle(warning.title)
                .setContentText(warning.text)
                .setStyle(Notification.BigTextStyle().bigText(warning.text))
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setOnlyAlertOnce(!warning.buzzAgain)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setPublicVersion(locked)
                .setTimeoutAfter(STAYS_MILLIS)
                .setShowWhen(true)
                .build()
            manager.notify(warning.tag, warning.id, notification)
            true
        } catch (e: Exception) {
            // A warning that can't be shown must never break notifications or calls.
            false
        }
    }

    /** Takes one warning down, for example when its message is cleared from the pile. */
    fun cancel(context: Context, tag: String, id: Int) {
        try {
            manager(context.applicationContext)?.cancel(tag, id)
        } catch (e: Exception) {
            // Nothing to take down.
        }
    }

    /** Takes down every warning: when warnings are switched off, or the critter stops looking. */
    fun cancelAll(context: Context) {
        try {
            manager(context.applicationContext)?.cancelAll()
        } catch (e: Exception) {
            // Nothing to take down.
        }
    }

    /** Android's page for Critter's notifications, for when they've been blocked there. */
    fun openSettings(context: Context): Boolean =
        startActivitySafely(
            context,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
}

/** What the home screen is being asked to open. */
enum class Summoned { Pile, Guard, Ask }

/**
 * A tapped warning, or the phone's assistant shortcut, asking the home screen to open something.
 * MainActivity fills it in from the intent; the home screen watches [count] and takes the request once.
 */
object Summons {
    private var waiting: Summoned? = null

    /** Goes up with every request, so the same panel can be asked for twice in a row. */
    var count by mutableIntStateOf(0)
        private set

    /** Reads a tapped warning's request out of [intent], once: the mark is removed afterwards. */
    fun from(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_ASSIST) {
            // Critter is the phone's assistant app and the owner used the assistant shortcut.
            intent.action = Intent.ACTION_MAIN
            waiting = Summoned.Ask
            count++
            return
        }
        val name = intent.getStringExtra(WarningPost.EXTRA_OPENS) ?: return
        intent.removeExtra(WarningPost.EXTRA_OPENS)
        waiting = Summoned.entries.firstOrNull { it.name == name } ?: return
        count++
    }

    fun take(): Summoned? {
        val asked = waiting
        waiting = null
        return asked
    }
}
