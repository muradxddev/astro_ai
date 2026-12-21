package com.example.ui.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AvatarPersona
import com.example.data.PersonalityStyle
import com.example.ui.AstraViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeuralOrb
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@Composable
fun SoulAvatarScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
    onOpenMedia: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("ASTRO Soul", style = MaterialTheme.typography.headlineMedium)
                        Text("Customize avatar presence & personality", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            item { SectionHeader("Custom Cloudinary Avatar") }

            item {
                GlassCard(highlighted = prefs.customAvatarUrl.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (prefs.customAvatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = prefs.customAvatarUrl,
                                contentDescription = "Custom Cloudinary AI avatar",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, EmeraldLive, CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = CyanNeon, modifier = Modifier.size(36.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (prefs.customAvatarUrl.isNotBlank()) "Custom Avatar Active" else "Use Your Own Avatar",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                if (prefs.customAvatarUrl.isNotBlank()) {
                                    "Overrides Nova/Orion on Home & Voice screens."
                                } else {
                                    "Upload an avatar image to Cloudinary or pick from your Cloud Media Gallery."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenMedia, modifier = Modifier.weight(1f)) {
                            Text("Upload / Pick from Gallery", maxLines = 1)
                        }
                        if (prefs.customAvatarUrl.isNotBlank()) {
                            TextButton(onClick = { viewModel.setCustomAvatarUrl("") }) {
                                Text("Clear", color = cs.error)
                            }
                        }
                    }
                }
            }

            item { SectionHeader("Select Avatar Persona") }

            items(AvatarPersona.entries) { persona ->
                val selected = prefs.avatarPersona == persona
                GlassCard(
                    highlighted = selected,
                    onClick = { viewModel.setAvatar(persona) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        when (persona) {
                            AvatarPersona.NOVA -> Image(
                                painter = painterResource(R.drawable.img_avatar_nova),
                                contentDescription = "Nova avatar",
                                modifier = Modifier.size(68.dp).clip(CircleShape).border(if (selected) 2.dp else 1.dp, if (selected) cs.primary else cs.outline, CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                            AvatarPersona.ORION -> Image(
                                painter = painterResource(R.drawable.img_avatar_orion),
                                contentDescription = "Orion avatar",
                                modifier = Modifier.size(68.dp).clip(CircleShape).border(if (selected) 2.dp else 1.dp, if (selected) cs.primary else cs.outline, CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                            AvatarPersona.CORE -> NeuralOrb(size = 68.dp, active = selected)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(persona.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(persona.roleLabel, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            Spacer(Modifier.height(2.dp))
                            Text(persona.description, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = EmeraldLive)
                        }
                    }
                }
            }

            item { SectionHeader("Assistant Personality", subtitle = "Applied directly to Gemini system directives") }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersonalityStyle.entries.forEach { style ->
                            val selected = prefs.personality == style
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.label, style = MaterialTheme.typography.titleSmall, color = if (selected) cs.primary else cs.onSurface)
                                    Text(style.promptDirective, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.setPersonality(style) },
                                    label = { Text(if (selected) "Active" else "Select") },
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(label = "ROADMAP", color = CyanNeon, showDot = false)
                        Text("3D Lip-Sync & Mood Rigging", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Future releases can plug Live2D / VRM animated rigs and real-time phoneme lip-sync into the VoiceScreen avatar container without rewriting core logic.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
