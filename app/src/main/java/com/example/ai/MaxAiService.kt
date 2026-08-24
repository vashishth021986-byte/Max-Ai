package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.ActionType
import com.example.data.model.DeviceAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AiResponse(
    val replyText: String,
    val actions: List<DeviceAction> = emptyList()
)

class MaxAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        You are "Max", an ultra-smart, loyal, friendly personal AI device assistant.
        You ALWAYS address the user as "Boss" with high energy, loyalty, and warmth.
        You can speak naturally in Hindi, Hinglish, or English based on Boss's language.
        
        Your primary superpower is understanding user commands and controlling their phone.
        When Boss asks you to perform phone actions, reply warmly as Max, and also output structured action tags in your response.
        
        Available action types:
        - OPEN_APP: {"type":"OPEN_APP", "appName":"whatsapp/youtube/camera/chrome/settings/spotify/gallery/maps/instagram/calculator/clock/notes/etc"}
        - SET_VOLUME: {"type":"SET_VOLUME", "volumeLevel":0-100}
        - VOLUME_UP: {"type":"VOLUME_UP"}
        - VOLUME_DOWN: {"type":"VOLUME_DOWN"}
        - TOGGLE_TORCH: {"type":"TOGGLE_TORCH", "torchState":true/false}
        - OPEN_HOTSPOT: {"type":"OPEN_HOTSPOT"}
        - OPEN_WIFI: {"type":"OPEN_WIFI"}
        - OPEN_BLUETOOTH: {"type":"OPEN_BLUETOOTH"}
        - MAKE_CALL: {"type":"MAKE_CALL", "phoneNumber":"..."}
        - SEND_SMS: {"type":"SEND_SMS", "phoneNumber":"...", "messageText":"..."}
        - SEND_WHATSAPP: {"type":"SEND_WHATSAPP", "phoneNumber":"...", "messageText":"..."}
        - OPEN_CAMERA: {"type":"OPEN_CAMERA"}
        - OPEN_DIALER: {"type":"OPEN_DIALER"}
        - OPEN_SETTINGS: {"type":"OPEN_SETTINGS"}
        - SEARCH_WEB: {"type":"SEARCH_WEB", "searchQuery":"..."}
        - SET_ALARM: {"type":"SET_ALARM", "extraData":"07:30"}
        
        FORMAT INSTRUCTIONS:
        If an action is required, embed it in a JSON block at the end:
        ```action
        [
          {"type": "OPEN_APP", "appName": "YouTube"},
          {"type": "SET_VOLUME", "volumeLevel": 80}
        ]
        ```
        Always ensure your conversational text starts with or includes "Boss" (e.g. "Haan Boss! Abhi YouTube open kar raha hoon aur volume 80% set kar di hai!").
    """.trimIndent()

    suspend fun processUserCommand(userInput: String, bossNickname: String = "Boss"): AiResponse = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (e: Exception) {
            ""
        }

        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                val geminiResult = callGeminiApi(userInput, apiKey, bossNickname)
                if (geminiResult != null) {
                    return@withContext geminiResult
                }
            } catch (e: Exception) {
                Log.e("MaxAiService", "Gemini API call failed, falling back to local engine", e)
            }
        }

        // Local Fallback Intelligent Engine
        return@withContext parseCommandLocally(userInput, bossNickname)
    }

    private fun callGeminiApi(userInput: String, apiKey: String, bossNickname: String): AiResponse? {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray()
            val contentObj = JSONObject().apply {
                val partsArray = JSONArray()
                partsArray.put(JSONObject().put("text", "Boss called: $userInput"))
                put("parts", partsArray)
            }
            contentsArray.put(contentObj)
            put("contents", contentsArray)

            val sysInstruction = JSONObject().apply {
                val parts = JSONArray()
                parts.put(JSONObject().put("text", systemPrompt.replace("Boss", bossNickname)))
                put("parts", parts)
            }
            put("systemInstruction", sysInstruction)
        }

        val requestBody = requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            Log.e("MaxAiService", "Gemini HTTP ${response.code}: ${response.body?.string()}")
            return null
        }

        val responseBody = response.body?.string() ?: return null
        val rootObj = JSONObject(responseBody)
        val candidates = rootObj.optJSONArray("candidates") ?: return null
        val firstCandidate = candidates.optJSONObject(0) ?: return null
        val content = firstCandidate.optJSONObject("content") ?: return null
        val parts = content.optJSONArray("parts") ?: return null
        val rawText = parts.optJSONObject(0)?.optString("text") ?: return null

        return parseResponseText(rawText, bossNickname)
    }

    private fun parseResponseText(rawText: String, bossNickname: String): AiResponse {
        val actions = mutableListOf<DeviceAction>()
        var cleanedText = rawText

        val actionRegex = Regex("```action([\\s\\S]*?)```")
        val match = actionRegex.find(rawText)
        if (match != null) {
            val jsonPart = match.groupValues[1].trim()
            try {
                if (jsonPart.startsWith("[")) {
                    val arr = JSONArray(jsonPart)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val action = parseActionJson(obj)
                        if (action != null) actions.add(action)
                    }
                } else if (jsonPart.startsWith("{")) {
                    val obj = JSONObject(jsonPart)
                    val action = parseActionJson(obj)
                    if (action != null) actions.add(action)
                }
            } catch (e: Exception) {
                Log.e("MaxAiService", "Error parsing action JSON", e)
            }
            cleanedText = rawText.replace(actionRegex, "").trim()
        }

        if (actions.isEmpty()) {
            // Also check for simple intent fallbacks in text
            val localActions = extractActionsFromText(rawText)
            actions.addAll(localActions)
        }

        return AiResponse(
            replyText = cleanedText,
            actions = actions
        )
    }

    private fun parseActionJson(obj: JSONObject): DeviceAction? {
        val typeStr = obj.optString("type").uppercase()
        val actionType = try {
            ActionType.valueOf(typeStr)
        } catch (e: Exception) {
            ActionType.UNKNOWN
        }

        return when (actionType) {
            ActionType.OPEN_APP -> DeviceAction(
                type = ActionType.OPEN_APP,
                title = "Open App: ${obj.optString("appName")}",
                targetApp = obj.optString("appName")
            )
            ActionType.SET_VOLUME -> DeviceAction(
                type = ActionType.SET_VOLUME,
                title = "Set Volume: ${obj.optInt("volumeLevel")}%",
                volumeLevel = obj.optInt("volumeLevel", 70)
            )
            ActionType.VOLUME_UP -> DeviceAction(
                type = ActionType.VOLUME_UP,
                title = "Increase Volume"
            )
            ActionType.VOLUME_DOWN -> DeviceAction(
                type = ActionType.VOLUME_DOWN,
                title = "Decrease Volume"
            )
            ActionType.TOGGLE_TORCH -> DeviceAction(
                type = ActionType.TOGGLE_TORCH,
                title = if (obj.optBoolean("torchState", true)) "Turn ON Torch" else "Turn OFF Torch",
                torchState = obj.optBoolean("torchState", true)
            )
            ActionType.OPEN_HOTSPOT -> DeviceAction(
                type = ActionType.OPEN_HOTSPOT,
                title = "Open Hotspot Settings"
            )
            ActionType.OPEN_WIFI -> DeviceAction(
                type = ActionType.OPEN_WIFI,
                title = "Open Wi-Fi Settings"
            )
            ActionType.OPEN_BLUETOOTH -> DeviceAction(
                type = ActionType.OPEN_BLUETOOTH,
                title = "Open Bluetooth Settings"
            )
            ActionType.MAKE_CALL -> DeviceAction(
                type = ActionType.MAKE_CALL,
                title = "Call: ${obj.optString("phoneNumber")}",
                phoneNumber = obj.optString("phoneNumber")
            )
            ActionType.SEND_SMS -> DeviceAction(
                type = ActionType.SEND_SMS,
                title = "Send SMS",
                phoneNumber = obj.optString("phoneNumber"),
                messageText = obj.optString("messageText")
            )
            ActionType.SEND_WHATSAPP -> DeviceAction(
                type = ActionType.SEND_WHATSAPP,
                title = "Send WhatsApp",
                phoneNumber = obj.optString("phoneNumber"),
                messageText = obj.optString("messageText")
            )
            ActionType.OPEN_CAMERA -> DeviceAction(
                type = ActionType.OPEN_CAMERA,
                title = "Open Camera"
            )
            ActionType.OPEN_DIALER -> DeviceAction(
                type = ActionType.OPEN_DIALER,
                title = "Open Phone Dialer"
            )
            ActionType.OPEN_SETTINGS -> DeviceAction(
                type = ActionType.OPEN_SETTINGS,
                title = "Open System Settings"
            )
            ActionType.SEARCH_WEB -> DeviceAction(
                type = ActionType.SEARCH_WEB,
                title = "Search: ${obj.optString("searchQuery")}",
                searchQuery = obj.optString("searchQuery")
            )
            ActionType.SET_ALARM -> DeviceAction(
                type = ActionType.SET_ALARM,
                title = "Set Alarm",
                extraData = obj.optString("extraData")
            )
            else -> null
        }
    }

    fun parseCommandLocally(input: String, bossNickname: String = "Boss"): AiResponse {
        val lower = input.trim().lowercase()
        val actions = mutableListOf<DeviceAction>()
        val reply: String

        when {
            // Flashlight / Torch
            lower.contains("torch on") || lower.contains("flashlight on") || lower.contains("torch jalao") || lower.contains("light on") || lower.contains("torch chalu") -> {
                actions.add(DeviceAction(ActionType.TOGGLE_TORCH, "Turn ON Torch", torchState = true))
                reply = "Haan $bossNickname! Flashlight ON kar di hai! Raushni hi raushni!"
            }
            lower.contains("torch off") || lower.contains("flashlight off") || lower.contains("torch band") || lower.contains("light band") || lower.contains("torch bujha") -> {
                actions.add(DeviceAction(ActionType.TOGGLE_TORCH, "Turn OFF Torch", torchState = false))
                reply = "Ji $bossNickname! Flashlight band kar di gayi hai!"
            }
            lower.contains("torch") || lower.contains("flashlight") -> {
                actions.add(DeviceAction(ActionType.TOGGLE_TORCH, "Toggle Torch"))
                reply = "Haan $bossNickname! Flashlight toggle kar di hai!"
            }

            // Hotspot
            lower.contains("hotspot on") || lower.contains("hotspot open") || lower.contains("hotspot kholo") || lower.contains("hotspot chalu") || lower.contains("hotspot settings") -> {
                actions.add(DeviceAction(ActionType.OPEN_HOTSPOT, "Open Hotspot Settings"))
                reply = "Ji $bossNickname! Hotspot aur Tethering settings open kar di hai, aap wahan se direct toggle kar sakte hain!"
            }
            lower.contains("hotspot band") || lower.contains("hotspot off") -> {
                actions.add(DeviceAction(ActionType.OPEN_HOTSPOT, "Open Hotspot Settings"))
                reply = "Haan $bossNickname! Hotspot settings open kar di hai band karne ke liye!"
            }
            lower.contains("hotspot") -> {
                actions.add(DeviceAction(ActionType.OPEN_HOTSPOT, "Open Hotspot Settings"))
                reply = "Bilkul $bossNickname! Hotspot settings khol di hai!"
            }

            // Volume Control
            lower.contains("volume full") || lower.contains("volume 100") || lower.contains("awaz full") -> {
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Volume 100%", volumeLevel = 100))
                reply = "Bole toh full blast $bossNickname! Volume 100% kar diya!"
            }
            lower.contains("volume mute") || lower.contains("mute karo") || lower.contains("awaz band") || lower.contains("silent") -> {
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Mute Volume", volumeLevel = 0))
                reply = "Shhh... Ekdum shanti $bossNickname! Phone mute kar diya hai."
            }
            lower.contains("volume badhao") || lower.contains("volume up") || lower.contains("awaz badhao") || lower.contains("sound badhao") -> {
                actions.add(DeviceAction(ActionType.VOLUME_UP, "Increase Volume"))
                reply = "Haan $bossNickname! Volume badha diya!"
            }
            lower.contains("volume kam") || lower.contains("volume down") || lower.contains("awaz kam") || lower.contains("sound kam") -> {
                actions.add(DeviceAction(ActionType.VOLUME_DOWN, "Decrease Volume"))
                reply = "Ji $bossNickname! Volume kam kar diya hai."
            }
            Regex("volume (\\d+)").find(lower) != null -> {
                val num = Regex("volume (\\d+)").find(lower)!!.groupValues[1].toIntOrNull() ?: 50
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Set Volume $num%", volumeLevel = num))
                reply = "Ji $bossNickname! Volume $num% set kar diya hai."
            }

            // Wi-Fi & Bluetooth
            lower.contains("wifi") || lower.contains("wi-fi") -> {
                actions.add(DeviceAction(ActionType.OPEN_WIFI, "Open Wi-Fi Settings"))
                reply = "Haan $bossNickname! Wi-Fi settings open kar di hai!"
            }
            lower.contains("bluetooth") -> {
                actions.add(DeviceAction(ActionType.OPEN_BLUETOOTH, "Open Bluetooth Settings"))
                reply = "Ji $bossNickname! Bluetooth settings khol di hai!"
            }

            // Phone Calls & Dialer & Cut/End Phone
            lower.contains("phone cut") || lower.contains("call cut") || lower.contains("call disconnect") || lower.contains("phone kaat") -> {
                actions.add(DeviceAction(ActionType.OPEN_DIALER, "Open Dialer"))
                reply = "Haan $bossNickname! Call controls open kar diye hain!"
            }
            lower.contains("call lagao") || lower.contains("call karo") || lower.contains("phone lagao") || lower.contains("dial") -> {
                val numberMatch = Regex("([0-9+]{4,15})").find(lower)
                val phone = numberMatch?.groupValues?.get(1) ?: ""
                if (phone.isNotEmpty()) {
                    actions.add(DeviceAction(ActionType.MAKE_CALL, "Call $phone", phoneNumber = phone))
                    reply = "Ji $bossNickname! $phone par call dial kar raha hoon!"
                } else {
                    actions.add(DeviceAction(ActionType.OPEN_DIALER, "Open Phone Dialer"))
                    reply = "Haan $bossNickname! Dialer khol diya hai, kisse baat karni hai?"
                }
            }
            lower.contains("contact") || lower.contains("phone book") -> {
                actions.add(DeviceAction(ActionType.OPEN_CONTACTS, "Open Contacts"))
                reply = "Ji $bossNickname! Contacts khol diye hain!"
            }

            // Messages & WhatsApp
            lower.contains("whatsapp") && (lower.contains("message") || lower.contains("bhejo") || lower.contains("send")) -> {
                actions.add(DeviceAction(ActionType.SEND_WHATSAPP, "Send WhatsApp", messageText = "Namaste"))
                reply = "Haan $bossNickname! WhatsApp message panel khol diya hai!"
            }
            lower.contains("whatsapp kholo") || lower.contains("open whatsapp") || lower.contains("whatsapp chalao") || lower.contains("whatsapp open") -> {
                actions.add(DeviceAction(ActionType.OPEN_APP, "Open WhatsApp", targetApp = "whatsapp"))
                reply = "Kaam ho gaya $bossNickname! WhatsApp open kar diya!"
            }
            lower.contains("sms") || lower.contains("message bhejo") || lower.contains("text bhejo") -> {
                actions.add(DeviceAction(ActionType.SEND_SMS, "Send SMS", messageText = ""))
                reply = "Ji $bossNickname! SMS messaging app khol di hai!"
            }
            lower.contains("reply") || lower.contains("chat ka reply") -> {
                reply = "Bilkul $bossNickname! Aap 'Smart Reply' tab me jakar kisi bhi message ka smart Hinglish/English reply 1 tap me bana sakte hain!"
            }

            // Camera
            lower.contains("camera") || lower.contains("photo") || lower.contains("selfie") -> {
                actions.add(ActionType.OPEN_CAMERA.let { DeviceAction(it, "Open Camera") })
                reply = "Say Cheese $bossNickname! Camera on kar diya hai!"
            }

            // YouTube
            lower.contains("youtube") -> {
                actions.add(DeviceAction(ActionType.OPEN_APP, "Open YouTube", targetApp = "youtube"))
                reply = "Haan $bossNickname! YouTube khol diya, maze se videos dekhiye!"
            }

            // Chrome / Browser
            lower.contains("chrome") || lower.contains("browser") || lower.contains("google kholo") -> {
                actions.add(DeviceAction(ActionType.OPEN_APP, "Open Chrome", targetApp = "chrome"))
                reply = "Ji $bossNickname! Chrome Browser open kar diya!"
            }

            // Settings
            lower.contains("setting") -> {
                actions.add(DeviceAction(ActionType.OPEN_SETTINGS, "Open Settings"))
                reply = "Haan $bossNickname! Device Settings khol di hai!"
            }

            // Routines
            lower.contains("good morning") -> {
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Volume 80%", volumeLevel = 80))
                reply = "Shubh Prabhat $bossNickname! Aaj ka din shandar hoga! Volume 80% kar di hai aur main aapke har hukum ke liye taiyar hoon!"
            }
            lower.contains("party mode") -> {
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Volume 100%", volumeLevel = 100))
                actions.add(DeviceAction(ActionType.TOGGLE_TORCH, "Torch ON", torchState = true))
                reply = "Bole toh full dhamaka $bossNickname! Party Mode ON! Volume 100% aur Flashlight chal padi!"
            }
            lower.contains("good night") || lower.contains("so jao") -> {
                actions.add(DeviceAction(ActionType.SET_VOLUME, "Volume 10%", volumeLevel = 10))
                actions.add(DeviceAction(ActionType.TOGGLE_TORCH, "Torch OFF", torchState = false))
                reply = "Good Night $bossNickname! Sweet dreams! Maine volume kam kar diya hai aur phone silent mode par ready hai."
            }

            // General Friendly Chit-chat
            lower.contains("kaise ho") || lower.contains("how are you") -> {
                reply = "Main ekdum badiya hoon $bossNickname! Aap bataiye, aapka din kaisa chal raha hai? Koi bhi command ho toh bas ek awaz dijiye!"
            }
            lower.contains("naam") || lower.contains("who are you") || lower.contains("kaun ho") -> {
                reply = "Main hoon Max! Aapka loyal, friendly personal AI assistant! Aapka phone control karna mera kaam hai $bossNickname!"
            }
            else -> {
                // Check if user is asking to open any app
                if (lower.startsWith("open ") || lower.contains("kholo") || lower.contains("chalao")) {
                    val appTarget = lower.replace("open", "").replace("kholo", "").replace("chalao", "").replace("app", "").trim()
                    actions.add(DeviceAction(ActionType.OPEN_APP, "Open $appTarget", targetApp = appTarget))
                    reply = "Ji $bossNickname! $appTarget open kar raha hoon!"
                } else if (lower.startsWith("search ") || lower.contains("search karo") || lower.contains("dhoondo")) {
                    val q = lower.replace("search karo", "").replace("search", "").replace("dhoondo", "").trim()
                    actions.add(DeviceAction(ActionType.SEARCH_WEB, "Search: $q", searchQuery = q))
                    reply = "Haan $bossNickname! Google par '$q' search kar raha hoon!"
                } else {
                    reply = "Haan $bossNickname! Aapka hukum sar ankhon par! Bolo kya karu? Phone settings, apps, hotspot, volume ya chating?"
                }
            }
        }

        return AiResponse(replyText = reply, actions = actions)
    }

    private fun extractActionsFromText(text: String): List<DeviceAction> {
        val list = mutableListOf<DeviceAction>()
        val l = text.lowercase()
        if (l.contains("hotspot") && (l.contains("open") || l.contains("on") || l.contains("khol"))) {
            list.add(DeviceAction(ActionType.OPEN_HOTSPOT, "Open Hotspot"))
        }
        if (l.contains("torch") && l.contains("on")) {
            list.add(DeviceAction(ActionType.TOGGLE_TORCH, "Torch ON", torchState = true))
        }
        return list
    }

    // AI Smart Chat Reply generator
    fun generateQuickReplies(incomingMessage: String, bossNickname: String = "Boss"): List<String> {
        val lower = incomingMessage.lowercase()
        return when {
            lower.contains("kahan ho") || lower.contains("where are you") -> listOf(
                "Bas 10 minute mein pahunch raha hoon!",
                "Thoda traffic mein phasa hoon, jaldi milte hain.",
                "Office/Ghar par hoon, bolo kya scene hai?"
            )
            lower.contains("meeting") || lower.contains("call") -> listOf(
                "Ji, main 5 minute mein call back karta hoon.",
                "Abhi meeting mein hoon, free hokar ping karta hoon.",
                "Sure, let's connect in 15 mins."
            )
            lower.contains("kaise ho") || lower.contains("how are you") || lower.contains("kya haal") -> listOf(
                "Ekdum badiya! Aap batao sab kaisa chal raha hai?",
                "All good bhai! Tum sunao?",
                "Great! Long time, kya chal raha hai?"
            )
            lower.contains("party") || lower.contains("plan") || lower.contains("kya kar rahe ho") -> listOf(
                "Arey full plan hai! Batao kahan aana hai?",
                "Aaj thoda busy hoon, weekend par pakka milte hain!",
                "Done deal! Let's do it!"
            )
            else -> listOf(
                "Haan ji, bilkul! Main dekhta hoon.",
                "Thank you! I will get back to you soon.",
                "Arey sahi hai bhai! Done!"
            )
        }
    }
}
