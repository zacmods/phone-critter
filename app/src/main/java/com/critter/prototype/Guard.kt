package com.critter.prototype

// The guard dog's judgement: what to make of a caller, and which apps hold a lot of access.
// No Android code in here, so it can be tested on any computer.

/** How the critter shows a reaction: happy, paying attention, or on guard. */
/** How the critter reacts. Calm shows the line without excitement, like a goodnight. */
enum class Reaction { Joy, Alert, Wary, Calm }

fun arrivalReaction(item: BroughtItem): Reaction = when {
    item.smell != null -> Reaction.Wary
    item.level == NoticeLevel.Important -> Reaction.Alert
    else -> Reaction.Joy
}

// ---- Calls ----

enum class CallVerdict {
    Known,   // in the user's contacts
    Unknown, // a number, but not one the user has saved
    Faked,   // the phone network says the number shown isn't the real caller
    Private, // the caller hid their number
}

/**
 * [contactName] is null when the number isn't in the user's contacts.
 * A faked number counts as faked even when it matches a contact, because
 * pretending to be someone you know is exactly what that trick is for.
 */
fun judgeCall(number: String?, contactName: String?, networkSaysFaked: Boolean): CallVerdict = when {
    number.isNullOrBlank() -> CallVerdict.Private
    networkSaysFaked -> CallVerdict.Faked
    contactName != null -> CallVerdict.Known
    else -> CallVerdict.Unknown
}

/** Silencing only ever applies to callers who aren't known, and only when the user has asked for it. */
fun shouldSilence(verdict: CallVerdict, silenceUnknownCallers: Boolean): Boolean =
    silenceUnknownCallers && verdict != CallVerdict.Known

data class ScreenedCall(
    val id: Int,
    val number: String,
    val name: String?,
    val verdict: CallVerdict,
    val silenced: Boolean,
    val time: Long,
)

/** What the critter says as the call comes in. */
fun callLine(call: ScreenedCall, voice: Personality = Personality.Default): String = callWords(
    voice,
    who = if (call.verdict == CallVerdict.Known) call.name ?: call.number else call.number,
    known = call.verdict == CallVerdict.Known,
    faked = call.verdict == CallVerdict.Faked,
    hidden = call.verdict == CallVerdict.Private,
    quiet = if (call.silenced) " I kept it quiet." else "",
)

fun callReaction(verdict: CallVerdict): Reaction = when (verdict) {
    CallVerdict.Known -> Reaction.Joy
    CallVerdict.Unknown, CallVerdict.Private -> Reaction.Alert
    CallVerdict.Faked -> Reaction.Wary
}

/** One line for the list of recent calls. */
fun callSummary(call: ScreenedCall): String {
    val who = when (call.verdict) {
        CallVerdict.Known -> call.name ?: call.number
        CallVerdict.Unknown -> "${call.number} · not in contacts"
        CallVerdict.Faked -> "${call.number} · number faked"
        CallVerdict.Private -> "Hidden number"
    }
    return if (call.silenced) "$who · silenced" else who
}

// ---- Apps ----

/** Kinds of access worth knowing about. [weight] is how much each one counts. */
enum class Sensitive(val label: String, val weight: Int) {
    Accessibility("control the screen and read what's on it", 4),
    Sms("read or send your texts", 3),
    CallLog("see your call history", 3),
    NotificationAccess("read your notifications", 3),
    BackgroundLocation("track your location all the time", 3),
    Microphone("use the microphone", 2),
    Camera("use the camera", 2),
    Contacts("read your contacts", 2),
    Location("see your location while it's open", 1),
}

/** Which kind of access an Android permission name gives, or null if it isn't one we track. */
fun sensitiveFor(permission: String): Sensitive? = when (permission.removePrefix("android.permission.")) {
    "READ_SMS", "RECEIVE_SMS", "SEND_SMS", "RECEIVE_MMS" -> Sensitive.Sms
    "READ_CALL_LOG", "WRITE_CALL_LOG", "PROCESS_OUTGOING_CALLS" -> Sensitive.CallLog
    "ACCESS_BACKGROUND_LOCATION" -> Sensitive.BackgroundLocation
    "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION" -> Sensitive.Location
    "RECORD_AUDIO" -> Sensitive.Microphone
    "CAMERA" -> Sensitive.Camera
    "READ_CONTACTS", "WRITE_CONTACTS" -> Sensitive.Contacts
    else -> null
}

/** [online] is whether the app is allowed to use the internet at all. */
data class AppAudit(
    val label: String,
    val packageName: String,
    val access: Set<Sensitive>,
    val online: Boolean = true,
) {
    val score: Int get() = access.sumOf { it.weight }

    /** Whether what the app sees could leave the phone. */
    val reach: String
        get() = if (online) {
            "It can use the internet, so what it sees could be sent elsewhere."
        } else {
            "It has no internet access, so what it sees stays on the phone."
        }

    /** In plain words, strongest first. "All the time" location already covers "while open". */
    val canDo: List<String>
        get() = access
            .filter { it != Sensitive.Location || Sensitive.BackgroundLocation !in access }
            .sortedBy { it.ordinal }
            .map { it.label }
}

private val rareAndPowerful = setOf(
    Sensitive.Accessibility,
    Sensitive.Sms,
    Sensitive.CallLog,
    Sensitive.NotificationAccess,
    Sensitive.BackgroundLocation,
)

/**
 * The apps worth a second look, most access first. Holding access is not proof of
 * anything bad: a messaging app needs your texts. The point is to check each one makes sense.
 */
fun worthALook(audits: List<AppAudit>): List<AppAudit> =
    audits
        .filter { audit -> audit.score >= 5 || audit.access.any { it in rareAndPowerful } }
        .sortedWith(compareByDescending<AppAudit> { it.score }.thenBy { it.label.lowercase() })

/** [flaggedOnline] is how many of the flagged apps can also use the internet. */
fun auditSummary(checked: Int, flagged: Int, flaggedOnline: Int): String {
    val apps = if (checked == 1) "1 app" else "$checked apps"
    return when {
        flagged == 0 -> "I checked $apps. None of them hold an unusual amount of access."
        flagged == 1 && flaggedOnline == 1 -> "I checked $apps. 1 is worth a look, and it can use the internet."
        flagged == 1 -> "I checked $apps. 1 is worth a look. It has no internet access."
        flaggedOnline == flagged -> "I checked $apps. $flagged are worth a look, and all of them can use the internet."
        else -> "I checked $apps. $flagged are worth a look, and $flaggedOnline of those can use the internet."
    }
}
