package com.critter.prototype

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch

// The phone's apps, so the critter's home screen is still a working phone.
// From 0.25 the drawer works like Samsung's Apps screen: swipe up anywhere on the home screen and it
// follows your finger; pages of icons swiped sideways (or one list, scrolled); search at the bottom;
// swipe down, Back or Home to close. Its settings are in Controls → Apps screen (DrawerSection, below).

class AppEntry(val target: AppTarget, val icon: ImageBitmap)

/** Every app on the phone that has a launcher icon, A to Z. Slow-ish, so call it off the main thread. */
fun loadApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val found = pm.queryIntentActivities(intent, 0)
    return found
        .filter { it.activityInfo.packageName != context.packageName }
        .map { info ->
            AppEntry(
                target = AppTarget(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                ),
                icon = info.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap(),
            )
        }
        .sortedBy { it.target.label.lowercase() }
}

private fun openOrSaySo(context: Context, app: AppEntry) {
    if (!launchApp(context, app.target)) {
        Toast.makeText(context, "Couldn't open ${app.target.label}", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Pulls down the phone's notification shade, as a swipe down on Samsung's home screen does.
 * Android has no public way to do this; home screen apps use the hidden StatusBarManager call, with the
 * ordinary EXPAND_STATUS_BAR permission. If a phone refuses, nothing happens. Returns whether it worked.
 */
@SuppressLint("WrongConstant")
fun pullDownShade(context: Context): Boolean = try {
    val bar = context.getSystemService("statusbar")
    Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(bar)
    true
} catch (e: Throwable) {
    false
}

/**
 * How far the drawer is open: 0 is closed, 1 is all the way up. A finger moves it directly; otherwise it
 * glides. Watching [shown] is enough to know whether to draw it.
 */
class DrawerMotion {
    var shown by mutableFloatStateOf(0f)
    private var glide by mutableIntStateOf(0)

    val isOpen: Boolean get() = shown > 0f

    /** Moves to [target] over about a fifth of a second, easing out. A newer glide or a finger stops it. */
    suspend fun glideTo(target: Float) {
        val mine = ++glide
        val start = shown
        val first = withFrameNanos { it }
        while (glide == mine) {
            val t = ((withFrameNanos { it } - first) / 200_000_000f).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t)
            shown = start + (target - start) * eased
            if (t >= 1f) break
        }
    }

    /** A finger takes over: stops any glide and sets [to] directly. */
    fun follow(to: Float) {
        glide++
        shown = to.coerceIn(0f, 1f)
    }

    /** Gone at once, for when an app has opened over it. */
    fun snapShut() = follow(0f)
}

/**
 * The pinned apps, shown on the home screen. Tap to open, hold to unpin.
 * [apps] is null while the list is still loading; [pinned] holds AppTarget keys in order.
 */
@Composable
fun FavoritesRow(apps: List<AppEntry>?, pinned: List<String>, ink: Color, onTogglePin: (AppEntry) -> Unit) {
    val context = LocalContext.current
    val currentTogglePin by rememberUpdatedState(onTogglePin)
    val shown = remember(apps, pinned) {
        val byKey = apps.orEmpty().associateBy { it.target.key }
        pinned.mapNotNull { byKey[it] }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .onGloballyPositioned { VisitMarks.rowTop = it.boundsInRoot().top },
        contentAlignment = Alignment.Center,
    ) {
        if (pinned.isEmpty()) {
            Text("Hold an app in Apps to pin it here", color = ink.copy(alpha = 0.55f), fontSize = 13.sp)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (app in shown) {
                    key(app.target.key) {
                        // Visits can paw at an icon: it knows where it is, and wobbles when hit.
                        val iconKey = app.target.key
                        DisposableEffect(iconKey) { onDispose { VisitMarks.icons.remove(iconKey) } }
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.target.label,
                            modifier = Modifier
                                .onGloballyPositioned { VisitMarks.icons[iconKey] = it.boundsInRoot() }
                                .graphicsLayer {
                                    if (Pokes.iconKey == iconKey) {
                                        rotationZ = Pokes.icon * 12f
                                        translationX = Pokes.icon * 5.dp.toPx()
                                    }
                                }
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .pointerInput(app.target.key) {
                                    detectTapGestures(
                                        onLongPress = { currentTogglePin(app) },
                                        onTap = { openOrSaySo(context, app) },
                                    )
                                },
                        )
                    }
                }
            }
        }
    }
}

