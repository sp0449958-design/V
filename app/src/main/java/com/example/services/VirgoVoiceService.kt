package com.example.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Battery-conscious, user-consented foreground microphone service for "Hey Virgo" wake detection.
 *
 * Uses Android's SpeechRecognizer in a throttled loop ONLY while active and permitted,
 * displaying the persistent OS notification and Pause / Resume / Stop actions transparently.
 */
class VirgoVoiceService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var loopJob: Job? = null
    private var recognizer: VirgoVoiceRecognizer? = null
    private var paused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        recognizer = VirgoVoiceRecognizer(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopLoop()
                _serviceState.value = WakeServiceState.STOPPED
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                paused = true
                stopLoop()
                _serviceState.value = WakeServiceState.PAUSED
                updateNotification("VIRGO AI Paused", "Tap Resume to listen for \"Hey Virgo\" again.")
                return START_STICKY
            }
            ACTION_RESUME -> {
                paused = false
            }
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            _serviceState.value = WakeServiceState.NO_PERMISSION
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        val notification = buildNotification(
            "Listening for \"Hey Virgo\"",
            "Hands-free active • Tap Pause or Stop anytime."
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        _serviceState.value = WakeServiceState.LISTENING
        startWakeLoop()
        return START_STICKY
    }

    private fun startWakeLoop() {
        loopJob?.cancel()
        loopJob = scope.launch {
            while (!paused) {
                val sr = recognizer ?: break
                if (!sr.isListening.value) {
                    sr.startListening("Auto") { heard ->
                        val lower = heard.lowercase()
                        _lastWakePhrase.value = heard
                        if ("hey virgo" in lower || "hello virgo" in lower || "ok virgo" in lower) {
                            onWakeTriggered(heard)
                        }
                    }
                }
                delay(2_800L)
            }
        }
    }

    private fun onWakeTriggered(heard: String) {
        if (Settings.canDrawOverlays(this)) {
            val intent = Intent(this, VirgoOverlayService::class.java).apply {
                action = VirgoOverlayService.ACTION_ACTIVATE_VOICE
            }
            ContextCompat.startForegroundService(this, intent)
        } else {
            val open = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_WAKE_COMMAND, heard)
            }
            runCatching { startActivity(open) }
        }
    }

    private fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
        runCatching { recognizer?.stopListening() }
    }

    private fun updateNotification(title: String, body: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(title, body))
    }

    private fun buildNotification(title: String, body: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                0,
                if (paused) "Resume" else "Pause",
                PendingIntent.getService(
                    this, 2,
                    Intent(this, VirgoVoiceService::class.java).apply {
                        action = if (paused) ACTION_RESUME else ACTION_PAUSE
                    },
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .addAction(
                0,
                "Stop",
                PendingIntent.getService(
                    this, 1,
                    Intent(this, VirgoVoiceService::class.java).apply { action = ACTION_STOP },
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.voice_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.voice_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        stopLoop()
        scope.cancel()
        _serviceState.value = WakeServiceState.STOPPED
        super.onDestroy()
    }

    enum class WakeServiceState { STOPPED, LISTENING, PAUSED, NO_PERMISSION }

    companion object {
        const val CHANNEL_ID = "virgo_voice_channel"
        const val NOTIFICATION_ID = 7001
        const val ACTION_STOP = "com.example.ACTION_STOP_VIRGO_VOICE"
        const val ACTION_PAUSE = "com.example.ACTION_PAUSE_VIRGO_VOICE"
        const val ACTION_RESUME = "com.example.ACTION_RESUME_VIRGO_VOICE"
        const val EXTRA_WAKE_COMMAND = "extra_wake_command"

        private val _serviceState = MutableStateFlow(WakeServiceState.STOPPED)
        val serviceState: StateFlow<WakeServiceState> = _serviceState.asStateFlow()

        private val _lastWakePhrase = MutableStateFlow("")
        val lastWakePhrase: StateFlow<String> = _lastWakePhrase.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, VirgoVoiceService::class.java).apply { action = ACTION_RESUME }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, VirgoVoiceService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, VirgoVoiceService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
