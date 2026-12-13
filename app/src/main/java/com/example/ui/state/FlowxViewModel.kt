package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiProvider
import com.example.core.PreferencesRepository
import com.example.core.SoundCue
import com.example.core.SoundEffectsManager
import com.example.core.UserSettings
import com.example.data.model.AppNotification
import com.example.data.model.AutomationWorkflow
import com.example.data.model.ConnectionStatus
import com.example.data.model.ExecutionRecord
import com.example.data.model.MediaType
import com.example.data.model.NodeRunStatus
import com.example.data.model.NotificationCategory
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.SocialIntegration
import com.example.data.model.SocialPlatform
import com.example.data.model.WorkflowEdge
import com.example.data.model.WorkflowNode
import com.example.data.model.WorkflowNodeType
import com.example.data.model.WorkflowStatus
import com.example.data.model.YoutubePrivacy
import com.example.data.repository.AiContentRepository
import com.example.data.repository.AiToolMode
import com.example.data.repository.FlowxLocalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FlowxTab(val label: String, val shortLabel: String) {
    DASHBOARD("Dashboard", "Home"),
    PUBLISHER("Publisher", "Publish"),
    AUTOMATIONS("Automations", "Flows"),
    CALENDAR("Calendar", "Calendar"),
    ANALYTICS("Analytics", "Stats"),
    INTEGRATIONS("Integrations", "Connect"),
    AI_ASSISTANT("AI Assistant", "AI"),
    HISTORY("History", "History"),
    SETTINGS("Settings", "Settings")
}

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class ToastBanner(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String = "",
    val isError: Boolean = false
)

data class PublisherDraftPrefill(
    val title: String = "",
    val caption: String = "",
    val hashtags: String = "",
    val targetPlatform: SocialPlatform? = null
)

