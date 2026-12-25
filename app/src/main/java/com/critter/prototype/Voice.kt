package com.critter.prototype

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

// The critter's spoken voice. It uses the phone's own text-to-speech voice, which is a separate
// part of the phone: Critter hands it a short line and it plays the sound. Critter still has no
// internet access, and it picks a voice that works offline when the phone has one.
// What may be said, and when, is decided in Talk.kt.
//
// Two kinds of speech, at two volumes:
// - Alerts (something arrived): follow the notification volume, wait for the notification's own
//   chime to finish, and only when the talk level and the moment allow.
// - Replies (the owner spoke to it first): follow the media volume, like any assistant, and are
//   always spoken, because the owner started the conversation.
// While it speaks, other sounds are asked to dip, and come back up when it's done.

object Voice {
    private var speaker: TextToSpeech? = null
    private var ready = false

    /** Lines waiting for the voice to finish starting up. */
    private val waiting = ArrayList<Pair<String, Speech>>()
    private var spoken = 0
    private val main = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var focus: AudioFocusRequest? = null

    /** True while a line is being spoken, so the face's mouth can move with it. */
    var speaking by mutableStateOf(false)
        private set

    private fun conditions(context: Context): SpeakingConditions {
        val prefs = CritterPrefs(context)
        val notices = context.getSystemService(NotificationManager::class.java)
        val audio = context.getSystemService(AudioManager::class.java)
        val filter = notices?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        return SpeakingConditions(
            letMeBe = prefs.letMeBeUntil > System.currentTimeMillis(),
            doNotDisturb = filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            ringerSilenced = audio != null && audio.ringerMode != AudioManager.RINGER_MODE_NORMAL,
            inCall = audio != null && audio.mode != AudioManager.MODE_NORMAL,
        )
    }

    /**
     * Something arrived: says so aloud if the owner's talk level and the moment allow it.
     * It waits for the notification's own chime to finish first, then checks again, because
     * the owner may have switched to silent or opened Let me be in the meantime. Never throws.
     */
    fun announce(context: Context, item: BroughtItem) {
        try {
            val app = context.applicationContext
            val level = TalkLevel.byId(CritterPrefs(app).talkLevel)
            if (!maySpeak(level, conditions(app))) return
            main.postDelayed({
                try {
                    val prefs = CritterPrefs(app)
                    if (prefs.deepSleep || prefs.privacyActive()) return@postDelayed
                    if (!maySpeak(TalkLevel.byId(prefs.talkLevel), conditions(app))) return@postDelayed
                    val locked = app.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: true
                    spokenArrival(item, locked, PersonalityStore(app).style)?.let { say(app, it, Speech.Alert) }
                } catch (e: Exception) {
                    // Speaking is a nicety. It must never get in the way of notifications.
                }
            }, ANNOUNCE_DELAY_MILLIS)
        } catch (e: Exception) {
            // Same.
        }
    }

    /**
     * Someone the owner asked to hear about just wrote (0.28): said aloud at any talk level, because
     * the owner asked for exactly this. Let me be, Do Not Disturb, silent mode and calls still keep it quiet.
     * It names nobody while the phone is locked. Never throws.
     */
    fun announceWatched(context: Context, item: BroughtItem) {
        try {
            val app = context.applicationContext
            if (!maySpeak(TalkLevel.Important, conditions(app))) return
            main.postDelayed({
                try {
                    val prefs = CritterPrefs(app)
                    if (prefs.deepSleep || prefs.privacyActive()) return@postDelayed
                    if (!maySpeak(TalkLevel.Important, conditions(app))) return@postDelayed
                    val locked = app.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: true
                    say(app, watchLine(item, locked, PersonalityStore(app).style), Speech.Alert)
                } catch (e: Exception) {
                    // Speaking is a nicety. It must never get in the way of notifications.
                }
            }, ANNOUNCE_DELAY_MILLIS)
        } catch (e: Exception) {
            // Same.
        }
    }

    /** Answers the owner aloud. Only for requests they spoke, so they started the conversation. */
    fun reply(context: Context, line: String) {
        if (line.isBlank()) return
        val prefs = CritterPrefs(context)
        if (prefs.deepSleep || prefs.privacyActive()) return
        say(context, line, Speech.Reply)
    }

