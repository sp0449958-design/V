package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.VirgoGlassCard
import com.example.ui.components.VirgoOrb
import com.example.ui.components.VirgoStatusPill
import com.example.ui.components.VoiceWaveform
import com.example.ui.theme.VirgoAmber
import com.example.ui.theme.VirgoCyan
import com.example.ui.theme.VirgoCyanGlow
import com.example.ui.theme.VirgoEmerald
import com.example.ui.theme.VirgoGlassBorder
import com.example.ui.theme.VirgoGlassBorderViolet
import com.example.ui.theme.VirgoLavender
import com.example.ui.theme.VirgoRose
import com.example.ui.theme.VirgoTextMuted
import com.example.ui.theme.VirgoTextPrimary
import com.example.ui.theme.VirgoTextSecondary
import com.example.ui.theme.VirgoViolet
import com.example.ui.theme.VirgoVoid
import com.example.viewmodel.OrbState
import com.example.viewmodel.VirgoViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class QuickShortcut(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: VirgoViewModel,
    onRequestMicAndListen: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenTools: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleVoiceChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val orbState by viewModel.orbState.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val voiceChatActive by viewModel.voiceChatActive.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val amplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val partialText by viewModel.voicePartialText.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val commandHistory by viewModel.commandHistory.collectAsStateWithLifecycle()

    var quickPrompt by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        viewModel.refreshTelemetry()
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val timeText = remember(now) { SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now) }
    val dateText = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now) }
    val greeting = remember(now, settings.userName, settings.language) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val base = when {
            settings.language == "Hindi" -> "नमस्ते"
            settings.language == "Nepali" -> "नमस्ते"
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
        if (settings.userName.isNotBlank()) "$base, ${settings.userName}" else base
    }

    val shortcuts = remember(isTorchOn) {
        listOf(
            QuickShortcut(
                label = if (isTorchOn) "Torch ON" else "Flashlight",
                icon = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                accent = if (isTorchOn) VirgoAmber else VirgoCyan,
                tag = "quick_flashlight"
            ) { viewModel.toggleFlashlight() },
            QuickShortcut("Front Cam", Icons.Filled.CameraFront, VirgoViolet, "quick_front_cam") {
                viewModel.openCamera(frontFacing = true)
            },
            QuickShortcut("Back Cam", Icons.Filled.CameraAlt, VirgoCyanGlow, "quick_back_cam") {
                viewModel.openCamera(frontFacing = false)
            },
            QuickShortcut("YouTube", Icons.Filled.PlayArrow, VirgoRose, "quick_youtube") {
                viewModel.runDeviceAction(viewModel.deviceController.launchNamedApp("YouTube"))
            },
            QuickShortcut("Free Fire", Icons.Filled.SportsEsports, VirgoAmber, "quick_freefire") {
                viewModel.runDeviceAction(viewModel.deviceController.launchNamedApp("Free Fire"))
            },
            QuickShortcut("WhatsApp", Icons.Filled.Chat, VirgoEmerald, "quick_whatsapp") {
                viewModel.runDeviceAction(viewModel.deviceController.launchNamedApp("WhatsApp"))
            },
            QuickShortcut("Lock Screen", Icons.Filled.Lock, VirgoRose, "quick_lock") {
                viewModel.requestLockScreenConfirmation()
            },
            QuickShortcut("Alarm", Icons.Filled.Alarm, VirgoCyan, "quick_alarm") {
                viewModel.runDeviceAction(viewModel.deviceController.openAlarm())
            },
            QuickShortcut("Game Tools", Icons.Filled.SportsEsports, VirgoViolet, "quick_gametools") {
                viewModel.runDeviceAction(viewModel.deviceController.openGameTools())
            },
            QuickShortcut("Notifs", Icons.Filled.NotificationsActive, VirgoCyanGlow, "quick_notifs") {
                onOpenNotifications()
            },
            QuickShortcut("Settings", Icons.Filled.Settings, VirgoLavender, "quick_settings") {
                viewModel.runDeviceAction(viewModel.deviceController.launchNamedApp("Settings"))
            },
            QuickShortcut("Live Weather", Icons.Filled.WbSunny, VirgoAmber, "quick_weather") {
                viewModel.handleUserInput("weather in Kathmandu", speakResponse = false)
            }
        )
    }

    val voiceSuggestions = listOf(
        "Hello Virgo",
        "Turn on flashlight",
        "Open front camera",
        "Open back camera",
        "Tell me the time",
        "Battery status",
        "Open YouTube",
        "Open Free Fire",
        "Read my notifications"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "VIRGO AI",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 3.sp,
                            brush = Brush.linearGradient(listOf(VirgoCyanGlow, VirgoLavender))
                        )
                    )
                    Text(
                        text = "$greeting • Ready to help",
                        style = MaterialTheme.typography.bodySmall,
                        color = VirgoTextSecondary
                    )
                }
                Row {
                    IconButton(
                        onClick = {
                            if (overlayRunning) viewModel.stopOverlay()
                            else if (viewModel.deviceController.canDrawOverlays()) viewModel.startOverlay()
                            else onRequestOverlayPermission()
                        },
                        modifier = Modifier.testTag("home_overlay_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = if (overlayRunning) "Hide floating assistant" else "Show floating assistant",
                            tint = if (overlayRunning) VirgoEmerald else VirgoLavender
                        )
                    }
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("open_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Voice command history",
                            tint = VirgoCyanGlow
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Open settings",
                            tint = VirgoTextPrimary
                        )
                    }
                }
            }
        }

        // Live Clock, Battery & Storage HUD Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VirgoGlassCard(
                    modifier = Modifier.weight(1.2f),
                    borderColor = VirgoGlassBorder
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VirgoTextPrimary
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = VirgoCyanGlow
                    )
                }
                VirgoGlassCard(
                    modifier = Modifier.weight(0.9f),
                    borderColor = if (telemetry.batteryPercent < 20) VirgoRose.copy(alpha = 0.5f) else VirgoGlassBorderViolet
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                            contentDescription = "Battery status",
                            tint = if (telemetry.isCharging) VirgoEmerald else VirgoCyanGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = VirgoTextPrimary
                        )
                    }
                    Text(
                        text = if (telemetry.isCharging) "Charging" else String.format(Locale.US, "%.1f°C", telemetry.batteryTempC),
                        style = MaterialTheme.typography.labelSmall,
                        color = VirgoTextSecondary
                    )
                }
                VirgoGlassCard(
                    modifier = Modifier.weight(0.9f),
                    borderColor = VirgoGlassBorder
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = "Free storage",
                            tint = VirgoViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.0fG", telemetry.freeStorageGb),
                            style = MaterialTheme.typography.titleLarge,
                            color = VirgoTextPrimary
                        )
                    }
                    Text(
                        text = "Free Space",
                        style = MaterialTheme.typography.labelSmall,
                        color = VirgoTextSecondary
                    )
                }
            }
        }

        // Centerpiece Holographic AI Orb & Waveform
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                val stateLabel = when (orbState) {
                    OrbState.IDLE -> "TAP ORB TO SPEAK"
                    OrbState.LISTENING -> "LISTENING..."
                    OrbState.THINKING -> "THINKING..."
                    OrbState.SPEAKING -> "SPEAKING..."
                    OrbState.ERROR -> "TAP TO RETRY"
                }
                val dotColor = when (orbState) {
                    OrbState.IDLE -> VirgoCyan
                    OrbState.LISTENING -> VirgoCyanGlow
                    OrbState.THINKING -> VirgoViolet
                    OrbState.SPEAKING -> VirgoEmerald
                    OrbState.ERROR -> VirgoRose
                }
                VirgoStatusPill(label = stateLabel, dotColor = dotColor)
                Spacer(modifier = Modifier.height(6.dp))
                VirgoOrb(
                    state = orbState,
                    amplitude = amplitude,
                    size = 212.dp,
                    onClick = {
                        when {
                            isListening -> viewModel.stopVoiceCommand()
                            isSpeaking || isThinking -> viewModel.cancelActiveAiAndSpeech()
                            else -> onRequestMicAndListen()
                        }
                    },
                    modifier = Modifier.testTag("virgo_orb_button")
                )

                AnimatedVisibility(visible = isSpeaking || isThinking) {
                    TextButton(
                        onClick = { viewModel.cancelActiveAiAndSpeech() },
                        modifier = Modifier.testTag("stop_virgo_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = "Stop VIRGO", tint = VirgoRose, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop (\"Virgo stop\")", color = VirgoRose, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onToggleVoiceChat,
                    shape = RoundedCornerShape(999.dp),
                    color = if (voiceChatActive) VirgoEmerald.copy(alpha = 0.24f) else VirgoViolet.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, if (voiceChatActive) VirgoEmerald else VirgoLavender.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("home_voice_chat_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceChatActive) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (voiceChatActive) "End live voice chat" else "Start live voice chat",
                            tint = if (voiceChatActive) VirgoEmerald else VirgoLavender,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (voiceChatActive) "Live Voice Chat ON · Tap to End" else "Start Live Voice Chat",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (voiceChatActive) VirgoEmerald else VirgoTextPrimary
                        )
                    }
                }

                AnimatedVisibility(visible = isListening || isSpeaking || partialText.isNotBlank() || !voiceError.isNullOrBlank()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        VoiceWaveform(
                            isActive = isListening || isSpeaking,
                            amplitude = if (isListening) amplitude else 0.55f,
                            color = if (isSpeaking) VirgoEmerald else VirgoCyan
                        )
                        if (partialText.isNotBlank()) {
                            Text(
                                text = "\"$partialText\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VirgoCyanGlow,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (!voiceError.isNullOrBlank()) {
                            Text(
                                text = voiceError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = VirgoRose,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Voice Mic Button + Quick Text Chat Input
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = quickPrompt,
                        onValueChange = { quickPrompt = it },
                        placeholder = {
                            Text(
                                "Ask VIRGO in English, हिन्दी, or नेपाली...",
                                style = MaterialTheme.typography.bodySmall,
                                color = VirgoTextMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VirgoCyan,
                            unfocusedBorderColor = VirgoGlassBorder,
                            focusedTextColor = VirgoTextPrimary,
                            unfocusedTextColor = VirgoTextPrimary,
                            cursorColor = VirgoCyanGlow
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_chat_input")
                    )

                    Surface(
                        onClick = {
                            if (quickPrompt.isNotBlank()) {
                                val text = quickPrompt
                                quickPrompt = ""
                                viewModel.handleUserInput(text)
                                onOpenChat()
                            } else {
                                onRequestMicAndListen()
                            }
                        },
                        shape = CircleShape,
                        color = if (isListening) VirgoRose else VirgoCyan,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("home_mic_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    quickPrompt.isNotBlank() -> Icons.AutoMirrored.Filled.Send
                                    isListening -> Icons.Filled.Stop
                                    else -> Icons.Filled.Mic
                                },
                                contentDescription = if (quickPrompt.isNotBlank()) "Send message" else "Start voice command",
                                tint = VirgoVoid
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(voiceSuggestions) { cmd ->
                        Surface(
                            onClick = { viewModel.handleUserInput(cmd) },
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF101C3D),
                            border = BorderStroke(1.dp, VirgoCyan.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = cmd,
                                style = MaterialTheme.typography.labelMedium,
                                color = VirgoCyanGlow,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Shortcuts Grid
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Phone Actions",
                        style = MaterialTheme.typography.titleLarge,
                        color = VirgoTextPrimary
                    )
                    TextButton(onClick = onOpenTools) {
                        Text("Smart Tools", color = VirgoCyanGlow)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                shortcuts.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(82.dp)
                                    .testTag(item.tag)
                                    .clickable(onClick = item.onClick),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xBB0D1630),
                                border = BorderStroke(1.dp, item.accent.copy(alpha = 0.30f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(item.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = item.label,
                                            tint = item.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VirgoTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Open Full Conversation CTA
        item {
            VirgoGlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = VirgoGlassBorderViolet,
                onClick = onOpenChat
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Gemini AI Conversation",
                            style = MaterialTheme.typography.titleMedium,
                            color = VirgoTextPrimary
                        )
                        Text(
                            text = "Natural chat in English, Hindi & Nepali with voice playback",
                            style = MaterialTheme.typography.bodySmall,
                            color = VirgoTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(VirgoViolet.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "Open chat",
                            tint = VirgoLavender
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = Color(0xFF0A1128)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Voice & Command History",
                        style = MaterialTheme.typography.titleLarge,
                        color = VirgoTextPrimary
                    )
                    if (commandHistory.isNotEmpty()) {
                        TextButton(onClick = { viewModel.clearCommandHistory() }) {
                            Text("Clear", color = VirgoRose)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (commandHistory.isEmpty()) {
                    Text(
                        "No commands logged yet. Try tapping the orb and saying \"Hello Virgo\" or \"Turn on flashlight\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VirgoTextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(340.dp)
                    ) {
                        items(commandHistory, key = { it.id }) { item ->
                            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.commandText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VirgoCyanGlow,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (item.wasOffline) "OFFLINE" else "GEMINI",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.wasOffline) VirgoEmerald else VirgoLavender,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.outcome,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VirgoTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
