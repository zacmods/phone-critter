package com.critter.prototype

import java.util.Locale

// The brain's side of fetch. No Android code, so it can be tested on any computer.
//
// How the brain works: the model is handed a short list of "tools", the things the critter
// knows how to do, each with a description. It reads the request and answers with one tool
// call, like set_timer(minutes=9). This file describes those tools, decides when the brain
// should get a turn, and turns the model's answer back into an ordinary FetchRequest.
// The model never acts by itself: everything it says goes through the same steps as the rules.

/** One tool the model may call. [json] is the description the engine shows the model. */
data class BrainTool(val name: String, val json: String)

private class Param(val name: String, val type: String, val description: String, val choices: List<String> = emptyList())

private fun quote(text: String): String {
    val out = StringBuilder("\"")
    for (c in text) {
        when (c) {
            '"' -> out.append("\\\"")
            '\\' -> out.append("\\\\")
            '\n' -> out.append("\\n")
            else -> out.append(c)
        }
    }
    return out.append('"').toString()
}

/**
 * Writes one tool's JSON. The original list always writes every description and "required";
 * the short list ([compact]) leaves out empty ones, because every word costs the brain reading time.
 */
private fun tool(
    name: String,
    description: String,
    params: List<Param> = emptyList(),
    required: List<String> = emptyList(),
    compact: Boolean = false,
): BrainTool {
    val properties = params.joinToString(",") { p ->
        val choices = if (p.choices.isEmpty()) "" else ",\"enum\":[" + p.choices.joinToString(",") { quote(it) } + "]"
        val about = if (compact && p.description.isEmpty()) "" else ",\"description\":" + quote(p.description)
        quote(p.name) + ":{\"type\":" + quote(p.type) + about + choices + "}"
    }
    val needs = if (compact && required.isEmpty()) "" else ",\"required\":[" + required.joinToString(",") { quote(it) } + "]"
    val json = "{\"name\":" + quote(name) + ",\"description\":" + quote(description) +
        ",\"parameters\":{\"type\":\"object\",\"properties\":{" + properties + "}" + needs + "}}"
    return BrainTool(name, json)
}

/** The settings pages, by the names the model is allowed to use. */
val settingsPageNames: List<String> = SettingTarget.entries.map { it.keywords.first() }

/**
 * Which wording of the actions a brain file was trained on. A brain does best with the exact
 * wording it learned, so the critter shows each brain its own.
 */
enum class BrainWording(val id: String, val label: String) {
    Original("original", "the original action list (0.6.4)"),
    Short("short", "the short action list (0.8)"),
    V3("v3", "the action list with music, flashlight, ringer and Do Not Disturb (0.23)"),
    ;

    companion object {
        fun byId(id: String?): BrainWording = entries.firstOrNull { it.id == id } ?: Original
    }
}

/**
 * Works out the wording from the brain file's name. From 0.8 the training kit names its files
 * critter-brain-v2.litertlm; older ones are critter-brain.litertlm. A copy the phone renamed,
 * like "critter-brain-v2 (1).litertlm", still counts. From 0.23, critter-brain-v3.litertlm.
 */
fun wordingForFileName(fileName: String?): BrainWording {
    val name = fileName?.lowercase(Locale.US) ?: return BrainWording.Original
    return when {
        Regex("""-v3\b""").containsMatchIn(name) -> BrainWording.V3
        Regex("""-v2\b""").containsMatchIn(name) -> BrainWording.Short
        else -> BrainWording.Original
    }
}

/** The short name on each action-list button in Controls → Brain. */
fun wordingButton(w: BrainWording): String = when (w) {
    BrainWording.V3 -> "v3"
    BrainWording.Short -> "v2"
    BrainWording.Original -> "v1"
}

/**
 * The action list a file's name says it learned, or null when the name doesn't say. Unlike
 * [wordingForFileName], a name with no version in it (a phone can rename files) is null, not v1:
 * only critter-brain.litertlm itself, or a renamed copy like "critter-brain (1).litertlm", counts as v1.
 */
