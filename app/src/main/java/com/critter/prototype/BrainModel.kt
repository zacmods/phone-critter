package com.critter.prototype

import android.app.ActivityManager
import android.content.Context
import android.app.ApplicationExitInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.ExperimentalApi
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.OpenApiTool
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.tool
import java.io.File
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

// The critter's brain: a small AI model that runs on the phone itself, with Google's LiteRT-LM engine.
//
// Rules it lives by:
// - It's asleep (not loaded, using no memory) until someone opens the ask bar or the brain's test box.
// - It goes back to sleep after a minute without requests, and right away when the critter
//   leaves the screen, goes into privacy mode or deep sleep.
// - It never touches the internet. The brain file is copied onto the phone by the owner.
// - If the app ever dies while the brain is loading or thinking, the brain switches itself off.
// - It doesn't remember anything. Every request starts fresh.
//
// How it's fast (0.8): before every request the brain must read its instructions and action list,
// about 500 to 700 tokens, while the request itself is only about 15. So it reads them once when
// it wakes, into a "ready" conversation, and every request starts from a copy of that one
// (Conversation.clone, new in LiteRT-LM 0.19). The copy shares what was read, so it costs almost
// nothing. If copying ever fails, it falls back to re-reading into a spare after each answer, and
// if even that fails, to reading everything for each request, like 0.7 did.

enum class BrainState {
    NoFile,   // no brain file copied in yet
    Off,      // switched off: by the owner, privacy mode, deep sleep, or after a crash
    Asleep,   // the file is ready but not loaded, so it uses no memory
    Waking,   // loading the file
    Awake,    // loaded and ready
    Thinking, // working on a request
    Copying,  // copying a new brain file in
}

/** What the brain made of one request. [heard] is its raw answer, for the test box. [failed] means the engine had an error. */
class BrainAnswer(val request: FetchRequest?, val heard: String, val millis: Long, val failed: Boolean = false)

/** A tool described by ready-made JSON. The critter acts on the answers itself, so execute() is never used. */
private class JsonTool(private val json: String) : OpenApiTool {
    override fun getToolDescriptionJsonString(): String = json
    override fun execute(paramsJsonString: String): String = "{}"
}

object BrainModel {
    private const val IDLE_MILLIS = 60_000L
    private const val THINK_LIMIT_SECONDS = 90L
    private const val SPEED_TEST_LIMIT_MINUTES = 20L

    var state by mutableStateOf(BrainState.Asleep)
        private set

    /** Something the owner should know, like why the brain didn't load. Null when all is well. */
    var note by mutableStateOf<String?>(null)
        private set

    /** What the brain has done since the critter started. */
    var stats by mutableStateOf(BrainStats())
        private set

    /** How long the last wake-up took, in milliseconds. 0 before the first one. */
    var lastWakeMillis by mutableStateOf(0L)
        private set

    /** True while the speed test is running. */
    var speedTesting by mutableStateOf(false)
        private set

    // All work with the engine happens on this one background thread, one job at a time.
    private val worker = Executors.newSingleThreadScheduledExecutor { job ->
        Thread(job, "critter-brain").apply { isDaemon = true }
    }
    private var engine: Engine? = null
    private var engineSetting: BrainSetting? = null
    private var engineWording = BrainWording.Original

    /** The conversation that has already read the instructions and actions. Requests start from copies of it. */
    private var ready: Conversation? = null
    private var readAhead = ReadAhead.Copy
    private var preReadMillis = 0L
    private var prefaceTokens = 0

    private var idleTimer: ScheduledFuture<*>? = null
    @Volatile private var loaded = false
    private var checkedLastRun = false

    fun brainFile(context: Context): File = File(context.applicationContext.noBackupFilesDir, "brain/fetch.litertlm")

    fun hasFile(context: Context): Boolean = brainFile(context).length() > 0L

    fun fileSizeText(context: Context): String = "${brainFile(context).length() / (1024 * 1024)} MB"

