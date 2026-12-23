package com.critter.prototype

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// Controls (0.27.1): made for the person who uses the phone. The first screen has the quiet switches
// (Let me be, Privacy mode, Deep sleep) and a list of settings, each opening its own screen. The tools for
// testing a build (the brain file, the battery and smoothness readout, previews) are on "For testing", at the end.

/** The screens inside Controls. */
private enum class ControlsPage(val title: String, val about: String) {
    Main("", ""),
    Looks("Looks", "Its body, its face, its background"),
    Personality("Personality", "How it talks and moves"),
    Talking("Talking and listening", "How much it speaks, and calling it from any app"),
    Notifications("Notifications", "What it brings you, and which apps matter"),
    Apps("Apps screen", "Swipe up, pages, columns, search"),
    Memory("Memory", "What it remembers for you, and forgetting"),
    Rituals("Daily rituals", "Good morning, goodnight, welcome back"),
    Weather("Weather and news", "From the Fetcher helper"),
    Brain("Brain (AI)", "The small AI on this phone that works out what you mean"),
    NameAndHome("Name and home screen", "Its name, and switching home screen apps"),
    Testing("For testing", "The battery and smoothness readout, the brain file, previews"),
}

@Composable
fun ControlsPanel(brain: CritterBrain, noticeAccess: Boolean, onClose: () -> Unit) {
    var page by remember { mutableStateOf(ControlsPage.Main) }
    // Back goes from a settings screen to the list, and from the list closes Controls.
    BackHandler { if (page == ControlsPage.Main) onClose() else page = ControlsPage.Main }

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
                .imePadding()
                .padding(12.dp)
                .pointerInput(Unit) { detectTapGestures { } }, // taps on the panel don't close it
        ) {
            // Each screen starts at its top.
            key(page) {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (page == ControlsPage.Main) {
                        MainControls(brain, noticeAccess, onOpen = { page = it }, onClose = onClose)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { page = ControlsPage.Main }) { Text("‹ Controls") }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = onClose) { Text("Done") }
                        }
                        ControlsPageContent(page, brain, noticeAccess, onClose)
                        Row {
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { page = ControlsPage.Main }) { Text("Back to Controls") }
                        }
                    }
                }
            }
        }
    }
}

/** The first screen: the quiet switches, then one row per settings screen. */
@Composable
private fun MainControls(brain: CritterBrain, noticeAccess: Boolean, onOpen: (ControlsPage) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    Text("${brain.name}'s controls", style = MaterialTheme.typography.titleLarge)

    Text("Let me be", style = MaterialTheme.typography.titleMedium)
    Text(
        "It stays quiet in a corner, stops reacting, and comes back on its own.",
        style = MaterialTheme.typography.bodySmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val small = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        OutlinedButton(
            onClick = { brain.letMeBe(System.currentTimeMillis() + 15 * 60_000L); onClose() },
            contentPadding = small,
            modifier = Modifier.weight(1f),
        ) { Text("15 min") }
        OutlinedButton(
            onClick = { brain.letMeBe(System.currentTimeMillis() + 60 * 60_000L); onClose() },
            contentPadding = small,
            modifier = Modifier.weight(1f),
        ) { Text("1 hour") }
        OutlinedButton(
            onClick = { brain.letMeBe(nextMorningMillis()); onClose() },
            contentPadding = small,
            modifier = Modifier.weight(1f),
        ) { Text("Till 7 AM") }
    }
    if (brain.isLetMeBe) {
        Button(onClick = { brain.callBack(); onClose() }) { Text("Call it back now") }
    }

    HorizontalDivider()

    Text("Privacy mode", style = MaterialTheme.typography.titleMedium)
    Text(
        "It covers its eyes. It stops reading notifications and calls, won't look at contacts or " +
            "photos, and won't listen. Your phone works as normal.",
        style = MaterialTheme.typography.bodySmall,
    )
    if (brain.isPrivate) {
        Button(onClick = { brain.endPrivacy(); onClose() }) { Text("Turn privacy mode off") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val small = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            OutlinedButton(
                onClick = { brain.goPrivate(System.currentTimeMillis() + 60 * 60_000L); onClose() },
                contentPadding = small,
                modifier = Modifier.weight(1f),
            ) { Text("1 hour") }
            OutlinedButton(
                onClick = { brain.goPrivate(UNTIL_TURNED_OFF); onClose() },
                contentPadding = small,
                modifier = Modifier.weight(1f),
            ) { Text("Until I turn it off") }
        }
    }

    HorizontalDivider()

    Text("Deep sleep", style = MaterialTheme.typography.titleMedium)
    Text(
        "Shuts the critter off completely: no senses, no animation. Your phone runs as a plain phone until you wake it.",
        style = MaterialTheme.typography.bodySmall,
    )
    Button(onClick = { brain.changeDeepSleep(true); onClose() }) { Text("Put to deep sleep") }

    HorizontalDivider()

    Text("Settings", style = MaterialTheme.typography.titleMedium)
    for (p in ControlsPage.entries) {
        if (p == ControlsPage.Main || p == ControlsPage.Testing) continue
        PageRow(p.title, pageSummary(p, brain, noticeAccess, context) ?: p.about) { onOpen(p) }
    }

    HorizontalDivider()

    PageRow(ControlsPage.Testing.title, "Prototype $PROTOTYPE_VERSION. ${ControlsPage.Testing.about}.") { onOpen(ControlsPage.Testing) }

    Row {
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onClose) { Text("Done") }
    }
}