fun taggedWording(fileName: String?): BrainWording? {
    val name = fileName?.lowercase(Locale.US)?.trim() ?: return null
    return when {
        Regex("""-v3\b""").containsMatchIn(name) -> BrainWording.V3
        Regex("""-v2\b""").containsMatchIn(name) -> BrainWording.Short
        Regex("""^critter-brain( ?\(\d+\))?\.litertlm$""").matches(name) -> BrainWording.Original
        else -> null
    }
}

/**
 * A warning for Controls → Brain when the list the brain is shown doesn't match its file's name,
 * or null when they match or the name doesn't say. Added in 0.25 after a v2 file shown the v3 list
 * looked like v3 doing badly.
 */
fun wordingWarning(fileName: String?, setTo: BrainWording): String? {
    val named = taggedWording(fileName) ?: return null
    if (named == setTo) return null
    val base = fileName!!.trim().removeSuffix(".litertlm").removeSuffix(".LITERTLM")
    return "This file is named $base but is set to ${wordingButton(setTo)}. Is the right file in? " +
        "If it is, tap ${wordingButton(named)}."
}

/**
 * The short action list, from 0.8. The brain is trained on these actions, so it doesn't need long
 * descriptions; shorter ones mean less to read before every answer (about 500 tokens instead of 710).
 */
val brainTools: List<BrainTool> = listOf(
    tool("open_app", "Opens an app.", listOf(Param("name", "string", "")), listOf("name"), compact = true),
    tool("call_contact", "Calls a person.", listOf(Param("name", "string", "Name or number.")), listOf("name"), compact = true),
    tool(
        "text_contact", "Texts a person.",
        listOf(Param("name", "string", "Name or number."), Param("message", "string", "")),
        listOf("name"), compact = true,
    ),
    tool(
        "set_timer", "Starts a timer.",
        listOf(Param("hours", "integer", ""), Param("minutes", "integer", ""), Param("seconds", "integer", "")),
        compact = true,
    ),
    tool(
        "set_alarm", "Sets an alarm.",
        listOf(Param("hour", "integer", "0 to 23."), Param("minute", "integer", "")),
        listOf("hour"), compact = true,
    ),
    tool(
        "open_settings", "Opens a settings page.",
        listOf(Param("page", "string", "One of: " + settingsPageNames.joinToString(", ") + ".")),
        listOf("page"), compact = true,
    ),
    tool("web_search", "Searches the web.", listOf(Param("query", "string", "")), listOf("query"), compact = true),
    tool(
        "find_photos", "Shows photos from a time.",
        listOf(Param("when", "string", "Like yesterday, Saturday or July.")),
        listOf("when"), compact = true,
    ),
    tool("check_apps", "Checks apps for spying or tracking.", compact = true),
)

/**
 * The action list from 0.23 (brain v3): the short list, plus the hands from 0.21 that the rules
 * already handle, so the brain can reach them from indirect requests ("it's too dark in here").
 * The settings page no longer lists the page names: the brain copied words from that list ("my
 * flight is about to take off" opened "about phone"), and it learns the names from training.
 */
val brainToolsV3: List<BrainTool> = brainTools.map { t ->
    if (t.name != "open_settings") t
    else tool("open_settings", "Opens a settings page.", listOf(Param("page", "string", "")), listOf("page"), compact = true)
} + listOf(
    tool("play_music", "Plays music.", listOf(Param("what", "string", ""), Param("app", "string", "")), compact = true),
    tool(
        "media_control", "Controls what's playing.",
        listOf(Param("action", "string", "play, pause, next or previous.")), listOf("action"), compact = true,
    ),
    tool("flashlight", "Turns the flashlight on or off.", listOf(Param("on", "boolean", "")), listOf("on"), compact = true),
    tool("ringer", "Sets the ringer.", listOf(Param("mode", "string", "ring, vibrate or silent.")), listOf("mode"), compact = true),
    tool("do_not_disturb", "Turns Do Not Disturb on or off.", listOf(Param("on", "boolean", "")), listOf("on"), compact = true),
)

