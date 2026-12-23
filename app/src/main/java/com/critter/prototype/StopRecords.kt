package com.critter.prototype

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build

// Android's own records of why the app stopped (Android 11 and later), for the brain's safety net (0.27.4)
// and Controls → For testing (0.27.5).

/** What one of Android's stop reasons means, in a few words. */
fun exitReasonWords(reason: Int): String = when (reason) {
    ApplicationExitInfo.REASON_CRASH -> "the app crashed"
    ApplicationExitInfo.REASON_CRASH_NATIVE -> "the app crashed in native code, where the brain runs"
    ApplicationExitInfo.REASON_ANR -> "the app stopped responding"
    ApplicationExitInfo.REASON_LOW_MEMORY -> "Android needed the memory"
    ApplicationExitInfo.REASON_USER_REQUESTED, ApplicationExitInfo.REASON_USER_STOPPED -> "it was closed or force-stopped"
    ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "the app was updated"
    ApplicationExitInfo.REASON_EXIT_SELF -> "the app closed itself"
    ApplicationExitInfo.REASON_FREEZER -> "Android froze it, then stopped it"
    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "Android said it used too much"
    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "a permission changed"
    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "something it depends on stopped"
    ApplicationExitInfo.REASON_SIGNALED -> "Android sent it a stop signal"
    else -> "Android stopped it, giving no reason"
}

/** Android's last [max] records of the app stopping, newest first; empty before Android 11. */
fun recentExits(context: Context, max: Int = 16): List<ApplicationExitInfo> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
    return try {
        context.getSystemService(ActivityManager::class.java)?.getHistoricalProcessExitReasons(null, 0, max) ?: emptyList()
    } catch (e: RuntimeException) {
        emptyList()
    }
}

/** Whether the critter was on screen when Android stopped the app. */
fun ApplicationExitInfo.wasOnScreen(): Boolean = importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE

/** The records in a form the readout can describe. */
fun recentStops(context: Context): List<StopInfo> =
    recentExits(context).map { StopInfo(it.timestamp, exitReasonWords(it.reason), it.wasOnScreen(), it.rss) }