    /** Which action wording the brain file was trained on. */
    fun wording(context: Context): BrainWording {
        val prefs = CritterPrefs(context.applicationContext)
        val stored = BrainWording.byId(prefs.brainWording)
        // Picked under an older version that didn't know this file's list: put it right, unless the
        // owner chose the list by hand. Needs the file's name, which is kept from 0.24.1.
        val named = taggedWording(prefs.brainFileName)
        if (named != null && named != stored && !prefs.brainWordingByHand && prefs.brainWording != null) {
            prefs.brainWording = named.id
            prefs.speedResults = null
            return named
        }
        return stored
    }

    /** How the brain runs: the speed test's pick, or the standard setting. Never one that closed the app. */
    fun currentSetting(context: Context): BrainSetting {
        val prefs = CritterPrefs(context.applicationContext)
        val chosen = BrainSetting.byId(prefs.brainSetting)
        return if (chosen.id in prefs.brainBadSettings) BrainSetting.standard else chosen
    }

    /** Goes back to the standard setting. Takes effect the next time the brain wakes. */
    fun useStandardSetting(context: Context) {
        CritterPrefs(context.applicationContext).brainSetting = null
        sleepNow()
    }

    /** Why the app stopped last time, from Android's record. [crash] is null when there's no record. */
    private class StopRecord(val crash: Boolean?, val lowMemory: Boolean, val onScreen: Boolean, val why: String)

    /** Android's record of the app's last stop (Android 11 and later). */
    private fun lastStop(context: Context): StopRecord {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return StopRecord(null, false, false, "the phone keeps no record of why")
        val info = recentExits(context, 1).firstOrNull() ?: return StopRecord(null, false, false, "the phone's record was empty")
        val onScreen = info.wasOnScreen()
        val crash = info.reason == ApplicationExitInfo.REASON_CRASH ||
            info.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
            info.reason == ApplicationExitInfo.REASON_ANR
        val lowMemory = info.reason == ApplicationExitInfo.REASON_LOW_MEMORY
        val why = exitReasonWords(info.reason) + if (onScreen) ", with the critter on screen" else ", in the background"
        return StopRecord(crash, lowMemory, onScreen, why)
    }

    /** If the app died while the brain was working, deal with it. Checked once per start. */
    @Synchronized
    private fun checkLastRun(context: Context, prefs: CritterPrefs) {
        if (checkedLastRun) return
        checkedLastRun = true
        val trying = prefs.speedTestTrying
        if (trying != null) {
            // The speed test was trying a setting when the app died. Blame that setting, not the brain.
            prefs.speedTestTrying = null
            prefs.brainWorking = false
            prefs.brainBadSettings = prefs.brainBadSettings + trying
            if (prefs.brainSetting == trying) prefs.brainSetting = null
            note = "The app closed while the speed test was trying the ${BrainSetting.byId(trying).label}, so the " +
                "critter won't use that one. The brain is still on. Run the speed test again to finish the others."
            return
        }
        if (prefs.brainWorking) {
            prefs.brainWorking = false
            // 0.27.4: on the A15 the brain was found switched off with no one knowing why; Android had been
            // stopping the app in the background. Now only a stop the brain may have caused switches it off.
            val stop = lastStop(context)
            if (!brainSwitchesOff(stop.crash, stop.lowMemory, stop.onScreen)) {
                prefs.brainLastStop = "The app stopped while the brain was working (${stop.why}). Not the brain's doing, so it stayed on."
                return
            }
            prefs.brainLastStop = "The app stopped while the brain was working (${stop.why}), so the brain switched itself off."
            prefs.brainOn = false
            val custom = prefs.brainSetting != null && BrainSetting.byId(prefs.brainSetting) != BrainSetting.standard
            prefs.brainSetting = null
            note = "The critter stopped while its brain was working last time, so the brain switched " +
                "itself off to be safe" + (if (custom) " and went back to the standard setting" else "") +
                ". You can switch it back on."
        }
    }

