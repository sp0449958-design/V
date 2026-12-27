package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalVirgoVisuals
import com.example.ui.theme.VirgoCyanGlow
import com.example.ui.theme.VirgoEmerald
import com.example.ui.theme.VirgoLavender
import com.example.ui.theme.VirgoRose
import com.example.ui.theme.VirgoThemePreset
import com.example.ui.theme.VirgoViolet
import com.example.viewmodel.OrbState
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VirgoBackdrop(modifier: Modifier = Modifier) {
    val visuals = LocalVirgoVisuals.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_virgo_backdrop_1798376418791)
    } else null

    val hasCustomPhoto = visuals.preset == VirgoThemePreset.CUSTOM_GALLERY &&
        visuals.customBgPath.isNotBlank() &&
        File(visuals.customBgPath).exists()

    val model: Any = if (hasCustomPhoto) File(visuals.customBgPath) else R.drawable.img_virgo_backdrop_1798376418791

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(visuals.voidColor)
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasCustomPhoto && visuals.bgBlurDp > 0.5f) Modifier.blur(visuals.bgBlurDp.dp) else Modifier
                )
                .alpha(if (hasCustomPhoto) visuals.bgBrightness.coerceIn(0.15f, 1f) else 0.72f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            visuals.voidColor.copy(alpha = if (hasCustomPhoto) (1f - visuals.bgBrightness) * 0.65f + 0.12f else 0.25f),
                            visuals.secondaryAccent.copy(alpha = if (hasCustomPhoto) 0.12f else 0.10f),
                            visuals.voidColor.copy(alpha = if (hasCustomPhoto) 0.72f else 0.86f)
                        )
                    )
                )
        )
    }
}

@Composable
fun VirgoGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val visuals = LocalVirgoVisuals.current
    val resolvedBorder = borderColor ?: visuals.primaryAccent.copy(alpha = 0.28f)
    val resolvedBg = backgroundColor ?: visuals.cardColor
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = resolvedBg,
        border = BorderStroke(1.dp, resolvedBorder),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

private fun buildHeartPath(center: Offset, scale: Float): Path {
    // Classic smooth symmetrical heart path centered at `center`
    val cx = center.x
    val cy = center.y + scale * 0.08f
    return Path().apply {
        moveTo(cx, cy + scale * 0.78f)
        cubicTo(
            cx - scale * 1.15f, cy + scale * 0.12f,
            cx - scale * 1.05f, cy - scale * 0.82f,
            cx, cy - scale * 0.28f
        )
        cubicTo(
            cx + scale * 1.05f, cy - scale * 0.82f,
            cx + scale * 1.15f, cy + scale * 0.12f,
            cx, cy + scale * 0.78f
        )
        close()
    }
}