/** The original action list (0.6 to 0.7), kept word for word for brain files trained on it. */
val brainToolsOriginal: List<BrainTool> = listOf(
    tool(
        "open_app", "Opens an app on the phone.",
        listOf(Param("name", "string", "The app's name, like camera or Spotify.")), listOf("name"),
    ),
    tool(
        "call_contact", "Phones a person.",
        listOf(Param("name", "string", "The person's name or phone number.")), listOf("name"),
    ),
    tool(
        "text_contact", "Writes a text message to a person.",
        listOf(
            Param("name", "string", "The person's name or phone number."),
            Param("message", "string", "What the message says. Empty if not given."),
        ),
        listOf("name"),
    ),
    tool(
        "set_timer", "Starts a countdown timer.",
        listOf(
            Param("hours", "integer", "Hours. 0 if not given."),
            Param("minutes", "integer", "Minutes. 0 if not given."),
            Param("seconds", "integer", "Seconds. 0 if not given."),
        ),
    ),
    tool(
        "set_alarm", "Sets an alarm to go off at a time of day.",
        listOf(
            Param("hour", "integer", "Hour of the day, 0 to 23."),
            Param("minute", "integer", "Minute, 0 to 59."),
        ),
        listOf("hour"),
    ),
    tool(
        "open_settings", "Opens a page in the phone's settings.",
        listOf(Param("page", "string", "Which settings page.", settingsPageNames)), listOf("page"),
    ),
    tool(
        "web_search", "Searches the web.",
        listOf(Param("query", "string", "What to search for.")), listOf("query"),
    ),
    tool(
        "find_photos", "Shows photos taken at a certain time.",
        listOf(Param("when", "string", "When they were taken, like yesterday, last week, Saturday, July or 2024.")),
        listOf("when"),
    ),
    tool("check_apps", "Checks the phone's apps for risky access, like spying or tracking."),
)

/** The action list a brain trained on [wording] should be shown. */
fun brainToolsFor(wording: BrainWording): List<BrainTool> = when (wording) {
    BrainWording.V3 -> brainToolsV3
    BrainWording.Short -> brainTools
    BrainWording.Original -> brainToolsOriginal
}

/**
 * The instruction that goes before every request: FunctionGemma's standard wording.
 * The critter's own brain is trained with exactly this line and the tools above, so any change
 * here (or to a tool's wording) must be matched in brain-training/ and the brain retrained.
 * No date: none of the actions needs one. Dates like "Saturday" are worked out by the critter.
 */
const val BRAIN_INSTRUCTION = "You are a model that can do function calling with the following functions"

/**
 * Should the brain get a turn? Only when the rules were guessing, the request is more than
 * one word, and it isn't simply the exact name of an app or a settings page.
 */
fun needsBrain(parsed: ParsedFetch, cleaned: String, apps: List<AppTarget>): Boolean {
    if (parsed.sure) return false
    if (cleaned.trim().split(' ').count { it.isNotEmpty() } < 2) return false
    val open = parsed.request as? FetchRequest.Open ?: return false
    if (open.settingsHint) return false
    if (exactMatches(open.name, apps) { it.label }.isNotEmpty()) return false
    if (matchSetting(open.name, exactOnly = true) != null) return false
    return true
}

private fun argText(args: Map<String, Any?>, key: String): String? {
    val value = args[key] ?: return null
    val text = when (value) {
        is Number -> if (value.toDouble() == Math.floor(value.toDouble())) value.toLong().toString() else value.toString()
        else -> value.toString()
    }.trim()
    return text.ifEmpty { null }
}

private fun argInt(args: Map<String, Any?>, key: String): Int? {
    val value = args[key] ?: return null
    if (value is Number) {
        val d = value.toDouble()
        return if (d == Math.floor(d) && Math.abs(d) < 1_000_000) d.toInt() else null
    }
    return value.toString().trim().toIntOrNull()
}

