package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ActiveThemeVisuals
import com.example.ui.theme.VirgoThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private val Context.virgoPrefs by preferencesDataStore(name = "virgo_settings")

data class SavedCustomTheme(
    val id: String,
    val name: String,
    val bgPath: String,
    val brightness: Float,
    val blurDp: Float,
    val accentHex: Long,
    val textHex: Long
)

data class VirgoSettings(
    val language: String = "Auto",
    val personality: String = "Sweet & Caring",
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.08f,
    val ttsVoiceName: String = "",
    val autoSpeak: Boolean = true,
    val memoryEnabled: Boolean = true,
    val wakeWordServiceEnabled: Boolean = false,
    val releaseRepoSlug: String = "",
    val userName: String = "",
    val themePresetId: String = VirgoThemePreset.LAVENDER_HEART.id,
    val customBgPath: String = "",
    val bgBrightness: Float = 0.55f,
    val bgBlurDp: Float = 8f,
    val customAccentHex: Long = 0xFFC4B5FDL,
    val customTextHex: Long = 0xFFF6F2FFL,
    val savedThemes: List<SavedCustomTheme> = emptyList()
) {
    fun toActiveVisuals(): ActiveThemeVisuals {
        val preset = VirgoThemePreset.fromId(themePresetId)
        val useCustom = preset == VirgoThemePreset.CUSTOM_GALLERY
        return ActiveThemeVisuals(
            preset = preset,
            primaryAccent = if (useCustom) androidx.compose.ui.graphics.Color(customAccentHex) else preset.primaryAccent,
            secondaryAccent = preset.secondaryAccent,
            highlightGlow = preset.highlightGlow,
            textPrimary = if (useCustom) androidx.compose.ui.graphics.Color(customTextHex) else preset.textPrimary,
            textSecondary = preset.textSecondary,
            cardColor = preset.cardColor,
            voidColor = preset.voidColor,
            customBgPath = customBgPath,
            bgBrightness = bgBrightness,
            bgBlurDp = bgBlurDp
        )
    }
}

class VirgoSettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val PERSONALITY = stringPreferencesKey("personality")
        val TTS_SPEED = floatPreferencesKey("tts_speed")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val TTS_VOICE = stringPreferencesKey("tts_voice")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val WAKE_SERVICE = booleanPreferencesKey("wake_word_service")
        val RELEASE_REPO = stringPreferencesKey("release_repo_slug")
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_PRESET = stringPreferencesKey("theme_preset_id")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val BG_BRIGHTNESS = floatPreferencesKey("bg_brightness")
        val BG_BLUR = floatPreferencesKey("bg_blur_dp")
        val CUSTOM_ACCENT = longPreferencesKey("custom_accent_hex")
        val CUSTOM_TEXT = longPreferencesKey("custom_text_hex")
        val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
    }

    val settings: Flow<VirgoSettings> = context.virgoPrefs.data.map { prefs ->
        VirgoSettings(
            language = prefs[Keys.LANGUAGE] ?: "Auto",
            personality = prefs[Keys.PERSONALITY] ?: "Sweet & Caring",
            ttsSpeed = prefs[Keys.TTS_SPEED] ?: 1.0f,
            ttsPitch = prefs[Keys.TTS_PITCH] ?: 1.08f,
            ttsVoiceName = prefs[Keys.TTS_VOICE] ?: "",
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: true,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            wakeWordServiceEnabled = prefs[Keys.WAKE_SERVICE] ?: false,
            releaseRepoSlug = prefs[Keys.RELEASE_REPO] ?: "",
            userName = prefs[Keys.USER_NAME] ?: "",
            themePresetId = prefs[Keys.THEME_PRESET] ?: VirgoThemePreset.LAVENDER_HEART.id,
            customBgPath = prefs[Keys.CUSTOM_BG_PATH] ?: "",
            bgBrightness = prefs[Keys.BG_BRIGHTNESS] ?: 0.55f,
            bgBlurDp = prefs[Keys.BG_BLUR] ?: 8f,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT] ?: 0xFFC4B5FDL,
            customTextHex = prefs[Keys.CUSTOM_TEXT] ?: 0xFFF6F2FFL,
            savedThemes = decodeThemes(prefs[Keys.SAVED_THEMES_JSON])
        )
    }

    suspend fun setLanguage(value: String) { context.virgoPrefs.edit { it[Keys.LANGUAGE] = value } }
    suspend fun setPersonality(value: String) { context.virgoPrefs.edit { it[Keys.PERSONALITY] = value } }
    suspend fun setTtsSpeed(value: Float) { context.virgoPrefs.edit { it[Keys.TTS_SPEED] = value.coerceIn(0.6f, 1.8f) } }
    suspend fun setTtsPitch(value: Float) { context.virgoPrefs.edit { it[Keys.TTS_PITCH] = value.coerceIn(0.7f, 1.5f) } }
    suspend fun setTtsVoiceName(value: String) { context.virgoPrefs.edit { it[Keys.TTS_VOICE] = value } }
    suspend fun setAutoSpeak(value: Boolean) { context.virgoPrefs.edit { it[Keys.AUTO_SPEAK] = value } }
    suspend fun setMemoryEnabled(value: Boolean) { context.virgoPrefs.edit { it[Keys.MEMORY_ENABLED] = value } }
    suspend fun setWakeWordServiceEnabled(value: Boolean) { context.virgoPrefs.edit { it[Keys.WAKE_SERVICE] = value } }
    suspend fun setReleaseRepoSlug(value: String) { context.virgoPrefs.edit { it[Keys.RELEASE_REPO] = value.trim() } }
    suspend fun setUserName(value: String) { context.virgoPrefs.edit { it[Keys.USER_NAME] = value.trim() } }

    suspend fun setThemePreset(id: String) {
        context.virgoPrefs.edit { it[Keys.THEME_PRESET] = id }
    }

    suspend fun setBgBrightness(value: Float) {
        context.virgoPrefs.edit { it[Keys.BG_BRIGHTNESS] = value.coerceIn(0.15f, 1f) }
    }

    suspend fun setBgBlurDp(value: Float) {
        context.virgoPrefs.edit { it[Keys.BG_BLUR] = value.coerceIn(0f, 24f) }
    }

    suspend fun setCustomAccent(argb: Long) {
        context.virgoPrefs.edit { it[Keys.CUSTOM_ACCENT] = argb }
    }

    suspend fun setCustomTextColor(argb: Long) {
        context.virgoPrefs.edit { it[Keys.CUSTOM_TEXT] = argb }
    }

    /**
     * Securely copies a zero-permission Photo Picker image into app-private storage so custom backgrounds stay valid after reboot.
     */
    suspend fun saveGalleryBackground(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "virgo_bg_${System.currentTimeMillis()}.jpg"
            val dest = File(context.filesDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null
            context.virgoPrefs.edit {
                it[Keys.CUSTOM_BG_PATH] = dest.absolutePath
                it[Keys.THEME_PRESET] = VirgoThemePreset.CUSTOM_GALLERY.id
            }
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveNamedCustomTheme(
        name: String,
        currentSettings: VirgoSettings
    ) {
        val entry = SavedCustomTheme(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "My Theme" },
            bgPath = currentSettings.customBgPath,
            brightness = currentSettings.bgBrightness,
            blurDp = currentSettings.bgBlurDp,
            accentHex = currentSettings.customAccentHex,
            textHex = currentSettings.customTextHex
        )
        val updated = (listOf(entry) + currentSettings.savedThemes).take(8)
        context.virgoPrefs.edit {
            it[Keys.SAVED_THEMES_JSON] = encodeThemes(updated)
        }
    }

    suspend fun applySavedCustomTheme(theme: SavedCustomTheme) {
        context.virgoPrefs.edit {
            it[Keys.THEME_PRESET] = VirgoThemePreset.CUSTOM_GALLERY.id
            it[Keys.CUSTOM_BG_PATH] = theme.bgPath
            it[Keys.BG_BRIGHTNESS] = theme.brightness
            it[Keys.BG_BLUR] = theme.blurDp
            it[Keys.CUSTOM_ACCENT] = theme.accentHex
            it[Keys.CUSTOM_TEXT] = theme.textHex
        }
    }

    suspend fun deleteSavedCustomTheme(id: String, current: List<SavedCustomTheme>) {
        val updated = current.filterNot { it.id == id }
        context.virgoPrefs.edit {
            it[Keys.SAVED_THEMES_JSON] = encodeThemes(updated)
        }
    }

    suspend fun restoreDefaultTheme() {
        context.virgoPrefs.edit {
            it[Keys.THEME_PRESET] = VirgoThemePreset.LAVENDER_HEART.id
            it[Keys.BG_BRIGHTNESS] = 0.55f
            it[Keys.BG_BLUR] = 8f
            it[Keys.CUSTOM_ACCENT] = 0xFFC4B5FDL
            it[Keys.CUSTOM_TEXT] = 0xFFF6F2FFL
        }
    }

    private fun encodeThemes(list: List<SavedCustomTheme>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("bgPath", t.bgPath)
                put("brightness", t.brightness.toDouble())
                put("blurDp", t.blurDp.toDouble())
                put("accentHex", t.accentHex)
                put("textHex", t.textHex)
            })
        }
        return arr.toString()
    }

    private fun decodeThemes(raw: String?): List<SavedCustomTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SavedCustomTheme(
                    id = obj.optString("id"),
                    name = obj.optString("name", "Custom Theme"),
                    bgPath = obj.optString("bgPath"),
                    brightness = obj.optDouble("brightness", 0.55).toFloat(),
                    blurDp = obj.optDouble("blurDp", 8.0).toFloat(),
                    accentHex = obj.optLong("accentHex", 0xFFC4B5FDL),
                    textHex = obj.optLong("textHex", 0xFFF6F2FFL)
                )
            }
        }.getOrDefault(emptyList())
    }
}
