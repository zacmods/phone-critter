package com.critter.prototype

import android.content.Context

/**
 * Where the critter's personality is kept: its own small file, apart from the settings (CritterPrefs)
 * and from the fetch brain, which never sees it. For now it holds the style the owner picked. Later
 * it will hold how that style has drifted with use, so a reset can clear this file and nothing else.
 * Like everything else, it stays on the phone and out of cloud backups.
 */
class PersonalityStore(context: Context) {
    private val prefs = context.getSharedPreferences("critter_personality", Context.MODE_PRIVATE)

    var style: Personality
        get() = Personality.byId(prefs.getString("style", null))
        set(value) = prefs.edit().putString("style", value.id).apply()
}