/** A yes or no, however the model wrote it: true, "true", "on", 1. Null when it isn't one. */
private fun argBool(args: Map<String, Any?>, key: String): Boolean? = when (val value = args[key]) {
    null -> null
    is Boolean -> value
    is Number -> value.toDouble() != 0.0
    else -> when (value.toString().trim().lowercase(Locale.US)) {
        "true", "on", "yes", "1" -> true
        "false", "off", "no", "0" -> false
        else -> null
    }
}

/** Turns the model's tool call into a request. Null when the call doesn't make sense. */
fun requestFromToolCall(name: String, args: Map<String, Any?>): FetchRequest? = when (name) {
    "open_app" -> argText(args, "name")?.let { openRequest(it, hint = false) }

    "call_contact" -> argText(args, "name")?.let { cleanWho(it) }?.ifEmpty { null }?.let { FetchRequest.Call(it) }

    "text_contact" -> argText(args, "name")?.let { cleanWho(it) }?.ifEmpty { null }
        ?.let { FetchRequest.MessageTo(it, argText(args, "message") ?: "") }

    "set_timer" -> {
        var total = (argInt(args, "hours") ?: 0) * 3600 + (argInt(args, "minutes") ?: 0) * 60 + (argInt(args, "seconds") ?: 0)
        // Small models sometimes write "9 minutes" as text instead of a number.
        if (total == 0) {
            total = args.values.filterIsInstance<String>().firstNotNullOfOrNull { parseDuration(it) } ?: 0
        }
        if (total in 1..86_400) FetchRequest.Timer(total) else null
    }

    "set_alarm" -> {
        val hour = argInt(args, "hour")
        val minute = argInt(args, "minute") ?: 0
        if (hour != null && hour in 0..23 && minute in 0..59) {
            FetchRequest.Alarm(hour, minute)
        } else {
            // Or as text, like "7:30 pm".
            argText(args, "hour")?.let { parseClockTime(it) }?.let { FetchRequest.Alarm(it.first, it.second) }
        }
    }

    "open_settings" -> argText(args, "page")?.let { FetchRequest.Open(it, settingsHint = true) }

    "web_search" -> argText(args, "query")?.let { FetchRequest.WebSearch(it) }

    "find_photos" -> {
        val whenText = argText(args, "when") ?: "recent"
        when {
            isPhotoDate(whenText) -> FetchRequest.Photos(whenText)
            whenText.startsWith("of ", ignoreCase = true) -> FetchRequest.PhotosOf(whenText.substring(3).trim())
            else -> FetchRequest.PhotosOf(whenText)
        }
    }

    "check_apps" -> FetchRequest.CheckUp

    // From 0.23 (brain v3). What these do is still decided by the app's own rules (Hands.kt).
    "play_music" -> FetchRequest.PlayMusic(argText(args, "what") ?: "", argText(args, "app") ?: "")

    "media_control" -> when (argText(args, "action")?.lowercase(Locale.US)) {
        "play", "resume", "unpause", "continue" -> FetchRequest.Media(MediaAction.Play)
        "pause", "stop" -> FetchRequest.Media(MediaAction.Pause)
        "next", "skip" -> FetchRequest.Media(MediaAction.Next)
        "previous", "back", "last" -> FetchRequest.Media(MediaAction.Previous)
        else -> null
    }

    "flashlight" -> argBool(args, "on")?.let { FetchRequest.Flashlight(it) }

    "ringer" -> when (argText(args, "mode")?.lowercase(Locale.US)) {
        "ring", "normal", "on", "loud", "sound" -> FetchRequest.Ringer(RingerMode.Ring)
        "vibrate", "vibration", "buzz" -> FetchRequest.Ringer(RingerMode.Vibrate)
        "silent", "silence", "mute", "off", "quiet" -> FetchRequest.Ringer(RingerMode.Silent)
        else -> null
    }

    "do_not_disturb" -> argBool(args, "on")?.let { FetchRequest.DoNotDisturb(it) }

    else -> null
}

