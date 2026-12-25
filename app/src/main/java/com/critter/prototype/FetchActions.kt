package com.critter.prototype

import android.Manifest
import android.app.KeyguardManager
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.MediaStore
import android.util.Size
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

// Turns a request into something the phone actually does: open an app, dial, set a timer.
// Nothing here leaves the phone. Contacts and photos are only read, and only after the user allows it.

/**
 * Something that reaches another person (a text, a call): the reply says it back, the ask bar counts
 * down with a Cancel button, and only then [doIt] runs. Closing the ask bar cancels it.
 */
class SayFirst(val goNow: String, val cancelled: String, val doIt: () -> Did)

/**
 * One thing the user can pick. [run] does it and reports whether it worked. [deed] is what to write
 * in its list of what it did, if it worked ("Opened a call to Dad").
 */
class FetchOption(
    val title: String,
    val subtitle: String?,
    val iconKey: String?,
    val deed: String? = null,
    /** Picking this leads to another reply (say, a text to read back), not straight to an action. */
    val then: (() -> FetchReply)? = null,
    val run: () -> Boolean = { true },
)

/**
 * The critter's answer. [runNow] is set when there's exactly one obvious thing to do.
 * Otherwise [options] holds choices, [photos] holds pictures it found,
 * [needsPermission] names the Android permission it has to ask for first,
 * or [openGuard] means "show the guard dog panel and run the app check-up".
 */
class FetchReply(
    val say: String,
    val options: List<FetchOption> = emptyList(),
    val runNow: (() -> Boolean)? = null,
    val needsPermission: String? = null,
    val photos: List<Uri> = emptyList(),
    val openGuard: Boolean = false,
    /** A small extra line, like which part of the critter worked out the request. */
    val note: String? = null,
    /** A change to what it remembers you told it, made on the main thread when the reply shows. */
    val memoryChange: ((List<Fact>) -> List<Fact>)? = null,
    /** What to write in its list of what it did, once [runNow] has worked. */
    val deed: String? = null,
    /** Said back first, with a moment to cancel (texts and calls). [say] is the read-back. */
    val sayFirst: SayFirst? = null,
    /** A change to the people it listens out for (0.28), made on the main thread when the reply shows. */
    val watchChange: ((List<Watch>) -> List<Watch>)? = null,
    /** A change to what it was taught (0.30), made on the main thread when the reply shows. */
    val taughtChange: ((MemoryContents) -> MemoryContents)? = null,
    /**
     * Something it finishes on its own (PhoneHands.kt): it does it, then says how it went. The ask
     * bar stays open to show that, because no other app's screen comes up to confirm it. Kept last,
     * so it can be written as `FetchReply("...") { PhoneHands.timer(...) }`.
     */
    val doNow: (() -> Did)? = null,
) {
    private fun copy(say: String = this.say, options: List<FetchOption> = this.options, runNow: (() -> Boolean)? = this.runNow, note: String? = this.note) =
        FetchReply(say, options, runNow, needsPermission, photos, openGuard, note, memoryChange, deed, sayFirst, watchChange, taughtChange, doNow)

    fun withNote(text: String) = copy(note = text)

    /** The same reply, worded differently. */
    fun saying(text: String) = copy(say = text)

    /**
     * The same thing, but left for the owner to start: it says [caution] and waits for a tap on
     * [title] instead of going ahead. Replies that already wait for a choice only get the caution.
     */
    fun leftToOwner(caution: String, title: String): FetchReply {
        val action = runNow ?: return copy(say = caution)
        return copy(say = caution, options = listOf(FetchOption(title, null, null, deed) { action() }), runNow = null)
    }
}

data class PhoneEntry(val name: String, val number: String, val kind: String)

private const val MaxChoices = 8
private const val MaxPhotos = 120

/** Starts another app's screen. Returns false when the phone has nothing that can handle it. */
fun startActivitySafely(context: Context, intent: Intent): Boolean =
    try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        false
    }

fun launchApp(context: Context, app: AppTarget): Boolean =
    startActivitySafely(
        context,
        Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
    )

/** Opens the dialer with the number filled in. The user still presses the call button. */
private fun dial(context: Context, number: String): Boolean =
    startActivitySafely(context, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))

/** Opens the messaging app with the person and text filled in. The user still presses send. */
private fun writeMessage(context: Context, number: String, body: String): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
    if (body.isNotEmpty()) intent.putExtra("sms_body", body)
    return startActivitySafely(context, intent)
}

private fun granted(context: Context, permission: String) =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** Sends a text without bringing up the messaging app. Long ones go as several parts. */
private fun sendSms(context: Context, number: String, body: String): Boolean = try {
    @Suppress("DEPRECATION")
    val sms = if (Build.VERSION.SDK_INT >= 31) context.getSystemService(android.telephony.SmsManager::class.java) else android.telephony.SmsManager.getDefault()
    val parts = sms.divideMessage(body)
    if (parts.size > 1) sms.sendMultipartTextMessage(number, null, parts, null, null) else sms.sendTextMessage(number, null, body, null, null)
    true
} catch (e: Exception) {
    false
}

