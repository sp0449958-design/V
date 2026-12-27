package com.example.services

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class TtsVoiceInfo(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isFemaleHint: Boolean
)

class VirgoTtsService(context: Context) {

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceInfo>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceInfo>> = _availableVoices.asStateFlow()

    private var tts: TextToSpeech? = null
    private var currentSpeed = 1.0f
    private var currentPitch = 1.08f
    private var currentLanguage = "English"
    private var selectedVoiceName: String = ""
    private val activeUtteranceIds = ConcurrentHashMap.newKeySet<String>()

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    _isReady.value = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            utteranceId?.let { activeUtteranceIds.add(it) }
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            utteranceId?.let { activeUtteranceIds.remove(it) }
                            if (activeUtteranceIds.isEmpty()) _isSpeaking.value = false
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            utteranceId?.let { activeUtteranceIds.remove(it) }
                            if (activeUtteranceIds.isEmpty()) _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            utteranceId?.let { activeUtteranceIds.remove(it) }
                            if (activeUtteranceIds.isEmpty()) _isSpeaking.value = false
                        }
                    })
                    refreshVoices()
                    applyConfig(currentLanguage, currentSpeed, currentPitch, selectedVoiceName)
                }
            }
        } catch (_: Exception) {
            _isReady.value = false
        }
    }

    private fun refreshVoices() {
        val engine = tts ?: return
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val mapped = voices
            .filter { v ->
                val lang = v.locale?.language?.lowercase().orEmpty()
                lang in setOf("en", "hi", "ne")
            }
            .sortedWith(
                compareByDescending<Voice> { isLikelyFemale(it) }
                    .thenBy { it.locale?.toLanguageTag().orEmpty() }
            )
            .take(24)
            .map { v ->
                val femaleHint = isLikelyFemale(v)
                val label = buildString {
                    append(v.locale?.displayName ?: v.name)
                    if (femaleHint) append(" · Warm")
                    if (v.isNetworkConnectionRequired) append(" (HD)")
                }
                TtsVoiceInfo(
                    name = v.name,
                    displayName = label,
                    localeTag = v.locale?.toLanguageTag().orEmpty(),
                    isFemaleHint = femaleHint
                )
            }
        _availableVoices.value = mapped
    }

    private fun isLikelyFemale(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        val femaleTokens = listOf("female", "woman", "sfg", "ene", "ena", "hia", "ne", "f0", "wavenet-c", "wavenet-f", "neural2-c", "neural2-f")
        return femaleTokens.any { it in n }
    }

    fun applyConfig(language: String, speed: Float, pitch: Float, voiceName: String) {
        currentLanguage = language
        currentSpeed = speed.coerceIn(0.6f, 1.8f)
        currentPitch = pitch.coerceIn(0.7f, 1.5f)
        selectedVoiceName = voiceName

        val engine = tts ?: return
        if (!_isReady.value) return

        val locale = when (language) {
            "Hindi" -> Locale.forLanguageTag("hi-IN")
            "Nepali" -> Locale.forLanguageTag("ne-NP")
            else -> Locale.forLanguageTag("en-IN")
        }
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(currentSpeed)
        engine.setPitch(currentPitch)

        if (voiceName.isNotBlank()) {
            val match = runCatching { engine.voices }.getOrNull()
                ?.firstOrNull { it.name == voiceName }
            if (match != null) {
                runCatching { engine.voice = match }
            }
        } else {
            // Auto-prefer warm female-style voice matching the chosen language when available.
            val preferred = runCatching { engine.voices }.getOrNull()
                ?.filter { it.locale?.language == locale.language }
                ?.firstOrNull { isLikelyFemale(it) }
            if (preferred != null) {
                runCatching { engine.voice = preferred }
            }
        }
    }

    fun speak(rawText: String, flush: Boolean = true) {
        val engine = tts ?: return
        if (!_isReady.value) return
        val clean = rawText
            .replace(Regex("[*#`_]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isBlank()) return
        val id = UUID.randomUUID().toString()
        if (flush) activeUtteranceIds.clear()
        activeUtteranceIds.add(id)
        _isSpeaking.value = true
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        val rc = engine.speak(clean, queueMode, null, id)
        if (rc != TextToSpeech.SUCCESS) {
            activeUtteranceIds.remove(id)
            if (activeUtteranceIds.isEmpty()) _isSpeaking.value = false
        }
    }

    fun stop() {
        activeUtteranceIds.clear()
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        activeUtteranceIds.clear()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        _isReady.value = false
        _isSpeaking.value = false
    }
}
