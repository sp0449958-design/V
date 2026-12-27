package com.example.data

import com.example.services.VirgoDeviceController
import com.example.services.VirgoLiveInfoService
import com.example.services.VirgoNotificationListenerService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface CommandOutcome {
    data class Handled(
        val spokenReply: String,
        val displayReply: String,
        val navigateToTab: String? = null,
        val openControlSection: Int? = null,
        val openToolsSection: Int? = null,
        val liveQuery: String? = null,
        val liveMode: String? = null,
        val needsLockConfirmation: Boolean = false
    ) : CommandOutcome

    data class ForwardToAi(val cleanPrompt: String) : CommandOutcome
}

object CommandProcessor {

    fun process(
        rawInput: String,
        device: VirgoDeviceController,
        language: String,
        customShortcuts: List<VoiceShortcutEntity> = emptyList()
    ): CommandOutcome {
        val original = rawInput.trim()
        val lower = original.lowercase()
            .removePrefix("hey virgo")
            .removePrefix("hello virgo")
            .removePrefix("ok virgo")
            .removePrefix("hi virgo")
            .removePrefix("virgo")
            .trim(' ', ',', '.', '!', '?')

        // Immediate interrupt command
        if (lower in setOf("stop", "quiet", "be quiet", "stop talking", "stop speaking", "chup", "ruko", "roka")) {
            return CommandOutcome.Handled("", "Stopped speaking.")
        }

        // Custom voice shortcuts checked first
        val matchedShortcut = customShortcuts.firstOrNull {
            val phrase = it.triggerPhrase.lowercase().trim()
            phrase.isNotBlank() && (lower == phrase || phrase in lower)
        }
        if (matchedShortcut != null && matchedShortcut.actionTarget.lowercase().trim() != lower) {
            return process(matchedShortcut.actionTarget, device, language, emptyList())
        }

        if (lower.isBlank() || lower in setOf("hello", "hi", "hey", "namaste", "namaskar", "hello virgo", "hey virgo")) {
            val reply = when (language) {
                "Hindi" -> "नमस्ते! मैं वर्गो एआई हूँ। बताइए, आज मैं आपकी क्या मदद करूँ?"
                "Nepali" -> "नमस्ते! म भर्गो एआई हुँ। भन्नुहोस्, आज म तपाईंलाई कसरी सहयोग गरूँ?"
                else -> "Hello! I'm VIRGO AI, right here and ready to help. What can I do for you?"
            }
            return CommandOutcome.Handled(reply, reply)
        }

        // Flashlight ON / OFF (EN + HI + NE + Romanized)
        if (("flashlight" in lower || "torch" in lower || "टॉर्च" in lower || "लाइट" in lower || "batti" in lower) &&
            ("on" in lower || "turn on" in lower || "enable" in lower || "start" in lower || "जलाओ" in lower || "बाल" in lower || "चालू" in lower || "bala" in lower || "jalao" in lower)
        ) {
            val res = device.setFlashlight(true)
            return CommandOutcome.Handled(res.message, res.message)
        }
        if (("flashlight" in lower || "torch" in lower || "टॉर्च" in lower || "लाइट" in lower || "batti" in lower) &&
            ("off" in lower || "turn off" in lower || "disable" in lower || "stop" in lower || "बंद" in lower || "निभाउ" in lower || "band" in lower || "nibhau" in lower)
        ) {
            val res = device.setFlashlight(false)
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Volume Up / Down
        if ("increase volume" in lower || "volume up" in lower || "raise volume" in lower || "louder" in lower || "awaj badhao" in lower) {
            val res = device.adjustVolume(+1)
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("decrease volume" in lower || "volume down" in lower || "lower volume" in lower || "quieter" in lower || "awaj kam" in lower) {
            val res = device.adjustVolume(-1)
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Do Not Disturb
        if (("do not disturb" in lower || "dnd" in lower) && ("on" in lower || "enable" in lower || "turn on" in lower)) {
            val res = device.setDoNotDisturb(true)
            return CommandOutcome.Handled(res.message, res.message)
        }
        if (("do not disturb" in lower || "dnd" in lower) && ("off" in lower || "disable" in lower || "turn off" in lower)) {
            val res = device.setDoNotDisturb(false)
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Navigation: Home Screen & Recent Apps
        if ("go to home screen" in lower || "go home" in lower || "home screen" == lower) {
            val res = device.goHomeScreen()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("recent apps" in lower || "open recents" in lower) {
            val msg = "Android restricts opening Recent Apps to system gestures or an authorized Accessibility Service for your security."
            return CommandOutcome.Handled(msg, msg)
        }

        // Take a picture / Front & Back Camera
        if ("take a picture" in lower || "take photo" in lower || "click photo" in lower || "photo khich" in lower) {
            val res = device.openStillCamera()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("front camera" in lower || "selfie camera" in lower || "selfie" in lower || "फ्रंट कैमरा" in lower || "सेल्फी" in lower) {
            val res = device.openCamera(frontFacing = true)
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("back camera" in lower || "rear camera" in lower || "बैक कैमरा" in lower || "camera" in lower || "कैमरा" in lower) {
            val res = device.openCamera(frontFacing = false)
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Media Playback Controls
        if ("play music" in lower || "pause music" in lower || "resume music" in lower || "stop music" in lower || "play pause" in lower) {
            val res = device.mediaPlayPause()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("next song" in lower || "next track" in lower || "skip song" in lower) {
            val res = device.mediaNext()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("previous song" in lower || "last song" in lower || "previous track" in lower) {
            val res = device.mediaPrevious()
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Lock screen — always request explicit confirmation
        if ("lock my screen" in lower || "lock screen" in lower || "lock phone" in lower || "स्क्रीन लॉक" in lower) {
            return CommandOutcome.Handled(
                spokenReply = "For your security, please confirm if you'd like me to lock your screen.",
                displayReply = "Confirmation needed: Tap confirm to lock your screen safely.",
                needsLockConfirmation = true
            )
        }

        // Time / Date (offline)
        if ("time" in lower || "clock" in lower || "समय" in lower || "टाइम" in lower || "कति बज्यो" in lower || "kati bajyo" in lower) {
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            val dateStr = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
            val msg = "It's $timeStr on $dateStr."
            return CommandOutcome.Handled(msg, msg)
        }
        if ("date" in lower || ("today" in lower && "day" in lower)) {
            val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date())
            val msg = "Today is $dateStr."
            return CommandOutcome.Handled(msg, msg)
        }

        // Live Weather / Currency / Internet Search routes
        if (lower.startsWith("weather in ") || lower == "weather" || "mausam" in lower || "मौसम" in lower) {
            val city = lower.removePrefix("weather in ").removePrefix("weather").trim().ifBlank { "Kathmandu" }
            val msg = "Checking live weather for $city in Live Web."
            return CommandOutcome.Handled(msg, msg, navigateToTab = "tools", openToolsSection = 5, liveMode = "weather", liveQuery = city)
        }
        if (lower.startsWith("search ") || lower.startsWith("look up ") || lower.startsWith("google ")) {
            val q = lower.removePrefix("search ").removePrefix("look up ").removePrefix("google ").trim()
            if (q.isNotBlank()) {
                val msg = "Searching live sources for \"$q\"."
                return CommandOutcome.Handled(msg, msg, navigateToTab = "tools", openToolsSection = 5, liveMode = "search", liveQuery = q)
            }
        }
        if ("exchange rate" in lower || "currency rate" in lower || "dollar rate" in lower) {
            val msg = "Opening live currency exchange rates."
            return CommandOutcome.Handled(msg, msg, navigateToTab = "tools", openToolsSection = 5, liveMode = "currency")
        }

        // Set Alarm
        if ("alarm" in lower || "अलार्म" in lower) {
            val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower)
            var hour = 7
            var minute = 0
            if (timeMatch != null) {
                var h = timeMatch.groupValues[1].toIntOrNull() ?: 7
                val m = timeMatch.groupValues[2].toIntOrNull() ?: 0
                val ampm = timeMatch.groupValues[3]
                if (ampm == "pm" && h < 12) h += 12
                if (ampm == "am" && h == 12) h = 0
                hour = h.coerceIn(0, 23)
                minute = m.coerceIn(0, 59)
            }
            val res = device.openAlarm(hour, minute)
            return CommandOutcome.Handled(res.message, res.message)
        }

        // Battery & Storage
        if ("battery" in lower || "बैटरी" in lower || "चार्ज" in lower) {
            val t = device.getTelemetry()
            val chargeText = if (t.isCharging) "and charging" else "on battery"
            val msg = "Your battery is at ${t.batteryPercent}% $chargeText (${String.format(Locale.US, "%.1f", t.batteryTempC)}°C)."
            return CommandOutcome.Handled(msg, msg)
        }
        if ("storage" in lower || ("memory" in lower && "phone" in lower) || "स्पेस" in lower) {
            val t = device.getTelemetry()
            val msg = String.format(
                Locale.US,
                "You have %.1f GB free out of %.1f GB total storage, and %.1f GB available RAM.",
                t.freeStorageGb, t.totalStorageGb, t.freeRamGb
            )
            return CommandOutcome.Handled(msg, msg)
        }

        // Read notifications
        if ("read my notification" in lower || "read notification" in lower || "my notification" in lower || "नोटिफिकेशन" in lower) {
            if (!device.isNotificationListenerEnabled()) {
                val msg = "Notification Access isn't enabled yet. Opening Message Assistant so you can grant it safely."
                return CommandOutcome.Handled(msg, msg, navigateToTab = "control", openControlSection = 2)
            }
            val notifs = VirgoNotificationListenerService.notifications.value
            val msg = if (notifs.isEmpty()) {
                "You have no new notifications right now."
            } else {
                val summary = notifs.take(3).joinToString(" ") {
                    "From ${it.appName}, ${it.sender}: ${it.text.take(90)}."
                }
                "Here are your latest notifications. $summary"
            }
            return CommandOutcome.Handled(msg, msg, navigateToTab = "control", openControlSection = 2)
        }

        if ("reply to" in lower || "reply message" in lower || "help me reply" in lower || "जवाब" in lower || "रिप्लाई" in lower) {
            val msg = "Opening Smart Message Assistant so you can review notifications and confirm your reply before sending."
            return CommandOutcome.Handled(msg, msg, navigateToTab = "control", openControlSection = 2)
        }

        // System shortcuts
        if ("wi-fi" in lower || "wifi" in lower) {
            val res = device.openWifiSettings()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("bluetooth" in lower) {
            val res = device.openBluetoothSettings()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("location setting" in lower || "gps" in lower) {
            val res = device.openLocationSettings()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("volume setting" in lower || "sound setting" in lower) {
            val res = device.openSoundSettings()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("notification setting" in lower) {
            val res = device.openNotificationSettings()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("game turbo" in lower || "game booster" in lower || "gaming mode" in lower || "gaming tool" in lower) {
            val res = device.openGameTools()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("calendar" in lower) {
            val res = device.openCalendar()
            return CommandOutcome.Handled(res.message, res.message)
        }
        if ("qr" in lower || "scan" in lower) {
            val res = device.openCamera(frontFacing = false)
            return CommandOutcome.Handled("Opening camera for scanning.", "Opening camera — if your device has Google Lens or Scanner enabled, tap Scan QR.", null)
        }

        // App Launchers
        if (lower.startsWith("open ") || lower.startsWith("launch ") || lower.startsWith("start ") || "खोलो" in lower || "खोल" in lower || "khola" in lower) {
            val appTarget = lower
                .removePrefix("open ")
                .removePrefix("launch ")
                .removePrefix("start ")
                .replace("खोलो", "")
                .replace("खोल", "")
                .replace("khola", "")
                .trim()
            if (appTarget.isNotBlank()) {
                val res = device.launchNamedApp(appTarget)
                return CommandOutcome.Handled(res.message, res.message)
            }
        }

        return CommandOutcome.ForwardToAi(original)
    }
}
