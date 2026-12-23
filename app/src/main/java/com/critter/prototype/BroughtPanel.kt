package com.critter.prototype

import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Date

// The pile: everything the critter has brought you, in one list.

private val WarningColor = Color(0xFFFFB4A9)

/** [pile] is already sorted. [apps] supplies the icons and is null while the app list is loading. */
@Composable
fun BroughtPanel(pile: List<BroughtItem>, apps: List<AppEntry>?, onClose: () -> Unit) {
    val context = LocalContext.current
    val icons = remember(apps) { apps.orEmpty().associate { it.target.packageName to it.icon } }
    // Which item has its "how should I treat this app" choices showing.
    var choosingFor by remember { mutableStateOf<String?>(null) }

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
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Things I brought you",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (pile.isNotEmpty()) {
                        TextButton(onClick = { NotificationShelf.clearAll() }) { Text("Clear all") }
                    }
                }

                if (pile.isEmpty()) {
                    Text("Nothing right now.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        "Tap one to open it. ✕ clears it. ⋯ sets how I treat that app.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 440.dp),
                    ) {
                        items(pile, key = { it.key }) { item ->
                            BroughtRow(
                                item = item,
                                icon = icons[item.packageName],
                                choosing = choosingFor == item.key,
                                onToggleChoices = { choosingFor = if (choosingFor == item.key) null else item.key },
                                onOpen = {
                                    if (!NotificationShelf.open(context, item.key)) {
                                        Toast.makeText(context, "I couldn't open that one.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            )
                        }
                    }
                }

                TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Done") }
            }
        }
    }
}

@Composable
private fun BroughtRow(
    item: BroughtItem,
    icon: ImageBitmap?,
    choosing: Boolean,
    onToggleChoices: () -> Unit,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val time = remember(item.time) { DateFormat.getTimeFormat(context).format(Date(item.time)) }

    Column(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpen)
                .padding(vertical = 8.dp),
        ) {
            if (icon != null) {
                Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(36.dp))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.appLabel + " · " + time + if (item.held) " · held back" else "",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.title.isNotEmpty()) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.text.isNotEmpty()) {
                    Text(
                        item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val smell = item.smell
                if (smell != null) {
                    Text(
                        "Smells off: $smell. Don't tap links you weren't expecting.",
                        color = WarningColor,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            SmallAction("⋯", onClick = onToggleChoices)
            SmallAction("✕", onClick = { NotificationShelf.dismiss(item.key) })
        }

        if (choosing) {
            Text(
                "Everything from ${item.appLabel}:",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (level in NoticeLevel.entries) {
                    val choose = { NotificationShelf.changeLevel(context, item.packageName, level) }
                    val snug = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    if (item.level == level) {
                        Button(onClick = choose, contentPadding = snug) { Text(level.label) }
                    } else {
                        OutlinedButton(onClick = choose, contentPadding = snug) { Text(level.label) }
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

/** A small tappable symbol, sized so it's still easy to hit. */
@Composable
private fun SmallAction(symbol: String, onClick: () -> Unit) {
    Text(
        text = symbol,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}
