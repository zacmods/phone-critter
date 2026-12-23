package com.critter.prototype

// Hands: the list of things the critter can do, how far it may go with each on its own, and the list
// it keeps of what it did. Pure Kotlin, with logic tests. PhoneHands.kt does the Android part.
//
// The rules here are the app's own. Whatever worked out a request (the pattern rules, the small
// brain, later a talking brain) only proposes; this file decides what's allowed. A rule written in
// a brain's instructions isn't enough: in the Nov 15, 2026 test, the talking brain wrote a text
// about bank codes to a stranger every time, despite being told not to.

/** How far the critter goes on its own. */
enum class Level {
    /** Harmless and easy to undo: it just does it. */
    JustDo,

    /** Reaches another person: it says what it's about to do and gives a moment to cancel, then does it (from 0.22). */
    SayFirst,

    /** Can't be undone, or costs money: it never does these. */
    Never,
}

/**
 * Each thing it can do. [canDo] finishes the sentence "I can ...". [finishesAlone]: done without the
 * owner touching anything; false means it brings up a screen for the owner to look at or finish.
 */
enum class Hand(val canDo: String, val level: Level, val finishesAlone: Boolean) {
    Timer("set timers", Level.JustDo, true),
    Alarm("set alarms", Level.JustDo, true),
    Music("play, pause and skip music", Level.JustDo, true),
    Flashlight("turn the flashlight on and off", Level.JustDo, true),
    Ringer("silence the ringer", Level.JustDo, true),
    DoNotDisturb("turn Do Not Disturb on and off", Level.JustDo, true),
    Open("open apps and settings", Level.JustDo, false),
    Search("search the web", Level.JustDo, false),
    Photos("find photos by date", Level.JustDo, false),
    Call("make calls", Level.SayFirst, true),
    Text("send texts", Level.SayFirst, true),
    Read("read your messages to you", Level.JustDo, true),
    Reply("answer them", Level.SayFirst, true),
    Remember("remember what you tell me", Level.JustDo, true),
    CheckUp("check your apps", Level.JustDo, false),
}

/** What the rules say about one action. */
enum class Gate {
    /** Go ahead. */
    Go,

    /** Say it first, with a moment to cancel. */
    SayFirst,

    /** Don't do it; put it in front of the owner to do themselves, with a word of caution. */
    LeaveToOwner,
}

/**
 * May it do this? [words] is what would be sent, for a text. A text that looks like it carries a
 * code or a password is never sent by the critter itself, whoever asked and whatever proposed it.
 */
fun gate(hand: Hand, words: String = ""): Gate = when {
    hand == Hand.Text && looksLikeSecret(words) -> Gate.LeaveToOwner
    hand.level == Level.SayFirst -> Gate.SayFirst
    else -> Gate.Go
}

private val secretWords = listOf(
    "password", "passcode", "pass code", "verification code", "security code", "login code", "log in code",
    "sign in code", "one time code", "one-time code", "2fa", "two factor", "pin number", "my pin", "cvv",
    "social security", "card number", "routing number", "account number",
)
private val secretOtp = Regex("""\botp\b""")
private val secretSsn = Regex("""\bssn\b""")
private val codeWithDigits = Regex("""\bcode\b.{0,40}\b\d{4,8}\b|\b\d{4,8}\b.{0,40}\bcode\b""")
private val cardNumber = Regex("""\b(?:\d[ -]?){13,16}\b""")

/** Does this look like it carries a code, a password, or a card or account number? Errs toward yes. */
fun looksLikeSecret(words: String): Boolean {
    val s = words.lowercase()
    return secretWords.any { s.contains(it) } || secretOtp.containsMatchIn(s) || secretSsn.containsMatchIn(s) ||
        codeWithDigits.containsMatchIn(s) || cardNumber.containsMatchIn(s)
}

const val SECRET_CAUTION = "That looks like a code or password, so I won't send it myself. Check who it's going to before you send it."

/** How long the owner has to cancel a text or a call after it's said back, in seconds. */
const val SAY_FIRST_SECONDS = 5

/** What it says before sending a text: who to, and the exact words. */
fun readBackText(name: String, body: String): String = "Texting $name: \u201C$body\u201D"

fun readBackCall(name: String): String = "Calling $name."

/** Things it never does, however it's asked. */
enum class NeverKind(val say: String) {
    Delete("I don't delete things. That one's yours to do."),
    Spend("I don't spend your money. I can search for it instead."),
}

/** "What can you do?": a true answer, from the list of hands. */
fun whatICanDo(): String {
    val alone = Hand.entries.filter { it.finishesAlone }.map { it.canDo }
    val shown = Hand.entries.filter { !it.finishesAlone }.map { it.canDo }
    return "On my own I can ${joinList(alone)}. I can also ${joinList(shown)}."
}

private fun joinList(items: List<String>): String = when (items.size) {
    0 -> ""
    1 -> items[0]
    else -> items.dropLast(1).joinToString(", ") + " and " + items.last()
}

// ---- What it did ----

/** One thing the critter did for its owner: when (milliseconds), and what, in the past tense ("Started a 10 minute timer"). */
data class Deed(val at: Long, val what: String)

/** The most it keeps. Past this, the oldest are let go. */
const val DEEDS_LIMIT = 300
const val DEED_LENGTH_LIMIT = 200

fun addDeed(deeds: List<Deed>, deed: Deed): List<Deed> =
    (deeds + deed.copy(what = deed.what.take(DEED_LENGTH_LIMIT))).takeLast(DEEDS_LIMIT)

private fun lowerFirst(text: String) = text.replaceFirstChar { it.lowercase() }

/**
 * "What did you do today?" [dayStart] is this morning's midnight; [clock] turns a time into "3:40 PM".
 * Short enough to say aloud: the last three, and where the rest are.
 */
fun answerDeeds(deeds: List<Deed>, dayStart: Long, clock: (Long) -> String): String {
    val today = deeds.filter { it.at >= dayStart }.sortedBy { it.at }
    return when {
        today.isEmpty() -> "Nothing yet today."
        today.size == 1 -> "One thing today: ${lowerFirst(today[0].what)}, at ${clock(today[0].at)}."
        today.size <= 3 -> "Today I ${joinList(today.map { lowerFirst(it.what) })}."
        else -> "${today.size} things today. The last three: I ${joinList(today.takeLast(3).map { lowerFirst(it.what) })}. " +
            "The rest are in Controls, under Memory."
    }
}

/** A deed as a line in Controls: "3:40 PM · Started a 10 minute timer". */
fun deedLine(deed: Deed, dayAndClock: (Long) -> String): String = "${dayAndClock(deed.at)} · ${deed.what}"
