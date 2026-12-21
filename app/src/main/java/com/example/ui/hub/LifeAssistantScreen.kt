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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AstraUiState
import com.example.data.LifeItemType
import com.example.ui.AstraViewModel
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive

@Composable
fun LifeAssistantScreen(
    viewModel: AstraViewModel,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val state by viewModel.lifeItemsState.collectAsStateWithLifecycle()
    var selectedType by remember { mutableStateOf(LifeItemType.TASK) }
    var showAdd by remember { mutableStateOf(false) }

    val allItems = (state as? AstraUiState.Success)?.data.orEmpty()
    val filtered = allItems.filter { it.resolvedType() == selectedType }
    val totalExpense = allItems.filter { it.resolvedType() == LifeItemType.EXPENSE }.sumOf { it.amount }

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
                        Text("Personal Life Hub", style = MaterialTheme.typography.headlineMedium)
                        Text("Synced tasks, reminders, notes, habits & expenses", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LifeItemType.entries.forEach { t ->
                        val count = allItems.count { it.resolvedType() == t }
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text("${t.label} ($count)") },
                        )
                    }
                }
            }

            if (selectedType == LifeItemType.EXPENSE) {
                item {
                    GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Text("TOTAL LOGGED EXPENSES", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        Text("$${String.format("%.2f", totalExpense)}", style = MaterialTheme.typography.displayMedium, color = EmeraldLive)
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.CalendarMonth,
                        title = "No ${selectedType.label.lowercase()} yet",
                        subtitle = "Tap + to add a new cloud-synced ${selectedType.label.dropLast(1).lowercase()}.",
                        actionLabel = "Add ${selectedType.label.dropLast(1)}",
                        onAction = { showAdd = true },
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selectedType != LifeItemType.NOTE && selectedType != LifeItemType.EXPENSE) {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = { viewModel.toggleLifeItem(item) },
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    color = if (item.completed) cs.onSurfaceVariant else cs.onSurface,
                                )
                                if (item.details.isNotBlank()) {
                                    Text(item.details, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (item.dueLabel.isNotBlank()) {
                                        StatusPill(label = item.dueLabel, color = CyanNeon, showDot = false)
                                    }
                                    if (selectedType == LifeItemType.EXPENSE) {
                                        StatusPill(label = "$${String.format("%.2f", item.amount)}", color = EmeraldLive, showDot = false)
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.deleteLifeItem(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = cs.error)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            containerColor = cs.primary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add item", tint = cs.onPrimary)
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var dueLabel by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New ${selectedType.label.dropLast(1)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Notes / Details") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    if (selectedType == LifeItemType.EXPENSE) {
                        OutlinedTextField(
                            value = amountStr,
                            onValueChange = { amountStr = it },
                            label = { Text("Amount ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        OutlinedTextField(value = dueLabel, onValueChange = { dueLabel = it }, label = { Text("When / Schedule (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.addLifeItem(
                                type = selectedType,
                                title = title,
                                details = details,
                                category = selectedType.label,
                                amount = amountStr.toDoubleOrNull() ?: 0.0,
                                dueLabel = dueLabel,
                            )
                            showAdd = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("Cancel") }
            },
        )
    }
}
