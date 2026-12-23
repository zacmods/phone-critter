package com.critter.prototype

// When the critter speaks aloud, and what it says. No Android code, so it can be tested anywhere.
//
// The rule (decided Nov 11, 2026): the critter never starts talking just because the phone is in
// use. It speaks when the owner makes contact first, or when something happens that the owner
// chose to hear about. How much is the owner's setting.

/** How much the critter speaks aloud. More levels (a chatty one) can come once it has more to say. */
enum class TalkLevel(val id: String, val label: String, val about: String) {
    Silent("silent", "Silent", "It only speaks to answer you when you speak to it, and to tell you about someone you asked it to listen out for."),
    Important(
        "important", "When it matters",
        "It also speaks up when an app you marked Important has something new, and when a message smells off. Nothing else.",
    ),
    ;

    companion object {
        fun byId(id: String?): TalkLevel = entries.firstOrNull { it.id == id } ?: Silent
    }
}

/** What's going on around the phone that should keep the critter quiet. */
data class SpeakingConditions(
    val letMeBe: Boolean,
    val doNotDisturb: Boolean,
    val ringerSilenced: Boolean,
    val inCall: Boolean,
)

/** It only speaks when the owner asked for speech and nothing says "quiet now". */
fun maySpeak(level: TalkLevel, now: SpeakingConditions): Boolean =
    level != TalkLevel.Silent && !now.letMeBe && !now.doNotDisturb && !now.ringerSilenced && !now.inCall

/**
 * What it says aloud when something arrives, or null to stay quiet.
 * Only Important things and messages that smell off are spoken. It names who or which app,
 * never what the message says. While the phone is [locked] it names nothing at all.
 */
fun spokenArrival(item: BroughtItem, locked: Boolean, voice: Personality = Personality.Default): String? = when {
    item.held -> null
    // A warning is worded the same in every style.
    item.smell != null ->
        if (locked) "Careful. Something that just arrived smells off."
        else "Careful. Something from ${item.appLabel} smells off."
    // From 0.28 a message from a person says who: "Dad texted!"
    item.level == NoticeLevel.Important ->
        if (locked) importantSpoken(voice, null, null)
        else personArrivalWords(item, voice) ?: importantSpoken(voice, item.appLabel, item.title.take(40))
    else -> null
}

/** The "Say something" button in Controls. */
fun voiceTestLine(critterName: String, voice: Personality = Personality.Default): String = sampleLine(voice, critterName)

/** Alerts follow the notification volume; replies to the owner follow the media volume. */
enum class Speech { Alert, Reply }

/** How long a spoken alert waits, so it doesn't talk over the notification's own chime. */
const val ANNOUNCE_DELAY_MILLIS = 1_500L

// ---- Listening (0.15) ----

/** How the critter hears the owner on this phone. */
enum class ListenWay {
    /** On the phone itself: nothing leaves it. */
    OnDevice,

    /** The phone's speech service, which may send the owner's voice to Google. The owner said yes. */
    SpeechService,

    /** On-device listening isn't available, and the owner hasn't said yes to the speech service yet. */
    AskFirst,
}

fun chooseListenWay(onDeviceAvailable: Boolean, speechServiceOk: Boolean): ListenWay = when {
    onDeviceAvailable -> ListenWay.OnDevice
    speechServiceOk -> ListenWay.SpeechService
    else -> ListenWay.AskFirst
}

/** What can go wrong while listening on the phone itself. */
enum class HearingProblem { NothingHeard, NoMicrophone, LanguageMissing, Broken }

/** What the critter says when listening didn't work. */
fun hearingLine(problem: HearingProblem): String = when (problem) {
    HearingProblem.NothingHeard -> "I didn't catch that. Tap Speak to try again."
    HearingProblem.NoMicrophone -> "I need the microphone to hear you. You can still type."
    HearingProblem.LanguageMissing -> "This phone can't understand that language on its own yet."
    HearingProblem.Broken -> "Something went wrong while I was listening. Try again, or type."
}

/** Shown when the phone can't listen on its own, before the speech service is ever used. */
const val SPEECH_SERVICE_QUESTION =
    "This phone can't turn speech into text on its own. The phone's speech service can, but it may send " +
        "your voice to Google. Use it?"
