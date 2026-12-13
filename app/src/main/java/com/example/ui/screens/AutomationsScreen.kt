package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AutomationWorkflow
import com.example.data.model.NodeRunStatus
import com.example.data.model.WorkflowEdge
import com.example.data.model.WorkflowNode
import com.example.data.model.WorkflowNodeType
import com.example.data.model.WorkflowStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.state.StreamState
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.InstagramMagenta
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.RoseError
import com.example.ui.theme.TikTokCyan
import com.example.ui.theme.YouTubeRed
import kotlin.math.roundToInt

private fun WorkflowNodeType.accentColor(): Color = when (this) {
    WorkflowNodeType.SCHEDULE_TRIGGER,
    WorkflowNodeType.MANUAL_TRIGGER,
    WorkflowNodeType.NEW_CONTENT_TRIGGER -> EmeraldSuccess
    WorkflowNodeType.AI_CAPTION_GENERATOR,
    WorkflowNodeType.HASHTAG_GENERATOR -> NeonPurple
    WorkflowNodeType.YOUTUBE_PUBLISHING -> YouTubeRed
    WorkflowNodeType.FACEBOOK_PUBLISHING -> FacebookBlue
    WorkflowNodeType.TIKTOK_PUBLISHING -> TikTokCyan
    WorkflowNodeType.INSTAGRAM_PUBLISHING -> InstagramMagenta
    WorkflowNodeType.DELAY -> AmberWarning
    WorkflowNodeType.IF_ELSE -> NeonCyan
    WorkflowNodeType.NOTIFICATION -> NeonBlue
    WorkflowNodeType.END_WORKFLOW -> EmeraldSuccess
}