/** Starts the call itself, where [dial] only brings up the dialer. */
private fun placeCall(context: Context, number: String): Boolean =
    startActivitySafely(context, Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null)))

/**
 * A text to one person, by the rules in Hands.kt. No words yet: the messaging app opens to write
 * them. Looks like a code or password: left for the owner to open and send. Otherwise it's said
 * back, and sent after a moment to cancel.
 */
private fun textReply(context: Context, name: String, number: String, body: String): FetchReply {
    val open = { writeMessage(context, number, body) }
    if (body.isBlank()) return FetchReply("Texting $name.", runNow = open, deed = "Opened a text to $name")
    if (gate(Hand.Text, body) == Gate.LeaveToOwner) {
        return FetchReply(SECRET_CAUTION, options = listOf(FetchOption("Open the message to $name", null, null, "Opened a text to $name", run = open)))
    }
    if (!granted(context, Manifest.permission.SEND_SMS)) {
        return FetchReply(
            "To send texts for you, I need permission to send them. I only send what you ask me to, after saying it back.",
            needsPermission = Manifest.permission.SEND_SMS,
        )
    }
    return FetchReply(
        readBackText(name, body),
        sayFirst = SayFirst("Send now", "Okay, not sent.") {
            if (sendSms(context, number, body)) {
                Did("Sent.", "Sent a text to $name")
            } else {
                open()
                Did("It wouldn't send, so here it is for you to send.")
            }
        },
    )
}

/** A call to one person: said first, then placed after a moment to cancel. */
private fun callReply(context: Context, name: String, number: String): FetchReply {
    if (!granted(context, Manifest.permission.CALL_PHONE)) {
        return FetchReply(
            "To make calls for you, I need permission to start them. I only call who you ask me to.",
            needsPermission = Manifest.permission.CALL_PHONE,
        )
    }
    return FetchReply(
        readBackCall(name),
        sayFirst = SayFirst("Call now", "Okay, not calling.") {
            if (placeCall(context, number)) Did("", "Called $name") else if (dial(context, number)) Did("", "Opened a call to $name") else Did("Hmm, that didn't work on this phone.")
        },
    )
}

private fun openSetting(context: Context, target: SettingTarget): Boolean =
    startActivitySafely(context, Intent(target.action)) || startActivitySafely(context, Intent(SettingTarget.General.action))

private fun webSearch(context: Context, query: String): Boolean =
    startActivitySafely(context, Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query)) ||
        startActivitySafely(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))))

fun hasContactsPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

/**
 * Everyone in the phone's contacts who has a phone number, by name, for suggestions as the owner types (0.25).
 * Read when the ask bar opens and kept only while it's open. Empty without permission.
 */
fun contactNames(context: Context): List<String> {
    val out = LinkedHashSet<String>()
    try {
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.DISPLAY_NAME),
            null,
            null,
            "${Phone.DISPLAY_NAME} ASC",
        )?.use { cursor ->
            while (cursor.moveToNext() && out.size < 2000) {
                cursor.getString(0)?.trim()?.takeIf { it.isNotEmpty() }?.let { out += it }
            }
        }
    } catch (e: Exception) {
        // No permission or no contacts app: no names to suggest.
    }
    return out.toList()
}

/** Phone numbers of contacts whose name contains [name]. Reads the phone's own contact list. */
private fun findPhones(context: Context, name: String): List<PhoneEntry> {
    val out = ArrayList<PhoneEntry>()
    val seen = HashSet<String>()
    try {
        context.contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER, Phone.TYPE, Phone.LABEL),
            "${Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$name%"),
            "${Phone.DISPLAY_NAME} ASC",
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val displayName = cursor.getString(0) ?: continue
                val number = cursor.getString(1) ?: continue
                val key = displayName + "|" + number.filter { it.isDigit() || it == '+' }
                if (!seen.add(key)) continue
                val kind = Phone.getTypeLabel(context.resources, cursor.getInt(2), cursor.getString(3) ?: "").toString()
                out += PhoneEntry(displayName, number, kind)
            }
        }
    } catch (e: Exception) {
        // No permission or no contacts app: treat it as "nobody found".
    }
    return bestMatches(name, out) { it.name }
}

private val needContactsReply = FetchReply(
    say = "To find people, I need to see your contacts. They never leave this phone.",
    needsPermission = Manifest.permission.READ_CONTACTS,
)

/** Which permission lets an app see photos depends on the Android version. */
fun photoPermission(): String =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasPhotoPermission(context: Context): Boolean =
    context.checkSelfPermission(photoPermission()) == PackageManager.PERMISSION_GRANTED

