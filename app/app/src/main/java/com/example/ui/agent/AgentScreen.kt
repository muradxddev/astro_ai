package com.example.ui.agent

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AgentStatus
import com.example.data.AstraUiState
import com.example.ui.AstraViewModel
import com.example.ui.components.AstraGlowButton
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.VioletCore

@Composable
fun AgentScreen(
    viewModel: AstraViewModel,
) {
    val cs = MaterialTheme.colorScheme
    val tasksState by viewModel.agentTasksState.collectAsStateWithLifecycle()
    val planning by viewModel.agentPlanning.collectAsStateWithLifecycle()
    var goalInput by remember { mutableStateOf("") }

    val tasks = (tasksState as? AstraUiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "ASTRO Agent",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onBackground,
                    )
                    Text(
                        text = "Autonomous task planning with explicit human approvals",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            // Tool Connectivity Matrix
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(label = "GEMINI PLANNER: LIVE", color = EmeraldLive)
                    StatusPill(label = "ANDROID INTENTS: LOCAL", color = CyanNeon)
                    StatusPill(label = "WEB SEARCH: OFF", color = AmberWarn)
                    StatusPill(label = "EMAIL / CALENDAR: OFF", color = AmberWarn)
                    StatusPill(label = "VIDEO API: OFF", color = AmberWarn)
                }
            }

            // Planner Input Card
            item {
                GlassCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Text("Decompose a New Goal", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = goalInput,
                        onValueChange = { goalInput = it },
                        placeholder = { Text("e.g., Create a YouTube video about AI technology") },
                        modifier = Modifier.fillMaxWidth().testTag("agent_goal_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AstraGlowButton(
                            text = if (planning) "Planning with Gemini..." else "Generate Plan",
                            icon = Icons.Outlined.SmartToy,
                            enabled = !planning && goalInput.isNotBlank(),
                            onClick = {
                                viewModel.planAgentTask(goalInput)
                                goalInput = ""
                            },
                            modifier = Modifier.fillMaxWidth().testTag("agent_plan_button"),
                        )
                    }
                    if (planning) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                "Generating structured workflow JSON...",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Workflow History",
                    subtitle = "Disconnected tools pause honestly until connected",
                )
            }

            if (tasks.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.SmartToy,
                        title = "No agent tasks yet",
                        subtitle = "Enter any goal above and Gemini will decompose it into reviewable, approval-gated execution steps.",
                    )
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    val status = task.resolvedStatus()
                    val statusColor = when (status) {
                        AgentStatus.COMPLETED -> EmeraldLive
                        AgentStatus.AWAITING_APPROVAL -> AmberWarn
                        AgentStatus.PAUSED -> CyanNeon
                        AgentStatus.FAILED, AgentStatus.STOPPED -> RoseAlert
                        else -> VioletCore
                    }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusPill(label = status.label.uppercase(), color = statusColor)
                            IconButton(onClick = { viewModel.deleteAgentTask(task.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = cs.error)
                            }
                        }
                        Text(task.goal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(task.summary, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))

                        // Steps
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            task.parsedSteps().forEachIndexed { idx, step ->
                                val isDone = step.status == "COMPLETED"
                                val isBlocked = step.status == "BLOCKED_DISCONNECTED"
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cs.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isDone -> EmeraldLive.copy(alpha = 0.45f)
                                            isBlocked -> AmberWarn.copy(alpha = 0.45f)
                                            else -> cs.outline.copy(alpha = 0.5f)
                                        },
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                "${idx + 1}. ${step.stepTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            StatusPill(
                                                label = step.tool.uppercase(),
                                                color = if (step.tool == "gemini_core") EmeraldLive else AmberWarn,
                                                showDot = false,
                                            )
                                        }
                                        if (step.detail.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(step.detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            when {
                                                isDone -> {
                                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = EmeraldLive, modifier = Modifier.size(16.dp))
                                                    Text("Completed", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                                                }
                                                isBlocked -> {
                                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(16.dp))
                                                    Text("Paused: '${step.tool}' API disconnected", style = MaterialTheme.typography.labelSmall, color = AmberWarn)
                                                }
                                                else -> {
                                                    Button(
                                                        onClick = { viewModel.approveAgentStep(task, idx) },
                                                        modifier = Modifier.height(40.dp),
                                                    ) {
                                                        Text(if (step.requiresApproval) "Approve Step" else "Run Step")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Task Controls
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateAgentTaskStatus(task, AgentStatus.PAUSED, "Task paused by user.")
                                },
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateAgentTaskStatus(task, AgentStatus.AWAITING_APPROVAL, "Task resumed for approval review.")
                                },
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Resume")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.updateAgentTaskStatus(task, AgentStatus.STOPPED, "Task stopped by user.")
                                },
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }

                        // Execution logs
                        if (task.logs.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = cs.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("EXECUTION LOG", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                    task.logs.takeLast(4).forEach { logLine ->
                                        Text(
                                            text = "> $logLine",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