/** The model's answer written out, like set_timer(minutes=9). Shown in the brain's test box. */
fun describeToolCall(name: String, args: Map<String, Any?>): String =
    name + "(" + args.entries.joinToString(", ") { (key, value) ->
        key + "=" + when (value) {
            is String -> quote(value)
            is Number -> argText(args, key) ?: value.toString()
            else -> value.toString()
        }
    } + ")"

/** A plain description of what the critter would do. */
fun describeRequest(request: FetchRequest): String = when (request) {
    is FetchRequest.Call -> "Call \"${request.who}\""
    is FetchRequest.Message -> "Text \"${request.rest}\""
    is FetchRequest.MessageTo ->
        if (request.body.isEmpty()) "Text \"${request.who}\"" else "Text \"${request.who}\": \"${request.body}\""
    is FetchRequest.Timer -> "Timer for ${formatDuration(request.seconds)}"
    is FetchRequest.Alarm -> "Alarm at ${formatClock(request.hour, request.minute)}"
    is FetchRequest.WebSearch -> "Search the web for \"${request.query}\""
    is FetchRequest.Photos -> "Photos from \"${request.whenText}\""
    is FetchRequest.PhotosOf -> "Photos of \"${request.what}\" (can't do this yet)"
    is FetchRequest.Open ->
        if (request.settingsHint) "Settings: ${matchSetting(request.name)?.label ?: "Settings"}" else "Open \"${request.name}\""
    FetchRequest.CheckUp -> "App check-up"
    FetchRequest.Weather -> "Today's weather"
    FetchRequest.News -> "The news"
    is FetchRequest.Media -> "What's playing: ${request.action.name.lowercase()}"
    is FetchRequest.PlayMusic -> "Play \"${request.what.ifEmpty { "music" }}\"" + if (request.app.isEmpty()) "" else " in \"${request.app}\""
    is FetchRequest.Flashlight -> "Flashlight ${if (request.on) "on" else "off"}"
    is FetchRequest.Ringer -> "Ringer: ${request.mode.name.lowercase()}"
    is FetchRequest.DoNotDisturb -> "Do Not Disturb ${if (request.on) "on" else "off"}"
    FetchRequest.WhatDidYouDo -> "What it did today"
    FetchRequest.WhatCanYouDo -> "What it can do"
    is FetchRequest.Never -> "Something it never does (${request.kind.name.lowercase()})"
    FetchRequest.Empty -> "Nothing"
}

/** One practice request and what a right answer looks like. */
data class BrainExample(val ask: String, val wanted: FetchRequest)

/** Requests the rules can't handle, for measuring the brain. Same list every time, so results compare. */
val brainExamples: List<BrainExample> = listOf(
    BrainExample("Wake me up at half past six in the morning", FetchRequest.Alarm(6, 30)),
    BrainExample("I need to boil eggs for nine minutes", FetchRequest.Timer(540)),
    BrainExample("Let Sarah know I'm running late", FetchRequest.MessageTo("Sarah", "I'm running late")),
    BrainExample("I'd like to talk to Dad", FetchRequest.Call("Dad")),
    BrainExample("The screen is way too bright", FetchRequest.Open("display", settingsHint = true)),
    BrainExample("How much battery do I have left", FetchRequest.Open("battery", settingsHint = true)),
    BrainExample("What's the weather like this weekend", FetchRequest.WebSearch("weather this weekend")),
    BrainExample("What did I snap on Saturday", FetchRequest.Photos("Saturday")),
    BrainExample("Is anything on my phone spying on me", FetchRequest.CheckUp),
    BrainExample("Play some music on Spotify", FetchRequest.Open("Spotify", settingsHint = false)),
)

/**
 * Five more for a v3 brain, one for each of its new actions. Never trained on: the training kit
 * keeps them out, like the ten above.
 */
