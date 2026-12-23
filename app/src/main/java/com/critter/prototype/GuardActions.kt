package com.critter.prototype

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.Connection
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

// The guard dog's hands: screening incoming calls and looking over installed apps.
// Everything here stays on the phone.

// ---- Calls ----

/**
 * Android asks this about a call before the phone rings, but only once the user has made
 * Critter the phone's call screening app. Android skips it for callers in the user's
 * contacts, unless the critter has been allowed to see contacts.
 *
 * It must always answer, and quickly, or Android gives up and lets the call ring.
 */
class CritterCallScreener : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        var silence = false
        try {
            val prefs = CritterPrefs(this)
            val incoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
            // In deep sleep or privacy mode the critter isn't looking: calls behave as they would without it.
            if (incoming && !prefs.deepSleep && !prefs.privacyActive()) {
                val number = callDetails.handle?.schemeSpecificPart
                val name = if (number.isNullOrBlank()) null else contactNameFor(this, number)
                val faked = Build.VERSION.SDK_INT >= 30 &&
                    callDetails.callerNumberVerificationStatus == Connection.VERIFICATION_STATUS_FAILED
                val verdict = judgeCall(number, name, faked)
                silence = shouldSilence(verdict, prefs.silenceUnknownCallers)
                val call = CallShelf.screened(number.orEmpty(), name, verdict, silence)
                // A faked number is worth a warning the owner sees over the call screen.
                fakedCallWarning(call, prefs.name)?.let { WarningPost.post(this, it) }
            }
        } catch (e: Exception) {
            // If anything goes wrong, never interfere with the call.
            silence = false
        }
        // Silencing stops the ringing only. The call still shows on screen and in the call log.
        respondToCall(callDetails, CallResponse.Builder().setSilenceCall(silence).build())
    }
}

/** The name saved for [number], or null if it isn't a contact or the critter can't see contacts. */
private fun contactNameFor(context: Context, number: String): String? {
    if (!hasContactsPermission(context)) return null
    return try {
        val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        context.contentResolver.query(lookup, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    } catch (e: Exception) {
        null
    }
}

/** The calls the critter has checked recently. Kept in memory only. */
object CallShelf {
    private const val KEEP = 20

    private val recentState = MutableStateFlow<List<ScreenedCall>>(emptyList())
    val recent: StateFlow<List<ScreenedCall>> = recentState

    private val latestState = MutableStateFlow<ScreenedCall?>(null)
    val latest: StateFlow<ScreenedCall?> = latestState

    private var count = 0

    fun screened(number: String, name: String?, verdict: CallVerdict, silenced: Boolean): ScreenedCall {
        count++
        val call = ScreenedCall(count, number, name, verdict, silenced, System.currentTimeMillis())
        recentState.value = (listOf(call) + recentState.value).take(KEEP)
        latestState.value = call
        return call
    }
}

private fun roles(context: Context): RoleManager? = context.getSystemService(RoleManager::class.java)

/** True once the user has made Critter the phone's call screening app. */
fun isCallScreeningOn(context: Context): Boolean =
    try {
        roles(context)?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
    } catch (e: Exception) {
        false
    }

/** Android's own "make this your call screening app?" question, or null if this phone doesn't offer it. */
fun callScreeningRequest(context: Context): Intent? =
    try {
        val manager = roles(context)
        if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        } else {
            null
        }
    } catch (e: Exception) {
        null
    }

/** The Settings page where the user can hand call screening back to another app. */
fun openDefaultAppsSettings(context: Context): Boolean =
    startActivitySafely(context, Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))

// ---- Apps ----

/** Apps the user has switched on as accessibility services, which can read and control the screen. */
private fun accessibilityPackages(context: Context): Set<String> =
    try {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).orEmpty()
            .mapNotNull { it.resolveInfo?.serviceInfo?.packageName }
            .toSet()
    } catch (e: Exception) {
        emptySet()
    }

/** Apps the user has given notification access to. */
private fun notificationAccessPackages(context: Context): Set<String> =
    try {
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
            .split(':')
            .mapNotNull { ComponentName.unflattenFromString(it)?.packageName }
            .toSet()
    } catch (e: Exception) {
        emptySet()
    }

/**
 * Looks at what each app is currently allowed to do. Skips apps that came with the phone
 * and the critter itself. Slow-ish, so call it off the main thread.
 */
fun auditApps(context: Context, apps: List<AppTarget>): List<AppAudit> {
    val manager = context.packageManager
    val accessibility = accessibilityPackages(context)
    val notifications = notificationAccessPackages(context)
    val out = ArrayList<AppAudit>()

    for (app in apps.distinctBy { it.packageName }) {
        if (app.packageName == context.packageName) continue
        val info: PackageInfo = try {
            manager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        } catch (e: Exception) {
            continue
        }
        val flags = info.applicationInfo?.flags ?: 0
        if (flags and ApplicationInfo.FLAG_SYSTEM != 0) continue

        val access = HashSet<Sensitive>()
        var online = false
        val requested = info.requestedPermissions
        val granted = info.requestedPermissionsFlags
        if (requested != null && granted != null) {
            for (i in requested.indices) {
                val allowed = i < granted.size && granted[i] and PackageInfo.REQUESTED_PERMISSION_GRANTED != 0
                if (allowed) sensitiveFor(requested[i])?.let { access += it }
            }
            // Any app that asks for internet access gets it; Android doesn't let the user say no.
            online = requested.any { it == "android.permission.INTERNET" }
        }
        if (app.packageName in accessibility) access += Sensitive.Accessibility
        if (app.packageName in notifications) access += Sensitive.NotificationAccess
        out += AppAudit(app.label, app.packageName, access, online)
    }
    return out
}

/** Opens Android's own page for one app, where its permissions can be changed. */
fun openAppSettings(context: Context, packageName: String): Boolean =
    startActivitySafely(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
