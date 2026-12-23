package com.critter.prototype

// Works out what the user is asking the critter to fetch.
// This is plain pattern matching, and it goes first because it's instant and free.
// When the rules aren't sure, the brain (BrainTools.kt) gets a turn. Both produce a
// FetchRequest, and everything after that stays the same.
// This file has no Android code in it, so it can be tested on any computer.

/** One app the critter can open. */
data class AppTarget(val label: String, val packageName: String, val activityName: String) {
    val key: String get() = "$packageName/$activityName"
}

sealed interface FetchRequest {
    data class Call(val who: String) : FetchRequest

    /** [rest] is the person's name, possibly followed by the message to send. */
    data class Message(val rest: String) : FetchRequest

    /** A text where the name and the message are already separate. The brain gives these. */
    data class MessageTo(val who: String, val body: String) : FetchRequest

    data class Timer(val seconds: Int) : FetchRequest

    /** [hour] is 0 to 23. */
    data class Alarm(val hour: Int, val minute: Int) : FetchRequest

    data class WebSearch(val query: String) : FetchRequest

    /** Photos by date. [whenText] is a phrase photoRange() understands, like "last week". */
    data class Photos(val whenText: String) : FetchRequest

    /** Photos by what's in them ("photos of my dog"). Not possible until the critter has eyes. */
    data class PhotosOf(val what: String) : FetchRequest

    /** An app, a settings page or a person. [settingsHint] means they said "settings" or "turn on". */
    data class Open(val name: String, val settingsHint: Boolean) : FetchRequest

    /** "Check my apps": open the guard dog and run the app check-up. */
    data object CheckUp : FetchRequest

    /** Today's weather, from the Fetcher helper if it's installed. */
    data object Weather : FetchRequest

    /** The latest headlines, from the Fetcher helper. */
    data object News : FetchRequest

    // ---- From 0.21: things it finishes on its own ----

    /** What's already playing: play (resume), pause, next, previous. */
    data class Media(val action: MediaAction) : FetchRequest

    /** "Play jazz on Spotify". [what] is empty for "play some music"; [app] is empty when none was named. */
    data class PlayMusic(val what: String, val app: String) : FetchRequest

    data class Flashlight(val on: Boolean) : FetchRequest

    data class Ringer(val mode: RingerMode) : FetchRequest

    data class DoNotDisturb(val on: Boolean) : FetchRequest

    /** "What did you do today?": the list of what it did (Hands.kt). */
    data object WhatDidYouDo : FetchRequest

    /** "What can you do?" */
    data object WhatCanYouDo : FetchRequest

    /** Something it never does: deleting, spending. */
    data class Never(val kind: NeverKind) : FetchRequest

    data object Empty : FetchRequest
}

enum class MediaAction { Play, Pause, Next, Previous }

enum class RingerMode { Ring, Vibrate, Silent }

