package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.services.VirgoVoiceService
import com.example.services.configureAppCheck
import com.example.ui.components.VirgoBackdrop
import com.example.ui.components.VirgoStartupSplash
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.VirgoCyan
import com.example.ui.theme.VirgoCyanGlow
import com.example.ui.theme.VirgoEmerald
import com.example.ui.theme.VirgoRose
import com.example.ui.theme.VirgoTextPrimary
import com.example.ui.theme.VirgoTextSecondary
import com.example.ui.theme.VirgoTheme
import com.example.ui.theme.VirgoViolet
import com.example.viewmodel.VirgoViewModel
import kotlinx.coroutines.delay

private data class NavDest(
    val key: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val Destinations = listOf(
    NavDest("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavDest("chat", "Chat", Icons.Filled.Chat, Icons.Outlined.Chat),
    NavDest("control", "Control", Icons.Filled.Tune, Icons.Outlined.Tune),
    NavDest("tools", "Tools", Icons.Filled.Build, Icons.Outlined.Build),
    NavDest("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

class MainActivity : ComponentActivity() {

    private val pendingWakeTrigger = mutableStateOf<Pair<Long, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before Compose UI or any Firebase call
        configureAppCheck(this, intent)

        captureWakeExtra(intent)

        enableEdgeToEdge()

        setContent {
            val vm: VirgoViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            VirgoTheme(visuals = settings.toActiveVisuals()) {
                VirgoAppRoot(
                    viewModel = vm,
                    wakeTrigger = pendingWakeTrigger.value,
                    onWakeTriggerConsumed = { pendingWakeTrigger.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureWakeExtra(intent)
    }

    private fun captureWakeExtra(intent: Intent?) {
        val wake = intent?.getStringExtra(VirgoVoiceService.EXTRA_WAKE_COMMAND)
        if (!wake.isNullOrBlank()) {
            pendingWakeTrigger.value = System.currentTimeMillis() to wake
            intent.removeExtra(VirgoVoiceService.EXTRA_WAKE_COMMAND)
        }
    }
}

@Composable
private fun VirgoAppRoot(
    viewModel: VirgoViewModel = viewModel(),
    wakeTrigger: Pair<Long, String>? = null,
    onWakeTriggerConsumed: () -> Unit = {}
) {
    var currentTab by remember { mutableStateOf("home") }
    var controlSection by remember { mutableIntStateOf(0) }
    var toolsSection by remember { mutableIntStateOf(0) }
    var showSplash by remember { mutableStateOf(true) }
    var pendingDictationCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    var pendingStartVoiceChat by remember { mutableStateOf(false) }

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingLockConfirm by viewModel.pendingLockConfirm.collectAsStateWithLifecycle()
    val pendingRoutineConfirm by viewModel.pendingRoutineConfirm.collectAsStateWithLifecycle()
    val navRequest by viewModel.navigateRequest.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        delay(1050L)
        showSplash = false
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        viewModel.clearBanner()
    }

    LaunchedEffect(navRequest) {
        val req = navRequest ?: return@LaunchedEffect
        currentTab = req.first
        if (req.first == "control") req.second?.let { controlSection = it }
        if (req.first == "tools") req.second?.let { toolsSection = it }
        viewModel.clearNavigateRequest()
    }

    BackHandler(enabled = currentTab != "home") {
        currentTab = "home"
    }

    // Runtime permission launchers
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val cb = pendingDictationCallback
            when {
                cb != null -> {
                    pendingDictationCallback = null
                    viewModel.voiceRecognizer.startListening(viewModel.settings.value.language, onResult = cb)
                }
                pendingStartVoiceChat -> {
                    pendingStartVoiceChat = false
                    viewModel.startVoiceChat()
                }
                else -> {
                    viewModel.startVoiceCommand()
                }
            }
        } else {
            pendingDictationCallback = null
            pendingStartVoiceChat = false
            viewModel.showMessage("Microphone permission denied. You can still type commands anytime.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.showMessage(
            if (granted) "Camera permission granted."
            else "Camera permission denied. Some hardware controls may be limited."
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.showMessage(
            if (granted) "Notification permission granted."
            else "Notification permission denied. Reminders won't pop up."
        )
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshTelemetry()
        val active = viewModel.deviceController.isDeviceAdminActive()
        viewModel.showMessage(
            if (active) "Screen Lock permission authorized!"
            else "Device Admin wasn't enabled. Screen lock remains disabled."
        )
    }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (viewModel.deviceController.canDrawOverlays()) {
            viewModel.startOverlay()
        } else {
            viewModel.showMessage("Display Over Other Apps permission wasn't granted.")
        }
    }

    fun requestMicAndListen() {
        if (viewModel.deviceController.hasPermission(Manifest.permission.RECORD_AUDIO)) {
            viewModel.startVoiceCommand()
        } else {
            pendingDictationCallback = null
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(wakeTrigger) {
        if (wakeTrigger != null) {
            currentTab = "home"
            requestMicAndListen()
            onWakeTriggerConsumed()
        }
    }

    fun requestMicAndToggleVoiceChat() {
        if (viewModel.voiceChatActive.value) {
            viewModel.stopVoiceChat()
        } else if (viewModel.deviceController.hasPermission(Manifest.permission.RECORD_AUDIO)) {
            viewModel.startVoiceChat()
        } else {
            pendingDictationCallback = null
            pendingStartVoiceChat = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestMicAndDictate(onResult: (String) -> Unit) {
        if (viewModel.deviceController.hasPermission(Manifest.permission.RECORD_AUDIO)) {
            viewModel.voiceRecognizer.startListening(viewModel.settings.value.language, onResult = onResult)
        } else {
            pendingDictationCallback = onResult
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestCamera() {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.showMessage("Notifications are enabled on this Android version.")
        }
    }

    fun requestDeviceAdmin() {
        deviceAdminLauncher.launch(viewModel.deviceController.buildDeviceAdminIntent())
    }

    fun requestOverlayPermission() {
        if (viewModel.deviceController.canDrawOverlays()) {
            viewModel.startOverlay()
        } else {
            overlayPermissionLauncher.launch(viewModel.deviceController.buildOverlayPermissionIntent())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VirgoBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = Color(0xEE101C3F),
                            contentColor = VirgoTextPrimary,
                            actionColor = VirgoCyanGlow
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = Color(0xEA060B1A),
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentTab == dest.key
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.key },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VirgoCyanGlow,
                                        selectedTextColor = VirgoCyanGlow,
                                        indicatorColor = VirgoViolet.copy(alpha = 0.30f),
                                        unselectedIconColor = VirgoTextSecondary,
                                        unselectedTextColor = VirgoTextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.key}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = Color(0xEA060B1A),
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Destinations.forEach { dest ->
                                val selected = currentTab == dest.key
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.key },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = VirgoCyanGlow,
                                        selectedTextColor = VirgoCyanGlow,
                                        indicatorColor = VirgoViolet.copy(alpha = 0.30f),
                                        unselectedIconColor = VirgoTextSecondary,
                                        unselectedTextColor = VirgoTextSecondary
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = currentTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "screen_switch"
                        ) { tab ->
                            when (tab) {
                                "home" -> DashboardScreen(
                                    viewModel = viewModel,
                                    onRequestMicAndListen = ::requestMicAndListen,
                                    onToggleVoiceChat = ::requestMicAndToggleVoiceChat,
                                    onOpenChat = { currentTab = "chat" },
                                    onOpenSettings = { currentTab = "settings" },
                                    onOpenNotifications = {
                                        controlSection = 2
                                        currentTab = "control"
                                    },
                                    onOpenTools = { currentTab = "tools" },
                                    onRequestOverlayPermission = ::requestOverlayPermission
                                )
                                "chat" -> ChatScreen(
                                    viewModel = viewModel,
                                    onRequestMicAndListen = ::requestMicAndListen,
                                    onToggleVoiceChat = ::requestMicAndToggleVoiceChat
                                )
                                "control" -> ControlScreen(
                                    viewModel = viewModel,
                                    initialSection = controlSection,
                                    onRequestDeviceAdmin = ::requestDeviceAdmin
                                )
                                "tools" -> ToolsScreen(
                                    viewModel = viewModel,
                                    initialSection = toolsSection,
                                    onRequestMicAndDictate = ::requestMicAndDictate
                                )
                                else -> SettingsScreen(
                                    viewModel = viewModel,
                                    onRequestMicPermission = {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onRequestCameraPermission = ::requestCamera,
                                    onRequestNotifPermission = ::requestNotifications,
                                    onRequestDeviceAdmin = ::requestDeviceAdmin,
                                    onRequestOverlayPermission = ::requestOverlayPermission
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sensitive Action Confirmation: Lock Screen
        if (pendingLockConfirm) {
            val adminReady = viewModel.deviceController.isDeviceAdminActive()
            AlertDialog(
                onDismissRequest = { viewModel.dismissLockConfirmation() },
                containerColor = Color(0xFF0A1128),
                title = { Text("Confirm Screen Lock", color = VirgoTextPrimary) },
                text = {
                    Text(
                        if (adminReady) {
                            "Lock your device screen now? You can unlock it normally with your fingerprint, face, or PIN."
                        } else {
                            "To lock your screen safely, Android requires you to explicitly enable VIRGO AI Screen Lock in Device Admin settings."
                        },
                        color = VirgoTextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (adminReady) {
                            viewModel.confirmLockScreen()
                        } else {
                            viewModel.dismissLockConfirmation()
                            requestDeviceAdmin()
                        }
                    }) {
                        Text(
                            if (adminReady) "Lock Screen" else "Enable Screen Lock",
                            color = if (adminReady) VirgoRose else VirgoCyanGlow
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissLockConfirmation() }) {
                        Text("Cancel", color = VirgoTextSecondary)
                    }
                }
            )
        }

        // Sensitive Action Confirmation: Routine Execution
        pendingRoutineConfirm?.let { routine ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissRoutineConfirm() },
                containerColor = Color(0xFF0A1128),
                title = { Text("Run \"${routine.name}\"?", color = VirgoTextPrimary) },
                text = {
                    Text(
                        "This routine includes sensitive actions:\n${routine.actionsSummary}\n\nPermissions: ${routine.requiredPermissions}",
                        color = VirgoTextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmAndRunRoutine() }) {
                        Text("Confirm & Run", color = VirgoEmerald)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissRoutineConfirm() }) {
                        Text("Cancel", color = VirgoTextSecondary)
                    }
                }
            )
        }

        // Startup Splash Animation
        VirgoStartupSplash(visible = showSplash)
    }
}
