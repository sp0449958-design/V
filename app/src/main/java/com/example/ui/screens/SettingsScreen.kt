package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.services.ApkDownloadState
import com.example.services.UpdateCheckResult
import com.example.services.VirgoVoiceService
import com.example.ui.components.VirgoGlassCard
import com.example.ui.theme.JetBrainsMonoFamily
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
import com.example.viewmodel.VirgoViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: VirgoViewModel,
    onRequestMicPermission: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateResult.collectAsStateWithLifecycle()
    val checkingUpdates by viewModel.checkingUpdates.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val wakeServiceState by viewModel.wakeServiceState.collectAsStateWithLifecycle()
    val apkDownloadState by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    val exportedApk by viewModel.exportedApk.collectAsStateWithLifecycle()
    val exportingApk by viewModel.exportingApk.collectAsStateWithLifecycle()

    var repoSlug by remember(settings.releaseRepoSlug) { mutableStateOf(settings.releaseRepoSlug) }
    var userNameInput by remember(settings.userName) { mutableStateOf(settings.userName) }

    val micGranted = viewModel.deviceController.hasPermission(Manifest.permission.RECORD_AUDIO)
    val camGranted = viewModel.deviceController.hasPermission(Manifest.permission.CAMERA)
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        viewModel.deviceController.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
    } else true
    val listenerEnabled = viewModel.deviceController.isNotificationListenerEnabled()
    val adminEnabled = viewModel.deviceController.isDeviceAdminActive()
    val batteryUnrestricted = viewModel.deviceController.isIgnoringBatteryOptimizations()
    val overlayGranted = viewModel.deviceController.canDrawOverlays()
    val dndGranted = viewModel.deviceController.isDndAccessGranted()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium, color = VirgoTextPrimary)
            Text("Themes, voice, personality, permissions, security & APK updates", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
        }

        // Multi-Theme & Custom Gallery Studio
        item {
            ThemeStudioCard(viewModel = viewModel, settings = settings)
        }

        // Personalization & Language
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Text("Assistant Profile & Language", style = MaterialTheme.typography.titleMedium, color = VirgoLavender)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = userNameInput,
                        onValueChange = { userNameInput = it },
                        label = { Text("Your name (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { scope.launch { viewModel.settingsRepo.setUserName(userNameInput) }; viewModel.showMessage("Name saved.") },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid)
                    ) { Text("Save") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Language", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Auto", "English", "Hindi", "Nepali").forEach { lang ->
                        val active = settings.language == lang
                        Surface(
                            onClick = { scope.launch { viewModel.settingsRepo.setLanguage(lang) } },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VirgoCyan.copy(alpha = 0.25f) else Color(0xFF0E1734),
                            border = BorderStroke(1.dp, if (active) VirgoCyan else VirgoGlassBorder)
                        ) {
                            Text(lang, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Personality", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Sweet & Caring", "Friendly", "Concise")) { p ->
                        val active = settings.personality == p
                        Surface(
                            onClick = { scope.launch { viewModel.settingsRepo.setPersonality(p) } },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VirgoViolet.copy(alpha = 0.30f) else Color(0xFF0E1734),
                            border = BorderStroke(1.dp, if (active) VirgoLavender else VirgoGlassBorder)
                        ) {
                            Text(p, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
            }
        }

        // Voice Settings
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("Voice & Speech Settings", style = MaterialTheme.typography.titleMedium, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                SwitchRow("Auto-speak replies", "Read answers aloud in a warm tone", settings.autoSpeak) {
                    scope.launch { viewModel.settingsRepo.setAutoSpeak(it) }
                }
                Text("Speech Speed: ${String.format(Locale.US, "%.2fx", settings.ttsSpeed)}", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                Slider(
                    value = settings.ttsSpeed,
                    onValueChange = { scope.launch { viewModel.settingsRepo.setTtsSpeed(it) } },
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = VirgoCyanGlow, activeTrackColor = VirgoCyan)
                )
                Text("Voice Pitch: ${String.format(Locale.US, "%.2f", settings.ttsPitch)}", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                Slider(
                    value = settings.ttsPitch,
                    onValueChange = { scope.launch { viewModel.settingsRepo.setTtsPitch(it) } },
                    valueRange = 0.75f..1.45f,
                    colors = SliderDefaults.colors(thumbColor = VirgoLavender, activeTrackColor = VirgoViolet)
                )
                if (voices.isNotEmpty()) {
                    Text("Available Device Voices (Female-style prioritized)", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(voices.take(10), key = { it.name }) { v ->
                            val active = settings.ttsVoiceName == v.name
                            Surface(
                                onClick = { scope.launch { viewModel.settingsRepo.setTtsVoiceName(v.name) } },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) VirgoEmerald.copy(alpha = 0.2f) else Color(0xFF101C3D),
                                border = BorderStroke(1.dp, if (active) VirgoEmerald else VirgoGlassBorder)
                            ) {
                                Text(v.displayName, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedButton(onClick = { viewModel.ttsService.speak("Hello! I am VIRGO AI. I'm always here to support you with warmth and respect.") }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, null, Modifier.size(18.dp), tint = VirgoEmerald)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Voice", color = VirgoEmerald)
                }
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow(
                    "Hands-free \"Hey Virgo\" Listener",
                    "Runs a visible foreground microphone notification so you can say \"Hey Virgo\" while using other apps. Uses Android SpeechRecognizer with Pause/Stop privacy controls.",
                    settings.wakeWordServiceEnabled
                ) { viewModel.setWakeWordServiceEnabled(it) }
                Spacer(modifier = Modifier.height(6.dp))
                val wakeLabel = when (wakeServiceState) {
                    VirgoVoiceService.WakeServiceState.LISTENING -> "STATUS: LISTENING"
                    VirgoVoiceService.WakeServiceState.PAUSED -> "STATUS: PAUSED"
                    VirgoVoiceService.WakeServiceState.NO_PERMISSION -> "STATUS: MIC PERMISSION NEEDED"
                    VirgoVoiceService.WakeServiceState.STOPPED -> "STATUS: STOPPED"
                }
                val wakeColor = when (wakeServiceState) {
                    VirgoVoiceService.WakeServiceState.LISTENING -> VirgoEmerald
                    VirgoVoiceService.WakeServiceState.PAUSED -> VirgoAmber
                    VirgoVoiceService.WakeServiceState.NO_PERMISSION -> VirgoRose
                    VirgoVoiceService.WakeServiceState.STOPPED -> VirgoTextMuted
                }
                Text(
                    text = wakeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = wakeColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (!micGranted) onRequestMicPermission()
                            else viewModel.setWakeWordServiceEnabled(true)
                        },
                        modifier = Modifier.weight(1f).testTag("wake_start_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp), tint = VirgoEmerald)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (wakeServiceState == VirgoVoiceService.WakeServiceState.PAUSED) "Resume" else "Start", color = VirgoEmerald)
                    }
                    OutlinedButton(
                        onClick = { viewModel.pauseWakeService() },
                        enabled = wakeServiceState == VirgoVoiceService.WakeServiceState.LISTENING,
                        modifier = Modifier.weight(1f).testTag("wake_pause_button")
                    ) {
                        Icon(Icons.Filled.Pause, null, Modifier.size(16.dp), tint = VirgoAmber)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pause", color = VirgoAmber)
                    }
                    OutlinedButton(
                        onClick = { viewModel.setWakeWordServiceEnabled(false) },
                        enabled = wakeServiceState != VirgoVoiceService.WakeServiceState.STOPPED,
                        modifier = Modifier.weight(1f).testTag("wake_stop_button")
                    ) {
                        Icon(Icons.Filled.Stop, null, Modifier.size(16.dp), tint = VirgoRose)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop", color = VirgoRose)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Android shows the green microphone privacy indicator while active. Continuous hidden listening without a foreground notification isn't permitted without dedicated DSP hardware.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
            }
        }

        // Floating Overlay Assistant ("Display Over Other Apps")
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet, modifier = Modifier.testTag("floating_overlay_card")) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Widgets, null, tint = VirgoLavender)
                    Text("Floating Overlay Assistant", style = MaterialTheme.typography.titleMedium, color = VirgoLavender)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Float a draggable glowing Lavender Heart icon above other apps. Tap it to open a compact voice card with live speech, streaming reply, Stop, Minimize & Close.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (overlayRunning) "Overlay: ACTIVE on screen"
                    else if (overlayGranted) "Overlay permission granted — ready to launch"
                    else "Requires \"Display over other apps\" permission",
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        overlayRunning -> VirgoEmerald
                        overlayGranted -> VirgoCyanGlow
                        else -> VirgoAmber
                    },
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!overlayGranted) {
                        Button(
                            onClick = onRequestOverlayPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet),
                            modifier = Modifier.weight(1f).testTag("grant_overlay_button")
                        ) {
                            Text("Grant Permission")
                        }
                    } else {
                        Button(
                            onClick = { if (overlayRunning) viewModel.stopOverlay() else viewModel.startOverlay() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (overlayRunning) VirgoRose else VirgoCyan,
                                contentColor = VirgoVoid
                            ),
                            modifier = Modifier.weight(1f).testTag("toggle_overlay_button")
                        ) {
                            Text(if (overlayRunning) "Hide Floating VIRGO" else "Show Floating VIRGO")
                        }
                    }
                }
            }
        }

        // Privacy & Memory Controls
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, null, tint = VirgoEmerald)
                    Text("Privacy, Memory & Security", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                SwitchRow("Use optional AI Memory", "Share your saved local preferences with Gemini", settings.memoryEnabled) {
                    scope.launch { viewModel.settingsRepo.setMemoryEnabled(it) }
                }
                Text(
                    "• Backend: Firebase AI Logic with App Check attestation (no API key hardcoded in APK).\n• Passwords: Never requested or stored.\n• Messages & Lock Screen: Always require explicit user confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { viewModel.clearAllMemories() }) {
                        Text("Wipe Memories", color = VirgoRose)
                    }
                    OutlinedButton(onClick = { viewModel.clearCurrentChat() }) {
                        Text("Clear Chat", color = VirgoAmber)
                    }
                }
            }
        }

        // Permission Manager
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("Permission Manager", style = MaterialTheme.typography.titleMedium, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                PermissionRow("Microphone", micGranted) { onRequestMicPermission() }
                PermissionRow("Camera & Torch", camGranted) { onRequestCameraPermission() }
                PermissionRow("Notifications", notifGranted) { onRequestNotifPermission() }
                PermissionRow("Notification Listener", listenerEnabled) {
                    viewModel.deviceController.openNotificationListenerSettings()
                }
                PermissionRow("Device Admin (Lock)", adminEnabled) { onRequestDeviceAdmin() }
                PermissionRow("Display Over Other Apps", overlayGranted) { onRequestOverlayPermission() }
                PermissionRow("Do Not Disturb Access", dndGranted) {
                    viewModel.deviceController.openDndAccessSettings()
                }
                PermissionRow("Battery Unrestricted", batteryUnrestricted) {
                    viewModel.deviceController.openBatteryOptimizationSettings()
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.BatterySaver, null, tint = VirgoAmber, modifier = Modifier.size(16.dp))
                    Text(
                        "On Redmi Note 11 Pro+ 5G (MIUI/HyperOS), set Battery Saver to \"No restrictions\" only if you use scheduled reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VirgoTextSecondary
                    )
                }
            }
        }

        // APK BUILD, DOWNLOAD & UPDATE MODULE
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet, modifier = Modifier.testTag("apk_update_card")) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = "VIRGO AI Icon",
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.SystemUpdate, null, tint = VirgoCyanGlow, modifier = Modifier.size(18.dp))
                            Text("APK Download & Updates", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                        }
                        Text(
                            "Package: ${BuildConfig.APPLICATION_ID}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = VirgoCyanGlow
                        )
                        Text(
                            "Installed: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) • ${Build.SUPPORTED_ABIS.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VirgoTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                // 1-Tap Working Local APK Export / Save to Downloads
                Button(
                    onClick = { viewModel.exportInstalledApk() },
                    enabled = !exportingApk,
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid),
                    modifier = Modifier.fillMaxWidth().testTag("export_apk_button")
                ) {
                    if (exportingApk) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = VirgoVoid, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving APK to Downloads...")
                    } else {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("DOWNLOAD APK TO PHONE")
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Saves the real installed VIRGO-AI-v${BuildConfig.VERSION_NAME}.apk straight into your phone's Downloads folder (works offline, no server needed).",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )

                exportedApk?.let { exp ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1D29))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "APK READY — ${exp.fileName} (${String.format(Locale.US, "%.1f MB", exp.sizeMb)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = VirgoEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (exp.savedToPublicDownloads) "Saved to Downloads folder & ready to share." else "Saved in app Downloads & ready to share/install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VirgoTextSecondary
                        )
                        Text(
                            text = "SHA-256: ${exp.sha256.take(20)}…",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = VirgoLavender
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.shareExportedApk(exp.filePath) },
                                modifier = Modifier.weight(1f).testTag("share_apk_button")
                            ) {
                                Icon(Icons.Filled.Share, null, Modifier.size(16.dp), tint = VirgoCyanGlow)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", color = VirgoCyanGlow)
                            }
                            OutlinedButton(
                                onClick = { viewModel.openDownloadsFolder() },
                                modifier = Modifier.weight(1f).testTag("open_downloads_button")
                            ) {
                                Icon(Icons.Filled.FolderOpen, null, Modifier.size(16.dp), tint = VirgoLavender)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Downloads", color = VirgoLavender)
                            }
                        }
                        Button(
                            onClick = { viewModel.installDownloadedApk(exp.filePath) },
                            colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                            modifier = Modifier.fillMaxWidth().testTag("install_exported_apk_button")
                        ) {
                            Icon(Icons.Filled.InstallMobile, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("INSTALL / REINSTALL APK")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                val isDirectHttps = repoSlug.trim().startsWith("https://")
                OutlinedTextField(
                    value = repoSlug,
                    onValueChange = { repoSlug = it },
                    label = { Text("Online Update: GitHub repo or direct https:// APK URL") },
                    placeholder = { Text("owner/repo or https://.../virgo-ai.apk", color = VirgoTextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("update_repo_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (isDirectHttps) {
                    Button(
                        onClick = { viewModel.downloadApkFromDirectUrl(repoSlug) },
                        enabled = apkDownloadState !is ApkDownloadState.Downloading,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet),
                        modifier = Modifier.fillMaxWidth().testTag("download_direct_url_button")
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DOWNLOAD APK FROM LINK")
                    }
                } else {
                    Button(
                        onClick = { viewModel.checkForUpdates(repoSlug) },
                        enabled = !checkingUpdates,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                        modifier = Modifier.fillMaxWidth().testTag("check_updates_button")
                    ) {
                        if (checkingUpdates) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = VirgoVoid, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Latest Release")
                        }
                    }
                }

                // Always show direct HTTPS download progress/status even without GitHub Release lookup
                if (isDirectHttps && apkDownloadState !is ApkDownloadState.Idle) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ApkDownloadStatusBlock(
                        state = apkDownloadState,
                        onCancel = { viewModel.cancelApkDownload() },
                        onRetry = { viewModel.downloadApkFromDirectUrl(repoSlug) },
                        onInstall = { path -> viewModel.installDownloadedApk(path) }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                when (val res = updateResult) {
                    null -> {
                        if (!isDirectHttps) {
                            Text(
                                "Paste a GitHub Releases repo (owner/repo) or a direct https:// APK link above to download updates over HTTPS.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VirgoTextSecondary
                            )
                        }
                    }
                    UpdateCheckResult.NotConfigured -> {
                        Text(
                            "No release repository configured yet. Enter owner/repo after publishing a GitHub Release with a signed APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VirgoAmber
                        )
                    }
                    is UpdateCheckResult.Error -> {
                        Text(res.message, style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                    }
                    is UpdateCheckResult.Success -> {
                        val info = res.info
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A142D))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (info.isUpdateAvailable) "Update Available: v${info.latestVersion}" else "Up to date (v${info.latestVersion})",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (info.isUpdateAvailable) VirgoEmerald else VirgoCyanGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Text("Released: ${info.releaseDate}", style = MaterialTheme.typography.labelSmall, color = VirgoTextSecondary)
                            info.apkSizeMb?.let {
                                Text("APK Size: ${String.format(Locale.US, "%.1f MB", it)}", style = MaterialTheme.typography.labelSmall, color = VirgoTextSecondary)
                            }
                            info.sha256Hint?.let {
                                Text("SHA-256: $it", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = VirgoLavender)
                            }
                            Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                            if (info.apkDownloadUrl != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                ApkDownloadStatusBlock(
                                    state = apkDownloadState,
                                    idleButtonLabel = if (info.isUpdateAvailable) "DOWNLOAD LATEST APK" else "DOWNLOAD RELEASE APK",
                                    onCancel = { viewModel.cancelApkDownload() },
                                    onRetry = { viewModel.startApkDownload(info.apkDownloadUrl, info.latestVersion, info.sha256Hint) },
                                    onInstall = { path -> viewModel.installDownloadedApk(path) }
                                )
                            } else {
                                Text("No .apk asset attached to this release.", style = MaterialTheme.typography.bodySmall, color = VirgoAmber)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Build & Sign Instructions (Redmi Note 11 Pro+ 5G):\n1. Export this project and open in Android Studio.\n2. Run Build → Generate Signed App Bundle / APK (keep the same keystore so future updates preserve data).\n3. Or run ./gradlew assembleRelease with KEYSTORE_PATH, STORE_PASSWORD & KEY_PASSWORD env vars.\n4. Verify signature with apksigner verify --print-certs and upload the APK + SHA-256 checksum to GitHub Releases.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
            }
        }

        // About
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("About VIRGO AI", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                Text(
                    "Your World, Your Voice, Your Assistant.\nBuilt natively with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and Firebase AI Logic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = VirgoTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = VirgoCyanGlow, checkedTrackColor = VirgoViolet.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                contentDescription = if (granted) "$label granted" else "$label not granted",
                tint = if (granted) VirgoEmerald else VirgoAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(label, style = MaterialTheme.typography.bodySmall, color = VirgoTextPrimary)
        }
        TextButton(onClick = onAction) {
            Text(if (granted) "Manage" else "Grant", color = if (granted) VirgoTextSecondary else VirgoCyanGlow)
        }
    }
}

@Composable
private fun ApkDownloadStatusBlock(
    state: ApkDownloadState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onInstall: (String) -> Unit,
    idleButtonLabel: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (state) {
            is ApkDownloadState.Downloading -> {
                Text(
                    text = "DOWNLOADING VIRGO AI... ${state.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = VirgoCyanGlow,
                    fontWeight = FontWeight.Bold
                )
                LinearProgressIndicator(
                    progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = VirgoCyanGlow,
                    trackColor = Color(0xFF1A2952),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
                Text(
                    text = if (state.totalMb > 0f) {
                        String.format(Locale.US, "%.1f MB / %.1f MB", state.downloadedMb, state.totalMb)
                    } else {
                        String.format(Locale.US, "%.1f MB downloaded", state.downloadedMb)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = VirgoTextSecondary
                )
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_apk_download_button")
                ) {
                    Text("Cancel Download", color = VirgoRose)
                }
            }
            is ApkDownloadState.Completed -> {
                Text(
                    text = "DOWNLOAD COMPLETE — ${state.fileName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VirgoEmerald,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when (state.checksumVerified) {
                        true -> "SHA-256 checksum verified!"
                        null -> "SHA-256: ${state.sha256.take(18)}… (computed locally)"
                        false -> "Checksum mismatch"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.checksumVerified == true) VirgoEmerald else VirgoLavender
                )
                Button(
                    onClick = { onInstall(state.filePath) },
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid),
                    modifier = Modifier.fillMaxWidth().testTag("install_apk_button")
                ) {
                    Icon(Icons.Filled.InstallMobile, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("INSTALL VIRGO AI")
                }
            }
            is ApkDownloadState.Failed -> {
                Text(state.message, style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoAmber, contentColor = VirgoVoid),
                    modifier = Modifier.fillMaxWidth().testTag("retry_apk_download_button")
                ) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("RETRY DOWNLOAD")
                }
            }
            ApkDownloadState.Cancelled -> {
                Text(
                    "Download cancelled. Partial progress can resume if supported by the server.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VirgoAmber
                )
                if (idleButtonLabel != null) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid),
                        modifier = Modifier.fillMaxWidth().testTag("download_apk_button")
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(idleButtonLabel)
                    }
                }
            }
            ApkDownloadState.Idle -> {
                if (idleButtonLabel != null) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid),
                        modifier = Modifier.fillMaxWidth().testTag("download_apk_button")
                    ) {
                        Icon(Icons.Filled.Download, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(idleButtonLabel)
                    }
                }
            }
        }
    }
}
