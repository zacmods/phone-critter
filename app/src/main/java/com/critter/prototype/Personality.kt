package com.critter.prototype

import kotlin.random.Random

// Personality, first version (0.20): a starting style the owner picks. It sets how the critter words
// what it says, how its face moves, how its voice sounds and which visits it favours. Every styled
// line is in this file, so all three voices can be read side by side. Pure Kotlin, with logic tests.
//
// Rules every line keeps, whatever the style (from the concept doc):
// - No guilt and no begging. It's glad to see you; it never says it missed you or was left alone.
// - Warnings and the controls stay plain. A style may change the first word of a warning, never
//   what it warns about. Privacy mode, Let me be and "how to" lines are the same in every style.
// - Dry is wry about itself and the situation, never about the owner.
//
// Later: the style drifts slowly with use, with a reset. That will live in PersonalityStore too.

enum class Personality(val id: String, val label: String, val blurb: String) {
    Calm("calm", "Calm", "Gentle and unhurried. Short, quiet lines."),
    Bouncy("bouncy", "Bouncy", "Excited about nearly everything. Plenty of exclamation marks."),
    Dry("dry", "Dry", "Deadpan and a little wry. Helps anyway."),
    ;

    companion object {
        /** Bouncy is how it talked before there was a choice, so it's what an older install keeps. */
        val Default = Bouncy

        fun byId(id: String?): Personality = entries.firstOrNull { it.id == id } ?: Default
    }
}

// ---- How it moves and sounds ----

/** How fast its face moves: 1 is the pace the faces were designed at. */
val Personality.faceTempo: Float
    get() = when (this) {
        Personality.Calm -> 0.8f
        Personality.Bouncy -> 1.25f
        Personality.Dry -> 0.95f
    }

/** How much it smiles: multiplies the curve of its mouth. */
val Personality.faceCheer: Float
    get() = when (this) {
        Personality.Calm -> 1f
        Personality.Bouncy -> 1.3f
        Personality.Dry -> 0.6f
    }

/** Dry keeps a straight face where the others beam. */
fun Personality.face(state: FaceState): FaceState =
    if (this == Personality.Dry && state == FaceState.Happy) FaceState.Attention else state

/** Its spoken voice: how fast and how high, where 1 is the phone's normal voice. */
val Personality.speechRate: Float
    get() = when (this) {
        Personality.Calm -> 0.92f
        Personality.Bouncy -> 1.08f
        Personality.Dry -> 0.96f
    }

val Personality.speechPitch: Float
    get() = when (this) {
        Personality.Calm -> 0.96f
        Personality.Bouncy -> 1.12f
        Personality.Dry -> 0.9f
    }

/** The visits it comes round with twice as often as the rest. */
fun visitFavourites(style: Personality): Set<VisitKind> = when (style) {
    Personality.Calm -> setOf(VisitKind.Stroll, VisitKind.FarOff, VisitKind.Scratch, VisitKind.WallWalk, VisitKind.TailWag, VisitKind.CeilingWalk)
    Personality.Bouncy -> setOf(VisitKind.Dash, VisitKind.Zoomies, VisitKind.PlayBow, VisitKind.Pounce, VisitKind.RollOver, VisitKind.PawIcon)
    Personality.Dry -> setOf(VisitKind.Peek, VisitKind.PeekOverApps, VisitKind.SwatClock, VisitKind.BatClock, VisitKind.UpClose, VisitKind.NoseToGlass)
}

// ---- Things it says on its own cue ----

/** Moments with a few lines to choose from. */
enum class Cue {
    /** The owner tapped its space. */
    Hello,
    /** Being petted (the play area). */
    Pet,
    /** Bumped or picked up (the play area). */
    Jostle,
    Swing,
    Walk,
    /** Back after a couple of hours. Glad, never "I missed you". */
    WelcomeBack,
    /** Plugged in at bedtime. */
    Goodnight,
}

