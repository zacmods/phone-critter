package com.critter.prototype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The three styles to pick from, with what the chosen one is like and a line in its voice. */
@Composable
fun PersonalityPicker(chosen: Personality, name: String, onPick: (Personality) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val small = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        for (style in Personality.entries) {
            if (style == chosen) {
                Button(onClick = { }, contentPadding = small, modifier = Modifier.weight(1f)) { Text(style.label) }
            } else {
                OutlinedButton(onClick = { onPick(style) }, contentPadding = small, modifier = Modifier.weight(1f)) { Text(style.label) }
            }
        }
    }
    Text(chosen.blurb, style = MaterialTheme.typography.bodySmall)
    Text("“${sampleLine(chosen, name)}”", style = MaterialTheme.typography.bodyMedium)
}

/** The Personality section in Controls. */
@Composable
fun PersonalitySection(brain: CritterBrain) {
    val context = LocalContext.current
    Text("Personality", style = MaterialTheme.typography.titleMedium)
    PersonalityPicker(brain.personality, brain.name) { brain.changePersonality(it) }
    TextButton(onClick = { Voice.say(context, sampleLine(brain.personality, brain.name)) }) { Text("Hear it") }
    Text(
        "This sets how ${brain.name} words things, how its face moves, how its voice sounds and which visits it " +
            "favours. Warnings and the controls are worded the same in every style.",
        style = MaterialTheme.typography.bodySmall,
    )
}