/** How tall one icon with its name is in the drawer. Rows per page follow from it. */
private val CELL_HEIGHT = 92.dp

/**
 * The app drawer, Samsung style. [motion] says how far up it is; it draws nothing when closed.
 * Tap an app to open it, hold to pin or unpin it on the home screen.
 */
@Composable
fun AppDrawer(
    apps: List<AppEntry>?,
    pinned: List<String>,
    settings: DrawerSettings,
    motion: DrawerMotion,
    onTogglePin: (AppEntry) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentTogglePin by rememberUpdatedState(onTogglePin)
    var query by remember { mutableStateOf("") }
    var heightPx by remember { mutableFloatStateOf(0f) }

    fun close() {
        scope.launch { motion.glideTo(0f) }
    }

    fun open(app: AppEntry) {
        openOrSaySo(context, app)
        motion.snapShut()
    }

    /** A finger let go part way: back up, or away. */
    fun settle() {
        scope.launch { motion.glideTo(if (motion.shown < 0.75f) 0f else 1f) }
    }

    BackHandler(onBack = { close() })

    val shown = motion.shown
    Box(
        Modifier
            .fillMaxSize()
            .onSizeChanged { heightPx = it.height.toFloat() }
            // Samsung's Apps screen rises a little and fades in over a darkened home screen.
            .background(Color(0xE0101418).copy(alpha = 0.88f * shown))
            .graphicsLayer {
                alpha = shown
                translationY = (1f - shown) * heightPx * 0.3f
            }
            // Swiping down closes it. On pages this is the only vertical move; in the list, see [closer].
            .pointerInput(settings.paging) {
                if (settings.paging == DrawerPaging.Pages) {
                    var from = 1f
                    var moved = 0f
                    detectVerticalDragGestures(
                        onDragStart = { from = motion.shown; moved = 0f },
                        onDragEnd = { settle() },
                        onDragCancel = { settle() },
                        onVerticalDrag = { change, dy ->
                            moved += dy
                            motion.follow(from - drawerFollow(-moved, heightPx))
                            change.consume()
                        },
                    )
                }
            },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val search: @Composable () -> Unit = {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            if (settings.search == SearchSpot.Top) search()

            val list = apps
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    list == null -> Text("Fetching your apps...", color = Color.White, modifier = Modifier.align(Alignment.Center))
                    query.isNotBlank() -> {
                        val found = list.filter { it.target.label.contains(query.trim(), ignoreCase = true) }
                        if (found.isEmpty()) {
                            Text("No apps called \"${query.trim()}\"", color = Color(0xFFAAB2BD), modifier = Modifier.align(Alignment.Center))
                        } else {
                            ScrollGrid(found, settings.columns, pinned, motion, heightPx, ::settle, ::open, currentTogglePin)
                        }
                    }
                    settings.paging == DrawerPaging.Scroll ->
                        ScrollGrid(list, settings.columns, pinned, motion, heightPx, ::settle, ::open, currentTogglePin)
                    else -> PagedGrid(list, settings.columns, pinned, density.run { CELL_HEIGHT.toPx() }, ::open, currentTogglePin)
                }
            }

            if (settings.search == SearchSpot.Bottom) search()
        }
    }
}

/** Pages of icons, swiped sideways, with dots for the pages under them. */
@Composable
private fun PagedGrid(
    apps: List<AppEntry>,
    columns: Int,
    pinned: List<String>,
    cellPx: Float,
    onOpen: (AppEntry) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val density = LocalDensity.current
            // Room is kept at the bottom for the page dots.
            val rows = drawerRows(density.run { maxHeight.toPx() - 20.dp.toPx() }, cellPx)
            val pages = remember(apps, columns, rows) { drawerPages(apps, columns, rows) }
            val pager = rememberPagerState(pageCount = { pages.size })
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val onPage = pages.getOrElse(page) { emptyList() }
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Top) {
                    for (row in onPage.chunked(columns)) {
                        Row(Modifier.fillMaxWidth()) {
                            for (app in row) {
                                AppCell(app, app.target.key in pinned, Modifier.weight(1f), onOpen, onTogglePin)
                            }
                            // A short last row keeps its icons in their columns.
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Box(Modifier.align(Alignment.BottomCenter)) { PageDots(pages.size, pager.currentPage) }
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    if (count < 2) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(6.dp)) {
        for (i in 0 until count) {
            Box(
                Modifier
                    .size(if (i == current) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (i == current) 0.95f else 0.4f)),
            )
        }
    }
}

