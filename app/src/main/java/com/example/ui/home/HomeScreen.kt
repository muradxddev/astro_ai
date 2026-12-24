package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AgentStatus
import com.example.data.AstraUiState
import com.example.data.AvatarPersona
import com.example.ui.AstraViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.NeuralOrb
import com.example.ui.components.QuickShortcutTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.VioletCore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: AstraViewModel,
    onOpenChat: (conversationId: String?) -> Unit,
    onOpenVoice: () -> Unit,
    onOpenAgent: () -> Unit,
    onOpenVision: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenLife: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMultiAi: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val convState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val agentState by viewModel.agentTasksState.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val projectsState by viewModel.videoProjectsState.collectAsStateWithLifecycle()
    val lifeState by viewModel.lifeItemsState.collectAsStateWithLifecycle()
    val sessionCalls by viewModel.sessionAiCalls.collectAsStateWithLifecycle()
    val activeModel by viewModel.activeModelLabel.collectAsStateWithLifecycle()

    val user = Firebase.auth.currentUser
    val firstName = user?.displayName?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Commander"
    val dateLabel = remember {
        SimpleDateFormat("EEEE, MMM d • HH:mm", Locale.getDefault()).format(Date())
    }
    val greeting = remember {
        val hour = SimpleDateFormat("HH", Locale.getDefault()).format(Date()).toIntOrNull() ?: 12
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val conversations = (convState as? AstraUiState.Success)?.data.orEmpty()
    val agentTasks = (agentState as? AstraUiState.Success)?.data.orEmpty()
    val memoriesCount = (memoriesState as? AstraUiState.Success)?.data?.size ?: 0
    val projectsCount = (projectsState as? AstraUiState.Success)?.data?.size ?: 0
    val pendingTasksCount = (lifeState as? AstraUiState.Success)?.data?.count { !it.completed } ?: 0
    val awaitingApprovalCount = agentTasks.count { it.resolvedStatus() == AgentStatus.AWAITING_APPROVAL }
    val cldConfig = remember(prefs.cloudinaryCloudName, prefs.cloudinaryUploadPreset, prefs.cloudinarySigningEndpoint) {
        viewModel.cloudinaryService.resolveConfig(prefs)
    }
    val backendStatus = remember(prefs.customBackendUrl) {
        com.example.data.BackendEndpointResolver.resolve(prefs)
    }
    var showNotifications by remember { mutableStateOf(false) }

    val notifications = remember(awaitingApprovalCount, pendingTasksCount, cldConfig.isConfigured, cldConfig.modeLabel, activeModel, backendStatus.isConnected) {
        buildList {
            if (awaitingApprovalCount > 0) {
                add(HomeNotificationItem("Agent Approval Needed", "$awaitingApprovalCount autonomous task(s) are waiting for your review.", "ACTION", AmberWarn, onOpenAgent))
            }
            if (pendingTasksCount > 0) {
                add(HomeNotificationItem("Pending Life Tasks", "You have $pendingTasksCount open task(s) or reminder(s).", "PLANNER", CyanNeon, onOpenLife))
            }
            if (!cldConfig.isConfigured) {
                add(HomeNotificationItem("Cloudinary Not Configured", "Set your Cloud Name and upload preset or HTTPS signer for media uploads.", "SETUP", AmberWarn, onOpenMedia))
            } else {
                add(HomeNotificationItem("Cloudinary Ready", "Media storage connected in ${cldConfig.modeLabel} mode.", "MEDIA", EmeraldLive, onOpenMedia))
            }
            if (!backendStatus.isConnected) {
                add(HomeNotificationItem("Optional Backend Not Connected", "Gemini AI Logic & Firestore are active. Custom backend features stay paused until deployed.", "OPTIONAL", AmberWarn, onOpenMultiAi))
            }
            add(HomeNotificationItem("Multi-AI Core Online", "Active Gemini router: $activeModel (1 / 4 providers live).", "SYSTEM", EmeraldLive, onOpenMultiAi))
        }
    }
    val badgeCount = awaitingApprovalCount + (if (!cldConfig.isConfigured) 1 else 0)

    if (showNotifications) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showNotifications = false },
            sheetState = sheetState,
            containerColor = cs.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("System Notifications", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    StatusPill(label = "${notifications.size} LIVE", color = CyanNeon, showDot = false)
                }
                notifications.forEach { item ->
                    GlassCard(
                        onClick = {
                            showNotifications = false
                            item.onClick()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                                Spacer(Modifier.height(2.dp))
                                Text(item.message, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(label = item.tag, color = item.tint, showDot = false)
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Brand & Profile Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val profileModel: Any? = prefs.customProfileImageUrl.takeIf { it.isNotBlank() } ?: user?.photoUrl
                        if (profileModel != null) {
                            AsyncImage(
                                model = profileModel,
                                contentDescription = "User profile picture",
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, cs.primary.copy(alpha = 0.65f), CircleShape)
                                    .clickable(onClick = onOpenMedia),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(cs.primary.copy(alpha = 0.16f))
                                    .border(1.5.dp, cs.primary.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = firstName.first().uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cs.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "ASTRO AI",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onBackground,
                            )
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        StatusPill(label = "LIVE", color = EmeraldLive)
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(
                                onClick = { showNotifications = true },
                                modifier = Modifier.testTag("home_notifications_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Notifications,
                                    contentDescription = "Notifications",
                                    tint = if (badgeCount > 0) CyanNeon else cs.onSurfaceVariant,
                                )
                            }
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(AmberWarn),
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Hero Neural Command Card
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_astra_hero),
                            contentDescription = null,
                            modifier = Modifier
                                .matchParentSize(),
                            contentScale = ContentScale.Crop,
                            alpha = 0.34f,
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xAA070C1A),
                                            Color(0xE8070C1A),
                                        ),
                                    ),
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$greeting, $firstName",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${prefs.avatarPersona.displayName} • ${prefs.personality.label} • ${prefs.defaultAiMode.displayName} Mode",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CyanNeon,
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // ASTRO's own futuristic command-console identity (not a clone of Archer AI)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x5532DFFF))
                                    .border(1.dp, CyanNeon.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("ASTRO NEURAL CORE", color = CyanNeon, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                StatusPill(label = "SYSTEM READY", color = EmeraldLive, showDot = true)
                            }

                            Spacer(Modifier.height(14.dp))

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenVoice)
                                    .testTag("home_orb_voice_trigger"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (prefs.customAvatarUrl.isNotBlank() && prefs.avatarPersona != AvatarPersona.CORE) {
                                    AsyncAvatarOrbPreview(prefs.customAvatarUrl, "Custom Cloudinary AI avatar")
                                } else {
                                    when (prefs.avatarPersona) {
                                        AvatarPersona.NOVA -> AvatarOrbPreview(R.drawable.img_avatar_nova, "Nova AI avatar")
                                        AvatarPersona.ORION -> AvatarOrbPreview(R.drawable.img_avatar_orion, "Orion AI avatar")
                                        AvatarPersona.CORE -> NeuralOrb(size = 136.dp, active = true)
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "TAP THE CORE OR SAY ASTRO TO AWAKEN",
                                color = Color(0xFF9CB9D8),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HeroActionPill(
                                    label = "Voice Assistant",
                                    icon = Icons.Outlined.Mic,
                                    filled = true,
                                    onClick = onOpenVoice,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_quick_voice"),
                                )
                                HeroActionPill(
                                    label = "New AI Chat",
                                    icon = Icons.Outlined.ChatBubbleOutline,
                                    filled = false,
                                    onClick = { onOpenChat(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_quick_chat"),
                                )
                            }
                        }
                    }
                }
            }

            // Telemetry Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TelemetryMiniCard("Memories", "$memoriesCount", CyanNeon, Modifier.weight(1f))
                    TelemetryMiniCard("Videos", "$projectsCount", PurpleGlow, Modifier.weight(1f))
                    TelemetryMiniCard("Pending", "$pendingTasksCount", AmberWarn, Modifier.weight(1f))
                }
            }

            // Command Grid Shortcuts
            item {
                SectionHeader(
                    title = "NEURAL MODULES",
                    subtitle = "Choose a system to activate • ASTRO interface",
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickShortcutTile(
                            title = "Video Studio",
                            subtitle = "Scripts & scenes",
                            icon = Icons.Outlined.MovieCreation,
                            tint = PurpleGlow,
                            onClick = onOpenVideoStudio,
                            modifier = Modifier.weight(1f).testTag("shortcut_video_studio"),
                        )
                        QuickShortcutTile(
                            title = "ASTRO Agent",
                            subtitle = "Task workflows",
                            icon = Icons.Outlined.SmartToy,
                            tint = ElectricBlue,
                            onClick = onOpenAgent,
                            modifier = Modifier.weight(1f).testTag("shortcut_agent"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickShortcutTile(
                            title = "ASTRO Vision",
                            subtitle = "Camera & image AI",
                            icon = Icons.Outlined.Visibility,
                            tint = CyanNeon,
                            onClick = onOpenVision,
                            modifier = Modifier.weight(1f).testTag("shortcut_vision"),
                        )
                        QuickShortcutTile(
                            title = "Memory Bank",
                            subtitle = "$memoriesCount stored facts",
                            icon = Icons.Outlined.Memory,
                            tint = EmeraldLive,
                            onClick = onOpenMemory,
                            modifier = Modifier.weight(1f).testTag("shortcut_memory"),
                        )
                    }
                    QuickShortcutTile(
                        title = "Cloud Media Gallery",
                        subtitle = "Cloudinary avatars, images & videos",
                        icon = Icons.Outlined.PermMedia,
                        tint = PurpleGlow,
                        onClick = onOpenMedia,
                        modifier = Modifier.fillMaxWidth().testTag("shortcut_media_gallery"),
                    )
                }
            }

            // System Status & Usage
            item {
                GlassCard(
                    onClick = onOpenMultiAi,
                    highlighted = false,
                    modifier = Modifier.fillMaxWidth().testTag("home_ai_status_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Multi-AI Brain Status",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "Active: $activeModel • Cloud Synced",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        StatusPill(label = "1 / 4 LIVE", color = EmeraldLive)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Session AI requests",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = "$sessionCalls / 100 soft cap",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (sessionCalls.coerceAtMost(100) / 100f).coerceAtLeast(0.03f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest,
                    )
                }
            }

            // Recent Conversations
            item {
                SectionHeader(
                    title = "Recent Conversations",
                    actionLabel = "Open Chat",
                    onAction = { onOpenChat(null) },
                )
            }

            if (conversations.isEmpty()) {
                item {
                    GlassCard(
                        onClick = { onOpenChat(null) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = cs.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Start your first conversation",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                )
                                Text(
                                    text = "Ask anything in English, Bangla, or Banglish.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = cs.primary,
                            )
                        }
                    }
                }
            } else {
                items(conversations.take(3).size) { index ->
                    val conv = conversations[index]
                    GlassCard(
                        onClick = { onOpenChat(conv.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (conv.lastMessage.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = conv.lastMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(
                                label = conv.resolvedMode().displayName.uppercase(),
                                color = cs.primary,
                                showDot = false,
                            )
                        }
                    }
                }
            }

            // Recent Agent Workflows
            if (agentTasks.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Autonomous Tasks",
                        actionLabel = "View All",
                        onAction = onOpenAgent,
                    )
                }
                items(agentTasks.take(2).size) { index ->
                    val task = agentTasks[index]
                    val statusColor = when (task.resolvedStatus()) {
                        AgentStatus.COMPLETED -> EmeraldLive
                        AgentStatus.AWAITING_APPROVAL -> AmberWarn
                        AgentStatus.FAILED, AgentStatus.STOPPED -> MaterialTheme.colorScheme.error
                        else -> VioletCore
                    }
                    GlassCard(onClick = onOpenAgent, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.goal,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${task.parsedSteps().size} planned steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(label = task.resolvedStatus().label.uppercase(), color = statusColor)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AvatarOrbPreview(resId: Int, contentDesc: String) {
    Box(
        modifier = Modifier.size(136.dp),
        contentAlignment = Alignment.Center,
    ) {
        NeuralOrb(size = 136.dp, active = true)
        Image(
            painter = painterResource(id = resId),
            contentDescription = contentDesc,
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .border(2.dp, CyanNeon.copy(alpha = 0.85f), CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun AsyncAvatarOrbPreview(url: String, contentDesc: String) {
    Box(
        modifier = Modifier.size(136.dp),
        contentAlignment = Alignment.Center,
    ) {
        NeuralOrb(size = 136.dp, active = true)
        AsyncImage(
            model = url,
            contentDescription = contentDesc,
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .border(2.dp, CyanNeon.copy(alpha = 0.85f), CircleShape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (filled) cs.primary else Color.White.copy(alpha = 0.12f),
        border = if (filled) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) Color(0xFF04070F) else Color.White,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (filled) Color(0xFF04070F) else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TelemetryMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private data class HomeNotificationItem(
    val title: String,
    val message: String,
    val tag: String,
    val tint: Color,
    val onClick: () -> Unit,
)

