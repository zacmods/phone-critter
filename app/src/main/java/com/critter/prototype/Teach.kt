package com.critter.prototype

// Teaching (0.30): shortcuts ("when I say goodnight, turn on Do Not Disturb and set an alarm for 7"),
// names for people ("when I say Pops, I mean Dad"), and asking it to talk less or more.
// Saved as plain entries the owner can see and delete (Controls → Memory), in the encrypted memory,
// so they work with any brain and survive a change of brain. No Android code in here.
//
// Rules:
// - A shortcut only holds things the critter finishes on its own (timers, alarms, music, the
//   flashlight, the ringer, Do Not Disturb) and answers (weather, news). Never texts, calls,
//   opening apps or anything else that needs the owner to see or hear it first.
// - Each step still goes through its own rules when the shortcut runs.
// - A shortcut can't run another shortcut.

/** "When I say goodnight": [trigger]; its [steps], each a request on its own ("set an alarm for 7"). */
data class Shortcut(val trigger: String, val steps: List<String>, val since: Long)

/** "When I say Pops, I mean Dad": [name] stands for [means]. */
data class Alias(val name: String, val means: String, val since: Long)

const val SHORTCUTS_LIMIT = 30
const val SHORTCUT_STEPS_LIMIT = 6
const val ALIASES_LIMIT = 50
const val TAUGHT_TEXT_LIMIT = 200

sealed interface TeachAsk {
    /** "When I say [said], [rest]": a shortcut, or a name if [rest] isn't something to do. Split later. */
    data class WhenISay(val said: String) : TeachAsk

    /** "I call my dad Pops", "Pops means Dad". */
    data class Name(val name: String, val means: String) : TeachAsk

    /** "Forget the goodnight shortcut", "stop calling Dad Pops". Only if there's one by that name. */
    data class Unteach(val what: String) : TeachAsk

    /** "What have I taught you?" */
    data object ListTaught : TeachAsk

    /** "Be a bit quieter" ([more] false), "you can talk more" (true). */
    data class Talk(val more: Boolean) : TeachAsk
}

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private val whenISay = rx("""^(?:when|whenever|if|every time|each time) i say (.+)$""")
private val byIMean = rx("""^by ["\u201C]?(.+?)["\u201D]?,? i mean (.+)$""")
private val means = rx("""^["\u201C]?([^\s"\u201C\u201D]+(?: [^\s"\u201C\u201D]+)?)["\u201D]? (?:means|is short for|is what i call) (.+)$""")
private val iCall = rx("""^i call (?:my )?(.+) ["\u201C]?([^\s"\u201C\u201D]+)["\u201D]?$""")
private val callFromNow = rx("""^call (?:my )?(.+) ["\u201C]?([^\s"\u201C\u201D]+)["\u201D]? from now on$""")
private val unteach = rx(
    """^(?:forget|unlearn|delete|remove|drop|stop using|stop doing)(?: the| my)?(?: shortcut| nickname| name)?(?: for| about| called)?""" +
        """ ["\u201C]?(.+?)["\u201D]?(?: shortcut| nickname)?$"""
)
private val stopCalling = rx("""^(?:stop calling|don'?t call) (?:my )?(.+?) ["\u201C]?(\S+?)["\u201D]?(?: any ?more)?$""")
private val listTaught = rx(
    """^what (?:have i|did i) (?:taught|teach) you|^what (?:have you|did you) learn(?:ed|t)?(?: from me)?|""" +
        """^what (?:shortcuts|nicknames|names) (?:do you know|have i taught you|have you learn(?:ed|t))|^(?:list|show me)(?: my| your)? (?:shortcuts|nicknames)"""
)
private val quieter = rx(
    """^(?:could you |can you |please |)?(?:be |talk |speak )?(?:a (?:bit|little|lot) )?(?:quieter|less)(?: please)?$|""" +
        """^(?:don'?t|do not) talk so much$|^you(?:'re| are)? talk(?:ing)? too much$|^(?:stop talking so much|tone it down|less talking)$"""
)
private val talkMore = rx(
    """^(?:you can |could you |can you |please )?(?:talk|speak) (?:a (?:bit|little|lot) )?more(?: please)?$|""" +
        """^(?:be )?(?:a (?:bit|little) )?(?:chattier|more chatty|more talkative)$|^speak up more$"""
)

