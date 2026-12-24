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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.AstraViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@Composable
fun AndroidControlScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val telemetry = remember { viewModel.controlService.readTelemetry() }
    var search by remember { mutableStateOf("") }
    var torchOn by remember { mutableStateOf(false) }

    val apps = viewModel.controlService.quickApps.filter {
        search.isBlank() || it.label.contains(search, true) || it.category.contains(search, true)
    }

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
                        Text("Android Control", style = MaterialTheme.typography.headlineMedium)
                        Text("Real native intents, flashlight & device status", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            // Telemetry card
            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, tint = cs.primary)
                            Column {
                                Text("${telemetry.manufacturer} ${telemetry.model}", style = MaterialTheme.typography.titleMedium)
                                Text("Android ${telemetry.androidVersion} (API ${telemetry.sdkInt})", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = EmeraldLive)
                            Text(
                                text = if (telemetry.batteryPercent >= 0) "${telemetry.batteryPercent}%" else "N/A",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldLive,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                if (torchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                                contentDescription = null,
                                tint = if (torchOn) AmberWarn else cs.onSurfaceVariant,
                            )
                            Text("Flashlight Toggle", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(
                            checked = torchOn,
                            onCheckedChange = { enable ->
                                viewModel.controlService.setFlashlight(enable)
                                    .onSuccess {
                                        torchOn = enable
                                        viewModel.showBanner(it)
                                    }
                                    .onFailure {
                                        viewModel.showBanner(it.localizedMessage ?: "Flashlight unavailable.")
                                    }
                            },
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search apps & system actions...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { SectionHeader("App & Intent Launcher", subtitle = "Safe non-root Android intents") }

            items(apps, key = { it.id }) { target ->
                GlassCard(
                    onClick = {
                        viewModel.controlService.launchTarget(target)
                            .onSuccess { viewModel.showBanner(it) }
                            .onFailure { viewModel.showBanner(it.localizedMessage ?: "Could not launch ${target.label}") }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(target.label, style = MaterialTheme.typography.titleSmall)
                            Text(target.category, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(label = "LAUNCH", color = CyanNeon, showDot = false)
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open ${target.label}", tint = cs.primary)
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Accessibility & Deep Automation", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cross-app UI tapping requires an explicit Android AccessibilityService enabled by the user in Settings. Root access is never required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
