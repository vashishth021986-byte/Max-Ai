package com.example.device

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Lightweight local wake-word listener for Max AI.
 * Continuously listens in low-power loop for trigger phrases like "Max", "Hey Max", "Suno Max".
 * When detected, fires [onWakeWordTriggered] and optionally plays an instant audio activation tone.
 */
class LocalWakeWordDetector(
    private val context: Context,
    private val onWakeWordTriggered: (phrase: String) -> Unit
) {
    private val tag = "LocalWakeWord"

    private var speechRecognizer: SpeechRecognizer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _lastDetectedWakePhrase = MutableStateFlow<String?>(null)
    val lastDetectedWakePhrase: StateFlow<String?> = _lastDetectedWakePhrase.asStateFlow()

    private val _wakeSensitivity = MutableStateFlow(WakeSensitivity.MEDIUM)
    val wakeSensitivity: StateFlow<WakeSensitivity> = _wakeSensitivity.asStateFlow()

    private val _chosenWakeWord = MutableStateFlow("Hey Max")
    val chosenWakeWord: StateFlow<String> = _chosenWakeWord.asStateFlow()

    private val _playChimeOnWake = MutableStateFlow(true)
    val playChimeOnWake: StateFlow<Boolean> = _playChimeOnWake.asStateFlow()

    private var isIntentionalStop = false
    private var isExecutingWakeAction = false

    private val wakeKeywords = listOf(
        "max",
        "hey max",
        "hi max",
        "hello max",
        "suno max",
        "sun max",
        "ok max",
        "okay max",
        "max bhai",
        "boss max",
        "mex",
        "he max",
        "ay max"
    )

    enum class WakeSensitivity {
        LOW,
        MEDIUM,
        HIGH
    }

    fun setChosenWakeWord(word: String) {
        _chosenWakeWord.value = word
    }

    fun setSensitivity(sensitivity: WakeSensitivity) {
        _wakeSensitivity.value = sensitivity
    }

    fun setPlayChime(play: Boolean) {
        _playChimeOnWake.value = play
    }

    fun startContinuousMonitoring() {
        if (_isMonitoring.value) return
        isIntentionalStop = false
        _isMonitoring.value = true
        startListeningCycle()
    }

    fun pauseMonitoring() {
        isIntentionalStop = true
        _isMonitoring.value = false
        stopInternalRecognizer()
    }

    fun resumeMonitoring() {
        if (!_isMonitoring.value) {
            startContinuousMonitoring()
        }
    }

    private fun startListeningCycle() {
        if (isIntentionalStop || isExecutingWakeAction) return

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.w(tag, "Speech recognizer is not available on this device")
            _isMonitoring.value = false
            return
        }

        mainHandler.post {
            try {
                stopInternalRecognizer()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {}

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {}

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {}

                        override fun onError(error: Int) {
                            if (isIntentionalStop || isExecutingWakeAction) return
                            // Restart monitoring loop after brief backoff
                            mainHandler.postDelayed({
                                if (_isMonitoring.value && !isExecutingWakeAction) {
                                    startListeningCycle()
                                }
                            }, 500)
                        }

                        override fun onResults(results: Bundle?) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            checkMatchesForWakeWord(matches)
                            if (_isMonitoring.value && !isExecutingWakeAction) {
                                mainHandler.postDelayed({ startListeningCycle() }, 300)
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            if (checkMatchesForWakeWord(matches)) {
                                // Detected on partial results for ultra-low latency!
                                stopInternalRecognizer()
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.ENGLISH.toString())
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
                }

                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(tag, "Error starting wake-word cycle", e)
                mainHandler.postDelayed({
                    if (_isMonitoring.value && !isExecutingWakeAction) {
                        startListeningCycle()
                    }
                }, 1000)
            }
        }
    }

    private fun checkMatchesForWakeWord(matches: ArrayList<String>?): Boolean {
        if (matches.isNullOrEmpty()) return false

        for (raw in matches) {
            val text = raw.lowercase(Locale.ROOT).trim()

            // 1. Direct match with chosen wake word
            val chosen = _chosenWakeWord.value.lowercase(Locale.ROOT)
            val isCustomMatch = text.contains(chosen)

            // 2. Keyword list match
            val isKeywordMatch = wakeKeywords.any { kw ->
                text.contains(kw) || text.startsWith(kw) || text.endsWith(kw)
            }

            // 3. Phonetic / loose matching for High sensitivity
            val isFuzzyMatch = if (_wakeSensitivity.value == WakeSensitivity.HIGH) {
                text.contains("max") || text.contains("mak") || text.contains("macks") || text.contains("backs")
            } else {
                false
            }

            if (isCustomMatch || isKeywordMatch || isFuzzyMatch) {
                triggerWakeWord(raw)
                return true
            }
        }
        return false
    }

    private fun triggerWakeWord(matchedText: String) {
        if (isExecutingWakeAction) return
        isExecutingWakeAction = true

        _lastDetectedWakePhrase.value = matchedText
        stopInternalRecognizer()

        if (_playChimeOnWake.value) {
            playActivationChime()
        }

        // Notify callback
        scope.launch {
            onWakeWordTriggered(matchedText)
        }

        // Allow resetting after 3 seconds for next wake cycle
        mainHandler.postDelayed({
            isExecutingWakeAction = false
            if (_isMonitoring.value) {
                startListeningCycle()
            }
        }, 3500)
    }

    /**
     * Synthesizes an energetic activation chime so Boss knows Max is listening.
     */
    private fun playActivationChime() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 180)
            mainHandler.postDelayed({
                try {
                    toneGen.release()
                } catch (e: Exception) {
                    // ignore
                }
            }, 300)
        } catch (e: Exception) {
            Log.w(tag, "Could not play wake chime", e)
        }
    }

    /**
     * Manually triggers a simulated wake-word detection (useful for UI testing & demos).
     */
    fun simulateWakeTrigger(phrase: String = "Hey Max") {
        triggerWakeWord(phrase)
    }

    private fun stopInternalRecognizer() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // ignore
        }
        speechRecognizer = null
    }

    fun destroy() {
        isIntentionalStop = true
        _isMonitoring.value = false
        stopInternalRecognizer()
    }
}
