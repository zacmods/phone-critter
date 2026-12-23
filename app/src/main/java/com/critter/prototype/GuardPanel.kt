package com.critter.prototype

import android.Manifest
import android.os.Build
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date

// The guard dog's panel: call screening and the app check-up.

/** How many flagged apps and recent calls to list. */
private const val MAX_APPS_SHOWN = 12
private const val MAX_CALLS_SHOWN = 5

/** [checkNow] runs the app check-up as soon as the panel opens, for "check my apps". */
@Composable
fun GuardPanel(brain: CritterBrain, apps: List<AppEntry>?, checkNow: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val targets = remember(apps) { apps.orEmpty().map { it.target } }
    val icons = remember(apps) { apps.orEmpty().associate { it.target.packageName to it.icon } }

    // Calls
    var screening by remember { mutableStateOf(isCallScreeningOn(context)) }
    var seesContacts by remember { mutableStateOf(hasContactsPermission(context)) }
    val calls by CallShelf.recent.collectAsState()
    WhileOnScreen(key = Unit) {
        screening = isCallScreeningOn(context)
        seesContacts = hasContactsPermission(context)
    }
    val askToScreen = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        screening = isCallScreeningOn(context)
    }
    val askForContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        seesContacts = granted
    }

    // Warnings outside the home screen
    val prefs = remember { CritterPrefs(context.applicationContext) }
    var warnAnywhere by remember { mutableStateOf(prefs.warnAnywhere) }
    var warningsAllowed by remember { mutableStateOf(WarningPost.allowed(context)) }
    WhileOnScreen(key = "warnings") { warningsAllowed = WarningPost.allowed(context) }
    val askToNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        warningsAllowed = WarningPost.allowed(context)
    }

    // Apps
    var checking by remember { mutableStateOf(false) }
    var checkedCount by remember { mutableIntStateOf(0) }
    var flagged by remember { mutableStateOf<List<AppAudit>?>(null) }

    fun checkApps() {
        if (checking) return
        checking = true
        scope.launch {
            val all = withContext(Dispatchers.IO) { auditApps(context, targets) }
            checkedCount = all.size
            flagged = worthALook(all)
            checking = false
        }
    }
    // Wait for the app list before checking, so "check my apps" never checks an empty list.
    LaunchedEffect(checkNow, apps != null) {
        if (checkNow && apps != null && flagged == null) checkApps()
    }

    BackHandler(onBack = onClose)

    // Dimmed backdrop: tap outside the panel to close it.
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .systemBarsPadding()
                .padding(12.dp)
                .pointerInput(Unit) { detectTapGestures { } }, // taps on the panel don't close it
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Guard dog", style = MaterialTheme.typography.titleLarge)

                // ---- Calls ----
                Text("Calls", style = MaterialTheme.typography.titleMedium)
                if (!screening) {
                    Text(
                        "Lets the critter look at who's calling before the phone rings, and warn you about " +
                            "callers you don't know. It sees the number only, never the call itself.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = {
                            val request = callScreeningRequest(context)
                            if (request == null) {
                                Toast.makeText(context, "This phone doesn't offer call screening.", Toast.LENGTH_SHORT).show()
                            } else {
                                try {
                                    askToScreen.launch(request)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "I couldn't open that request.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    ) { Text("Let it screen calls") }
                } else {
                    Text(
                        "On. The critter checks callers before the phone rings.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Silence callers I don't know", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Calls from numbers that aren't in your contacts won't ring. They still " +
                                    "show on screen and in your call log.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = brain.silenceUnknownCallers,
                            onCheckedChange = { brain.changeSilenceUnknown(it) },
                        )
                    }
                    if (!seesContacts) {
                        Text(
                            "Android only shows the critter callers who aren't in your contacts. Let it see " +
                                "your contacts and it can also greet the people you know.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = { askForContacts.launch(Manifest.permission.READ_CONTACTS) }) {
                            Text("Allow contacts")
                        }
                    }
                    if (calls.isNotEmpty()) {
                        Text("Recent calls it checked", style = MaterialTheme.typography.bodyLarge)
                        for (call in calls.take(MAX_CALLS_SHOWN)) {
                            val time = DateFormat.getTimeFormat(context).format(Date(call.time))
                            Text("$time · ${callSummary(call)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    TextButton(onClick = { openDefaultAppsSettings(context) }) { Text("Change in Settings") }
                }

                HorizontalDivider()

                // ---- Warnings ----
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Warn me anywhere", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "When a message or a caller smells off, the critter shows a warning on top of " +
                                "whatever app you're in. It uses notifications for warnings and nothing else.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = warnAnywhere,
                        onCheckedChange = { on ->
                            warnAnywhere = on
                            prefs.warnAnywhere = on
                            if (!on) {
                                WarningPost.cancelAll(context)
                            } else if (!warningsAllowed && Build.VERSION.SDK_INT >= 33) {
                                // Android 13 and later ask the owner before an app may show notifications.
                                try {
                                    askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } catch (e: Exception) {
                                    WarningPost.openSettings(context)
                                }
                            }
                        },
                    )
                }
                if (warnAnywhere && !warningsAllowed) {
                    Text(
                        "Android is blocking Critter's notifications, so warnings can't show yet.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = { WarningPost.openSettings(context) }) { Text("Open notification settings") }
                } else if (warnAnywhere) {
                    Text(
                        "On. Messages need notification access (in Controls); callers need call screening (above).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(
                        onClick = {
                            if (!WarningPost.post(context, testWarning(brain.name))) {
                                Toast.makeText(context, "I couldn't show a warning.", Toast.LENGTH_SHORT).show()
                            }
                        },
                    ) { Text("Show me a test warning") }
                }

                HorizontalDivider()

                // ---- Apps ----
                Text("Apps", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Looks at what each app you've installed is allowed to do. Having access isn't proof of " +
                        "anything bad. It's worth checking that each one makes sense.",
                    style = MaterialTheme.typography.bodySmall,
                )
                val found = flagged
                Button(onClick = { checkApps() }, enabled = !checking && apps != null) {
                    Text(if (found == null) "Check my apps" else "Check again")
                }
                if (checking) {
                    Text("Sniffing around...", style = MaterialTheme.typography.bodyMedium)
                } else if (found != null) {
                    Text(
                        auditSummary(checkedCount, found.size, found.count { it.online }),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    for (audit in found.take(MAX_APPS_SHOWN)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val icon = icons[audit.packageName]
                            if (icon != null) {
                                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(audit.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Can " + audit.canDo.joinToString(", ") + ". " + audit.reach,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            TextButton(onClick = { openAppSettings(context, audit.packageName) }) { Text("Review") }
                        }
                    }
                    if (found.size > MAX_APPS_SHOWN) {
                        Text(
                            "And ${found.size - MAX_APPS_SHOWN} more.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Done") }
            }
        }
    }
}