private fun WorkflowNodeType.nodeIcon(): ImageVector = when (this) {
    WorkflowNodeType.SCHEDULE_TRIGGER -> Icons.Rounded.Schedule
    WorkflowNodeType.MANUAL_TRIGGER -> Icons.Rounded.Bolt
    WorkflowNodeType.NEW_CONTENT_TRIGGER -> Icons.Rounded.AutoAwesome
    WorkflowNodeType.AI_CAPTION_GENERATOR -> Icons.Rounded.AutoAwesome
    WorkflowNodeType.HASHTAG_GENERATOR -> Icons.Rounded.Tag
    WorkflowNodeType.YOUTUBE_PUBLISHING,
    WorkflowNodeType.FACEBOOK_PUBLISHING,
    WorkflowNodeType.TIKTOK_PUBLISHING,
    WorkflowNodeType.INSTAGRAM_PUBLISHING -> Icons.Rounded.PlayArrow
    WorkflowNodeType.DELAY -> Icons.Rounded.HourglassBottom
    WorkflowNodeType.IF_ELSE -> Icons.Rounded.CallSplit
    WorkflowNodeType.NOTIFICATION -> Icons.Rounded.NotificationsActive
    WorkflowNodeType.END_WORKFLOW -> Icons.Rounded.CheckCircle
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationsScreen(
    workflowsState: StreamState<List<AutomationWorkflow>>,
    activeWorkflowId: String?,
    runningNodeId: String?,
    isRunningWorkflow: Boolean,
    reducedMotion: Boolean,
    onSelectWorkflow: (String) -> Unit,
    onCreateWorkflow: () -> Unit,
    onSaveWorkflow: (AutomationWorkflow) -> Unit,
    onRunWorkflow: (AutomationWorkflow) -> Unit,
    onTogglePause: (AutomationWorkflow) -> Unit
) {
    val colors = LocalFlowxColors.current
    val workflows = (workflowsState as? StreamState.Success)?.data.orEmpty()
    val currentServerWorkflow = workflows.firstOrNull { it.id == activeWorkflowId } ?: workflows.firstOrNull()

    var draftWorkflow by remember(currentServerWorkflow?.id) { mutableStateOf(currentServerWorkflow) }
    LaunchedEffect(currentServerWorkflow) {
        if (currentServerWorkflow != null && (draftWorkflow == null || draftWorkflow?.id != currentServerWorkflow.id || isRunningWorkflow)) {
            draftWorkflow = currentServerWorkflow
        }
    }

    var selectedNodeId by remember(currentServerWorkflow?.id) {
        mutableStateOf(currentServerWorkflow?.nodes?.firstOrNull()?.nodeId)
    }
    var connectSourceNodeId by remember { mutableStateOf<String?>(null) }
    var showPaletteDrawer by remember { mutableStateOf(true) }
    var showInspectorPanel by remember { mutableStateOf(true) }
    var paletteQuery by remember { mutableStateOf("") }

    val workflow = draftWorkflow

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
    ) {
        // Studio Header Bar (matches ChronoFlow top bar: Workflow selector + Save Draft + Run / Publish)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.sidebarBackground)
                .border(1.dp, colors.glassBorder)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                workflows.forEach { wf ->
                    FilterChip(
                        selected = wf.id == workflow?.id,
                        onClick = { onSelectWorkflow(wf.id) },
                        label = { Text(wf.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
                OutlinedButton(
                    onClick = onCreateWorkflow,
                    modifier = Modifier.testTag("automation_new_workflow_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }

            Spacer(Modifier.width(8.dp))

            if (workflow != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onTogglePause(workflow) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            if (workflow.statusEnum == WorkflowStatus.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (workflow.statusEnum == WorkflowStatus.PAUSED) "Resume" else "Pause")
                    }

                    OutlinedButton(
                        onClick = { onSaveWorkflow(workflow) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("automation_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }

                    Button(
                        onClick = { onRunWorkflow(workflow) },
                        enabled = !isRunningWorkflow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White),
                        modifier = Modifier.testTag("automation_run_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRunningWorkflow) "Running..." else "Run Flow")
                    }
                }
            }
        }

        if (workflow == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("No workflows found", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Button(onClick = onCreateWorkflow) { Text("Create First Workflow") }
                    }
                }
            }
            return@Column
        }

        // Studio Workspace Body: Palette + Dotted Interactive Node Canvas + Selected Block Inspector
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 820.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = showPaletteDrawer) {
                        NodePalettePanel(
                            query = paletteQuery,
                            onQueryChange = { paletteQuery = it },
                            onAddNode = { nodeType ->
                                val newNode = WorkflowNode(
                                    nodeId = "n_${System.currentTimeMillis() % 100000}",
                                    type = nodeType.name,
                                    title = nodeType.defaultTitle,
                                    subtitle = nodeType.defaultSubtitle,
                                    x = 0.5,
                                    y = ((workflow.nodes.size % 5) * 0.16 + 0.15).coerceIn(0.1, 0.88),
                                    enabled = true,
                                    status = NodeRunStatus.IDLE.name
                                )
                                val newEdges = if (selectedNodeId != null) {
                                    workflow.edges + WorkflowEdge(selectedNodeId!!, newNode.nodeId, "")
                                } else workflow.edges
                                draftWorkflow = workflow.copy(nodes = workflow.nodes + newNode, edges = newEdges)
                                selectedNodeId = newNode.nodeId
                            },
                            modifier = Modifier.width(230.dp).fillMaxHeight()
                        )
                    }

                    WorkflowDottedCanvas(
                        workflow = workflow,
                        selectedNodeId = selectedNodeId,
                        runningNodeId = runningNodeId,
                        connectSourceNodeId = connectSourceNodeId,
                        reducedMotion = reducedMotion,
                        showPaletteToggle = true,
                        showInspectorToggle = true,
                        onTogglePalette = { showPaletteDrawer = !showPaletteDrawer },
                        onToggleInspector = { showInspectorPanel = !showInspectorPanel },
                        onSelectNode = { clickedId ->
                            if (connectSourceNodeId != null && connectSourceNodeId != clickedId) {
                                val edgeExists = workflow.edges.any { it.fromId == connectSourceNodeId && it.toId == clickedId }
                                if (!edgeExists) {
                                    draftWorkflow = workflow.copy(
                                        edges = workflow.edges + WorkflowEdge(connectSourceNodeId!!, clickedId, "")
                                    )
                                }
                                connectSourceNodeId = null
                                selectedNodeId = clickedId
                            } else {
                                selectedNodeId = clickedId
                            }
                        },
                        onMoveNode = { nodeId, nx, ny ->
                            draftWorkflow = workflow.copy(
                                nodes = workflow.nodes.map {
                                    if (it.nodeId == nodeId) it.copy(x = nx.toDouble(), y = ny.toDouble()) else it
                                }
                            )
                        },
                        onStartConnect = { nodeId ->
                            connectSourceNodeId = if (connectSourceNodeId == nodeId) null else nodeId
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )

                    AnimatedVisibility(visible = showInspectorPanel) {
                        val selectedNode = workflow.nodes.firstOrNull { it.nodeId == selectedNodeId }
                        SelectedBlockInspector(
                            workflow = workflow,
                            selectedNode = selectedNode,
                            onUpdateNode = { updated ->
                                draftWorkflow = workflow.copy(
                                    nodes = workflow.nodes.map { if (it.nodeId == updated.nodeId) updated else it }
                                )
                            },
                            onDeleteNode = { id ->
                                draftWorkflow = workflow.copy(
                                    nodes = workflow.nodes.filterNot { it.nodeId == id },
                                    edges = workflow.edges.filterNot { it.fromId == id || it.toId == id }
                                )
                                selectedNodeId = draftWorkflow?.nodes?.firstOrNull()?.nodeId
                            },
                            onUpdateRetry = { enabled, maxR ->
                                draftWorkflow = workflow.copy(retryEnabled = enabled, maxRetries = maxR)
                            },
                            onSaveChanges = { onSaveWorkflow(workflow) },
                            modifier = Modifier.width(290.dp).fillMaxHeight()
                        )
                    }
                }
            } else {
                // Compact phone layout: vertical stacked studio with toggleable Palette strip, large Dotted Canvas, and Inspector Card
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    // Compact horizontal node palette strip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.sidebarBackground)
                            .border(1.dp, colors.glassBorder)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tap node to add to canvas", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Text("${workflow.nodes.size} nodes • ${workflow.edges.size} links", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WorkflowNodeType.entries.forEach { nodeType ->
                                val accent = nodeType.accentColor()
                                Column(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.cardBackground)
                                        .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                                        .clickable {
                                            val newNode = WorkflowNode(
                                                nodeId = "n_${System.currentTimeMillis() % 100000}",
                                                type = nodeType.name,
                                                title = nodeType.defaultTitle,
                                                subtitle = nodeType.defaultSubtitle,
                                                x = 0.5,
                                                y = ((workflow.nodes.size % 5) * 0.16 + 0.14).coerceIn(0.1, 0.88),
                                                enabled = true,
                                                status = NodeRunStatus.IDLE.name
                                            )
                                            val newEdges = if (selectedNodeId != null) {
                                                workflow.edges + WorkflowEdge(selectedNodeId!!, newNode.nodeId, "")
                                            } else workflow.edges
                                            draftWorkflow = workflow.copy(nodes = workflow.nodes + newNode, edges = newEdges)
                                            selectedNodeId = newNode.nodeId
                                        }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(nodeType.nodeIcon(), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = nodeType.defaultTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    WorkflowDottedCanvas(
                        workflow = workflow,
                        selectedNodeId = selectedNodeId,
                        runningNodeId = runningNodeId,
                        connectSourceNodeId = connectSourceNodeId,
                        reducedMotion = reducedMotion,
                        showPaletteToggle = false,
                        showInspectorToggle = false,
                        onTogglePalette = {},
                        onToggleInspector = {},
                        onSelectNode = { clickedId ->
                            if (connectSourceNodeId != null && connectSourceNodeId != clickedId) {
                                val edgeExists = workflow.edges.any { it.fromId == connectSourceNodeId && it.toId == clickedId }
                                if (!edgeExists) {
                                    draftWorkflow = workflow.copy(
                                        edges = workflow.edges + WorkflowEdge(connectSourceNodeId!!, clickedId, "")
                                    )
                                }
                                connectSourceNodeId = null
                                selectedNodeId = clickedId
                            } else {
                                selectedNodeId = clickedId
                            }
                        },
                        onMoveNode = { nodeId, nx, ny ->
                            draftWorkflow = workflow.copy(
                                nodes = workflow.nodes.map {
                                    if (it.nodeId == nodeId) it.copy(x = nx.toDouble(), y = ny.toDouble()) else it
                                }
                            )
                        },
                        onStartConnect = { nodeId ->
                            connectSourceNodeId = if (connectSourceNodeId == nodeId) null else nodeId
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(470.dp)
                    )

                    val selectedNode = workflow.nodes.firstOrNull { it.nodeId == selectedNodeId }
                    SelectedBlockInspector(
                        workflow = workflow,
                        selectedNode = selectedNode,
                        onUpdateNode = { updated ->
                            draftWorkflow = workflow.copy(
                                nodes = workflow.nodes.map { if (it.nodeId == updated.nodeId) updated else it }
                            )
                        },
                        onDeleteNode = { id ->
                            draftWorkflow = workflow.copy(
                                nodes = workflow.nodes.filterNot { it.nodeId == id },
                                edges = workflow.edges.filterNot { it.fromId == id || it.toId == id }
                            )
                            selectedNodeId = draftWorkflow?.nodes?.firstOrNull()?.nodeId
                        },
                        onUpdateRetry = { enabled, maxR ->
                            draftWorkflow = workflow.copy(retryEnabled = enabled, maxRetries = maxR)
                        },
                        onSaveChanges = { onSaveWorkflow(workflow) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NodePalettePanel(
    query: String,
    onQueryChange: (String) -> Unit,
    onAddNode: (WorkflowNodeType) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    val filtered = WorkflowNodeType.entries.filter {
        query.isBlank() || it.defaultTitle.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true)
    }
    val grouped = filtered.groupBy { it.category }

    Column(
        modifier = modifier
            .background(colors.sidebarBackground)
            .border(1.dp, colors.glassBorder)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search nodes...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        grouped.forEach { (category, items) ->
            Text(category, style = MaterialTheme.typography.labelLarge, color = colors.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { nodeType ->
                    val accent = nodeType.accentColor()
                    Column(
                        modifier = Modifier
                            .width(94.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardBackground)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                            .clickable { onAddNode(nodeType) }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(nodeType.nodeIcon(), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = nodeType.defaultTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkflowDottedCanvas(
    workflow: AutomationWorkflow,
    selectedNodeId: String?,
    runningNodeId: String?,
    connectSourceNodeId: String?,
    reducedMotion: Boolean,
    showPaletteToggle: Boolean,
    showInspectorToggle: Boolean,
    onTogglePalette: () -> Unit,
    onToggleInspector: () -> Unit,
    onSelectNode: (String) -> Unit,
    onMoveNode: (String, Float, Float) -> Unit,
    onStartConnect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    val infinite = rememberInfiniteTransition(label = "edge_pulse")
    val pulseProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "pulse"
    )

    BoxWithConstraints(
        modifier = modifier
            .background(colors.canvasBackground)
    ) {
        val density = LocalDensity.current
        val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Dotted grid + Bezier flow connectors
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 24.dp.toPx()
            var gx = step
            while (gx < size.width) {
                var gy = step
                while (gy < size.height) {
                    drawCircle(
                        color = colors.dotGrid,
                        radius = 1.3.dp.toPx(),
                        center = Offset(gx, gy)
                    )
                    gy += step
                }
                gx += step
            }

            // Draw smooth Bezier connectors matching ChronoFlow screenshot
            val nodeMap = workflow.nodes.associateBy { it.nodeId }
            workflow.edges.forEach { edge ->
                val from = nodeMap[edge.fromId] ?: return@forEach
                val to = nodeMap[edge.toId] ?: return@forEach
                val p1 = Offset((from.x * size.width).toFloat(), (from.y * size.height).toFloat())
                val p2 = Offset((to.x * size.width).toFloat(), (to.y * size.height).toFloat())
                val midY = (p1.y + p2.y) / 2f
                val path = Path().apply {
                    moveTo(p1.x, p1.y)
                    cubicTo(p1.x, midY, p2.x, midY, p2.x, p2.y)
                }
                val isHighlighted = runningNodeId == from.nodeId || selectedNodeId == from.nodeId
                val strokeColor = if (isHighlighted) NeonBlue else Color(0xFF475569)
                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = if (isHighlighted) 2.6.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(color = NeonCyan, radius = 3.5.dp.toPx(), center = p1)
                drawCircle(color = NeonBlue, radius = 3.5.dp.toPx(), center = p2)

                if (!reducedMotion && (runningNodeId == from.nodeId || workflow.statusEnum == WorkflowStatus.ACTIVE)) {
                    val t = pulseProgress
                    val inv = 1f - t
                    val px = inv * inv * inv * p1.x +
                        3 * inv * inv * t * p1.x +
                        3 * inv * t * t * p2.x +
                        t * t * t * p2.x
                    val py = inv * inv * inv * p1.y +
                        3 * inv * inv * t * midY +
                        3 * inv * t * t * midY +
                        t * t * t * p2.y
                    drawCircle(color = NeonCyan, radius = 4.dp.toPx(), center = Offset(px, py))
                }
            }
        }

        // Floating toolbar badges on canvas
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showPaletteToggle) {
                OutlinedButton(onClick = onTogglePalette) {
                    Text("Palette", style = MaterialTheme.typography.labelSmall)
                }
            }
            if (connectSourceNodeId != null) {
                StatusPill("Tap target node to connect...", NeonCyan)
            }
        }
        if (showInspectorToggle) {
            OutlinedButton(
                onClick = onToggleInspector,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Inspector", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Render draggable nodes
        workflow.nodes.forEach { node ->
            val isSelected = node.nodeId == selectedNodeId
            val isRunning = node.nodeId == runningNodeId
            val isConnectSrc = node.nodeId == connectSourceNodeId
            val nodeType = node.nodeTypeEnum
            val accent = nodeType.accentColor()
            val isDiamond = nodeType == WorkflowNodeType.IF_ELSE

            val nodeW = if (isDiamond) 130.dp else 166.dp
            val nodeH = if (isDiamond) 72.dp else 64.dp
            val nodeWPx = with(density) { nodeW.toPx() }
            val nodeHPx = with(density) { nodeH.toPx() }

            val offsetX = ((node.x * canvasW) - nodeWPx / 2f).roundToInt()
            val offsetY = ((node.y * canvasH) - nodeHPx / 2f).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(nodeW, nodeH)
                    .pointerInput(node.nodeId, canvasW, canvasH) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val nx = (node.x.toFloat() + dragAmount.x / canvasW).coerceIn(0.12f, 0.88f)
                            val ny = (node.y.toFloat() + dragAmount.y / canvasH).coerceIn(0.08f, 0.92f)
                            onMoveNode(node.nodeId, nx, ny)
                        }
                    }
                    .clickable { onSelectNode(node.nodeId) }
            ) {
                if (isDiamond) {
                    // Diamond IF/ELSE node matching ChronoFlow "Check New User Count"
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.cardBackground)
                            .border(
                                width = if (isSelected || isRunning) 2.dp else 1.dp,
                                color = if (isSelected || isRunning) NeonBlue else NeonCyan.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .rotate(45f)
                                    .background(NeonCyan)
                            )
                            Column {
                                Text(
                                    text = node.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = node.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    val borderColor = when {
                        isConnectSrc -> NeonCyan
                        isRunning -> NeonCyan
                        isSelected -> NeonBlue
                        else -> colors.glassBorder
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (!node.enabled) colors.sidebarBackground.copy(alpha = 0.6f)
                                else colors.cardBackground
                            )
                            .border(
                                width = if (isSelected || isRunning) 2.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(nodeType.nodeIcon(), contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = node.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                when (node.statusEnum) {
                                    NodeRunStatus.SUCCESS -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(12.dp))
                                    NodeRunStatus.WARNING -> Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(12.dp))
                                    NodeRunStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = RoseError, modifier = Modifier.size(12.dp))
                                    NodeRunStatus.IDLE -> Unit
                                }
                                Text(
                                    text = if (node.statusEnum == NodeRunStatus.SUCCESS) "Success" else node.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (node.statusEnum == NodeRunStatus.SUCCESS) EmeraldSuccess else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { onStartConnect(node.nodeId) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = "Connect node",
                                tint = if (isConnectSrc) NeonCyan else colors.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedBlockInspector(
    workflow: AutomationWorkflow,
    selectedNode: WorkflowNode?,
    onUpdateNode: (WorkflowNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onUpdateRetry: (Boolean, Long) -> Unit,
    onSaveChanges: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFlowxColors.current
    Column(
        modifier = modifier
            .background(colors.sidebarBackground)
            .border(1.dp, colors.glassBorder)
            .padding(14.dp)
            .then(
                if (modifier == Modifier.fillMaxWidth()) Modifier else Modifier.verticalScroll(rememberScrollState())
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Selected Block", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
        if (selectedNode == null) {
            Text("Tap any node on the canvas to configure it.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        } else {
            Text(selectedNode.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Block", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                Switch(
                    checked = selectedNode.enabled,
                    onCheckedChange = { onUpdateNode(selectedNode.copy(enabled = it)) }
                )
            }

            OutlinedTextField(
                value = selectedNode.title,
                onValueChange = { onUpdateNode(selectedNode.copy(title = it)) },
                label = { Text("Block Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = selectedNode.subtitle,
                onValueChange = { onUpdateNode(selectedNode.copy(subtitle = it)) },
                label = { Text("Subtitle / Trigger Rule") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = selectedNode.configTarget,
                onValueChange = { onUpdateNode(selectedNode.copy(configTarget = it)) },
                label = { Text("Target / Condition") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = selectedNode.configDetail,
                onValueChange = { onUpdateNode(selectedNode.copy(configDetail = it)) },
                label = { Text("Action Payload / Prompt") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // JSON Payload Editor Preview (matching ChronoFlow right inspector)
            Text("JSON Payload Preview", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.canvasBackground)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                val jsonPreview = """
                    {
                      "nodeId": "${selectedNode.nodeId}",
                      "type": "${selectedNode.type}",
                      "enabled": ${selectedNode.enabled},
                      "target": "${selectedNode.configTarget}",
                      "retryPolicy": {
                        "enabled": ${workflow.retryEnabled},
                        "maxRetries": ${workflow.maxRetries}
                      }
                    }
                """.trimIndent()
                Text(
                    text = jsonPreview,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Auto-Retry (${workflow.maxRetries}x)", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                Switch(
                    checked = workflow.retryEnabled,
                    onCheckedChange = { onUpdateRetry(it, workflow.maxRetries) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveChanges,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White)
                ) {
                    Text("Save Changes")
                }
                OutlinedButton(
                    onClick = { onDeleteNode(selectedNode.nodeId) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete node", tint = colors.error, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
