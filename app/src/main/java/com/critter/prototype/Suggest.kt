package com.critter.prototype

import java.util.Locale

// Suggestions under the ask box while the owner types (from 0.25).
// Plain rules, no brain, so they come with every letter. No Android code in here: the logic tests cover it.
//
// Where they come from, best first:
// - things the owner asked before (kept in the encrypted memory, see PastAsk; never in privacy mode)
// - the phone's apps ("sp" → Open Spotify) and contacts ("d" → Call Dad, Text Dad …)
// - common requests the rules understand ("set" → Set a timer for …)

/** One thing the owner asked before. [words] is how they said it; [count] how often; [lastAt] when last. */
data class PastAsk(val words: String, val count: Int, val lastAt: Long)

/** The most past requests it keeps. Past this, the least recently used go. */
const val PAST_ASKS_LIMIT = 100
const val PAST_ASK_LENGTH_LIMIT = 80

enum class SuggestKind { Past, App, Contact, Common }

/**
 * One suggestion. [text] is what's shown. Tapping a [complete] one asks it straight away; tapping an
 * unfinished one ("Set a timer for …") puts [fill] in the box and waits for the rest.
 * [iconKey] is an app's AppTarget.key, so its icon can be shown.
 */
data class Suggestion(
    val text: String,
    val fill: String,
    val complete: Boolean,
    val kind: SuggestKind,
    val iconKey: String? = null,
)

/** The most suggestions shown at once. */
const val SUGGESTIONS_SHOWN = 5

/**
 * Common requests the rules understand, in a sensible order. One ending in "…" is unfinished.
 * Every finished one is checked by the logic tests to be understood by the rules (FetchParser.kt).
 */
val commonRequests: List<String> = listOf(
    "Set a timer for …",
    "Set an alarm for …",
    "Call …",
    "Text …",
    "Turn on the flashlight",
    "Turn off the flashlight",
    "Pause",
    "Play music",
    "Skip this song",
    "Previous song",
    "Turn on Do Not Disturb",
    "Turn off Do Not Disturb",
    "Put the phone on vibrate",
    "Silence the ringer",
    "Turn the ringer on",
    "What's the weather",
    "What's the news",
    "Any messages?",
    "What did they say?",
    "Let me know when …",
    "What did you do today?",
    "What can you do?",
    "Check my apps",
    "Photos from last week",
    "Photos from yesterday",
    "Open …",
    "Search the web for …",
    "Remember that …",
)

fun suggestionFor(common: String): Suggestion {
    val unfinished = common.endsWith("…")
    val fill = if (unfinished) common.removeSuffix("…").trimEnd() + " " else common
    return Suggestion(common, fill, complete = !unfinished, kind = SuggestKind.Common)
}

/** Lower case, single spaces, no space at the start. A space at the end is kept: "call " means the word is done. */
private fun norm(text: String): String = text.lowercase(Locale.getDefault()).replace(Regex("""\s+"""), " ").trimStart()

/** True when a word in [name] starts with [typed] ("sp" fits "Spotify" and "Google Sp..."). */
private fun wordStarts(name: String, typed: String): Boolean {
    val n = norm(name)
    if (typed.isBlank()) return false
    return n.startsWith(typed) || n.contains(" $typed")
}

private fun capitalized(text: String): String = text.replaceFirstChar { it.titlecase(Locale.getDefault()) }

private val openVerb = Regex("""^(?:open|launch|start|go to) (.*)$""")
private val callVerb = Regex("""^(?:call|ring|phone|dial) (.*)$""")
private val textVerb = Regex("""^(?:text|message|msg|sms) (.*)$""")
private val timerNumber = Regex("""^(?:set (?:a |an )?)?timer (?:for )?(\d+)$""")
private val alarmNumber = Regex("""^(?:set (?:a |an )?)?alarm (?:for |at )?(\d{1,2}(?::\d{2})?)$""")

/**
 * The suggestions for what's typed so far, best first, at most [SUGGESTIONS_SHOWN].
 * With nothing typed, the owner's most used requests (if any). [contacts] are display names.
 */
