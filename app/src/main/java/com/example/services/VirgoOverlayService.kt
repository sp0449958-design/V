package com.example.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.CommandOutcome
import com.example.data.CommandProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Real Android WindowManager floating overlay ("Display Over Other Apps")
 * with draggable Lavender Heart icon and expandable compact voice assistant window.
 */
class VirgoOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var bubbleView: View? = null
    private var panelView: View? = null
    private lateinit var bubbleParams: WindowManager.LayoutParams
    private lateinit var panelParams: WindowManager.LayoutParams

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var aiJob: Job? = null

    private lateinit var voiceRecognizer: VirgoVoiceRecognizer
    private lateinit var ttsService: VirgoTtsService
    private lateinit var deviceController: VirgoDeviceController
    private val aiService = VirgoAiService()

    private var heardTextView: TextView? = null
    private var replyTextView: TextView? = null
    private var statusTextView: TextView? = null
    private var micButton: Button? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        voiceRecognizer = VirgoVoiceRecognizer(this)
        ttsService = VirgoTtsService(this)
        deviceController = VirgoDeviceController(this)

        startForegroundNotification()
        createBubbleOverlay()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_ACTIVATE_VOICE -> {
                expandPanel()
                startVoiceTurn()
            }
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "VIRGO Floating Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the draggable VIRGO AI floating icon ready over other apps."
            }
            nm.createNotificationChannel(ch)
        }
        val openPi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this, 1,
            Intent(this, VirgoOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("VIRGO Floating Assistant")
            .setContentText("Tap the floating heart icon anytime. Tap Close to hide.")
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(0, "Close", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics
    ).toInt()

    private fun overlayLayoutType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun createBubbleOverlay() {
        val size = dp(58)
        bubbleParams = WindowManager.LayoutParams(
            size,
            size,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(240)
        }

        val container = ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher_round)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "VIRGO AI floating assistant"
            elevation = dp(10).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), Color.parseColor("#FFC4B5FD"))
                setColor(Color.parseColor("#FF0B061A"))
            }
            setPadding(dp(2), dp(2), dp(2), dp(2))
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = bubbleParams.x
                    startY = bubbleParams.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    bubbleParams.x = startX + dx
                    bubbleParams.y = startY + dy
                    runCatching { windowManager?.updateViewLayout(bubbleView, bubbleParams) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        expandPanel()
                        startVoiceTurn()
                    }
                    true
                }
                else -> false
            }
        }

        bubbleView = container
        runCatching { windowManager?.addView(bubbleView, bubbleParams) }
    }

    private fun expandPanel() {
        if (panelView != null) return
        bubbleView?.visibility = View.GONE

        panelParams = WindowManager.LayoutParams(
            dp(300),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayLayoutType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(76)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.parseColor("#E60D0820"))
                setStroke(dp(1), Color.parseColor("#88C4B5FD"))
            }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "VIRGO AI"
            setTextColor(Color.parseColor("#FFC4B5FD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minBtn = TextView(this).apply {
            text = "—"
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            contentDescription = "Minimize floating panel"
            setTextColor(Color.parseColor("#FF38BDF8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setOnClickListener { collapseToBubble() }
        }
        val closeBtn = TextView(this).apply {
            text = "✕"
            gravity = Gravity.CENTER
            minWidth = dp(48)
            minHeight = dp(48)
            contentDescription = "Close floating assistant"
            setTextColor(Color.parseColor("#FFFB7185"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setOnClickListener { stopSelf() }
        }
        header.addView(title)
        header.addView(minBtn)
        header.addView(closeBtn)

        statusTextView = TextView(this).apply {
            text = "Ready — tap Mic to speak"
            setTextColor(Color.parseColor("#FF34D399"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(0, dp(4), 0, dp(6))
        }
        heardTextView = TextView(this).apply {
            text = ""
            setTextColor(Color.parseColor("#FF7DD3FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            maxLines = 2
        }
        replyTextView = TextView(this).apply {
            text = "Say \"Hey Virgo, open YouTube\", \"Turn on flashlight\", or ask anything."
            setTextColor(Color.parseColor("#FFF6F2FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setPadding(0, dp(4), 0, dp(10))
            maxLines = 6
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        micButton = Button(this).apply {
            text = "Speak"
            setTextColor(Color.parseColor("#FF070412"))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#FFC4B5FD"))
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(8)
            }
            setOnClickListener {
                if (voiceRecognizer.isListening.value) {
                    voiceRecognizer.stopListening()
                    statusTextView?.text = "Paused"
                    text = "Speak"
                } else {
                    startVoiceTurn()
                }
            }
        }
        val stopSpeakBtn = Button(this).apply {
            text = "Stop"
            setTextColor(Color.parseColor("#FFFB7185"))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#FF2A1124"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(84), dp(48))
            setOnClickListener {
                ttsService.stop()
                aiJob?.cancel()
                voiceRecognizer.stopListening()
                statusTextView?.text = "Stopped"
                micButton?.text = "Speak"
            }
        }
        btnRow.addView(micButton)
        btnRow.addView(stopSpeakBtn)

        card.addView(header)
        card.addView(statusTextView)
        card.addView(heardTextView)
        card.addView(replyTextView)
        card.addView(btnRow)

        panelView = card
        runCatching { windowManager?.addView(panelView, panelParams) }
    }

    private fun collapseToBubble() {
        voiceRecognizer.stopListening()
        panelView?.let { runCatching { windowManager?.removeView(it) } }
        panelView = null
        bubbleView?.visibility = View.VISIBLE
    }

    private fun startVoiceTurn() {
        if (!deviceController.hasPermission(android.Manifest.permission.RECORD_AUDIO)) {
            statusTextView?.text = "Microphone permission needed — open VIRGO AI to grant."
            return
        }
        ttsService.stop()
        aiJob?.cancel()
        statusTextView?.text = "Listening..."
        heardTextView?.text = ""
        micButton?.text = "Listening"

        voiceRecognizer.startListening("Auto") { transcript ->
            heardTextView?.text = "You: \"$transcript\""
            micButton?.text = "Speak"
            handleTranscript(transcript)
        }
    }

    private fun handleTranscript(transcript: String) {
        if (transcript.lowercase().contains("virgo stop") || transcript.lowercase() == "stop") {
            ttsService.stop()
            aiJob?.cancel()
            statusTextView?.text = "Stopped"
            replyTextView?.text = "Okay, I'm quiet now."
            return
        }
        val outcome = CommandProcessor.process(transcript, deviceController, "Auto")
        when (outcome) {
            is CommandOutcome.Handled -> {
                statusTextView?.text = "Done (Offline Fast)"
                replyTextView?.text = outcome.displayReply
                ttsService.speak(outcome.spokenReply)
            }
            is CommandOutcome.ForwardToAi -> {
                statusTextView?.text = "Thinking..."
                replyTextView?.text = ""
                aiJob = scope.launch {
                    val spokenUpTo = intArrayOf(0)
                    runCatching {
                        val full = aiService.streamChatReply(
                            history = emptyList(),
                            userMessage = outcome.cleanPrompt,
                            language = "Auto",
                            personality = "Concise",
                            memories = emptyList()
                        ) { partial ->
                            replyTextView?.text = partial
                            statusTextView?.text = "Responding..."
                            val boundary = findFirstSentenceEnd(partial, spokenUpTo[0])
                            if (boundary > spokenUpTo[0]) {
                                val isFirst = spokenUpTo[0] == 0
                                val segment = partial.substring(spokenUpTo[0], boundary).trim()
                                spokenUpTo[0] = boundary
                                if (segment.length >= 10) {
                                    ttsService.speak(segment, flush = isFirst)
                                }
                            }
                        }
                        if (full.length > spokenUpTo[0]) {
                            ttsService.speak(full.substring(spokenUpTo[0]).trim(), flush = false)
                        }
                        statusTextView?.text = "Ready"
                    }.onFailure { e ->
                        statusTextView?.text = "Error"
                        replyTextView?.text = e.localizedMessage ?: "Couldn't reach Gemini AI right now."
                    }
                }
            }
        }
    }

    private fun findFirstSentenceEnd(text: String, fromIndex: Int): Int {
        for (i in fromIndex until text.length) {
            val c = text[i]
            if (c == '.' || c == '!' || c == '?' || c == '\n' || c == '।') {
                return i + 1
            }
        }
        return -1
    }

    override fun onDestroy() {
        _isRunning.value = false
        aiJob?.cancel()
        scope.cancel()
        runCatching { voiceRecognizer.stopListening() }
        runCatching { ttsService.shutdown() }
        runCatching { deviceController.release() }
        panelView?.let { runCatching { windowManager?.removeView(it) } }
        bubbleView?.let { runCatching { windowManager?.removeView(it) } }
        panelView = null
        bubbleView = null
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "virgo_overlay_channel"
        const val NOTIFICATION_ID = 7002
        const val ACTION_STOP = "com.example.OVERLAY_STOP"
        const val ACTION_ACTIVATE_VOICE = "com.example.OVERLAY_VOICE"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, VirgoOverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VirgoOverlayService::class.java))
        }
    }
}
