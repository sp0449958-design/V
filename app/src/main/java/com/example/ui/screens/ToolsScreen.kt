package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MemoryEntity
import com.example.ui.components.VirgoGlassCard
import com.example.ui.components.VirgoMarkdownText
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
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.VirgoViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    viewModel: VirgoViewModel,
    initialSection: Int = 0,
    onRequestMicAndDictate: ((String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember(initialSection) { mutableIntStateOf(initialSection) }
    val tabs = listOf("AI Studio", "Calc", "Notes", "Memory", "Reminders", "Live Web")

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text("Smart Tools", style = MaterialTheme.typography.headlineMedium, color = VirgoTextPrimary)
        Text(
            "Translator, writer, summarizer, live web, notes & utilities",
            style = MaterialTheme.typography.bodySmall,
            color = VirgoTextSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs.size) { idx ->
                val selected = tab == idx
                Surface(
                    onClick = { tab = idx },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) VirgoCyan.copy(alpha = 0.22f) else Color(0xFF0E1734),
                    border = BorderStroke(1.dp, if (selected) VirgoCyan else VirgoGlassBorder),
                    modifier = Modifier.testTag("tools_tab_$idx")
                ) {
                    Text(
                        text = tabs[idx],
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VirgoCyanGlow else VirgoTextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        when (tab) {
            0 -> AiStudioTab(viewModel)
            1 -> CalculatorConverterTab()
            2 -> NotesTab(viewModel, onRequestMicAndDictate)
            3 -> MemoryManagerTab(viewModel)
            4 -> RemindersTab(viewModel)
            else -> LiveWebTab(viewModel)
        }
    }
}

@Composable
private fun AiStudioTab(viewModel: VirgoViewModel) {
    val context = LocalContext.current
    val toolState by viewModel.toolState.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf("Translate") }
    var targetLang by remember { mutableStateOf("Nepali") }
    var textInput by remember { mutableStateOf("") }

    val modes = listOf("Translate", "Write", "Summarize", "Study Helper", "TTS Reader")

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modes) { m ->
                    val active = mode == m
                    Surface(
                        onClick = { mode = m; viewModel.resetToolState() },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) VirgoViolet.copy(alpha = 0.30f) else Color(0xFF101C3D),
                        border = BorderStroke(1.dp, if (active) VirgoLavender else VirgoGlassBorder)
                    ) {
                        Text(m, style = MaterialTheme.typography.labelMedium, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
            }
        }
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                if (mode == "Translate") {
                    Text("Translate into:", style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("English", "Hindi", "Nepali").forEach { lang ->
                            val active = targetLang == lang
                            Surface(
                                onClick = { targetLang = lang },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) VirgoCyan.copy(alpha = 0.25f) else Color(0xFF0E1734),
                                border = BorderStroke(1.dp, if (active) VirgoCyan else VirgoGlassBorder)
                            ) {
                                Text(lang, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = {
                        Text(
                            when (mode) {
                                "Translate" -> "Text to translate"
                                "Write" -> "Describe what to write (email, message, essay)"
                                "Summarize" -> "Paste long text to summarize"
                                "Study Helper" -> "Enter a topic or question to learn"
                                else -> "Paste text for VIRGO to read aloud"
                            }
                        )
                    },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("ai_tool_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (mode == "TTS Reader") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.ttsService.speak(textInput) },
                            colors = ButtonDefaults.buttonColors(containerColor = VirgoEmerald, contentColor = VirgoVoid),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Read Aloud")
                        }
                        OutlinedButton(onClick = { viewModel.ttsService.stop() }) {
                            Text("Stop", color = VirgoRose)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                val prompt = when (mode) {
                                    "Translate" -> "Translate the following accurately and naturally into $targetLang:\n\n$textInput"
                                    "Write" -> "Act as a polite, helpful writing assistant. Write cleanly for this request:\n\n$textInput"
                                    "Summarize" -> "Summarize this text clearly in concise bullet points:\n\n$textInput"
                                    else -> "Act as a warm, encouraging study tutor. Explain clearly with an easy example and 2 quick quiz questions:\n\n$textInput"
                                }
                                viewModel.runAiTool(prompt)
                            }
                        },
                        enabled = toolState !is AiTaskState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                        modifier = Modifier.fillMaxWidth().testTag("ai_tool_run_button")
                    ) {
                        if (toolState is AiTaskState.Loading) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = VirgoVoid, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run $mode")
                        }
                    }
                }
            }
        }

        val resultText = when (val st = toolState) {
            is AiTaskState.Streaming -> st.text
            is AiTaskState.Success -> st.text
            else -> null
        }
        if (resultText != null) {
            item {
                VirgoGlassCard(borderColor = VirgoEmerald.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Result", style = MaterialTheme.typography.titleSmall, color = VirgoEmerald)
                        Row {
                            IconButton(onClick = { viewModel.ttsService.speak(resultText) }) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak result", tint = VirgoEmerald)
                            }
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("VIRGO AI", resultText))
                                viewModel.showMessage("Copied result.")
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy result", tint = VirgoCyanGlow)
                            }
                        }
                    }
                    VirgoMarkdownText(markdown = resultText)
                }
            }
        } else if (toolState is AiTaskState.Error) {
            item {
                VirgoGlassCard(borderColor = VirgoRose.copy(alpha = 0.5f)) {
                    Text((toolState as AiTaskState.Error).message, color = VirgoRose, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun CalculatorConverterTab() {
    var expr by remember { mutableStateOf("") }
    var calcOutput by remember { mutableStateOf("0") }
    var unitVal by remember { mutableStateOf("1") }
    var unitType by remember { mutableStateOf("km → mi") }

    val converted = remember(unitVal, unitType) {
        val v = unitVal.toDoubleOrNull() ?: return@remember "—"
        val out = when (unitType) {
            "km → mi" -> v * 0.621371
            "mi → km" -> v * 1.60934
            "kg → lb" -> v * 2.20462
            "°C → °F" -> v * 9.0 / 5.0 + 32.0
            "GB → MB" -> v * 1024.0
            else -> v / 60.0
        }
        String.format(Locale.US, "%.3f", out)
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Calculate, null, tint = VirgoCyanGlow)
                    Text("Calculator", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = expr,
                    onValueChange = { expr = it },
                    placeholder = { Text("e.g., (25 * 4) + 12.5", color = VirgoTextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "= $calcOutput",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = VirgoEmerald
                    )
                    Button(
                        onClick = { calcOutput = evaluateExpression(expr) },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid)
                    ) { Text("Calculate") }
                }
            }
        }
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Text("Unit Converter", style = MaterialTheme.typography.titleMedium, color = VirgoLavender)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("km → mi", "mi → km", "kg → lb", "°C → °F", "GB → MB", "min → hr")) { u ->
                        val active = unitType == u
                        Surface(
                            onClick = { unitType = u },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) VirgoViolet.copy(alpha = 0.30f) else Color(0xFF101C3D),
                            border = BorderStroke(1.dp, if (active) VirgoLavender else VirgoGlassBorder)
                        ) {
                            Text(u, style = MaterialTheme.typography.labelSmall, color = VirgoTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = unitVal, onValueChange = { unitVal = it }, label = { Text("Input value") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Text("Result: $converted", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.titleLarge, color = VirgoCyanGlow)
            }
        }
    }
}

@Composable
private fun NotesTab(
    viewModel: VirgoViewModel,
    onRequestMicAndDictate: ((String) -> Unit) -> Unit
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var voiceFlag by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Text("Quick & Voice-to-Text Notes", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Note content") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        onRequestMicAndDictate { spoken ->
                            body = if (body.isBlank()) spoken else "$body $spoken"
                            voiceFlag = true
                        }
                    }) {
                        Icon(Icons.Filled.Mic, null, Modifier.size(18.dp), tint = VirgoCyanGlow)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Dictate", color = VirgoCyanGlow)
                    }
                    Button(
                        onClick = {
                            if (title.isNotBlank() || body.isNotBlank()) {
                                viewModel.addNote(title, body, voiceFlag)
                                title = ""; body = ""; voiceFlag = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Note") }
                }
            }
        }
        items(notes, key = { it.id }) { note ->
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(note.title, style = MaterialTheme.typography.titleSmall, color = VirgoCyanGlow, modifier = Modifier.weight(1f))
                    Row {
                        IconButton(onClick = { viewModel.ttsService.speak("${note.title}. ${note.body}") }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read note", tint = VirgoEmerald)
                        }
                        IconButton(onClick = { viewModel.deleteNote(note.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = VirgoRose)
                        }
                    }
                }
                Text(note.body, style = MaterialTheme.typography.bodySmall, color = VirgoTextSecondary)
            }
        }
    }
}