fun linesFor(style: Personality, cue: Cue): List<String> = when (cue) {
    Cue.Hello -> when (style) {
        Personality.Calm -> listOf("Hello.", "I'm here.", "Hi. Tap Ask if you need something.")
        Personality.Bouncy -> listOf("Hi! Need something? Tap Ask.", "Hello! I'm here.", "Hi there!")
        Personality.Dry -> listOf("Yes?", "You rang?", "Present. Tap Ask if you want something.")
    }
    Cue.Pet -> when (style) {
        Personality.Calm -> listOf("Mm. That's nice.", "Thank you.", "That's the spot.")
        Personality.Bouncy -> listOf("That's the spot!", "More scratches, please!", "Hehe, that tickles!")
        Personality.Dry -> listOf("Acceptable.", "I'll allow it.", "Fine. Continue.")
    }
    Cue.Jostle -> when (style) {
        Personality.Calm -> listOf("Oh. Hello.", "Easy now.", "Are we off somewhere?")
        Personality.Bouncy -> listOf("Whee! Where are we going?", "Ooh, are we going for a walk?", "Whoa! Hi!")
        Personality.Dry -> listOf("I felt that.", "Careful. I live here.", "Going somewhere, are we?")
    }
    Cue.Swing -> when (style) {
        Personality.Calm -> listOf("Whoa. Easy now.", "Wheee.", "Oh! That's fast.")
        Personality.Bouncy -> listOf("Wheee!", "Yippee!", "Whoa! Again!", "We're flying!")
        Personality.Dry -> listOf("I see we're doing this again.", "Wheee. There, I said it.", "Noted. We're airborne.")
    }
    Cue.Walk -> when (style) {
        Personality.Calm -> listOf("A walk. Lovely.", "Off we go.", "Some fresh air. Good.")
        Personality.Bouncy -> listOf("Are we going for a walk?", "Ooh, a walk!", "Where are we off to?")
        Personality.Dry -> listOf("A walk. How outdoorsy of us.", "Walking, are we?", "Ah. Exercise.")
    }
    Cue.WelcomeBack -> when (style) {
        Personality.Calm -> listOf("Hello again.", "Good to see you.", "There you are.")
        Personality.Bouncy -> listOf("There you are!", "Welcome back!", "Oh, hi! Good to see you.")
        Personality.Dry -> listOf("Ah. There you are.", "You again. Good.", "Welcome back. Nothing exploded.")
    }
    Cue.Goodnight -> when (style) {
        Personality.Calm -> listOf("Goodnight. Sleep well.", "Settling in. Rest well.", "Night. I'll keep watch quietly.")
        Personality.Bouncy -> listOf("Bedtime snack. Goodnight!", "Settling in for the night. Sleep well.", "Night night. I'll keep watch quietly.")
        Personality.Dry -> listOf("Dinner and bed. Goodnight.", "Goodnight. I'll keep watch. Quietly, even.", "Lights out. I'll hold the fort.")
    }
}

/** One of the lines for [cue], picked at random. */
fun line(style: Personality, cue: Cue, random: Random = Random): String {
    val lines = linesFor(style, cue)
    return lines[random.nextInt(lines.size)]
}

/** The first thing it says once it has a name. */
fun firstHello(style: Personality, name: String): String = when (style) {
    Personality.Calm -> "Hello. I'm $name."
    Personality.Bouncy -> "Hi! I'm $name."
    Personality.Dry -> "I'm $name. Apparently."
}

/** A line to show and hear a style by, in Controls and on the welcome screen. */
fun sampleLine(style: Personality, name: String): String = when (style) {
    Personality.Calm -> "Hello. I'm $name. This is how I sound."
    Personality.Bouncy -> "Hi! I'm $name! This is what I sound like!"
    Personality.Dry -> "I'm $name. This is my voice. No refunds."
}

// ---- The line under the play area's dog, and beside its resting face ----

/** What it's up to, for moods that last. [level] is the battery's percentage. Null: this mood has no caption of its own. */
fun moodCaption(style: Personality, mood: Mood, level: Int, plugged: Boolean): String? = when (mood) {
    Mood.Eating -> when (style) {
        Personality.Calm -> "Having a quiet meal. $level%"
        Personality.Bouncy -> "Munching... $level%"
        Personality.Dry -> "Eating. $level%. Don't watch."
    }
    Mood.Napping -> if (plugged) when (style) {
        Personality.Calm -> "Full, and resting"
        Personality.Bouncy -> "Full, and dozing in bed"
        Personality.Dry -> "Full. Doing nothing, expertly."
    } else when (style) {
        Personality.Calm -> "Resting. Tap to wake me."
        Personality.Bouncy -> "Napping. Tap to wake me."
        Personality.Dry -> "Napping. Tap if you must."
    }
    Mood.Bedtime -> when (style) {
        Personality.Calm -> "Settled for the night"
        Personality.Bouncy -> "Settled in for the night"
        Personality.Dry -> "In for the night"
    } + if (level < 100) " · $level%" else ""
    Mood.Sleepy -> if (level <= 20) when (style) {
        Personality.Calm -> "A little sleepy. $level% left"
        Personality.Bouncy -> "Getting sleepy... $level% left"
        Personality.Dry -> "$level% left. I'll manage."
    } else when (style) {
        Personality.Calm -> "It's late. Winding down."
        Personality.Bouncy -> "Yawn... it's late"
        Personality.Dry -> "Late, isn't it."
    }
    Mood.Happy -> when (style) {
        Personality.Calm -> "Glad you're here"
        Personality.Bouncy -> "Happy to see you"
        Personality.Dry -> "Oh good, it's you"
    }
    else -> null
}