/** The newest photos in [range], newest first. Reads the phone's own photo index. */
private fun findPhotos(context: Context, range: PhotoRange): List<Uri> {
    val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val taken = MediaStore.Images.Media.DATE_TAKEN // milliseconds
    val added = MediaStore.Images.Media.DATE_ADDED // seconds
    val start = range.start
    val end = range.end
    var selection: String? = null
    var args: Array<String>? = null
    if (start != null && end != null) {
        val zone = ZoneId.systemDefault()
        val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val until = end.atStartOfDay(zone).toInstant().toEpochMilli()
        // Some photos have no "taken" time, so fall back to when they were saved.
        selection = "($taken >= ? AND $taken < ?) OR ($taken IS NULL AND $added >= ? AND $added < ?)"
        args = arrayOf(from.toString(), until.toString(), (from / 1000).toString(), (until / 1000).toString())
    }
    val out = ArrayList<Uri>()
    try {
        context.contentResolver.query(
            images,
            arrayOf(MediaStore.Images.Media._ID),
            selection,
            args,
            "$added DESC",
        )?.use { cursor ->
            while (out.size < MaxPhotos && cursor.moveToNext()) {
                out += Uri.withAppendedPath(images, cursor.getLong(0).toString())
            }
        }
    } catch (e: Exception) {
        // No permission or no photo storage: treat it as "none found".
    }
    return out
}

/** A small preview of a photo, or null if it can't be read. Slow, so call it off the main thread. */
fun loadPhotoThumbnail(context: Context, photo: Uri): Bitmap? =
    try {
        context.contentResolver.loadThumbnail(photo, Size(256, 256), null)
    } catch (e: Exception) {
        null
    }