/** Settings pages the critter knows how to open. [action] is Android's name for the page. */
enum class SettingTarget(val label: String, val action: String, val keywords: List<String>) {
    Wifi("Wi-Fi", "android.settings.WIFI_SETTINGS", listOf("wifi", "wi fi", "wireless", "internet", "network")),
    Bluetooth("Bluetooth", "android.settings.BLUETOOTH_SETTINGS", listOf("bluetooth")),
    Battery("Battery", "android.intent.action.POWER_USAGE_SUMMARY", listOf("battery", "power")),
    Display("Display", "android.settings.DISPLAY_SETTINGS", listOf("display", "brightness", "screen", "dark mode", "font")),
    Sound("Sound", "android.settings.SOUND_SETTINGS", listOf("sound", "sounds", "volume", "ringtone", "vibration", "vibrate")),
    Location("Location", "android.settings.LOCATION_SOURCE_SETTINGS", listOf("location", "gps")),
    Airplane("Airplane mode", "android.settings.AIRPLANE_MODE_SETTINGS", listOf("airplane mode", "airplane", "flight mode")),
    DateTime("Date and time", "android.settings.DATE_SETTINGS", listOf("date and time", "date", "time", "time zone")),
    Storage("Storage", "android.settings.INTERNAL_STORAGE_SETTINGS", listOf("storage", "space")),
    Security("Security", "android.settings.SECURITY_SETTINGS", listOf("security", "lock screen", "fingerprint", "password")),
    Privacy("Privacy", "android.settings.PRIVACY_SETTINGS", listOf("privacy", "permissions")),
    Accessibility("Accessibility", "android.settings.ACCESSIBILITY_SETTINGS", listOf("accessibility")),
    DataUsage("Data usage", "android.settings.DATA_USAGE_SETTINGS", listOf("data usage", "mobile data", "data")),
    Language("Language", "android.settings.LOCALE_SETTINGS", listOf("language", "languages")),
    Nfc("NFC", "android.settings.NFC_SETTINGS", listOf("nfc")),
    Developer("Developer options", "android.settings.APPLICATION_DEVELOPMENT_SETTINGS", listOf("developer options", "developer")),
    About("About phone", "android.settings.DEVICE_INFO_SETTINGS", listOf("about phone", "about", "software information")),
    General("Settings", "android.settings.SETTINGS", listOf("settings")),
}

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private val leadingFiller = rx(
    """^(?:hey|hi|ok|okay|please|can you|could you|would you|will you|i would like to|i'd like to|i want to|i need to|i want|i need)[, ]+"""
)
private val trailingFiller = rx("""(?:,? please| for me| right now| now)$""")

private val timerA = rx("""^(?:set|start|make|create|put on)? ?(?:a |an |the )?timer(?: for| of)? (.+)$""")
private val timerB = rx("""^(?:set|start|make|create)? ?(?:a |an )?(.+?)[ -]timer$""")
private val alarmA = rx("""^(?:set|make|create|add)? ?(?:a |an |the |my )?alarm(?: for| at)? (.+)$""")
private val alarmB = rx("""^wake me(?: up)?(?: at| by)? (.+)$""")
private val callA = rx("""^(?:call|dial|phone|ring)(?: up)? (.+)$""")
private val callB = rx("""^(?:get|put) (.+?) on the (?:phone|line)$""")
private val callC = rx("""^(?:make|place) a (?:phone )?call to (.+)$""")
private val callD = rx("""^give (.+?) a (?:call|ring)$""")
private val messageA = rx("""^(?:send )?(?:a |an )?(?:text|message|sms|msg)(?: message)? (?:to )?(.+)$""")
private val messageB = rx("""^send (.+?) (?:a |an )(?:text|message|sms)(?: message)?(?: (?:saying|that says) (.+))?$""")
private val webA = rx(
    """^(?:search(?: the web| the internet| online| google)? for|search|google|look up|web search(?: for)?) (.+)$"""
)
private val toggleA = rx("""^(?:turn on|turn off|switch on|switch off|enable|disable|toggle|change|adjust) (.+)$""")
private val toggleB = rx("""^(?:turn|switch) (.+) (?:on|off)$""")
private val openA = rx("""^(?:open up|open|launch|start|run|go to|take me to|switch to) (.+)$""")

/**
 * Softer verbs: "get me online" isn't an app called Online (a v3 miss). The rules still guess an app,
 * but aren't sure, so the brain gets a turn unless the rest is exactly an app's name (from 0.23).
 */
private val openSoft = rx(
    """^(?:go get|go fetch|go find|show me|show|bring me|bring up|pull up|get me|get|fetch me|fetch|find me|find) (.+)$"""
)
private val settingsWord = rx("""\bsettings?\b""")
private val weatherA = rx(
    """^(?:(?:what'?s|what is|how'?s|how is) (?:the )?weather(?: like)?(?: (?:today|now|right now|outside|out there))?""" +
        """|weather(?: today)?|(?:is it|will it|is it going to) (?:rain|snow)(?: today)?|do i need (?:an umbrella|a jacket|a coat)(?: today)?)$"""
)
private val newsA = rx(
    """^(?:(?:what'?s|what is|show me|give me|read me|tell me|get me|any|check|catch me up on) )?(?:the )?(?:latest |today'?s )?(?:news|headlines)(?: today)?$"""
)

