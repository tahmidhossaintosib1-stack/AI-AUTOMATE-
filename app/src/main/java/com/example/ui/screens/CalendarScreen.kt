package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.state.StreamState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class CalendarViewMode(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    DAILY("Daily")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    postsState: StreamState<List<ScheduledPost>>,
    onReschedulePost: (String, Long) -> Unit,
    onUpdatePost: (String, String, String, PostStatus) -> Unit,
    onDeletePost: (String) -> Unit
) {
    val colors = LocalFlowxColors.current
    val posts = (postsState as? StreamState.Success)?.data.orEmpty()

    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTHLY) }
    var statusFilter by remember { mutableStateOf<PostStatus?>(null) }
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    var draggingPost by remember { mutableStateOf<ScheduledPost?>(null) }
    var editingPost by remember { mutableStateOf<ScheduledPost?>(null) }

    val filteredPosts = posts.filter { statusFilter == null || it.statusEnum == statusFilter }

    val baseCal = remember(selectedDayOffset) {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, selectedDayOffset)
        }
    }
    val monthHeaderFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    val dayFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val timeFmt = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            GlassCard(glowColor = NeonBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Content Calendar", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text(monthHeaderFmt.format(baseCal.time), style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        }
                        Row {
                            IconButton(onClick = { selectedDayOffset -= if (viewMode == CalendarViewMode.MONTHLY) 30 else 7 }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous", tint = colors.textPrimary)
                            }
                            IconButton(onClick = { selectedDayOffset = 0 }) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = "Today", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { selectedDayOffset += if (viewMode == CalendarViewMode.MONTHLY) 30 else 7 }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next", tint = colors.textPrimary)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarViewMode.entries.forEach { mode ->
                            FilterChip(
                                selected = viewMode == mode,
                                onClick = { viewMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All (${posts.size})") }
                        )
                        listOf(PostStatus.SCHEDULED, PostStatus.DRAFT, PostStatus.PUBLISHED).forEach { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = st },
                                label = { Text("${st.label} (${posts.count { it.statusEnum == st }})") }
                            )
                        }
                    }

                    if (draggingPost != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NeonCyan.copy(alpha = 0.14f))
                                .border(1.dp, NeonCyan, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Rescheduling: \"${draggingPost!!.title}\" — tap any target date cell below",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { draggingPost = null }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        // Interactive Grid for Monthly / Weekly / Daily
        item {
            val daysCount = when (viewMode) {
                CalendarViewMode.MONTHLY -> 28
                CalendarViewMode.WEEKLY -> 7
                CalendarViewMode.DAILY -> 1
            }
            val startDay = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, selectedDayOffset)
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }

            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (viewMode == CalendarViewMode.DAILY) "Daily Agenda (${dayFmt.format(startDay.time)})"
                        else "Interactive Grid (Tap Move on any post, then tap a date slot to reschedule)",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    val cols = if (viewMode == CalendarViewMode.DAILY) 1 else 7
                    val dayIndices = (0 until daysCount).toList()
                    dayIndices.chunked(cols).forEach { rowDays ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowDays.forEach { dOffset ->
                                val cellCal = (startDay.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dOffset) }
                                val dayStart = (cellCal.clone() as Calendar).apply {
                                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                                }.timeInMillis
                                val dayEnd = dayStart + 86_400_000L
                                val countOnDay = filteredPosts.count { it.scheduledEpochMs in dayStart until dayEnd }
                                val dayNum = cellCal.get(Calendar.DAY_OF_MONTH)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(if (viewMode == CalendarViewMode.MONTHLY) 58.dp else 72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (draggingPost != null) NeonBlue.copy(alpha = 0.14f)
                                            else colors.sidebarBackground
                                        )
                                        .border(
                                            1.dp,
                                            if (countOnDay > 0) NeonCyan.copy(alpha = 0.55f) else colors.glassBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            val moving = draggingPost
                                            if (moving != null) {
                                                onReschedulePost(moving.id, cellCal.timeInMillis)
                                                draggingPost = null
                                            }
                                        }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (viewMode == CalendarViewMode.DAILY) dayFmt.format(cellCal.time) else dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    if (countOnDay > 0) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "$countOnDay post",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scheduled / Draft / Published Post Cards with Move / Edit / Delete
        items(filteredPosts, key = { it.id }) { post ->
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(post.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(timeFmt.format(Date(post.scheduledEpochMs)), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        StatusPill(
                            post.statusEnum.label,
                            when (post.statusEnum) {
                                PostStatus.PUBLISHED -> colors.success
                                PostStatus.SCHEDULED -> NeonBlue
                                PostStatus.FAILED -> colors.error
                                PostStatus.PENDING -> colors.warning
                                PostStatus.DRAFT -> colors.textMuted
                            }
                        )
                    }
                    Text(post.caption, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        post.platformEnums.forEach { PlatformBadge(it, compact = true) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { draggingPost = post },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DragIndicator, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reschedule")
                        }
                        OutlinedButton(onClick = { editingPost = post }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit post", modifier = Modifier.size(16.dp))
                        }
                        OutlinedButton(onClick = { onDeletePost(post.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete post", tint = colors.error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    editingPost?.let { post ->
        var editTitle by remember { mutableStateOf(post.title) }
        var editCaption by remember { mutableStateOf(post.caption) }
        var editStatus by remember { mutableStateOf(post.statusEnum) }

        AlertDialog(
            onDismissRequest = { editingPost = null },
            containerColor = colors.cardBackground,
            title = { Text("Edit Scheduled Content", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editCaption,
                        onValueChange = { editCaption = it },
                        label = { Text("Caption") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(PostStatus.DRAFT, PostStatus.SCHEDULED, PostStatus.PENDING).forEach { st ->
                            FilterChip(
                                selected = editStatus == st,
                                onClick = { editStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePost(post.id, editTitle, editCaption, editStatus)
                    editingPost = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPost = null }) { Text("Cancel") }
            }
        )
    }
}
