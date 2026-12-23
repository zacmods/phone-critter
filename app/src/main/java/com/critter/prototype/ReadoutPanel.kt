package com.critter.prototype

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** "Nov 25, 9:40 PM", in the phone's 12 or 24 hour style. */
private fun stamp(context: Context, millis: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis)) + ", " +
        DateFormat.getTimeFormat(context).format(Date(millis))

/** Is Critter left out of Android's battery saving ("Unrestricted" on a Samsung)? Null if the phone won't say. */
private fun unrestricted(context: Context): Boolean? = try {
    context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName)
} catch (e: RuntimeException) {
    null
}

/** How notification access stands right now (0.27.3). */
fun accessNow(context: Context): List<String> {
    val lines = ArrayList<String>()
    val on = isNotificationAccessOn(context)
    lines += if (on) "Notification access is on in Settings." else "Notification access is off in Settings."
    if (on) lines += if (RoutineKeeper.phoneSignals) "It's running right now." else "It isn't running right now: Android has stopped it."
    lines += when (unrestricted(context)) {
        true -> "Battery: Unrestricted, so Android shouldn't stop it."
        false -> "Battery: not Unrestricted, so Android may stop it in the background."
        null -> "Battery: the phone didn't say."
    }
    return lines
}

/** The readout as text to paste into a message, with the phone it came from. */
fun readoutText(context: Context): String =
    "Critter $PROTOTYPE_VERSION readout, ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}\n" +
        describeReadout(ReadoutKeeper.readout) { stamp(context, it) }.joinToString("\n") + "\n" +
        describeTour(ReadoutKeeper.readout, SmoothnessTour.bodies.size) { stamp(context, it) }.joinToString("\n") +
        "\nRight now\n" + accessNow(context).joinToString("\n") +
        "\nWhy it stopped\n" + describeStops(recentStops(context)) { stamp(context, it) }.joinToString("\n")

/** Opens Critter's page in Android's settings, where Battery can be set to Unrestricted. */
private fun openAppSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Controls → For testing → Battery and smoothness (0.27.1). */
@Composable
fun ReadoutSection() {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    var confirming by remember { mutableStateOf(false) }
    // Up to date while this is open.
    LaunchedEffect(Unit) {
        while (true) {
            ReadoutKeeper.refresh(context)
            delay(5_000L)
        }
    }

    Text("Battery and smoothness", style = MaterialTheme.typography.titleMedium)
    Text(
        "Counted only while the critter's screen is up, so counting costs nothing the rest of the time. " +
            "Other apps are split into screen on and screen off while notification access is on. " +
            "Use the phone normally for a day or two, then copy this and send it to Claude.",
        style = MaterialTheme.typography.bodySmall,
    )
    val shown = describeReadout(ReadoutKeeper.readout) { stamp(context, it) } +
        describeTour(ReadoutKeeper.readout, SmoothnessTour.bodies.size) { stamp(context, it) }
    for (line in shown) {
        if (line in READOUT_HEADINGS) {
            Text(line, style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(line, style = MaterialTheme.typography.bodySmall)
        }
    }
    Text("Right now", style = MaterialTheme.typography.bodyLarge)
    for (line in accessNow(context)) Text(line, style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = { openAppSettings(context) }) { Text("Open Critter's app settings") }
    Text("Why it stopped", style = MaterialTheme.typography.bodyLarge)
    val stops = remember { recentStops(context) }
    for (line in describeStops(stops) { stamp(context, it) }) Text(line, style = MaterialTheme.typography.bodySmall)
    Text(
        "There, Battery → Unrestricted keeps Android from stopping the critter in the background. " +
            "It may use a little more battery; the readout will show how much.",
        style = MaterialTheme.typography.bodySmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            ReadoutKeeper.refresh(context)
            val clip = context.getSystemService(ClipboardManager::class.java)
            clip?.setPrimaryClip(ClipData.newPlainText("Critter readout", readoutText(context)))
            copied = clip != null
        }) { Text("Copy the numbers") }
        TextButton(onClick = { confirming = true }) { Text("Start over") }
    }
    if (copied) Text("Copied. Paste it into a message.", style = MaterialTheme.typography.bodySmall)
    if (confirming) {
        Text("Clear these numbers and start counting from now?", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                ReadoutKeeper.reset(context)
                confirming = false
                copied = false
            }) { Text("Yes, start over") }
            TextButton(onClick = { confirming = false }) { Text("Keep them") }
        }
    }
}