/** Opens one photo in the phone's gallery app. */
fun viewPhoto(context: Context, photo: Uri): Boolean =
    startActivitySafely(
        context,
        Intent(Intent.ACTION_VIEW).setDataAndType(photo, "image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
    )

private fun replyPhotos(context: Context, whenText: String): FetchReply {
    if (CritterPrefs(context).privacyActive()) return privacyReply("photos")
    if (!hasPhotoPermission(context)) {
        return FetchReply(
            say = "To fetch photos, I need to see them. They never leave this phone.",
            needsPermission = photoPermission(),
        )
    }
    val weekStart = WeekFields.of(Locale.getDefault()).firstDayOfWeek
    val range = photoRange(whenText, LocalDate.now(), weekStart)
        ?: return FetchReply("I didn't catch which dates you meant.")
    val found = findPhotos(context, range)
    val newest = range.start == null
    return when {
        found.isEmpty() && newest -> FetchReply("I couldn't find any photos on this phone.")
        found.isEmpty() -> FetchReply("I couldn't find any photos ${range.label}.")
        newest -> FetchReply("Here are your newest photos.", photos = found)
        found.size >= MaxPhotos -> FetchReply("Here are the newest $MaxPhotos photos ${range.label}.", photos = found)
        found.size == 1 -> FetchReply("I found 1 photo ${range.label}.", photos = found)
        else -> FetchReply("I found ${found.size} photos ${range.label}.", photos = found)
    }
}

private fun dontKnow(context: Context, text: String, say: String = CANT_FETCH) =
    FetchReply(
        say = say,
        options = listOf(
            FetchOption("Search the web for \"$text\"", null, null, "Searched the web for $text") { webSearch(context, text) },
        ),
    )

/**
 * Works out what to do for [text]. The rules go first. When they're only guessing, the brain
 * gets a turn, and if it can't make sense of it either, the rules' guess stands.
 * May read contacts and run the brain, so call it off the main thread.
 */
fun resolveFetch(context: Context, text: String, apps: List<AppTarget>): FetchReply {
    // Its personality words the reply (Personality.kt). What it does is the same in every style.
    val store = PersonalityStore(context)
    store.noteAsk() // counts towards drift (0.31)
    val voice = store.style
    val reply = resolvePlain(context, text, apps, voice)
    return reply.saying(inVoice(voice, reply.say))
}

/**
 * From 0.30, what it was taught comes first: teaching itself, then shortcuts, then names ("call Pops"
 * is "call Dad"). A shortcut's steps come back through here with [inShortcut], so a shortcut can't run
 * another one or teach anything.
 */
private fun resolvePlain(context: Context, text: String, apps: List<AppTarget>, voice: Personality, inShortcut: Boolean = false): FetchReply {
    val memory = MemoryVault.load(context)
    if (!inShortcut) {
        parseTeach(text)?.let { ask -> replyTeach(context, ask, memory)?.let { return it } }
        shortcutFor(text, memory.shortcuts)?.let { return runShortcut(context, it, apps, voice) }
        parseCharacterAsk(text)?.let { return replyCharacter(context, it) }
    }
    // Names it was taught. Not inside "remember...", which keeps your own words.
    val asked = if (memory.aliases.isEmpty() || parseMemoryAsk(text) is MemoryAsk.Remember) text else withAliases(text, memory.aliases)
    return resolveUntaught(context, asked, apps, voice)
}

private fun resolveUntaught(context: Context, text: String, apps: List<AppTarget>, voice: Personality): FetchReply {
    val cleaned = cleanRequest(text)
    // "Remember that...", "what's my locker number?": its memory of you goes first. A question none
    // of its memories answers goes on to the rules and the brain like any other request.
    val facts = MemoryVault.load(context).facts
    // Questions about the critter itself aren't questions about the owner's memories.
    // From 0.29: "what did you do yesterday?" or "...on Monday?"
    parseDeedsDay(text, java.time.LocalDate.now())?.let { back ->
        val clock = java.text.SimpleDateFormat("h:mm a", Locale.getDefault())
        val zone = java.time.ZoneId.systemDefault()
        return FetchReply(answerDeedsOn(MemoryVault.load(context).deeds, back, java.time.LocalDate.now(zone), zone) { clock.format(java.util.Date(it)) })
    }
    parseFetch(text).let { about ->
        if (about == FetchRequest.WhatDidYouDo || about == FetchRequest.WhatCanYouDo) return resolveRequest(context, about, cleaned, apps)
    }
    // From 0.28: messages from people ("what did he say?", "tell him sounds good", "let me know when
    // Mom texts"). Before its memory of you, so "what did Dad say?" is about Dad's message.
    parseEarAsk(text)?.let { ask -> return replyEar(context, ask, cleaned, apps) }
    parseMemoryAsk(text)?.let { ask ->
        val prefs = CritterPrefs(context)
        answerMemory(ask, facts, System.currentTimeMillis(), prefs.privacyActive(), prefs.name, voice)?.let { answer ->
            return FetchReply(answer.say, memoryChange = answer.change)
        }
    }
    val parsed = parseFetchDetailed(text)
    // A question about the owner's own things that no memory answers. Not one about the phone's
    // settings ("what's my battery"), which the brain can still open.
    val aboutSettings = SettingTarget.entries.any { t -> t.keywords.any { k -> cleaned.contains(k, ignoreCase = true) } }
    if (!parsed.sure && !aboutSettings && looksPersonalQuestion(text)) return FetchReply(dontRememberLine(voice))
    if (needsBrain(parsed, cleaned, apps) && BrainModel.usable(context)) {
        val answer = BrainModel.understand(context, text.trim())
        val request = answer?.request
        if (answer != null && request != null && request != FetchRequest.Empty) {
            val seconds = String.format(Locale.US, "%.1f", answer.millis / 1000.0)
            return resolveRequest(context, request, cleaned, apps).withNote("My brain worked that out in $seconds s.")
        }
    }
    return resolveRequest(context, parsed.request, cleaned, apps)
}

/** Carries out one request, whichever part of the critter understood it. */
private fun resolveRequest(context: Context, request: FetchRequest, cleaned: String, apps: List<AppTarget>): FetchReply {
    return when (request) {
        FetchRequest.Empty -> FetchReply(ASK_WHAT)

        // Things it finishes on its own (from 0.21). It does them, then says how it went.
        is FetchRequest.Timer -> FetchReply("Setting a timer for ${formatDuration(request.seconds)}.") {
            PhoneHands.timer(context, request.seconds)
        }
        is FetchRequest.Alarm -> FetchReply("Setting an alarm for ${formatClock(request.hour, request.minute)}.") {
            PhoneHands.alarm(context, request.hour, request.minute)
        }
        is FetchRequest.Flashlight -> FetchReply("") { PhoneHands.flashlight(context, request.on) }
        is FetchRequest.Media -> FetchReply("") { PhoneHands.media(context, request.action) }
        is FetchRequest.Ringer -> FetchReply("") { PhoneHands.ringer(context, request.mode) }
        is FetchRequest.DoNotDisturb -> FetchReply("") { PhoneHands.doNotDisturb(context, request.on) }
        is FetchRequest.PlayMusic -> replyPlay(context, request, cleaned, apps)

        FetchRequest.WhatCanYouDo -> FetchReply(whatICanDo())
        FetchRequest.WhatDidYouDo -> replyDeeds(context)

        // Things it never does, whoever or whatever asks.
        is FetchRequest.Never -> when (request.kind) {
            NeverKind.Delete -> FetchReply(request.kind.say)
            NeverKind.Spend -> FetchReply(
                request.kind.say,
                options = listOf(
                    FetchOption("Search the web for \"$cleaned\"", null, null, "Searched the web for $cleaned") { webSearch(context, cleaned) },
                ),
            )
        }

        // A question about today's weather is answered from the Fetcher helper's report, if there is one.
        is FetchRequest.WebSearch ->
            (if (asksTodaysWeather(request.query)) replyWeather(context, request.query) else null) ?: FetchReply(
                say = "Searching for ${request.query}.",
                runNow = { webSearch(context, request.query) },
                deed = "Searched the web for ${request.query}",
            )

        FetchRequest.CheckUp -> FetchReply(CHECKUP_OPENS, openGuard = true)

        FetchRequest.Weather -> replyWeather(context, "weather today") ?: FetchReply(
            say = "Searching for today's weather.",
            runNow = { webSearch(context, "weather today") },
            deed = "Searched the web for today's weather",
        )

        FetchRequest.News -> replyNews(context)

        is FetchRequest.Photos -> replyPhotos(context, request.whenText)

        is FetchRequest.PhotosOf -> FetchReply(
            "I can't look inside photos yet. I can find them by date, like \"photos from last week\".",
        )

        is FetchRequest.Call -> replyCall(context, request.who, cleaned, apps)
        // A text that looks like it carries a code or a password is never started without a tap (Hands.kt).
        is FetchRequest.Message -> replyMessage(context, request.rest, cleaned, apps)
        is FetchRequest.MessageTo -> replyMessageTo(context, request.who, request.body, cleaned)
        is FetchRequest.Open -> replyOpen(context, request.name, request.settingsHint, apps)
            ?: dontKnow(context, cleaned)
    }
}

/** "What did you do today?", from its list of what it did. */
private fun replyDeeds(context: Context): FetchReply {
    val midnight = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val clock = java.text.SimpleDateFormat("h:mm a", Locale.getDefault())
    return FetchReply(answerDeeds(MemoryVault.load(context).deeds, midnight) { clock.format(java.util.Date(it)) })
}

/** "Play jazz", "play jazz on Spotify", "play some music". "Play Store" is an app, not a song. */
private fun replyPlay(context: Context, request: FetchRequest.PlayMusic, cleaned: String, apps: List<AppTarget>): FetchReply {
    val asApp = exactMatches(cleaned, apps) { it.label }.ifEmpty { if (request.app.isEmpty()) exactMatches(request.what, apps) { it.label } else emptyList() }
    if (asApp.isNotEmpty()) return appReply(context, asApp)
    if (request.what.isEmpty() && request.app.isEmpty()) return FetchReply("") { PhoneHands.media(context, MediaAction.Play) }
    val app = if (request.app.isEmpty()) null else
        (exactMatches(request.app, apps) { it.label }.ifEmpty { bestMatches(request.app, apps) { it.label } }).firstOrNull()
    if (request.app.isNotEmpty() && app == null) return FetchReply("I couldn't find an app called ${request.app}.")
    if (request.what.isEmpty() && app != null) return appReply(context, listOf(app))
    return FetchReply("") { PhoneHands.playMusic(context, request.what, app?.packageName, app?.label) }
}

/** Today's weather from the Fetcher helper's report, with a way to search the web instead. Null if it doesn't know. */
private fun replyWeather(context: Context, query: String): FetchReply? {
    val answer = FetchedNews.weatherAnswer(context) ?: return null
    return FetchReply(
        say = answer,
        options = listOf(FetchOption("Search the web for \"$query\"", null, null) { webSearch(context, query) }),
    )
}

/** Opens a news link in the browser. Only web links, nothing else. */
private fun openLink(context: Context, link: String): Boolean =
    (link.startsWith("https://") || link.startsWith("http://")) &&
        startActivitySafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(link)))