val brainExamplesV3Extra: List<BrainExample> = listOf(
    BrainExample("I dropped my earring under the bed and can't see it", FetchRequest.Flashlight(true)),
    BrainExample("Ugh, I can't stand this song", FetchRequest.Media(MediaAction.Next)),
    BrainExample("I'm heading into a meeting", FetchRequest.Ringer(RingerMode.Silent)),
    BrainExample("I really need to concentrate for a while", FetchRequest.DoNotDisturb(true)),
    BrainExample("I'm in the mood for some Taylor Swift", FetchRequest.PlayMusic("Taylor Swift", "")),
)

/** The practice requests for a brain trained on [wording]: the ten, plus five for a v3 brain's new actions. */
fun practiceFor(wording: BrainWording): List<BrainExample> =
    if (wording == BrainWording.V3) brainExamples + brainExamplesV3Extra else brainExamples

/**
 * Is [got] a right answer for [wanted]? Close enough counts: names ignore case and punctuation,
 * a text only has to go to the right person, and a search only has to mention the main word.
 */
fun brainGotItRight(got: FetchRequest?, wanted: FetchRequest): Boolean {
    if (got == null) return false
    return when (wanted) {
        is FetchRequest.Call -> got is FetchRequest.Call && normalizeName(got.who) == normalizeName(wanted.who)
        is FetchRequest.MessageTo -> got is FetchRequest.MessageTo && normalizeName(got.who) == normalizeName(wanted.who)
        is FetchRequest.WebSearch -> got is FetchRequest.WebSearch &&
            normalizeName(got.query).contains(normalizeName(wanted.query).split(' ').first())
        is FetchRequest.Photos -> got is FetchRequest.Photos && normalizeName(got.whenText) == normalizeName(wanted.whenText)
        is FetchRequest.PlayMusic -> got is FetchRequest.PlayMusic && normalizeName(got.app) == normalizeName(wanted.app) &&
            normalizeName(got.what).contains(normalizeName(wanted.what))
        is FetchRequest.Open -> got is FetchRequest.Open && got.settingsHint == wanted.settingsHint &&
            if (wanted.settingsHint) matchSetting(got.name) == matchSetting(wanted.name)
            else normalizeName(got.name) == normalizeName(wanted.name)
        else -> got == wanted
    }
}

/**
 * A plain verdict on the prompt the engine built: did the brain's actions make it in?
 * FunctionGemma is shown each action between these markers.
 */
fun promptVerdict(rendered: String): String {
    val shown = Regex("<start_function_declaration>").findAll(rendered).count()
    val named = brainTools.count { rendered.contains("declaration:" + it.name) || rendered.contains("\"" + it.name + "\"") }
    return when {
        shown == 0 && named == 0 ->
            "The brain can't see its actions: none of the ${brainTools.size} are in what it's shown."
        named < brainTools.size ->
            "The brain can see $named of its ${brainTools.size} actions."
        else -> "The brain can see all ${brainTools.size} of its actions."
    }
}

/**
 * How the brain gets through its instructions and action list before each request.
 * Copy: it read them once when it woke, and each request starts from a copy of that (fastest).
 * Spare: no copying, so it reads them again into a spare right after each answer, ready for the next.
 * Fresh: every request reads everything from scratch, like 0.6 to 0.7.
 */
enum class ReadAhead(val label: String) {
    Copy("read once when it woke, each request starts from a copy"),
    Spare("re-read into a spare after each answer"),
    Fresh("read from scratch for every request"),
}

/** What the brain has done since the critter started, for measuring it on a real phone. Memory in MB. */
data class BrainStats(
    val wakes: Int = 0,
    val lastWakeMillis: Long = 0,
    val requests: Int = 0,
    val thinkMillis: Long = 0,
    val slowestMillis: Long = 0,
    val freeBeforeMb: Long = 0,
    val freeAfterMb: Long = 0,
    val phoneMemoryMb: Long = 0,
    val setting: String = "",
    val preReadMillis: Long = 0,
    val prefaceTokens: Int = 0,
    val readAhead: ReadAhead? = null,
)