/**
 * One long list, scrolled up and down. Pulling down once it's at the top brings the drawer down with
 * the finger, and letting go closes it (or springs back), like Samsung's.
 */
@Composable
private fun ScrollGrid(
    apps: List<AppEntry>,
    columns: Int,
    pinned: List<String>,
    motion: DrawerMotion,
    heightPx: Float,
    onSettle: () -> Unit,
    onOpen: (AppEntry) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
) {
    val currentHeight by rememberUpdatedState(heightPx)
    val closer = remember(motion) {
        object : NestedScrollConnection {
            fun step(dy: Float) = if (currentHeight <= 0f) 0f else dy / (currentHeight * 0.5f)

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Part way down already: moving back up raises the drawer before the list scrolls.
                if (available.y < 0f && motion.shown < 1f && source == NestedScrollSource.Drag) {
                    motion.follow(motion.shown - step(available.y))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // The list is at the top and the finger keeps pulling down: the drawer comes down with it.
                if (available.y > 0f && source == NestedScrollSource.Drag) {
                    motion.follow(motion.shown - step(available.y))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (motion.shown < 1f) {
                    onSettle()
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize().nestedScroll(closer),
    ) {
        items(apps, key = { it.target.key }) { app ->
            AppCell(app, app.target.key in pinned, Modifier, onOpen, onTogglePin)
        }
    }
}

/** One app: its icon and its name under it. A ★ marks one pinned on the home screen. */
@Composable
private fun AppCell(app: AppEntry, pinned: Boolean, modifier: Modifier, onOpen: (AppEntry) -> Unit, onTogglePin: (AppEntry) -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(CELL_HEIGHT)
            .clip(RoundedCornerShape(12.dp))
            .pointerInput(app.target.key) {
                detectTapGestures(
                    onLongPress = { onTogglePin(app) },
                    onTap = { onOpen(app) },
                )
            }
            .padding(top = 8.dp, start = 2.dp, end = 2.dp),
    ) {
        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (pinned) "★ ${app.target.label}" else app.target.label,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Controls → Apps screen: how the drawer looks and opens. */
@Composable
fun DrawerSection(brain: CritterBrain) {
    val d = brain.drawer
    Text("Apps screen", style = MaterialTheme.typography.titleMedium)
    Text(
        "Works like Samsung's: swipe up anywhere on the home screen to open it, swipe down or press Back to close. " +
            "Hold an app to pin it to the home screen.",
        style = MaterialTheme.typography.bodySmall,
    )
    ChoiceRow("Layout", DrawerPaging.entries, d.paging, { it.label }) { brain.changeDrawer(d.copy(paging = it)) }
    ChoiceRow("Columns", DRAWER_COLUMN_CHOICES, d.columns, { "$it" }) { brain.changeDrawer(d.copy(columns = it)) }
    ChoiceRow("Search box", SearchSpot.entries, d.search, { it.label }) { brain.changeDrawer(d.copy(search = it)) }
    SwitchRow("Swipe up to open", "Anywhere on the home screen, like Samsung's.", d.swipeUp) {
        brain.changeDrawer(d.copy(swipeUp = it, button = d.button || !it))
    }
    SwitchRow("Apps button", if (d.swipeUp) "The button at the bottom of the home screen." else "Stays while swipe up is off, so your apps are always one tap away.", d.button) {
        if (it || d.swipeUp) brain.changeDrawer(d.copy(button = it))
    }
    SwitchRow("Swipe down for notifications", "Pulls down the notification panel from anywhere on the home screen.", d.swipeDownShade) {
        brain.changeDrawer(d.copy(swipeDownShade = it))
    }
}

/** A label and one button per choice, the chosen one filled in. Shared by the 0.25 settings. */
@Composable
fun <T> ChoiceRow(title: String, choices: List<T>, chosen: T, label: (T) -> String, onPick: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val small = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
        for (choice in choices) {
            if (choice == chosen) {
                Button(onClick = {}, contentPadding = small, modifier = Modifier.weight(1f)) {
                    Text(label(choice), fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            } else {
                OutlinedButton(onClick = { onPick(choice) }, contentPadding = small, modifier = Modifier.weight(1f)) {
                    Text(label(choice), fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** A title, a line about it, and a switch. */
@Composable
fun SwitchRow(title: String, about: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(about, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = on, onCheckedChange = onChange)
    }
}