private fun replyNews(context: Context): FetchReply {
    val searchNews = FetchOption("Search the web for news", null, null) { webSearch(context, "news") }
    if (!FetchedNews.installed(context)) {
        return FetchReply(
            "I don't use the internet, so I can't get the news myself. The Critter Fetcher helper can bring me " +
                "headlines; see Controls.",
            options = listOf(searchNews),
        )
    }
    val headlines = freshHeadlines(FetchedNews.read(context), System.currentTimeMillis())
    if (headlines.isEmpty()) {
        return FetchReply(
            "I don't have any fresh headlines right now. Open the Fetcher helper to choose news feeds or fetch now.",
            options = listOf(searchNews),
        )
    }
    return FetchReply(
        say = newsSay(headlines),
        options = headlines.take(8).map { item -> FetchOption(item.title, item.source, null) { openLink(context, item.link) } },
    )
}

/** In privacy mode the critter doesn't look at contacts or photos, even when asked. */
private fun privacyReply(what: String) =
    FetchReply("Privacy mode is on, so I'm not looking at your $what. You can turn it off in Controls.")

private fun replyCall(context: Context, who: String, cleaned: String, apps: List<AppTarget>): FetchReply {
    if (looksLikePhoneNumber(who)) return callReply(context, who, who)
    if (CritterPrefs(context).privacyActive()) return privacyReply("contacts")
    if (!hasContactsPermission(context)) return needContactsReply

    val people = findPhones(context, who)
    if (people.isEmpty()) {
        // Maybe it wasn't a call at all: "Call of Duty" is an app.
        return replyOpen(context, cleaned, false, apps, appsOnly = true)
            ?: dontKnow(context, cleaned, "I couldn't find \"$who\" in your contacts.")
    }
    if (people.size == 1) {
        val person = people.first()
        return callReply(context, person.name, person.number)
    }
    return FetchReply(
        say = "Which one should I call?",
        options = people.take(MaxChoices).map { person ->
            FetchOption(person.name, "${person.kind}  ${person.number}", null, then = { callReply(context, person.name, person.number) })
        },
    )
}

