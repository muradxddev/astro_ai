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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.VioletCore

@Composable
fun HubScreen(
    onOpenMemory: () -> Unit,
    onOpenLife: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSoul: () -> Unit,
    onOpenMultiAi: () -> Unit,
    onOpenVision: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenCloud: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column {
                    Text("ASTRO Hub", style = MaterialTheme.typography.headlineMedium, color = cs.onBackground)
                    Text(
                        "Explore every intelligence, automation & cloud module",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            item {
                HubTile("ASTRO Memory", "Long-term facts, preferences & project context", Icons.Outlined.Memory, EmeraldLive, "CLOUD SYNC", onOpenMemory, "hub_memory")
            }
            item {
                HubTile("Personal Life Assistant", "Tasks, reminders, notes, habits & expenses", Icons.Outlined.CalendarMonth, CyanNeon, "LIVE", onOpenLife, "hub_life")
            }
            item {
                HubTile("ASTRO Vision", "Camera preview, Photo Picker & multimodal AI", Icons.Outlined.Visibility, ElectricBlue, "LIVE", onOpenVision, "hub_vision")
            }
            item {
                HubTile("Android Phone Control", "App launcher, flashlight & device telemetry", Icons.Outlined.PhoneAndroid, CyanNeon, "NATIVE", onOpenControl, "hub_control")
            }
            item {
                HubTile("ASTRO Soul & Avatars", "Nova, Orion, Neural Core & personality tuning", Icons.Outlined.Face, PurpleGlow, "ACTIVE", onOpenSoul, "hub_soul")
            }
            item {
                HubTile("Multi-AI Brain", "Gemini active; OpenAI, Claude & custom adapters", Icons.Outlined.Psychology, VioletCore, "1 / 4 LIVE", onOpenMultiAi, "hub_multi_ai")
            }
            item {
                HubTile("Cloud Media Gallery", "Cloudinary CDN uploads, avatars, AI images & videos", Icons.Outlined.PermMedia, CyanNeon, "CLOUDINARY", onOpenMedia, "hub_media")
            }
            item {
                HubTile("ASTRO Cloud, VIP & Status", "Integration matrix, VPS endpoint, plans & admin notice", Icons.Outlined.Cloud, AmberWarn, "READY", onOpenCloud, "hub_cloud")
            }
            item {
                HubTile("Settings & Privacy", "Theme, accent glow, font scale, voice & account", Icons.Outlined.Settings, cs.primary, "LOCAL", onOpenSettings, "hub_settings")
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    badge: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val cs = MaterialTheme.colorScheme
    GlassCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag(testTag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, contentDescription = title, tint = tint)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            StatusPill(label = badge, color = tint, showDot = false)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}