/** The brain stats as a few plain lines. */
fun describeStats(stats: BrainStats): String {
    if (stats.wakes == 0) return "No brain activity yet since the critter started."
    val lines = ArrayList<String>()
    lines += "Since the critter started: woke ${stats.wakes} " + (if (stats.wakes == 1) "time" else "times") +
        String.format(Locale.US, ", the last one took %.1f s", stats.lastWakeMillis / 1000.0) +
        (if (stats.setting.isEmpty()) "." else " (${stats.setting}).")
    if (stats.readAhead != null) {
        val size = if (stats.prefaceTokens > 0) "${stats.prefaceTokens} tokens, " else ""
        lines += "Instructions and actions: " + size + stats.readAhead.label +
            (if (stats.preReadMillis > 0) String.format(Locale.US, " (reading took %.1f s).", stats.preReadMillis / 1000.0) else ".")
    }
    if (stats.requests > 0) {
        lines += "Answered ${stats.requests} " + (if (stats.requests == 1) "request" else "requests") +
            String.format(
                Locale.US, ", %.1f s each on average, slowest %.1f s.",
                stats.thinkMillis / 1000.0 / stats.requests, stats.slowestMillis / 1000.0,
            )
    }
    val used = (stats.freeBeforeMb - stats.freeAfterMb).coerceAtLeast(0)
    lines += "Last wake-up: free memory went from ${stats.freeBeforeMb} MB to ${stats.freeAfterMb} MB " +
        "(about $used MB for the brain), on a phone with ${stats.phoneMemoryMb} MB."
    return lines.joinToString("\n")
}

/** The score line after the practice requests, like "7 of 10 right, 0.9 s each on average." */
fun examplesSummary(right: Int, tried: Int, totalMillis: Long): String {
    if (tried == 0) return "No practice requests ran."
    val average = String.format(Locale.US, "%.1f", totalMillis / 1000.0 / tried)
    return "$right of $tried right, $average s each on average."
}

/**
 * One way of running the brain: on the processor with some of its cores, or on the graphics chip.
 * The Galaxy A15 has 2 fast cores and 6 slow ones, so more isn't always better.
 * The list order is also the tie-break order: fewer cores first, the graphics chip last.
 */
enum class BrainSetting(val id: String, val label: String, val threads: Int, val gpu: Boolean) {
    Cpu2("cpu2", "processor, 2 cores", 2, false),
    Cpu4("cpu4", "processor, 4 cores", 4, false),
    Cpu6("cpu6", "processor, 6 cores", 6, false),
    Gpu("gpu", "graphics chip", 0, true),
    ;

    companion object {
        /** The engine's own default, used until a speed test picks something better. */
        val standard = Cpu4

        fun byId(id: String?): BrainSetting = entries.firstOrNull { it.id == id } ?: standard
    }
}

/** How one setting did in the speed test. Times in milliseconds. [problem] says why it couldn't run. */
data class SpeedResult(
    val setting: BrainSetting,
    val problem: String? = null,
    val wakeMillis: Long = 0,
    val preReadMillis: Long = 0,
    val fromScratchMillis: Long = 0,
    val right: Int = 0,
    val tried: Int = 0,
    val answerMillis: Long = 0,
    val readAhead: ReadAhead? = null,
) {
    val averageMillis: Long get() = if (tried == 0) Long.MAX_VALUE else answerMillis / tried
}

/**
 * The best setting from a speed test, or null if none worked. Most right answers wins;
 * among those, the fastest. Within a tenth of a second counts as a tie, and ties go to the
 * setting earlier in the list, because fewer cores are easier on the battery.
 */
fun pickFastest(results: List<SpeedResult>): BrainSetting? {
    val worked = results.filter { it.problem == null && it.tried > 0 }
    if (worked.isEmpty()) return null
    val most = worked.maxOf { it.right }
    val best = worked.filter { it.right == most }
    val fastest = best.minOf { it.averageMillis }
    return best.filter { it.averageMillis <= fastest + 100 }.minBy { it.setting.ordinal }.setting
}

private fun secs(millis: Long): String = String.format(Locale.US, "%.1f s", millis / 1000.0)

