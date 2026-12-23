package com.critter.prototype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Shown once, the first time the critter runs: what it is, what it can see, and how to leave.

private val welcomePoints = listOf(
    "It lives on this screen. It wanders, naps, eats when the phone charges and gets sleepy when the battery is low.",
    "Ask it to fetch things: apps, calls, texts, timers, settings and photos.",
    "It only reads your notifications, calls, contacts or photos if you allow each one. Nothing it sees leaves this phone.",
    "Controls has Let me be, Privacy mode and Deep sleep for when you want it quiet, blind or off.",
    "Try it as a regular app first. When you're ready, Controls can make it your home screen, and switch back.",
)

/** [onDone] receives whatever name was typed, and the personality picked. An empty name becomes the default. */
@Composable
fun Welcome(onDone: (name: String, style: Personality) -> Unit) {
    var name by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(Personality.Default) }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF14181D)) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Dog(mood = Mood.Happy, modifier = Modifier.size(160.dp))
            Text("Meet your critter", style = MaterialTheme.typography.titleLarge)
            Text(
                "This phone has someone living in it now. It's an early prototype, so expect rough edges.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (point in welcomePoints) {
                    Text("•  $point", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(20) },
                label = { Text("What will you call it?") },
                placeholder = { Text(DEFAULT_NAME) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("What's it like? You can change this any time in Controls.", style = MaterialTheme.typography.bodyMedium)
            PersonalityPicker(style, name.trim().ifBlank { DEFAULT_NAME }) { style = it }
            Button(onClick = { onDone(name, style) }, modifier = Modifier.fillMaxWidth()) { Text("Say hello") }
        }
    }
}