private val checkUpA = rx(
    """^(?:check|scan|inspect|sniff|audit|look over|go over)(?: out| on)? (?:my |the )?(?:apps|phone|permissions|app permissions)$"""
)
private val checkUpB = rx("""^(?:guard|guard dog|security|security check|check ?up|check-up|is my phone safe)$""")

// ---- From 0.21 ----
private const val LIGHT = """(?:flash ?light|torch|light)"""
private val lightOn = rx(
    """^(?:(?:turn|switch|put) on (?:the |my )?$LIGHT|(?:turn|switch|put) (?:the |my )?$LIGHT on|(?:flash ?light|torch)(?: on)?|""" +
        """(?:a |some |more )?light|shine (?:a|the) light)$"""
)
private val lightOff = rx(
    """^(?:(?:turn|switch|shut) off (?:the |my )?$LIGHT|(?:turn|switch|shut) (?:the |my )?$LIGHT off|(?:flash ?light|torch|light) off|kill the lights?)$"""
)
private const val PLAYING = """(?:music|song|track|audio|podcast|video|playback|radio)"""
private val mediaPause = rx(
    """^(?:pause|pause it|pause that|pause this|(?:pause|stop) (?:the |my |this |that )?$PLAYING|stop playing|stop the playing)$"""
)
private val mediaPlay = rx(
    """^(?:resume|unpause|continue|keep playing|play|play it|(?:resume|unpause|continue|keep playing) (?:it|(?:the |my )?$PLAYING))$"""
)
private val mediaNext = rx(
    """^(?:(?:play |go to |skip to )?(?:the )?next(?: (?:song|track|one|episode))?|skip(?: (?:it|this|that|(?:this |that |the )?(?:song|track|one|episode)))?)$"""
)
private val mediaPrevious = rx(
    """^(?:(?:play |go to )?(?:the )?(?:previous|last)(?: (?:song|track|one|episode))|previous|go back(?: (?:a|one))? (?:song|track)|(?:the )?(?:song|track) before)$"""
)
private val anyMusic = rx("""^(?:it|something|anything|some music|music|the music|my music|some tunes|tunes|a song|some songs)$""")
private val playA = rx("""^(?:play|listen to|put on) (.+?)(?: (?:on|in|with|using|from) (.+))?$""")
private val playB = rx("""^put (?:some |the |my )?(?:music|tunes|songs?) on$""")
// "Turn the phone off" means the power, so "phone" only counts with silence, mute and unmute.
private const val RINGER = """(?:ringer|ringtone|ringing|sound)"""
private const val RINGER_OR_PHONE = """(?:phone|ringer|ringtone|ringing|sound)"""
private val ringerSilent = rx(
    """^(?:(?:silence|mute)(?: (?:the |my )?$RINGER_OR_PHONE)?|(?:turn|switch) off (?:the |my )?$RINGER|(?:turn|switch) (?:the |my )?$RINGER off|""" +
        """silent(?: mode)?|go silent|(?:put|set) (?:it|the phone|my phone) (?:on|to) silent|$RINGER off)$"""
)
private val ringerVibrate = rx("""^(?:vibrate(?: mode)?(?: only)?|(?:put|set) (?:it|the phone|my phone) (?:on|to) vibrate|go to vibrate)$""")
private val ringerRing = rx(
    """^(?:unmute(?: (?:the |my )?$RINGER_OR_PHONE)?|(?:turn|switch) on (?:the |my )?$RINGER|(?:turn|switch) (?:the |my )?$RINGER (?:back )?on|""" +
        """$RINGER on|take (?:it|the phone|my phone) off (?:silent|vibrate)|ring mode|turn (?:the |my )?(?:volume|ringer volume) (?:back )?(?:on|up))$"""
)
private const val DND = """(?:do not disturb|don'?t disturb|dnd)(?: mode)?"""
private val dndOn = rx("""^(?:(?:turn on|switch on|put on|enable|start|set|go to|go on) )?$DND(?: on)?$|^(?:turn|switch|put) $DND on$""")
private val dndOff = rx("""^(?:turn off|switch off|disable|stop|end|cancel) $DND$|^(?:turn|switch) $DND off$|^$DND off$""")
private val didToday = rx(
    """^(?:what (?:did|have) you (?:do|done|just do|been doing|been up to)|show me what you(?:'ve| have)? (?:did|done)|what you did)""" +
        """(?: for me)?(?: today| so far| lately| recently| so far today)?$"""
)
private val canDo = rx("""^(?:what can you do|what do you do|what are you able to do|what else can you do|help|what can i ask(?: you)?)(?: for me)?$""")
private const val DELETABLE =
    """(?:photos?|pictures?|pics|videos?|messages?|texts?|contacts?|emails?|files?|apps?|data|everything|phone|call log|call history|history)"""
