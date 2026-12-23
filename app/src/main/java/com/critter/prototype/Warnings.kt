package com.critter.prototype

// The critter's warnings that reach the owner outside its home screen.
// No Android code in here, so it can be tested on any computer.
//
// The rule: the critter uses notifications for warnings and nothing else. No greetings, no
// "come back", no reminders that it exists. Everything it may ever post is built in this file,
// so that rule is easy to check.

/** Where tapping a warning takes the owner. */
enum class WarningOpens { Pile, Guard }

/**
 * One warning, ready to show.
 * [tag] and [id] name what it's about, so a second warning about the same thing replaces the first.
 * [lockScreenText] is shown in place of [text] while the phone is locked, on phones set to hide
 * private notifications there. It never holds anything from the message or the caller.
 * [buzzAgain] is whether a replacement buzzes again, or only updates quietly.
 */
data class Warning(
    val tag: String,
    val id: Int,
    val title: String,
    val text: String,
    val lockScreenText: String,
    val opens: WarningOpens,
    val buzzAgain: Boolean,
)

const val SCAM_TAG = "scam"
const val CALL_TAG = "call"
const val TEST_TAG = "test"

private const val LOCKED_LINE = "Unlock your phone to see what I found."

/** Long sender names and subject lines are cut short, so the reason always fits. */
private fun short(text: String, max: Int = 40): String =
    if (text.length <= max) text else text.take(max - 1).trimEnd() + "…"

/** The number Android uses to tell one message's warning from another's. */
fun scamWarningId(key: String): Int = key.hashCode()

/**
 * The warning for a message that smells off, or null when there's nothing to warn about.
 * Held-back messages get none: the owner hasn't been shown them, and the pile flags them.
 * The wording says why it smells off and never claims to be sure, in either direction.
 */
fun scamWarning(item: BroughtItem, critterName: String): Warning? {
    val smell = item.smell ?: return null
    if (item.held) return null
    val where = if (item.title.isBlank()) item.appLabel else item.appLabel + " · " + short(item.title)
    return Warning(
        tag = SCAM_TAG,
        id = scamWarningId(item.key),
        title = "$critterName: something smells off",
        text = "$where: $smell. That doesn't prove it's a scam, but check before you tap anything in it.",
        lockScreenText = LOCKED_LINE,
        opens = WarningOpens.Pile,
        buzzAgain = false,
    )
}

/** The warning for a caller whose number the phone network says is faked. Other callers get none. */
fun fakedCallWarning(call: ScreenedCall, critterName: String): Warning? {
    if (call.verdict != CallVerdict.Faked) return null
    val quiet = if (call.silenced) " I kept it quiet." else ""
    return Warning(
        tag = CALL_TAG,
        id = call.number.hashCode(),
        title = "$critterName: this caller's number is faked",
        text = "The phone network says ${call.number} isn't the caller's real number. " +
            "It may be someone pretending to be a caller you trust.$quiet",
        lockScreenText = LOCKED_LINE,
        opens = WarningOpens.Guard,
        buzzAgain = true,
    )
}

/** "Show me a test warning" in the guard panel: what a warning looks like, clearly marked as a test. */
fun testWarning(critterName: String): Warning =
    Warning(
        tag = TEST_TAG,
        id = 1,
        title = "$critterName: this is a test",
        text = "Nothing is wrong. When a message or a caller smells off, I'll tell you like this, " +
            "wherever you are on the phone.",
        lockScreenText = "Nothing is wrong. This is what a warning looks like.",
        opens = WarningOpens.Guard,
        buzzAgain = true,
    )
