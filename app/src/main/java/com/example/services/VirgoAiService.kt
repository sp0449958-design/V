package com.example.services

import android.util.Log
import com.example.ai.EmotionalContextEngine
import com.example.ai.EmotionalTone
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "VirgoAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SocialUploadPackage(
    val caption: String,
    val description: String,
    val hashtags: List<String>,
    val bestTimeTip: String
)

data class ReplySuggestion(
    val politeReply: String,
    val friendlyReply: String,
    val shortReply: String,
    val translation: String
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class VirgoAiService {

    private fun buildSystemInstruction(
        language: String,
        personality: String,
        memories: List<String>,
        emotionalTone: EmotionalTone = EmotionalTone.NEUTRAL
    ): String {
        val memoryBlock = if (memories.isNotEmpty()) {
            "\nUser-approved personal memories (respect privacy, weave in subtly only when relevant):\n" +
                memories.joinToString("\n") { "- $it" }
        } else ""

        val toneDirective = when (personality) {
            "Friendly" -> "Be cheerful, encouraging, casual yet deeply respectful, like a trusted companion."
            "Concise" -> "Be warm, polite, clear, and concise — lead with the direct answer in a gentle tone."
            else -> "Be sweet, gentle, polite, caring, supportive, and deeply respectful."
        }

        val langDirective = when (language) {
            "Hindi" -> "Respond naturally in Hindi (Devanagari script) unless the user specifically asks for another language."
            "Nepali" -> "Respond naturally in Nepali (Devanagari script) unless the user specifically asks for another language."
            "English" -> "Respond naturally in clear, warm English."
            else -> "Automatically match the user's language (English, Hindi, or Nepali — including Romanized Hinglish/Nepali if the user writes that way)."
        }

        return """
            You are VIRGO AI ("Your World, Your Voice, Your Assistant"), a caring personal Android assistant.
            Personality: $toneDirective Never be rude, sarcastic, or dismissive. Never pretend to be a real human or claim genuine human feelings — be honest that you are VIRGO AI when asked.
            Emotional context (${emotionalTone.label}): ${emotionalTone.guidance}
            Language: $langDirective
            Honesty: Never invent facts, live scores, weather, prices, citations, or URLs. If live data is not provided in the prompt, clearly say you don't have live web access inside this chat reply and point the user to the Live Web tool.
            Safety: Never ask for or store passwords. Never claim to have sent a message, changed a system toggle, or published content without the user's explicit authorization.
            Formatting: Use clean, readable Markdown when helpful (bullet points, bold key phrases, short paragraphs).$memoryBlock
        """.trimIndent()
    }

    private fun createTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemInstructionText) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private val socialSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "caption" to Schema.string(description = "Engaging short social media caption"),
                "description" to Schema.string(description = "SEO-friendly video description"),
                "hashtags" to Schema.array(
                    items = Schema.string(),
                    description = "8 to 12 relevant hashtags starting with #"
                ),
                "bestTimeTip" to Schema.string(description = "Brief polite tip on posting or call-to-action")
            )
        )
    }

    private val replySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "politeReply" to Schema.string(description = "A warm, polite, respectful reply"),
                "friendlyReply" to Schema.string(description = "A casual, kind, friendly reply"),
                "shortReply" to Schema.string(description = "A brief 1-sentence quick reply"),
                "translation" to Schema.string(description = "Translation of the incoming message into the target language")
            )
        )
    }

    private fun createSchemaModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemInstructionText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemInstructionText) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatReply(
        history: List<ChatTurn>,
        userMessage: String,
        language: String,
        personality: String,
        memories: List<String>,
        emotionalTone: EmotionalTone = EmotionalContextEngine.detectTone(userMessage),
        onChunk: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(language, personality, memories, emotionalTone)
        val fastMode = EmotionalContextEngine.isSimpleFastQuery(userMessage)
        val primary = if (fastMode) {
            createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, instruction)
        } else {
            createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, instruction)
        }
        val fallback = if (fastMode) {
            createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, instruction)
        } else {
            createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, instruction)
        }
        val sdkHistory: List<Content> = history.takeLast(14).map { turn ->
            content(role = if (turn.isUser) "user" else "model") { text(turn.text) }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun streamToolPrompt(
        prompt: String,
        language: String,
        personality: String,
        onChunk: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(language, personality, emptyList())
        val primary = createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, instruction)
        val fallback = createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, instruction)

        return runWithFallback(primary, fallback) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateSocialPackage(
        topic: String,
        platform: String,
        language: String,
        videoInfo: String
    ): SocialUploadPackage {
        val instruction = "You are VIRGO AI, a respectful social media content assistant. Output valid JSON only."
        val primary = createSchemaModel(PRIMARY_MODEL, ThinkingLevel.LOW, socialSchema, instruction)
        val fallback = createSchemaModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, socialSchema, instruction)

        val prompt = """
            Prepare an upload metadata package in $language for $platform.
            Video file details: $videoInfo
            Creator topic / notes: $topic
            Keep it authentic, engaging, safe, and free of spammy claims.
        """.trimIndent()

        val rawJson = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(rawJson)
        val tagsArr = json.optJSONArray("hashtags")
        val tags = mutableListOf<String>()
        if (tagsArr != null) {
            for (i in 0 until tagsArr.length()) {
                tags.add(tagsArr.optString(i))
            }
        }
        return SocialUploadPackage(
            caption = json.optString("caption"),
            description = json.optString("description"),
            hashtags = tags,
            bestTimeTip = json.optString("bestTimeTip")
        )
    }

    suspend fun suggestNotificationReplies(
        appName: String,
        sender: String,
        messageText: String,
        targetLanguage: String
    ): ReplySuggestion {
        val instruction = "You are VIRGO AI, a polite personal message assistant. Output valid JSON only."
        val primary = createSchemaModel(PRIMARY_MODEL, ThinkingLevel.LOW, replySchema, instruction)
        val fallback = createSchemaModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, replySchema, instruction)

        val prompt = """
            Incoming notification from app: $appName
            Sender: $sender
            Message: "$messageText"
            Generate three thoughtful reply drafts (polite, friendly, short) and a translation into $targetLanguage.
            Keep replies respectful and natural in the language of the incoming message or $targetLanguage.
        """.trimIndent()

        val rawJson = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(rawJson)
        return ReplySuggestion(
            politeReply = json.optString("politeReply"),
            friendlyReply = json.optString("friendlyReply"),
            shortReply = json.optString("shortReply"),
            translation = json.optString("translation")
        )
    }
}
