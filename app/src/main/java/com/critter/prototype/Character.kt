package com.critter.prototype

import kotlin.math.abs
import kotlin.random.Random

// Character (0.31): its personality as three dials instead of three fixed styles. The owner's pick
// (calm, bouncy, dry) is where the dials start; asking turns them ("be more playful"); and they drift
// slowly with how it's used: lots of play makes it bouncier, quiet days make it mellower. Drift never
// takes it more than DRIFT_REACH from where the owner put it. A short history says what changed and why.
// No Android code in here, so the logic tests can check it. Kept in PersonalityStore.kt.

/** Each dial runs from 0 to 1. [energy]: calm to bouncy. [wit]: earnest to dry. [curiosity]: incurious to nosy. */
data class Character(val energy: Float, val wit: Float, val curiosity: Float) {
    fun clamped() = Character(energy.coerceIn(0f, 1f), wit.coerceIn(0f, 1f), curiosity.coerceIn(0f, 1f))

    fun get(dial: Dial): Float = when (dial) {
        Dial.Energy -> energy
        Dial.Wit -> wit
        Dial.Curiosity -> curiosity
    }

    fun with(dial: Dial, value: Float): Character = when (dial) {
        Dial.Energy -> copy(energy = value)
        Dial.Wit -> copy(wit = value)
        Dial.Curiosity -> copy(curiosity = value)
    }.clamped()
}

enum class Dial(val label: String, val low: String, val high: String) {
    Energy("Energy", "Calm", "Bouncy"),
    Wit("Wit", "Earnest", "Dry"),
    Curiosity("Curiosity", "Content", "Nosy"),
}

/** Where each style puts the dials. */
fun presetOf(style: Personality): Character = when (style) {
    Personality.Calm -> Character(0.2f, 0.2f, 0.5f)
    Personality.Bouncy -> Character(0.85f, 0.15f, 0.55f)
    Personality.Dry -> Character(0.45f, 0.85f, 0.6f)
}

/** Which style's words it uses: the one whose dials are nearest (energy and wit; curiosity doesn't change words). */
fun Character.style(): Personality = Personality.entries.minBy { p ->
    val c = presetOf(p)
    (c.energy - energy) * (c.energy - energy) + (c.wit - wit) * (c.wit - wit)
}

// ---- How it moves and sounds, smoothly with the dials (close to each style's own numbers at its preset) ----

val Character.faceTempo: Float get() = (0.7f + 0.62f * energy - 0.05f * wit).coerceIn(0.7f, 1.4f)
val Character.faceCheer: Float get() = (1f + 0.4f * energy - 0.6f * wit).coerceIn(0.5f, 1.45f)
val Character.speechRate: Float get() = (0.88f + 0.24f * energy - 0.02f * wit).coerceIn(0.85f, 1.15f)
val Character.speechPitch: Float get() = (0.96f + 0.19f * energy - 0.13f * wit).coerceIn(0.85f, 1.15f)

/** Its temperament, nudged by its dials and by this critter's own seed (in place of Temperament.withVoice). */
fun Temperament.withCharacter(c: Character, seed: Long): Temperament {
    val r = Random(seed)
    fun j() = 0.88f + r.nextFloat() * 0.24f
    val pace = 0.8f + 0.42f * c.energy
    val social = 0.75f + 0.45f * c.energy - 0.1f * c.wit
    val play = 0.6f + 0.75f * c.energy
    val curious = 0.75f + 0.5f * c.curiosity + 0.1f * c.wit
    return copy(
        curious = this.curious * curious * j(),
        social = (this.social * social * j()).coerceAtMost(1.3f),
        play = this.play * play * j(),
        rest = rest * j(),
        boldness = boldness * j(),
        pace = this.pace * pace * j(),
    )
}

// ---- Asking ----

sealed interface CharacterAsk {
    data class Nudge(val dial: Dial, val up: Boolean) : CharacterAsk
    /** "Be yourself again": back to the style it was given. */
    data object Reset : CharacterAsk
    /** "Describe yourself", "what's your personality like?" */
    data object Describe : CharacterAsk
}

