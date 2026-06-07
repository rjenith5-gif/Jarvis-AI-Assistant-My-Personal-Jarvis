package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.JarvisSoundManager
import com.example.audio.JarvisSoundManager.BeepType
import com.example.data.*
import com.example.audio.JarvisSpeechRecognizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class JarvisState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class MusicState(
    val title: String = "Stark Ambient Theme",
    val artist: String = "Tony Stark AI Synth",
    val isPlaying: Boolean = false,
    val progressSeconds: Int = 0,
    val durationSeconds: Int = 180,
    val currentWaveforms: List<Float> = List(16) { 0.1f }
)

class JarvisViewModel(
    private val repository: JarvisRepository,
    private val context: Context
) : ViewModel() {

    // Current general UI statuses
    val allLogs: StateFlow<List<JarvisLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTasks: StateFlow<List<JarvisTask>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val jarvisStatus = MutableStateFlow(JarvisState.IDLE)
    val responseText = MutableStateFlow("All systems green, Sir. Awaiting instructions.")
    val isProcessing = MutableStateFlow(false)

    // Speech Recognition integration
    private val speechRecognizer = JarvisSpeechRecognizer(context)

    val isSpeechListening: StateFlow<Boolean> = speechRecognizer.isListening
    val speechPartialText: StateFlow<String> = speechRecognizer.partialText
    val speechError: StateFlow<String?> = speechRecognizer.errorState
    val isContinuousSensing = MutableStateFlow(false)

    // Music Player Sim state
    val musicState = MutableStateFlow(MusicState())
    private var musicJob: Job? = null
    private var visualizerJob: Job? = null

    // Preloaded simulation tracklist
    private val tracks = listOf(
        Pair("Stark Ambient Theme", "Tony Stark AI Synth"),
        Pair("Back in Black (Retro Instrumental)", "Synthetic AC/DC Match"),
        Pair("Iron Man (Rock Orchestra)", "Avengers Suite Synth"),
        Pair("Driving with Jarvis", "Stark Industries Beats")
    )
    private var currentTrackIndex = 0

    init {
        // Play Sci-Fi launch sound when JARVIS initializes
        viewModelScope.launch {
            JarvisSoundManager.playSciFiBeep(BeepType.LAUNCH)
        }

        // Setup speech recognition results callbacks
        speechRecognizer.onSpeechResultsListener = { spokenQuery ->
            handleSpokenInput(spokenQuery)
        }
    }

    private fun handleSpokenInput(spokenQuery: String) {
        val lowerText = spokenQuery.lowercase().trim()
        
        // Check if continuous sensing is enabled with wake word 'JARVIS'
        if (isContinuousSensing.value) {
            if (lowerText.contains("jarvis")) {
                // Wake word detected! Extract command
                val cleanCommand = spokenQuery
                    .replace("jarvis", "", ignoreCase = true)
                    .replace(",", "")
                    .replace(".", "")
                    .trim()

                if (cleanCommand.isNotEmpty()) {
                    executeCommand(cleanCommand)
                } else {
                    // Just said JARVIS: enter conversational listening mode
                    viewModelScope.launch {
                        responseText.value = "Yes, Sir? Standing by."
                        jarvisStatus.value = JarvisState.LISTENING
                        JarvisSoundManager.playSciFiBeep(BeepType.COMMAND_RECOGNIZED)
                        delay(900)
                        startSpeechListening()
                    }
                }
            } else {
                jarvisStatus.value = JarvisState.IDLE
            }
        } else {
            // Direct push-to-talk: execute whatever is spoken
            executeCommand(spokenQuery)
        }
    }

    fun startSpeechListening() {
        viewModelScope.launch {
            jarvisStatus.value = JarvisState.LISTENING
            speechRecognizer.startListening()
        }
    }

    fun stopSpeechListening() {
        speechRecognizer.stopListening()
        jarvisStatus.value = JarvisState.IDLE
    }

    fun toggleContinuousSensing(enabled: Boolean) {
        isContinuousSensing.value = enabled
        if (enabled) {
            responseText.value = "Active wake-word sensing online, Sir. Speak 'JARVIS' to invoke commands."
            viewModelScope.launch {
                JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
            }
        } else {
            stopSpeechListening()
            responseText.value = "Active sensing protocols offline. Tap the mic button for direct input, Sir."
            viewModelScope.launch {
                JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer.destroy()
    }

    // Process a full natural language command
    fun executeCommand(commandText: String) {
        if (commandText.isEmpty()) return

        viewModelScope.launch {
            isProcessing.value = true
            jarvisStatus.value = JarvisState.PROCESSING
            JarvisSoundManager.playSciFiBeep(BeepType.COMMAND_RECOGNIZED)

            val cmd = commandText.trim()
            val lowerCmd = cmd.lowercase()

            // Define response variables
            var jarvisAnswer = ""
            var wasSuccess = true

            // CASE 1: Device App Launching Intent rule
            val isLaunchKeyword = lowerCmd.startsWith("open") || 
                                  lowerCmd.contains("launch") || 
                                  lowerCmd.startsWith("jarvis, open") ||
                                  lowerCmd.startsWith("jarvis open") ||
                                  (lowerCmd.startsWith("start") && !lowerCmd.contains("music") && !lowerCmd.contains("track"))

            if (isLaunchKeyword) {
                val launchResult = JarvisLauncher.findAndLaunchApp(context, cmd)
                when (launchResult) {
                    is LaunchResult.Success -> {
                        jarvisAnswer = "Opening ${launchResult.appName} for you, Sir."
                        JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
                        wasSuccess = true
                    }
                    is LaunchResult.NotFound -> {
                        jarvisAnswer = "I apologize, Sir, but I am unable to locate that application on this device."
                        JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
                        wasSuccess = false
                    }
                    is LaunchResult.Error -> {
                        jarvisAnswer = launchResult.errorMessage
                        JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
                        wasSuccess = false
                    }
                }
            }
            // CASE 2: Simulating or controlling Music playback via Voice Commands
            else if (lowerCmd.contains("play music") || lowerCmd.contains("start music") || lowerCmd.contains("resume music")) {
                playMusic()
                jarvisAnswer = "Initializing audio frequencies. Now playing ${tracks[currentTrackIndex].first}."
                JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
            } else if (lowerCmd.contains("pause music") || lowerCmd.contains("stop music") || lowerCmd.contains("pause track")) {
                pauseMusic()
                jarvisAnswer = "Audio frequencies paused, Sir."
                JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
            } else if (lowerCmd.contains("next music") || lowerCmd.contains("next track") || lowerCmd.contains("skip track")) {
                nextTrack()
                jarvisAnswer = "Skipping track. Now playing ${tracks[currentTrackIndex].first}."
                JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
            } else if (lowerCmd.contains("previous music") || lowerCmd.contains("previous track")) {
                previousTrack()
                jarvisAnswer = "Reverting to previous track. Now playing ${tracks[currentTrackIndex].first}."
                JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
            }
            // CASE 3: General Intelligent JARVIS Assistant query resolved via Gemini!
            else {
                // Fetch recent logs as dialogue history so the conversion remains smart
                val history = allLogs.value.take(4).reversed().map {
                    Content(parts = listOf(Part(text = "User command: ${it.command}")))
                }
                jarvisAnswer = GeminiClient.generateJarvisAnswer(cmd, history)
                if (jarvisAnswer.contains("Diagnostic warning") || jarvisAnswer.contains("Error")) {
                    JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
                } else {
                    JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
                }
            }

            // Update state with answer
            responseText.value = jarvisAnswer
            jarvisStatus.value = JarvisState.SPEAKING
            delay(100) // Keep in speaking mode for effect
            
            // Save to local database (Room Log)
            val logEntry = JarvisLog(
                command = cmd,
                response = jarvisAnswer,
                timestamp = System.currentTimeMillis(),
                isSuccess = wasSuccess
            )
            repository.insertLog(logEntry)

            isProcessing.value = false
            jarvisStatus.value = JarvisState.IDLE
        }
    }

    // Music Player Direct handlers
    fun playMusic() {
        if (musicState.value.isPlaying) return
        musicState.update { it.copy(isPlaying = true) }
        
        // Start simulated progression timer
        musicJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                musicState.update { state ->
                    val newProgress = (state.progressSeconds + 1) % state.durationSeconds
                    state.copy(progressSeconds = newProgress)
                }
            }
        }

        // Start dynamic reactive visualizer wave streams
        visualizerJob = viewModelScope.launch {
            while (true) {
                delay(120)
                musicState.update { state ->
                    state.copy(currentWaveforms = List(16) { Random.nextFloat() * 0.9f + 0.1f })
                }
            }
        }
    }

    fun pauseMusic() {
        musicState.update { it.copy(isPlaying = false, currentWaveforms = List(16) { 0.05f }) }
        musicJob?.cancel()
        visualizerJob?.cancel()
    }

    fun nextTrack() {
        currentTrackIndex = (currentTrackIndex + 1) % tracks.size
        val next = tracks[currentTrackIndex]
        musicState.update {
            it.copy(
                title = next.first,
                artist = next.second,
                progressSeconds = 0
            )
        }
        if (musicState.value.isPlaying) {
            pauseMusic()
            playMusic()
        }
    }

    fun previousTrack() {
        currentTrackIndex = if (currentTrackIndex - 1 < 0) tracks.size - 1 else currentTrackIndex - 1
        val prev = tracks[currentTrackIndex]
        musicState.update {
            it.copy(
                title = prev.first,
                artist = prev.second,
                progressSeconds = 0
            )
        }
        if (musicState.value.isPlaying) {
            pauseMusic()
            playMusic()
        }
    }

    // Tasks Management directly from User interface
    fun addNewTask(taskName: String, priority: String = "MEDIUM") {
        viewModelScope.launch {
            repository.insertTask(JarvisTask(taskName = taskName, priority = priority))
            JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
        }
    }

    fun toggleTaskCompleteness(task: JarvisTask) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isCompleted = !task.isCompleted))
            JarvisSoundManager.playSciFiBeep(BeepType.SUCCESS)
        }
    }

    fun deleteTask(id: Int) {
        viewModelScope.launch {
            repository.deleteTaskById(id)
            JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
        }
    }

    fun clearLogHistory() {
        viewModelScope.launch {
            repository.clearLogs()
            responseText.value = "Holographic command history logs purged, Sir."
            JarvisSoundManager.playSciFiBeep(BeepType.FAILURE)
        }
    }
}

// Custom Factory to supply Context and Repository dependencies neatly
class JarvisViewModelFactory(
    private val repository: JarvisRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JarvisViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return JarvisViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
