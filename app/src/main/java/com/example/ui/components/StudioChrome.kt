package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.NotificationCategory
import com.example.ui.state.FlowxTab
import com.example.ui.state.ToastBanner
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

fun FlowxTab.icon(): ImageVector = when (this) {
    FlowxTab.DASHBOARD -> Icons.Rounded.Dashboard
    FlowxTab.PUBLISHER -> Icons.Rounded.EditNote
    FlowxTab.AUTOMATIONS -> Icons.Rounded.AccountTree
    FlowxTab.CALENDAR -> Icons.Rounded.CalendarMonth
    FlowxTab.ANALYTICS -> Icons.Rounded.Analytics
    FlowxTab.INTEGRATIONS -> Icons.Rounded.Hub
    FlowxTab.AI_ASSISTANT -> Icons.Rounded.AutoAwesome
    FlowxTab.HISTORY -> Icons.Rounded.History
    FlowxTab.SETTINGS -> Icons.Rounded.Settings
}

@Composable
fun StudioTopBar(
    activeTab: FlowxTab,
    isCompact: Boolean,
    demoMode: Boolean,
    unreadCount: Int,
    onToggleMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    onQuickPublish: () -> Unit
) {
    val colors = LocalFlowxColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding(),
        color = colors.sidebarBackground.copy(alpha = 0.96f),
        tonalElevation = 4.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onToggleMenu,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sidebar_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isCompact) Icons.Rounded.Menu else Icons.Rounded.MenuOpen,
                            contentDescription = "Toggle navigation menu",
                            tint = colors.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.brandGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = if (isCompact) activeTab.label else "FLOWX AUTOMATE",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isCompact) "FLOWX • Create Once. Automate Everywhere." else activeTab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (demoMode) {
                        StatusPill(
                            label = if (isCompact) "DEMO" else "DEMO MODE",
                            accent = colors.warning
                        )
                    }

                    if (!isCompact || activeTab != FlowxTab.PUBLISHER) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(NeonBlue)
                                .clickable(onClick = onQuickPublish)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("topbar_publish_cta")
                        ) {
                            Text(
                                text = if (isCompact) "Post" else "+ Quick Post",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notifications_bell_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = colors.error) {
                                        Text(unreadCount.coerceAtMost(99).toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Open Notification Center",
                                tint = colors.textPrimary
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.glassBorder)
            )
        }
    }
}

@Composable
fun StudioSidebar(
    activeTab: FlowxTab,
    expanded: Boolean,
    userDisplayName: String,
    onSelectTab: (FlowxTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    val width = if (expanded) 224.dp else 74.dp

    Row(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(colors.sidebarBackground)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // User avatar row (inspired by ChronoFlow sidebar top)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.cardBackground)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.brandGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userDisplayName.firstOrNull()?.uppercase() ?: "F",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
                if (expanded) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName.ifBlank { "Creator" },
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Workspace Pro",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            FlowxTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) NeonBlue.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) NeonBlue.copy(alpha = 0.55f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 12.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expanded) Arrangement.spacedBy(12.dp) else Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon(),
                        contentDescription = tab.label,
                        tint = if (selected) NeonCyan else colors.textSecondary,
                        modifier = Modifier.size(21.dp)
                    )
                    if (expanded) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(colors.glassBorder)
        )
    }
}

@Composable
fun ToastOverlay(
    toast: ToastBanner?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        if (toast != null) {
            val accent = if (toast.isError) colors.error else colors.success
            Surface(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                color = colors.elevatedBackground,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (toast.isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Text(toast.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        if (toast.subtitle.isNotBlank()) {
                            Text(
                                toast.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss toast", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFlowxColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.sidebarBackground,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notification Center", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Publishing alerts, reminders & automation logs", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
                StatusPill("${notifications.count { !it.readFlag }} unread", NeonPurple)
            }

            Spacer(Modifier.height(14.dp))

            if (notifications.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("No notifications yet.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        val cat = notif.categoryEnum
                        val accent = when (cat) {
                            NotificationCategory.PUBLISH_SUCCESS -> colors.success
                            NotificationCategory.PUBLISH_FAILED, NotificationCategory.AUTOMATION_ERROR -> colors.error
                            NotificationCategory.CONNECTION_ALERT -> NeonCyan
                            NotificationCategory.REMINDER -> colors.warning
                        }
                        GlassCard(
                            glowColor = if (!notif.readFlag) accent else null,
                            onClick = { onMarkRead(notif.id) }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    StatusPill(cat.label, accent)
                                }
                                Text(notif.message, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
