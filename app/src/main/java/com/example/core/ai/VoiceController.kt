package com.example.core.ai

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.core.dsa.AssistantPersona
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

/**
 * Safe wrapper around Android TextToSpeech and SpeechRecognizer.
 * Provides graceful status callbacks if TTS/STT hardware or engines are unavailable.
 */
class VoiceController(
    private val context: Context,
    private val onTtsReady: (Boolean, String) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onListeningChanged: (Boolean) -> Unit,
    private val onSpeechResult: (String) -> Unit,
    private val onSpeechError: (String) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var pendingSpeak: Pair<String, AssistantPersona>? = null
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.w(TAG, "TTS unavailable", e)
            onTtsReady(false, "Audio TTS engine unavailable — text briefing fallback active.")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ttsInitialized = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeakingChanged(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingChanged(false)
                }
            })
            onTtsReady(true, "TTS Audio Online")
            pendingSpeak?.let { (text, persona) ->
                pendingSpeak = null
                speak(text, persona)
            }
        } else {
            ttsInitialized = false
            onTtsReady(false, "TTS voice pack unavailable — text briefing fallback active.")
        }
    }

    fun speak(text: String, persona: AssistantPersona) {
        val clean = text.replace(Regex("[*_#`]"), "").take(1200)
        if (!ttsInitialized || tts == null) {
            pendingSpeak = clean to persona
            return
        }
        try {
            val desiredLocale = when (persona) {
                AssistantPersona.OSMAN -> Locale.forLanguageTag("ur-PK")
                AssistantPersona.KAMRAN -> Locale.US
            }
            val avail = tts?.isLanguageAvailable(desiredLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                tts?.language = desiredLocale
            } else {
                tts?.language = Locale.US
            }
            tts?.setSpeechRate(persona.speechRate)
            tts?.setPitch(persona.pitch)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.w(TAG, "Failed speaking text", e)
            onSpeakingChanged(false)
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
        onSpeakingChanged(false)
    }

    fun startListening(persona: AssistantPersona) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onSpeechError("Speech recognition service is not available on this device.")
            return
        }
        try {
            stopSpeaking()
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            }
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
                override fun onBeginningOfSpeech() = onListeningChanged(true)
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = onListeningChanged(false)
                override fun onError(error: Int) {
                    onListeningChanged(false)
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission denied."
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Please try again."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network error during voice recognition."
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                        else -> "Voice input unavailable (code $error)."
                    }
                    onSpeechError(msg)
                }

                override fun onResults(results: Bundle?) {
                    onListeningChanged(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        onSpeechResult(text)
                    } else {
                        onSpeechError("Empty voice capture. Try speaking closer to the microphone.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                val lang = if (persona == AssistantPersona.OSMAN) "ur-PK" else "en-US"
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            onListeningChanged(false)
            onSpeechError("Could not start microphone: ${e.localizedMessage ?: "error"}")
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        onListeningChanged(false)
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
    }
}