    /** Says [line] aloud. The first time, the voice takes a moment to start. Call from the main thread. */
    fun say(context: Context, line: String, kind: Speech = Speech.Reply) {
        appContext = context.applicationContext
        val current = speaker
        if (current != null && ready) {
            speak(current, line, kind)
            return
        }
        waiting += line to kind
        if (current != null) return // still starting up
        try {
            speaker = TextToSpeech(context.applicationContext) { status ->
                val started = speaker
                if (status == TextToSpeech.SUCCESS && started != null) {
                    ready = true
                    setUp(started)
                    for ((text, how) in waiting) speak(started, text, how)
                } else {
                    speaker = null
                }
                waiting.clear()
            }
        } catch (e: Exception) {
            speaker = null
            waiting.clear()
        }
    }

    private fun setUp(voice: TextToSpeech) {
        try {
            // Prefer a voice that needs no internet, in the same language as the phone's default voice.
            val chosen = voice.voice
            if (chosen != null && chosen.isNetworkConnectionRequired) {
                voice.voices
                    ?.firstOrNull { !it.isNetworkConnectionRequired && it.locale == chosen.locale }
                    ?.let { voice.voice = it }
            }
        } catch (e: Exception) {
            // The phone's default voice is fine.
        }
        voice.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                main.post { speaking = true }
            }
            override fun onDone(utteranceId: String?) = finished()
            @Deprecated("Needed by older Android versions")
            override fun onError(utteranceId: String?) = finished()
            override fun onError(utteranceId: String?, errorCode: Int) = finished()
        })
    }

    private fun speak(voice: TextToSpeech, line: String, kind: Speech) {
        try {
            spoken++
            val stream = if (kind == Speech.Alert) AudioManager.STREAM_NOTIFICATION else AudioManager.STREAM_MUSIC
            val params = Bundle().apply { putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, stream) }
            // Its personality sets how fast and how high it speaks.
            appContext?.let { app ->
                // From 0.31 its dials set them smoothly.
                val character = PersonalityStore(app).character
                voice.setSpeechRate(character.speechRate)
                voice.setPitch(character.speechPitch)
            }
            dipOthers(kind)
            voice.speak(line, TextToSpeech.QUEUE_ADD, params, "critter-$spoken")
        } catch (e: Exception) {
            finished()
        }
    }

    /** Asks other sounds (music, a video) to dip while it speaks. */
    private fun dipOthers(kind: Speech) {
        val app = appContext ?: return
        try {
            if (focus != null) return
            val audio = app.getSystemService(AudioManager::class.java) ?: return
            val usage = if (kind == Speech.Alert) AudioAttributes.USAGE_NOTIFICATION else AudioAttributes.USAGE_ASSISTANT
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .build()
            audio.requestAudioFocus(request)
            focus = request
        } catch (e: Exception) {
            // Speaking over the other sound is fine.
        }
    }

    /** A line ended. Once nothing more is queued, other sounds come back up. Called from the voice's own thread. */
    private fun finished() {
        main.post {
            val voice = speaker
            val stillTalking = try {
                voice != null && voice.isSpeaking
            } catch (e: Exception) {
                false
            }
            if (!stillTalking) {
                speaking = false
                letOthersBack()
            }
        }
    }

    private fun letOthersBack() {
        val request = focus ?: return
        focus = null
        try {
            appContext?.getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(request)
        } catch (e: Exception) {
            // Nothing to give back.
        }
    }

    /** Stops mid-sentence, for example when the owner starts speaking. The voice stays ready. */
    fun quiet() {
        try {
            speaker?.stop()
        } catch (e: Exception) {
            // Already quiet.
        }
        main.removeCallbacksAndMessages(null)
        speaking = false
        letOthersBack()
    }

    /** Stops talking and lets the voice go, for privacy mode, deep sleep and Silent. */
    fun hush() {
        quiet()
        try {
            speaker?.shutdown()
        } catch (e: Exception) {
            // Already gone.
        }
        speaker = null
        ready = false
        waiting.clear()
    }

    /** Android's page for choosing the phone's assistant app, where the owner can pick Critter. */
    fun openAssistantSettings(context: Context): Boolean =
        startActivitySafely(context, Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)) ||
            startActivitySafely(context, Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
}
