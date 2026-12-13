package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.PreferencesRepository
import com.example.core.SoundEffectsManager
import com.example.core.UserSettings
import com.example.core.configureAppCheck
import com.example.data.repository.AiContentRepository
import com.example.data.repository.FlowxLocalRepository
import com.example.ui.components.NotificationCenterSheet
import com.example.ui.components.StudioSidebar
import com.example.ui.components.StudioTopBar
import com.example.ui.components.ToastOverlay
import com.example.ui.components.icon
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AutomationsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.IntegrationsScreen
import com.example.ui.screens.PublisherScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.FlowxTab
import com.example.ui.state.FlowxViewModel
import com.example.ui.state.StreamState
import com.example.ui.theme.FlowxTheme
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
            val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            val vm: FlowxViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        FlowxViewModel(
                            localRepo = FlowxLocalRepository(app),
                            aiRepo = AiContentRepository(),
                            prefsRepo = prefsRepo,
                            soundManager = SoundEffectsManager()
                        )
                    }
                }
            )
            FlowxTheme(darkTheme = settings.darkTheme) {
                FlowxStudioShell(vm = vm)
            }
        }
    }
}

@Composable
private fun FlowxStudioShell(vm: FlowxViewModel) {
    val colors = LocalFlowxColors.current
    val scope = rememberCoroutineScope()

    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val sidebarExpanded by vm.sidebarExpanded.collectAsStateWithLifecycle()
    val notificationOpen by vm.notificationDrawerOpen.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    val integrationsState by vm.integrationsState.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val workflowsState by vm.workflowsState.collectAsStateWithLifecycle()
    val executionsState by vm.executionsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val draftPrefill by vm.draftPrefill.collectAsStateWithLifecycle()
    val activeWorkflowId by vm.activeWorkflowId.collectAsStateWithLifecycle()
    val runningNodeId by vm.runningNodeId.collectAsStateWithLifecycle()
    val isRunningWorkflow by vm.isRunningWorkflow.collectAsStateWithLifecycle()

    val notifications = (notificationsState as? StreamState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.readFlag }

    // Custom state switching requires BackHandler on secondary screens
    BackHandler(enabled = activeTab != FlowxTab.DASHBOARD) {
        vm.navigateTo(FlowxTab.DASHBOARD)
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
    ) {
        val isCompact = maxWidth < 720.dp

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = colors.canvasBackground,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    StudioTopBar(
                        activeTab = activeTab,
                        isCompact = isCompact,
                        demoMode = settings.demoMode,
                        unreadCount = unreadCount,
                        onToggleMenu = {
                            if (isCompact) {
                                scope.launch {
                                    if (drawerState.isOpen) drawerState.close() else drawerState.open()
                                }
                            } else {
                                vm.toggleSidebar()
                            }
                        },
                        onOpenNotifications = { vm.setNotificationDrawerOpen(true) },
                        onQuickPublish = { vm.navigateTo(FlowxTab.PUBLISHER) }
                    )
                },
                bottomBar = {
                    if (isCompact) {
                        val quickTabs = listOf(
                            FlowxTab.DASHBOARD,
                            FlowxTab.PUBLISHER,
                            FlowxTab.AUTOMATIONS,
                            FlowxTab.CALENDAR,
                            FlowxTab.AI_ASSISTANT
                        )
                        NavigationBar(
                            containerColor = colors.sidebarBackground,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            quickTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { vm.navigateTo(tab) },
                                    icon = {
                                        Icon(
                                            tab.icon(),
                                            contentDescription = tab.label,
                                            tint = if (activeTab == tab) NeonCyan else colors.textSecondary
                                        )
                                    },
                                    label = { Text(tab.shortLabel, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (!isCompact) {
                            StudioSidebar(
                                activeTab = activeTab,
                                expanded = sidebarExpanded,
                                userDisplayName = "FLOWX Studio",
                                onSelectTab = { vm.navigateTo(it) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Crossfade(
                                targetState = activeTab,
                                animationSpec = tween(if (settings.reducedMotion) 0 else 220),
                                label = "tab_transition"
                            ) { tab ->
                                when (tab) {
                                    FlowxTab.DASHBOARD -> DashboardScreen(
                                        integrationsState = integrationsState,
                                        postsState = postsState,
                                        executionsState = executionsState,
                                        demoMode = settings.demoMode,
                                        onNavigate = { vm.navigateTo(it) }
                                    )
                                    FlowxTab.PUBLISHER -> PublisherScreen(
                                        integrationsState = integrationsState,
                                        postsState = postsState,
                                        prefill = draftPrefill,
                                        demoMode = settings.demoMode,
                                        onConsumePrefill = { vm.clearDraftPrefill() },
                                        onOpenAiStudio = { vm.navigateTo(FlowxTab.AI_ASSISTANT) },
                                        onPublishOrSchedule = vm::publishOrSchedulePost
                                    )
                                    FlowxTab.AUTOMATIONS -> AutomationsScreen(
                                        workflowsState = workflowsState,
                                        activeWorkflowId = activeWorkflowId,
                                        runningNodeId = runningNodeId,
                                        isRunningWorkflow = isRunningWorkflow,
                                        reducedMotion = settings.reducedMotion,
                                        onSelectWorkflow = vm::selectWorkflow,
                                        onCreateWorkflow = vm::createNewWorkflow,
                                        onSaveWorkflow = vm::saveWorkflow,
                                        onRunWorkflow = vm::runWorkflow,
                                        onTogglePause = vm::toggleWorkflowPause
                                    )
                                    FlowxTab.CALENDAR -> CalendarScreen(
                                        postsState = postsState,
                                        onReschedulePost = vm::reschedulePost,
                                        onUpdatePost = vm::updatePostDetails,
                                        onDeletePost = vm::deletePost
                                    )
                                    FlowxTab.ANALYTICS -> AnalyticsScreen(
                                        integrationsState = integrationsState,
                                        postsState = postsState,
                                        demoMode = settings.demoMode
                                    )
                                    FlowxTab.INTEGRATIONS -> IntegrationsScreen(
                                        integrationsState = integrationsState,
                                        demoMode = settings.demoMode,
                                        onUpdateConnection = vm::updateIntegrationConnection
                                    )
                                    FlowxTab.AI_ASSISTANT -> AiAssistantScreen(
                                        settings = settings,
                                        aiState = aiState,
                                        onSelectProvider = vm::setAiProvider,
                                        onGenerate = vm::generateAiContent,
                                        onSendToPublisher = vm::sendAiTextToPublisher,
                                        onOpenSettings = { vm.navigateTo(FlowxTab.SETTINGS) }
                                    )
                                    FlowxTab.HISTORY -> HistoryScreen(
                                        executionsState = executionsState,
                                        onRetryExecution = vm::retryExecution
                                    )
                                    FlowxTab.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        onSoundEnabledChange = vm::setSoundEnabled,
                                        onSoundVolumeChange = vm::setSoundVolume,
                                        onReducedMotionChange = vm::setReducedMotion,
                                        onDarkThemeChange = vm::setDarkTheme,
                                        onDemoModeChange = vm::setDemoMode,
                                        onSaveApiKey = vm::setProviderApiKey,
                                        onTestSound = vm::playClick
                                    )
                                }
                            }
                        }
                    }

                    ToastOverlay(
                        toast = toastBanner,
                        onDismiss = vm::dismissToast,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }

        if (isCompact) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = colors.sidebarBackground) {
                        Column(modifier = Modifier.fillMaxHeight()) {
                            StudioSidebar(
                                activeTab = activeTab,
                                expanded = true,
                                userDisplayName = "FLOWX Studio",
                                onSelectTab = { tab ->
                                    vm.navigateTo(tab)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }
                },
                content = mainContent
            )
        } else {
            mainContent()
        }

        if (notificationOpen) {
            NotificationCenterSheet(
                notifications = notifications,
                onMarkRead = vm::markNotificationRead,
                onDismiss = { vm.setNotificationDrawerOpen(false) }
            )
        }
    }
}
