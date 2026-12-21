package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalAstraVisualConfig
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AstraAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val visual = LocalAstraVisualConfig.current
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val glowAlpha = if (visual.isDark) 0.16f else 0.08f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cs.primary.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.9f,
                ),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.width * 0.9f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cs.secondary.copy(alpha = glowAlpha * 0.9f), Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.88f),
                    radius = size.width * 0.85f,
                ),
                center = Offset(size.width * 0.1f, size.height * 0.88f),
                radius = size.width * 0.85f,
            )
        }
        content()
    }
}

@Composable
fun NeuralOrb(
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    active: Boolean = false,
    intensity: Float = 0f,
    label: String? = null,
) {
    val visual = LocalAstraVisualConfig.current
    val cs = MaterialTheme.colorScheme
    val animate = visual.animationsEnabled

    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val spin by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (active) 5500 else 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "spin",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val pulse by if (animate) {
        infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = if (active) 1.09f else 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (active) 950 else 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    }

    val effectivePulse = pulse + (intensity.coerceIn(0f, 1f) * 0.1f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseR = this.size.minDimension / 2f

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cs.primary.copy(alpha = if (active) 0.40f else 0.22f),
                        cs.secondary.copy(alpha = if (active) 0.22f else 0.10f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = baseR * effectivePulse.coerceAtMost(1.15f),
                ),
                center = c,
                radius = baseR,
            )

            // Outer orbital ring
            rotate(degrees = spin, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            cs.primary.copy(alpha = 0.85f),
                            cs.secondary.copy(alpha = 0.7f),
                            Color.Transparent,
                        ),
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(c.x - baseR * 0.78f, c.y - baseR * 0.78f),
                    size = Size(baseR * 1.56f, baseR * 1.56f),
                    style = Stroke(width = baseR * 0.032f, cap = StrokeCap.Round),
                )
            }

            // Counter-rotating inner orbital ring
            rotate(degrees = -spin * 1.35f, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            cs.tertiary.copy(alpha = 0.85f),
                            cs.primary.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                    ),
                    startAngle = 35f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(c.x - baseR * 0.62f, c.y - baseR * 0.62f),
                    size = Size(baseR * 1.24f, baseR * 1.24f),
                    style = Stroke(width = baseR * 0.025f, cap = StrokeCap.Round),
                )
            }

            // Glowing neural core sphere
            val coreR = baseR * 0.44f * (0.94f + (effectivePulse - 0.92f) * 0.4f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.95f),
                        cs.primary,
                        cs.secondary.copy(alpha = 0.85f),
                        Color(0xFF0A1229),
                    ),
                    center = Offset(c.x - coreR * 0.22f, c.y - coreR * 0.22f),
                    radius = coreR * 1.25f,
                ),
                radius = coreR,
                center = c,
            )

            // Crisp specular ring
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = coreR * 0.98f,
                center = c,
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun AstraWaveform(
    modifier: Modifier = Modifier,
    active: Boolean,
    level: Float = 0.35f,
    barCount: Int = 22,
) {
    val visual = LocalAstraVisualConfig.current
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by if (visual.animationsEnabled) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(if (active) 900 else 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "phase",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Canvas(modifier = modifier.height(44.dp)) {
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.52f).coerceAtLeast(3.dp.toPx())
        val midY = size.height / 2f
        val amp = if (active) (0.35f + level.coerceIn(0f, 1f) * 0.65f) else 0.14f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount.toFloat()
            val envelope = sin(norm * PI).toFloat()
            val wave = ((sin(phase + i * 0.55f) + 1f) / 2f)
            val h = (size.height * 0.12f) + (size.height * 0.78f * envelope * amp * (0.35f + 0.65f * wave))
            val left = i * spacing + (spacing - barWidth) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(cs.primary, cs.secondary),
                    startY = midY - h / 2f,
                    endY = midY + h / 2f,
                ),
                topLeft = Offset(left, midY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val visual = LocalAstraVisualConfig.current
    val shape = RoundedCornerShape(20.dp)
    val borderColor = if (highlighted) cs.primary.copy(alpha = 0.55f) else cs.outline.copy(alpha = if (visual.isDark) 0.7f else 0.85f)
    val bgColor = if (visual.isDark) cs.surfaceContainerHigh.copy(alpha = 0.78f) else cs.surface.copy(alpha = 0.94f)

    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier,
            ),
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (highlighted) 1.2.dp else 1.dp, borderColor),
        tonalElevation = if (visual.isDark) 2.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color = EmeraldLive,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun QuickShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val visual = LocalAstraVisualConfig.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (visual.isDark) cs.surfaceContainerHigh.copy(alpha = 0.72f) else cs.surface,
        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f))
                    .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun AstraGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.horizontalGradient(listOf(cs.primary, cs.tertiary, cs.secondary))
                } else {
                    Brush.horizontalGradient(
                        listOf(cs.surfaceContainerHighest, cs.surfaceContainerHighest),
                    )
                },
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) Color(0xFF04070F) else cs.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color(0xFF04070F) else cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AstraMarkdownContent(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val parts = text.split("```")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEachIndexed { index, raw ->
            if (index % 2 == 1) {
                val lines = raw.trimStart('\n').lines()
                val firstLine = lines.firstOrNull()?.trim().orEmpty()
                val hasLang = firstLine.isNotEmpty() && firstLine.length <= 16 && firstLine.all { it.isLetterOrDigit() || it == '+' || it == '#' }
                val lang = if (hasLang) firstLine else "code"
                val codeBody = if (hasLang) lines.drop(1).joinToString("\n") else lines.joinToString("\n")
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF050A14),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = lang.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = codeBody.trimEnd(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFFD8E6FF),
                        )
                    }
                }
            } else {
                val trimmed = raw.trim()
                if (trimmed.isNotEmpty()) {
                    Text(
                        text = formatInlineMarkdown(trimmed, cs.primary),
                        style = MaterialTheme.typography.bodyLarge,
                        color = color,
                    )
                }
            }
        }
    }
}

private fun formatInlineMarkdown(input: String, accentColor: Color): AnnotatedString =
    buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(input.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                input[i] == '`' -> {
                    val end = input.indexOf('`', i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFamily,
                                color = accentColor,
                                fontSize = 13.sp,
                            ),
                        ) {
                            append(input.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append('`')
                        i += 1
                    }
                }
                else -> {
                    append(input[i])
                    i += 1
                }
            }
        }
    }

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = cs.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                AstraGlowButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}