// ---- The morning greeting ----

/**
 * The morning greeting: hello, then only what's useful. [heldCount] is what it held back
 * overnight, [event] the first thing on the calendar ("Dentist at 9:30 AM"), if allowed, and
 * [weather] today's forecast from the Fetcher helper ("Rain, high 54°, low 41°"), if installed.
 */
fun morningLine(
    minute: Int,
    heldCount: Int,
    batteryLevel: Int,
    plugged: Boolean,
    event: String?,
    weather: String? = null,
    voice: Personality = Personality.Default,
): String {
    val parts = ArrayList<String>()
    val morning = minute < 12 * 60
    parts += when (voice) {
        Personality.Calm -> if (morning) "Good morning." else "Good afternoon."
        Personality.Bouncy -> if (morning) "Good morning!" else "Good afternoon!"
        Personality.Dry -> if (morning) "Morning." else "Afternoon. Technically."
    }
    if (weather != null) parts += "Today: " + weather.replaceFirstChar { it.lowercase() } + "."
    if (heldCount > 0) {
        val things = if (heldCount == 1) "1 thing" else "$heldCount things"
        parts += when (voice) {
            Personality.Calm -> "I held $things back."
            Personality.Bouncy -> "I held $things back for you."
            Personality.Dry -> "I held $things back. You're welcome."
        }
    }
    if (event != null) parts += if (voice == Personality.Calm) "First: $event." else "First up: $event."
    if (batteryLevel <= 25 && !plugged) {
        parts += when (voice) {
            Personality.Calm -> "I'm at $batteryLevel%, a little low."
            Personality.Bouncy -> "I'm down to $batteryLevel%, so I could use a snack."
            Personality.Dry -> "I'm at $batteryLevel%. Just saying."
        }
    }
    return parts.joinToString(" ")
}

// ---- Bringing things and screening calls. What it warns about never changes with the style. ----

/** What it says on screen when something new arrives. */
fun arrivalWords(style: Personality, app: String, smellsOff: Boolean, important: Boolean): String = when {
    smellsOff -> when (style) {
        Personality.Calm -> "Careful. Something from $app smells off."
        Personality.Bouncy -> "Grr. Something from $app smells off."
        Personality.Dry -> "Something from $app smells off. I wouldn't."
    }
    important -> when (style) {
        Personality.Calm -> "Something important from $app."
        Personality.Bouncy -> "Important! Something from $app!"
        Personality.Dry -> "$app. One of your important ones."
    }
    else -> when (style) {
        Personality.Calm -> "Something from $app for you."
        Personality.Bouncy -> "I brought you something from $app."
        Personality.Dry -> "$app sent something. It'll keep."
    }
}

/**
 * What it says aloud when something important arrives. [app] and [title] are null while the phone is
 * locked, when it names nothing. Spoken alerts interrupt, so every style keeps them short.
 */
fun importantSpoken(style: Personality, app: String?, title: String?): String {
    val mark = if (style == Personality.Bouncy) "!" else "."
    return when {
        app == null -> if (style == Personality.Dry) "Something important arrived." else "Something important just arrived$mark"
        title.isNullOrBlank() -> if (style == Personality.Dry) "$app has something important." else "Something important from $app$mark"
        else -> "$title, in $app$mark"
    }
}

/** What it says when the phone rings. [quiet] is " I kept it quiet." when it silenced the call, or empty. */
fun callWords(style: Personality, who: String, known: Boolean, faked: Boolean, hidden: Boolean, quiet: String): String = when {
    known -> when (style) {
        Personality.Calm -> "$who is calling."
        Personality.Bouncy -> "$who is calling!"
        Personality.Dry -> "It's $who."
    }
    faked -> when (style) {
        Personality.Calm -> "Careful. The network says this caller's number is faked: $who.$quiet"
        Personality.Bouncy -> "Grr. The network says this caller's number is faked: $who.$quiet"
        Personality.Dry -> "The network says this caller's number is faked: $who. Charming.$quiet"
    }
    hidden -> if (style == Personality.Dry) "A hidden number is calling. Mysterious.$quiet" else "A hidden number is calling.$quiet"
    else -> if (style == Personality.Dry) "A stranger is calling: $who.$quiet" else "Someone I don't know is calling: $who.$quiet"
}

// ---- Memory: "remember that..." ----

private fun String.capitalized() = replaceFirstChar { it.uppercase() }