@Composable
fun VirgoOrb(
    state: OrbState,
    amplitude: Float = 0f,
    size: Dp = 212.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalVirgoVisuals.current
    val transition = rememberInfiniteTransition(label = "virgo_heart_orb")
    val spinDuration = when (state) {
        OrbState.THINKING -> 2400
        OrbState.LISTENING -> 3800
        OrbState.SPEAKING -> 3400
        OrbState.ERROR -> 6500
        OrbState.IDLE -> 8600
    }
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(spinDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_orb_rotation"
    )
    val heartbeat by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (state) {
                    OrbState.LISTENING -> 600
                    OrbState.SPEAKING -> 520
                    OrbState.THINKING -> 820
                    else -> 1650
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_orb_beat"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = amplitude.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "heart_orb_amp"
    )

    val primaryColor = when (state) {
        OrbState.ERROR -> VirgoRose
        OrbState.SPEAKING -> VirgoEmerald
        OrbState.LISTENING -> visuals.highlightGlow
        OrbState.THINKING -> visuals.secondaryAccent
        OrbState.IDLE -> visuals.primaryAccent
    }
    val secondaryColor = when (state) {
        OrbState.ERROR -> Color(0xFF9F1239)
        OrbState.SPEAKING -> visuals.highlightGlow
        OrbState.LISTENING -> visuals.primaryAccent
        OrbState.THINKING -> visuals.highlightGlow
        OrbState.IDLE -> visuals.secondaryAccent
    }

    val desc = when (state) {
        OrbState.IDLE -> "VIRGO AI lavender heart orb, idle. Tap to speak."
        OrbState.LISTENING -> "VIRGO AI heart orb, listening to your voice."
        OrbState.THINKING -> "VIRGO AI heart orb, thinking."
        OrbState.SPEAKING -> "VIRGO AI heart orb, speaking."
        OrbState.ERROR -> "VIRGO AI heart orb, error state. Tap to retry."
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc }
            .clip(CircleShape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseScale = this.size.minDimension * 0.27f
            val dynamicScale = baseScale * (heartbeat + if (state == OrbState.LISTENING) smoothAmp * 0.16f else 0f)

            // Soft radiant lavender-electric ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.46f),
                        secondaryColor.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = this.size.minDimension * 0.50f
                ),
                radius = this.size.minDimension * 0.50f,
                center = center
            )

            // Holographic orbital rings sweeping around the heart
            val ringAngles = listOf(24f, -32f, 75f)
            ringAngles.forEachIndexed { idx, tilt ->
                val ringColor = if (idx % 2 == 0) primaryColor else secondaryColor
                val speedMult = if (idx == 1) -1.25f else if (idx == 2) 0.75f else 1f
                rotate(degrees = tilt + rotation * speedMult, pivot = center) {
                    val rx = this.size.minDimension * (0.43f - idx * 0.035f) * (1f + smoothAmp * 0.05f)
                    val ry = rx * (0.40f + idx * 0.08f)
                    drawOval(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                ringColor.copy(alpha = 0.88f),
                                Color.White.copy(alpha = 0.72f),
                                secondaryColor.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        topLeft = Offset(center.x - rx, center.y - ry),
                        size = Size(rx * 2f, ry * 2f),
                        style = Stroke(width = (3.4f - idx * 0.6f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Orbiting starlight particles
            for (i in 0 until 8) {
                val angleRad = ((rotation * (if (i % 2 == 0) 1f else -1f) + i * 45f) * PI / 180.0)
                val orbitR = baseScale * (1.50f + (i % 3) * 0.14f)
                val px = center.x + (cos(angleRad) * orbitR).toFloat()
                val py = center.y + (sin(angleRad) * orbitR * 0.74f).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) Color.White else primaryColor,
                    radius = (1.8f + (i % 3) * 1.1f).dp.toPx(),
                    center = Offset(px, py),
                    alpha = 0.82f
                )
            }

            // Outer translucent crystalline heart shell
            val outerHeart = buildHeartPath(center, dynamicScale * 1.24f)
            drawPath(
                path = outerHeart,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.48f),
                        secondaryColor.copy(alpha = 0.35f),
                        visuals.highlightGlow.copy(alpha = 0.38f)
                    ),
                    start = Offset(center.x - dynamicScale, center.y - dynamicScale),
                    end = Offset(center.x + dynamicScale, center.y + dynamicScale)
                )
            )
            drawPath(
                path = outerHeart,
                color = Color.White.copy(alpha = 0.42f),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Main luminous holographic heart core
            val coreHeart = buildHeartPath(center, dynamicScale * 0.96f)
            drawPath(
                path = coreHeart,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        primaryColor.copy(alpha = 0.92f),
                        secondaryColor.copy(alpha = 0.88f),
                        visuals.highlightGlow.copy(alpha = 0.72f)
                    ),
                    center = Offset(center.x - dynamicScale * 0.22f, center.y - dynamicScale * 0.25f),
                    radius = dynamicScale * 1.65f
                )
            )
            drawPath(
                path = coreHeart,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Inner glowing heart highlight
            val innerHeart = buildHeartPath(Offset(center.x, center.y - dynamicScale * 0.08f), dynamicScale * 0.44f)
            drawPath(
                path = innerHeart,
                color = Color.White.copy(alpha = 0.42f)
            )

            // Glossy droplet highlights on upper lobes
            drawCircle(
                color = Color.White.copy(alpha = 0.68f),
                radius = dynamicScale * 0.14f,
                center = Offset(center.x - dynamicScale * 0.42f, center.y - dynamicScale * 0.28f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = dynamicScale * 0.09f,
                center = Offset(center.x + dynamicScale * 0.40f, center.y - dynamicScale * 0.26f)
            )
        }
    }
}

