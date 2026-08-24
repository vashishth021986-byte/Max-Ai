package com.example.device

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.data.model.AppInfo
import java.net.URLEncoder

class DeviceController(private val context: Context) {

    private val audioManager: AudioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private val cameraManager: CameraManager? by lazy {
        try {
            context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        } catch (e: Exception) {
            null
        }
    }

    private var cameraIdWithFlash: String? = null
    private var isFlashlightOn: Boolean = false

    init {
        findFlashCamera()
    }

    private fun findFlashCamera() {
        try {
            cameraManager?.let { manager ->
                for (id in manager.cameraIdList) {
                    val characteristics = manager.getCameraCharacteristics(id)
                    val hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ?: false
                    val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                    if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                        cameraIdWithFlash = id
                        break
                    }
                }
                if (cameraIdWithFlash == null && manager.cameraIdList.isNotEmpty()) {
                    cameraIdWithFlash = manager.cameraIdList[0]
                }
            }
        } catch (e: Exception) {
            Log.e("DeviceController", "Error finding camera with flash", e)
        }
    }

    // --- FLASHLIGHT ---
    fun toggleFlashlight(turnOn: Boolean? = null): Boolean {
        return try {
            val targetState = turnOn ?: !isFlashlightOn
            cameraIdWithFlash?.let { id ->
                cameraManager?.setTorchMode(id, targetState)
                isFlashlightOn = targetState
                true
            } ?: false
        } catch (e: CameraAccessException) {
            Log.e("DeviceController", "Flashlight camera error", e)
            false
        } catch (e: Exception) {
            Log.e("DeviceController", "Flashlight error", e)
            false
        }
    }

    fun isTorchActive(): Boolean = isFlashlightOn

    // --- VOLUME ---
    fun getMusicVolumePercent(): Int {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return if (max > 0) (current * 100) / max else 0
    }

    fun setMusicVolumePercent(percent: Int): Int {
        val clamped = percent.coerceIn(0, 100)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val targetVolume = (clamped * max) / 100
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            targetVolume,
            AudioManager.FLAG_SHOW_UI
        )
        return (targetVolume * 100) / (if (max > 0) max else 1)
    }

    fun adjustVolume(increase: Boolean): Int {
        val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            direction,
            AudioManager.FLAG_SHOW_UI
        )
        return getMusicVolumePercent()
    }

    fun muteVolume(): Boolean {
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, AudioManager.FLAG_SHOW_UI)
        return true
    }

    fun setRingerMode(mode: Int) { // 2 = Normal, 1 = Vibrate, 0 = Silent
        try {
            audioManager.ringerMode = mode
        } catch (e: Exception) {
            Log.e("DeviceController", "Ringer mode error", e)
        }
    }

    fun getRingerMode(): Int = audioManager.ringerMode

    // --- HOTSPOT & NETWORK SETTINGS ---
    fun openHotspotSettings(): Boolean {
        return try {
            val intent = Intent()
            intent.action = "android.settings.TETHER_SETTINGS"
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            try {
                val fallbackIntent = Intent(Settings.ACTION_WIRELESS_SETTINGS)
                fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallbackIntent)
                true
            } catch (ex: Exception) {
                false
            }
        }
    }

    fun openWifiSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openBluetoothSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openAirplaneModeSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openDisplaySettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openSoundSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SOUND_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openGeneralSettings(): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- APPS DISCOVERY & LAUNCH ---
    fun getInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedApps = pm.queryIntentActivities(intent, 0)
        val appList = mutableListOf<AppInfo>()

        for (resolveInfo in resolvedApps) {
            val appName = resolveInfo.loadLabel(pm).toString()
            val packageName = resolveInfo.activityInfo.packageName
            val isSystem = (resolveInfo.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val category = when {
                packageName.contains("whatsapp") || packageName.contains("messaging") || packageName.contains("chat") -> "Messaging"
                packageName.contains("youtube") || packageName.contains("media") || packageName.contains("music") || packageName.contains("spotify") -> "Entertainment"
                packageName.contains("camera") || packageName.contains("gallery") || packageName.contains("photos") -> "Media"
                packageName.contains("chrome") || packageName.contains("browser") -> "Internet"
                packageName.contains("dialer") || packageName.contains("phone") || packageName.contains("contact") -> "Communication"
                else -> if (isSystem) "System" else "Productivity"
            }
            appList.add(AppInfo(appName, packageName, isSystemApp = isSystem, category = category))
        }
        return appList.sortedBy { it.name.lowercase() }
    }

    fun launchAppByPackage(packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("DeviceController", "Launch app error: $packageName", e)
            false
        }
    }

    fun launchAppByName(query: String): Pair<Boolean, String> {
        val q = query.trim().lowercase()
        val installed = getInstalledApps()

        // 1. Direct match on package or name
        val exactMatch = installed.find { it.name.lowercase() == q }
        if (exactMatch != null) {
            val success = launchAppByPackage(exactMatch.packageName)
            return Pair(success, exactMatch.name)
        }

        // 2. Common shortcuts
        when {
            q.contains("whatsapp") -> {
                val wa = installed.find { it.packageName.contains("whatsapp") }
                if (wa != null) return Pair(launchAppByPackage(wa.packageName), wa.name)
            }
            q.contains("youtube") -> {
                val yt = installed.find { it.packageName.contains("youtube") }
                if (yt != null) return Pair(launchAppByPackage(yt.packageName), yt.name)
            }
            q.contains("chrome") || q.contains("browser") -> {
                val br = installed.find { it.packageName.contains("chrome") || it.name.lowercase().contains("browser") }
                if (br != null) return Pair(launchAppByPackage(br.packageName), br.name)
            }
            q.contains("camera") -> {
                return Pair(openCamera(), "Camera")
            }
            q.contains("gallery") || q.contains("photo") -> {
                val gal = installed.find { it.name.lowercase().contains("gallery") || it.name.lowercase().contains("photo") }
                if (gal != null) return Pair(launchAppByPackage(gal.packageName), gal.name)
            }
            q.contains("music") || q.contains("spotify") -> {
                val sp = installed.find { it.packageName.contains("spotify") || it.name.lowercase().contains("music") }
                if (sp != null) return Pair(launchAppByPackage(sp.packageName), sp.name)
            }
            q.contains("setting") -> {
                return Pair(openGeneralSettings(), "Settings")
            }
            q.contains("calc") -> {
                val calc = installed.find { it.name.lowercase().contains("calc") }
                if (calc != null) return Pair(launchAppByPackage(calc.packageName), calc.name)
            }
            q.contains("map") -> {
                val maps = installed.find { it.packageName.contains("maps") || it.name.lowercase().contains("map") }
                if (maps != null) return Pair(launchAppByPackage(maps.packageName), maps.name)
            }
            q.contains("dial") || q.contains("phone") || q.contains("call") -> {
                return Pair(openDialer(), "Phone Dialer")
            }
        }

        // 3. Substring match
        val partialMatch = installed.find { it.name.lowercase().contains(q) || q.contains(it.name.lowercase()) }
        if (partialMatch != null) {
            val success = launchAppByPackage(partialMatch.packageName)
            return Pair(success, partialMatch.name)
        }

        return Pair(false, query)
    }

    // --- CALLS & CONTACTS ---
    fun makeCall(phoneNumber: String): Boolean {
        return try {
            val cleanPhone = phoneNumber.replace(Regex("[^0-9+]"), "")
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$cleanPhone")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e("DeviceController", "Make call error", e)
            false
        }
    }

    fun openDialer(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openContacts(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("content://contacts/people")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- CHAT & MESSAGES ---
    fun sendSms(phoneNumber: String, message: String): Boolean {
        return try {
            val cleanPhone = phoneNumber.replace(Regex("[^0-9+]"), "")
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$cleanPhone")
                putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e("DeviceController", "Send SMS error", e)
            false
        }
    }

    fun sendWhatsApp(phoneNumber: String?, message: String): Boolean {
        return try {
            val encodedMsg = URLEncoder.encode(message, "UTF-8")
            val uri = if (!phoneNumber.isNullOrBlank()) {
                val cleanPhone = phoneNumber.replace(Regex("[^0-9]"), "")
                Uri.parse("https://api.whatsapp.com/send?phone=$cleanPhone&text=$encodedMsg")
            } else {
                Uri.parse("https://api.whatsapp.com/send?text=$encodedMsg")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e("DeviceController", "Send WhatsApp error", e)
            // Fallback to generic share
            shareText(message)
        }
    }

    fun shareText(text: String): Boolean {
        return try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, text)
                type = "text/plain"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val shareIntent = Intent.createChooser(sendIntent, "Boss ka message share karein").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(shareIntent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- CAMERA & MEDIA ---
    fun openCamera(): Boolean {
        return try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- ALARMS & TIMERS ---
    fun setAlarm(hour: Int, minute: Int, message: String = "Max AI Alarm"): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun setTimer(seconds: Int, message: String = "Max AI Timer"): Boolean {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // --- SEARCH WEB ---
    fun searchWeb(query: String): Boolean {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