@Composable
private fun MemoryManagerTab(viewModel: VirgoViewModel) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var newMemory by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<MemoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorderViolet) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Psychology, null, tint = VirgoLavender)
                    Text("Private Local AI Memory", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Text(
                    text = if (settings.memoryEnabled) {
                        "Enabled. Stored locally on your phone — only memories you add below are shared with Gemini during chat."
                    } else {
                        "Memory is paused in Settings. VIRGO will not send memories to AI."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = VirgoTextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newMemory,
                        onValueChange = { newMemory = it },
                        placeholder = { Text("e.g., I prefer polite Nepali replies", color = VirgoTextMuted) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newMemory.isNotBlank()) {
                                viewModel.addMemory(newMemory)
                                newMemory = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoViolet)
                    ) { Text("Add") }
                }
            }
        }
        items(memories, key = { it.id }) { mem ->
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(mem.content, style = MaterialTheme.typography.bodyMedium, color = VirgoTextPrimary, modifier = Modifier.weight(1f))
                    Row {
                        IconButton(onClick = { editing = mem; editText = mem.content }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit memory", tint = VirgoCyanGlow)
                        }
                        IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = VirgoRose)
                        }
                    }
                }
            }
        }
    }

    editing?.let { mem ->
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = Color(0xFF0A1128),
            title = { Text("Edit Memory", color = VirgoTextPrimary) },
            text = { OutlinedTextField(value = editText, onValueChange = { editText = it }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                TextButton(onClick = { viewModel.updateMemory(mem, editText); editing = null }) {
                    Text("Save", color = VirgoCyanGlow)
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("Cancel", color = VirgoTextSecondary) }
            }
        )
    }
}

