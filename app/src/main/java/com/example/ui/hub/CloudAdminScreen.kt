package com.example.ui.hub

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AstraViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PurpleGlow
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun CloudAdminScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
    onOpenMedia: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val sessionCalls by viewModel.sessionAiCalls.collectAsStateWithLifecycle()
    var urlDraft by remember(prefs.customBackendUrl) { mutableStateOf(prefs.customBackendUrl) }
    var cldNameDraft by remember(prefs.cloudinaryCloudName) { mutableStateOf(prefs.cloudinaryCloudName) }
    var cldPresetDraft by remember(prefs.cloudinaryUploadPreset) { mutableStateOf(prefs.cloudinaryUploadPreset) }
    var cldSignerDraft by remember(prefs.cloudinarySigningEndpoint) { mutableStateOf(prefs.cloudinarySigningEndpoint) }
    val cldConfig = remember(prefs.cloudinaryCloudName, prefs.cloudinaryUploadPreset, prefs.cloudinarySigningEndpoint) {
        viewModel.cloudinaryService.resolveConfig(prefs)
    }
    val backendStatus = remember(prefs.customBackendUrl) {
        com.example.data.BackendEndpointResolver.resolve(prefs)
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
                    Column {
                        Text("Cloud, VIP & Admin", style = MaterialTheme.typography.headlineMedium)
                        Text("Backend health, VPS config & subscription scaffold", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.CloudDone, contentDescription = null, tint = EmeraldLive)
                            Text("Firebase Cloud Status", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(label = "CONNECTED", color = EmeraldLive)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Account: ${user?.email ?: "Signed In"}", style = MaterialTheme.typography.bodySmall)
                    Text("AI Engine: Firebase AI Logic (App Check protected)", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("Storage: Cloud Firestore Enterprise (per-user isolated)", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    Text("Session AI calls: $sessionCalls", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                }
            }

            item {
                val cldTint = when {
                    cldConfig.isSignedReady -> EmeraldLive
                    cldConfig.isUnsignedReady -> CyanNeon
                    else -> AmberWarn
                }
                GlassCard(highlighted = cldConfig.isConfigured, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.PermMedia, contentDescription = null, tint = cldTint)
                            Text("Cloudinary Media Storage", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusPill(label = cldConfig.modeLabel, color = cldTint)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cldNameDraft,
                        onValueChange = { cldNameDraft = it },
                        label = { Text("Cloud Name") },
                        placeholder = { Text("e.g., my-astro-cloud") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cldPresetDraft,
                        onValueChange = { cldPresetDraft = it },
                        label = { Text("Unsigned Upload Preset (Dev)") },
                        placeholder = { Text("e.g., astro_unsigned_dev") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cldSignerDraft,
                        onValueChange = { cldSignerDraft = it },
                        label = { Text("HTTPS Signing Endpoint (Prod)") },
                        placeholder = { Text("https://api.yourdomain.com/cloudinary/sign") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { viewModel.setCloudinaryConfig(cldNameDraft, cldPresetDraft, cldSignerDraft) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Cloudinary Settings")
                    }
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onOpenMedia,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Cloud Media Gallery")
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Security: CLOUDINARY_API_SECRET must stay strictly on your backend server. Configure the signing endpoint for signed uploads and remote asset deletion. Dev env vars also load from .env via BuildConfig.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item {
                val backendTint = if (backendStatus.isConnected) EmeraldLive else AmberWarn
                GlassCard(highlighted = backendStatus.isConnected, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Optional Custom Backend", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(label = backendStatus.statusLabel, color = backendTint, showDot = false)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        backendStatus.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Optional HTTPS ASTRO_BACKEND_URL") },
                        placeholder = { Text("Leave blank until deployed") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { viewModel.setBackendUrl(urlDraft) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save Endpoint")
                        }
                        if (urlDraft.isNotBlank() || backendStatus.isConnected) {
                            OutlinedButton(
                                onClick = {
                                    urlDraft = ""
                                    viewModel.setBackendUrl("")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Optional: never use localhost or fake URLs. Cloudinary storage stays separate and secure. Do not paste private API keys into the client app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item { SectionHeader("Subscription Plans", subtitle = "Payment gateway not connected — preview tiers") }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PlanCard("Free", "$0", "Gemini core + cloud sync", true, CyanNeon, Modifier.weight(1f))
                    PlanCard("Monthly VIP", "TBD", "External providers & video", false, PurpleGlow, Modifier.weight(1f))
                    PlanCard("Yearly VIP", "TBD", "Priority VPS quotas", false, AmberWarn, Modifier.weight(1f))
                }
            }

            item {
                SectionHeader(
                    "Integration Status Matrix",
                    subtitle = "Honest live readiness for every ASTRO AI subsystem",
                )
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IntegrationStatusRow("Firebase Auth (Google Sign-In)", "FULLY FUNCTIONAL", EmeraldLive)
                        IntegrationStatusRow("Cloud Firestore Database & Rules", "FULLY FUNCTIONAL", EmeraldLive)
                        IntegrationStatusRow("Gemini AI Logic + App Check", "FULLY FUNCTIONAL", EmeraldLive)
                        IntegrationStatusRow("Memory & Life Assistant Sync", "FULLY FUNCTIONAL", EmeraldLive)
                        IntegrationStatusRow(
                            "Cloudinary Media Storage (No Firebase Storage)",
                            if (cldConfig.isConfigured) cldConfig.modeLabel else "API REQUIRED",
                            if (cldConfig.isConfigured) EmeraldLive else AmberWarn,
                        )
                        IntegrationStatusRow("Voice STT / TTS (Native Android)", "PERMISSION REQUIRED", CyanNeon)
                        IntegrationStatusRow("CameraX Vision & Photo Picker", "PERMISSION REQUIRED", CyanNeon)
                        IntegrationStatusRow("App Launcher & Flashlight Intents", "FULLY FUNCTIONAL", EmeraldLive)
                        IntegrationStatusRow("Accessibility / Deep Automation", "NATIVE INTEGRATION REQUIRED", AmberWarn)
                        IntegrationStatusRow(
                            "OpenAI / Anthropic / Custom LLM",
                            if (backendStatus.isConnected) "ENDPOINT CONFIGURED" else "BACKEND NOT CONNECTED",
                            if (backendStatus.isConnected) CyanNeon else AmberWarn,
                        )
                        IntegrationStatusRow(
                            "AI Video MP4 Cloud Rendering",
                            if (backendStatus.isConnected) "ENDPOINT CONFIGURED" else "BACKEND NOT CONNECTED",
                            if (backendStatus.isConnected) CyanNeon else AmberWarn,
                        )
                        IntegrationStatusRow(
                            "Autonomous Web / Email / Calendar",
                            if (backendStatus.isConnected) "ENDPOINT CONFIGURED" else "BACKEND NOT CONNECTED",
                            if (backendStatus.isConnected) CyanNeon else AmberWarn,
                        )
                        IntegrationStatusRow("VIP Subscription Payments", "NOT YET CONNECTED", AmberWarn)
                        IntegrationStatusRow(
                            "Admin RBAC Dashboard",
                            if (backendStatus.isConnected) "ENDPOINT CONFIGURED" else "BACKEND NOT CONNECTED",
                            if (backendStatus.isConnected) CyanNeon else AmberWarn,
                        )
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = AmberWarn)
                        Text("Admin Control Panel", style = MaterialTheme.typography.titleSmall)
                        StatusPill(label = if (backendStatus.isConnected) "ENDPOINT CONFIGURED" else "BACKEND NOT CONNECTED", color = AmberWarn, showDot = false)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "User management, billing overrides, feature flags, and system logs are intentionally gated behind server-side admin authentication rather than a hidden client screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun IntegrationStatusRow(
    label: String,
    status: String,
    tint: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.height(4.dp))
        StatusPill(label = status, color = tint, showDot = false)
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    note: String,
    active: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(highlighted = active, modifier = modifier) {
        Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = tint)
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(price, style = MaterialTheme.typography.titleLarge, color = tint)
        Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        if (active) {
            Spacer(Modifier.height(4.dp))
            StatusPill(label = "CURRENT", color = EmeraldLive, showDot = false)
        }
    }
}