class FlowxViewModel(
    private val localRepo: FlowxLocalRepository,
    private val aiRepo: AiContentRepository,
    private val prefsRepo: PreferencesRepository,
    private val soundManager: SoundEffectsManager
) : ViewModel() {

    private val _activeTab = MutableStateFlow(FlowxTab.DASHBOARD)
    val activeTab: StateFlow<FlowxTab> = _activeTab.asStateFlow()

    private val _sidebarExpanded = MutableStateFlow(true)
    val sidebarExpanded: StateFlow<Boolean> = _sidebarExpanded.asStateFlow()

    private val _notificationDrawerOpen = MutableStateFlow(false)
    val notificationDrawerOpen: StateFlow<Boolean> = _notificationDrawerOpen.asStateFlow()

    private val _toastBanner = MutableStateFlow<ToastBanner?>(null)
    val toastBanner: StateFlow<ToastBanner?> = _toastBanner.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _draftPrefill = MutableStateFlow<PublisherDraftPrefill?>(null)
    val draftPrefill: StateFlow<PublisherDraftPrefill?> = _draftPrefill.asStateFlow()

    private val _activeWorkflowId = MutableStateFlow<String?>(null)
    val activeWorkflowId: StateFlow<String?> = _activeWorkflowId.asStateFlow()

    private val _runningNodeId = MutableStateFlow<String?>(null)
    val runningNodeId: StateFlow<String?> = _runningNodeId.asStateFlow()

    private val _isRunningWorkflow = MutableStateFlow(false)
    val isRunningWorkflow: StateFlow<Boolean> = _isRunningWorkflow.asStateFlow()

    val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())

    private fun <T> Flow<List<T>>.toStreamState(label: String): StateFlow<StreamState<List<T>>> =
        map<List<T>, StreamState<List<T>>> { StreamState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w("FlowxVM", "Error observing $label", error)
                emit(StreamState.Error(error.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Loading)

    val integrationsState: StateFlow<StreamState<List<SocialIntegration>>> =
        localRepo.observeIntegrations().toStreamState("integrations")

    val postsState: StateFlow<StreamState<List<ScheduledPost>>> =
        localRepo.observePosts().toStreamState("posts")

    val workflowsState: StateFlow<StreamState<List<AutomationWorkflow>>> =
        localRepo.observeWorkflows().toStreamState("workflows")

    val executionsState: StateFlow<StreamState<List<ExecutionRecord>>> =
        localRepo.observeExecutions().toStreamState("executions")

    val notificationsState: StateFlow<StreamState<List<AppNotification>>> =
        localRepo.observeNotifications().toStreamState("notifications")

    init {
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { s ->
                soundManager.enabled = s.soundEnabled
                soundManager.volume = s.soundVolume
            }
        }
        viewModelScope.launch {
            val initialSettings = prefsRepo.settingsFlow.first()
            localRepo.seedDemoWorkspaceIfEmpty(initialSettings.demoMode)
        }
    }

    fun playClick() = soundManager.play(SoundCue.CLICK)

    fun navigateTo(tab: FlowxTab) {
        soundManager.play(SoundCue.CLICK)
        _activeTab.value = tab
    }

    fun toggleSidebar() {
        soundManager.play(SoundCue.CLICK)
        _sidebarExpanded.value = !_sidebarExpanded.value
    }

    fun setNotificationDrawerOpen(open: Boolean) {
        soundManager.play(SoundCue.CLICK)
        _notificationDrawerOpen.value = open
    }

    fun selectWorkflow(id: String) {
        soundManager.play(SoundCue.CLICK)
        _activeWorkflowId.value = id
    }

    fun dismissToast() {
        _toastBanner.value = null
    }

    private fun showToast(title: String, subtitle: String = "", isError: Boolean = false) {
        soundManager.play(if (isError) SoundCue.ERROR else SoundCue.SUCCESS)
        val banner = ToastBanner(title = title, subtitle = subtitle, isError = isError)
        _toastBanner.value = banner
        viewModelScope.launch {
            delay(3600L)
            if (_toastBanner.value?.id == banner.id) {
                _toastBanner.value = null
            }
        }
    }

    // --- Integrations ---

    fun updateIntegrationConnection(
        platform: SocialPlatform,
        status: ConnectionStatus,
        accountName: String,
        accountHandle: String?,
        channelOrPageId: String?,
        permissionsNote: String?
    ) {
        viewModelScope.launch {
            val currentList = (integrationsState.value as? StreamState.Success)?.data.orEmpty()
            val existing = currentList.firstOrNull { it.platform == platform.name }
            val isDemo = status == ConnectionStatus.DEMO_CONNECTED
            val followers = when (status) {
                ConnectionStatus.DISCONNECTED -> 0L
                ConnectionStatus.DEMO_CONNECTED -> existing?.followersCount?.takeIf { it > 0L } ?: 24500L
                ConnectionStatus.OAUTH_CONFIGURED -> existing?.followersCount ?: 0L
            }
            val views = when (status) {
                ConnectionStatus.DISCONNECTED -> 0L
                ConnectionStatus.DEMO_CONNECTED -> existing?.viewsCount?.takeIf { it > 0L } ?: 195000L
                ConnectionStatus.OAUTH_CONFIGURED -> existing?.viewsCount ?: 0L
            }

            val result = localRepo.saveIntegration(
                platform = platform,
                status = status,
                accountName = accountName,
                accountHandle = accountHandle,
                channelOrPageId = channelOrPageId,
                followersCount = followers,
                viewsCount = views,
                demoData = isDemo,
                permissionsNote = permissionsNote
            )
            if (result.isSuccess) {
                localRepo.createNotification(
                    title = "${platform.displayName}: ${status.label}",
                    message = permissionsNote ?: "Connection state updated for ${platform.displayName}.",
                    category = NotificationCategory.CONNECTION_ALERT,
                    demoData = isDemo
                )
                showToast("${platform.displayName} updated", status.label)
            } else {
                showToast("Failed to update ${platform.displayName}", result.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    // --- Universal Publisher & Calendar ---

    fun publishOrSchedulePost(
        title: String,
        caption: String,
        hashtags: List<String>,
        platforms: List<SocialPlatform>,
        youtubeTitle: String?,
        youtubePrivacy: YoutubePrivacy,
        youtubeCaption: String?,
        facebookCaption: String?,
        tiktokCaption: String?,
        instagramCaption: String?,
        mediaType: MediaType,
        mediaUri: String?,
        requestedStatus: PostStatus,
        scheduledEpochMs: Long
    ) {
        viewModelScope.launch {
            val integrations = (integrationsState.value as? StreamState.Success)?.data.orEmpty()
            val isDemoMode = settings.value.demoMode

            // Honest API validation: never fake publishing if platform is DISCONNECTED
            val disconnectedSelected = platforms.filter { p ->
                val state = integrations.firstOrNull { it.platform == p.name }?.statusEnum
                    ?: ConnectionStatus.DISCONNECTED
                state == ConnectionStatus.DISCONNECTED
            }

            var finalStatus = requestedStatus
            var errorMessage: String? = null

            if (requestedStatus == PostStatus.PUBLISHED) {
                if (disconnectedSelected.isNotEmpty() && !isDemoMode) {
                    finalStatus = PostStatus.FAILED
                    errorMessage = "Missing official OAuth connection for: ${disconnectedSelected.joinToString { it.displayName }}. Connect account or enable Demo Mode."
                } else if (!isDemoMode) {
                    // Live API credentials configured locally without server-side OAuth token exchange yet
                    finalStatus = PostStatus.PENDING
                    errorMessage = "Queued for OAuth API dispatch. Server-side token exchange required for live external upload."
                }
            }

            val post = ScheduledPost(
                title = title.trim().ifBlank { "Untitled Post" },
                caption = caption,
                hashtags = hashtags,
                platforms = platforms.map { it.name },
                youtubeTitle = youtubeTitle?.takeIf { it.isNotBlank() },
                youtubePrivacy = youtubePrivacy.name,
                youtubeCaption = youtubeCaption?.takeIf { it.isNotBlank() },
                facebookCaption = facebookCaption?.takeIf { it.isNotBlank() },
                tiktokCaption = tiktokCaption?.takeIf { it.isNotBlank() },
                instagramCaption = instagramCaption?.takeIf { it.isNotBlank() },
                mediaType = mediaType.name,
                mediaUri = mediaUri?.takeIf { it.isNotBlank() },
                status = finalStatus.name,
                scheduledEpochMs = scheduledEpochMs,
                errorMessage = errorMessage,
                viewsCount = if (finalStatus == PostStatus.PUBLISHED && isDemoMode) 1240L else 0L,
                likesCount = if (finalStatus == PostStatus.PUBLISHED && isDemoMode) 142L else 0L,
                commentsCount = if (finalStatus == PostStatus.PUBLISHED && isDemoMode) 18L else 0L,
                sharesCount = if (finalStatus == PostStatus.PUBLISHED && isDemoMode) 24L else 0L,
                demoData = isDemoMode
            )

            val res = localRepo.createPost(post)
            if (res.isSuccess) {
                val category = when (finalStatus) {
                    PostStatus.FAILED -> NotificationCategory.PUBLISH_FAILED
                    PostStatus.PUBLISHED -> NotificationCategory.PUBLISH_SUCCESS
                    else -> NotificationCategory.REMINDER
                }
                val notifMsg = errorMessage ?: when (finalStatus) {
                    PostStatus.PUBLISHED -> "[DEMO] Simulated publish across ${platforms.joinToString { it.displayName }}."
                    PostStatus.SCHEDULED -> "Scheduled for ${platforms.joinToString { it.displayName }}."
                    PostStatus.DRAFT -> "Saved draft to workspace."
                    else -> "Added to publishing queue."
                }
                localRepo.createNotification(
                    title = "${finalStatus.label}: ${post.title}",
                    message = notifMsg,
                    category = category,
                    demoData = isDemoMode
                )
                showToast(
                    title = "${finalStatus.label}: ${post.title}",
                    subtitle = notifMsg,
                    isError = finalStatus == PostStatus.FAILED
                )
            } else {
                showToast("Could not save post", res.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    fun reschedulePost(postId: String, newEpochMs: Long) {
        viewModelScope.launch {
            val res = localRepo.reschedulePost(postId, newEpochMs)
            if (res.isSuccess) {
                showToast("Post rescheduled", "Calendar updated")
            } else {
                showToast("Reschedule failed", res.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    fun updatePostDetails(postId: String, title: String, caption: String, status: PostStatus) {
        viewModelScope.launch {
            val res = localRepo.updatePostDetails(postId, title, caption, status)
            if (res.isSuccess) {
                showToast("Post updated", status.label)
            } else {
                showToast("Update failed", res.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = localRepo.deletePost(postId)
            if (res.isSuccess) {
                showToast("Post deleted")
            } else {
                showToast("Delete failed", res.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    fun clearDraftPrefill() {
        _draftPrefill.value = null
    }

    fun sendAiTextToPublisher(text: String, platform: SocialPlatform) {
        _draftPrefill.value = PublisherDraftPrefill(
            title = "AI Studio Draft (${platform.displayName})",
            caption = text.take(4500),
            targetPlatform = platform
        )
        navigateTo(FlowxTab.PUBLISHER)
        showToast("Sent to Publisher", "Pre-filled for ${platform.displayName}")
    }

    // --- Automation Builder ---

    fun saveWorkflow(workflow: AutomationWorkflow) {
        viewModelScope.launch {
            val res = localRepo.saveWorkflow(workflow)
            if (res.isSuccess) {
                _activeWorkflowId.value = res.getOrNull()
                showToast("Workflow saved", workflow.name)
            } else {
                showToast("Save failed", res.exceptionOrNull()?.message.orEmpty(), isError = true)
            }
        }
    }

    fun createNewWorkflow() {
        viewModelScope.launch {
            val wf = AutomationWorkflow(
                name = "New Automation Flow",
                description = "Custom multi-platform pipeline",
                status = WorkflowStatus.DRAFT.name,
                nodes = listOf(
                    WorkflowNode(
                        nodeId = "n_${System.currentTimeMillis() % 10000}",
                        type = WorkflowNodeType.MANUAL_TRIGGER.name,
                        title = "Manual Trigger",
                        subtitle = "Tap Run to execute",
                        x = 0.50,
                        y = 0.16,
                        enabled = true,
                        status = NodeRunStatus.IDLE.name
                    ),
                    WorkflowNode(
                        nodeId = "n_${(System.currentTimeMillis() + 1) % 10000}",
                        type = WorkflowNodeType.AI_CAPTION_GENERATOR.name,
                        title = "AI Caption Generator",
                        subtitle = "Generate hook & tags",
                        x = 0.50,
                        y = 0.48,
                        enabled = true,
                        status = NodeRunStatus.IDLE.name
                    ),
                    WorkflowNode(
                        nodeId = "n_${(System.currentTimeMillis() + 2) % 10000}",
                        type = WorkflowNodeType.END_WORKFLOW.name,
                        title = "End Workflow",
                        subtitle = "Finish run",
                        x = 0.50,
                        y = 0.80,
                        enabled = true,
                        status = NodeRunStatus.IDLE.name
                    )
                ),
                edges = emptyList(),
                demoData = settings.value.demoMode
            ).let { base ->
                base.copy(
                    edges = listOf(
                        WorkflowEdge(base.nodes[0].nodeId, base.nodes[1].nodeId, ""),
                        WorkflowEdge(base.nodes[1].nodeId, base.nodes[2].nodeId, "")
                    )
                )
            }
            val res = localRepo.saveWorkflow(wf)
            if (res.isSuccess) {
                _activeWorkflowId.value = res.getOrNull()
                showToast("Created new workflow")
            }
        }
    }

    fun toggleWorkflowPause(workflow: AutomationWorkflow) {
        val next = if (workflow.statusEnum == WorkflowStatus.ACTIVE) WorkflowStatus.PAUSED else WorkflowStatus.ACTIVE
        saveWorkflow(workflow.copy(status = next.name))
    }

    fun runWorkflow(workflow: AutomationWorkflow) {
        if (_isRunningWorkflow.value) return
        if (workflow.statusEnum == WorkflowStatus.PAUSED) {
            showToast("Workflow is paused", "Resume workflow before running", isError = true)
            return
        }
        viewModelScope.launch {
            _isRunningWorkflow.value = true
            val startTime = System.currentTimeMillis()
            val integrations = (integrationsState.value as? StreamState.Success)?.data.orEmpty()
            val isDemo = settings.value.demoMode
            val updatedNodes = workflow.nodes.toMutableList()
            var encounteredError: String? = null
            val stepDuration = if (settings.value.reducedMotion) 120L else 420L

            for (i in updatedNodes.indices) {
                val node = updatedNodes[i]
                if (!node.enabled) continue
                _runningNodeId.value = node.nodeId
                soundManager.play(SoundCue.CLICK)
                delay(stepDuration)

                val requiredPlatform = when (node.nodeTypeEnum) {
                    WorkflowNodeType.YOUTUBE_PUBLISHING -> SocialPlatform.YOUTUBE
                    WorkflowNodeType.FACEBOOK_PUBLISHING -> SocialPlatform.FACEBOOK
                    WorkflowNodeType.TIKTOK_PUBLISHING -> SocialPlatform.TIKTOK
                    WorkflowNodeType.INSTAGRAM_PUBLISHING -> SocialPlatform.INSTAGRAM
                    else -> null
                }

                if (requiredPlatform != null) {
                    val conn = integrations.firstOrNull { it.platform == requiredPlatform.name }?.statusEnum
                        ?: ConnectionStatus.DISCONNECTED
                    if (conn == ConnectionStatus.DISCONNECTED && !isDemo) {
                        updatedNodes[i] = node.copy(status = NodeRunStatus.FAILED.name, subtitle = "Disconnected")
                        encounteredError = "${requiredPlatform.displayName} is disconnected. Connect OAuth or enable Demo Mode."
                        break
                    }
                }

                updatedNodes[i] = node.copy(
                    status = if (node.nodeTypeEnum == WorkflowNodeType.DELAY) NodeRunStatus.WARNING.name else NodeRunStatus.SUCCESS.name
                )
            }

            _runningNodeId.value = null
            val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(250L)
            val finalRunStatus = if (encounteredError == null) NodeRunStatus.SUCCESS else NodeRunStatus.FAILED
            val savedWf = workflow.copy(
                nodes = updatedNodes,
                lastRunStatus = finalRunStatus.name,
                runCount = workflow.runCount + 1L
            )
            localRepo.saveWorkflow(savedWf)

            val summary = encounteredError ?: if (isDemo) {
                "[DEMO] Completed ${updatedNodes.count { it.enabled }} active nodes in Demo Mode."
            } else {
                "Validated ${updatedNodes.count { it.enabled }} workflow nodes."
            }

            localRepo.logExecution(
                ExecutionRecord(
                    workflowId = workflow.id,
                    workflowName = workflow.name,
                    status = if (encounteredError == null) "SUCCESS" else "FAILED",
                    summary = summary,
                    durationMs = elapsed,
                    retryAttempt = 0L,
                    demoData = isDemo
                )
            )
            localRepo.createNotification(
                title = if (encounteredError == null) "Workflow Succeeded: ${workflow.name}" else "Workflow Failed: ${workflow.name}",
                message = summary,
                category = if (encounteredError == null) NotificationCategory.PUBLISH_SUCCESS else NotificationCategory.AUTOMATION_ERROR,
                demoData = isDemo
            )
            showToast(
                title = if (encounteredError == null) "Workflow executed" else "Workflow halted",
                subtitle = summary,
                isError = encounteredError != null
            )
            _isRunningWorkflow.value = false
        }
    }

    fun retryExecution(record: ExecutionRecord) {
        val workflows = (workflowsState.value as? StreamState.Success)?.data.orEmpty()
        val matching = workflows.firstOrNull { it.id == record.workflowId }
        if (matching != null) {
            runWorkflow(matching)
        } else {
            viewModelScope.launch {
                localRepo.logExecution(
                    record.copy(
                        id = "",
                        status = "RETRYING",
                        retryAttempt = record.retryAttempt + 1L,
                        summary = "Retry attempt #${record.retryAttempt + 1} queued."
                    )
                )
                showToast("Retry queued", record.workflowName)
            }
        }
    }

    // --- AI Content Assistant ---

    fun generateAiContent(
        mode: AiToolMode,
        topic: String,
        platform: SocialPlatform,
        tone: String
    ) {
        if (topic.isBlank()) {
            _aiState.value = AiUiState.Error("Please enter a topic, draft, or prompt first.")
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            val currentSettings = settings.value
            val prompt = aiRepo.buildPrompt(mode, topic.trim(), platform, tone)
            val result = aiRepo.generate(currentSettings, prompt) { partial ->
                _aiState.value = AiUiState.Streaming(partial)
            }
            if (result.isSuccess) {
                soundManager.play(SoundCue.SUCCESS)
                _aiState.value = AiUiState.Success(result.getOrThrow())
            } else {
                soundManager.play(SoundCue.ERROR)
                _aiState.value = AiUiState.Error(result.exceptionOrNull()?.message ?: "AI generation failed.")
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            localRepo.markNotificationRead(id)
        }
    }

    // --- Settings ---

    fun setSoundEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    fun setSoundVolume(vol: Float) = viewModelScope.launch { prefsRepo.setSoundVolume(vol) }
    fun setReducedMotion(reduced: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(reduced) }
    fun setDarkTheme(dark: Boolean) = viewModelScope.launch { prefsRepo.setDarkTheme(dark) }
    fun setDemoMode(demo: Boolean) = viewModelScope.launch {
        prefsRepo.setDemoMode(demo)
        showToast(if (demo) "Demo Mode enabled" else "Demo Mode disabled")
    }
    fun setAiProvider(provider: AiProvider) = viewModelScope.launch { prefsRepo.setAiProvider(provider) }
    fun setProviderApiKey(provider: AiProvider, key: String) = viewModelScope.launch {
        prefsRepo.setProviderApiKey(provider, key)
        showToast("${provider.displayName} key saved")
    }
}
