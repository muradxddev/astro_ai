package com.example.ui.hub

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.VoiceLanguage
import com.example.ui.AstraViewModel
import com.example.ui.auth.signOutAstra
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AstraAccent
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun SettingsScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val cldConfig = remember(prefs.cloudinaryCloudName, prefs.cloudinaryUploadPreset, prefs.cloudinarySigningEndpoint) {
        viewModel.cloudinaryService.resolveConfig(prefs)
    }
    val user = Firebase.auth.currentUser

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
                    Text("Settings & Privacy", style = MaterialTheme.typography.headlineMedium)
                }
            }

            item { SectionHeader("Appearance") }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Dark Obsidian Mode", style = MaterialTheme.typography.titleSmall)
                            Text("Recommended for futuristic neon contrast", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = prefs.darkMode, onCheckedChange = { viewModel.setDarkMode(it) })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AstraAccent.entries.forEach { acc ->
                            FilterChip(
                                selected = prefs.accent == acc,
                                onClick = { viewModel.setAccent(acc) },
                                label = { Text(acc.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Orb & Waveform Animations", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = prefs.animationsEnabled, onCheckedChange = { viewModel.setAnimations(it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Font Scale", style = MaterialTheme.typography.titleSmall)
                        Text("${(prefs.fontScaleMultiplier * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                    }
                    Slider(
                        value = prefs.fontScaleMultiplier,
                        onValueChange = { viewModel.setFontScale(it) },
                        valueRange = 0.85f..1.25f,
                    )
                }
            }

            item { SectionHeader("Voice & Language") }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoiceLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.voiceLanguage == lang,
                                onClick = { viewModel.setVoiceLanguage(lang) },
                                label = { Text(lang.label) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Auto-Speak AI Replies", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = prefs.autoSpeakResponses, onCheckedChange = { viewModel.setAutoSpeak(it) })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Inject Non-Private Memories", style = MaterialTheme.typography.titleSmall)
                        Switch(checked = prefs.memoryContextEnabled, onCheckedChange = { viewModel.setMemoryContext(it) })
                    }
                }
            }

            item { SectionHeader("Feature Connection Status") }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusRow("Gemini AI Chat & Vision", "LIVE", EmeraldLive)
                        StatusRow("Cloud Firestore & Google Auth", "LIVE", EmeraldLive)
                        StatusRow(
                            "Cloudinary Media Storage",
                            cldConfig.modeLabel,
                            when {
                                cldConfig.isSignedReady -> EmeraldLive
                                cldConfig.isUnsignedReady -> CyanNeon
                                else -> AmberWarn
                            },
                        )
                        val backendStatus = remember(prefs.customBackendUrl) {
                            com.example.data.BackendEndpointResolver.resolve(prefs)
                        }
                        val backendTint = if (backendStatus.isConnected) CyanNeon else AmberWarn
                        StatusRow("On-Device Voice (STT / TTS)", "NATIVE", EmeraldLive)
                        StatusRow("Android Intents & Flashlight", "NATIVE", EmeraldLive)
                        StatusRow("Video Script & Storyboard AI", "LIVE", EmeraldLive)
                        StatusRow("Custom Backend (Optional)", backendStatus.statusLabel, backendTint)
                        StatusRow("Video MP4 Cloud Rendering", backendStatus.statusLabel, backendTint)
                        StatusRow("OpenAI / Claude / Custom LLM", backendStatus.statusLabel, backendTint)
                        StatusRow("VIP Payment Gateway", "NOT YET CONNECTED", AmberWarn)
                    }
                }
            }

            item { SectionHeader("Account") }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(user?.displayName ?: "ASTRO User", style = MaterialTheme.typography.titleMedium)
                    Text(user?.email ?: "", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            signOutAstra(credentialManager, scope, onSignedOut)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = cs.error.copy(alpha = 0.16f), contentColor = cs.error),
                        modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                        Spacer(Modifier.widthIn(min = 8.dp))
                        Text("Sign Out")
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun StatusRow(label: String, status: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        StatusPill(label = status, color = color, showDot = false)
    }
}
