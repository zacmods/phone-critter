package com.critter.prototype

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The Daily rituals section in Controls: the on/off switch, the calendar option, and what it has learned. */
@Composable
fun RitualsSection(critterName: String, onPreview: (() -> Unit)? = null) {
    val context = LocalContext.current
    val prefs = remember { CritterPrefs(context.applicationContext) }
    var ritualsOn by remember { mutableStateOf(prefs.ritualsOn) }
    var calendarOn by remember { mutableStateOf(prefs.calendarInGreeting && RoutineKeeper.calendarAllowed(context)) }
    var message by remember { mutableStateOf<String?>(null) }

    val askCalendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        prefs.calendarInGreeting = granted
        calendarOn = granted
        message = if (granted) null else "Calendar access wasn't allowed, so the greeting leaves it out."
    }

    Text("Daily rituals", style = MaterialTheme.typography.titleMedium)
    Text(
        "$critterName greets you the first time you come to it in the morning, says goodnight when you plug in " +
            "at bedtime, and says hello when you've been away a couple of hours. Each happens at most once a day, " +
            "never during Let me be or privacy mode.",
        style = MaterialTheme.typography.bodySmall,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Rituals", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = ritualsOn, onCheckedChange = {
            ritualsOn = it
            prefs.ritualsOn = it
        })
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Mention my first event", style = MaterialTheme.typography.bodyLarge)
            Text(
                "The morning greeting includes the next thing on today's calendar. It reads only today's events, " +
                    "only for the greeting, and keeps nothing.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = calendarOn, onCheckedChange = { on ->
            message = null
            if (!on) {
                prefs.calendarInGreeting = false
                calendarOn = false
            } else if (RoutineKeeper.calendarAllowed(context)) {
                prefs.calendarInGreeting = true
                calendarOn = true
            } else {
                askCalendar.launch(Manifest.permission.READ_CALENDAR)
            }
        })
    }
    Text(
        describeRoutine(MemoryVault.contents.routine) +
            if (RoutineKeeper.routine().learned) "" else
                " Until then it assumes you settle down around ${clockText(DEFAULT_BED_MINUTE)} and get up around ${clockText(DEFAULT_WAKE_MINUTE)}.",
        style = MaterialTheme.typography.bodySmall,
    )
    // The preview is on Controls → For testing (0.27.1); pass onPreview to show it here too.
    if (onPreview != null) TextButton(onClick = onPreview) { Text("Preview the morning greeting") }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

/**
 * Every app sorted as Important or Hold back, with the same three choices as in the pile,
 * so a setting can be changed when there's nothing from that app in the pile.
 */
@Composable
fun SortedAppsList() {
    val context = LocalContext.current
    var changes by remember { mutableIntStateOf(0) }
    val sorted = remember(changes) {
        NotificationShelf.sortedApps(context)
            .map { (packageName, level) -> Triple(packageName, appLabelFor(context, packageName), level) }
            .sortedBy { it.second.lowercase() }
    }
    if (sorted.isEmpty()) {
        Text(
            "No apps sorted yet. To mark an app Important or Hold back, use the buttons on any of its notifications in the pile.",
            style = MaterialTheme.typography.bodySmall,
        )
        return
    }
    Text("Apps you've sorted", style = MaterialTheme.typography.bodyLarge)
    val snug = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
    for ((packageName, label, current) in sorted) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (level in NoticeLevel.entries) {
                val choose = {
                    NotificationShelf.changeLevel(context, packageName, level)
                    changes += 1
                }
                if (level == current) {
                    Button(onClick = choose, contentPadding = snug) { Text(level.label) }
                } else {
                    OutlinedButton(onClick = choose, contentPadding = snug) { Text(level.label) }
                }
            }
        }
    }
    Text(
        "Setting an app back to Normal takes it off this list.",
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun appLabelFor(context: android.content.Context, packageName: String): String =
    try {
        val manager = context.packageManager
        manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
    } catch (e: Exception) {
        packageName
    }

/**
 * Controls → Notifications: the people the owner asked it to listen out for (0.28), each with a way
 * to take them off. They're added by asking: "let me know when Mom texts".
 */
@Composable
fun WatchesList() {
    val context = LocalContext.current
    MemoryVault.load(context)
    val watches = liveWatches(MemoryVault.contents.watches, System.currentTimeMillis())
    Text("People it listens out for", style = MaterialTheme.typography.bodyLarge)
    if (watches.isEmpty()) {
        Text(
            "Nobody yet. Ask it \u201Clet me know when Mom texts\u201D (once), or \u201Calways tell me when Dad texts\u201D, " +
                "which works even for apps it holds back. It says who, never what they wrote, and names nobody while the phone is locked.",
            style = MaterialTheme.typography.bodySmall,
        )
        return
    }
    val day = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
    val snug = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
    for (watch in watches) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                watchLineForControls(watch) { day.format(java.util.Date(it)) },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { MemoryVault.update(context) { it.copy(watches = removeWatch(it.watches, watch.who).first) } },
                contentPadding = snug,
            ) { Text("Remove") }
        }
    }
}
