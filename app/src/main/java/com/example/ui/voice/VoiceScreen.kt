package com.example.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AvatarPersona
import com.example.data.VoiceLanguage
import com.example.ui.AstraViewModel
import com.example.ui.components.AstraWaveform
import com.example.ui.components.GlassCard
import com.example.ui.components.NeuralOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VioletCore

@Composable
fun VoiceScreen(
    viewModel: AstraViewModel,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceEngine.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceEngine.isSpeaking.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.voiceEngine.rmsLevel.collectAsStateWithLifecycle()
    val sttAvailable by viewModel.voiceEngine.sttAvailable.collectAsStateWithLifecycle()
    val transcript by viewModel.voiceTranscript.collectAsStateWithLifecycle()
    val voiceReply by viewModel.voiceReply.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var typedInput by remember { mutableStateOf("") }

    val startVoice = {
        statusMessage = null
        viewModel.voiceEngine.startListening(
            language = prefs.voiceLanguage,
            onPartial = { viewModel.updateVoiceTranscript(it) },
            onFinal = { spoken ->
                viewModel.askVoiceAssistant(spoken)
            },
            onError = { statusMessage = it },
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasMicPermission = granted
        if (granted) startVoice()
        else statusMessage = "Microphone permission denied. You can still type below to hear ASTRO reply."
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.voiceEngine.stopListening()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "ASTRO Voice",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "${prefs.avatarPersona.displayName} • ${prefs.voiceLanguage.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                }
                StatusPill(
                    label = when {
                        isListening -> "LISTENING"
                        isGenerating -> "THINKING"
                        isSpeaking -> "SPEAKING"
                        sttAvailable -> "READY"
                        else -> "TEXT FALLBACK"
                    },
                    color = when {
                        isListening -> RoseAlert
                        isSpeaking -> EmeraldLive
                        isGenerating -> VioletCore
                        else -> CyanNeon
                    },
                )
            }

            // Language selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                VoiceLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = prefs.voiceLanguage == lang,
                        onClick = { viewModel.setVoiceLanguage(lang) },
                        label = { Text(lang.label, maxLines = 1) },
                        modifier = Modifier.testTag("voice_lang_${lang.name.lowercase()}"),
                    )
                }
            }

            // Avatar + Reactive Orb stage
            Box(
                modifier = Modifier.size(216.dp),
                contentAlignment = Alignment.Center,
            ) {
                NeuralOrb(
                    size = 216.dp,
                    active = isListening || isSpeaking || isGenerating,
                    intensity = if (isListening) rmsLevel else if (isSpeaking) 0.55f else 0f,
                )
                if (prefs.avatarPersona != AvatarPersona.CORE) {
                    val borderColor = if (isListening) RoseAlert else if (isSpeaking) EmeraldLive else CyanNeon
                    val avatarMod = Modifier
                        .size(154.dp)
                        .clip(CircleShape)
                        .border(width = 2.5.dp, color = borderColor, shape = CircleShape)
                    if (prefs.customAvatarUrl.isNotBlank()) {
                        AsyncImage(
                            model = prefs.customAvatarUrl,
                            contentDescription = "Custom Cloudinary AI avatar",
                            modifier = avatarMod,
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        val res = if (prefs.avatarPersona == AvatarPersona.NOVA) R.drawable.img_avatar_nova else R.drawable.img_avatar_orion
                        Image(
                            painter = painterResource(id = res),
                            contentDescription = "${prefs.avatarPersona.displayName} voice avatar",
                            modifier = avatarMod,
                            contentScale = ContentScale.Crop,
                        )
                    }
                }
            }

            // Animated Waveform
            AstraWaveform(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                active = isListening || isSpeaking || isGenerating,
                level = if (isListening) rmsLevel else 0.5f,
            )

            // Primary Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.size(56.dp),
                ) {
                    IconButton(
                        onClick = { viewModel.voiceEngine.stopSpeaking() },
                        modifier = Modifier.fillMaxSize().testTag("voice_interrupt_button"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = "Interrupt AI speech",
                            tint = if (isSpeaking) RoseAlert else cs.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isListening) RoseAlert else cs.primary,
                    modifier = Modifier.size(76.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (isListening) {
                                viewModel.voiceEngine.stopListening()
                            } else if (hasMicPermission) {
                                startVoice()
                            } else {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxSize().testTag("voice_mic_button"),
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Start voice conversation",
                            tint = Color(0xFF04070F),
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier.size(56.dp),
                ) {
                    IconButton(
                        onClick = { viewModel.setAutoSpeak(!prefs.autoSpeakResponses) },
                        modifier = Modifier.fillMaxSize().testTag("voice_mute_toggle"),
                    ) {
                        Icon(
                            imageVector = if (prefs.autoSpeakResponses) Icons.Outlined.Mic else Icons.Outlined.MicOff,
                            contentDescription = "Toggle auto-speak",
                            tint = if (prefs.autoSpeakResponses) EmeraldLive else cs.onSurfaceVariant,
                        )
                    }
                }
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.error,
                    textAlign = TextAlign.Center,
                )
            }

            // Transcript & Response Card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("TRANSCRIPT", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = transcript.ifBlank { "Tap the microphone and speak in English, Bangla, or Banglish." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (transcript.isBlank()) cs.onSurfaceVariant else cs.onSurface,
                )
                if (voiceReply.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text("ASTRO RESPONSE", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = voiceReply,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                    )
                }
            }

            // Type-to-speak input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = typedInput,
                    onValueChange = { typedInput = it },
                    placeholder = { Text("Or type prompt to speak aloud...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("voice_type_input"),
                    shape = RoundedCornerShape(16.dp),
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.primary,
                    modifier = Modifier.size(52.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (typedInput.isNotBlank()) {
                                viewModel.askVoiceAssistant(typedInput)
                                typedInput = ""
                            }
                        },
                        modifier = Modifier.fillMaxSize().testTag("voice_send_typed"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send voice prompt", tint = Color(0xFF04070F))
                    }
                }
            }

            // Voice speed slider
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Speech Speed", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${String.format("%.1f", prefs.voiceSpeed)}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = prefs.voiceSpeed,
                    onValueChange = { viewModel.setVoiceSpeed(it) },
                    valueRange = 0.6f..1.6f,
                )
                Text(
                    text = "Uses Android on-device SpeechRecognizer & TextToSpeech. External neural lip-sync voice streaming requires a separate backend adapter.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
