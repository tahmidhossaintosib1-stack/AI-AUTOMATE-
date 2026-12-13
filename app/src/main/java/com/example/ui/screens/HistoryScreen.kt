package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExecutionRecord
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.state.StreamState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonCyan
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    executionsState: StreamState<List<ExecutionRecord>>,
    onRetryExecution: (ExecutionRecord) -> Unit
) {
    val colors = LocalFlowxColors.current
    val executions = (executionsState as? StreamState.Success)?.data.orEmpty()
    var filter by remember { mutableStateOf("ALL") }

    val filtered = executions.filter { filter == "ALL" || it.status == filter }
    val fmt = SimpleDateFormat("MMM d, h:mm:ss a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Execution History & Audit Logs", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    Text("Track every workflow run, duration, retry count, and audit result.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL", "SUCCESS", "FAILED", "RETRYING").forEach { st ->
                            FilterChip(
                                selected = filter == st,
                                onClick = { filter = st },
                                label = { Text(st) }
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard {
                    Text("No execution records match this filter.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
        } else {
            items(filtered, key = { it.id }) { exec ->
                val accent = when (exec.status) {
                    "SUCCESS" -> colors.success
                    "FAILED" -> colors.error
                    else -> colors.warning
                }
                GlassCard(glowColor = accent.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exec.workflowName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                val timeText = fmt.format(java.util.Date(exec.createdAtMillis))
                                Text("$timeText • ${exec.durationMs}ms • Retries: ${exec.retryAttempt}", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                            StatusPill(exec.status, accent)
                        }
                        Text(exec.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        if (exec.status == "FAILED") {
                            OutlinedButton(onClick = { onRetryExecution(exec) }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry Workflow")
                            }
                        }
                    }
                }
            }
        }
    }
}