private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)

private const val BE = """^(?:can you |could you |please |try to |i want you to |i.d like you to |you to )?(?:be |act |get |sound |become )?(?:a (?:bit|little|lot) |much |way )?"""
private const val END = """(?: please)?(?: from now on)?$"""
private val nudges: List<Pair<Regex, CharacterAsk.Nudge>> = listOf(
    rx("""${BE}(?:more (?:playful|energetic|excited|lively|bouncy|fun|cheerful|upbeat|enthusiastic|peppy)|livelier|bouncier|peppier|cheerier|happier)$END""") to
        CharacterAsk.Nudge(Dial.Energy, up = true),
    rx("""${BE}(?:calmer|more (?:calm|relaxed|chill|mellow|laid[ -]back)|less (?:excited|bouncy|hyper|energetic|peppy|enthusiastic)|mellower)$END""") to
        CharacterAsk.Nudge(Dial.Energy, up = false),
    rx("""${BE}(?:drier|more (?:sarcastic|deadpan|dry|witty|sardonic|cheeky)|wittier|cheekier|sassier)$END""") to
        CharacterAsk.Nudge(Dial.Wit, up = true),
    rx("""${BE}(?:more (?:serious|earnest|sincere|sweet|kind|gentle|warm|straightforward)|nicer|kinder|sweeter|warmer|less (?:sarcastic|dry|snarky|sassy|deadpan|cheeky|rude))$END""") to
        CharacterAsk.Nudge(Dial.Wit, up = false),
    rx("""${BE}(?:more (?:curious|inquisitive|adventurous)|nosier)$END""") to CharacterAsk.Nudge(Dial.Curiosity, up = true),
    rx("""${BE}(?:less (?:curious|nosy|inquisitive)|more (?:settled|content))$END""") to CharacterAsk.Nudge(Dial.Curiosity, up = false),
)
private val resetA = rx("""^(?:be (?:yourself|normal) again|go back to (?:normal|how you were|your (?:old|usual) self)|reset your personality|be your (?:old|usual) self)$END""")
private val describeA = rx(
    """^(?:describe yourself|what(?:'s| is) your personality(?: like)?|what are you like|what kind of (?:critter|personality) are you|how would you describe yourself|tell me about your personality)$"""
)

fun parseCharacterAsk(input: String): CharacterAsk? {
    val s = cleanRequest(input).trimEnd('.', '!', '?')
    if (s.isEmpty()) return null
    if (resetA.matches(s)) return CharacterAsk.Reset
    if (describeA.matches(s)) return CharacterAsk.Describe
    return nudges.firstOrNull { it.first.matches(s) }?.second
}

/** How far one ask turns a dial. */
const val NUDGE_STEP = 0.15f

/** How far drift can take a dial from where the owner put it. */
const val DRIFT_REACH = 0.15f

/** Turns a dial by asking. Both where it is and where it drifts around (its anchor) move. Null when already at the end. */
fun nudge(now: Character, anchor: Character, dial: Dial, up: Boolean): Pair<Character, Character>? {
    val step = if (up) NUDGE_STEP else -NUDGE_STEP
    val moved = now.with(dial, now.get(dial) + step)
    if (abs(moved.get(dial) - now.get(dial)) < 0.01f) return null
    return moved to anchor.with(dial, anchor.get(dial) + (moved.get(dial) - now.get(dial)))
}

/** What it says after turning a dial, in the words of the style it ends up with. */
fun nudgeAnswer(dial: Dial, up: Boolean, before: Personality, after: Personality): String {
    val what = when (dial) {
        Dial.Energy -> if (up) "more playful" else "calmer"
        Dial.Wit -> if (up) "drier" else "more earnest"
        Dial.Curiosity -> if (up) "more curious" else "more settled"
    }
    val base = when (after) {
        Personality.Calm -> "Alright. A little $what."
        Personality.Bouncy -> "Okay! ${what.replaceFirstChar { it.uppercase() }} it is!"
        Personality.Dry -> "Fine. ${what.replaceFirstChar { it.uppercase() }}. Don't get used to it."
    }
    val changed = if (after != before) " You'll hear it in how I talk, too: more like ${after.label}." else ""
    return base + changed
}