/** What a row says under its title, when it has something more useful than the general line. */
private fun pageSummary(p: ControlsPage, brain: CritterBrain, noticeAccess: Boolean, context: Context): String? = when (p) {
    ControlsPage.Looks -> {
        val body = if (brain.form == Form.Classic) brain.body.label else brain.form.label
        if (brain.look == CritterLook.Main) "$body, ${if (brain.bodyFace) "with its own face" else "with the ${brain.faceStyle.label} face"}"
        else "${brain.look.label}, the ${brain.body.label.lowercase()}"
    }
    ControlsPage.Personality -> "${brain.personality.label}. ${p.about}"
    ControlsPage.Notifications -> if (noticeAccess) "On. ${p.about}" else "Off: it can't bring you your notifications yet"
    ControlsPage.Brain -> when {
        BrainModel.state == BrainState.NoFile -> "Not added to this phone"
        CritterPrefs(context).brainOn -> "On. ${p.about}"
        else -> "Off. ${p.about}"
    }
    else -> null
}

/** One row in the list: a title and a line under it. Opens its screen. */
@Composable
private fun PageRow(title: String, about: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x14FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(about, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(8.dp))
        Text("›", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ControlsPageContent(page: ControlsPage, brain: CritterBrain, noticeAccess: Boolean, onClose: () -> Unit) {
    when (page) {
        ControlsPage.Main -> Unit
        ControlsPage.Looks -> {
            LooksSection(brain)
            HorizontalDivider()
            SwitchRow(
                "Use my wallpaper",
                "Shows your phone's wallpaper behind the critter instead of its own colours.",
                brain.wallpaperBackdrop,
            ) { brain.changeBackdrop(it) }
        }
        ControlsPage.Personality -> PersonalitySection(brain)
        ControlsPage.Talking -> TalkSection(brain.name, brain.personality)
        ControlsPage.Notifications -> NotificationsSection(noticeAccess)
        ControlsPage.Apps -> DrawerSection(brain)
        ControlsPage.Memory -> MemorySection(brain.name, brain)
        ControlsPage.Rituals -> RitualsSection(brain.name, onPreview = null)
        ControlsPage.Weather -> FetcherSection()
        ControlsPage.Brain -> BrainBasics()
        ControlsPage.NameAndHome -> NameAndHomeSection(brain)
        ControlsPage.Testing -> TestingSection(brain, onClose)
    }
}

@Composable
private fun NotificationsSection(noticeAccess: Boolean) {
    val context = LocalContext.current
    Text("Notifications", style = MaterialTheme.typography.titleMedium)
    if (noticeAccess) {
        Text(
            "On. The critter brings you your notifications and keeps them in its pile.",
            style = MaterialTheme.typography.bodySmall,
        )
        TextButton(onClick = { openNotificationAccessSettings(context) }) { Text("Change in Settings") }
    } else {
        Text(
            "Lets the critter bring you your notifications. It will be able to read all of them, " +
                "including message previews. Nothing it reads leaves this phone, and you can " +
                "switch it off any time.",
            style = MaterialTheme.typography.bodySmall,
        )
        Button(onClick = { openNotificationAccessSettings(context) }) { Text("Open notification access") }
        Text(
            "Then find Critter in the list and switch it on.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    SortedAppsList()
    HorizontalDivider()
    WatchesList()
}

@Composable
private fun NameAndHomeSection(brain: CritterBrain) {
    val context = LocalContext.current
    var nameDraft by remember { mutableStateOf(brain.name) }
    Text("Name", style = MaterialTheme.typography.titleMedium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = nameDraft,
            onValueChange = { nameDraft = it.take(20) },
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        TextButton(
            onClick = {
                brain.rename(nameDraft)
                nameDraft = brain.name
            },
        ) { Text("Save") }
    }
    HorizontalDivider()
    Text("Home screen", style = MaterialTheme.typography.titleMedium)
    Text(
        "Choose which app is the phone's home screen. Pick your old one here to go back to it; you can switch back any time.",
        style = MaterialTheme.typography.bodySmall,
    )
    TextButton(onClick = { openHomeSettings(context) }) { Text("Change home screen app") }
}

/** Controls → For testing: what's useful for trying out a build, kept off the everyday screens. */
@Composable
private fun TestingSection(brain: CritterBrain, onClose: () -> Unit) {
    Text("For testing", style = MaterialTheme.typography.titleMedium)
    Text(
        "Prototype $PROTOTYPE_VERSION. Tools for trying out this build. The everyday settings are on the main Controls screen.",
        style = MaterialTheme.typography.bodySmall,
    )
    HorizontalDivider()
    ReadoutSection()
    HorizontalDivider()
    Text("Try it now", style = MaterialTheme.typography.titleMedium)
    if (brain.look == CritterLook.Main) {
        OutlinedButton(onClick = {
            RoamRequests.calls++
            onClose()
        }) { Text("Call it over") }
    }
    OutlinedButton(onClick = {
        RoutineKeeper.previewMorning()
        onClose()
    }) { Text("Preview the morning greeting") }
    HorizontalDivider()
    Text("Smoothness tour", style = MaterialTheme.typography.titleMedium)
    val context = LocalContext.current
    if (brain.look == CritterLook.Main) {
        Text(
            "Shows every body in turn on the home screen, about 30 seconds each, and measures how smoothly each one " +
                "draws. Takes about ${SmoothnessTour.minutes} minutes; the screen stays on. Leave the phone alone " +
                "meanwhile (charging is fine). Your own body choice isn't changed.",
            style = MaterialTheme.typography.bodySmall,
        )
        if (SmoothnessTour.running) {
            OutlinedButton(onClick = { SmoothnessTour.stop(context) }) { Text("Stop the tour") }
        } else {
            OutlinedButton(onClick = {
                SmoothnessTour.start(context)
                onClose()
            }) { Text("Run the smoothness tour") }
        }
    } else {
        Text("Only in the main look (Controls → Looks).", style = MaterialTheme.typography.bodySmall)
    }
    HorizontalDivider()
    BrainSection()
}

/** The escape hatch: opens Android's setting for choosing which app is the home screen. */
private fun openHomeSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