    /** Why the brain can't be used right now, or null if it can. */
    fun blocker(context: Context): String? {
        val prefs = CritterPrefs(context.applicationContext)
        checkLastRun(context.applicationContext, prefs)
        return when {
            !hasFile(context) -> "No brain file yet."
            !prefs.brainOn -> "Switched off."
            prefs.deepSleep -> "Off while the critter is in deep sleep."
            prefs.privacyActive() -> "Off during privacy mode."
            else -> null
        }
    }

    fun usable(context: Context): Boolean = blocker(context) == null

    /** Brings [state] up to date. Call when a screen showing it opens. */
    fun refresh(context: Context) {
        val why = blocker(context)
        state = when {
            state == BrainState.Copying -> state
            !hasFile(context) -> BrainState.NoFile
            why != null -> BrainState.Off
            state == BrainState.Waking || state == BrainState.Thinking -> state
            loaded -> BrainState.Awake
            else -> BrainState.Asleep
        }
    }

    fun switchOn(context: Context, on: Boolean) {
        CritterPrefs(context.applicationContext).brainOn = on
        note = null
        if (!on) sleepNow()
        refresh(context)
    }

    /** Starts loading in the background, so it's ready by the time a request is typed. */
    fun warmUp(context: Context) {
        if (!usable(context)) return
        val app = context.applicationContext
        worker.execute {
            if (wake(app)) scheduleSleep()
        }
    }

    /** Unloads right away and frees the memory. Safe to call any time, from any thread. */
    fun sleepNow() {
        worker.execute { unload() }
    }

    /** Asks the brain what [text] means. Blocks until it answers, so call it off the main thread. */
    fun understand(context: Context, text: String): BrainAnswer? {
        if (!usable(context)) return null
        val app = context.applicationContext
        return try {
            worker.submit(Callable { think(app, text) }).get(THINK_LIMIT_SECONDS, TimeUnit.SECONDS)
        } catch (e: Exception) {
            note = "The brain took too long to answer."
            null
        }
    }

    // ---- Everything below runs on the worker thread. ----

