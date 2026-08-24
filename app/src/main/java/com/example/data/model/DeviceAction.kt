package com.example.data.model

enum class ActionType {
    OPEN_APP,
    SET_VOLUME,
    VOLUME_UP,
    VOLUME_DOWN,
    TOGGLE_TORCH,
    OPEN_HOTSPOT,
    OPEN_WIFI,
    OPEN_BLUETOOTH,
    OPEN_AIRPLANE,
    MAKE_CALL,
    END_CALL,
    SEND_SMS,
    SEND_WHATSAPP,
    OPEN_SETTINGS,
    OPEN_CAMERA,
    SET_ALARM,
    SET_TIMER,
    SEARCH_WEB,
    TOGGLE_DND,
    OPEN_DIALER,
    OPEN_CONTACTS,
    CUSTOM_ROUTINE,
    UNKNOWN
}

data class DeviceAction(
    val type: ActionType,
    val title: String,
    val targetApp: String? = null,
    val packageName: String? = null,
    val volumeLevel: Int? = null, // 0-100
    val torchState: Boolean? = null,
    val phoneNumber: String? = null,
    val messageText: String? = null,
    val searchQuery: String? = null,
    val extraData: String? = null
)

data class AppInfo(
    val name: String,
    val packageName: String,
    val iconUri: String? = null,
    val isSystemApp: Boolean = false,
    val category: String = "App"
)

data class SystemStatus(
    val isTorchOn: Boolean = false,
    val musicVolume: Int = 70, // percentage
    val maxMusicVolume: Int = 100,
    val ringVolume: Int = 80,
    val ringerMode: Int = 2, // 2: Normal, 1: Vibrate, 0: Silent
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val recognizedSpeech: String = ""
)