@Composable
fun VoiceWaveform(
    isActive: Boolean,
    amplitude: Float,
    color: Color? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalVirgoVisuals.current
    val resolvedColor = color ?: visuals.primaryAccent
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val bars = 18

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        val step = size.width / bars
        val barWidth = step * 0.48f
        val midY = size.height / 2f
        val ampBoost = if (isActive) (0.35f + amplitude * 0.65f) else 0.14f

        for (i in 0 until bars) {
            val distFromCenter = kotlin.math.abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f)
            val envelope = 1f - distFromCenter * 0.62f
            val wave = ((sin(phase + i * 0.58f) + 1f) / 2f)
            val h = (size.height * (0.14f + 0.80f * wave * ampBoost * envelope)).coerceAtLeast(4.dp.toPx())
            val x = i * step + (step - barWidth) / 2f
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(visuals.secondaryAccent, resolvedColor, visuals.highlightGlow)
                ),
                start = Offset(x + barWidth / 2f, midY - h / 2f),
                end = Offset(x + barWidth / 2f, midY + h / 2f),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun VirgoStatusPill(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val visuals = LocalVirgoVisuals.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(visuals.voidColor.copy(alpha = 0.78f))
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = visuals.textPrimary
        )
    }
}

@Composable
fun VirgoStartupSplash(visible: Boolean) {
    val visuals = LocalVirgoVisuals.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(250)),
        exit = fadeOut(tween(500))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(visuals.voidColor),
            contentAlignment = Alignment.Center
        ) {
            VirgoBackdrop()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                VirgoOrb(
                    state = OrbState.THINKING,
                    size = 205.dp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "VIRGO AI",
                    style = MaterialTheme.typography.displayLarge.copy(
                        letterSpacing = 6.sp,
                        brush = Brush.linearGradient(listOf(visuals.primaryAccent, visuals.highlightGlow))
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your World, Your Voice, Your Assistant.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = visuals.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun VirgoMarkdownText(
    markdown: String,
    color: Color? = null,
    modifier: Modifier = Modifier
) {
    val visuals = LocalVirgoVisuals.current
    val textColor = color ?: visuals.textPrimary
    val lines = markdown.split("\n")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        var inCodeBlock = false
        val codeBuffer = StringBuilder()

        for (rawLine in lines) {
            val line = rawLine.trimEnd()
            if (line.trimStart().startsWith("```")) {
                if (inCodeBlock) {
                    Surface(
                        color = Color(0xFF040917),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, visuals.highlightGlow.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = codeBuffer.toString().trimEnd(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = visuals.highlightGlow,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    codeBuffer.clear()
                    inCodeBlock = false
                } else {
                    inCodeBlock = true
                }
                continue
            }
            if (inCodeBlock) {
                codeBuffer.appendLine(rawLine)
                continue
            }

            when {
                line.startsWith("### ") -> {
                    Text(
                        text = line.removePrefix("### "),
                        style = MaterialTheme.typography.titleSmall,
                        color = visuals.primaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                line.startsWith("## ") || line.startsWith("# ") -> {
                    Text(
                        text = line.replace(Regex("^#+\\s*"), ""),
                        style = MaterialTheme.typography.titleMedium,
                        color = visuals.primaryAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = visuals.secondaryAccent, fontWeight = FontWeight.Bold)
                        Text(
                            text = parseInlineMarkdown(line.trimStart().drop(2), visuals.highlightGlow),
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor
                        )
                    }
                }
                line.isBlank() -> Spacer(modifier = Modifier.height(2.dp))
                else -> {
                    Text(
                        text = parseInlineMarkdown(line, visuals.highlightGlow),
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(input: String, codeColor: Color) = buildAnnotatedString {
    var i = 0
    while (i < input.length) {
        when {
            input.startsWith("**", i) -> {
                val end = input.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                        append(input.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(input[i]); i++
                }
            }
            input.startsWith("`", i) -> {
                val end = input.indexOf("`", i + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFamily,
                            color = codeColor,
                            background = Color(0xFF0B1A36)
                        )
                    ) {
                        append(" ${input.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(input[i]); i++
                }
            }
            input.startsWith("*", i) && !input.startsWith("* ", i) -> {
                val end = input.indexOf("*", i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(input[i]); i++
                }
            }
            else -> {
                append(input[i])
                i++
            }
        }
    }
}
