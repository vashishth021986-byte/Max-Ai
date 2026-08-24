package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MaxAiService
import com.example.data.db.ActionLogEntity
import com.example.data.db.ChatMessageEntity
import com.example.data.db.MaxDatabase
import com.example.data.db.VoiceRoutineEntity
import com.example.data.model.ActionType
import com.example.data.model.AppInfo
import com.example.data.model.DeviceAction
import com.example.data.model.SystemStatus
import com.example.data.repository.MaxRepository
import com.example.device.DeviceController
import com.example.device.LocalWakeWordDetector
import com.example.device.VoiceEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MaxViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MaxRepository
    private val deviceController = DeviceController(application.applicationContext)
    private val aiService = MaxAiService()
    private val voiceEngine: VoiceEngine
    private val wakeWordDetector: LocalWakeWordDetector

    val messages: StateFlow<List<ChatMessageEntity>>
    val routines: StateFlow<List<VoiceRoutineEntity>>
    val actionLogs: StateFlow<List<ActionLogEntity>>

    private val _systemStatus = MutableStateFlow(
        SystemStatus(
            isTorchOn = deviceController.isTorchActive(),
            musicVolume = deviceController.getMusicVolumePercent(),
            ringVolume = 80,
            ringerMode = deviceController.getRingerMode()
        )
    )
    val systemStatus: StateFlow<SystemStatus> = _systemStatus.asStateFlow()

    private val _installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val installedApps: StateFlow<List<AppInfo>> = _installedApps.asStateFlow()

    private val _bossNickname = MutableStateFlow("Boss")
    val bossNickname: StateFlow<String> = _bossNickname.asStateFlow()

    private val _isTtsAutoSpeak = MutableStateFlow(true)
    val isTtsAutoSpeak: StateFlow<Boolean> = _isTtsAutoSpeak.asStateFlow()

    private val _isOfflineEngineOnly = MutableStateFlow(false)
    val isOfflineEngineOnly: StateFlow<Boolean> = _isOfflineEngineOnly.asStateFlow()

    private val _isWakeWordEnabled = MutableStateFlow(true)
    val isWakeWordEnabled: StateFlow<Boolean> = _isWakeWordEnabled.asStateFlow()

    private val _lastWakeTriggeredPhrase = MutableStateFlow<String?>(null)
    val lastWakeTriggeredPhrase: StateFlow<String?> = _lastWakeTriggeredPhrase.asStateFlow()

    private val _actionEvent = MutableSharedFlow<String>()
    val actionEvent: SharedFlow<String> = _actionEvent.asSharedFlow()

    val isListening: StateFlow<Boolean>
    val isSpeaking: StateFlow<Boolean>
    val liveRmsDb: StateFlow<Float>
    val partialSpeech: StateFlow<String>

    val isWakeWordMonitoring: StateFlow<Boolean>
    val chosenWakeWord: StateFlow<String>
    val wakeSensitivity: StateFlow<LocalWakeWordDetector.WakeSensitivity>
    val isChimeEnabled: StateFlow<Boolean>

    // Smart reply state
    private val _smartReplies = MutableStateFlow<List<String>>(emptyList())
    val smartReplies: StateFlow<List<String>> = _smartReplies.asStateFlow()

    init {
        val db = MaxDatabase.getDatabase(application, viewModelScope)
        repository = MaxRepository(db.maxDao())

        messages = repository.allMessages.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        routines = repository.allRoutines.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        actionLogs = repository.recentActionLogs.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        voiceEngine = VoiceEngine(application.applicationContext) { spokenText ->
            if (spokenText.isNotBlank()) {
                handleUserCommand(spokenText)
            }
        }

        wakeWordDetector = LocalWakeWordDetector(application.applicationContext) { phrase ->
            onWakeWordDetected(phrase)
        }

        isListening = voiceEngine.isListening
        isSpeaking = voiceEngine.isSpeaking
        liveRmsDb = voiceEngine.liveRmsDb
        partialSpeech = voiceEngine.partialText

        isWakeWordMonitoring = wakeWordDetector.isMonitoring
        chosenWakeWord = wakeWordDetector.chosenWakeWord
        wakeSensitivity = wakeWordDetector.wakeSensitivity
        isChimeEnabled = wakeWordDetector.playChimeOnWake

        // Start local wake-word listener by default
        wakeWordDetector.startContinuousMonitoring()

        refreshInstalledApps()
        refreshSystemStatus()
    }

    fun setBossNickname(name: String) {
        if (name.isNotBlank()) {
            _bossNickname.value = name.trim()
        }
    }

    fun setTtsAutoSpeak(enabled: Boolean) {
        _isTtsAutoSpeak.value = enabled
        voiceEngine.isTtsEnabled = enabled
    }

    fun setVoicePitchRate(pitch: Float, rate: Float) {
        voiceEngine.speechPitch = pitch
        voiceEngine.speechRate = rate
    }

    fun setOfflineOnly(enabled: Boolean) {
        _isOfflineEngineOnly.value = enabled
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = deviceController.getInstalledApps()
        }
    }

    fun refreshSystemStatus() {
        _systemStatus.value = _systemStatus.value.copy(
            isTorchOn = deviceController.isTorchActive(),
            musicVolume = deviceController.getMusicVolumePercent(),
            ringerMode = deviceController.getRingerMode()
        )
    }

    fun startListening() {
        voiceEngine.startListening()
    }

    fun stopListening() {
        voiceEngine.stopListening()
    }

    fun speakText(text: String) {
        voiceEngine.speak(text)
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun handleUserCommand(userInput: String) {
        val trimmed = userInput.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            // 1. Save Boss's message
            repository.saveMessage(sender = "boss", content = trimmed)

            // 2. Process with AI (Gemini or Local fast engine)
            val response = if (_isOfflineEngineOnly.value) {
                aiService.parseCommandLocally(trimmed, _bossNickname.value)
            } else {
                aiService.processUserCommand(trimmed, _bossNickname.value)
            }

            // 3. Execute actions
            var actionDescription = ""
            for (action in response.actions) {
                val execResult = executeAction(action)
                if (execResult.isNotBlank()) {
                    actionDescription = if (actionDescription.isEmpty()) execResult else "$actionDescription | $execResult"
                }
            }

            // 4. Save Max's reply
            repository.saveMessage(
                sender = "max",
                content = response.replyText,
                actionType = response.actions.firstOrNull()?.type?.name,
                actionDetails = actionDescription.ifEmpty { null }
            )

            // 5. Voice speak back
            if (_isTtsAutoSpeak.value) {
                voiceEngine.speak(response.replyText)
            }

            // 6. Notify event & refresh
            if (actionDescription.isNotBlank()) {
                _actionEvent.emit(actionDescription)
            }
            refreshSystemStatus()
        }
    }

    private suspend fun executeAction(action: DeviceAction): String {
        return try {
            when (action.type) {
                ActionType.TOGGLE_TORCH -> {
                    val target = action.torchState
                    val ok = deviceController.toggleFlashlight(target)
                    val stateStr = if (deviceController.isTorchActive()) "ON" else "OFF"
                    val desc = "Flashlight turned $stateStr"
                    repository.logAction("Toggle Torch", "TORCH", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.SET_VOLUME -> {
                    val level = action.volumeLevel ?: 70
                    val newLevel = deviceController.setMusicVolumePercent(level)
                    val desc = "Volume set to $newLevel%"
                    repository.logAction("Set Volume", "VOLUME", "SUCCESS", desc)
                    desc
                }
                ActionType.VOLUME_UP -> {
                    val newLevel = deviceController.adjustVolume(true)
                    val desc = "Volume increased to $newLevel%"
                    repository.logAction("Volume Up", "VOLUME", "SUCCESS", desc)
                    desc
                }
                ActionType.VOLUME_DOWN -> {
                    val newLevel = deviceController.adjustVolume(false)
                    val desc = "Volume decreased to $newLevel%"
                    repository.logAction("Volume Down", "VOLUME", "SUCCESS", desc)
                    desc
                }
                ActionType.OPEN_HOTSPOT -> {
                    val ok = deviceController.openHotspotSettings()
                    val desc = "Hotspot settings opened"
                    repository.logAction("Open Hotspot", "HOTSPOT", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_WIFI -> {
                    val ok = deviceController.openWifiSettings()
                    val desc = "Wi-Fi settings opened"
                    repository.logAction("Open Wi-Fi", "WIFI", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_BLUETOOTH -> {
                    val ok = deviceController.openBluetoothSettings()
                    val desc = "Bluetooth settings opened"
                    repository.logAction("Open Bluetooth", "BLUETOOTH", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_APP -> {
                    val target = action.targetApp ?: action.packageName ?: ""
                    val (ok, appName) = if (action.packageName != null) {
                        Pair(deviceController.launchAppByPackage(action.packageName), action.packageName)
                    } else {
                        deviceController.launchAppByName(target)
                    }
                    val desc = if (ok) "Launched $appName" else "App $target not found"
                    repository.logAction("Launch App", "APP", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.MAKE_CALL -> {
                    val phone = action.phoneNumber ?: ""
                    val ok = if (phone.isNotBlank()) deviceController.makeCall(phone) else deviceController.openDialer()
                    val desc = if (phone.isNotBlank()) "Calling $phone" else "Dialer opened"
                    repository.logAction("Make Call", "CALL", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_DIALER -> {
                    val ok = deviceController.openDialer()
                    val desc = "Dialer opened"
                    repository.logAction("Open Dialer", "DIALER", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_CONTACTS -> {
                    val ok = deviceController.openContacts()
                    val desc = "Contacts opened"
                    repository.logAction("Open Contacts", "CONTACTS", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.SEND_SMS -> {
                    val phone = action.phoneNumber ?: ""
                    val msg = action.messageText ?: ""
                    val ok = deviceController.sendSms(phone, msg)
                    val desc = "SMS draft created"
                    repository.logAction("Send SMS", "SMS", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.SEND_WHATSAPP -> {
                    val phone = action.phoneNumber
                    val msg = action.messageText ?: "Hello"
                    val ok = deviceController.sendWhatsApp(phone, msg)
                    val desc = "WhatsApp opened with message"
                    repository.logAction("WhatsApp", "WHATSAPP", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_CAMERA -> {
                    val ok = deviceController.openCamera()
                    val desc = "Camera opened"
                    repository.logAction("Open Camera", "CAMERA", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.OPEN_SETTINGS -> {
                    val ok = deviceController.openGeneralSettings()
                    val desc = "Settings opened"
                    repository.logAction("Open Settings", "SETTINGS", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                ActionType.SEARCH_WEB -> {
                    val query = action.searchQuery ?: ""
                    val ok = deviceController.searchWeb(query)
                    val desc = "Web search for '$query'"
                    repository.logAction("Web Search", "SEARCH", if (ok) "SUCCESS" else "FAILED", desc)
                    desc
                }
                else -> ""
            }
        } catch (e: Exception) {
            "Action execution error: ${e.localizedMessage}"
        }
    }

    // Direct UI Action Helpers
    fun toggleTorchDirect() {
        val ok = deviceController.toggleFlashlight()
        refreshSystemStatus()
        val stateStr = if (deviceController.isTorchActive()) "ON" else "OFF"
        viewModelScope.launch {
            _actionEvent.emit("Flashlight $stateStr")
            repository.logAction("Toggle Torch Direct", "TORCH", if (ok) "SUCCESS" else "FAILED", "Torch $stateStr")
        }
    }

    fun setVolumeDirect(percent: Int) {
        val newLevel = deviceController.setMusicVolumePercent(percent)
        refreshSystemStatus()
        viewModelScope.launch {
            _actionEvent.emit("Volume: $newLevel%")
        }
    }

    fun openHotspotDirect() {
        deviceController.openHotspotSettings()
        viewModelScope.launch {
            _actionEvent.emit("Hotspot Settings Opened")
        }
    }

    fun openWifiDirect() {
        deviceController.openWifiSettings()
        viewModelScope.launch {
            _actionEvent.emit("Wi-Fi Settings Opened")
        }
    }

    fun openBluetoothDirect() {
        deviceController.openBluetoothSettings()
        viewModelScope.launch {
            _actionEvent.emit("Bluetooth Settings Opened")
        }
    }

    fun openDisplayDirect() {
        deviceController.openDisplaySettings()
    }

    fun openSoundDirect() {
        deviceController.openSoundSettings()
    }

    fun openCameraDirect() {
        deviceController.openCamera()
    }

    fun openDialerDirect() {
        deviceController.openDialer()
    }

    fun makeCallDirect(phone: String) {
        deviceController.makeCall(phone)
    }

    fun launchAppDirect(packageName: String) {
        deviceController.launchAppByPackage(packageName)
    }

    fun runRoutine(routine: VoiceRoutineEntity) {
        viewModelScope.launch {
            val actions = routine.actionsJson.split(",")
            for (act in actions) {
                val parts = act.trim().split(":")
                val key = parts[0]
                val value = parts.getOrNull(1)
                when (key) {
                    "SET_VOLUME" -> {
                        val v = value?.toIntOrNull() ?: 80
                        deviceController.setMusicVolumePercent(v)
                    }
                    "TOGGLE_TORCH" -> {
                        val t = value?.toBoolean() ?: true
                        deviceController.toggleFlashlight(t)
                    }
                    "OPEN_SETTINGS" -> {
                        if (value == "sound") deviceController.openSoundSettings()
                        else deviceController.openGeneralSettings()
                    }
                }
            }
            refreshSystemStatus()
            val msg = "Haan ${_bossNickname.value}! '${routine.title}' activate kar diya gaya hai!"
            repository.saveMessage("max", msg, actionType = "ROUTINE", actionDetails = routine.title)
            if (_isTtsAutoSpeak.value) {
                voiceEngine.speak(msg)
            }
            _actionEvent.emit("Routine Activated: ${routine.title}")
        }
    }

    fun addRoutine(title: String, triggerPhrase: String, description: String, actions: String) {
        viewModelScope.launch {
            repository.addRoutine(
                VoiceRoutineEntity(
                    title = title,
                    triggerPhrase = triggerPhrase,
                    description = description,
                    iconName = "auto_awesome",
                    actionsJson = actions,
                    isEnabled = true,
                    isBuiltIn = false
                )
            )
            _actionEvent.emit("New Routine Added: $title")
        }
    }

    fun deleteRoutine(id: Long) {
        viewModelScope.launch {
            repository.deleteRoutine(id)
            _actionEvent.emit("Routine Removed")
        }
    }

    fun generateSmartReplies(incoming: String) {
        if (incoming.isBlank()) return
        _smartReplies.value = aiService.generateQuickReplies(incoming, _bossNickname.value)
    }

    fun shareSmartReply(reply: String, viaWhatsApp: Boolean, phoneNumber: String? = null) {
        if (viaWhatsApp) {
            deviceController.sendWhatsApp(phoneNumber, reply)
        } else {
            deviceController.sendSms(phoneNumber ?: "", reply)
        }
    }

    private fun onWakeWordDetected(phrase: String) {
        if (!_isWakeWordEnabled.value) return

        _lastWakeTriggeredPhrase.value = phrase
        viewModelScope.launch {
            _actionEvent.emit("👂 Wake Word Detected: '$phrase'")
        }

        // Check if user said a command directly along with the wake word (e.g. "Hey Max torch on karo")
        val cleanCommand = phrase
            .replace(Regex("(?i)^(hey\\s*max|hello\\s*max|hi\\s*max|suno\\s*max|sun\\s*max|ok\\s*max|max\\s*bhai|boss\\s*max|max)"), "")
            .replace(",", "")
            .trim()

        if (cleanCommand.length > 2 && (cleanCommand.contains(" ") || cleanCommand.contains("on") || cleanCommand.contains("karo") || cleanCommand.contains("chalao") || cleanCommand.contains("open"))) {
            // Process attached command directly
            handleUserCommand(cleanCommand)
        } else {
            // Wake word only -> Start speech recognition & notify Max is listening
            viewModelScope.launch {
                voiceEngine.startListening()
            }
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        _isWakeWordEnabled.value = enabled
        if (enabled) {
            wakeWordDetector.startContinuousMonitoring()
        } else {
            wakeWordDetector.pauseMonitoring()
        }
        viewModelScope.launch {
            _actionEvent.emit(if (enabled) "Wake Word Listener: Active" else "Wake Word Listener: Disabled")
        }
    }

    fun setChosenWakeWord(word: String) {
        wakeWordDetector.setChosenWakeWord(word)
    }

    fun setWakeSensitivity(sensitivity: LocalWakeWordDetector.WakeSensitivity) {
        wakeWordDetector.setSensitivity(sensitivity)
    }

    fun setPlayChimeOnWake(enabled: Boolean) {
        wakeWordDetector.setPlayChime(enabled)
    }

    fun simulateWakeWordTrigger(phrase: String = "Hey Max") {
        wakeWordDetector.simulateWakeTrigger(phrase)
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearMessages()
            repository.saveMessage(
                sender = "max",
                content = "Chat reset ho gayi hai ${_bossNickname.value}! Main naye orders ke liye taiyar hoon!",
                actionType = "RESET"
            )
            _actionEvent.emit("Chat Cleared")
        }
    }

    override fun onCleared() {
        super.onCleared()
        wakeWordDetector.destroy()
        voiceEngine.destroy()
    }
}