/** Teaching, or null when it isn't. "Forget X" is only teaching if X is something taught; the caller checks. */
fun parseTeach(input: String): TeachAsk? {
    val s = cleanRequest(input).trimEnd('.', '!')
    if (s.isEmpty()) return null
    whenISay.find(s)?.let { return TeachAsk.WhenISay(it.groupValues[1].trim()) }
    byIMean.find(s)?.let { return TeachAsk.WhenISay("${it.groupValues[1].trim()}, I mean ${it.groupValues[2].trim()}") }
    if (listTaught.containsMatchIn(s)) return TeachAsk.ListTaught
    if (quieter.matches(s)) return TeachAsk.Talk(more = false)
    if (talkMore.matches(s)) return TeachAsk.Talk(more = true)
    stopCalling.find(s)?.let { return TeachAsk.Unteach(it.groupValues[2].trim()) }
    unteach.find(s)?.let { return TeachAsk.Unteach(it.groupValues[1].trim()) }
    means.find(s)?.let { return TeachAsk.Name(it.groupValues[1].trim(), cleanWho(it.groupValues[2].trim())) }
    iCall.find(s)?.let { return TeachAsk.Name(it.groupValues[2].trim(), cleanWho(it.groupValues[1].trim())) }
    callFromNow.find(s)?.let { return TeachAsk.Name(it.groupValues[2].trim(), cleanWho(it.groupValues[1].trim())) }
    return null
}

// ---- Shortcuts ----

private val stepLead = rx("""^(?:please |also |then |and |you should |i want you to |can you |could you |to |i mean |it means |that means )+""")
private val stepBreak = rx("""\s*(?:,\s*and then|,\s*then|,\s*and|\band then\b|;|,|\bthen\b|\band\b)\s*""")

private fun cleanStep(step: String): String = step.trim().replace(stepLead, "").trim().trimEnd('.', '!', ',')

/**
 * The steps in [text], each one [understood] on its own. "Turn on Do Not Disturb and set an alarm for 7"
 * is two. A piece that isn't understood alone is joined to the next ("play rock and roll" stays one).
 * Null when some of it isn't understood at all.
 */
fun stepsOf(text: String, understood: (String) -> Boolean): List<String>? {
    val pieces = text.split(stepBreak).map { it.trim() }.filter { it.isNotEmpty() }
    if (pieces.isEmpty() || pieces.size > 12) return null
    // The fewest pieces per step that make every step understood, trying the shortest first and
    // backing up when the rest doesn't work out.
    fun from(i: Int): List<String>? {
        if (i == pieces.size) return emptyList()
        for (j in i until pieces.size) {
            val step = cleanStep(pieces.subList(i, j + 1).joinToString(" and "))
            if (step.isNotEmpty() && understood(step)) from(j + 1)?.let { return listOf(step) + it }
        }
        return null
    }
    return from(0)?.takeIf { it.size <= SHORTCUT_STEPS_LIMIT }
}

/**
 * The ways to read "goodnight, turn on Do Not Disturb": what's said, then what to do. A comma or
 * quotes mark the end of what's said; without them, each of its first few words is tried in turn.
 */
fun teachSplits(said: String): List<Pair<String, String>> {
    val quoted = rx("""^["\u201C](.+?)["\u201D],? (.+)$""").find(said)
    if (quoted != null) return listOf(quoted.groupValues[1].trim() to quoted.groupValues[2].trim())
    val comma = said.indexOf(',')
    if (comma > 0) return listOf(said.substring(0, comma).trim() to said.substring(comma + 1).trim())
    val words = said.split(' ').filter { it.isNotEmpty() }
    return (1 until minOf(words.size, 5)).map { n -> words.take(n).joinToString(" ") to words.drop(n).joinToString(" ") }
}

/**
 * What's said to run a shortcut, the way it's compared: lowercase, letters and digits only, no spaces.
 * Speech can hear "goodnight" as "good night" or "Good-night!", and they're all the same (0.30.2).
 */
fun triggerKey(said: String): String = normalizeName(cleanRequest(said)).filter { it.isLetterOrDigit() }