/** [you] is the fact said back: "your locker is 112". */
fun rememberedLine(style: Personality, you: String): String = when (style) {
    Personality.Calm -> "I'll remember $you."
    Personality.Bouncy -> "Got it! I'll remember $you."
    Personality.Dry -> "Noted: $you."
}

/** A newer fact took an older one's place. */
fun replacedLine(style: Personality, you: String): String = when (style) {
    Personality.Calm -> "Okay. ${you.capitalized()} now. I've let the old one go."
    Personality.Bouncy -> "Got it! ${you.capitalized()} now, not what you told me before."
    Personality.Dry -> "Noted: $you. The old version is gone."
}

fun alreadyRememberLine(style: Personality, you: String): String = when (style) {
    Personality.Calm -> "I already remember that: $you."
    Personality.Bouncy -> "Ooh, I already know that one: $you!"
    Personality.Dry -> "You've told me: $you. I was listening."
}

/** [joined] is one fact or several said back: "your locker is 112, and your bike lock is 4471". */
/** [whenTold] (0.29): "yesterday", "on Monday"; null when it was today. */
fun toldLine(style: Personality, joined: String, whenTold: String? = null): String {
    if (whenTold == null) return when (style) {
        Personality.Calm -> "You told me $joined."
        Personality.Bouncy -> "You told me $joined!"
        Personality.Dry -> "${joined.capitalized()}. You're welcome."
    }
    return when (style) {
        Personality.Calm -> "You told me $whenTold that $joined."
        Personality.Bouncy -> "You told me $whenTold that $joined!"
        Personality.Dry -> "${joined.capitalized()}. You told me $whenTold. You're welcome."
    }
}

fun forgotLine(style: Personality, joined: String): String = when (style) {
    Personality.Calm -> "Okay, I've forgotten that $joined."
    Personality.Bouncy -> "Okay, I've forgotten that $joined!"
    Personality.Dry -> "Done. Forgotten: $joined."
}

fun nothingAboutLine(style: Personality, about: String): String = when (style) {
    Personality.Calm -> "I don't remember anything about $about."
    Personality.Bouncy -> "Hmm! I don't remember anything about $about."
    Personality.Dry -> "I don't remember anything about $about. Not a thing."
}

/** A question about the owner's own things that no memory answers. */
fun dontRememberLine(style: Personality): String = when (style) {
    Personality.Calm -> "I don't remember that. Tell me \"remember ...\" and I'll keep it for you."
    Personality.Bouncy -> "Hmm, I don't remember that! Tell me \"remember ...\" and I'll keep it for you!"
    Personality.Dry -> "I don't remember that. Say \"remember ...\" and I'll file it."
}

// ---- Fetch replies ----

// The plain wording, used where the reply is made (FetchActions.kt). [inVoice] restyles these.
const val ASK_WHAT = "What should I fetch?"
const val CANT_FETCH = "I don't know how to fetch that yet."
const val CHECKUP_OPENS = "Let's take a look."

private val doingIt = Regex(
    """^(?:Opening|Calling|Texting|Dialing|Searching for|Setting a timer for|Setting an alarm for|Here's|Here are|""" +
        // Things it finished on its own (from 0.21, PhoneHands.kt).
        """Timer set for|Alarm set for|Flashlight|Paused|Playing|Skipped|Back one|Ringer|Do Not Disturb is)(?: .+)?\.$"""
)

/**
 * A fetch reply in [style]'s voice. A few fixed lines have their own wording; "Opening Camera." and
 * the like stay clear in every style, with a little flavour now and then. Anything else is left alone.
 */
fun inVoice(style: Personality, say: String, random: Random = Random): String = when (say) {
    ASK_WHAT -> when (style) {
        Personality.Calm -> "What would you like?"
        Personality.Bouncy -> "Ooh, what should I fetch?"
        Personality.Dry -> "Fetch what, exactly?"
    }
    CANT_FETCH -> when (style) {
        Personality.Calm -> "I can't fetch that yet."
        Personality.Bouncy -> "Hmm! I don't know how to fetch that yet!"
        Personality.Dry -> "I can't fetch that. Yet."
    }
    CHECKUP_OPENS -> when (style) {
        Personality.Calm -> say
        Personality.Bouncy -> "Let's take a look!"
        Personality.Dry -> "Let's see what they've been up to."
    }
    else -> if (!doingIt.matches(say)) say else when (style) {
        Personality.Calm -> say
        Personality.Bouncy -> (if (random.nextInt(3) == 0) "On it! " else "") + say.dropLast(1) + "!"
        Personality.Dry -> say + if (random.nextInt(4) == 0) " As requested." else ""
    }
}