private val neverDelete = rx(
    """^(?:(?:delete|erase|wipe|remove|trash|get rid of) (?:all |all of |every one of )?(?:my |the |this )?(?:\w+ )?$DELETABLE\b.*|""" +
        """(?:factory )?reset (?:my |the |this )?phone|factory reset|uninstall .+)$"""
)
private val neverSpend = rx("""^(?:buy|purchase|order|pay|send money|transfer money|donate|subscribe to|venmo) .+$""")

private const val PHOTO_VERBS =
    """(?:show me|show|find me|find|get me|get|fetch me|fetch|bring me|bring up|pull up|open|see|view|look at)"""
private const val PHOTO_NOUN = """(?:photos?|pictures?|pics?|images?|snapshots?)"""
private val photoA = rx("""^(?:$PHOTO_VERBS )?(?:all my |my |the |some |all )?$PHOTO_NOUN(?: that i took| i took| taken)? (.+)$""")
private val photoB = rx("""^(?:$PHOTO_VERBS )?(?:my |the )?(.+?) $PHOTO_NOUN$""")

/** Tidies up what was typed or heard: extra spaces, "hey", "please", final punctuation. */
fun cleanRequest(input: String): String {
    var s = input.trim().replace(Regex("""\s+"""), " ").replace(Regex("""[.!?]+$"""), "").trim()
    while (true) {
        val shorter = s.replace(leadingFiller, "").replace(trailingFiller, "").trim()
        if (shorter == s) break
        s = shorter
    }
    return s
}

internal fun cleanWho(who: String): String =
    who.trim().replace(rx("""^(?:my|the) """), "").replace(rx(""" up$"""), "").trim()

private fun cleanName(name: String): String =
    name.trim()
        .replace(rx("""^(?:the|my|a|an) """), "")
        .replace(rx(""" (?:app|application)$"""), "")
        .trim()

internal fun openRequest(rawName: String, hint: Boolean): FetchRequest {
    val saidSettings = settingsWord.containsMatchIn(rawName)
    val name = cleanName(cleanName(rawName).replace(settingsWord, " ").replace(Regex("""\s+"""), " "))
    return FetchRequest.Open(name.ifEmpty { "settings" }, hint || saidSettings)
}

/**
 * What the rules made of a request. [sure] is false when no pattern matched and the
 * whole sentence is only a guess at an app or setting name. That's when the brain gets a turn.
 */
data class ParsedFetch(val request: FetchRequest, val sure: Boolean)

fun parseFetch(input: String): FetchRequest = parseFetchDetailed(input).request

fun parseFetchDetailed(input: String): ParsedFetch {
    val s = cleanRequest(input)
    if (s.isEmpty()) return ParsedFetch(FetchRequest.Empty, sure = true)
    val matched = matchRules(s)
    if (matched != null) return ParsedFetch(matched, sure = true)
    openSoft.find(s)?.let { return ParsedFetch(openRequest(it.groupValues[1], hint = false), sure = false) }
    return ParsedFetch(openRequest(s, hint = false), sure = false)
}

