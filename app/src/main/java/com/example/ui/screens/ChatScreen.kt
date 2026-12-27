package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatMessageEntity
import com.example.ui.components.VirgoGlassCard
import com.example.ui.components.VirgoMarkdownText
import com.example.ui.components.VirgoOrb
import com.example.ui.components.VoiceWaveform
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
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: VirgoViewModel,
    onRequestMicAndListen: () -> Unit,
    onToggleVoiceChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingChatText.collectAsStateWithLifecycle()
    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val voiceChatActive by viewModel.voiceChatActive.collectAsStateWithLifecycle()
    val amplitude by viewModel.voiceAmplitude.collectAsStateWithLifecycle()
    val partialText by viewModel.voicePartialText.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val detectedTone by viewModel.lastDetectedTone.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var showSessions by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var editedText by remember { mutableStateOf("") }

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText.length) {
        val total = messages.size + (if (isThinking || streamingText.isNotEmpty()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val languages = listOf("Auto", "English", "Hindi", "Nepali")

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VirgoOrb(
                    state = when {
                        isListening -> OrbState.LISTENING
                        isThinking -> OrbState.THINKING
                        isSpeaking -> OrbState.SPEAKING
                        !chatError.isNullOrBlank() -> OrbState.ERROR
                        else -> OrbState.IDLE
                    },
                    size = 44.dp
                )
                Column {
                    Text("VIRGO Chat", style = MaterialTheme.typography.titleLarge, color = VirgoTextPrimary)
                    Text(
                        text = "${detectedTone.label} • ${settings.language}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VirgoCyanGlow
                    )
                }
            }
            Row {
                IconButton(onClick = { showSessions = true }, modifier = Modifier.testTag("chat_sessions_button")) {
                    Icon(Icons.Filled.Forum, contentDescription = "Conversations", tint = VirgoCyanGlow)
                }
                IconButton(onClick = { viewModel.startNewSession() }, modifier = Modifier.testTag("chat_new_button")) {
                    Icon(Icons.Filled.Add, contentDescription = "New conversation", tint = VirgoLavender)
                }
                IconButton(onClick = { viewModel.clearCurrentChat() }, modifier = Modifier.testTag("chat_clear_button")) {
                    Icon(Icons.Filled.Delete, contentDescription = "Clear chat", tint = VirgoTextSecondary)
                }
            }
        }

        // Language chips + Live Voice Chat toggle
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            item {
                Surface(
                    onClick = onToggleVoiceChat,
                    shape = RoundedCornerShape(999.dp),
                    color = if (voiceChatActive) VirgoEmerald.copy(alpha = 0.25f) else VirgoViolet.copy(alpha = 0.26f),
                    border = BorderStroke(1.dp, if (voiceChatActive) VirgoEmerald else VirgoLavender),
                    modifier = Modifier.testTag("chat_voice_chat_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceChatActive) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                            contentDescription = "Live voice chat",
                            tint = if (voiceChatActive) VirgoEmerald else VirgoLavender,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (voiceChatActive) "Voice Chat ON" else "Live Voice Chat",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (voiceChatActive) VirgoEmerald else VirgoTextPrimary
                        )
                    }
                }
            }
            items(languages) { lang ->
                val selected = settings.language == lang
                Surface(
                    onClick = { scope.launch { viewModel.settingsRepo.setLanguage(lang) } },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) VirgoCyan.copy(alpha = 0.22f) else Color(0xFF0E1734),
                    border = BorderStroke(1.dp, if (selected) VirgoCyan else VirgoGlassBorder)
                ) {
                    Text(
                        text = when (lang) {
                            "Hindi" -> "हिन्दी"
                            "Nepali" -> "नेपाली"
                            else -> lang
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VirgoCyanGlow else VirgoTextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Active Continuous Voice Chat Status HUD
        if (voiceChatActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC0B1D34),
                border = BorderStroke(1.dp, if (isListening) VirgoEmerald else VirgoCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .testTag("voice_chat_active_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VoiceWaveform(
                        isActive = isListening || isSpeaking,
                        amplitude = if (isListening) amplitude else 0.45f,
                        color = when {
                            isListening -> VirgoEmerald
                            isSpeaking -> VirgoCyanGlow
                            else -> VirgoLavender
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isListening -> "Listening to you..."
                                isThinking -> "Thinking..."
                                isSpeaking -> "Speaking (auto-resumes listening)"
                                else -> "Ready — speak anytime"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = VirgoTextPrimary
                        )
                        if (partialText.isNotBlank() && isListening) {
                            Text(
                                text = "\"$partialText\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = VirgoCyanGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(onClick = { viewModel.stopVoiceChat() }) {
                        Text("End", color = VirgoRose)
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            if (messages.isEmpty() && !isThinking) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VirgoOrb(state = OrbState.IDLE, size = 112.dp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            "Namaste! How can I brighten your day?",
                            style = MaterialTheme.typography.titleMedium,
                            color = VirgoTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Ask anything in English, Hindi, or Nepali — or try voice commands like \"Turn on flashlight\" or \"Open front camera\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = VirgoTextSecondary,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isLastAssistant = !msg.isUser && msg.id == messages.lastOrNull()?.id
                MessageBubble(
                    message = msg,
                    showRegenerate = isLastAssistant && !isThinking,
                    onCopy = { copyToClipboard(context, msg.text, viewModel) },
                    onSpeak = { viewModel.ttsService.speak(msg.text) },
                    onEdit = {
                        editingMessage = msg
                        editedText = msg.text
                    },
                    onRegenerate = { viewModel.regenerateLastResponse() }
                )
            }

            if (isThinking) {
                item(key = "streaming_bubble") {
                    Surface(
                        shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp),
                        color = Color(0xCC0D1630),
                        border = BorderStroke(1.dp, VirgoViolet.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (streamingText.isBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = VirgoCyanGlow
                                    )
                                    Text(
                                        "VIRGO is thinking...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VirgoCyanGlow
                                    )
                                }
                            } else {
                                VirgoMarkdownText(markdown = streamingText)
                            }
                        }
                    }
                }
            }
        }

        // Error card
        if (!chatError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF3E1020),
                border = BorderStroke(1.dp, VirgoRose.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = chatError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFFD5DF),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.clearChatError() }) {
                        Text("Dismiss", color = VirgoRose)
                    }
                }
            }
        }

        // Input Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    when {
                        voiceChatActive -> viewModel.stopVoiceChat()
                        isListening -> viewModel.stopVoiceCommand()
                        else -> onRequestMicAndListen()
                    }
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isListening || voiceChatActive) VirgoRose else Color(0xFF132046))
                    .testTag("chat_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening || voiceChatActive) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (voiceChatActive) "Stop voice chat" else "Voice input",
                    tint = if (isListening || voiceChatActive) VirgoVoid else VirgoCyanGlow
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Message VIRGO AI...", color = VirgoTextMuted) },
                maxLines = 4,
                shape = RoundedCornerShape(22.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VirgoCyan,
                    unfocusedBorderColor = VirgoGlassBorder,
                    focusedTextColor = VirgoTextPrimary,
                    unfocusedTextColor = VirgoTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )
            Surface(
                onClick = {
                    if (input.isNotBlank()) {
                        val text = input
                        input = ""
                        viewModel.handleUserInput(text)
                    }
                },
                shape = CircleShape,
                color = if (input.isNotBlank()) VirgoCyan else Color(0xFF1A2850),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = if (input.isNotBlank()) VirgoVoid else VirgoTextMuted
                    )
                }
            }
        }
    }

    if (showSessions) {
        ModalBottomSheet(
            onDismissRequest = { showSessions = false },
            containerColor = Color(0xFF0A1128)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversations", style = MaterialTheme.typography.titleLarge, color = VirgoTextPrimary)
                    TextButton(onClick = {
                        viewModel.startNewSession()
                        showSessions = false
                    }) {
                        Text("+ New Chat", color = VirgoCyanGlow)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(300.dp)
                ) {
                    items(sessions, key = { it.id }) { session ->
                        val active = session.id == activeSessionId
                        VirgoGlassCard(
                            borderColor = if (active) VirgoCyan else VirgoGlassBorder,
                            onClick = {
                                viewModel.selectSession(session.id)
                                showSessions = false
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) VirgoCyanGlow else VirgoTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.deleteSession(session.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete conversation", tint = VirgoRose)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    editingMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            containerColor = Color(0xFF0C1530),
            title = { Text("Edit Message", color = VirgoTextPrimary) },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VirgoCyan,
                        unfocusedBorderColor = VirgoGlassBorder,
                        focusedTextColor = VirgoTextPrimary,
                        unfocusedTextColor = VirgoTextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.editAndResendMessage(msg, editedText)
                    editingMessage = null
                }) {
                    Text("Resend", color = VirgoCyanGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text("Cancel", color = VirgoTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessageEntity,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onEdit: () -> Unit,
    onRegenerate: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = if (message.isUser) {
                RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
            } else {
                RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
            },
            color = if (message.isUser) Color.Transparent else Color(0xCC0D1630),
            border = BorderStroke(
                1.dp,
                if (message.isUser) VirgoCyan.copy(alpha = 0.5f) else VirgoGlassBorderViolet
            ),
            modifier = Modifier
                .widthIn(max = 330.dp)
                .then(
                    if (message.isUser) {
                        Modifier.background(
                            Brush.linearGradient(listOf(Color(0xFF14357A), Color(0xFF3E2278))),
                            RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
                        )
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (message.isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VirgoTextPrimary
                    )
                } else {
                    VirgoMarkdownText(markdown = message.text)
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy text", tint = VirgoTextMuted, modifier = Modifier.size(16.dp))
            }
            if (!message.isUser) {
                IconButton(onClick = onSpeak) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak reply", tint = VirgoEmerald, modifier = Modifier.size(18.dp))
                }
                if (showRegenerate) {
                    IconButton(onClick = onRegenerate) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Regenerate reply", tint = VirgoCyanGlow, modifier = Modifier.size(18.dp))
                    }
                }
            } else {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit message", tint = VirgoLavender, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, viewModel: VirgoViewModel) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("VIRGO AI", text))
    viewModel.showMessage("Copied to clipboard.")
}