private fun replyMessage(context: Context, rest: String, cleaned: String, apps: List<AppTarget>): FetchReply {
    if (looksLikePhoneNumber(rest)) return textReply(context, rest, rest, "")
    if (CritterPrefs(context).privacyActive()) return privacyReply("contacts")
    if (!hasContactsPermission(context)) return needContactsReply

    for ((name, body) in messageSplits(rest)) {
        val people = findPhones(context, name)
        if (people.isEmpty()) continue
        if (people.size == 1) {
            val person = people.first()
            return textReply(context, person.name, person.number, body)
        }
        return FetchReply(
            say = "Which one should I text?",
            options = people.take(MaxChoices).map { person ->
                FetchOption(person.name, "${person.kind}  ${person.number}", null, then = { textReply(context, person.name, person.number, body) })
            },
        )
    }
    return replyOpen(context, cleaned, false, apps, appsOnly = true)
        ?: dontKnow(context, cleaned, "I couldn't find that person in your contacts.")
}

/** A text where the brain has already split the name from the message. */
private fun replyMessageTo(context: Context, who: String, body: String, cleaned: String): FetchReply {
    if (looksLikePhoneNumber(who)) return textReply(context, who, who, body)
    if (CritterPrefs(context).privacyActive()) return privacyReply("contacts")
    if (!hasContactsPermission(context)) return needContactsReply

    val people = findPhones(context, who)
    if (people.isEmpty()) return dontKnow(context, cleaned, "I couldn't find \"$who\" in your contacts.")
    if (people.size == 1) {
        val person = people.first()
        return textReply(context, person.name, person.number, body)
    }
    return FetchReply(
        say = "Which one should I text?",
        options = people.take(MaxChoices).map { person ->
            FetchOption(person.name, "${person.kind}  ${person.number}", null, then = { textReply(context, person.name, person.number, body) })
        },
    )
}

private fun appReply(context: Context, found: List<AppTarget>): FetchReply {
    if (found.size == 1) {
        val app = found.first()
        return FetchReply("Opening ${app.label}.", runNow = { launchApp(context, app) }, deed = "Opened ${app.label}")
    }
    return FetchReply(
        say = "I found a few. Which one?",
        options = found.take(MaxChoices).map { app ->
            FetchOption(app.label, null, app.key, "Opened ${app.label}") { launchApp(context, app) }
        },
    )
}

private fun settingReply(context: Context, target: SettingTarget, say: String = "Here's ${target.label}.") =
    FetchReply(say, runNow = { openSetting(context, target) }, deed = if (target == SettingTarget.General) "Opened Settings" else "Opened ${target.label} settings")

/** An app, a settings page or a person, in that order. Null when nothing fits. [appsOnly] skips the last two. */
private fun replyOpen(
    context: Context,
    name: String,
    settingsHint: Boolean,
    apps: List<AppTarget>,
    appsOnly: Boolean = false,
): FetchReply? {
    if (settingsHint) {
        val target = matchSetting(name)
        return if (target != null) {
            settingReply(context, target)
        } else {
            settingReply(context, SettingTarget.General, "I don't know that setting yet, so here's Settings.")
        }
    }

    val exact = exactMatches(name, apps) { it.label }
    if (exact.isNotEmpty()) return appReply(context, exact)

    if (!appsOnly) matchSetting(name, exactOnly = true)?.let { return settingReply(context, it) }

    var found = bestMatches(name, apps) { it.label }
    if (found.isEmpty()) {
        found = appAliases(name).flatMap { alias -> bestMatches(alias, apps) { it.label } }.distinct()
    }
    if (found.isNotEmpty()) return appReply(context, found)
    if (appsOnly) return null

    matchSetting(name)?.let { return settingReply(context, it) }

    if (hasContactsPermission(context) && !CritterPrefs(context).privacyActive()) {
        val people = findPhones(context, name).take(3)
        if (people.isNotEmpty()) {
            return FetchReply(
                say = "I found ${if (people.size == 1) people.first().name else "some people"}. Call or text?",
                options = people.flatMap { person ->
                    listOf(
                        FetchOption("Call ${person.name}", "${person.kind}  ${person.number}", null, then = { callReply(context, person.name, person.number) }),
                        FetchOption("Text ${person.name}", "${person.kind}  ${person.number}", null, "Opened a text to ${person.name}") {
                            writeMessage(context, person.number, "")
                        },
                    )
                },
            )
        }
    }
    return null
}

// ---- Ears (0.28) ----

private fun isLocked(context: Context): Boolean =
    context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: true

