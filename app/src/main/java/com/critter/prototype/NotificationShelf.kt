package com.critter.prototype

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// How notifications reach the critter.
//
// Android only hands notifications to an app the user has switched on under
// "Notification access" in Settings. Once it is on, Android starts the listener below
// and keeps it running, including when the critter isn't on screen. It does nothing
// until a notification arrives. Nothing it reads leaves the phone.

/** Android calls this whenever a notification appears or goes away. */
class CritterNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        NotificationShelf.attach(this)
        // While it's running anyway, it also hears the phone being unlocked and switched off (routines).
        RoutineKeeper.startListening(this)
    }

    override fun onListenerDisconnected() {
        NotificationShelf.detach(this)
        RoutineKeeper.stopListening(this)
        Voice.hush()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn != null) NotificationShelf.posted(this, sbn, announce = true)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null) NotificationShelf.removed(sbn.key)
    }

    /** Takes one notification off the status bar. */
    fun cancelQuietly(key: String) {
        try {
            cancelNotification(key)
        } catch (e: Exception) {
            // The listener was disconnected in the meantime. Nothing to do.
        }
    }

    fun currentNotifications(): List<StatusBarNotification> =
        try {
            activeNotifications?.toList().orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
}

/**
 * Something new just arrived. [id] goes up each time, so the same item twice still counts as news.
 * [watched]: it's from someone the owner asked to hear about (0.28), so it's said even if held back.
 */
data class Arrival(val id: Int, val item: BroughtItem, val watched: Boolean = false)

/**
 * The critter's pile: every notification it is currently holding for the user.
 * Held-back items are also kept in the critter's encrypted memory (MemoryVault), so they
 * survive a restart; everything else is in memory only. Android calls the listener on the
 * main thread, and the screen uses this from the main thread too, so nothing here needs locking.
 */
object NotificationShelf {
    private const val PREFS = "critter"
    private const val LEVEL_PREFIX = "notice_level_"

    private val pileState = MutableStateFlow<List<BroughtItem>>(emptyList())
    val pile: StateFlow<List<BroughtItem>> = pileState

    private val arrivalState = MutableStateFlow<Arrival?>(null)
    val arrival: StateFlow<Arrival?> = arrivalState

    /** What to open when the user taps an item. Android gives us this with the notification. */
    private val tapActions = HashMap<String, PendingIntent>()

    /** The reply box on a message's notification, so the critter can answer it (0.28). */
    private val replyActions = HashMap<String, Notification.Action>()
    private var listener: CritterNotificationListener? = null
    private var arrivals = 0
    private var appContext: Context? = null

    /**
     * Changes the pile. If the held-back items changed, they're saved to memory too.
     * Every change to the pile goes through here.
     */
    private fun setPile(items: List<BroughtItem>) {
        val heldBefore = pileState.value.filter { it.held }
        pileState.value = items
        val heldAfter = items.filter { it.held }
        if (heldAfter != heldBefore) {
            val context = appContext ?: return
            MemoryVault.update(context) { it.copy(heldBack = heldAfter) }
        }
    }

    /**
     * Brings back the held-back items the critter remembered from before a restart.
     * Safe to call more than once; only the first call reads the memory.
     */
    fun remember(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val known = pileState.value.map { it.key }.toSet()
        val remembered = MemoryVault.load(app).heldBack
            .filter { it.key !in known }
            .map { it.copy(level = levelFor(app, it.packageName), held = true) }
        if (remembered.isNotEmpty()) pileState.value = sortBrought(pileState.value + remembered)
    }

    /** After "Forget everything": lets go of every held-back item. Everything else stays. */
    fun forgetHeld() {
        val held = pileState.value.filter { it.held }.map { it.key }.toSet()
        pileState.value = pileState.value.filter { !it.held }
        tapActions.keys.removeAll(held)
        replyActions.keys.removeAll(held)
        EarState.forget()
    }

    /** Privacy mode or deep sleep just started: it isn't looking any more, so its warnings come down. */
    fun takeWarningsDown() {
        appContext?.let { WarningPost.cancelAll(it) }
    }

