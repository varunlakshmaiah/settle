package dev.oneos.launcher.data

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/** T-48: the words spoken once, as if typed. No sound is kept, and nothing runs because of it. */
interface Speech {
    /** Whether this phone can listen by itself, without another screen. */
    val onThisPhone: Boolean

    /**
     * Listens once. [onWords] has what was heard so far, and [onEnd] whether anything was. [onCannot] is for a phone
     * that has no recogniser after all, or none for its language. False when it could not start.
     */
    fun listen(onWords: (String) -> Unit, onEnd: (Boolean) -> Unit, onCannot: () -> Unit): Boolean

    fun stop()

    /** The phone's own speech screen, for one that cannot. False when there is none. */
    fun handOver(): Boolean
}

/** The phone's own on-device recogniser (Android 12 on). It works with no network, and Settle has none. */
class AndroidSpeech(private val context: Context, private val onHandOver: () -> Boolean) : Speech {

    private var recognizer: SpeechRecognizer? = null

    override val onThisPhone: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    override fun listen(onWords: (String) -> Unit, onEnd: (Boolean) -> Unit, onCannot: () -> Unit): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false.also { onCannot() }
        stop()
        return try {
            val made = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = made
            made.setRecognitionListener(object : RecognitionListener {
                private fun words(results: Bundle?) = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                override fun onPartialResults(partialResults: Bundle?) { words(partialResults).let { if (it.isNotBlank()) onWords(it) } }
                override fun onResults(results: Bundle?) {
                    val heard = words(results)
                    if (heard.isNotBlank()) onWords(heard)
                    stop()
                    onEnd(heard.isNotBlank())
                }
                override fun onError(error: Int) {
                    stop()
                    // The service is there, but the phone's language has no model on it.
                    if (error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED || error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE) onCannot() else onEnd(false)
                }
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            made.startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true),
            )
            true
        } catch (e: RuntimeException) {
            stop() // no permission after all, or a recogniser that refuses
            onCannot()
            false
        }
    }

    override fun stop() {
        recognizer?.destroy()
        recognizer = null
    }

    override fun handOver(): Boolean = onHandOver()
}
