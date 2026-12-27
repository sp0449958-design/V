package com.example.services

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val freeStorageGb: Float,
    val totalStorageGb: Float,
    val freeRamGb: Float,
    val totalRamGb: Float,
    val deviceModel: String,
    val androidVersion: String,
    val isXiaomiDevice: Boolean,
    val hasFlashlight: Boolean,
    val mediaVolume: Int,
    val mediaVolumeMax: Int,
    val alarmVolume: Int,
    val alarmVolumeMax: Int,
    val ringVolume: Int,
    val ringVolumeMax: Int
)

data class InstalledAppItem(
    val label: String,
    val packageName: String
)

data class ActionResult(
    val success: Boolean,
    val message: String,
    val needsDeviceAdmin: Boolean = false
)

class VirgoDeviceController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val adminComponent = ComponentName(context, VirgoDeviceAdminReceiver::class.java)

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isTorchOn.value = enabled
            }
        }
    }

    init {
        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, null)
        }
    }

    fun release() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }

    fun hasFlashlight(): Boolean = torchCameraId != null

    fun setFlashlight(enabled: Boolean): ActionResult {
        val camId = torchCameraId ?: return ActionResult(
            success = false,
            message = "This device doesn't report an available flashlight."
        )
        return runCatching {
            cameraManager?.setTorchMode(camId, enabled)
            _isTorchOn.value = enabled
            ActionResult(
                success = true,
                message = if (enabled) "Flashlight turned ON." else "Flashlight turned OFF."
            )
        }.getOrElse { e ->
            ActionResult(
                success = false,
                message = "Could not toggle flashlight: ${e.localizedMessage ?: "Camera in use or unavailable."}"
            )
        }
    }

    fun openCamera(frontFacing: Boolean): ActionResult {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val facing = if (frontFacing) 1 else 0
            putExtra("android.intent.extras.CAMERA_FACING", facing)
            putExtra("android.intent.extras.LENS_FACING_FRONT", if (frontFacing) 1 else 0)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", frontFacing)
            putExtra("camerafacing", if (frontFacing) "front" else "back")
            putExtra("previous_mode", if (frontFacing) "front" else "back")
        }
        return startSafe(intent) {
            if (frontFacing) "Opening front selfie camera." else "Opening rear camera."
        }
    }

    fun openStillCamera(): ActionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Opening camera to take a picture." }
    }

    fun openCalendar(): ActionResult {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Opening Calendar." }
    }

    private fun dispatchMediaKey(keyCode: Int, label: String): ActionResult {
        val am = audioManager ?: return ActionResult(false, "Audio service unavailable.")
        return runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            ActionResult(true, label)
        }.getOrElse {
            ActionResult(false, "Media control unavailable right now.")
        }
    }

    fun mediaPlayPause() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Toggled media play/pause.")
    fun mediaNext() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Skipped to next track.")
    fun mediaPrevious() = dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Returned to previous track.")

    fun isDeviceAdminActive(): Boolean =
        dpm?.isAdminActive(adminComponent) == true

    fun lockScreen(): ActionResult {
        return if (isDeviceAdminActive()) {
            runCatching {
                dpm?.lockNow()
                ActionResult(true, "Screen locked safely.")
            }.getOrElse {
                ActionResult(false, "Unable to lock screen: ${it.localizedMessage}")
            }
        } else {
            ActionResult(
                success = false,
                message = "Please authorize VIRGO AI Screen Lock in Device Admin settings first.",
                needsDeviceAdmin = true
            )
        }
    }

    fun buildDeviceAdminIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "VIRGO AI only uses this permission to lock your screen when you ask or tap Lock Screen."
            )
        }

    fun setStreamVolume(streamType: Int, value: Int): ActionResult {
        val am = audioManager ?: return ActionResult(false, "Audio service unavailable.")
        val max = am.getStreamMaxVolume(streamType)
        val clamped = value.coerceIn(0, max)
        return runCatching {
            am.setStreamVolume(streamType, clamped, 0)
            ActionResult(true, "Volume updated to $clamped/$max.")
        }.getOrElse {
            ActionResult(false, "Cannot adjust this volume (check Do Not Disturb).")
        }
    }

    fun openAlarm(hour: Int = 7, minute: Int = 0, label: String = "VIRGO AI Alarm"): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startSafe(intent) {
            "Opening Clock app to set alarm for %02d:%02d.".format(hour, minute)
        }
    }

    fun adjustVolume(direction: Int): ActionResult {
        val am = audioManager ?: return ActionResult(false, "Audio service unavailable.")
        val flag = if (direction > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        return runCatching {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, AudioManager.FLAG_SHOW_UI)
            ActionResult(true, if (direction > 0) "Volume increased." else "Volume decreased.")
        }.getOrElse {
            ActionResult(false, "Could not adjust volume right now.")
        }
    }

    fun setDoNotDisturb(enabled: Boolean): ActionResult {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return ActionResult(false, "Notification service unavailable.")
        if (!nm.isNotificationPolicyAccessGranted) {
            openSystemAction(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, "Do Not Disturb Access")
            return ActionResult(
                false,
                "Please grant Do Not Disturb access in Settings so VIRGO can toggle DND."
            )
        }
        val filter = if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY
        else NotificationManager.INTERRUPTION_FILTER_ALL
        return runCatching {
            nm.setInterruptionFilter(filter)
            ActionResult(true, if (enabled) "Do Not Disturb turned ON." else "Do Not Disturb turned OFF.")
        }.getOrElse {
            ActionResult(false, "Unable to change Do Not Disturb mode.")
        }
    }

    fun isDndAccessGranted(): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.isNotificationPolicyAccessGranted == true
    }

    fun openDndAccessSettings(): ActionResult =
        openSystemAction(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, "Do Not Disturb Access")

    fun goHomeScreen(): ActionResult {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Going to your home screen." }
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun buildOverlayPermissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))

    fun launchNamedApp(alias: String): ActionResult {
        val raw = alias.lowercase().trim()
        val nicknameExpanded = when (raw) {
            "yt" -> "youtube"
            "wa" -> "whatsapp"
            "insta", "ig" -> "instagram"
            "ff" -> "free fire"
            "calc" -> "calculator"
            else -> raw
        }

        if ("settings" == nicknameExpanded || "setting" == nicknameExpanded) {
            return openSystemAction(Settings.ACTION_SETTINGS, "Android Settings")
        }
        if ("game turbo" in nicknameExpanded || "game booster" in nicknameExpanded || "gaming" in nicknameExpanded) {
            return openGameTools()
        }
        if ("camera" == nicknameExpanded) {
            return openCamera(frontFacing = false)
        }

        val installed = getInstalledApps()
        val exact = installed.firstOrNull { it.label.lowercase() == nicknameExpanded }
        if (exact != null) return launchPackage(exact.packageName, exact.label)

        val knownPkgMatches = when {
            "youtube" in nicknameExpanded -> listOf("com.google.android.youtube")
            "whatsapp" in nicknameExpanded -> listOf("com.whatsapp", "com.whatsapp.w4b")
            "instagram" in nicknameExpanded -> listOf("com.instagram.android")
            "free fire" in nicknameExpanded || "freefire" in nicknameExpanded ->
                listOf("com.dts.freefiremax", "com.dts.freefireth")
            "gallery" in nicknameExpanded || "photo" in nicknameExpanded -> listOf(
                "com.miui.gallery", "com.google.android.apps.photos", "com.android.gallery3d"
            )
            "browser" in nicknameExpanded || "chrome" in nicknameExpanded ->
                listOf("com.android.chrome", "com.mi.globalbrowser")
            else -> emptyList()
        }
        val installedKnown = knownPkgMatches.mapNotNull { pkg ->
            installed.firstOrNull { it.packageName == pkg }
        }
        if (installedKnown.size == 1) {
            return launchPackage(installedKnown.first().packageName, installedKnown.first().label)
        }
        if (installedKnown.size > 1) {
            val names = installedKnown.joinToString(", ") { it.label }
            return ActionResult(false, "I found multiple matching apps: $names. Which one should I open?")
        }
        for (pkg in knownPkgMatches) {
            val res = launchPackage(pkg, alias)
            if (res.success) return res
        }

        // Dynamic fuzzy search across all installed apps
        val fuzzy = installed.filter {
            val lbl = it.label.lowercase()
            lbl.contains(nicknameExpanded) || nicknameExpanded.contains(lbl)
        }
        return when {
            fuzzy.size == 1 -> launchPackage(fuzzy.first().packageName, fuzzy.first().label)
            fuzzy.size > 1 -> {
                val names = fuzzy.take(4).joinToString(", ") { it.label }
                ActionResult(false, "Multiple apps match \"$alias\": $names. Please say the exact name.")
            }
            else -> ActionResult(false, "I couldn't find \"$alias\" installed on this phone.")
        }
    }

    fun launchPackage(packageName: String, displayName: String = packageName): ActionResult {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionResult(false, "$displayName is not installed on this device.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return startSafe(intent) { "Opening $displayName." }
    }

    fun openGameTools(): ActionResult {
        val miuiGameTurbo = Intent("com.miui.gamebooster.action.ACCESS_MAINACTIVITY").apply {
            setPackage("com.miui.securitycenter")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (miuiGameTurbo.resolveActivity(context.packageManager) != null) {
            return startSafe(miuiGameTurbo) { "Opening Xiaomi Game Turbo." }
        }
        val miuiSecurity = context.packageManager.getLaunchIntentForPackage("com.miui.securitycenter")
        if (miuiSecurity != null) {
            miuiSecurity.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return startSafe(miuiSecurity) { "Opening Security & Gaming Tools." }
        }
        return ActionResult(
            success = false,
            message = "Game Turbo isn't available on this device. Opening Apps & Settings instead — Free Fire can still be launched directly."
        )
    }

    fun openWifiSettings() = openSystemAction(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
    fun openBluetoothSettings() = openSystemAction(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
    fun openLocationSettings() = openSystemAction(Settings.ACTION_LOCATION_SOURCE_SETTINGS, "Location Settings")
    fun openDisplaySettings() = openSystemAction(Settings.ACTION_DISPLAY_SETTINGS, "Display & Timeout Settings")
    fun openSoundSettings() = openSystemAction(Settings.ACTION_SOUND_SETTINGS, "Volume & Sound Settings")
    fun openNotificationSettings(): ActionResult {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Opening Notification Settings." }
    }

    fun openNotificationListenerSettings() =
        openSystemAction(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, "Notification Access")

    fun openBatteryOptimizationSettings(): ActionResult {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Opening Battery Optimization Settings." }
    }

    fun isIgnoringBatteryOptimizations(): Boolean =
        powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            ?: return false
        return flat.contains(context.packageName)
    }

    fun openUrl(url: String): ActionResult {
        if (!url.startsWith("https://")) {
            return ActionResult(false, "Only verified HTTPS links can be opened.")
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSafe(intent) { "Opening secure download link." }
    }

    fun shareTextAndOptionalVideo(text: String, videoUri: Uri?, targetPackage: String? = null): ActionResult {
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (videoUri != null) {
                type = "video/*"
                putExtra(Intent.EXTRA_STREAM, videoUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, text)
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val res = startSafe(Intent.createChooser(intent, "Share with VIRGO AI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }) { "Opening share sheet for your review before posting." }
        return if (!res.success && targetPackage != null) {
            shareTextAndOptionalVideo(text, videoUri, null)
        } else res
    }

    private fun openSystemAction(action: String, label: String): ActionResult {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        return startSafe(intent) { "Opening $label." }
    }

    private fun startSafe(intent: Intent, onOk: () -> String): ActionResult =
        runCatching {
            context.startActivity(intent)
            ActionResult(true, onOk())
        }.getOrElse {
            ActionResult(false, "No app on this device can handle that action.")
        }

    fun getInstalledApps(): List<InstalledAppItem> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }
        return resolves
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm).toString()
                InstalledAppItem(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun getTelemetry(): DeviceTelemetry {
        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
        val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val freeGb = stat?.let { (it.availableBytes / (1024f * 1024f * 1024f)) } ?: 0f
        val totalGb = stat?.let { (it.totalBytes / (1024f * 1024f * 1024f)) } ?: 0f

        val actMgr = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr?.getMemoryInfo(memInfo)
        val freeRamGb = memInfo.availMem / (1024f * 1024f * 1024f)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)

        val am = audioManager
        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = charging,
            batteryTempC = tempTenths / 10f,
            freeStorageGb = freeGb,
            totalStorageGb = totalGb,
            freeRamGb = freeRamGb,
            totalRamGb = totalRamGb,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isXiaomiDevice = Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
                Build.BRAND.equals("Redmi", ignoreCase = true) ||
                Build.MODEL.contains("21091116", ignoreCase = true),
            hasFlashlight = hasFlashlight(),
            mediaVolume = am?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0,
            mediaVolumeMax = am?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15,
            alarmVolume = am?.getStreamVolume(AudioManager.STREAM_ALARM) ?: 0,
            alarmVolumeMax = am?.getStreamMaxVolume(AudioManager.STREAM_ALARM) ?: 7,
            ringVolume = am?.getStreamVolume(AudioManager.STREAM_RING) ?: 0,
            ringVolumeMax = am?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 7
        )
    }
}
