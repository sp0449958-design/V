package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceShortcutEntity
import com.example.services.CapturedNotification
import com.example.services.VirgoNotificationListenerService
import com.example.ui.components.VirgoGlassCard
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
import java.util.Locale

@Composable
fun ControlScreen(
    viewModel: VirgoViewModel,
    initialSection: Int = 0,
    onRequestDeviceAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    var section by remember(initialSection) { mutableIntStateOf(initialSection) }
    val tabs = listOf("Phone", "Routines", "Messages", "Creator")

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text("Control Center", style = MaterialTheme.typography.headlineMedium, color = VirgoTextPrimary)
        Text(
            "Phone automation, smart routines, message replies & video prep",
            style = MaterialTheme.typography.bodySmall,
            color = VirgoTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = section == idx
                Surface(
                    onClick = { section = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) VirgoViolet.copy(alpha = 0.28f) else Color(0xFF0E1734),
                    border = BorderStroke(1.dp, if (selected) VirgoLavender else VirgoGlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_tab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) VirgoTextPrimary else VirgoTextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        when (section) {
            0 -> PhoneAutomationTab(viewModel, onRequestDeviceAdmin)
            1 -> RoutinesTab(viewModel)
            2 -> SmartMessagesTab(viewModel)
            else -> CreatorAssistantTab(viewModel)
        }
    }
}

@Composable
private fun PhoneAutomationTab(
    viewModel: VirgoViewModel,
    onRequestDeviceAdmin: () -> Unit
) {
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    var appQuery by remember { mutableStateOf("") }
    var mediaVol by remember(telemetry.mediaVolume) { mutableStateOf(telemetry.mediaVolume.toFloat()) }
    var alarmVol by remember(telemetry.alarmVolume) { mutableStateOf(telemetry.alarmVolume.toFloat()) }

    LaunchedEffect(Unit) {
        viewModel.refreshTelemetry()
        viewModel.loadInstalledApps()
    }

    val filteredApps = remember(installedApps, appQuery) {
        if (appQuery.isBlank()) installedApps.take(18)
        else installedApps.filter { it.label.contains(appQuery, ignoreCase = true) }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Telemetry card
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("Device Telemetry", style = MaterialTheme.typography.titleMedium, color = VirgoCyanGlow)
                Text(
                    "${telemetry.deviceModel} • ${telemetry.androidVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("Battery", "${telemetry.batteryPercent}%", if (telemetry.isCharging) "Charging" else "${telemetry.batteryTempC}°C")
                    MetricItem(
                        "Storage",
                        String.format(Locale.US, "%.1f GB", telemetry.freeStorageGb),
                        String.format(Locale.US, "of %.0f GB", telemetry.totalStorageGb)
                    )
                    MetricItem(
                        "RAM Free",
                        String.format(Locale.US, "%.1f GB", telemetry.freeRamGb),
                        String.format(Locale.US, "of %.1f GB", telemetry.totalRamGb)
                    )
                }
                if (telemetry.isXiaomiDevice) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Xiaomi / Redmi optimizations enabled (Game Turbo shortcut ready when supported).",
                        style = MaterialTheme.typography.bodySmall,
                        color = VirgoEmerald
                    )
                }
            }
        }

        // Hardware Controls: Flashlight, Cameras, Screen Lock
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Text("Hardware & Screen Control", style = MaterialTheme.typography.titleMedium, color = VirgoLavender)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.toggleFlashlight() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTorchOn) VirgoAmber else Color(0xFF172852),
                            contentColor = if (isTorchOn) VirgoVoid else VirgoTextPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("ctrl_flashlight")
                    ) {
                        Icon(if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isTorchOn) "Torch ON" else "Torch OFF", maxLines = 1)
                    }
                    Button(
                        onClick = { viewModel.requestLockScreenConfirmation() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E1832), contentColor = VirgoRose),
                        modifier = Modifier.weight(1f).testTag("ctrl_lock_screen")
                    ) {
                        Icon(Icons.Filled.Lock, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.openCamera(frontFacing = true) },
                        modifier = Modifier.weight(1f).testTag("ctrl_front_cam")
                    ) {
                        Icon(Icons.Filled.CameraFront, null, Modifier.size(18.dp), tint = VirgoLavender)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Front Cam", color = VirgoTextPrimary)
                    }
                    OutlinedButton(
                        onClick = { viewModel.openCamera(frontFacing = false) },
                        modifier = Modifier.weight(1f).testTag("ctrl_back_cam")
                    ) {
                        Icon(Icons.Filled.CameraAlt, null, Modifier.size(18.dp), tint = VirgoCyanGlow)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back Cam", color = VirgoTextPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val adminActive = viewModel.deviceController.isDeviceAdminActive()
                Text(
                    text = if (adminActive) {
                        "Screen Lock is authorized. Note: Android restricts waking/unlocking for security."
                    } else {
                        "Lock Screen needs explicit Device Admin approval. Tap to enable safely."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (adminActive) VirgoEmerald else VirgoAmber,
                    modifier = Modifier.clickable { if (!adminActive) onRequestDeviceAdmin() }.padding(vertical = 4.dp)
                )
            }
        }

        // Volume Sliders
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.VolumeUp, null, tint = VirgoCyanGlow)
                    Text("Volume Controls", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Media Volume: ${mediaVol.toInt()}/${telemetry.mediaVolumeMax}", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                Slider(
                    value = mediaVol,
                    onValueChange = {
                        mediaVol = it
                        viewModel.setVolume(viewModel.getMediaStreamType(), it.toInt())
                    },
                    valueRange = 0f..telemetry.mediaVolumeMax.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = VirgoCyanGlow, activeTrackColor = VirgoCyan)
                )
                Text("Alarm Volume: ${alarmVol.toInt()}/${telemetry.alarmVolumeMax}", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                Slider(
                    value = alarmVol,
                    onValueChange = {
                        alarmVol = it
                        viewModel.setVolume(viewModel.getAlarmStreamType(), it.toInt())
                    },
                    valueRange = 0f..telemetry.alarmVolumeMax.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(thumbColor = VirgoViolet, activeTrackColor = VirgoLavender)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.adjustVolume(-1)) },
                        modifier = Modifier.weight(1f).testTag("ctrl_vol_down")
                    ) {
                        Icon(Icons.Filled.VolumeDown, null, Modifier.size(16.dp), tint = VirgoCyanGlow)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Vol −", color = VirgoTextPrimary)
                    }
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.adjustVolume(1)) },
                        modifier = Modifier.weight(1f).testTag("ctrl_vol_up")
                    ) {
                        Icon(Icons.Filled.VolumeUp, null, Modifier.size(16.dp), tint = VirgoCyanGlow)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Vol +", color = VirgoTextPrimary)
                    }
                }
            }
        }

        // System Shortcuts
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("System & Gaming Shortcuts", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutChip("Wi-Fi", Icons.Filled.Wifi, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openWifiSettings())
                    }
                    ShortcutChip("Bluetooth", Icons.Filled.Bluetooth, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openBluetoothSettings())
                    }
                    ShortcutChip("Location", Icons.Filled.LocationOn, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openLocationSettings())
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShortcutChip("Display", Icons.Filled.Brightness6, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openDisplaySettings())
                    }
                    ShortcutChip("Alerts", Icons.Filled.NotificationsActive, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openNotificationSettings())
                    }
                    ShortcutChip("Game Turbo", Icons.Filled.SportsEsports, Modifier.weight(1f)) {
                        viewModel.runDeviceAction(viewModel.deviceController.openGameTools())
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Media Playback & Quick Actions", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.mediaPrevious()) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Prev", color = VirgoTextPrimary) }
                    Button(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.mediaPlayPause()) },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet),
                        modifier = Modifier.weight(1.2f)
                    ) { Text("Play / Pause") }
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.mediaNext()) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Next", color = VirgoTextPrimary) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.openStillCamera()) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Take Photo", color = VirgoCyanGlow) }
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.openCalendar()) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Calendar", color = VirgoLavender) }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.setDoNotDisturb(true)) },
                        modifier = Modifier.weight(1f).testTag("ctrl_dnd_on")
                    ) {
                        Icon(Icons.Filled.DoNotDisturbOn, null, Modifier.size(16.dp), tint = VirgoAmber)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DND ON", color = VirgoAmber, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.setDoNotDisturb(false)) },
                        modifier = Modifier.weight(1f).testTag("ctrl_dnd_off")
                    ) {
                        Text("DND OFF", color = VirgoEmerald, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.runDeviceAction(viewModel.deviceController.goHomeScreen()) },
                        modifier = Modifier.weight(1f).testTag("ctrl_go_home")
                    ) {
                        Icon(Icons.Filled.Home, null, Modifier.size(16.dp), tint = VirgoCyanGlow)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Home", color = VirgoTextPrimary, maxLines = 1)
                    }
                }
            }
        }

        // Searchable Installed App Launcher
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Apps, null, tint = VirgoCyanGlow)
                    Text("Installed Apps Launcher", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = appQuery,
                    onValueChange = { appQuery = it },
                    placeholder = { Text("Search apps (YouTube, Free Fire, WhatsApp...)", color = VirgoTextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VirgoCyan,
                        unfocusedBorderColor = VirgoGlassBorder,
                        focusedTextColor = VirgoTextPrimary,
                        unfocusedTextColor = VirgoTextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (filteredApps.isEmpty()) {
                    Text(
                        "No matching apps found on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VirgoTextSecondary
                    )
                } else {
                    filteredApps.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { app ->
                                Surface(
                                    onClick = {
                                        viewModel.runDeviceAction(
                                            viewModel.deviceController.launchPackage(app.packageName, app.label)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF101B3B),
                                    border = BorderStroke(1.dp, VirgoGlassBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VirgoTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String, sub: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = VirgoTextMuted)
        Text(value, style = MaterialTheme.typography.titleLarge, color = VirgoTextPrimary)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111D40),
        border = BorderStroke(1.dp, VirgoGlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = VirgoCyanGlow, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun RoutinesTab(viewModel: VirgoViewModel) {
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val shortcuts by viewModel.voiceShortcuts.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var showShortcutDialog by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<VoiceShortcutEntity?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.RecordVoiceOver, null, tint = VirgoCyanGlow, modifier = Modifier.size(20.dp))
                    Text("Custom Voice Shortcuts", style = MaterialTheme.typography.titleLarge, color = VirgoTextPrimary)
                }
                Button(
                    onClick = {
                        editingShortcut = null
                        showShortcutDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                    modifier = Modifier.testTag("add_voice_shortcut_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        if (shortcuts.isEmpty()) {
            item {
                VirgoGlassCard(borderColor = VirgoGlassBorder) {
                    Text(
                        "Map any custom phrase to an app or command — for example, \"gaming mode\" → \"open Free Fire\" or \"torch time\" → \"turn on flashlight\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = VirgoTextSecondary
                    )
                }
            }
        } else {
            items(shortcuts, key = { "sc_${it.id}" }) { sc ->
                VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("\"${sc.triggerPhrase}\"", style = MaterialTheme.typography.titleSmall, color = VirgoCyanGlow)
                            Text("Runs: ${sc.actionTarget}", style = MaterialTheme.typography.bodySmall, color = VirgoTextPrimary)
                            if (sc.description.isNotBlank()) {
                                Text(sc.description, style = MaterialTheme.typography.labelSmall, color = VirgoTextSecondary)
                            }
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    editingShortcut = sc
                                    showShortcutDialog = true
                                }
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit voice shortcut", tint = VirgoLavender)
                            }
                            IconButton(onClick = { viewModel.deleteVoiceShortcut(sc.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete voice shortcut", tint = VirgoRose)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Automation Routines", style = MaterialTheme.typography.titleLarge, color = VirgoTextPrimary)
                Button(
                    onClick = { showCreate = true },
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet),
                    modifier = Modifier.testTag("add_routine_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }
        items(routines, key = { it.id }) { routine ->
            VirgoGlassCard(borderColor = if (routine.isEnabled) VirgoGlassBorderViolet else VirgoGlassBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(routine.name, style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                        Text(routine.triggerLabel, style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    }
                    Switch(
                        checked = routine.isEnabled,
                        onCheckedChange = { viewModel.toggleRoutine(routine, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = VirgoCyanGlow, checkedTrackColor = VirgoViolet.copy(alpha = 0.5f))
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(routine.actionsSummary, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Permissions: ${routine.requiredPermissions}" + if (routine.requiresConfirmation) " • Asks confirmation" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (routine.requiresConfirmation) VirgoAmber else VirgoEmerald
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.triggerRoutine(routine) },
                        enabled = routine.isEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid)
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run Now")
                    }
                    IconButton(onClick = { viewModel.deleteRoutine(routine) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete routine", tint = VirgoRose)
                    }
                }
            }
        }
    }

    if (showShortcutDialog) {
        val current = editingShortcut
        var triggerPhrase by remember(current) { mutableStateOf(current?.triggerPhrase.orEmpty()) }
        var actionTarget by remember(current) { mutableStateOf(current?.actionTarget.orEmpty()) }
        var description by remember(current) { mutableStateOf(current?.description.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showShortcutDialog = false },
            containerColor = Color(0xFF0A1128),
            title = {
                Text(if (current == null) "New Voice Shortcut" else "Edit Voice Shortcut", color = VirgoTextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = triggerPhrase,
                        onValueChange = { triggerPhrase = it },
                        label = { Text("When I say...") },
                        placeholder = { Text("e.g., gaming mode", color = VirgoTextMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_trigger_input")
                    )
                    OutlinedTextField(
                        value = actionTarget,
                        onValueChange = { actionTarget = it },
                        label = { Text("Run command / app") },
                        placeholder = { Text("e.g., open Free Fire", color = VirgoTextMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_target_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (triggerPhrase.isNotBlank() && actionTarget.isNotBlank()) {
                            if (current == null) {
                                viewModel.addVoiceShortcut(triggerPhrase, actionTarget, description)
                            } else {
                                viewModel.updateVoiceShortcut(
                                    current.copy(
                                        triggerPhrase = triggerPhrase,
                                        actionTarget = actionTarget,
                                        description = description
                                    )
                                )
                            }
                            showShortcutDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_voice_shortcut_button")
                ) { Text("Save", color = VirgoCyanGlow) }
            },
            dismissButton = {
                TextButton(onClick = { showShortcutDialog = false }) { Text("Cancel", color = VirgoTextSecondary) }
            }
        )
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var trigger by remember { mutableStateOf("Manual") }
        var summary by remember { mutableStateOf("") }
        var selectedCode by remember { mutableStateOf("TIME,BATTERY,TORCH_OFF") }
        var requireConfirm by remember { mutableStateOf(false) }

        val presets = listOf(
            "TIME,BATTERY,TORCH_OFF" to "Status & Torch Off",
            "GAMETURBO,FREEFIRE" to "Game Turbo + Free Fire",
            "DISPLAY,TOOLS" to "Display + Study Tools",
            "TORCH_OFF,ALARM,LOCK" to "Night & Safe Lock"
        )

        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = Color(0xFF0A1128),
            title = { Text("Create Routine", color = VirgoTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true)
                    OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger (Manual / Voice)") }, singleLine = true)
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Description") })
                    Text("Action Preset:", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    presets.forEach { (code, label) ->
                        Surface(
                            onClick = {
                                selectedCode = code
                                if (summary.isBlank()) summary = label
                                if (code.contains("LOCK")) requireConfirm = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedCode == code) VirgoViolet.copy(alpha = 0.3f) else Color(0xFF101C3D),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall, color = VirgoTextPrimary, modifier = Modifier.padding(10.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Require confirmation", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                        Switch(checked = requireConfirm, onCheckedChange = { requireConfirm = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addRoutine(
                                name = name,
                                trigger = trigger,
                                summary = summary.ifBlank { selectedCode },
                                codes = selectedCode,
                                perms = if (selectedCode.contains("LOCK")) "Device Admin" else "None",
                                confirm = requireConfirm
                            )
                            showCreate = false
                        }
                    }
                ) { Text("Save", color = VirgoCyanGlow) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel", color = VirgoTextSecondary) }
            }
        )
    }
}

@Composable
private fun SmartMessagesTab(viewModel: VirgoViewModel) {
    val context = LocalContext.current
    val notifs by viewModel.notifications.collectAsStateWithLifecycle()
    val suggestion by viewModel.replySuggestion.collectAsStateWithLifecycle()
    val loading by viewModel.replyLoading.collectAsStateWithLifecycle()
    val error by viewModel.replyError.collectAsStateWithLifecycle()
    val isEnabled = viewModel.deviceController.isNotificationListenerEnabled()

    var selectedNotif by remember { mutableStateOf<CapturedNotification?>(null) }
    var draftReply by remember { mutableStateOf("") }
    var showConfirmSend by remember { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            VirgoGlassCard(borderColor = if (isEnabled) VirgoEmerald.copy(alpha = 0.5f) else VirgoAmber.copy(alpha = 0.5f)) {
                Text("Smart Notification Assistant", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                Text(
                    text = if (isEnabled) {
                        "Notification Access is active. Messages stay on-device and replies are NEVER sent without your confirmation."
                    } else {
                        "Grant Notification Access so VIRGO AI can read supported messages, translate them, and draft polite replies."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.deviceController.openNotificationListenerSettings() },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid)
                    ) {
                        Text(if (isEnabled) "Manage Access" else "Enable Access")
                    }
                    if (notifs.isNotEmpty()) {
                        OutlinedButton(onClick = { VirgoNotificationListenerService.clearCachedNotifications() }) {
                            Text("Clear List", color = VirgoTextSecondary)
                        }
                    }
                }
            }
        }

        if (notifs.isEmpty()) {
            item {
                VirgoGlassCard(borderColor = VirgoGlassBorder) {
                    Text(
                        "No captured notifications yet. Incoming WhatsApp, SMS, and app alerts will appear here when Notification Access is enabled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VirgoTextSecondary
                    )
                }
            }
        } else {
            items(notifs, key = { it.key }) { notif ->
                VirgoGlassCard(borderColor = if (selectedNotif?.key == notif.key) VirgoCyan else VirgoGlassBorder) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(notif.appName, style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                        Text(
                            if (notif.canDirectReply) "DIRECT REPLY" else "VIEW/COPY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (notif.canDirectReply) VirgoEmerald else VirgoTextMuted
                        )
                    }
                    Text(notif.sender, style = MaterialTheme.typography.titleSmall, color = VirgoTextPrimary)
                    Text(notif.text, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                selectedNotif = notif
                                draftReply = ""
                                viewModel.generateNotificationReplies(notif)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Reply & Translate")
                        }
                    }
                }
            }
        }

        selectedNotif?.let { notif ->
            item {
                VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                    Text("Drafting reply for ${notif.sender}", style = MaterialTheme.typography.titleSmall, color = VirgoLavender)
                    if (loading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = VirgoCyanGlow, strokeWidth = 2.dp)
                            Text("Generating polite replies with Gemini...", style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                        }
                    }
                    if (!error.isNullOrBlank()) {
                        Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                    }
                    suggestion?.let { s ->
                        Spacer(modifier = Modifier.height(6.dp))
                        if (s.translation.isNotBlank()) {
                            Text("Translation: ${s.translation}", style = MaterialTheme.typography.bodySmall, color = VirgoCyanGlow)
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        listOf("Polite" to s.politeReply, "Friendly" to s.friendlyReply, "Short" to s.shortReply).forEach { (tag, text) ->
                            Surface(
                                onClick = { draftReply = text },
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF101C3D),
                                border = BorderStroke(1.dp, VirgoGlassBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(tag, style = MaterialTheme.typography.labelSmall, color = VirgoLavender)
                                    Text(text, style = MaterialTheme.typography.bodySmall, color = VirgoTextPrimary)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draftReply,
                        onValueChange = { draftReply = it },
                        label = { Text("Review & Edit Reply") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("VIRGO Reply", draftReply))
                            viewModel.showMessage("Reply copied to clipboard.")
                        }) {
                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy")
                        }
                        if (notif.canDirectReply) {
                            Button(
                                onClick = { if (draftReply.isNotBlank()) showConfirmSend = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Send Reply")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmSend && selectedNotif != null) {
        val target = selectedNotif!!
        AlertDialog(
            onDismissRequest = { showConfirmSend = false },
            containerColor = Color(0xFF0A1128),
            title = { Text("Confirm Sending Reply", color = VirgoTextPrimary) },
            text = { Text("Send to ${target.sender} via ${target.appName}?\n\n\"$draftReply\"", color = VirgoTextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.sendConfirmedReply(target, draftReply)
                    showConfirmSend = false
                }) { Text("Confirm & Send", color = VirgoEmerald) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmSend = false }) { Text("Cancel", color = VirgoTextSecondary) }
            }
        )
    }
}

@Composable
private fun CreatorAssistantTab(viewModel: VirgoViewModel) {
    val context = LocalContext.current
    val socialPkg by viewModel.socialPackage.collectAsStateWithLifecycle()
    val loading by viewModel.socialLoading.collectAsStateWithLifecycle()
    val error by viewModel.socialError.collectAsStateWithLifecycle()

    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoMeta by remember { mutableStateOf("No video selected") }
    var topic by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("YouTube Shorts") }
    var language by remember { mutableStateOf("English") }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            videoMeta = readVideoMetadata(context, uri)
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Text("Social Media Video Prep", style = MaterialTheme.typography.titleMedium, color = VirgoLavender)
                Text(
                    "Uses Android's zero-permission Photo Picker. VIRGO prepares captions & hashtags — you always review and publish inside the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A2B5C), contentColor = VirgoCyanGlow),
                    modifier = Modifier.fillMaxWidth().testTag("pick_video_button")
                ) {
                    Icon(Icons.Filled.VideoLibrary, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedVideoUri == null) "Select Video from Gallery" else "Change Selected Video")
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(videoMeta, style = MaterialTheme.typography.labelSmall, color = VirgoEmerald)
            }
        }

        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Text("Metadata Settings", style = MaterialTheme.typography.titleSmall, color = VirgoCyanGlow)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("YouTube Shorts", "YouTube", "Instagram Reels", "TikTok")) { p ->
                        val active = platform == p
                        Surface(
                            onClick = { platform = p },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VirgoCyan.copy(alpha = 0.22f) else Color(0xFF0E1734),
                            border = BorderStroke(1.dp, if (active) VirgoCyan else VirgoGlassBorder)
                        ) {
                            Text(p, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("English", "Hindi", "Nepali")) { l ->
                        val active = language == l
                        Surface(
                            onClick = { language = l },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VirgoViolet.copy(alpha = 0.28f) else Color(0xFF0E1734),
                            border = BorderStroke(1.dp, if (active) VirgoLavender else VirgoGlassBorder)
                        ) {
                            Text(l, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("What is your video about?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        viewModel.generateSocialMetadata(
                            topic = topic.ifBlank { "Short creative video" },
                            platform = platform,
                            language = language,
                            videoInfo = videoMeta
                        )
                    },
                    enabled = !loading,
                    colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                    modifier = Modifier.fillMaxWidth().testTag("generate_social_button")
                ) {
                    if (loading) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = VirgoVoid, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Generate Caption, Tags & Description")
                    }
                }
                if (!error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = VirgoRose)
                }
            }
        }

        socialPkg?.let { pkg ->
            val combined = buildString {
                appendLine(pkg.caption)
                appendLine()
                appendLine(pkg.description)
                appendLine()
                append(pkg.hashtags.joinToString(" "))
            }
            item {
                VirgoGlassCard(borderColor = VirgoEmerald.copy(alpha = 0.5f)) {
                    Text("Ready for Review", style = MaterialTheme.typography.titleMedium, color = VirgoEmerald)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Caption", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    Text(pkg.caption, style = MaterialTheme.typography.bodyMedium, color = VirgoTextPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Description", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    Text(pkg.description, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(pkg.hashtags.joinToString(" "), style = MaterialTheme.typography.bodySmall, color = VirgoLavender)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Tip: ${pkg.bestTimeTip}", style = MaterialTheme.typography.bodySmall, color = VirgoAmber)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("VIRGO Social Prep", combined))
                            viewModel.showMessage("Caption & hashtags copied.")
                        }) {
                            Icon(Icons.Filled.ContentCopy, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val targetPkg = when {
                                    "YouTube" in platform -> "com.google.android.youtube"
                                    "Instagram" in platform -> "com.instagram.android"
                                    else -> null
                                }
                                viewModel.shareSocialUpload(combined, selectedVideoUri, targetPkg)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet)
                        ) {
                            Icon(Icons.Filled.Share, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open Share Sheet")
                        }
                    }
                }
            }
        }
    }
}

private fun readVideoMetadata(context: Context, uri: Uri): String {
    val name = runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                val n = if (idx >= 0) c.getString(idx) else "Selected video"
                val sz = if (sizeIdx >= 0) c.getLong(sizeIdx) / (1024f * 1024f) else 0f
                "$n (${String.format(Locale.US, "%.1f", sz)} MB)"
            } else "Selected video"
        }
    }.getOrNull() ?: "Selected video"

    val durationSec = runCatching {
        val mmr = MediaMetadataRetriever()
        mmr.setDataSource(context, uri)
        val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        mmr.release()
        ms / 1000L
    }.getOrDefault(0L)

    return if (durationSec > 0) "$name • ${durationSec}s" else name
}
