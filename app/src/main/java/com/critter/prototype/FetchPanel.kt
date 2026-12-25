package com.critter.prototype

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// The "ask" panel: type or say what you want, and the critter goes and gets it.
// When the owner speaks a request, the critter answers aloud too: they started the conversation.

/**
 * [listenNow]: opened by the phone's assistant shortcut, so it starts listening straight away.
 * The critter talks with you as its face ([faceStyle]), above the panel, whichever look the owner chose.
 */
@Composable
fun FetchPanel(
    apps: List<AppEntry>,
    listenNow: Boolean,
    faceStyle: FaceStyle,
    spot: AskSpot,
    showFace: Boolean,
    learn: Boolean,
    personality: Personality,
    character: Character? = null,
    name: String,
    onOpenGuard: () -> Unit,
    onClose: () -> Unit,
    bodyForm: Form? = null,
    bodySeed: Long = 0L,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val targets = remember(apps) { apps.map { it.target } }
    val icons = remember(apps) { apps.associate { it.target.key to it.icon } }

    // What's typed. Kept with its cursor, so a suggestion like "Set a timer for " can put the cursor at the end.
    var field by remember { mutableStateOf(TextFieldValue("")) }
    val query = field.text
    fun setQuery(text: String) {
        field = TextFieldValue(text, TextRange(text.length))
    }
    // True while the owner is typing, so suggestions show. Asking, or listening, puts them away.
    var typing by remember { mutableStateOf(false) }

    // From 0.25: suggestions under the box come from the apps, contacts, common requests and what
    // the owner asked before (if they let it keep those). Contacts only with permission, never in privacy mode.
    var people by remember { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(Unit) {
        if (hasContactsPermission(context) && !CritterPrefs(context).privacyActive()) {
            people = withContext(Dispatchers.IO) { contactNames(context) }
        }
    }
    // A request to keep for suggesting again, once it has worked. Null when it isn't kept (Suggest.kt says which).
    var toKeep by remember { mutableStateOf<String?>(null) }
    fun keepAsked() {
        val words = toKeep ?: return
        toKeep = null
        if (!learn || CritterPrefs(context).privacyActive()) return
        MemoryVault.update(context) { it.copy(asked = addPastAsk(it.asked, words, System.currentTimeMillis())) }
    }
    var lastAsked by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var reply by remember { mutableStateOf<FetchReply?>(null) }

    // A text or call that has been said back and is about to go, unless cancelled.
    var pending by remember { mutableStateOf<SayFirst?>(null) }
    var secondsLeft by remember { mutableStateOf(SAY_FIRST_SECONDS) }

    // Listening. [spoken] is true while the conversation started by voice, so replies are said aloud.
    var spoken by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var askSpeechService by remember { mutableStateOf(false) }
    var ear by remember { mutableStateOf<OnDeviceEar?>(null) }

    /** Shows a line, and says it aloud too if the owner spoke to it. */
    fun answer(line: FetchReply) {
        reply = line
        if (spoken) Voice.reply(context, line.say)
    }

    // An action ran: write it down and close the panel if it worked, say so if it didn't.
    fun finish(worked: Boolean, deed: String? = null) {
        if (worked) {
            DeedLog.record(context, deed)
            keepAsked()
            onClose()
        } else {
            answer(FetchReply("Hmm, that didn't work on this phone."))
        }
    }

    // Something it did itself: write it down and say how it went. Nothing to say means another
    // screen has come up (a call), so the panel goes.
    fun report(did: Did, note: String? = null) {
        DeedLog.record(context, did.deed)
        if (did.deed != null) keepAsked()
        if (did.say.isBlank()) onClose() else answer(FetchReply(inVoice(personality, did.say), note = note))
    }

    // Does what's pending now (the countdown ran out, or the owner tapped "Send now").
    fun goAhead() {
        val going = pending ?: return
        pending = null
        report(going.doIt())
    }

    fun cancelPending() {
        val stopped = pending ?: return
        pending = null
        answer(FetchReply(stopped.cancelled))
    }

    // Acts on a worked-out reply: from a request, or from picking one of several people.
    fun show(result: FetchReply) {
            val action = result.runNow
            val hand = result.doNow
            val first = result.sayFirst
            if (first != null) {
                // Reaches another person: say it back, then count down with a way to cancel.
                answer(result)
                secondsLeft = SAY_FIRST_SECONDS
                pending = first
            } else if (hand != null) {
                // Something it finishes on its own: do it, write it down, and say how it went. The panel
                // stays, because no other app's screen comes up to show that it happened.
                report(hand(), result.note)
            } else if (result.openGuard) {
                // "Check my apps": hand over to the guard dog panel.
                if (spoken) Voice.reply(context, "Checking your apps.")
                keepAsked()
                onClose()
                onOpenGuard()
            } else if (action != null) {
                // Say what it's doing as it does it: "Setting a timer for 5 minutes."
                if (spoken) Voice.reply(context, result.say)
                finish(action(), result.deed)
            } else {
                result.memoryChange?.let { change -> MemoryVault.update(context) { it.copy(facts = change(it.facts)) } }
                result.watchChange?.let { change -> MemoryVault.update(context) { it.copy(watches = change(it.watches)) } }
                result.taughtChange?.let { change -> MemoryVault.update(context) { change(it) } }
                // Answers that are the whole job (the weather, "what can you do?", photos found) count as worked.
                val kept = toKeep?.let { parseFetch(it) }
                if (kept == FetchRequest.Weather || kept == FetchRequest.News || kept == FetchRequest.WhatDidYouDo ||
                    kept == FetchRequest.WhatCanYouDo || result.photos.isNotEmpty()
                ) keepAsked()
                answer(result)
                // Photos need the room, so put the keyboard away.
                if (result.photos.isNotEmpty()) focusManager.clearFocus()
            }
    }

    fun submit(text: String, byVoice: Boolean = false) {
        val asked = text.trim()
        if (asked.isEmpty() || busy) return
        // Asking for something else calls off a text or call that hasn't gone yet.
        pending = null
        spoken = byVoice
        lastAsked = asked
        typing = false
        toKeep = if (learn) pastFormOf(asked) else null
        busy = true
        scope.launch {
            // Looking through contacts can take a moment, so it happens off the main thread.
            val result = withContext(Dispatchers.IO) { resolveFetch(context, asked, targets) }
            busy = false
            show(result)
        }
    }

    // The moment to cancel: it waits for its own voice to finish reading the words back, then
    // counts down. Leaving the ask bar ends this, so nothing is sent from a closed panel.
    LaunchedEffect(pending) {
        if (pending == null) return@LaunchedEffect
        delay(600L)
        while (Voice.speaking) delay(200L)
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        goAhead()
    }

    // The fallback: the phone's speech service, as its own screen. Only after the owner said yes.
    val listenWithService = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == Activity.RESULT_OK && !heard.isNullOrBlank()) {
            setQuery(heard)
            submit(heard, byVoice = true)
        }
    }

    fun stopListening() {
        ear?.close()
        ear = null
        listening = false
    }

    /** Listens on the phone itself. The microphone is open only until the owner stops talking. */
    fun listenOnDevice() {
        stopListening()
        val fresh = OnDeviceEar(
            context,
            onHeard = { words, final ->
                setQuery(words)
                typing = false
                if (final) {
                    stopListening()
                    submit(words, byVoice = true)
                }
            },
            onMiss = { problem ->
                stopListening()
                if (problem == HearingProblem.LanguageMissing && !CritterPrefs(context).speechServiceOk) {
                    askSpeechService = true
                } else {
                    reply = FetchReply(hearingLine(problem))
                }
            },
        )
        if (fresh.start()) {
            ear = fresh
            listening = true
            reply = null
            setQuery("")
            typing = false
        } else {
            fresh.close()
            reply = FetchReply(hearingLine(HearingProblem.Broken))
        }
    }

    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listenOnDevice() else reply = FetchReply(hearingLine(HearingProblem.NoMicrophone))
    }

    fun useSpeechService() {
        try {
            listenWithService.launch(speechServiceIntent())
        } catch (e: Exception) {
            reply = FetchReply("I can't listen on this phone yet. Try typing.")
        }
    }

    /** The Speak button, and the assistant shortcut. */
    fun startListening() {
        Voice.quiet() // never talk over the owner
        askSpeechService = false
        if (CritterPrefs(context).privacyActive()) {
            reply = FetchReply("Privacy mode is on, so I'm not listening. You can still type.")
            return
        }
        focusManager.clearFocus()
        when (listenWayFor(context)) {
            ListenWay.OnDevice ->
                if (hasMicPermission(context)) listenOnDevice() else askMic.launch(Manifest.permission.RECORD_AUDIO)
            ListenWay.SpeechService -> useSpeechService()
            ListenWay.AskFirst -> askSpeechService = true
        }
    }

    // The microphone never stays open after the panel closes.
    DisposableEffect(Unit) {
        onDispose { ear?.close() }
    }

    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            submit(lastAsked, byVoice = spoken)
        } else {
            reply = FetchReply("No problem. I just can't fetch that without it.")
        }
    }

    // A typed reply isn't spoken, so the mouth moves for a moment while the words appear.
    var silentTalk by remember { mutableStateOf(false) }
    LaunchedEffect(reply) {
        val shown = reply
        silentTalk = shown != null && !spoken
        if (shown != null && !spoken) {
            delay(silentTalkMillis(shown.say))
            silentTalk = false
        }
    }
    val private = CritterPrefs(context).privacyActive()
    val faceState = when {
        private -> FaceState.Private // its senses are closed, and it shows it
        listening -> FaceState.Listening
        busy -> FaceState.Thinking
        Voice.speaking || silentTalk -> FaceState.Talking
        reply != null -> personality.face(faceForReply(reply?.say.orEmpty()))
        else -> FaceState.Attention
    }

    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) {
        // Start waking the brain now, so it's ready by the time the request is typed.
        // It does nothing if there's no brain, or it's switched off.
        BrainModel.warmUp(context)
        if (listenNow) {
            // Called with the assistant shortcut: listen straight away, no keyboard.
            startListening()
        } else {
            // Put the cursor in the box so the keyboard opens. If the box isn't ready yet, skip it.
            try {
                focus.requestFocus()
            } catch (e: IllegalStateException) {
            }
        }
    }

    // The whole screen becomes the face's colour, with the face as big as the room allows and the
    // ask panel under it. Tap outside the panel to close. Panel colours follow the face's ground.
    // From 0.27, with "its body's face" on, the room is the body's own colour and its own face talks.
    val darkRoom = if (bodyForm != null) bodyForm.darkGround else faceStyle.darkGround
    val ground = if (bodyForm != null) Color(bodyForm.ground) else Color(faceStyle.ground)
    val ink = if (darkRoom) Color(0xFFF2F4F7) else Color(0xFF15181C)
    val shown = fadeTo(1f, from = 0f, perSecond = 6f)
    // From 0.27 the face only comes up with something to say: an answer, a warning, or privacy mode.
    // While you type or it listens, the room stays empty, since the ask bar is what you talk to.
    val hasResult = reply != null || Voice.speaking || silentTalk || private
    val faceShown = fadeTo(if (hasResult) 1f else 0f, perSecond = 5f)
    MaterialTheme(colorScheme = if (darkRoom) darkColorScheme() else lightColorScheme()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = shown }
                .background(ground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
            ) {
                // Its face fills the room the panel leaves. It shrinks when the keyboard takes the room.
                // From 0.25 the panel sits where the owner put the ask bar, and the face can be switched off.
                val faceRoom: @Composable ColumnScope.(Float) -> Unit = { weight ->
                    Box(Modifier.weight(weight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (showFace && faceShown > 0.01f) {
                            val m = Modifier.fillMaxSize().graphicsLayer { alpha = faceShown; scaleX = 0.92f + 0.08f * faceShown; scaleY = 0.92f + 0.08f * faceShown }
                            if (bodyForm != null) BodyFace(bodyForm, faceState, bodySeed, m)
                            else Face(style = faceStyle, state = faceState, name = name, zoom = 1.3f, voice = personality, character = character, modifier = m)
                        }
                    }
                }
                val boxFirst = spot != AskSpot.Bottom
                val panel: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ink.copy(alpha = 0.07f),
                    contentColor = ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .pointerInput(Unit) { detectTapGestures { } }, // taps on the panel don't close it
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // The box and its suggestions. At the bottom, the suggestions sit above the box, best
                        // nearest it; higher up, they drop down beneath it.
                        val past = if (learn && !private) MemoryVault.contents.asked else emptyList()
                        // Worked out again only when what's typed (or what it draws on) changes, not every frame.
                        val worked = remember(query, targets, people, past) { suggest(query, targets, people, past) }
                        val shownSuggestions = if (!listening && !busy && pending == null && (typing || (reply == null && query.isBlank()))) worked else emptyList()
                        val suggestions: @Composable () -> Unit = {
                            if (shownSuggestions.isNotEmpty()) {
                                Column(Modifier.fillMaxWidth()) {
                                    for (s in if (boxFirst) shownSuggestions else shownSuggestions.reversed()) {
                                        SuggestionRow(s, s.iconKey?.let { icons[it] }, ink) {
                                            if (s.complete) {
                                                stopListening()
                                                setQuery(s.fill)
                                                submit(s.fill)
                                            } else {
                                                setQuery(s.fill)
                                                typing = true
                                                try {
                                                    focus.requestFocus()
                                                } catch (e: IllegalStateException) {
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val box: @Composable () -> Unit = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = field,
                                    onValueChange = {
                                        stopListening()
                                        if (it.text != field.text) typing = true
                                        field = it
                                    },
                                    placeholder = { Text("Type a request") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(onGo = { submit(query) }),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(focus),
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = { stopListening(); submit(query) }) { Text("Go") }
                            }
                        }
                        if (boxFirst) {
                            box()
                            suggestions()
                        }

                        val current = reply

                        // What it's saying.
                        Text(
                            text = when {
                                listening -> "Listening..."
                                busy -> "On it..."
                                current != null -> current.say
                                else -> inVoice(personality, ASK_WHAT)
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        current?.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

                        if (current != null && current.options.isNotEmpty()) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                            ) {
                                for (option in current.options) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                val next = option.then
                                                if (next != null) show(next()) else finish(option.run(), option.deed)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                    ) {
                                        val icon = option.iconKey?.let { icons[it] }
                                        if (icon != null) {
                                            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(36.dp))
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        Column {
                                            Text(option.title, style = MaterialTheme.typography.bodyLarge)
                                            val subtitle = option.subtitle
                                            if (subtitle != null) {
                                                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (current != null && current.photos.isNotEmpty()) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 88.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 300.dp),
                            ) {
                                items(current.photos, key = { it.toString() }) { photo ->
                                    PhotoThumb(photo)
                                }
                            }
                        }

                        if (askSpeechService) {
                            Text(SPEECH_SERVICE_QUESTION, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    CritterPrefs(context).speechServiceOk = true
                                    askSpeechService = false
                                    useSpeechService()
                                }) { Text("Use it") }
                                TextButton(onClick = {
                                    askSpeechService = false
                                    try {
                                        focus.requestFocus()
                                    } catch (e: IllegalStateException) {
                                    }
                                }) { Text("I'll type") }
                            }
                        }

                        val going = pending
                        if (going != null) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { cancelPending() }) { Text("Cancel") }
                                OutlinedButton(onClick = { goAhead() }) { Text(going.goNow) }
                                Text("in $secondsLeft", style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        val permission = current?.needsPermission
                        if (permission != null) {
                            Button(onClick = { askPermission.launch(permission) }) {
                                Text(
                                    when (permission) {
                                        Manifest.permission.READ_CONTACTS -> "Allow contacts"
                                        Manifest.permission.SEND_SMS -> "Allow sending texts"
                                        Manifest.permission.CALL_PHONE -> "Allow calls"
                                        else -> "Allow photos"
                                    },
                                )
                            }
                        }


                        if (!boxFirst) {
                            suggestions()
                            box()
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Try: open camera · call Mom · 5 minute timer · check my apps",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = { if (listening) ear?.stop() else startListening() },
                            ) { Text(if (listening) "Done" else "Speak") }
                        }
                    }
                }
                }
                when (spot) {
                    AskSpot.Bottom -> {
                        faceRoom(1f)
                        panel()
                    }
                    AskSpot.Middle -> {
                        faceRoom(1f)
                        panel()
                        Spacer(Modifier.weight(0.5f))
                    }
                    AskSpot.Top -> {
                        panel()
                        faceRoom(1f)
                    }
                }
            }
        }
    }
}

/** One suggestion under the ask box: an app's icon, or a small mark for what kind it is. */
@Composable
private fun SuggestionRow(s: Suggestion, icon: ImageBitmap?, ink: Color, onPick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
    ) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        } else {
            Text(
                when (s.kind) {
                    SuggestKind.Past -> "↺"
                    SuggestKind.Contact -> "☺"
                    else -> "›"
                },
                color = ink.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier.width(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(s.text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One photo preview. Loads off the main thread; tap to open the photo in the gallery. */
@Composable
private fun PhotoThumb(photo: Uri) {
    val context = LocalContext.current
    var picture by remember(photo) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photo) {
        picture = withContext(Dispatchers.IO) { loadPhotoThumbnail(context, photo)?.asImageBitmap() }
    }

    val loaded = picture
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x33888888))
            .clickable { viewPhoto(context, photo) },
    ) {
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