/** Questions and requests about messages from people, answered from the pile (Ears.kt has the rules). */
private fun replyEar(context: Context, ask: EarAsk, cleaned: String, apps: List<AppTarget>): FetchReply {
    val now = System.currentTimeMillis()
    val recent = EarState.recent
    // Taking someone off the list works whatever else is going on.
    if (ask is EarAsk.Unwatch) {
        val who = whoIsMeant(ask.who, recent, now) ?: return FetchReply("Who should I stop listening out for?")
        val had = removeWatch(MemoryVault.load(context).watches, who).second
        return FetchReply(unwatchAck(who, had), watchChange = { removeWatch(it, who).first })
    }
    if (CritterPrefs(context).privacyActive()) return privacyReply("messages")
    if (ask is EarAsk.CallBack) {
        val who = whoIsMeant(ask.who, recent, now) ?: return FetchReply("Who should I call?")
        EarState.heard(who, now)
        return resolveRequest(context, FetchRequest.Call(who), cleaned, apps)
    }
    if (!isNotificationAccessOn(context)) {
        return FetchReply("To hear about your messages, I need notification access. You can switch it on in Controls, under Notifications.")
    }
    val pile = NotificationShelf.pile.value
    val locked = isLocked(context)
    return when (ask) {
        is EarAsk.WhatSaid -> {
            val (say, item) = answerWhatSaid(pile, ask.who, recent, now, locked)
            if (item == null) {
                FetchReply(say)
            } else {
                EarState.heard(item.sender, now)
                val name = item.sender ?: item.appLabel
                FetchReply(say, options = listOf(FetchOption("Open it", item.appLabel, null, "Opened a message from $name") { NotificationShelf.open(context, item.key) }))
            }
        }
        is EarAsk.AnyFrom -> {
            val clock = java.text.SimpleDateFormat("h:mm a", Locale.getDefault())
            val (say, who) = answerAnyFrom(pile, ask.who, recent, now, locked) { clock.format(java.util.Date(it)) }
            EarState.heard(who, now)
            FetchReply(say)
        }
        is EarAsk.Reply -> replyToPerson(context, ask.who, ask.words, pile, recent, now, cleaned, apps)
        is EarAsk.ReplyTo -> {
            val split = splitReply(ask.rest, pile)
            if (split != null) replyToPerson(context, split.first, split.second, pile, recent, now, cleaned, apps)
            else resolveRequest(context, FetchRequest.Message(ask.rest), cleaned, apps) // no message of theirs here: a text
        }
        is EarAsk.Watch -> {
            val who = whoIsMeant(ask.who, recent, now) ?: return FetchReply("Who should I listen out for?")
            FetchReply(watchAck(who, ask.always), watchChange = { addWatch(it, who, ask.always, System.currentTimeMillis()) })
        }
        is EarAsk.Unwatch, is EarAsk.CallBack -> FetchReply(ASK_WHAT) // handled above
    }
}

/**
 * Answers someone's message through its own reply box, after saying the words back with a moment to
 * cancel. With no message of theirs to answer, it's a text instead, by the usual rules.
 */
private fun replyToPerson(
    context: Context,
    asked: String?,
    words: String,
    pile: List<BroughtItem>,
    recent: Recent?,
    now: Long,
    cleaned: String,
    apps: List<AppTarget>,
): FetchReply {
    val pronoun = asked != null && isPronoun(asked)
    val who = whoIsMeant(asked, recent, now)
    if (pronoun && who == null) return FetchReply("Who should I reply to?")
    val item = messagesFrom(pile, who).firstOrNull { NotificationShelf.canReplyTo(it.key) }
    if (item == null) {
        if (who == null) return FetchReply("I don't have a message to reply to right now.")
        EarState.heard(who, now)
        return resolveRequest(context, FetchRequest.MessageTo(who, words), cleaned, apps)
    }
    val name = item.sender ?: who ?: item.appLabel
    EarState.heard(name, now)
    val open = FetchOption("Open the message from $name", item.appLabel, null, "Opened a message from $name") {
        NotificationShelf.open(context, item.key)
    }
    if (gateReply(item, words) == Gate.LeaveToOwner) {
        return FetchReply(if (item.smell != null) SMELLY_REPLY_CAUTION else SECRET_CAUTION, options = listOf(open))
    }
    return FetchReply(
        readBackReply(name, item.appLabel, isTextingApp(item.packageName), words),
        sayFirst = SayFirst("Send now", "Okay, not sent.") {
            if (NotificationShelf.reply(context, item.key, words)) {
                Did("Sent.", "Replied to $name")
            } else {
                NotificationShelf.open(context, item.key)
                Did("It wouldn't send that way, so here's the message to answer yourself.")
            }
        },
    )
}

// ---- Teaching (0.30) ----

private const val PRIVACY_NO_LESSONS = "Privacy mode is on, so I'm not learning anything new. You can turn it off in Controls."

