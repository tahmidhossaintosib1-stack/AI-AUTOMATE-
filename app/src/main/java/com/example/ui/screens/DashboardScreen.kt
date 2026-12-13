package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectionStatus
import com.example.data.model.ExecutionRecord
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.SocialIntegration
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBarChart
import com.example.ui.components.PlatformBadge
import com.example.ui.components.ShimmerSkeletonCard
import com.example.ui.components.SparklineEngagementChart
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import com.example.ui.components.formatCompactNumber
import com.example.ui.state.FlowxTab
import com.example.ui.state.StreamState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    integrationsState: StreamState<List<SocialIntegration>>,
    postsState: StreamState<List<ScheduledPost>>,
    executionsState: StreamState<List<ExecutionRecord>>,
    demoMode: Boolean,
    onNavigate: (FlowxTab) -> Unit
) {
    val colors = LocalFlowxColors.current
    val integrations = (integrationsState as? StreamState.Success)?.data.orEmpty()
    val posts = (postsState as? StreamState.Success)?.data.orEmpty()
    val executions = (executionsState as? StreamState.Success)?.data.orEmpty()

    val connectedCount = integrations.count { it.statusEnum != ConnectionStatus.DISCONNECTED }
    val publishedCount = posts.count { it.statusEnum == PostStatus.PUBLISHED }
    val scheduledCount = posts.count { it.statusEnum == PostStatus.SCHEDULED }
    val pendingCount = posts.count { it.statusEnum == PostStatus.PENDING }
    val failedCount = posts.count { it.statusEnum == PostStatus.FAILED }
    val totalViews = integrations.sumOf { it.viewsCount } + posts.sumOf { it.viewsCount }

    val dateFormatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Command Center",
                                style = MaterialTheme.typography.headlineSmall,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (demoMode) {
                                StatusPill("DEMO DATA", colors.warning)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create Once. Automate Everywhere. Real-time status across YouTube, Facebook, TikTok & Instagram.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onNavigate(FlowxTab.PUBLISHER) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("dashboard_quick_create_post")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Quick Create Post")
                            }
                            OutlinedButton(
                                onClick = { onNavigate(FlowxTab.AUTOMATIONS) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Workflow Studio", color = colors.textPrimary)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(FlowxTab.AI_ASSISTANT) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurple, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Studio", color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        if (postsState is StreamState.Loading || integrationsState is StreamState.Loading) {
            item { ShimmerSkeletonCard(height = 110.dp) }
            item { ShimmerSkeletonCard(height = 180.dp) }
        } else {
            // 6 KPI Metrics
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth > 760.dp) 3 else 2
                    val kpis = listOf(
                        Triple("Connected Accounts", "$connectedCount / 4", Pair(Icons.Rounded.Hub, NeonCyan)),
                        Triple("Published Posts", "$publishedCount", Pair(Icons.Rounded.CheckCircle, colors.success)),
                        Triple("Scheduled Posts", "$scheduledCount", Pair(Icons.Rounded.Schedule, NeonBlue)),
                        Triple("Pending Posts", "$pendingCount", Pair(Icons.Rounded.HourglassTop, colors.warning)),
                        Triple("Failed Posts", "$failedCount", Pair(Icons.Rounded.ErrorOutline, colors.error)),
                        Triple("Total Views", formatCompactNumber(totalViews), Pair(Icons.Rounded.Visibility, NeonPurple))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        kpis.chunked(cols).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { (title, value, iconPair) ->
                                    KpiTile(
                                        title = title,
                                        value = value,
                                        icon = iconPair.first,
                                        accent = iconPair.second,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(cols - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Engagement Analytics & Platform Reach
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val wide = maxWidth > 760.dp
                    val engagementTrend = listOf(18f, 24f, 21f, 38f, 44f, 52f, 68f)
                    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    val platformBars = integrations.map {
                        Triple(
                            it.platformEnum.displayName,
                            it.viewsCount.toFloat(),
                            it.platformEnum.brandColor()
                        )
                    }

                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            GlassCard(modifier = Modifier.weight(1.3f)) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Engagement Analytics", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        StatusPill(if (demoMode) "Demo Trend" else "Live Queue", NeonCyan)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    SparklineEngagementChart(engagementTrend, dayLabels)
                                }
                            }
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Column {
                                    Text("Views by Platform", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Spacer(Modifier.height(12.dp))
                                    if (platformBars.isEmpty()) {
                                        Text("No connected platform metrics yet.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    } else {
                                        PlatformBarChart(platformBars)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            GlassCard {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Engagement Analytics", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        StatusPill(if (demoMode) "Demo Trend" else "Live", NeonCyan)
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    SparklineEngagementChart(engagementTrend, dayLabels)
                                }
                            }
                            GlassCard {
                                Column {
                                    Text("Views by Platform", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Spacer(Modifier.height(12.dp))
                                    PlatformBarChart(platformBars)
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Scheduled Posts + Recent Activities
            item {
                val upcoming = posts
                    .filter { it.statusEnum == PostStatus.SCHEDULED || it.statusEnum == PostStatus.PENDING }
                    .sortedBy { it.scheduledEpochMs }
                    .take(4)

                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Upcoming Scheduled Posts", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            OutlinedButton(onClick = { onNavigate(FlowxTab.CALENDAR) }) {
                                Text("Open Calendar", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (upcoming.isEmpty()) {
                            Text("No upcoming scheduled posts. Create one in Universal Publisher.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        } else {
                            upcoming.forEach { post ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(post.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text(
                                            dateFormatter.format(Date(post.scheduledEpochMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textMuted
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            post.platformEnums.forEach { PlatformBadge(it, compact = true) }
                                        }
                                    }
                                    StatusPill(
                                        post.statusEnum.label,
                                        if (post.statusEnum == PostStatus.SCHEDULED) NeonBlue else colors.warning
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Activities", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            OutlinedButton(onClick = { onNavigate(FlowxTab.HISTORY) }) {
                                Text("View History", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (executions.isEmpty()) {
                            Text("Run a workflow in Automation Builder to see live activity logs.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        } else {
                            executions.take(4).forEach { exec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exec.workflowName, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text(exec.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(
                                        exec.status,
                                        if (exec.status == "SUCCESS") colors.success else colors.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    GlassCard(modifier = modifier, glowColor = accent.copy(alpha = 0.45f)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