fun suggest(typed: String, apps: List<AppTarget>, contacts: List<String>, past: List<PastAsk>): List<Suggestion> {
    val t = norm(typed)
    val out = ArrayList<Suggestion>()
    val seen = HashSet<String>()
    fun add(s: Suggestion) {
        val key = norm(s.text).removeSuffix("…").trim()
        if (key == t.trim()) return // already exactly what's typed
        if (seen.add(key)) out += s
    }
    fun pastSuggestion(p: PastAsk) = Suggestion(capitalized(p.words), capitalized(p.words), complete = true, kind = SuggestKind.Past)
    val usual = past.sortedWith(compareByDescending<PastAsk> { it.count }.thenByDescending { it.lastAt })

    if (t.isBlank()) {
        // Only what's become a habit: asked at least twice.
        usual.filter { it.count >= 2 }.take(3).forEach { add(pastSuggestion(it)) }
        return out
    }

    // 1. What the owner asked before, starting with what's typed.
    usual.filter { norm(it.words).startsWith(t) }.forEach { add(pastSuggestion(it)) }

    // 2. Apps and people. After a verb ("open sp", "call d") only that kind; otherwise both.
    val openRest = openVerb.find(t)?.groupValues?.get(1)
    val callRest = callVerb.find(t)?.groupValues?.get(1)
    val textRest = textVerb.find(t)?.groupValues?.get(1)
    val sortedApps = apps.sortedBy { norm(it.label) }
    val sortedPeople = contacts.distinct().sortedBy { norm(it) }
    fun openApp(app: AppTarget) = add(Suggestion("Open ${app.label}", "Open ${app.label}", true, SuggestKind.App, app.key))
    fun callPerson(name: String) = add(Suggestion("Call $name", "Call $name", true, SuggestKind.Contact))
    fun textPerson(name: String) = add(Suggestion("Text $name …", "Text $name ", false, SuggestKind.Contact))
    when {
        openRest != null -> sortedApps.filter { openRest.isBlank() || wordStarts(it.label, openRest) }.forEach(::openApp)
        callRest != null -> sortedPeople.filter { callRest.isBlank() || wordStarts(it, callRest) }.forEach(::callPerson)
        textRest != null -> sortedPeople.filter { textRest.isBlank() || wordStarts(it, textRest) }.forEach(::textPerson)
        else -> {
            // Names that start with what's typed come before ones where a later word does.
            val appsFirst = sortedApps.filter { norm(it.label).startsWith(t) }
            val peopleFirst = sortedPeople.filter { norm(it).startsWith(t) }
            appsFirst.forEach(::openApp)
            peopleFirst.forEach { callPerson(it); textPerson(it) }
        }
    }

    // 3. A number after "timer" or "alarm": finish it.
    timerNumber.find(t)?.let { m ->
        val n = m.groupValues[1]
        val base = capitalized(t.trim())
        add(Suggestion("$base minutes", "$base minutes", true, SuggestKind.Common))
        if (n.toIntOrNull() in 1..12) add(Suggestion("$base hours", "$base hours", true, SuggestKind.Common))
        add(Suggestion("$base seconds", "$base seconds", true, SuggestKind.Common))
    }
    alarmNumber.find(t)?.let {
        val base = capitalized(t.trim())
        add(Suggestion("$base AM", "$base AM", true, SuggestKind.Common))
        add(Suggestion("$base PM", "$base PM", true, SuggestKind.Common))
    }

    // 4. Common requests starting with what's typed.
    commonRequests.filter { norm(it).startsWith(t) }.forEach { add(suggestionFor(it)) }

    // 5. Looser: a later word starts with what's typed. Only from two letters, so one letter isn't a flood.
    if (t.trim().length >= 2) {
        usual.filter { wordStarts(it.words, t) }.forEach { add(pastSuggestion(it)) }
        if (openRest == null && callRest == null && textRest == null) {
            sortedApps.filter { !norm(it.label).startsWith(t) && wordStarts(it.label, t) }.forEach(::openApp)
            sortedPeople.filter { !norm(it).startsWith(t) && wordStarts(it, t) }.forEach(::callPerson)
        }
        commonRequests.filter { !norm(it).startsWith(t) && wordStarts(it, t) }.forEach { add(suggestionFor(it)) }
    }
    return out.take(SUGGESTIONS_SHOWN)
}

/**
 * How a request is kept for suggesting again, or null when it isn't kept. Only requests the rules
 * understood for sure, and only kinds with nothing private in them: never the words of a text,
 * never a web search, never what the owner asked it to remember. Kept as the owner said it.
 */
fun pastFormOf(asked: String): String? {
    val words = asked.trim().replace(Regex("""\s+"""), " ")
    if (words.isEmpty() || words.length > PAST_ASK_LENGTH_LIMIT) return null
    if (looksLikeSecret(words)) return null
    // Requests about messages (0.28) are never kept: a reply's words are a text's words.
    if (parseEarAsk(words) != null) return null
    val parsed = parseFetchDetailed(words)
    if (!parsed.sure) return null
    return when (parsed.request) {
        is FetchRequest.Call, is FetchRequest.Timer, is FetchRequest.Alarm, is FetchRequest.Open,
        is FetchRequest.PlayMusic, is FetchRequest.Media, is FetchRequest.Flashlight, is FetchRequest.Ringer,
        is FetchRequest.DoNotDisturb, FetchRequest.Weather, FetchRequest.News, FetchRequest.CheckUp,
        is FetchRequest.Photos, FetchRequest.WhatDidYouDo, FetchRequest.WhatCanYouDo -> words
        else -> null
    }
}

/** Adds one use of [words] to [past]: a repeat (any case) counts up, a new one joins. Keeps the most recent [PAST_ASKS_LIMIT]. */
fun addPastAsk(past: List<PastAsk>, words: String, now: Long): List<PastAsk> {
    val key = norm(words).trim()
    val old = past.firstOrNull { norm(it.words).trim() == key }
    val updated = if (old != null) {
        past.map { if (it === old) PastAsk(words, it.count + 1, now) else it }
    } else {
        past + PastAsk(words, 1, now)
    }
    return updated.sortedBy { it.lastAt }.takeLast(PAST_ASKS_LIMIT)
}