    private fun freeMemory(app: Context): ActivityManager.MemoryInfo {
        val memory = ActivityManager.MemoryInfo()
        (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        return memory
    }

    /** Loads the brain with [setting] and reads its instructions ahead. True when it's ready. */
    private fun wake(app: Context, setting: BrainSetting = currentSetting(app)): Boolean {
        val wording = wording(app)
        if (engine != null && engineSetting == setting && engineWording == wording) return true
        if (engine != null) unload()
        val file = brainFile(app)
        if (!file.exists()) {
            state = BrainState.NoFile
            return false
        }
        val memory = freeMemory(app)
        if (!enoughMemoryFor(file.length(), memory.availMem, memory.lowMemory)) {
            note = "Not enough free memory to wake the brain right now " +
                "(${memory.availMem / (1024 * 1024)} MB free). Closing some apps may help."
            state = BrainState.Asleep
            return false
        }

        state = BrainState.Waking
        val prefs = CritterPrefs(app)
        prefs.brainWorking = true
        val started = SystemClock.elapsedRealtime()
        var fresh: Engine? = null
        try {
            fresh = Engine(
                EngineConfig(
                    modelPath = file.absolutePath,
                    backend = if (setting.gpu) Backend.GPU() else Backend.CPU(threadCount = setting.threads),
                    // Lets the second wake-up be faster. Android may clear it; that's fine.
                    cacheDir = app.cacheDir.path,
                ),
            )
            fresh.initialize()
            engine = fresh
            engineSetting = setting
            engineWording = wording
            loaded = true
            lastWakeMillis = SystemClock.elapsedRealtime() - started

            readAhead = ReadAhead.Copy
            preRead(fresh)

            val after = freeMemory(app)
            val mb = 1024L * 1024
            stats = stats.copy(
                wakes = stats.wakes + 1,
                lastWakeMillis = lastWakeMillis,
                freeBeforeMb = memory.availMem / mb,
                freeAfterMb = after.availMem / mb,
                phoneMemoryMb = memory.totalMem / mb,
                setting = setting.label,
                preReadMillis = preReadMillis,
                prefaceTokens = prefaceTokens,
                readAhead = readAhead,
            )
            note = null
            state = BrainState.Awake
            return true
        } catch (t: Throwable) {
            if (engine == null) {
                try {
                    fresh?.close()
                } catch (ignored: Throwable) {
                    // It never finished loading.
                }
            } else {
                unload()
            }
            note = "The brain file wouldn't load" +
                (if (setting != BrainSetting.standard) " on the ${setting.label}" else "") +
                ": ${t.message ?: t.javaClass.simpleName}"
            state = BrainState.Asleep
            return false
        } finally {
            prefs.brainWorking = false
        }
    }

    /**
     * Reads the instructions and actions into [ready], so requests don't have to.
     * If that doesn't work, every request reads them itself from now on.
     */
    private fun preRead(awake: Engine) {
        closeReady()
        val started = SystemClock.elapsedRealtime()
        try {
            val conversation = awake.createConversation(conversationConfig(preRead = true))
            ready = conversation
            preReadMillis = SystemClock.elapsedRealtime() - started
            prefaceTokens = try {
                conversation.getTokenCount()
            } catch (t: Throwable) {
                0
            }
        } catch (t: Throwable) {
            readAhead = ReadAhead.Fresh
            preReadMillis = 0
        }
    }

    /** After an answer in spare mode: read ahead again, so the next request is fast too. */
    private fun refill(app: Context) {
        val awake = engine ?: return
        if (ready != null || readAhead != ReadAhead.Spare) return
        val prefs = CritterPrefs(app)
        prefs.brainWorking = true
        try {
            preRead(awake)
            stats = stats.copy(preReadMillis = preReadMillis, readAhead = readAhead)
        } finally {
            prefs.brainWorking = false
        }
    }

    /** A conversation for one request, as fast as this engine allows. The caller closes it. */
    private fun conversationFor(awake: Engine): Conversation {
        val base = ready
        if (base != null && readAhead == ReadAhead.Copy) {
            try {
                return base.clone()
            } catch (t: Throwable) {
                readAhead = ReadAhead.Spare
            }
        }
        if (base != null) {
            // Spare mode: this one is used up; a new one is read after the answer.
            ready = null
            return base
        }
        return awake.createConversation(conversationConfig(preRead = false))
    }

    /** Asks the brain one thing. Doesn't touch the stats, so the speed test can use it too. */
    private fun ask(awake: Engine, text: String): BrainAnswer {
        val started = SystemClock.elapsedRealtime()
        val copying = readAhead == ReadAhead.Copy && ready != null
        try {
            val reply = conversationFor(awake).use { it.sendMessage(text) }
            val millis = SystemClock.elapsedRealtime() - started
            val call = reply.toolCalls.firstOrNull()
                ?: return BrainAnswer(null, "No action. It said: \"${reply.toString().trim().take(120)}\"", millis)
            return BrainAnswer(
                request = requestFromToolCall(call.name, call.arguments),
                heard = describeToolCall(call.name, call.arguments),
                millis = millis,
            )
        } catch (t: Throwable) {
            // If a copy went wrong, don't trust copies again until the next wake-up.
            if (copying) readAhead = ReadAhead.Spare
            return BrainAnswer(
                null, "Error: ${t.message ?: t.javaClass.simpleName}",
                SystemClock.elapsedRealtime() - started, failed = true,
            )
        }
    }

    private fun think(app: Context, text: String): BrainAnswer {
        idleTimer?.cancel(false)
        if (!wake(app)) return BrainAnswer(null, note ?: "The brain didn't wake up.", 0L, failed = true)
        val awake = engine ?: return BrainAnswer(null, "The brain didn't wake up.", 0L, failed = true)

        state = BrainState.Thinking
        val prefs = CritterPrefs(app)
        prefs.brainWorking = true
        try {
            val answer = ask(awake, text)
            if (!answer.failed) {
                stats = stats.copy(
                    requests = stats.requests + 1,
                    thinkMillis = stats.thinkMillis + answer.millis,
                    slowestMillis = maxOf(stats.slowestMillis, answer.millis),
                    readAhead = readAhead,
                )
            }
            return answer
        } finally {
            prefs.brainWorking = false
            if (engine != null) state = BrainState.Awake
            if (readAhead == ReadAhead.Spare && ready == null) worker.execute { refill(app) }
            scheduleSleep()
        }
    }

    /**
     * The same setup for every request: instructions, the actions it may pick, and how it picks.
     * With [preRead], the engine reads the instructions and actions as soon as the conversation is made.
     */
    private fun conversationConfig(preRead: Boolean) = ConversationConfig(
        systemInstruction = Contents.of(BRAIN_INSTRUCTION),
        tools = brainToolsFor(engineWording).map { tool(JsonTool(it.json)) },
        // Always pick the most likely answer, so the same request gets the same result.
        samplerConfig = SamplerConfig(topK = 1, topP = 1.0, temperature = 0.0),
        automaticToolCalling = false,
        prefillPrefaceOnInit = preRead,
        maxOutputToken = 96,
    )

    /**
     * Exactly what the brain would be shown for [text], as one block of text, without running it.
     * For checking that its instructions and actions reach it. Blocks, so call it off the main thread.
     */
    @OptIn(ExperimentalApi::class)
    fun showPrompt(context: Context, text: String): String {
        if (!usable(context)) return blocker(context) ?: "The brain isn't available."
        val app = context.applicationContext
        return try {
            worker.submit(
                Callable {
                    idleTimer?.cancel(false)
                    try {
                        if (!wake(app)) {
                            note ?: "The brain didn't wake up."
                        } else {
                            val awake = engine ?: return@Callable "The brain didn't wake up."
                            awake.createConversation(conversationConfig(preRead = false)).use { conversation ->
                                conversation.renderPrefaceIntoString() +
                                    conversation.renderMessageIntoString(Message.user(text))
                            }
                        }
                    } catch (t: Throwable) {
                        "Couldn't show it: ${t.message ?: t.javaClass.simpleName}"
                    } finally {
                        scheduleSleep()
                    }
                },
            ).get(THINK_LIMIT_SECONDS, TimeUnit.SECONDS)
        } catch (e: Exception) {
            "It took too long."
        }
    }

    // ---- The speed test ----

    /**
     * Tries every setting in turn and keeps the fastest. For each: wake up, one request read from
     * scratch the old way (for comparison), then the 10 practice requests the new way.
     * Blocks for a minute or more, so call it off the main thread. [onProgress] gets a line to show.
     * Returns the results, also saved for later.
     */
    fun speedTest(context: Context, onProgress: (String) -> Unit): String {
        if (!usable(context)) return blocker(context) ?: "The brain isn't available."
        val app = context.applicationContext
        speedTesting = true
        return try {
            worker.submit(Callable { runSpeedTest(app, onProgress) }).get(SPEED_TEST_LIMIT_MINUTES, TimeUnit.MINUTES)
        } catch (e: Exception) {
            "The speed test took too long and stopped."
        } finally {
            speedTesting = false
        }
    }

    private fun runSpeedTest(app: Context, onProgress: (String) -> Unit): String {
        idleTimer?.cancel(false)
        val prefs = CritterPrefs(app)
        val statsBefore = stats
        val results = ArrayList<SpeedResult>()
        val skip = prefs.brainBadSettings
        val all = BrainSetting.entries
        try {
            for ((index, setting) in all.withIndex()) {
                val step = "Trying ${index + 1} of ${all.size}, the ${setting.label}."
                if (setting.id in skip) {
                    results += SpeedResult(setting, problem = "It closed the app in an earlier speed test, so it was skipped.")
                    continue
                }
                onProgress("$step Waking up...")
                unload()
                prefs.speedTestTrying = setting.id
                try {
                    results += trySetting(app, setting) { onProgress("$step $it") }
                } finally {
                    prefs.speedTestTrying = null
                }
            }
        } finally {
            unload()
            stats = statsBefore
            note = null
        }
        val winner = pickFastest(results)
        if (winner != null) prefs.brainSetting = winner.id
        val text = describeSpeedResults(results, winner)
        prefs.speedResults = text
        refresh(app)
        return text
    }

    private fun trySetting(app: Context, setting: BrainSetting, progress: (String) -> Unit): SpeedResult {
        if (!wake(app, setting)) return SpeedResult(setting, problem = note ?: "It wouldn't wake up.")
        val awake = engine ?: return SpeedResult(setting, problem = "It wouldn't wake up.")
        val wakeMillis = lastWakeMillis
        val firstPreRead = preReadMillis

        progress("One request read from scratch, the old way...")
        val scratchStarted = SystemClock.elapsedRealtime()
        val fromScratch = try {
            awake.createConversation(conversationConfig(preRead = false)).use { it.sendMessage(brainExamples.first().ask) }
            SystemClock.elapsedRealtime() - scratchStarted
        } catch (t: Throwable) {
            0L
        }

        var right = 0
        var tried = 0
        var total = 0L
        for ((index, example) in brainExamples.withIndex()) {
            progress("Practice request ${index + 1} of ${brainExamples.size}...")
            // In spare mode the spare is read between requests, outside the timing, like in real use.
            if (readAhead == ReadAhead.Spare && ready == null) preRead(awake)
            val answer = ask(awake, example.ask)
            if (answer.failed) return SpeedResult(setting, problem = answer.heard)
            tried++
            total += answer.millis
            if (brainGotItRight(answer.request, example.wanted)) right++
        }
        return SpeedResult(
            setting = setting,
            wakeMillis = wakeMillis,
            preReadMillis = firstPreRead,
            fromScratchMillis = fromScratch,
            right = right,
            tried = tried,
            answerMillis = total,
            readAhead = readAhead,
        )
    }

    private fun scheduleSleep() {
        idleTimer?.cancel(false)
        idleTimer = worker.schedule({ unload() }, IDLE_MILLIS, TimeUnit.MILLISECONDS)
    }

    private fun closeReady() {
        val old = ready
        ready = null
        try {
            old?.close()
        } catch (t: Throwable) {
            // Already closed.
        }
    }

    private fun unload() {
        idleTimer?.cancel(false)
        idleTimer = null
        closeReady()
        val old = engine
        engine = null
        engineSetting = null
        loaded = false
        if (old != null) {
            try {
                old.close()
            } catch (t: Throwable) {
                // Already closed, or never finished loading. Either way it's gone.
            }
        }
        if (state == BrainState.Awake || state == BrainState.Waking || state == BrainState.Thinking) {
            state = BrainState.Asleep
        }
    }

    // ---- Adding and removing the brain file. Call these off the main thread. ----

    /** Waits for the brain to be unloaded, so its file can be replaced or deleted. */
    private fun unloadAndWait() {
        try {
            worker.submit(Callable { unload() }).get(30, TimeUnit.SECONDS)
        } catch (e: Exception) {
            // Carry on: the worst case is a failed copy, reported below.
        }
    }

    /** The engine's speed-up files for the brain, which must go when the brain file changes. */
    private fun deleteCaches(app: Context) {
        val name = brainFile(app).name
        for (dir in listOf(app.cacheDir, brainFile(app).parentFile)) {
            dir?.listFiles()?.filter { isBrainCache(it.name, name) }?.forEach { it.delete() }
        }
    }

    /**
     * Copies a brain file the owner picked into the critter's private storage.
     * Returns null when it worked, or what went wrong. [onProgress] gets a whole-number percent.
     * [fileName] tells which action wording the brain was trained on (see wordingForFileName).
     */
    fun importFile(context: Context, uri: Uri, totalBytes: Long, fileName: String?, onProgress: (Int) -> Unit): String? {
        val app = context.applicationContext
        state = BrainState.Copying
        note = null
        unloadAndWait()
        val target = brainFile(app)
        val dir = target.parentFile ?: return "Couldn't find the critter's storage."
        dir.mkdirs()
        // Old speed-up files go first, before the copy exists, so the cleanup can never touch the copy.
        deleteCaches(app)
        val temp = File(dir, BRAIN_COPY_NAME)
        try {
            if (totalBytes > 0 && dir.usableSpace < totalBytes + 50L * 1024 * 1024) {
                return "There isn't enough free storage for the brain file."
            }
            val input = app.contentResolver.openInputStream(uri) ?: return "Couldn't open that file."
            input.use { stream ->
                val head = ByteArray(8)
                var got = 0
                while (got < 8) {
                    val n = stream.read(head, got, 8 - got)
                    if (n < 0) break
                    got += n
                }
                if (!looksLikeBrainFile(head.copyOf(got))) {
                    return "That isn't a brain file. Brain files end in .litertlm."
                }
                temp.outputStream().use { out ->
                    out.write(head, 0, got)
                    val buffer = ByteArray(1024 * 1024)
                    var copied = got.toLong()
                    var lastPercent = -1
                    while (true) {
                        val n = stream.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        copied += n
                        if (totalBytes > 0) {
                            val percent = (copied * 100 / totalBytes).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
            }
            target.delete()
            if (!temp.exists()) return "Couldn't save the brain file: the copy went missing."
            if (!temp.renameTo(target)) return "Couldn't save the brain file."
            val prefs = CritterPrefs(app)
            prefs.brainOn = true
            prefs.brainWording = wordingForFileName(fileName).id
            prefs.brainFileName = fileName
            prefs.brainWordingByHand = false
            // A different brain may run at a different speed, so the old results no longer apply.
            prefs.speedResults = null
            return null
        } catch (e: Exception) {
            return "Copying stopped: ${e.message ?: e.javaClass.simpleName}"
        } finally {
            temp.delete()
            state = BrainState.Asleep
            refresh(app)
        }
    }

    /** Deletes the brain file and frees its storage. */
    fun removeFile(context: Context) {
        val app = context.applicationContext
        unloadAndWait()
        brainFile(app).delete()
        deleteCaches(app)
        val prefs = CritterPrefs(app)
        prefs.brainWording = null
        prefs.brainFileName = null
        prefs.brainWordingByHand = false
        prefs.speedResults = null
        note = null
        refresh(app)
    }

    /**
     * Sets which action list the brain was trained on, when the file name didn't tell.
     * The brain reads the new list the next time it wakes.
     */
    fun setWording(context: Context, to: BrainWording) {
        val prefs = CritterPrefs(context.applicationContext)
        prefs.brainWordingByHand = true
        if (prefs.brainWording == to.id) return
        prefs.brainWording = to.id
        prefs.speedResults = null
        sleepNow()
    }

    /** A sentence about how the brain is doing, for the Controls panel. */
    fun describe(context: Context): String = when (state) {
        BrainState.NoFile -> "No brain yet. Copy a brain file onto the phone, then choose it below."
        BrainState.Off -> blocker(context) ?: "Off."
        BrainState.Asleep -> "Asleep (${fileSizeText(context)}). It wakes when you open the ask bar and uses no memory until then."
        BrainState.Waking -> "Waking up..."
        BrainState.Awake -> "Awake" +
            (if (lastWakeMillis > 0) String.format(Locale.US, " (woke in %.1f s)", lastWakeMillis / 1000.0) else "") +
            ". It goes back to sleep after a minute without requests."
        BrainState.Thinking -> "Thinking..."
        BrainState.Copying -> "Copying the brain file..."
    }
}