fun atLimitAnswer(dial: Dial, up: Boolean): String {
    val end = if (up) dial.high.lowercase() else dial.low.lowercase()
    return "I'm already as ${end} as I get on that one."
}

private fun amount(v: Float, low: String, high: String): String = when {
    v >= 0.8f -> "very $high"
    v >= 0.6f -> "fairly $high"
    v > 0.4f -> "somewhere between $low and $high"
    v > 0.2f -> "fairly $low"
    else -> "very $low"
}

/** "I'm fairly calm, fairly earnest and somewhere between content and nosy." */
fun describeCharacter(c: Character): String =
    "I'm ${amount(c.energy, "calm", "bouncy")}, ${amount(c.wit, "earnest", "dry")} and ${amount(c.curiosity, "content", "nosy")}."

/** As a number out of 100, for Controls. */
fun dialPercent(v: Float): Int = (v * 100).toInt().coerceIn(0, 100)

// ---- Drift ----

/** What happened on one day: moments of play on the home screen, and requests asked. */
data class DayUse(val plays: Int, val asks: Int)

/**
 * One day's drift. Lots of play: a little bouncier. A quiet day: a little mellower. Lots of
 * questions: a little more curious. Never more than [DRIFT_REACH] from the [anchor].
 */
fun driftDay(now: Character, anchor: Character, day: DayUse): Character {
    var energy = now.energy
    var curiosity = now.curiosity
    when {
        day.plays >= 15 -> energy += 0.01f
        day.plays <= 2 && day.asks <= 2 -> energy -= 0.005f
    }
    if (day.asks >= 8) curiosity += 0.005f
    fun keep(v: Float, a: Float) = v.coerceIn((a - DRIFT_REACH).coerceAtLeast(0f), (a + DRIFT_REACH).coerceAtMost(1f))
    return Character(keep(energy, anchor.energy), now.wit, keep(curiosity, anchor.curiosity))
}

/** Missed days (the app wasn't opened) count as quiet ones, up to a week. */
const val QUIET_DAYS_COUNTED = 7

/**
 * A line for the history once drift has moved a dial noticeably since [noted], or null.
 * Returns the line and the new point to measure from.
 */
fun driftNote(noted: Character, now: Character): Pair<String, Character>? {
    val e = now.energy - noted.energy
    val c = now.curiosity - noted.curiosity
    return when {
        e >= 0.05f -> "Drifted a little bouncier: lots of play lately." to now
        e <= -0.05f -> "Drifted a little calmer: quiet days lately." to now
        c >= 0.05f -> "Drifted a little more curious: lots of questions lately." to now
        else -> null
    }
}

// ---- History ----

/** One change, and when. */
data class CharacterNote(val at: Long, val text: String)

const val CHARACTER_NOTES_LIMIT = 30

fun addNote(notes: List<CharacterNote>, at: Long, text: String): List<CharacterNote> = (notes + CharacterNote(at, text)).takeLast(CHARACTER_NOTES_LIMIT)

fun askedNote(dial: Dial, up: Boolean): String = "You asked me to be " + when (dial) {
    Dial.Energy -> if (up) "more playful." else "calmer."
    Dial.Wit -> if (up) "drier." else "more earnest."
    Dial.Curiosity -> if (up) "more curious." else "more settled."
}

/** The history as one line per note, newest first, for saving: "at|text". */
fun notesToText(notes: List<CharacterNote>): String = notes.joinToString("\n") { "${it.at}|${it.text.replace('\n', ' ')}" }

fun notesFromText(text: String?): List<CharacterNote> = text.orEmpty().lines().mapNotNull { line ->
    val bar = line.indexOf('|')
    val at = if (bar > 0) line.substring(0, bar).toLongOrNull() else null
    if (at == null) null else CharacterNote(at, line.substring(bar + 1))
}.takeLast(CHARACTER_NOTES_LIMIT)
