package dev.huecoder.md3agent.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class SystemSpeechRecognizer(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var finished = false

    fun start(
        language: String,
        onRms: (Float) -> Unit,
        onResult: (String?) -> Unit,
        onError: (Int) -> Unit,
    ) {
        handler.post {
            try {
                releaseLocked()
                finished = false
                val speech = SpeechRecognizer.createSpeechRecognizer(context)
                recognizer = speech
                speech.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) = Unit
                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = onRms(rmsdB)
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() = Unit

                    override fun onError(error: Int) {
                        if (finished) return
                        finished = true
                        onError(error)
                        release()
                    }

                    override fun onResults(results: Bundle?) {
                        if (finished) return
                        finished = true
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        onResult(text)
                        release()
                    }

                    override fun onPartialResults(partialResults: Bundle?) = Unit
                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    if (language.isNotBlank()) putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                }
                speech.startListening(intent)
            } catch (e: Exception) {
                if (!finished) {
                    finished = true
                    onError(SpeechRecognizer.ERROR_CLIENT)
                }
            }
        }
    }

    fun stop() {
        handler.post { runCatching { recognizer?.stopListening() } }
    }

    fun cancel() {
        handler.post { releaseLocked() }
    }

    private fun release() {
        handler.post { releaseLocked() }
    }

    private fun releaseLocked() {
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }
}

class SystemSpeechException(val code: Int) : Exception("Speech recognizer error $code")
