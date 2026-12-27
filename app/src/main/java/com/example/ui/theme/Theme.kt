package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val VirgoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VirgoTheme(
    visuals: ActiveThemeVisuals = ActiveThemeVisuals(),
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = visuals.primaryAccent,
        onPrimary = visuals.voidColor,
        primaryContainer = visuals.secondaryAccent.copy(alpha = 0.35f),
        onPrimaryContainer = visuals.primaryAccent,
        secondary = visuals.secondaryAccent,
        onSecondary = Color.White,
        secondaryContainer = visuals.secondaryAccent.copy(alpha = 0.28f),
        onSecondaryContainer = visuals.primaryAccent,
        tertiary = VirgoEmerald,
        onTertiary = visuals.voidColor,
        background = visuals.voidColor,
        onBackground = visuals.textPrimary,
        surface = visuals.voidColor,
        onSurface = visuals.textPrimary,
        surfaceVariant = visuals.cardColor,
        onSurfaceVariant = visuals.textSecondary,
        outline = visuals.primaryAccent.copy(alpha = 0.32f),
        outlineVariant = Color(0x22FFFFFF),
        error = VirgoRose,
        onError = visuals.voidColor
    )

    CompositionLocalProvider(LocalVirgoVisuals provides visuals) {
        MaterialTheme(
            colorScheme = scheme,
            typography = VirgoTypography,
            shapes = VirgoShapes,
            content = content
        )
    }
}
