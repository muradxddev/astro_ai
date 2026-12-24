package com.example.ui.hub

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AstraUiState
import com.example.data.MemoryCategory
import com.example.data.MemoryEntryRecord
import com.example.ui.AstraViewModel
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@Composable
fun MemoryScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<MemoryCategory?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MemoryEntryRecord?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    val memories = (memoriesState as? AstraUiState.Success)?.data.orEmpty()
    val filtered = memories.filter { m ->
        (selectedCategory == null || m.resolvedCategory() == selectedCategory) &&
            (query.isBlank() || m.title.contains(query, true) || m.content.contains(query, true))
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                        Text("ASTRO Memory", style = MaterialTheme.typography.headlineMedium)
                    }
                    Row {
                        IconButton(onClick = {
                            val export = memories.joinToString("\n\n") {
                                "[${it.resolvedCategory().label} • P${it.importance}] ${it.title}: ${it.content}"
                            }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("ASTRO Memories", export))
                            viewModel.showBanner("Exported ${memories.size} memories to clipboard.")
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Export memories")
                        }
                        IconButton(onClick = { if (memories.isNotEmpty()) confirmClear = true }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear all", tint = cs.error)
                        }
                    }
                }
            }

            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Use Memories in AI Chat", style = MaterialTheme.typography.titleSmall)
                            Text("Private memories are never injected into prompts.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = prefs.memoryContextEnabled, onCheckedChange = { viewModel.setMemoryContext(it) })
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search memories...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${memories.size})") },
                    )
                    MemoryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Memory,
                        title = "No memories stored yet",
                        subtitle = "Add preferences, project facts, or notes you want ASTRO to remember across chats.",
                        actionLabel = "Add Memory",
                        onAction = { editing = null; showEditor = true },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { mem ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(label = mem.resolvedCategory().label.uppercase(), color = EmeraldLive, showDot = false)
                                StatusPill(label = "P${mem.importance}", color = CyanNeon, showDot = false)
                                if (mem.privateEntry) {
                                    Icon(Icons.Outlined.Lock, contentDescription = "Private", tint = cs.onSurfaceVariant)
                                }
                            }
                            Row {
                                IconButton(onClick = { editing = mem; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit memory", tint = cs.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deleteMemory(mem.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete memory", tint = cs.error)
                                }
                            }
                        }
                        Text(mem.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(mem.content, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = { editing = null; showEditor = true },
            containerColor = cs.primary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("memory_add_fab"),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add memory", tint = cs.onPrimary)
        }
    }

    if (showEditor) {
        var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
        var content by remember(editing) { mutableStateOf(editing?.content.orEmpty()) }
        var category by remember(editing) { mutableStateOf(editing?.resolvedCategory() ?: MemoryCategory.LONG_TERM) }
        var importance by remember(editing) { mutableFloatStateOf((editing?.importance ?: 3L).toFloat()) }
        var privateEntry by remember(editing) { mutableStateOf(editing?.privateEntry ?: false) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editing == null) "Add Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Details") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemoryCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
                        }
                    }
                    Text("Importance: ${importance.toInt()}/5", style = MaterialTheme.typography.labelLarge)
                    Slider(value = importance, onValueChange = { importance = it }, valueRange = 1f..5f, steps = 3)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Private (exclude from prompts)", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = privateEntry, onCheckedChange = { privateEntry = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank() && content.isNotBlank()) {
                            viewModel.saveMemory(editing?.id, title, content, category, importance.toInt(), privateEntry)
                            showEditor = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all memories?") },
            text = { Text("This permanently deletes all saved memories from your cloud account.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearAllMemories(); confirmClear = false }) {
                    Text("Clear All", color = cs.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }
}