    fun levelFor(context: Context, packageName: String): NoticeLevel {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LEVEL_PREFIX + packageName, null)
        return NoticeLevel.entries.firstOrNull { it.name == saved } ?: NoticeLevel.Normal
    }

    /** Every app the owner has sorted as Important or Hold back, by package name, for Controls. */
    fun sortedApps(context: Context): List<Pair<String, NoticeLevel>> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).all.mapNotNull { (key, value) ->
            if (!key.startsWith(LEVEL_PREFIX)) return@mapNotNull null
            val level = NoticeLevel.entries.firstOrNull { it.name == value } ?: return@mapNotNull null
            if (level == NoticeLevel.Normal) null else key.removePrefix(LEVEL_PREFIX) to level
        }

    /** Changes how every notification from one app is treated, now and from here on. */
    fun changeLevel(context: Context, packageName: String, level: NoticeLevel) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(LEVEL_PREFIX + packageName, level.name).apply()
        setPile(sortBrought(
            pileState.value.map { item ->
                if (item.packageName != packageName) {
                    item
                } else if (level == NoticeLevel.HeldBack && !item.held) {
                    // Newly held back: take it off the status bar and keep it here.
                    listener?.cancelQuietly(item.key)
                    item.copy(level = level, held = true)
                } else {
                    item.copy(level = level)
                }
            }
        ))
    }

    fun attach(service: CritterNotificationListener) {
        listener = service
        remember(service)
        refresh()
    }

    /** Android stopped sending notifications. Held-back items stay: the critter is keeping those itself. */
    fun detach(service: CritterNotificationListener) {
        if (listener === service) listener = null
        val kept = pileState.value.filter { it.held }
        pileState.value = kept
        tapActions.keys.retainAll(kept.map { it.key }.toSet())
        replyActions.keys.retainAll(kept.map { it.key }.toSet())
    }

    /** Rebuilds the pile from what is on the status bar right now. Held-back items are kept. */
    fun refresh() {
        val service = listener ?: return
        val kept = pileState.value.filter { it.held }
        pileState.value = kept
        tapActions.keys.retainAll(kept.map { it.key }.toSet())
        replyActions.keys.retainAll(kept.map { it.key }.toSet())
        val prefs = CritterPrefs(service)
        if (prefs.deepSleep || prefs.privacyActive()) return
        for (sbn in service.currentNotifications()) posted(service, sbn, announce = false)
    }

    fun posted(service: CritterNotificationListener, sbn: StatusBarNotification, announce: Boolean) {
        // In deep sleep or privacy mode the critter isn't looking: notifications behave as they would without it.
        val prefs = CritterPrefs(service)
        if (prefs.deepSleep || prefs.privacyActive()) return
        val fresh = toItem(service, sbn) ?: return

        val before = pileState.value.firstOrNull { it.key == fresh.key }
        val hold = fresh.level == NoticeLevel.HeldBack && sbn.isClearable
        val item = fresh.copy(held = hold)

        val tap = sbn.notification?.contentIntent
        if (tap != null) tapActions[item.key] = tap
        val replyBox = replyActionOf(sbn.notification)
        if (replyBox != null && item.canReply) replyActions[item.key] = replyBox else replyActions.remove(item.key)
        setPile(sortBrought(pileState.value.filter { it.key != item.key } + item))

        // News: something new in it, and not just the owner's own reply showing up in the conversation.
        val news = announce && (before == null || before.title != item.title || before.text != item.text) && !lastIsOwners(item)
        // Someone the owner asked to hear about (0.28): told even when their app is held back.
        val now = System.currentTimeMillis()
        val watch = if (news) watchFor(MemoryVault.load(service).watches, item, now) else null
        if (watch != null) MemoryVault.update(service) { it.copy(watches = afterFiring(it.watches, watch)) }

        if (hold) service.cancelQuietly(item.key)
        if (news && (!hold || watch != null)) {
            arrivals++
            arrivalState.value = Arrival(arrivals, item, watched = watch != null)
            // "He" now means whoever just wrote, for a follow-up like "what did he say?"
            EarState.heard(item.sender, now)
            // If it smells off, also warn where the owner is looking right now, which is
            // usually not the home screen. Only for real arrivals, never when the pile is rebuilt.
            scamWarning(item, prefs.name)?.let { WarningPost.post(service, it) }
            // And says so aloud: always for someone the owner asked about, otherwise if the
            // owner's talk level asks for that (Talk.kt has the rules).
            if (watch != null) Voice.announceWatched(service, item) else Voice.announce(service, item)
        }
    }

    /**
     * Answers a message with [words] through its notification's own reply box, as if the owner had
     * typed them there (0.28). False when there's no reply box any more, or the app refused it.
     */
    fun reply(context: Context, key: String, words: String): Boolean {
        val action = replyActions[key] ?: return false
        return try {
            val inputs = action.remoteInputs?.filter { it.allowFreeFormInput }?.toTypedArray()
            if (inputs.isNullOrEmpty()) return false
            val results = Bundle()
            for (input in inputs) results.putCharSequence(input.resultKey, words)
            val intent = Intent()
            RemoteInput.addResultsToIntent(inputs, intent, results)
            RemoteInput.setResultsSource(intent, RemoteInput.SOURCE_FREE_FORM_INPUT)
            action.actionIntent.send(context, 0, intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** True while [key] still has a reply box the critter can use. */
    fun canReplyTo(key: String): Boolean = replyActions.containsKey(key)

    /** The notification left the status bar. Held-back items stay, because the critter removed those itself. */
    fun removed(key: String) {
        val item = pileState.value.firstOrNull { it.key == key } ?: return
        if (item.held) return
        setPile(pileState.value.filter { it.key != key })
        tapActions.remove(key)
        replyActions.remove(key)
    }

    /** Removes one item from the pile and from the status bar. */
    fun dismiss(key: String) {
        val item = pileState.value.firstOrNull { it.key == key } ?: return
        if (!item.held) listener?.cancelQuietly(key)
        setPile(pileState.value.filter { it.key != key })
        tapActions.remove(key)
        replyActions.remove(key)
        // The owner has dealt with it, so its warning goes too. (When Android removes a message
        // because the owner opened it, the warning stays: that's when it matters most.)
        appContext?.let { WarningPost.cancel(it, SCAM_TAG, scamWarningId(key)) }
    }

    fun clearAll() {
        for (item in pileState.value) {
            if (!item.held) listener?.cancelQuietly(item.key)
            appContext?.let { WarningPost.cancel(it, SCAM_TAG, scamWarningId(item.key)) }
        }
        setPile(emptyList())
        tapActions.clear()
        replyActions.clear()
    }

    /** Does what tapping the notification would have done, then clears it. */
    fun open(context: Context, key: String): Boolean {
        val item = pileState.value.firstOrNull { it.key == key } ?: return false
        val tap = tapActions[key]
        var opened = false
        if (tap != null) {
            opened = try {
                if (Build.VERSION.SDK_INT >= 34) {
                    // Newer Android wants a clear "yes, the user asked for this" before it opens another app.
                    val options = ActivityOptions.makeBasic()
                    options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    tap.send(context, 0, null, null, null, null, options.toBundle())
                } else {
                    tap.send()
                }
                true
            } catch (e: Exception) {
                false
            }
        }
        if (!opened) {
            val launch = context.packageManager.getLaunchIntentForPackage(item.packageName)
            opened = launch != null && startActivitySafely(context, launch)
        }
        if (opened) dismiss(key)
        return opened
    }

    private fun toItem(context: Context, sbn: StatusBarNotification): BroughtItem? {
        val packageName = sbn.packageName ?: return null
        if (packageName == context.packageName) return null
        if (sbn.isOngoing) return null // music players, navigation, downloads in progress
        val notification = sbn.notification ?: return null
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null // "3 new messages" headers

        val extras = notification.extras ?: return null
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null

        // From 0.28: who it's from, and the last few messages, when it's a message from a person.
        val said = readSaid(extras)
        val isMessage = notification.category == Notification.CATEGORY_MESSAGE || said.isNotEmpty()
        val sender = senderOf(title, said, isMessage)
        val chatName = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()?.ifEmpty { null }
        val group = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)

        val manager = context.packageManager
        val appLabel = try {
            manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
        } catch (e: Exception) {
            packageName
        }
        return BroughtItem(
            key = sbn.key,
            packageName = packageName,
            appLabel = appLabel,
            title = title,
            text = text,
            time = sbn.postTime,
            level = levelFor(context, packageName),
            held = false,
            smell = smellTest(title, text),
            sender = sender,
            said = said,
            canReply = sender != null && replyActionOf(notification) != null,
            chat = if (group) chatName else null,
        )
    }

    /** The messages a chat app lists in its notification, oldest first. The owner's own have no sender. */
    private fun readSaid(extras: Bundle): List<Said> {
        try {
            @Suppress("DEPRECATION")
            val bundles = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return emptyList()
            @Suppress("DEPRECATION")
            val me = (extras.getParcelable<Person>(Notification.EXTRA_MESSAGING_PERSON)?.name
                ?: extras.getCharSequence(Notification.EXTRA_SELF_DISPLAY_NAME))?.toString()?.trim().orEmpty()
            return Notification.MessagingStyle.Message.getMessagesFromBundleArray(bundles).mapNotNull { message ->
                val words = message.text?.toString()?.trim().orEmpty()
                if (words.isEmpty()) return@mapNotNull null
                val who = message.senderPerson?.name?.toString()?.trim().orEmpty()
                Said(if (who == me) "" else who, words, message.timestamp)
            }.takeLast(SAID_LIMIT)
        } catch (e: Exception) {
            return emptyList()
        }
    }

    /** The reply box on a notification, if it has one that takes typed words. */
    private fun replyActionOf(notification: Notification?): Notification.Action? {
        val actions = notification?.actions ?: return null
        val usable = actions.filter { action ->
            action.actionIntent != null && action.remoteInputs?.any { it.allowFreeFormInput } == true
        }
        return usable.firstOrNull { it.semanticAction == Notification.Action.SEMANTIC_ACTION_REPLY } ?: usable.firstOrNull()
    }
}

/** True once the user has switched on "Notification access" for the critter in Settings. */
fun isNotificationAccessOn(context: Context): Boolean =
    try {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager != null &&
            manager.isNotificationListenerAccessGranted(ComponentName(context, CritterNotificationListener::class.java))
    } catch (e: Exception) {
        false
    }

/** Opens the Settings page where the user switches notification access on or off. */
fun openNotificationAccessSettings(context: Context): Boolean =
    startActivitySafely(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