/** The shortcut [said] runs, if it's exactly one of them. */
fun shortcutFor(said: String, shortcuts: List<Shortcut>): Shortcut? {
    val key = triggerKey(said)
    if (key.isEmpty()) return null
    return shortcuts.firstOrNull { triggerKey(it.trigger) == key }
}

/** Adds one, or replaces the one with the same trigger. */
fun addShortcut(shortcuts: List<Shortcut>, trigger: String, steps: List<String>, now: Long): List<Shortcut> {
    val key = triggerKey(trigger)
    return (shortcuts.filter { triggerKey(it.trigger) != key } +
        Shortcut(trigger.trim().take(TAUGHT_TEXT_LIMIT), steps.map { it.take(TAUGHT_TEXT_LIMIT) }.take(SHORTCUT_STEPS_LIMIT), now))
        .takeLast(SHORTCUTS_LIMIT)
}

/** "turn on Do Not Disturb and set an alarm for 7", for saying back. */
fun stepsLine(steps: List<String>): String = when (steps.size) {
    0 -> ""
    1 -> steps[0]
    else -> steps.dropLast(1).joinToString(", ") + " and " + steps.last()
}

fun shortcutAck(trigger: String, steps: List<String>): String =
    "Okay. When you say \u201C$trigger\u201D, I'll ${stepsLine(steps.map { lowerFirst(it) })}."

private fun lowerFirst(s: String) = if (s.length > 1 && s[1].isUpperCase()) s else s.replaceFirstChar { it.lowercase() }

const val SHORTCUT_NOT_ALLOWED =
    "Shortcuts can only hold things I finish on my own (timers, alarms, music, the flashlight, the ringer and Do Not Disturb) " +
        "and the weather or news. Texts, calls and opening apps need you to see them first."

const val SHORTCUT_NOT_UNDERSTOOD =
    "I didn't follow what to do. Try something like: when I say goodnight, turn on Do Not Disturb and set an alarm for 7."

// ---- Names ----

/** Adds one, or replaces the one with the same name. */
fun addAlias(aliases: List<Alias>, name: String, means: String, now: Long): List<Alias> {
    val key = normalizeName(name)
    return (aliases.filter { normalizeName(it.name) != key } + Alias(name.trim().take(TAUGHT_TEXT_LIMIT), means.trim().take(TAUGHT_TEXT_LIMIT), now))
        .takeLast(ALIASES_LIMIT)
}

fun aliasAck(name: String, means: String): String = "Okay. When you say $name, I'll know you mean $means."

