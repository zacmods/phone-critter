package com.critter.prototype

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

// The brain's corner of the Controls panel: add or remove the brain file, switch it on or off,
// and a test box that shows exactly what the brain understood, without doing anything.

/** The size of a file the owner picked, or 0 if the phone doesn't say. */
private fun pickedFileSize(context: Context, uri: Uri): Long =
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
        } ?: 0L
    } catch (e: Exception) {
        0L
    }

/** The name of a file the owner picked, or null if the phone doesn't say. */
private fun pickedFileName(context: Context, uri: Uri): String? =
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getString(0) else null
        }
    } catch (e: Exception) {
        null
    }

private fun seconds(millis: Long): String = String.format(Locale.US, "%.1f", millis / 1000.0)

/**
 * Controls → Brain (AI), for the person using the phone: what it is, and on or off. Adding or changing the
 * brain file, and testing it, are on Controls → For testing (BrainSection, below).
 */
@Composable
fun BrainBasics() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { BrainModel.refresh(context) }
    val state = BrainModel.state
    Text("Brain (AI)", style = MaterialTheme.typography.titleMedium)
    Text(
        "A small AI model that runs on this phone, never online. When the usual rules don't " +
            "understand a request, the brain works out what you meant. It doesn't remember anything.",
        style = MaterialTheme.typography.bodySmall,
    )
    if (state == BrainState.NoFile) {
        Text(
            "There's no brain on this phone yet, so it understands the usual ways of asking only. " +
                "The brain file is added on Controls → For testing.",
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    Text(BrainModel.describe(context), style = MaterialTheme.typography.bodyMedium)
    BrainModel.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    if (state != BrainState.Copying) {
        var on by remember { mutableStateOf(CritterPrefs(context).brainOn) }
        SwitchRow("Use the brain", "Off: it understands the usual ways of asking only.", on) {
            BrainModel.switchOn(context, it)
            on = it
        }
    }
}

@Composable
fun BrainSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var copyPercent by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var testText by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }
    var speedText by remember { mutableStateOf(CritterPrefs(context).speedResults) }
    // Bumped when the owner changes the action list, so the panel redraws with it.
    var wordingTick by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) { BrainModel.refresh(context) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                copyPercent = 0
                message = null
                testResult = null
                val problem = withContext(Dispatchers.IO) {
                    val size = pickedFileSize(context, uri)
                    val name = pickedFileName(context, uri)
                    BrainModel.importFile(context, uri, size, name) { percent -> copyPercent = percent }
                }
                copyPercent = null
                message = problem ?: "Brain file copied in. You can delete the copy in Downloads now."
            }
        }
    }

    fun runOne(ask: String) {
        if (ask.isBlank() || testing) return
        testing = true
        testResult = "Thinking..."
        scope.launch {
            val answer = withContext(Dispatchers.IO) { BrainModel.understand(context, ask.trim()) }
            testing = false
            testResult = if (answer == null) {
                BrainModel.note ?: "The brain isn't available right now."
            } else {
                val doing = answer.request?.let { describeRequest(it) } ?: "Nothing it can do"
                "It heard: ${answer.heard}\nThe critter would: $doing\nThinking took ${seconds(answer.millis)} s"
            }
        }
    }

    fun showWhatItSees(ask: String) {
        if (testing) return
        testing = true
        testResult = "Looking..."
        val request = ask.trim().ifEmpty { "Play some music on Spotify" }
        scope.launch {
            val rendered = withContext(Dispatchers.IO) { BrainModel.showPrompt(context, request) }
            testing = false
            testResult = promptVerdict(rendered) + "\n\nWhat it's shown for \"$request\":\n\n" + rendered
        }
    }

    fun runSpeedTest() {
        if (testing) return
        testing = true
        testResult = null
        speedText = "Starting the speed test. It takes a minute or two; keep this screen open."
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                BrainModel.speedTest(context) { line -> speedText = line }
            }
            testing = false
            speedText = result
        }
    }

    fun runExamples() {
        if (testing) return
        testing = true
        scope.launch {
            var right = 0
            var tried = 0
            var totalMillis = 0L
            val misses = ArrayList<String>()
            val practice = practiceFor(BrainModel.wording(context))
            for ((index, example) in practice.withIndex()) {
                testResult = "Trying ${index + 1} of ${practice.size}..."
                val answer = withContext(Dispatchers.IO) { BrainModel.understand(context, example.ask) }
                if (answer == null) {
                    misses += "Stopped early: ${BrainModel.note ?: "the brain isn't available."}"
                    break
                }
                tried++
                totalMillis += answer.millis
                if (brainGotItRight(answer.request, example.wanted)) right++ else misses += "\"${example.ask}\"  →  ${answer.heard}"
            }
            testing = false
            testResult = examplesSummary(right, tried, totalMillis) +
                if (misses.isEmpty()) "" else "\n\nMissed:\n" + misses.joinToString("\n")
        }
    }

    val state = BrainModel.state
    val hasFile = state != BrainState.NoFile
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("The brain file", style = MaterialTheme.typography.titleMedium)
        Text(
            "Adding, checking and testing the brain. Switching it on or off is also on Controls → Brain (AI).",
            style = MaterialTheme.typography.bodySmall,
        )
        CritterPrefs(context).brainLastStop?.let { Text("Last stop: $it", style = MaterialTheme.typography.bodySmall) }
        Text(BrainModel.describe(context), style = MaterialTheme.typography.bodyMedium)
        BrainModel.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (hasFile) {
            Text(
                "This brain file was trained on ${wordingTick.let { BrainModel.wording(context) }.label}. " +
                    "It runs on the ${BrainModel.currentSetting(context).label}.",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(describeStats(BrainModel.stats), style = MaterialTheme.typography.bodySmall)
            val pickedAs = CritterPrefs(context).brainFileName
            Text(
                (if (pickedAs != null) "The phone called the file \"$pickedAs\". " else "") +
                    "If the list is wrong, pick the one it learned:",
                style = MaterialTheme.typography.bodySmall,
            )
            val current = wordingTick.let { BrainModel.wording(context) }
            // 0.25: say so when the list doesn't match the file's name.
            wordingWarning(pickedAs, current)?.let {
                Text("⚠ $it", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFB74D))
            }
            if (pickedAs == null) {
                Text(
                    "This file was picked before 0.24.1, so its name wasn't kept. Choosing it again lets the critter check the list for you.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (w in listOf(BrainWording.V3, BrainWording.Short, BrainWording.Original)) {
                    val label = wordingButton(w)
                    if (w == current) {
                        Button(onClick = {}, enabled = !testing && copyPercent == null) { Text("$label ✓") }
                    } else {
                        OutlinedButton(
                            onClick = {
                                BrainModel.setWording(context, w)
                                testResult = null
                                speedText = null
                                wordingTick++
                            },
                            enabled = !testing && copyPercent == null,
                        ) { Text(label) }
                    }
                }
            }
        }
        copyPercent?.let { Text("Copying... $it%", style = MaterialTheme.typography.bodySmall) }
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        if (hasFile && state != BrainState.Copying) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Use the brain", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = CritterPrefs(context).brainOn,
                    onCheckedChange = { BrainModel.switchOn(context, it) },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { pick.launch(arrayOf("*/*")) },
                enabled = copyPercent == null && !testing,
            ) { Text(if (hasFile) "Replace brain file" else "Choose brain file") }
            if (hasFile) {
                TextButton(
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { BrainModel.removeFile(context) }
                            message = "Brain file removed."
                            testResult = null
                        }
                    },
                    enabled = copyPercent == null && !testing,
                ) { Text("Remove") }
            }
        }

        if (BrainModel.usable(context) && state != BrainState.Copying) {
            Text("Test the brain", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Shows what it understood and how long it took. Nothing actually happens.",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = testText,
                    onValueChange = { testText = it },
                    placeholder = { Text("Type a request") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { runOne(testText) }, enabled = !testing) { Text("Test") }
            }
            OutlinedButton(onClick = { runExamples() }, enabled = !testing, modifier = Modifier.fillMaxWidth()) {
                Text("Try the ${practiceFor(wordingTick.let { BrainModel.wording(context) }).size} practice requests")
            }
            TextButton(onClick = { showWhatItSees(testText) }, enabled = !testing) {
                Text("Show what the brain sees")
            }
        }
        testResult?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        if (BrainModel.usable(context) && state != BrainState.Copying) {
            Text("Speed test", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Tries the brain on 2, 4 and 6 of the processor's cores and on the graphics chip, " +
                    "with the practice requests each, then keeps the fastest. Takes a minute or two.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = { runSpeedTest() }, enabled = !testing, modifier = Modifier.fillMaxWidth()) {
                Text(if (BrainModel.speedTesting) "Testing..." else "Run the speed test")
            }
            if (BrainModel.currentSetting(context) != BrainSetting.standard && !testing) {
                TextButton(onClick = {
                    BrainModel.useStandardSetting(context)
                    message = "Back to the standard setting. It takes effect the next time the brain wakes."
                }) {
                    Text("Go back to the standard setting (${BrainSetting.standard.label})")
                }
            }
        }
        speedText?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