@Composable
private fun RemindersTab(viewModel: VirgoViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var minutesFromNow by remember { mutableStateOf("15") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Alarm, null, tint = VirgoAmber)
                    Text("Reminders & Alarms", style = MaterialTheme.typography.titleMedium, color = VirgoTextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder message") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = minutesFromNow, onValueChange = { minutesFromNow = it }, label = { Text("Notify in (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val mins = minutesFromNow.toLongOrNull()?.coerceAtLeast(1L) ?: 15L
                            if (title.isNotBlank()) {
                                viewModel.addReminder(title, "Scheduled reminder", System.currentTimeMillis() + mins * 60_000L)
                                title = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VirgoCyan, contentColor = VirgoVoid),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Schedule")
                    }
                    OutlinedButton(onClick = { viewModel.runDeviceAction(viewModel.deviceController.openAlarm()) }) {
                        Text("Clock App", color = VirgoAmber)
                    }
                }
            }
        }
        items(reminders, key = { it.id }) { rem ->
            val fmt = SimpleDateFormat("EEE, hh:mm a", Locale.getDefault()).format(Date(rem.triggerAtMillis))
            VirgoGlassCard(borderColor = VirgoGlassBorder) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rem.title, style = MaterialTheme.typography.titleSmall, color = VirgoTextPrimary)
                        Text(fmt, style = MaterialTheme.typography.labelSmall, color = VirgoCyanGlow)
                    }
                    IconButton(onClick = { viewModel.deleteReminder(rem) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete reminder", tint = VirgoRose)
                    }
                }
            }
        }
    }
}

private fun evaluateExpression(input: String): String {
    val clean = input.replace(" ", "").replace("×", "*").replace("÷", "/")
    if (clean.isBlank()) return "0"
    return runCatching {
        var pos = -1
        var ch = 0
        fun nextChar() { ch = if (++pos < clean.length) clean[pos].code else -1 }
        fun eat(charToEat: Int): Boolean {
            if (ch == charToEat) { nextChar(); return true }
            return false
        }
        lateinit var parseExpr: () -> Double
        lateinit var parseTerm: () -> Double
        lateinit var parseFactor: () -> Double

        parseFactor = {
            if (eat('+'.code)) parseFactor()
            else if (eat('-'.code)) -parseFactor()
            else {
                var x = 0.0
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpr()
                    eat(')'.code)
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = clean.substring(startPos, pos).toDouble()
                }
                x
            }
        }
        parseTerm = {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    else -> break
                }
            }
            x
        }
        parseExpr = {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> break
                }
            }
            x
        }
        nextChar()
        val result = parseExpr()
        if (result % 1.0 == 0.0) result.toLong().toString() else String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
    }.getOrDefault("Err")
}
