package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

class JarvisSpeechRecognizer(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    
    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText

    private val _finalText = MutableStateFlow("")
    val finalText: StateFlow<String> = _finalText

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState

    var onSpeechResultsListener: ((String) -> Unit)? = null

    init {
        // Initialize SpeechRecognizer on main thread
        try {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            _isListening.value = true
                            _errorState.value = null
                            _partialText.value = "Awaiting command, Sir..."
                        }

                        override fun onBeginningOfSpeech() {
                            _partialText.value = "Listening..."
                        }

                        override fun onRmsChanged(rmsdB: Float) {
                            // Can be used for audio visualization if needed
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            _isListening.value = false
                        }

                        override fun onError(error: Int) {
                            _isListening.value = false
                            val message = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                                SpeechRecognizer.ERROR_CLIENT -> "Client-side connector error"
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient record permissions"
                                SpeechRecognizer.ERROR_NETWORK -> "Network protocol error"
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network protocol timed out"
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognition matches found"
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Subsystem busy, please retry"
                                SpeechRecognizer.ERROR_SERVER -> "Server disconnected"
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input detected, Sir"
                                else -> "General subsystem error: $error"
                            }
                            _errorState.value = message
                            _partialText.value = ""
                        }

                        override fun onResults(results: Bundle?) {
                            _isListening.value = false
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                val resultText = matches[0]
                                _finalText.value = resultText
                                onSpeechResultsListener?.invoke(resultText)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (!matches.isNullOrEmpty()) {
                                _partialText.value = matches[0]
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
            } else {
                _errorState.value = "Speech recognition is not available on this device configuration, Sir."
            }
        } catch (e: Exception) {
            _errorState.value = "Initialization anomaly: ${e.localizedMessage}"
            Log.e("JarvisSpeech", "Speech init error", e)
        }
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            _finalText.value = ""
            _errorState.value = null
            speechRecognizer?.startListening(intent)
            _isListening.value = true
        } catch (e: Exception) {
            _errorState.value = "Execution failure: ${e.localizedMessage}"
            _isListening.value = false
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            // Ignore
        }
        _isListening.value = false
    }

    fun destroy() {
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // Ignore
        }
        speechRecognizer = null
    }
}
