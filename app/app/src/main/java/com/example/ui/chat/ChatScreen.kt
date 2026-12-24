package com.example.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiMode
import com.example.data.AstraUiState
import com.example.data.ChatMessageRecord
import com.example.ui.AstraViewModel
import com.example.ui.components.AstraMarkdownContent
import com.example.ui.components.GlassCard
import com.example.ui.components.NeuralOrb
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: AstraViewModel,
    onOpenVoice: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedAiMode.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val activeModel by viewModel.activeModelLabel.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var historySearch by remember { mutableStateOf("") }
    var editingMessage by remember { mutableStateOf<ChatMessageRecord?>(null) }
    var editDraft by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    val messages = (messagesState as? AstraUiState.Success)?.data.orEmpty()
    val conversations = (conversationsState as? AstraUiState.Success)?.data.orEmpty()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            attachedBitmap = loadScaledBitmap(context, uri)
        }
    }

    LaunchedEffect(messages.size, streamingText) {
        val total = messages.size + (if (streamingText != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ASTRO Core Chat",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "$activeModel • ${selectedMode.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { showHistorySheet = true },
                        modifier = Modifier.testTag("chat_history_button"),
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = "Conversation history", tint = cs.onSurface)
                    }
                    IconButton(
                        onClick = { viewModel.startNewChat() },
                        modifier = Modifier.testTag("chat_new_button"),
                    ) {
                        Icon(Icons.Outlined.AddComment, contentDescription = "New chat", tint = cs.primary)
                    }
                }
            }

            // AI Mode Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiMode.entries.forEach { mode ->
                    FilterChip(
                        selected = mode == selectedMode,
                        onClick = { viewModel.selectAiMode(mode) },
                        label = { Text(mode.displayName, maxLines = 1) },
                        modifier = Modifier.testTag("chat_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Messages area
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (messages.isEmpty() && streamingText == null) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            NeuralOrb(size = 96.dp, active = false)
                            Text(
                                text = "Ask ASTRO Anything",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onBackground,
                            )
                            Text(
                                text = "Switch modes above for Deep Thinking, Research, Creative writing, or Agent planning. Supports English, বাংলা, and Banglish.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            val prompts = listOf(
                                "Summarize how AI agents plan tasks",
                                "Write a 30s YouTube Short hook on space tech",
                                "Ajker din er jonno ekta smart routine dao",
                            )
                            prompts.forEach { suggestion ->
                                GlassCard(
                                    onClick = { draft = suggestion },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.primary,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            onCopy = { copyToClipboard(context, msg.text, viewModel) },
                            onSpeak = { viewModel.voiceEngine.speak(msg.text, prefs.voiceLanguage, prefs.voiceSpeed) },
                            onEdit = if (msg.role == "user") {
                                {
                                    editingMessage = msg
                                    editDraft = msg.text
                                }
                            } else null,
                            onRegenerate = if (msg.role == "model" && msg.id == messages.lastOrNull()?.id && !isGenerating) {
                                { viewModel.regenerateLastResponse() }
                            } else null,
                        )
                    }
                }

                if (streamingText != null) {
                    item(key = "streaming") {
                        Surface(
                            shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp),
                            color = cs.surfaceContainerHigh,
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(0.92f),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                StatusPill(
                                    label = if (streamingText.isNullOrEmpty()) "THINKING..." else "STREAMING",
                                    color = CyanNeon,
                                )
                                Spacer(Modifier.height(8.dp))
                                if (!streamingText.isNullOrEmpty()) {
                                    AstraMarkdownContent(text = streamingText!!, color = cs.onSurface)
                                } else {
                                    Text(
                                        text = "Synthesizing response with $activeModel...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Error banner
            if (chatError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.error.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, cs.error.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chatError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.error,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { viewModel.clearChatError() }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss error", tint = cs.error)
                        }
                    }
                }
            }

            // Attached image preview
            if (attachedBitmap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        Image(
                            bitmap = attachedBitmap!!.asImageBitmap(),
                            contentDescription = "Attached image",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.7f))
                                .clickable { attachedBitmap = null },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remove attachment",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Image attached for Gemini Vision analysis",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            // Input Composer
            Surface(
                color = cs.surfaceContainer,
                border = BorderStroke(1.dp, cs.outline.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.testTag("chat_attach_image"),
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = "Attach image", tint = cs.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = {
                            Text(
                                "Message ASTRO...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        maxLines = 4,
                        shape = RoundedCornerShape(18.dp),
                    )
                    IconButton(
                        onClick = onOpenVoice,
                        modifier = Modifier.testTag("chat_voice_shortcut"),
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Open voice assistant", tint = cs.primary)
                    }
                    if (isGenerating) {
                        IconButton(
                            onClick = { viewModel.stopGeneration() },
                            modifier = Modifier.testTag("chat_stop_button"),
                        ) {
                            Icon(Icons.Outlined.Stop, contentDescription = "Stop generation", tint = cs.error)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val text = draft
                                val bmp = attachedBitmap
                                draft = ""
                                attachedBitmap = null
                                viewModel.sendChatMessage(text, bmp)
                            },
                            enabled = draft.isNotBlank() || attachedBitmap != null,
                            modifier = Modifier.testTag("chat_send_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = "Send message",
                                tint = if (draft.isNotBlank() || attachedBitmap != null) cs.primary else cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    // History Bottom Sheet
    if (showHistorySheet) {
        ModalBottomSheet(onDismissRequest = { showHistorySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Conversation History", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = historySearch,
                    onValueChange = { historySearch = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search chats...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
                val filtered = conversations.filter {
                    historySearch.isBlank() ||
                        it.title.contains(historySearch, ignoreCase = true) ||
                        it.lastMessage.contains(historySearch, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    Text(
                        "No saved conversations match.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            GlassCard(
                                onClick = {
                                    viewModel.selectConversation(conv.id)
                                    showHistorySheet = false
                                },
                                highlighted = conv.pinned,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${conv.resolvedMode().displayName} • ${conv.messageCount} msgs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { viewModel.togglePinConversation(conv) }) {
                                        Icon(
                                            Icons.Outlined.PushPin,
                                            contentDescription = if (conv.pinned) "Unpin" else "Pin",
                                            tint = if (conv.pinned) cs.primary else cs.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = {
                                        copyToClipboard(context, "${conv.title}\n\n${conv.lastMessage}", viewModel)
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Export summary", tint = cs.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deleteConversation(conv.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete conversation", tint = cs.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit user message dialog
    if (editingMessage != null) {
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text("Edit Message") },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 5,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.editMessage(editingMessage!!.id, editDraft)
                        editingMessage = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageRecord,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onEdit: (() -> Unit)?,
    onRegenerate: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Surface(
            shape = if (isUser) {
                RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
            } else {
                RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
            },
            color = if (isUser) cs.primaryContainer else cs.surfaceContainerHigh,
            border = BorderStroke(
                1.dp,
                if (isUser) cs.primary.copy(alpha = 0.45f) else cs.outline.copy(alpha = 0.6f),
            ),
            modifier = Modifier.widthIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(label = "ASTRO", color = EmeraldLive)
                        if (message.modelUsed.isNotBlank()) {
                            Text(
                                text = message.modelUsed,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (message.hasImage) {
                    Text(
                        text = "[Image attached]",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                    )
                } else {
                    AstraMarkdownContent(text = message.text, color = cs.onSurface)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            if (!isUser) {
                IconButton(onClick = onSpeak) {
                    Icon(Icons.Outlined.VolumeUp, contentDescription = "Speak", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
            if (onRegenerate != null) {
                IconButton(onClick = onRegenerate) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate", tint = cs.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, viewModel: AstraViewModel) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("ASTRO AI", text))
    viewModel.showBanner("Copied to clipboard.")
}

private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxDim = 1024
        if (raw.width > maxDim || raw.height > maxDim) {
            val scale = maxDim.toFloat() / maxOf(raw.width, raw.height)
            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
        } else {
            raw
        }
    } catch (_: Exception) {
        null
    }
}