/**
 * After the app stopped while the brain was working: should the brain switch itself off to be safe? (0.27.4)
 * Only if the brain may be why: a crash, the app no longer responding, or running out of memory while the
 * critter was on screen (the brain is the biggest thing it loads). Android stopping it in the background, an
 * update or the owner closing it are not the brain's doing. [crash] is null when the phone keeps no record
 * (Android 10): then it switches off, as before.
 */
fun brainSwitchesOff(crash: Boolean?, lowMemory: Boolean, onScreen: Boolean): Boolean =
    crash == null || crash || (lowMemory && onScreen)

/**
 * A speed test problem in a line (0.27.3). The brain's own errors can run to a screenful of parser output:
 * on the A15 the graphics chip's answers come back garbled, and the whole dump was shown.
 */
fun shortProblem(problem: String): String {
    val p = problem.trim()
    if ("parse tool call" in p || "Failed to parse" in p || "start_function_call" in p) {
        return "Its answers came out garbled, so they couldn't be read as actions."
    }
    val first = p.lineSequence().firstOrNull { it.isNotBlank() }?.trim() ?: return "No reason given."
    return if (first.length <= 140) first else first.take(137).trimEnd() + "..."
}

/** One line per setting, then the verdict. */
fun describeSpeedResults(results: List<SpeedResult>, winner: BrainSetting?): String {
    val lines = results.map { r ->
        val name = r.setting.label.replaceFirstChar { it.uppercase() }
        if (r.problem != null) {
            "$name: didn't work. ${shortProblem(r.problem)}"
        } else {
            "$name: ${r.right} of ${r.tried} right, ${secs(r.averageMillis)} each" +
                (if (r.fromScratchMillis > 0) " (${secs(r.fromScratchMillis)} reading from scratch)" else "") +
                ". Woke in ${secs(r.wakeMillis)}" +
                (if (r.preReadMillis > 0) ", read its actions in ${secs(r.preReadMillis)}" else "") + "." +
                (if (r.readAhead != null && r.readAhead != ReadAhead.Copy) " Couldn't copy, so it ${r.readAhead.label}." else "")
        }
    }
    val verdict = if (winner == null) {
        "None of them worked, so nothing changed."
    } else {
        // The pick isn't always the quickest: a tie within a tenth of a second goes to fewer cores.
        val picked = results.firstOrNull { it.setting == winner }
        val quicker = picked != null && results.any {
            it.problem == null && it.tried > 0 && it.right == picked.right && it.averageMillis < picked.averageMillis
        }
        if (quicker) {
            "Picked: ${winner.label}. It's within a tenth of a second of the quickest, and fewer cores are easier on " +
                "the battery. The critter will use it from now on."
        } else {
            "Fastest: ${winner.label}. The critter will use it from now on."
        }
    }
    return (lines + "" + verdict).joinToString("\n")
}

/** The name of a brain file while it's still being copied in. Deliberately unlike the brain file's own name. */
const val BRAIN_COPY_NAME = "incoming.part"

/**
 * Is [fileName] one of the engine's speed-up files for the brain called [brainName]?
 * Those start with the brain's name. The brain file itself and a copy in progress are not.
 */
fun isBrainCache(fileName: String, brainName: String): Boolean =
    fileName != brainName && fileName != BRAIN_COPY_NAME && fileName.startsWith(brainName)

/** A brain file starts with these 8 letters. Anything else isn't one. */
fun looksLikeBrainFile(firstBytes: ByteArray): Boolean =
    firstBytes.size >= 8 && String(firstBytes, 0, 8, Charsets.US_ASCII) == "LITERTLM"

/**
 * Is there room to wake the brain? It needs about one and a half times its file size,
 * plus a margin so the rest of the phone stays comfortable. Android says when memory is low.
 */
fun enoughMemoryFor(modelBytes: Long, availableBytes: Long, phoneSaysLow: Boolean): Boolean =
    !phoneSaysLow && availableBytes >= modelBytes * 3 / 2 + 300L * 1024 * 1024
