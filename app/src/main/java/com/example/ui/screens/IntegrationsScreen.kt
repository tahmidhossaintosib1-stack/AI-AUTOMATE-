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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ConnectionStatus
import com.example.data.model.SocialIntegration
import com.example.data.model.SocialPlatform
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import com.example.ui.components.formatCompactNumber
import com.example.ui.state.StreamState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntegrationsScreen(
    integrationsState: StreamState<List<SocialIntegration>>,
    demoMode: Boolean,
    onUpdateConnection: (
        platform: SocialPlatform,
        status: ConnectionStatus,
        accountName: String,
        accountHandle: String?,
        channelOrPageId: String?,
        permissionsNote: String?
    ) -> Unit
) {
    val colors = LocalFlowxColors.current
    val integrations = (integrationsState as? StreamState.Success)?.data.orEmpty()
    var configuringPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    val cards = SocialPlatform.entries.map { platform ->
        integrations.firstOrNull { it.platform == platform.name } ?: SocialIntegration(
            platform = platform.name,
            status = ConnectionStatus.DISCONNECTED.name,
            accountName = "Not Connected",
            demoData = false,
            permissionsNote = "Connect ${platform.oauthLabel} to enable supported features."
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(glowColor = NeonBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Social Media Connections", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        StatusPill(if (demoMode) "Demo Mode Available" else "Official API Mode", NeonCyan)
                    }
                    Text(
                        "Connect YouTube, Facebook, TikTok, and Instagram. Live publishing requires official OAuth 2.0 tokens and granted scopes; Demo Mode lets you test workflows safely without live accounts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cols = if (maxWidth > 760.dp) 2 else 1
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    cards.chunked(cols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowItems.forEach { item ->
                                val platform = item.platformEnum
                                val accent = platform.brandColor()
                                val statusAccent = when (item.statusEnum) {
                                    ConnectionStatus.OAUTH_CONFIGURED -> colors.success
                                    ConnectionStatus.DEMO_CONNECTED -> colors.warning
                                    ConnectionStatus.DISCONNECTED -> colors.textMuted
                                }
                                GlassCard(
                                    modifier = Modifier.weight(1f),
                                    glowColor = if (item.statusEnum != ConnectionStatus.DISCONNECTED) accent else null
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PlatformBadge(platform)
                                            StatusPill(item.statusEnum.label, statusAccent)
                                        }

                                        Text(
                                            text = item.accountName.ifBlank { "Not Connected" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )

                                        if (!item.accountHandle.isNullOrBlank()) {
                                            Text(
                                                text = "${item.accountHandle} • ID: ${item.channelOrPageId ?: "N/A"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Column {
                                                Text("Followers", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                                Text(
                                                    if (item.statusEnum == ConnectionStatus.DISCONNECTED) "Unavailable"
                                                    else formatCompactNumber(item.followersCount),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary
                                                )
                                            }
                                            Column {
                                                Text("Views / Reach", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                                Text(
                                                    if (item.statusEnum == ConnectionStatus.DISCONNECTED) "Unavailable"
                                                    else formatCompactNumber(item.viewsCount),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary
                                                )
                                            }
                                        }

                                        // Platform-specific supported capabilities
                                        val capabilities = when (platform) {
                                            SocialPlatform.YOUTUBE -> listOf("Channel Select", "Video Upload", "Title & Tags", "Thumbnail", "Privacy", "Analytics")
                                            SocialPlatform.FACEBOOK -> listOf("Page Select", "Text Posts", "Image & Video", "Scheduling", "Page Insights")
                                            SocialPlatform.TIKTOK -> listOf("Login Kit OAuth", "Video Upload", "Caption & Hashtags", "Publish Status", "Analytics")
                                            SocialPlatform.INSTAGRAM -> listOf("Professional Account", "Image & Video", "Reels", "Scheduling", "Insights")
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            capabilities.forEach { cap ->
                                                StatusPill(cap, colors.textSecondary)
                                            }
                                        }

                                        Text(
                                            text = item.permissionsNote ?: "OAuth: ${platform.oauthLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { configuringPlatform = platform },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("configure_${platform.name.lowercase()}_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White)
                                            ) {
                                                Icon(Icons.Rounded.SettingsEthernet, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(platform.oauthLabel.substringBefore(" "))
                                            }

                                            if (item.statusEnum != ConnectionStatus.DISCONNECTED) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onUpdateConnection(
                                                            platform,
                                                            ConnectionStatus.DISCONNECTED,
                                                            "Not Connected",
                                                            null,
                                                            null,
                                                            "Disconnected. Reconnect ${platform.oauthLabel} to resume publishing."
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Icon(Icons.Rounded.LinkOff, contentDescription = "Disconnect", modifier = Modifier.size(16.dp))
                                                }
                                            } else if (demoMode) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onUpdateConnection(
                                                            platform,
                                                            ConnectionStatus.DEMO_CONNECTED,
                                                            "${platform.displayName} Demo Account",
                                                            "@flowx_${platform.name.lowercase()}",
                                                            "DEMO_${platform.name}_01",
                                                            "Demo Mode active. Connect official ${platform.oauthLabel} for live publishing."
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text("Demo")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (cols == 2 && rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    configuringPlatform?.let { platform ->
        val current = cards.first { it.platformEnum == platform }
        OAuthConfigDialog(
            platform = platform,
            existing = current,
            demoMode = demoMode,
            onDismiss = { configuringPlatform = null },
            onSaveOAuth = { name, handle, id ->
                onUpdateConnection(
                    platform,
                    ConnectionStatus.OAUTH_CONFIGURED,
                    name,
                    handle,
                    id,
                    "${platform.oauthLabel} channel/page metadata saved. Backend token exchange required for live API dispatch."
                )
                configuringPlatform = null
            },
            onEnableDemo = {
                onUpdateConnection(
                    platform,
                    ConnectionStatus.DEMO_CONNECTED,
                    "${platform.displayName} Demo Account",
                    "@flowx_${platform.name.lowercase()}",
                    "DEMO_${platform.name}_01",
                    "Demo Mode active. Connect official ${platform.oauthLabel} for live publishing."
                )
                configuringPlatform = null
            }
        )
    }
}

@Composable
private fun OAuthConfigDialog(
    platform: SocialPlatform,
    existing: SocialIntegration,
    demoMode: Boolean,
    onDismiss: () -> Unit,
    onSaveOAuth: (name: String, handle: String, id: String) -> Unit,
    onEnableDemo: () -> Unit
) {
    val colors = LocalFlowxColors.current
    var accountName by remember { mutableStateOf(if (existing.statusEnum == ConnectionStatus.DISCONNECTED) "" else existing.accountName) }
    var handle by remember { mutableStateOf(existing.accountHandle.orEmpty()) }
    var targetId by remember { mutableStateOf(existing.channelOrPageId.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = platform.brandColor())
                Text("${platform.displayName} Connection", color = colors.textPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Official ${platform.oauthLabel} requires verified app credentials and user consent. Configure your Channel/Page target below or use Demo Mode for sandbox testing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                OutlinedTextField(
                    value = accountName,
                    onValueChange = { accountName = it },
                    label = {
                        Text(
                            when (platform) {
                                SocialPlatform.YOUTUBE -> "YouTube Channel Name"
                                SocialPlatform.FACEBOOK -> "Facebook Page Name"
                                SocialPlatform.TIKTOK -> "TikTok Account Name"
                                SocialPlatform.INSTAGRAM -> "Instagram Professional Name"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it },
                    label = { Text("Handle (@username)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetId,
                    onValueChange = { targetId = it },
                    label = { Text("Channel / Page / Business ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (accountName.isNotBlank()) {
                        onSaveOAuth(accountName.trim(), handle.trim(), targetId.trim())
                    }
                },
                enabled = accountName.isNotBlank()
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Config")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (demoMode) {
                    TextButton(onClick = onEnableDemo) {
                        Text("Use Demo", color = colors.warning)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