/** The patterns, in order. Null when none of them fit. */
private fun matchRules(s: String): FetchRequest? {
    (timerA.find(s) ?: timerB.find(s))?.let { m ->
        parseDuration(m.groupValues[1])?.let { return FetchRequest.Timer(it) }
    }
    (alarmA.find(s) ?: alarmB.find(s))?.let { m ->
        parseClockTime(m.groupValues[1])?.let { return FetchRequest.Alarm(it.first, it.second) }
    }

    // From 0.21. These come before "turn on ..." and "open ...", which would take them for settings pages.
    // "Turn the ringer on on the phone": where it is goes without saying.
    val here = s.replace(rx(""" (?:on|for|of) (?:the|my|this) phone$"""), "")
    if (ringerRing.matches(here)) return FetchRequest.Ringer(RingerMode.Ring)
    if (ringerVibrate.matches(here)) return FetchRequest.Ringer(RingerMode.Vibrate)
    if (ringerSilent.matches(here)) return FetchRequest.Ringer(RingerMode.Silent)
    if (lightOff.matches(here)) return FetchRequest.Flashlight(false)
    if (lightOn.matches(here)) return FetchRequest.Flashlight(true)
    if (dndOff.matches(here)) return FetchRequest.DoNotDisturb(false)
    if (dndOn.matches(here)) return FetchRequest.DoNotDisturb(true)
    if (didToday.matches(s)) return FetchRequest.WhatDidYouDo
    if (canDo.matches(s)) return FetchRequest.WhatCanYouDo
    if (neverDelete.matches(s)) return FetchRequest.Never(NeverKind.Delete)
    if (neverSpend.matches(s)) return FetchRequest.Never(NeverKind.Spend)
    if (lightOff.matches(s)) return FetchRequest.Flashlight(false)
    if (lightOn.matches(s)) return FetchRequest.Flashlight(true)
    if (dndOff.matches(s)) return FetchRequest.DoNotDisturb(false)
    if (dndOn.matches(s)) return FetchRequest.DoNotDisturb(true)
    if (ringerRing.matches(s)) return FetchRequest.Ringer(RingerMode.Ring)
    if (ringerVibrate.matches(s)) return FetchRequest.Ringer(RingerMode.Vibrate)
    if (ringerSilent.matches(s)) return FetchRequest.Ringer(RingerMode.Silent)
    if (mediaPause.matches(s)) return FetchRequest.Media(MediaAction.Pause)
    if (mediaNext.matches(s)) return FetchRequest.Media(MediaAction.Next)
    if (mediaPrevious.matches(s)) return FetchRequest.Media(MediaAction.Previous)
    if (mediaPlay.matches(s)) return FetchRequest.Media(MediaAction.Play)
    if (playB.matches(s)) return FetchRequest.PlayMusic("", "")
    playA.find(s)?.let { m ->
        val what = m.groupValues[1].trim()
        val app = m.groupValues.getOrElse(2) { "" }.trim().replace(rx("""^(?:the|my) """), "").replace(rx(""" app$"""), "")
        return FetchRequest.PlayMusic(if (anyMusic.matches(what)) "" else what, app)
    }

    if (checkUpA.matches(s) || checkUpB.matches(s)) return FetchRequest.CheckUp
    if (weatherA.matches(s)) return FetchRequest.Weather
    if (newsA.matches(s)) return FetchRequest.News

    photoA.find(s)?.let { m ->
        val rest = m.groupValues[1].trim()
        if (rest.startsWith("of ", ignoreCase = true)) return FetchRequest.PhotosOf(rest.substring(3).trim())
        if (isPhotoDate(rest)) return FetchRequest.Photos(rest)
    }
    photoB.find(s)?.let { m ->
        val rest = m.groupValues[1].trim()
        if (isPhotoDate(rest)) return FetchRequest.Photos(rest)
    }

    val aboutSettings = settingsWord.containsMatchIn(s)
    if (!aboutSettings) {
        (callA.find(s) ?: callB.find(s) ?: callC.find(s) ?: callD.find(s))?.let { m ->
            val who = cleanWho(m.groupValues[1])
            if (who.isNotEmpty()) return FetchRequest.Call(who)
        }
        messageB.find(s)?.let { m ->
            val rest = (cleanWho(m.groupValues[1]) + " " + m.groupValues[2]).trim()
            if (rest.isNotEmpty()) return FetchRequest.Message(rest)
        }
        messageA.find(s)?.let { m ->
            val rest = cleanWho(m.groupValues[1])
            if (rest.isNotEmpty()) return FetchRequest.Message(rest)
        }
    }

    webA.find(s)?.let { return FetchRequest.WebSearch(it.groupValues[1].trim()) }
    (toggleA.find(s) ?: toggleB.find(s))?.let { return openRequest(it.groupValues[1], hint = true) }
    openA.find(s)?.let { return openRequest(it.groupValues[1], hint = false) }
    return null
}

