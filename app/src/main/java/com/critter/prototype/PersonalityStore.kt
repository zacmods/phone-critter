package com.critter.prototype

import android.content.Context

/**
 * Its personality, kept in its own small file, apart from the settings and the fetch brain.
 * From 0.31 that's three dials (Character.kt), where the owner put them (the anchor drift stays near),
 * today's use for drift, and a short history. The style is whichever is nearest the dials; picking a
 * style puts the dials at its preset. Like everything else, it stays on the phone and out of cloud backups.
 */
class PersonalityStore(context: Context) {
    private val prefs = context.getSharedPreferences("critter_personality", Context.MODE_PRIVATE)

    /** The style it words things in: the one nearest its dials. Setting it puts the dials at that style. */
    var style: Personality
        get() = character.style()
        set(value) {
            val preset = presetOf(value)
            character = preset
            anchor = preset
            noted = preset
            note("You picked ${value.label}.")
            prefs.edit().putString("style", value.id).apply()
        }

    /** The style picked last, before any asking or drift. An install from before 0.31 has only this. */
    val picked: Personality get() = Personality.byId(prefs.getString("style", null))

    private fun read(prefix: String, fallback: Character): Character {
        if (!prefs.contains("${prefix}energy")) return fallback
        return Character(
            prefs.getFloat("${prefix}energy", fallback.energy),
            prefs.getFloat("${prefix}wit", fallback.wit),
            prefs.getFloat("${prefix}curiosity", fallback.curiosity),
        ).clamped()
    }

    private fun write(prefix: String, c: Character) {
        prefs.edit().putFloat("${prefix}energy", c.energy).putFloat("${prefix}wit", c.wit).putFloat("${prefix}curiosity", c.curiosity).apply()
    }

    var character: Character
        get() = read("", presetOf(picked))
        set(value) = write("", value.clamped())

    /** Where the owner put the dials: drift stays within DRIFT_REACH of here. */
    var anchor: Character
        get() = read("anchor_", presetOf(picked))
        set(value) = write("anchor_", value.clamped())

    /** Where drift was last written in the history, so the next note comes once it's moved enough. */
    private var noted: Character
        get() = read("noted_", character)
        set(value) = write("noted_", value)

    val history: List<CharacterNote> get() = notesFromText(prefs.getString("history", null))

    fun note(text: String, at: Long = System.currentTimeMillis()) {
        prefs.edit().putString("history", notesToText(addNote(history, at, text))).apply()
    }

    /** Turns a dial by asking. False when it's already at the end. */
    fun nudge(dial: Dial, up: Boolean): Boolean {
        val (now, anchorNow) = nudge(character, anchor, dial, up) ?: return false
        character = now
        anchor = anchorNow
        noted = now
        note(askedNote(dial, up))
        return true
    }

    /** Back to the style picked last. */
    fun reset() {
        val preset = presetOf(picked)
        character = preset
        anchor = preset
        noted = preset
        note("Back to ${picked.label}, as you asked.")
    }

    // ---- Today's use, and drift once a day ----

    private val playGapMillis = 20_000L

    /** A touch on the home screen. Counted at most once every 20 seconds, as one moment of play. */
    fun notePlay(now: Long = System.currentTimeMillis()) {
        if (now - prefs.getLong("last_play", 0L) < playGapMillis) return
        rollDay(now)
        prefs.edit().putLong("last_play", now).putInt("plays", prefs.getInt("plays", 0) + 1).apply()
    }

    /** A request asked in the ask bar. */
    fun noteAsk(now: Long = System.currentTimeMillis()) {
        rollDay(now)
        prefs.edit().putInt("asks", prefs.getInt("asks", 0) + 1).apply()
    }

    /**
     * On a new day, the last day's use drifts the dials, then each missed day counts as a quiet one
     * (up to a week). Called on every touch and ask, and when the home screen comes back.
     */
    fun rollDay(now: Long = System.currentTimeMillis()) {
        val today = (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
        val day = prefs.getLong("use_day", -1L)
        if (day == today) return
        if (day >= 0) {
            var c = driftDay(character, anchor, DayUse(prefs.getInt("plays", 0), prefs.getInt("asks", 0)))
            val missed = (today - day - 1).coerceIn(0L, QUIET_DAYS_COUNTED.toLong()).toInt()
            repeat(missed) { c = driftDay(c, anchor, DayUse(0, 0)) }
            character = c
            driftNote(noted, c)?.let { (line, at) ->
                note(line, now)
                noted = at
            }
        }
        prefs.edit().putLong("use_day", today).putInt("plays", 0).putInt("asks", 0).apply()
    }
}
