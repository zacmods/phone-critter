package com.critter.prototype

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

// Hearing the owner. On Android 12 and later many phones can turn speech into text on the phone
// itself, with no internet. The critter uses that when it can. If it can't, the phone's speech
// service is the fallback, which may send the owner's voice to Google, so it's only used once the
// owner has said yes (ListenWay in Talk.kt). Either way the microphone is open only while the
// critter is visibly listening, and Android shows its microphone dot.

/** Whether this phone can turn speech into text on the phone itself. */
fun canListenOnDevice(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 31 &&
        try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } catch (e: Exception) {
            false
        }

fun hasMicPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** How the critter will listen on this phone right now. */
fun listenWayFor(context: Context): ListenWay =
    chooseListenWay(canListenOnDevice(context), CritterPrefs(context).speechServiceOk)

/** The fallback: the phone's speech service, as a screen of its own. Used only with the owner's yes. */
fun speechServiceIntent(): Intent =
    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_PROMPT, "What should I fetch?")
        .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)

/**
 * One listen, on the phone itself. [onHeard] gets partial words as they come and the final words
 * at the end. [onMiss] gets what went wrong. Create, [start], and always [close] when done.
 * Must be used from the main thread.
 */
class OnDeviceEar(
    context: Context,
    private val onHeard: (words: String, final: Boolean) -> Unit,
    private val onMiss: (HearingProblem) -> Unit,
) {
    private val recognizer: SpeechRecognizer? =
        if (Build.VERSION.SDK_INT >= 31) {
            try {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }

    private var done = false

    fun start(): Boolean {
        val ear = recognizer ?: return false
        return try {
            ear.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}

                override fun onPartialResults(partialResults: Bundle?) {
                    firstWords(partialResults)?.let { if (!done) onHeard(it, false) }
                }

                override fun onResults(results: Bundle?) {
                    if (done) return
                    done = true
                    val words = firstWords(results)
                    if (words.isNullOrBlank()) onMiss(HearingProblem.NothingHeard) else onHeard(words, true)
                }

                override fun onError(error: Int) {
                    if (done) return
                    done = true
                    onMiss(problemFor(error))
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            ear.startListening(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Stops listening early; whatever was heard so far is used. */
    fun stop() {
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
            // Already stopped.
        }
    }

    /** Closes the microphone and lets the recognizer go. Safe to call more than once. */
    fun close() {
        done = true
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (e: Exception) {
            // Already gone.
        }
    }

    private fun firstWords(bundle: Bundle?): String? =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()

    private fun problemFor(error: Int): HearingProblem = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> HearingProblem.NothingHeard
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> HearingProblem.NoMicrophone
        12, 13 -> HearingProblem.LanguageMissing // not supported / not downloaded on this phone
        else -> HearingProblem.Broken
    }
}