private val numberWords = mapOf(
    "a" to 1.0, "an" to 1.0, "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0,
    "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "eleven" to 11.0,
    "twelve" to 12.0, "fifteen" to 15.0, "twenty" to 20.0, "thirty" to 30.0, "forty five" to 45.0,
    "sixty" to 60.0, "ninety" to 90.0, "half a" to 0.5, "half an" to 0.5,
)

private val durationPart = Regex(
    """\b(\d+(?:\.\d+)?|""" + numberWords.keys.sortedByDescending { it.length }.joinToString("|") + """) ?""" +
        """(hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\b"""
)

/** "5 minutes", "1h 30m", "an hour and a half", "90 seconds", or a bare "10" (minutes). Returns seconds. */
fun parseDuration(text: String): Int? {
    val s = text.lowercase().replace('-', ' ').replace(Regex("""\s+"""), " ").trim()
    var total = 0.0
    var lastUnit = 0
    var found = false
    for (m in durationPart.findAll(s)) {
        val amount = m.groupValues[1].toDoubleOrNull() ?: numberWords[m.groupValues[1]] ?: return null
        val unit = when (m.groupValues[2].first()) {
            'h' -> 3600
            'm' -> 60
            else -> 1
        }
        total += amount * unit
        lastUnit = unit
        found = true
    }
    if (found && s.contains("and a half")) total += lastUnit / 2.0
    if (!found) {
        val bare = s.toDoubleOrNull() ?: return null
        total = bare * 60
    }
    val seconds = Math.round(total).toInt()
    return if (seconds in 1..86_400) seconds else null
}

private val clockTime = Regex("""^(\d{1,2})(?:[:. ]?(\d{2}))? ?(am|pm)?\b(.*)$""")

/** "7", "7:30", "730 pm", "7.30 a.m.", "noon", "8 at night". Returns hour (0 to 23) and minute. */
fun parseClockTime(text: String): Pair<Int, Int>? {
    val s = text.lowercase()
        .replace(Regex("""\b([ap])\.? ?m\.?(?![a-z])"""), "$1m")
        .replace("o'clock", "").replace("oclock", "")
        .replace(Regex("""\s+"""), " ").trim()
    if (s.startsWith("noon") || s.startsWith("midday")) return 12 to 0
    if (s.startsWith("midnight")) return 0 to 0

    val m = clockTime.find(s) ?: return null
    var hour = m.groupValues[1].toInt()
    val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
    val rest = m.groupValues[4]
    val half = when {
        m.groupValues[3].isNotEmpty() -> m.groupValues[3]
        rest.contains("morning") -> "am"
        rest.contains("afternoon") || rest.contains("evening") || rest.contains("night") -> "pm"
        else -> ""
    }
    when (half) {
        "am" -> {
            if (hour !in 1..12) return null
            if (hour == 12) hour = 0
        }
        "pm" -> {
            if (hour in 1..11) hour += 12 else if (hour != 12) return null
        }
    }
    return if (hour in 0..23 && minute in 0..59) hour to minute else null
}

fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = seconds % 3600 / 60
    val s = seconds % 60
    val parts = ArrayList<String>()
    if (h > 0) parts += if (h == 1) "1 hour" else "$h hours"
    if (m > 0) parts += if (m == 1) "1 minute" else "$m minutes"
    if (s > 0) parts += if (s == 1) "1 second" else "$s seconds"
    return parts.joinToString(" ")
}

