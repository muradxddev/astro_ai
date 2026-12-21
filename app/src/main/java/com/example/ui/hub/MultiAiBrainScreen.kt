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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MultiAiRegistry
import com.example.ui.AstraViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@Composable
fun MultiAiBrainScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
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
                        Text("Multi-AI Brain", style = MaterialTheme.typography.headlineMedium)
                        Text("Provider abstraction & intelligent failover routing", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Psychology, contentDescription = null, tint = cs.primary)
                        Text("Active Routing Policy", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Primary: gemini-4-hydrogen (LOW / MEDIUM thinking, 25s timeout)\nFallback: gemini-3.5-flash-lite (MINIMAL thinking, 35s timeout)",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Failover triggers automatically on timeouts, 429 rate limits, or transient 503 overload errors.",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item { SectionHeader("Provider Adapters", subtitle = "No API keys are ever stored in client source code") }

            items(MultiAiRegistry.providers, key = { it.id }) { provider ->
                val isPrimary = prefs.primaryProviderId == provider.id
                GlassCard(
                    highlighted = provider.connected,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.name, style = MaterialTheme.typography.titleSmall)
                            Text(provider.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        StatusPill(
                            label = provider.statusLabel,
                            color = if (provider.connected) EmeraldLive else AmberWarn,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        provider.models.forEach { m ->
                            StatusPill(label = m, color = CyanNeon, showDot = false)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(provider.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    if (provider.connected) {
                        Spacer(Modifier.height(6.dp))
                        FilterChip(
                            selected = isPrimary,
                            onClick = { viewModel.setRouting(provider.id, "gemini_flash_lite") },
                            label = { Text(if (isPrimary) "Primary Active" else "Set Primary") },
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
