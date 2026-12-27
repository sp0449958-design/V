package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VirgoSettings
import com.example.ui.components.VirgoGlassCard
import com.example.ui.theme.AccentSwatches
import com.example.ui.theme.LocalVirgoVisuals
import com.example.ui.theme.TextSwatches
import com.example.ui.theme.VirgoRose
import com.example.ui.theme.VirgoThemePreset
import com.example.viewmodel.VirgoViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun ThemeStudioCard(
    viewModel: VirgoViewModel,
    settings: VirgoSettings
) {
    val scope = rememberCoroutineScope()
    val visuals = LocalVirgoVisuals.current
    var themeName by remember { mutableStateOf("") }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importGalleryBackground(uri)
        }
    }

    VirgoGlassCard(
        borderColor = visuals.primaryAccent.copy(alpha = 0.42f),
        modifier = Modifier.testTag("theme_studio_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Palette, null, tint = visuals.primaryAccent)
                Text("Lavender Heart Theme Studio", style = MaterialTheme.typography.titleMedium, color = visuals.textPrimary)
            }
            IconButton(
                onClick = {
                    scope.launch { viewModel.settingsRepo.restoreDefaultTheme() }
                    viewModel.showMessage("Restored default Lavender Heart theme.")
                }
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Restore default theme", tint = visuals.highlightGlow)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(VirgoThemePreset.entries) { preset ->
                val active = settings.themePresetId == preset.id
                Surface(
                    onClick = { scope.launch { viewModel.settingsRepo.setThemePreset(preset.id) } },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) preset.secondaryAccent.copy(alpha = 0.35f) else visuals.voidColor.copy(alpha = 0.7f),
                    border = BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) preset.primaryAccent else Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(preset.primaryAccent)
                        )
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White else visuals.textSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Preview Thumbnail
        val hasCustomFile = settings.customBgPath.isNotBlank() && File(settings.customBgPath).exists()
        val previewModel: Any = if (hasCustomFile && settings.themePresetId == VirgoThemePreset.CUSTOM_GALLERY.id) {
            File(settings.customBgPath)
        } else R.drawable.img_virgo_backdrop_1798376418791

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(visuals.voidColor)
                .border(1.dp, visuals.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = previewModel,
                contentDescription = "Theme background preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (settings.themePresetId == VirgoThemePreset.CUSTOM_GALLERY.id && settings.bgBlurDp > 0.5f) {
                            Modifier.blur(settings.bgBlurDp.dp)
                        } else Modifier
                    )
                    .alpha(if (settings.themePresetId == VirgoThemePreset.CUSTOM_GALLERY.id) settings.bgBrightness else 0.72f)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "VIRGO AI Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = visuals.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    visuals.preset.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = visuals.primaryAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            colors = ButtonDefaults.buttonColors(containerColor = visuals.secondaryAccent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().testTag("pick_gallery_theme_button")
        ) {
            Icon(Icons.Filled.Image, null, Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Choose Gallery Background (Photo Picker)")
        }

        if (settings.themePresetId == VirgoThemePreset.CUSTOM_GALLERY.id) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("Background Brightness: ${String.format(Locale.US, "%.0f%%", settings.bgBrightness * 100)}", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
            Slider(
                value = settings.bgBrightness,
                onValueChange = { scope.launch { viewModel.settingsRepo.setBgBrightness(it) } },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(thumbColor = visuals.primaryAccent, activeTrackColor = visuals.secondaryAccent)
            )
            Text("Background Blur: ${settings.bgBlurDp.toInt()} dp", style = MaterialTheme.typography.labelSmall, color = visuals.textSecondary)
            Slider(
                value = settings.bgBlurDp,
                onValueChange = { scope.launch { viewModel.settingsRepo.setBgBlurDp(it) } },
                valueRange = 0f..22f,
                colors = SliderDefaults.colors(thumbColor = visuals.highlightGlow, activeTrackColor = visuals.primaryAccent)
            )
            Text("Accent Color", style = MaterialTheme.typography.labelSmall, color = visuals.primaryAccent)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentSwatches.forEach { (hex, _) ->
                    val selected = settings.customAccentHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                            .clickable { scope.launch { viewModel.settingsRepo.setCustomAccent(hex) } }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Text Color", style = MaterialTheme.typography.labelSmall, color = visuals.primaryAccent)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextSwatches.forEach { (hex, _) ->
                    val selected = settings.customTextHex == hex
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) visuals.primaryAccent else Color.DarkGray, CircleShape)
                            .clickable { scope.launch { viewModel.settingsRepo.setCustomTextColor(hex) } }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    label = { Text("Save theme as...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            viewModel.settingsRepo.saveNamedCustomTheme(themeName, settings)
                            themeName = ""
                            viewModel.showMessage("Custom theme saved!")
                        }
                    }
                ) { Text("Save", color = visuals.primaryAccent) }
            }
        }

        if (settings.savedThemes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text("Saved Custom Themes", style = MaterialTheme.typography.labelSmall, color = visuals.highlightGlow)
            Spacer(modifier = Modifier.height(6.dp))
            settings.savedThemes.forEach { saved ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(visuals.voidColor.copy(alpha = 0.55f))
                        .clickable { scope.launch { viewModel.settingsRepo.applySavedCustomTheme(saved) } }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(saved.accentHex)))
                        Text(saved.name, style = MaterialTheme.typography.bodySmall, color = visuals.textPrimary)
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                viewModel.settingsRepo.deleteSavedCustomTheme(saved.id, settings.savedThemes)
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete saved theme", tint = VirgoRose, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
