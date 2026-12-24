package com.example.ui.creator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AstraUiState
import com.example.data.VideoMode
import com.example.ui.AstraViewModel
import com.example.ui.components.AstraGlowButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PurpleGlow

@Composable
fun VideoCreatorScreen(
    viewModel: AstraViewModel,
    onOpenMedia: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val projectsState by viewModel.videoProjectsState.collectAsStateWithLifecycle()
    val generating by viewModel.videoGenerating.collectAsStateWithLifecycle()

    var selectedMode by remember { mutableStateOf(VideoMode.YOUTUBE_SHORTS) }
    var prompt by remember { mutableStateOf("") }
    var aspectRatio by remember { mutableStateOf("9:16") }
    var durationSec by remember { mutableFloatStateOf(45f) }
    var visualStyle by remember { mutableStateOf("Cinematic Sci-Fi") }
    var language by remember { mutableStateOf("English") }
    var voiceover by remember { mutableStateOf("Nova Warm") }
    var subtitlesEnabled by remember { mutableStateOf(true) }

    val projects = (projectsState as? AstraUiState.Success)?.data.orEmpty()
    val styles = listOf("Cinematic Sci-Fi", "Anime Neon", "Minimal Tech", "Documentary", "Cyberpunk")
    val languages = listOf("English", "Bangla", "Banglish")
    val aspects = listOf("9:16", "16:9", "1:1")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Studio Hero Banner
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, PurpleGlow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_video_studio),
                            contentDescription = "ASTRO Video Studio banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE8050A14), Color(0x66050A14)),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatusPill(label = "SCRIPT AI: LIVE • RENDER API: OFF", color = AmberWarn)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "ASTRO Video Studio",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                "Generate full scripts & storyboard timelines with Gemini",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6E3FF),
                            )
                        }
                    }
                }
            }

            // Creation Mode Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Creation Mode", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.shortLabel, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            // Configuration Card
            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Text("Video Blueprint", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text("Describe your video concept, hook, or story...") },
                        modifier = Modifier.fillMaxWidth().testTag("video_prompt_input"),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                    )

                    Spacer(Modifier.height(12.dp))
                    Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        aspects.forEach { ratio ->
                            FilterChip(
                                selected = aspectRatio == ratio,
                                onClick = { aspectRatio = ratio },
                                label = { Text(ratio) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("Visual Style", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        styles.forEach { st ->
                            FilterChip(
                                selected = visualStyle == st,
                                onClick = { visualStyle = st },
                                label = { Text(st) },
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        languages.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(lang) },
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Target Duration", style = MaterialTheme.typography.titleSmall)
                        Text("${durationSec.toInt()}s", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                    Slider(
                        value = durationSec,
                        onValueChange = { durationSec = it },
                        valueRange = 15f..180f,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Include Subtitles Plan", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = subtitlesEnabled, onCheckedChange = { subtitlesEnabled = it })
                    }

                    Spacer(Modifier.height(12.dp))
                    AstraGlowButton(
                        text = if (generating) "Generating Script & Scenes..." else "Generate Script & Storyboard",
                        icon = Icons.Outlined.AutoAwesome,
                        enabled = !generating && prompt.isNotBlank(),
                        onClick = {
                            viewModel.generateAndSaveVideoProject(
                                prompt = prompt,
                                mode = selectedMode,
                                aspectRatio = aspectRatio,
                                durationSec = durationSec.toInt(),
                                visualStyle = visualStyle,
                                language = language,
                                voiceover = voiceover,
                                subtitlesEnabled = subtitlesEnabled,
                            )
                            prompt = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("video_generate_button"),
                    )

                    if (generating) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Crafting scenes via Gemini AI Logic...", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        }
                    }
                }
            }

            // Honest Render Notice
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberWarn.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = AmberWarn)
                            Text(
                                "Video script & scene breakdown are generated live by Gemini and saved to Firestore. Final MP4 rendering requires connecting an external Text-to-Video API on a secure backend. Upload finished clips or thumbnails to Cloudinary anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenMedia,
                            modifier = Modifier.fillMaxWidth().testTag("video_open_media_gallery"),
                        ) {
                            Icon(Icons.Outlined.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Cloud Media Gallery")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Saved Video Projects",
                    subtitle = "${projects.size} ready for future rendering",
                )
            }

            if (projects.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.MovieCreation,
                        title = "No saved projects yet",
                        subtitle = "Generate your first AI script & storyboard timeline above.",
                    )
                }
            } else {
                items(projects, key = { it.id }) { proj ->
                    val scenes = proj.parsedScenes()
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(label = proj.aspectRatio, color = CyanNeon, showDot = false)
                                StatusPill(label = "${proj.durationSec}S", color = PurpleGlow, showDot = false)
                                StatusPill(label = "SCRIPT READY", color = EmeraldLive)
                            }
                            IconButton(onClick = { viewModel.deleteVideoProject(proj.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = cs.error)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(proj.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${proj.visualStyle} • ${proj.language} • ${scenes.size} scenes",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                        )
                        if (proj.script.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                proj.script,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                maxLines = 5,
                            )
                        }
                        if (scenes.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("SCENE TIMELINE", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                scenes.forEach { sc ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = cs.surfaceContainer,
                                        border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.6f)),
                                        modifier = Modifier.width(210.dp),
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text("Scene ${sc.sceneNumber}", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                                                Text("${sc.durationSec}s", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                            }
                                            Text(sc.narration, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                            Text("Cam: ${sc.cameraMove}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
