package com.critter.prototype

import android.content.Context

// The safety net for a home screen app.
//
// A home screen that crashes every time it opens is a serious problem: the owner lands
// on the crash again and again. So the critter counts its own crashes. Two in a row
// and it starts switched off (deep sleep), where the screen is as plain as it gets,
// with the app list and the way back to the phone's normal home screen still there.

object CrashGuard {
    private const val PREFS = "critter"
    private const val COUNT = "crash_count"
    private const val LAST = "last_crash_at"
    private const val NOTICE = "crash_notice"
    private var installed = false

    /** Call once at startup, before anything is drawn. Returns true if it started in safe mode. */
    fun install(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        if (!installed) {
            installed = true
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, error ->
                try {
                    // commit(), not apply(): the app is about to die, so this must be saved right now.
                    prefs.edit()
                        .putInt(COUNT, prefs.getInt(COUNT, 0) + 1)
                        .putLong(LAST, System.currentTimeMillis())
                        .commit()
                } catch (e: Throwable) {
                    // Nothing more can be done here.
                }
                previous?.uncaughtException(thread, error)
            }
        }

        val safe = shouldStartSafely(prefs.getInt(COUNT, 0), prefs.getLong(LAST, 0L), System.currentTimeMillis())
        if (safe) {
            prefs.edit()
                .putBoolean("deep_sleep", true)
                .putBoolean(NOTICE, true)
                .putInt(COUNT, 0)
                .commit()
        }
        return safe
    }

    /** Call after the critter has run for a while without trouble. */
    fun markHealthy(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt(COUNT, 0).apply()
    }

    /** True when the critter put itself to sleep after crashing, and the owner hasn't woken it since. */
    fun hasNotice(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(NOTICE, false)

    fun clearNotice(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(NOTICE, false).apply()
    }
}
