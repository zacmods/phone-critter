package com.critter.prototype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Memory section in Controls: what the critter remembers about its owner, and the
 * "Forget everything" button. Asking "what do you remember about me?" always gets a real answer.
 */
@Composable
fun MemorySection(critterName: String, brain: CritterBrain? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }
    var forgetting by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    Text("Memory", style = MaterialTheme.typography.titleMedium)
    Text(
        "What $critterName remembers about you stays on this phone, locked with a key that can't leave it, " +
            "and is never put in cloud backups. In privacy mode it doesn't take in anything new.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(describeMemory(MemoryVault.contents, critterName), style = MaterialTheme.typography.bodyMedium)

    // What you told it to remember, newest first. Each one can be forgotten on its own.
    val facts = MemoryVault.contents.facts.sortedByDescending { it.id }
    for (fact in facts) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            // From 0.29, when it was told.
            Column(modifier = Modifier.weight(1f)) {
                Text(factLine(fact), style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Told " + (toldWhen(fact.id, System.currentTimeMillis(), java.time.ZoneId.systemDefault()) ?: "today"),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = { MemoryVault.update(context) { it.copy(facts = it.facts.filterNot { f -> f.id == fact.id }) } }) {
                Text("Forget")
            }
        }
    }
    Text(
        "Tell $critterName things in the ask bar, by voice or typing: \"remember my locker is 112\". " +
            "Then ask: \"what's my locker number?\" To forget one, tap Forget here, or say \"forget my locker\".",
        style = MaterialTheme.typography.bodySmall,
    )
    // What you taught it (0.30): shortcuts and names, each with Forget.
    Text("What you taught $critterName", style = MaterialTheme.typography.bodyLarge)
    val shortcuts = MemoryVault.contents.shortcuts
    val aliases = MemoryVault.contents.aliases
    for (shortcut in shortcuts) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(taughtLines(listOf(shortcut), emptyList()).first(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { MemoryVault.update(context) { it.copy(shortcuts = it.shortcuts.filter { s -> s != shortcut }) } }) {
                Text("Forget")
            }
        }
    }
    for (alias in aliases) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(taughtLines(emptyList(), listOf(alias)).first(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { MemoryVault.update(context) { it.copy(aliases = it.aliases.filter { a -> a != alias }) } }) {
                Text("Forget")
            }
        }
    }
    Text(
        "Teach it in the ask bar: \"when I say goodnight, turn on Do Not Disturb and set an alarm for 7\", " +
            "or \"when I say Pops, I mean Dad\". Shortcuts hold timers, alarms, music, the flashlight, the ringer, " +
            "Do Not Disturb, the weather and the news. \"Be a bit quieter\" and \"you can talk more\" change how much it speaks.",
        style = MaterialTheme.typography.bodySmall,
    )
    // What it did for you, newest first.
    val deeds = MemoryVault.contents.deeds.sortedByDescending { it.at }
    if (deeds.isNotEmpty()) {
        Text("What $critterName did", style = MaterialTheme.typography.bodyLarge)
        val stamp = remember { java.text.SimpleDateFormat("EEE h:mm a", java.util.Locale.getDefault()) }
        for (deed in deeds.take(25)) {
            Text(deedLine(deed) { stamp.format(java.util.Date(it)) }, style = MaterialTheme.typography.bodySmall)
        }
        if (deeds.size > 25) Text("and ${deeds.size - 25} earlier", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { MemoryVault.update(context) { it.copy(deeds = emptyList()) } }) { Text("Clear this list") }
    }
    Text(
        "It keeps a list of what it did for you (timers, calls it opened and so on), so you can ask \"what did you do " +
            "today?\". The last $DEEDS_LIMIT are kept, and nothing is added in privacy mode.",
        style = MaterialTheme.typography.bodySmall,
    )
    // From 0.25: requests it keeps to suggest as you type.
    if (brain != null) {
        SwitchRow(
            "Suggest what I've asked before",
            "As you type in the ask bar, it suggests requests you've made before, along with your apps, contacts " +
                "and common requests. It never keeps the words of a text, web searches or what you tell it to remember.",
            brain.learnAsks,
        ) { on ->
            brain.changeLearnAsks(on)
            // Switching it off forgets them too.
            if (!on) MemoryVault.update(context) { it.copy(asked = emptyList()) }
        }
        val asked = MemoryVault.contents.asked.sortedWith(compareByDescending<PastAsk> { it.count }.thenByDescending { it.lastAt })
        for (ask in asked.take(15)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    ask.words.replaceFirstChar { it.titlecase() } + if (ask.count > 1) "  ·  ${ask.count} times" else "",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { MemoryVault.update(context) { it.copy(asked = it.asked.filterNot { a -> a.words == ask.words }) } }) {
                    Text("Forget")
                }
            }
        }
        if (asked.size > 15) Text("and ${asked.size - 15} more", style = MaterialTheme.typography.bodySmall)
        if (asked.isNotEmpty()) {
            TextButton(onClick = { MemoryVault.update(context) { it.copy(asked = emptyList()) } }) { Text("Clear these") }
        }
    }
    Text(
        "It doesn't remember anything else you ask it, your calls, or what its brain works out. Its name, pinned apps " +
            "and how you sort each app's notifications are settings, not memories, and stay if it forgets.",
        style = MaterialTheme.typography.bodySmall,
    )
    MemoryVault.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

    if (!confirming) {
        OutlinedButton(onClick = { confirming = true; message = null }, enabled = !forgetting) {
            Text("Forget everything")
        }
    } else {
        Text(
            "This deletes everything $critterName remembers about you, for good, along with the key that locks it. " +
                "Its name and settings stay.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    confirming = false
                    forgetting = true
                    scope.launch {
                        val problem = withContext(Dispatchers.IO) {
                            try {
                                MemoryVault.forgetEverything(context)
                                null
                            } catch (e: Exception) {
                                "Something went wrong while forgetting: ${e.message ?: e.javaClass.simpleName}. Try again."
                            }
                        }
                        NotificationShelf.forgetHeld()
                        forgetting = false
                        message = problem ?: "Done. $critterName remembers nothing about you now."
                    }
                },
            ) { Text("Yes, forget everything") }
            TextButton(onClick = { confirming = false }) { Text("Keep it") }
        }
    }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}
