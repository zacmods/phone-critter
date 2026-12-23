package com.critter.prototype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The Talking section in Controls: how much it speaks aloud, and how to call it from any app. */
@Composable
fun TalkSection(critterName: String, personality: Personality) {
    val context = LocalContext.current
    val prefs = remember { CritterPrefs(context.applicationContext) }
    var level by remember { mutableStateOf(TalkLevel.byId(prefs.talkLevel)) }

    Text("Talking", style = MaterialTheme.typography.titleMedium)
    Text(
        "$critterName only speaks when you contact it first or when something you chose to hear about happens. " +
            "It stays quiet in Let me be, Do Not Disturb, during calls, and when the phone is on silent or vibrate.",
        style = MaterialTheme.typography.bodySmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val small = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        for (choice in TalkLevel.entries) {
            val pick = {
                level = choice
                prefs.talkLevel = choice.id
                if (choice == TalkLevel.Silent) Voice.hush()
            }
            if (choice == level) {
                Button(onClick = pick, contentPadding = small, modifier = Modifier.weight(1f)) { Text(choice.label) }
            } else {
                OutlinedButton(onClick = pick, contentPadding = small, modifier = Modifier.weight(1f)) { Text(choice.label) }
            }
        }
    }
    Text(level.about, style = MaterialTheme.typography.bodySmall)
    if (level != TalkLevel.Silent) {
        Text(
            "It uses the phone's own speech voice. It says who or which app, never what a message says, " +
                "and names nothing while the phone is locked.",
            style = MaterialTheme.typography.bodySmall,
        )
        TextButton(onClick = { Voice.say(context, voiceTestLine(critterName, personality)) }) { Text("Say something") }
    }

    Text(
        "When you speak to it, it answers aloud whatever the level, because you started the conversation. " +
            "Alerts follow your notification volume; answers follow your media volume.",
        style = MaterialTheme.typography.bodySmall,
    )

    // Listening
    val onDevice = remember { canListenOnDevice(context) }
    var serviceOk by remember { mutableStateOf(prefs.speechServiceOk) }
    Text("Listening", style = MaterialTheme.typography.bodyLarge)
    if (onDevice) {
        Text(
            "On this phone. Your voice is turned into text right here and never leaves the phone. " +
                "The microphone is on only while the ask bar says it's listening.",
            style = MaterialTheme.typography.bodySmall,
        )
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Use the phone's speech service", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "This phone can't turn speech into text on its own. The speech service can, but it may " +
                        "send your voice to Google. Off means you type instead.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = serviceOk, onCheckedChange = {
                serviceOk = it
                prefs.speechServiceOk = it
            })
        }
    }

    Text("Call it from any app", style = MaterialTheme.typography.bodyLarge)
    Text(
        "Make Critter the phone's assistant app, and the phone's assistant shortcut (a long press on the home " +
            "button, or a swipe up from a bottom corner) opens the ask bar wherever you are, already listening.",
        style = MaterialTheme.typography.bodySmall,
    )
    TextButton(onClick = { Voice.openAssistantSettings(context) }) { Text("Open assistant settings") }
}