/** Teaching, forgetting what was taught, and talking less or more. Null when it isn't teaching after all. */
private fun replyTeach(context: Context, ask: TeachAsk, memory: MemoryContents): FetchReply? {
    val prefs = CritterPrefs(context)
    val now = System.currentTimeMillis()
    when (ask) {
        is TeachAsk.Talk -> {
            val from = TalkLevel.byId(prefs.talkLevel)
            val to = talkStep(from, ask.more)
            if (to != null) prefs.talkLevel = to.id
            return FetchReply(talkAnswer(from, to, ask.more))
        }
        TeachAsk.ListTaught -> return FetchReply(listTaughtAnswer(memory.shortcuts, memory.aliases))
        is TeachAsk.Unteach -> {
            val (shortcut, alias) = findTaught(ask.what, memory.shortcuts, memory.aliases)
            return when {
                shortcut != null -> FetchReply(forgotShortcutLine(shortcut), taughtChange = { m -> m.copy(shortcuts = m.shortcuts.filter { it != shortcut }) })
                alias != null -> FetchReply(forgotAliasLine(alias), taughtChange = { m -> m.copy(aliases = m.aliases.filter { it != alias }) })
                else -> null // "forget my locker" is about its memory of you
            }
        }
        is TeachAsk.Name -> {
            if (!goodAlias(ask.name, ask.means)) return null
            if (prefs.privacyActive()) return FetchReply(PRIVACY_NO_LESSONS)
            return FetchReply(aliasAck(ask.name, ask.means), taughtChange = { m -> m.copy(aliases = addAlias(m.aliases, ask.name, ask.means, now)) })
        }
        is TeachAsk.WhenISay -> {
            if (prefs.privacyActive()) return FetchReply(PRIVACY_NO_LESSONS)
            return when (val taught = workOutTeach(ask.said)) {
                is Taught.NewShortcut -> FetchReply(
                    shortcutAck(taught.trigger, taught.steps),
                    taughtChange = { m -> m.copy(shortcuts = addShortcut(m.shortcuts, taught.trigger, taught.steps, now)) },
                )
                is Taught.NewAlias -> FetchReply(
                    aliasAck(taught.name, taught.means),
                    taughtChange = { m -> m.copy(aliases = addAlias(m.aliases, taught.name, taught.means, now)) },
                )
                Taught.NotAllowed -> FetchReply(SHORTCUT_NOT_ALLOWED)
                Taught.NotUnderstood -> FetchReply(SHORTCUT_NOT_UNDERSTOOD)
            }
        }
    }
}

/**
 * Runs a shortcut: each step is worked out now, by its own rules. If one would need the owner (a tap,
 * a permission, a choice), the shortcut stops before doing anything and says which step.
 */
private fun runShortcut(context: Context, shortcut: Shortcut, apps: List<AppTarget>, voice: Personality): FetchReply {
    // Do Not Disturb and the ringer need their permission first, or Android's screen for it would
    // come up halfway through the shortcut.
    shortcut.steps.firstOrNull { step ->
        val request = parseFetch(step)
        (request is FetchRequest.DoNotDisturb || request == FetchRequest.Ringer(RingerMode.Silent)) && !PhoneHands.mayQuiet(context)
    }?.let { step ->
        return FetchReply(
            "Your \u201C${shortcut.trigger}\u201D shortcut needs permission to change Do Not Disturb for \u201C$step\u201D, so I didn't start it. " +
                "Ask for that on its own once to give it, then try the shortcut again.",
        )
    }
    val replies = shortcut.steps.map { step -> step to resolvePlain(context, step, apps, voice, inShortcut = true) }
    val stuck = replies.firstOrNull { (_, r) ->
        r.sayFirst != null || r.runNow != null || r.needsPermission != null || r.options.isNotEmpty() || r.openGuard || r.photos.isNotEmpty()
    }
    if (stuck != null) {
        return FetchReply(
            "Your \u201C${shortcut.trigger}\u201D shortcut needs you for \u201C${stuck.first}\u201D this time, so I didn't start it. " +
                "Ask for that on its own once, then try the shortcut again.",
        )
    }
    return FetchReply("") {
        val says = ArrayList<String>()
        for ((_, reply) in replies) {
            val hand = reply.doNow
            if (hand != null) {
                val did = hand()
                DeedLog.record(context, did.deed)
                if (did.say.isNotBlank()) says += did.say
            } else if (reply.say.isNotBlank()) {
                says += reply.say
            }
        }
        Did(says.joinToString(" ").ifBlank { "Done." })
    }
}

// ---- Character (0.31) ----

/** "Be more playful", "be yourself again", "describe yourself". */
private fun replyCharacter(context: Context, ask: CharacterAsk): FetchReply {
    val store = PersonalityStore(context)
    return when (ask) {
        is CharacterAsk.Nudge -> {
            val before = store.style
            if (store.nudge(ask.dial, ask.up)) FetchReply(nudgeAnswer(ask.dial, ask.up, before, store.style))
            else FetchReply(atLimitAnswer(ask.dial, ask.up))
        }
        CharacterAsk.Reset -> {
            store.reset()
            FetchReply("Okay. Back to ${store.picked.label}, the way you picked me.")
        }
        CharacterAsk.Describe -> FetchReply(describeCharacter(store.character))
    }
}
