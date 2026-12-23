package com.critter.prototype

import android.Manifest
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

// The Android side of routines and rituals (the logic is in Routines.kt). It keeps the routine in
// the critter's encrypted memory, and reads today's calendar only if the owner allowed it.
// Everything here runs on the main thread except firstEventToday().
//
// Two ways of knowing when the owner comes and goes:
// - With notification access on, the critter's listener is running anyway, so it also hears the
//   phone being unlocked and switched off. That's the accurate way (from 0.11).
// - Without it, only its own home screen showing and leaving counts.

object RoutineKeeper {
    private fun zone(): TimeZone = TimeZone.getDefault()

    /** True while the phone's own on/off signals are being heard. */
    @Volatile var phoneSignals = false
        private set

    /** Goes up when a greeting becomes owed, so a home screen already showing can give it. */
    var nudge by mutableIntStateOf(0)
        private set

    /** Goes up when the owner asks to preview the morning greeting from Controls. */
    var preview by mutableIntStateOf(0)
        private set

    /** Shows the morning greeting now, without counting it as today's. */
    fun previewMorning() {
        preview++
    }

    /** The owner's usual day, as learned so far. */
    fun routine(): Routine = learnRoutine(MemoryVault.contents.routine.nights)

    /** Not watching or learning: deep sleep or privacy mode. */
    private fun resting(context: Context): Boolean {
        val prefs = CritterPrefs(context)
        return prefs.deepSleep || prefs.privacyActive()
    }

    /** The critter's home screen is showing. Returns the ritual that's due, if any. */
    fun onReturn(context: Context, quiet: Boolean): Ritual? {
        var ritual: Ritual? = null
        MemoryVault.update(context) { memory ->
            val now = System.currentTimeMillis()
            val comeback = if (phoneSignals) {
                homeShown(memory.routine, now, zone(), quiet)
            } else {
                cameBack(memory.routine, now, zone(), quiet)
            }
            ritual = comeback.ritual
            memory.copy(routine = comeback.memory)
        }
        return ritual
    }

    /** The owner left the critter's home screen. Only counts when the phone's own signals aren't heard. */
    fun onLeave(context: Context) {
        if (phoneSignals) return
        MemoryVault.update(context) { memory ->
            memory.copy(routine = wentAway(memory.routine, System.currentTimeMillis(), zone()))
        }
    }

    private fun phoneTurnedOn(context: Context) {
        if (resting(context)) return
        val before = MemoryVault.load(context).routine
        MemoryVault.update(context) { memory ->
            memory.copy(routine = phoneOn(memory.routine, System.currentTimeMillis(), zone()))
        }
        val after = MemoryVault.contents.routine
        if (after.greetDay != before.greetDay || after.welcomeAt != before.welcomeAt) nudge++
    }

    private fun phoneTurnedOff(context: Context) {
        if (resting(context)) return
        MemoryVault.update(context) { memory ->
            memory.copy(routine = wentAway(memory.routine, System.currentTimeMillis(), zone()))
        }
    }

    private val phoneWatcher = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // The readout on Controls → For testing tells screen on from screen off with these (0.27.2).
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> ReadoutKeeper.screenChanged(context, on = false)
                Intent.ACTION_SCREEN_ON -> ReadoutKeeper.screenChanged(context, on = true)
            }
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> phoneTurnedOff(context)
                Intent.ACTION_USER_PRESENT -> phoneTurnedOn(context)
                Intent.ACTION_SCREEN_ON -> {
                    // With no lock screen there's no "unlocked" signal, so the screen coming on counts.
                    val keyguard = context.getSystemService(KeyguardManager::class.java)
                    if (keyguard == null || !keyguard.isKeyguardLocked) phoneTurnedOn(context)
                }
            }
        }
    }

    /** Called by the notification listener when it starts. Android only sends these to running apps. */
    fun startListening(context: Context) {
        if (phoneSignals) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        try {
            ContextCompat.registerReceiver(context.applicationContext, phoneWatcher, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            phoneSignals = true
            ReadoutKeeper.listenerStarted(context)
        } catch (e: Exception) {
            phoneSignals = false
        }
    }

    fun stopListening(context: Context) {
        if (!phoneSignals) return
        phoneSignals = false
        try {
            context.applicationContext.unregisterReceiver(phoneWatcher)
        } catch (e: Exception) {
            // Already gone.
        }
    }

    /** True, once per evening, when the phone is plugged in at bedtime. Marks it said. */
    fun goodnightNow(context: Context, plugged: Boolean, quiet: Boolean): Boolean {
        var due = false
        MemoryVault.update(context) { memory ->
            val now = System.currentTimeMillis()
            if (bedtimeDue(memory.routine, now, zone(), plugged, quiet)) {
                due = true
                memory.copy(routine = saidGoodnight(memory.routine, now, zone()))
            } else {
                memory
            }
        }
        return due
    }

    fun calendarAllowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * The next thing on today's calendar, like "Dentist at 9:30 AM", or an all-day event, or null.
     * Only read when the owner switched it on. Nothing is kept. Call it off the main thread.
     */
    fun firstEventToday(context: Context): String? {
        if (!CritterPrefs(context).calendarInGreeting || !calendarAllowed(context)) return null
        return try {
            val now = System.currentTimeMillis()
            val endOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
            }.timeInMillis
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
                ContentUris.appendId(it, now)
                ContentUris.appendId(it, endOfDay)
            }.build()
            val columns = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
            )
            context.contentResolver.query(uri, columns, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { rows ->
                var allDay: String? = null
                while (rows.moveToNext()) {
                    val title = (rows.getString(0)?.trim().orEmpty()).ifEmpty { "an event" }.take(60)
                    val begin = rows.getLong(1)
                    val end = rows.getLong(2)
                    if (rows.getInt(3) == 1) {
                        if (allDay == null) allDay = "$title today"
                        continue
                    }
                    if (end <= now) continue
                    return if (begin <= now) "$title, happening now" else "$title at ${DateFormat.getTimeFormat(context).format(Date(begin))}"
                }
                allDay
            }
        } catch (e: Exception) {
            null
        }
    }
}
