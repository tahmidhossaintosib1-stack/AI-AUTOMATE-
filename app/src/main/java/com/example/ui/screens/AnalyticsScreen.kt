package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.ConnectionStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.SocialIntegration
import com.example.data.model.SocialPlatform
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.PlatformBarChart
import com.example.ui.components.SparklineEngagementChart
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import com.example.ui.components.formatCompactNumber
import com.example.ui.state.StreamState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    integrationsState: StreamState<List<SocialIntegration>>,
    postsState: StreamState<List<ScheduledPost>>,
    demoMode: Boolean
) {
    val colors = LocalFlowxColors.current
    val integrations = (integrationsState as? StreamState.Success)?.data.orEmpty()
    val posts = (postsState as? StreamState.Success)?.data.orEmpty()

    var selectedPlatform by remember { mutableStateOf(SocialPlatform.YOUTUBE) }
    var dateRange by remember { mutableStateOf("7D") }

    val integration = integrations.firstOrNull { it.platform == selectedPlatform.name }
    val status = integration?.statusEnum ?: ConnectionStatus.DISCONNECTED
    val platformPosts = posts.filter { selectedPlatform.name in it.platforms }

    val isAvailable = status == ConnectionStatus.DEMO_CONNECTED || (status == ConnectionStatus.OAUTH_CONFIGURED && platformPosts.isNotEmpty())
    val totalViews = (integration?.viewsCount ?: 0L) + platformPosts.sumOf { it.viewsCount }
    val totalLikes = platformPosts.sumOf { it.likesCount }
    val totalComments = platformPosts.sumOf { it.commentsCount }
    val totalShares = platformPosts.sumOf { it.sharesCount }
    val followers = integration?.followersCount ?: 0L
    val engagementRate = if (totalViews > 0L) {
        ((totalLikes + totalComments + totalShares).toDouble() / totalViews.toDouble()) * 100.0
    } else 0.0

    val rangeMultiplier = when (dateRange) {
        "7D" -> 1f
        "30D" -> 2.4f
        else -> 4.1f
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(glowColor = selectedPlatform.brandColor()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Platform Analytics", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("Dedicated insights per connected platform", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        if (status == ConnectionStatus.DEMO_CONNECTED) {
                            StatusPill("DEMO METRICS", colors.warning)
                        } else {
                            StatusPill(status.label, if (status == ConnectionStatus.OAUTH_CONFIGURED) colors.success else colors.textMuted)
                        }
                    }

                    // Separate pages/tabs per platform
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SocialPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = selectedPlatform == platform,
                                onClick = { selectedPlatform = platform },
                                label = { Text(platform.displayName) }
                            )
                        }
                    }

                    // Date Filters
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("7D", "30D", "90D").forEach { range ->
                            FilterChip(
                                selected = dateRange == range,
                                onClick = { dateRange = range },
                                label = { Text("Last $range") }
                            )
                        }
                    }
                }
            }
        }

        if (!isAvailable) {
            item {
                GlassCard(glowColor = colors.warning) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlatformBadge(selectedPlatform)
                        Text("Analytics Unavailable", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Live insights are not available until ${selectedPlatform.displayName} (${selectedPlatform.oauthLabel}) is connected with read/insights permissions, or Demo Mode is enabled for testing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        } else {
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cols = if (maxWidth > 720.dp) 3 else 2
                    val metrics = listOf(
                        "Views" to formatCompactNumber((totalViews * rangeMultiplier).toLong()),
                        "Likes" to formatCompactNumber((totalLikes * rangeMultiplier).toLong()),
                        "Comments" to formatCompactNumber((totalComments * rangeMultiplier).toLong()),
                        "Shares" to formatCompactNumber((totalShares * rangeMultiplier).toLong()),
                        "Followers" to formatCompactNumber(followers),
                        "Engagement" to String.format("%.2f%%", engagementRate.coerceAtLeast(if (demoMode) 4.8 else 0.0))
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        metrics.chunked(cols).forEach { row ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { (label, valStr) ->
                                    GlassCard(modifier = Modifier.weight(1f)) {
                                        Column {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                            Spacer(Modifier.height(4.dp))
                                            Text(valStr, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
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
                            Text("${selectedPlatform.displayName} Growth ($dateRange)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            PlatformBadge(selectedPlatform)
                        }
                        val series = listOf(14f, 22f, 19f, 34f, 41f, 48f, 64f).map { it * rangeMultiplier }
                        val labels = when (dateRange) {
                            "7D" -> listOf("D1", "D2", "D3", "D4", "D5", "D6", "D7")
                            "30D" -> listOf("W1", "W2", "W3", "W4", "W5", "W6", "Now")
                            else -> listOf("M1", "M1.5", "M2", "M2.5", "M3", "M3.5", "Now")
                        }
                        SparklineEngagementChart(
                            values = series,
                            labels = labels,
                            accentColor = selectedPlatform.brandColor(),
                            secondaryColor = NeonPurple
                        )
                    }
                }
            }

            item {
                GlassCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Content Performance (${platformPosts.size} posts)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (platformPosts.isEmpty()) {
                            Text("No posts targeting ${selectedPlatform.displayName} yet.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        } else {
                            PlatformBarChart(
                                platformPosts.take(5).map { post ->
                                    Triple(
                                        post.title,
                                        post.viewsCount.coerceAtLeast(if (demoMode) 120L else 0L).toFloat(),
                                        selectedPlatform.brandColor()
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
