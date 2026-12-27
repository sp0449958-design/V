package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

enum class VirgoThemePreset(
    val id: String,
    val displayName: String,
    val voidColor: Color,
    val cardColor: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val highlightGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color
) {
    LAVENDER_HEART(
        id = "lavender_heart",
        displayName = "Lavender Heart",
        voidColor = Color(0xFF070412),
        cardColor = Color(0xCC130C2B),
        primaryAccent = Color(0xFFC4B5FD),
        secondaryAccent = Color(0xFF8B5CF6),
        highlightGlow = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF6F2FF),
        textSecondary = Color(0xFFB8A9D9)
    ),
    DARK_PURPLE(
        id = "dark_purple",
        displayName = "Dark Purple",
        voidColor = Color(0xFF0B0518),
        cardColor = Color(0xCC1B0D36),
        primaryAccent = Color(0xFFA855F7),
        secondaryAccent = Color(0xFF6D28D9),
        highlightGlow = Color(0xFFE879F9),
        textPrimary = Color(0xFFF7F0FF),
        textSecondary = Color(0xFFC4B0DF)
    ),
    MIDNIGHT_BLUE(
        id = "midnight_blue",
        displayName = "Midnight Blue",
        voidColor = Color(0xFF03050D),
        cardColor = Color(0xCC0D162F),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF2563EB),
        highlightGlow = Color(0xFF7DD3FC),
        textPrimary = Color(0xFFF1F5FF),
        textSecondary = Color(0xFFA7B4D6)
    ),
    BLACK_NEON(
        id = "black_neon",
        displayName = "Black Neon",
        voidColor = Color(0xFF020308),
        cardColor = Color(0xCC0B1020),
        primaryAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFA78BFA),
        highlightGlow = Color(0xFF34D399),
        textPrimary = Color(0xFFF4F8FF),
        textSecondary = Color(0xFF9FB2CC)
    ),
    PINK_HEART(
        id = "pink_heart",
        displayName = "Pink Heart",
        voidColor = Color(0xFF0E0512),
        cardColor = Color(0xCC210E2A),
        primaryAccent = Color(0xFFF472B6),
        secondaryAccent = Color(0xFFC084FC),
        highlightGlow = Color(0xFFFBCFE8),
        textPrimary = Color(0xFFFFF1F8),
        textSecondary = Color(0xFFD8B4CE)
    ),
    CUSTOM_GALLERY(
        id = "custom_gallery",
        displayName = "Custom Gallery",
        voidColor = Color(0xFF070412),
        cardColor = Color(0xB8110B24),
        primaryAccent = Color(0xFFC4B5FD),
        secondaryAccent = Color(0xFF8B5CF6),
        highlightGlow = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF6F2FF),
        textSecondary = Color(0xFFD1C5EC)
    );

    companion object {
        fun fromId(id: String): VirgoThemePreset =
            entries.firstOrNull { it.id == id } ?: LAVENDER_HEART
    }
}

data class ActiveThemeVisuals(
    val preset: VirgoThemePreset = VirgoThemePreset.LAVENDER_HEART,
    val primaryAccent: Color = VirgoThemePreset.LAVENDER_HEART.primaryAccent,
    val secondaryAccent: Color = VirgoThemePreset.LAVENDER_HEART.secondaryAccent,
    val highlightGlow: Color = VirgoThemePreset.LAVENDER_HEART.highlightGlow,
    val textPrimary: Color = VirgoThemePreset.LAVENDER_HEART.textPrimary,
    val textSecondary: Color = VirgoThemePreset.LAVENDER_HEART.textSecondary,
    val cardColor: Color = VirgoThemePreset.LAVENDER_HEART.cardColor,
    val voidColor: Color = VirgoThemePreset.LAVENDER_HEART.voidColor,
    val customBgPath: String = "",
    val bgBrightness: Float = 0.55f,
    val bgBlurDp: Float = 8f
)

val LocalVirgoVisuals = compositionLocalOf { ActiveThemeVisuals() }

val AccentSwatches = listOf(
    0xFFC4B5FDL to "Lavender",
    0xFF38BDF8L to "Electric Blue",
    0xFFF472B6L to "Rose Heart",
    0xFFA855F7L to "Royal Violet",
    0xFF34D399L to "Neon Mint",
    0xFFFBBF24L to "Solar Gold"
)

val TextSwatches = listOf(
    0xFFF6F2FFL to "Soft White",
    0xFFFFFFFFL to "Pure White",
    0xFFE9D5FFL to "Pale Lavender",
    0xFFBAE6FDL to "Ice Blue",
    0xFFFCE7F3L to "Blush"
)