/** [text] with each taught name put back as who it means: "call Pops" → "call Dad". Whole words only. */
fun withAliases(text: String, aliases: List<Alias>): String {
    var out = text
    for (alias in aliases.sortedByDescending { it.name.length }) {
        val pattern = Regex("""(?<![\p{L}\p{N}'])${Regex.escape(alias.name)}(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
        out = pattern.replace(out) { alias.means }
    }
    return out
}

/** Is [name] a sensible thing to teach as a name? One or two words, and not a pronoun or "me". */
fun goodAlias(name: String, means: String): Boolean {
    val n = normalizeName(name)
    if (n.isEmpty() || n.split(' ').size > 2 || isPronoun(n) || n in setOf("me", "i", "you", "it", "that", "this")) return false
    return normalizeName(means).isNotEmpty() && normalizeName(means) != n && means.split(' ').size <= 4
}

// ---- Forgetting, and listing ----

/** What [what] names among what was taught: a shortcut's trigger or a name. */
fun findTaught(what: String, shortcuts: List<Shortcut>, aliases: List<Alias>): Pair<Shortcut?, Alias?> {
    val key = triggerKey(what)
    val shortcut = shortcuts.firstOrNull { triggerKey(it.trigger) == key }
    val alias = aliases.firstOrNull { normalizeName(it.name) == key }
    return shortcut to alias
}

fun forgotShortcutLine(shortcut: Shortcut) = "Okay. \u201C${shortcut.trigger}\u201D is just words again."
fun forgotAliasLine(alias: Alias) = "Okay. I won't take ${alias.name} to mean ${alias.means} any more."

/** One line per thing taught, for "what have I taught you?" and Controls. */
fun taughtLines(shortcuts: List<Shortcut>, aliases: List<Alias>): List<String> =
    shortcuts.map { "\u201C${it.trigger}\u201D: ${stepsLine(it.steps.map { s -> lowerFirst(s) })}" } +
        aliases.map { "${it.name} means ${it.means}" }

fun listTaughtAnswer(shortcuts: List<Shortcut>, aliases: List<Alias>): String {
    val lines = taughtLines(shortcuts, aliases)
    return when {
        lines.isEmpty() -> "Nothing yet. Try: when I say goodnight, turn on Do Not Disturb and set an alarm for 7."
        lines.size == 1 -> "One thing. ${lines[0]}."
        lines.size <= 4 -> "${lines.size} things. " + lines.joinToString(". ") + "."
        else -> "${lines.size} things. The first three: " + lines.take(3).joinToString(". ") + ". The rest are in Controls, under Memory."
    }
}

// ---- Talking less or more ----

/** One step quieter or chattier. Null when it's already as far as it goes. */
fun talkStep(level: TalkLevel, more: Boolean): TalkLevel? {
    val next = level.ordinal + if (more) 1 else -1
    return TalkLevel.entries.getOrNull(next)
}

fun talkAnswer(from: TalkLevel, to: TalkLevel?, more: Boolean): String = when {
    to == null && !more -> "I'm already as quiet as I get: I only speak when you speak to me. Let me be makes me quieter for a while."
    to == null -> "I'm already speaking up when it matters. That's as chatty as I get for now."
    to == TalkLevel.Silent -> "Okay, quieter. I'll only speak when you speak to me. Say \u201Cyou can talk more\u201D to change it back."
    else -> "Okay. I'll speak up when it matters too: Important apps and messages that smell off."
}

/** For the logic tests: whether the request kinds a shortcut can hold. */
fun allowedInShortcut(request: FetchRequest): Boolean = when (request) {
    is FetchRequest.Timer, is FetchRequest.Alarm, is FetchRequest.Flashlight, is FetchRequest.Media, is FetchRequest.Ringer,
    is FetchRequest.DoNotDisturb, is FetchRequest.PlayMusic, FetchRequest.Weather, FetchRequest.News -> true
    else -> false
}

/** Can [step] go in a shortcut, by the rules alone? */
fun shortcutStepOk(step: String): Boolean {
    val parsed = parseFetchDetailed(step)
    return parsed.sure && allowedInShortcut(parsed.request)
}

/** Why [step] can't go in one: not allowed (a text, a call), or not understood at all. */
fun shortcutStepKnown(step: String): Boolean = parseFetchDetailed(step).sure && parseFetchDetailed(step).request != FetchRequest.Empty

// ---- Working out "when I say..." ----

sealed interface Taught {
    data class NewShortcut(val trigger: String, val steps: List<String>) : Taught
    data class NewAlias(val name: String, val means: String) : Taught
    /** Understood, but it holds something a shortcut can't (a text, a call, opening an app). */
    data object NotAllowed : Taught
    data object NotUnderstood : Taught
}

private val aliasForm = rx("""^["\u201C]?(.+?)["\u201D]?,? (?:i mean|it means|that means|means) (.+)$""")

/** What "when I say [said]" teaches. [stepOk] and [stepKnown] say whether a step can go in a shortcut, and whether it's understood at all. */
fun workOutTeach(said: String, stepOk: (String) -> Boolean = ::shortcutStepOk, stepKnown: (String) -> Boolean = ::shortcutStepKnown): Taught {
    val splits = teachSplits(said).filter { (trigger, rest) -> triggerKey(trigger).isNotEmpty() && rest.isNotBlank() }
    for ((trigger, rest) in splits) {
        val steps = stepsOf(rest, stepOk)
        if (steps != null && steps.none { triggerKey(it) == triggerKey(trigger) }) return Taught.NewShortcut(trigger, steps)
    }
    aliasForm.find(said)?.let { m ->
        val name = m.groupValues[1].trim()
        val means = cleanWho(m.groupValues[2].trim().trimEnd('.', '!'))
        if (goodAlias(name, means) && stepsOf(means, stepKnown) == null) return Taught.NewAlias(name, means)
    }
    if (splits.any { (_, rest) -> stepsOf(rest, stepKnown) != null }) return Taught.NotAllowed
    return Taught.NotUnderstood
}
