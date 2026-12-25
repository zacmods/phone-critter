package com.critter.prototype

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** The Looks section in Controls: which look, and which face it wears to talk with you. */
@Composable
fun LooksSection(brain: CritterBrain) {
    Text("Looks", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val small = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
        for (look in CritterLook.entries) {
            if (look == brain.look) {
                Button(onClick = { }, contentPadding = small, modifier = Modifier.weight(1f)) { Text(look.label) }
            } else {
                OutlinedButton(onClick = { brain.changeLook(look) }, contentPadding = small, modifier = Modifier.weight(1f)) {
                    Text(look.label)
                }
            }
        }
    }
    Text(
        when (brain.look) {
            CritterLook.Main ->
                "${brain.name} is the phone itself. Its face appears when it talks with you, and now and then " +
                    "it comes into its space in a body you pick, below: any edge, any way up."
            CritterLook.PlayArea ->
                "The classic pet: the ground at the bottom and the critter in its play area. " +
                    "Its face still comes up when you talk to it."
        },
        style = MaterialTheme.typography.bodySmall,
    )

    // From 0.25: where the ask bar sits, and whether the face shows while it talks.
    ChoiceRow("Ask bar", AskSpot.entries, brain.askSpot, { it.label }) { brain.changeAskSpot(it) }
    Text(
        "The ask bar on the home screen, and where you type while you talk. The face takes the room that's left.",
        style = MaterialTheme.typography.bodySmall,
    )
    SwitchRow("Show its face when it talks", "Off: just its words, on its colour.", brain.showFace) { brain.changeShowFace(it) }

    // The body it wears. The dog, cat and fox also wear it in the play area; the rest are for the main look.
    // All stand-ins until the art is decided (0.26 added the 31 from the "Looks and Behavior Hunt" canvas).
    val wearing = if (brain.form == Form.Classic) brain.body.label else brain.form.label
    Text("Body: $wearing", style = MaterialTheme.typography.bodyLarge)
    Text(FormGroup.Classic.label, style = MaterialTheme.typography.bodySmall)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (species in Species.entries) {
            val chosen = brain.form == Form.Classic && species == brain.body
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (chosen) Color(0x33FFFFFF) else Color.Transparent)
                    .clickable { brain.changeBody(species) }
                    .padding(6.dp),
            ) {
                // Only the chosen one moves, so the panel stays light.
                Dog(mood = Mood.Happy, species = species, animate = chosen, modifier = Modifier.size(72.dp))
                Text(if (chosen) "${species.label} ✓" else species.label, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    for (group in listOf(FormGroup.Abstract, FormGroup.Animal, FormGroup.Imaginary)) {
        Text(group.label, style = MaterialTheme.typography.bodySmall)
        for (row in Form.entries.filter { it.group == group }.chunked(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (form in row) {
                    val chosen = form == brain.form
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (chosen) Color(0x33FFFFFF) else Color.Transparent)
                            .clickable { brain.changeForm(form) }
                            .padding(4.dp),
                    ) {
                        FormPreview(form, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                        Text(if (chosen) "${form.label} ✓" else form.label, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    if (brain.look == CritterLook.PlayArea && brain.form != Form.Classic) {
        Text(
            "The play area keeps the ${brain.body.label.lowercase()}: the new bodies are for the main look.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
    SwitchRow(
        "Its own background",
        "The body brings its world with it: water for the koi, snow for the snow leopard, a night sky for the owl. " +
            "Off: it moves over your usual background.",
        brain.formDen,
    ) { brain.changeFormDen(it) }

    // From 0.27: each body has its own talking face. Or keep one of the general faces below.
    val bodyNote = if (brain.form == Form.Classic) " The dog, cat and fox use a general face." else ""
    ChoiceRow("Talking face", FaceChoice.entries, if (brain.faceMatchesBody) FaceChoice.Body else FaceChoice.General, { it.label }) {
        brain.changeFaceMatchesBody(it == FaceChoice.Body)
    }
    Text(
        "Its face only comes up when it has something to tell you: an answer, a warning, a call, the morning rundown.$bodyNote",
        style = MaterialTheme.typography.bodySmall,
    )
    if (brain.bodyFace) {
        var bodyPreview by remember { mutableStateOf(FaceState.Attention) }
        LaunchedEffect(Unit) {
            val moments = listOf(FaceState.Attention, FaceState.Thinking, FaceState.Talking, FaceState.Happy)
            var i = 0
            while (true) {
                bodyPreview = moments[i % moments.size]
                delay(1_600L)
                i++
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BodyFace(
                brain.form,
                bodyPreview,
                brain.roamSeed,
                Modifier.size(96.dp).clip(RoundedCornerShape(16.dp)).background(Color(brain.form.ground)),
            )
            Spacer(Modifier.width(12.dp))
            Text("${brain.form.label}'s own face. Pick \"A face design\" to use one of the faces below instead.", style = MaterialTheme.typography.bodySmall)
        }
    }

    // The chosen face, running through a short conversation so you can see how it moves.
    var previewState by remember { mutableStateOf(FaceState.Attention) }
    LaunchedEffect(Unit) {
        val moments = listOf(FaceState.Attention, FaceState.Listening, FaceState.Thinking, FaceState.Talking, FaceState.Happy)
        var i = 0
        while (true) {
            previewState = moments[i % moments.size]
            delay(1_600L)
            i++
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Face(style = brain.faceStyle, state = brain.personality.face(previewState), plate = true, name = brain.name, voice = brain.personality, character = brain.character, modifier = Modifier.size(96.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Face: ${brain.faceStyle.label}", style = MaterialTheme.typography.bodyLarge)
            Text(brain.faceStyle.blurb, style = MaterialTheme.typography.bodySmall)
        }
    }

    // All nine. Tap one to wear it.
    for (row in FaceStyle.entries.chunked(3)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (style in row) {
                val chosen = style == brain.faceStyle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (chosen) Color(0x33FFFFFF) else Color.Transparent)
                        .clickable { brain.changeFaceStyle(style) }
                        .padding(6.dp),
                ) {
                    Face(style = style, state = FaceState.Attention, plate = true, lively = false, name = style.label, modifier = Modifier.size(56.dp))
                    Text(if (chosen) "${style.label} ✓" else style.label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // From 0.26 it decides for itself what to do and when (Roam.kt), so there's no list of visits to watch.
    // "Call it over" moved to Controls → For testing in 0.27.1; a tap on the screen calls it too.
    if (brain.look == CritterLook.Main) {
        Spacer(Modifier.height(8.dp))
        ChoiceRow("Comes by", Presence.entries, brain.presence, { it.label }) { brain.changePresence(it) }
        Text(
            "It shows up when you come back to the home screen, potters about, and wanders off for a while. " +
                "This sets how long it tends to stay away. Tap the screen and it usually comes over to see you.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** What each kind of visit is called in Controls. */
fun visitLabel(kind: VisitKind): String = when (kind) {
    VisitKind.Stroll -> "Stroll"
    VisitKind.FarOff -> "Far away"
    VisitKind.UpClose -> "Up close"
    VisitKind.Nap -> "Nap"
    VisitKind.Dash -> "Run, from above"
    VisitKind.Zoomies -> "Zoomies, from above"
    VisitKind.CurlUp -> "Curl up, from above"
    VisitKind.WallWalk -> "Down the wall"
    VisitKind.CeilingWalk -> "On the ceiling"
    VisitKind.Peek -> "Peek in"
    VisitKind.TailWag -> "Just the tail"
    VisitKind.PlayBow -> "Play bow and spin"
    VisitKind.Pounce -> "Pounce"
    VisitKind.Scratch -> "Scratch"
    VisitKind.RollOver -> "Roll over"
    VisitKind.NoseToGlass -> "Nose to the glass"
    VisitKind.SwatClock -> "Swat the clock"
    VisitKind.BatClock -> "Bat the clock, from above"
    VisitKind.PawIcon -> "Paw at an app"
    VisitKind.PeekOverApps -> "Pop up behind the apps"
}

/** Which face it talks with (0.27). */
enum class FaceChoice(val label: String) {
    Body("Its body's face"),
    General("A face design"),
}