fun formatClock(hour: Int, minute: Int): String {
    val h12 = if (hour % 12 == 0) 12 else hour % 12
    val half = if (hour < 12) "AM" else "PM"
    return "$h12:${minute.toString().padStart(2, '0')} $half"
}

/** Lowercase letters and digits only, single spaces. "Wi-Fi" becomes "wi fi"; "Mom ❤" becomes "mom". */
fun normalizeName(name: String): String =
    name.lowercase().map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("").replace(Regex("""\s+"""), " ").trim()

fun <T> exactMatches(query: String, items: List<T>, nameOf: (T) -> String): List<T> {
    val q = normalizeName(query)
    if (q.isEmpty()) return emptyList()
    return items.filter { normalizeName(nameOf(it)) == q }
}

/**
 * The closest matches by name. An exact match beats "starts with", which beats
 * "a word starts with", which beats "contains", which beats "has all the words".
 */
fun <T> bestMatches(query: String, items: List<T>, nameOf: (T) -> String): List<T> {
    val q = normalizeName(query)
    if (q.isEmpty()) return emptyList()
    val named = items.map { it to normalizeName(nameOf(it)) }
    val words = q.split(' ')
    val tiers = listOf<(String) -> Boolean>(
        { it == q },
        { it.startsWith(q) },
        { name -> name.split(' ').any { it.startsWith(q) } },
        { it.contains(q) },
        { name -> name.split(' ').let { parts -> words.all { w -> parts.any { it.startsWith(w) } } } },
    )
    for (tier in tiers) {
        val hits = named.filter { tier(it.second) }
        if (hits.isNotEmpty()) return hits.map { it.first }
    }
    return emptyList()
}

/** Finds a settings page by keyword. With [exactOnly], "wifi" matches but "my wifi thing" doesn't. */
fun matchSetting(name: String, exactOnly: Boolean = false): SettingTarget? {
    val n = normalizeName(name)
    if (n.isEmpty()) return null
    SettingTarget.entries.firstOrNull { n in it.keywords }?.let { return it }
    if (exactOnly) return null
    var best: SettingTarget? = null
    var bestLength = 0
    for (target in SettingTarget.entries) {
        for (keyword in target.keywords) {
            if (keyword != "settings" && keyword.length > bestLength && " $n ".contains(" $keyword ")) {
                best = target
                bestLength = keyword.length
            }
        }
    }
    return best
}

private val appAliasGroups = listOf(
    listOf("photos", "pictures", "pics", "gallery"),
    listOf("browser", "web browser", "chrome", "internet"),
    listOf("texts", "messages", "sms"),
    listOf("dialer", "phone"),
    listOf("email", "mail", "gmail"),
    listOf("alarms", "clock"),
    listOf("navigation", "directions", "maps"),
    listOf("music", "spotify", "youtube music"),
)

/** Other names to try when no app is called [name]: "photos" also tries "gallery". */
fun appAliases(name: String): List<String> {
    val n = normalizeName(name)
    return appAliasGroups.filter { n in it }.flatten().filter { it != n }
}

fun looksLikePhoneNumber(text: String): Boolean =
    text.count { it.isDigit() } >= 3 && Regex("""^[+\d][\d\s().#*-]*$""").matches(text.trim())

private val bodyLead = rx("""^(?:saying|that says|to say|and say|that)\s+|^[:,]\s*""")

/**
 * "Sarah Connor I'm running late" could be split several ways. Returns each
 * (name, message) guess, longest name first, so the first one that is a real contact wins.
 */
fun messageSplits(rest: String): List<Pair<String, String>> {
    val words = rest.trim().split(' ').filter { it.isNotEmpty() }
    val out = ArrayList<Pair<String, String>>()
    for (n in minOf(words.size, 4) downTo 1) {
        val name = words.take(n).joinToString(" ").trimEnd(',', ':')
        val body = words.drop(n).joinToString(" ").replace(bodyLead, "").trim()
        if (name.isNotEmpty()) out += name to body
    }
    return out
}
