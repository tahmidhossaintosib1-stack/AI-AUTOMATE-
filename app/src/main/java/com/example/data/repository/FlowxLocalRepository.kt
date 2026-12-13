package com.example.data.repository

import android.content.Context
import com.example.data.local.FlowxDatabase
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FlowxLocalRepository(private val db: FlowxDatabase) {
    constructor(context: Context) : this(FlowxDatabase.getInstance(context))

    fun observeIntegrations(): Flow<List<SocialIntegration>> =
        db.integrationDao().observeAll().map { list ->
            val order = SocialPlatform.entries.map { it.name }
            list.sortedBy { order.indexOf(it.platform).let { idx -> if (idx == -1) 99 else idx } }
        }

    fun observePosts(): Flow<List<ScheduledPost>> = db.postDao().observeAll()

    fun observeWorkflows(): Flow<List<AutomationWorkflow>> = db.workflowDao().observeAll()

    fun observeExecutions(): Flow<List<ExecutionRecord>> = db.executionDao().observeAll()

    fun observeNotifications(): Flow<List<AppNotification>> = db.notificationDao().observeAll()

    suspend fun saveIntegration(
        platform: SocialPlatform,
        status: ConnectionStatus,
        accountName: String,
        accountHandle: String?,
        channelOrPageId: String?,
        followersCount: Long,
        viewsCount: Long,
        demoData: Boolean,
        permissionsNote: String?
    ): Result<Unit> = runCatching {
        val docId = platform.name.lowercase()
        val existing = db.integrationDao().getById(docId)
        val now = System.currentTimeMillis()
        val model = SocialIntegration(
            id = docId,
            platform = platform.name,
            status = status.name,
            accountName = accountName.trim().ifBlank { platform.displayName }.take(120),
            accountHandle = accountHandle?.take(120),
            channelOrPageId = channelOrPageId?.take(160),
            followersCount = followersCount.coerceAtLeast(0L),
            viewsCount = viewsCount.coerceAtLeast(0L),
            demoData = demoData,
            permissionsNote = permissionsNote?.take(400),
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        db.integrationDao().upsert(model)
    }

    suspend fun createPost(post: ScheduledPost): Result<String> = runCatching {
        val docId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        val clean = post.copy(
            id = docId,
            title = post.title.trim().ifBlank { "Untitled Post" }.take(200),
            caption = post.caption.take(5000),
            platforms = post.platforms.distinct().ifEmpty { listOf(SocialPlatform.YOUTUBE.name) },
            createdAtMillis = now,
            updatedAtMillis = now
        )
        db.postDao().upsert(clean)
        docId
    }

    suspend fun reschedulePost(postId: String, newEpochMs: Long): Result<Unit> = runCatching {
        val existing = db.postDao().getById(postId) ?: error("Post not found.")
        db.postDao().upsert(
            existing.copy(
                scheduledEpochMs = newEpochMs,
                status = PostStatus.SCHEDULED.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun updatePostDetails(
        postId: String,
        title: String,
        caption: String,
        status: PostStatus
    ): Result<Unit> = runCatching {
        val existing = db.postDao().getById(postId) ?: error("Post not found.")
        db.postDao().upsert(
            existing.copy(
                title = title.trim().ifBlank { "Untitled Post" }.take(200),
                caption = caption.take(5000),
                status = status.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePost(postId: String): Result<Unit> = runCatching {
        db.postDao().deleteById(postId)
    }

    suspend fun saveWorkflow(workflow: AutomationWorkflow): Result<String> = runCatching {
        val docId = workflow.id.ifBlank {
            "wf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        }
        val now = System.currentTimeMillis()
        val clean = workflow.copy(
            id = docId,
            name = workflow.name.trim().ifBlank { "Untitled Workflow" }.take(120),
            description = workflow.description.take(400),
            nodes = workflow.nodes.take(30),
            edges = workflow.edges.take(50),
            maxRetries = workflow.maxRetries.coerceIn(0L, 10L),
            createdAtMillis = if (workflow.id.isBlank()) now else workflow.createdAtMillis,
            updatedAtMillis = now
        )
        db.workflowDao().upsert(clean)
        docId
    }

    suspend fun logExecution(record: ExecutionRecord): Result<String> = runCatching {
        val docId = "exec_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        db.executionDao().upsert(
            record.copy(
                id = docId,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        docId
    }

    suspend fun createNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        demoData: Boolean
    ): Result<Unit> = runCatching {
        val docId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        db.notificationDao().upsert(
            AppNotification(
                id = docId,
                title = title.take(140),
                message = message.take(500),
                category = category.name,
                readFlag = false,
                demoData = demoData,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = runCatching {
        db.notificationDao().markRead(notificationId, System.currentTimeMillis())
    }

    suspend fun seedDemoWorkspaceIfEmpty(demoMode: Boolean) {
        if (db.integrationDao().count() > 0) return

        val now = System.currentTimeMillis()
        val hourMs = 3_600_000L
        val dayMs = 86_400_000L

        val demoIntegrations = listOf(
            SocialIntegration(
                id = "youtube",
                platform = SocialPlatform.YOUTUBE.name,
                status = if (demoMode) ConnectionStatus.DEMO_CONNECTED.name else ConnectionStatus.DISCONNECTED.name,
                accountName = if (demoMode) "FLOWX Creator Studio (Demo)" else "Not Connected",
                accountHandle = if (demoMode) "@flowxstudio_demo" else null,
                channelOrPageId = if (demoMode) "UC_DEMO_90210" else null,
                followersCount = if (demoMode) 48200L else 0L,
                viewsCount = if (demoMode) 684200L else 0L,
                demoData = demoMode,
                permissionsNote = if (demoMode) {
                    "Demo Mode active. Connect Google OAuth 2.0 (youtube.upload & yt-analytics.readonly) for live channel publishing."
                } else {
                    "Connect Google OAuth 2.0 to select a YouTube Channel and upload videos."
                },
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            SocialIntegration(
                id = "facebook",
                platform = SocialPlatform.FACEBOOK.name,
                status = if (demoMode) ConnectionStatus.DEMO_CONNECTED.name else ConnectionStatus.DISCONNECTED.name,
                accountName = if (demoMode) "FLOWX Official Page (Demo)" else "Not Connected",
                accountHandle = if (demoMode) "fb.com/flowxautomate.demo" else null,
                channelOrPageId = if (demoMode) "PAGE_DEMO_4410" else null,
                followersCount = if (demoMode) 31900L else 0L,
                viewsCount = if (demoMode) 294500L else 0L,
                demoData = demoMode,
                permissionsNote = if (demoMode) {
                    "Demo Mode active. Meta OAuth (pages_manage_posts, pages_read_engagement) required for live Page publishing."
                } else {
                    "Connect Meta OAuth to select an eligible Facebook Page."
                },
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            SocialIntegration(
                id = "tiktok",
                platform = SocialPlatform.TIKTOK.name,
                status = if (demoMode) ConnectionStatus.DEMO_CONNECTED.name else ConnectionStatus.DISCONNECTED.name,
                accountName = if (demoMode) "@flowx.shorts (Demo)" else "Not Connected",
                accountHandle = if (demoMode) "@flowx.shorts" else null,
                channelOrPageId = if (demoMode) "TT_DEMO_772" else null,
                followersCount = if (demoMode) 94500L else 0L,
                viewsCount = if (demoMode) 1420000L else 0L,
                demoData = demoMode,
                permissionsNote = if (demoMode) {
                    "Demo Mode active. TikTok Login Kit & Content Posting API OAuth required for live video uploads."
                } else {
                    "Connect TikTok OAuth to upload vertical videos and manage captions."
                },
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            SocialIntegration(
                id = "instagram",
                platform = SocialPlatform.INSTAGRAM.name,
                status = if (demoMode) ConnectionStatus.DEMO_CONNECTED.name else ConnectionStatus.DISCONNECTED.name,
                accountName = if (demoMode) "flowx.automate (Demo)" else "Not Connected",
                accountHandle = if (demoMode) "@flowx.automate" else null,
                channelOrPageId = if (demoMode) "IG_PRO_DEMO_881" else null,
                followersCount = if (demoMode) 62400L else 0L,
                viewsCount = if (demoMode) 518900L else 0L,
                demoData = demoMode,
                permissionsNote = if (demoMode) {
                    "Demo Mode active. Instagram Professional Account + Meta Graph OAuth required for Reels & media publishing."
                } else {
                    "Connect an Instagram Professional Account for Reels, Images, and Insights."
                },
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        db.integrationDao().upsertAll(demoIntegrations)

        if (!demoMode) return

        val demoPosts = listOf(
            ScheduledPost(
                id = "demo_post_1",
                title = "AI Workflow Launch Breakdown",
                caption = "Create once, automate everywhere. Here is how our morning pipeline ships across 4 channels simultaneously.",
                hashtags = listOf("#FlowxAutomate", "#CreatorEconomy", "#Automation"),
                platforms = listOf(SocialPlatform.YOUTUBE.name, SocialPlatform.INSTAGRAM.name, SocialPlatform.TIKTOK.name),
                youtubeTitle = "How We Automate 4 Social Platforms in 60 Seconds",
                youtubePrivacy = YoutubePrivacy.PUBLIC.name,
                mediaType = MediaType.VIDEO.name,
                status = PostStatus.PUBLISHED.name,
                scheduledEpochMs = now - dayMs,
                viewsCount = 148200L,
                likesCount = 12450L,
                commentsCount = 840L,
                sharesCount = 1920L,
                demoData = true,
                createdAtMillis = now - dayMs,
                updatedAtMillis = now - dayMs
            ),
            ScheduledPost(
                id = "demo_post_2",
                title = "Behind the Scenes: Studio Tour",
                caption = "Zero-friction content calendar + AI caption studio. Drop a comment if you want the workflow template!",
                hashtags = listOf("#ContentCreator", "#Productivity", "#Reels"),
                platforms = listOf(SocialPlatform.INSTAGRAM.name, SocialPlatform.FACEBOOK.name),
                mediaType = MediaType.REEL.name,
                status = PostStatus.SCHEDULED.name,
                scheduledEpochMs = now + 4 * hourMs,
                demoData = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ScheduledPost(
                id = "demo_post_3",
                title = "5 Hooks That Triple Retention",
                caption = "Stop losing viewers in the first 3 seconds. Save these 5 proven opening frameworks.",
                hashtags = listOf("#TikTokTips", "#YouTubeShorts", "#Growth"),
                platforms = listOf(SocialPlatform.TIKTOK.name, SocialPlatform.YOUTUBE.name),
                youtubeTitle = "5 Video Hooks That Triple Watch Time",
                youtubePrivacy = YoutubePrivacy.PUBLIC.name,
                mediaType = MediaType.VIDEO.name,
                status = PostStatus.SCHEDULED.name,
                scheduledEpochMs = now + dayMs,
                demoData = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ScheduledPost(
                id = "demo_post_4",
                title = "Weekly Creator Digest Carousel",
                caption = "Top algorithm shifts across YouTube Shorts, Reels, and TikTok this week.",
                hashtags = listOf("#SocialMediaStrategy", "#CreatorNews"),
                platforms = listOf(SocialPlatform.FACEBOOK.name, SocialPlatform.INSTAGRAM.name),
                mediaType = MediaType.IMAGE.name,
                status = PostStatus.PENDING.name,
                scheduledEpochMs = now + 2 * dayMs,
                demoData = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ScheduledPost(
                id = "demo_post_5",
                title = "Unlinked Channel Upload Test",
                caption = "Testing permission validation when OAuth token expires.",
                hashtags = listOf("#DevTest"),
                platforms = listOf(SocialPlatform.TIKTOK.name),
                mediaType = MediaType.VIDEO.name,
                status = PostStatus.FAILED.name,
                scheduledEpochMs = now - 6 * hourMs,
                errorMessage = "OAuth token missing: Connect TikTok Login Kit OAuth to publish live videos.",
                demoData = true,
                createdAtMillis = now,
                updatedAtMillis = now
            ),
            ScheduledPost(
                id = "demo_post_6",
                title = "Q1 Product Roadmap Teaser",
                caption = "Drafting announcement copy for all 4 connected channels.",
                hashtags = listOf("#Roadmap", "#SaaS"),
                platforms = listOf(SocialPlatform.YOUTUBE.name, SocialPlatform.FACEBOOK.name, SocialPlatform.TIKTOK.name, SocialPlatform.INSTAGRAM.name),
                mediaType = MediaType.TEXT.name,
                status = PostStatus.DRAFT.name,
                scheduledEpochMs = now + 3 * dayMs,
                demoData = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        db.postDao().upsertAll(demoPosts)

        val mainWorkflow = AutomationWorkflow(
            id = "demo_wf_1",
            name = "Omnichannel Viral Pipeline",
            description = "Triggers every morning, generates AI captions & hashtags, branches on readiness, and publishes across YouTube, Instagram & TikTok.",
            status = WorkflowStatus.ACTIVE.name,
            nodes = listOf(
                WorkflowNode("n_sched", WorkflowNodeType.SCHEDULE_TRIGGER.name, "Schedule Trigger", "every morning 09:00", 0.50, 0.08, true, NodeRunStatus.SUCCESS.name, "09:00 UTC Daily", "Runs daily for queued content"),
                WorkflowNode("n_if", WorkflowNodeType.IF_ELSE.name, "Check Queue & Media", "mediaReady == true", 0.50, 0.28, true, NodeRunStatus.IDLE.name, "mediaReady == true", "Routes approved posts to AI studio"),
                WorkflowNode("n_ai", WorkflowNodeType.AI_CAPTION_GENERATOR.name, "AI Caption Studio", "Success • 9:41 AM", 0.26, 0.50, true, NodeRunStatus.SUCCESS.name, "Gemini Flash", "Optimize hook + platform tone"),
                WorkflowNode("n_delay", WorkflowNodeType.DELAY.name, "Smart Delay", "Wait 15m peak window", 0.74, 0.50, true, NodeRunStatus.WARNING.name, "15 minutes", "Fallback wait when queue empty", 15L),
                WorkflowNode("n_yt", WorkflowNodeType.YOUTUBE_PUBLISHING.name, "YouTube Publishing", "Shorts + Tags + Public", 0.26, 0.72, true, NodeRunStatus.SUCCESS.name, "YouTube Channel", "Auto-attach SEO description"),
                WorkflowNode("n_ig", WorkflowNodeType.INSTAGRAM_PUBLISHING.name, "Instagram Reels", "Sync caption & hashtags", 0.74, 0.72, true, NodeRunStatus.IDLE.name, "Instagram Pro", "Cross-post vertical Reel"),
                WorkflowNode("n_end", WorkflowNodeType.END_WORKFLOW.name, "Update Analytics & End", "Notify creator", 0.50, 0.90, true, NodeRunStatus.SUCCESS.name, "All Channels", "Log audit record & chime")
            ),
            edges = listOf(
                WorkflowEdge("n_sched", "n_if", ""),
                WorkflowEdge("n_if", "n_ai", "TRUE"),
                WorkflowEdge("n_if", "n_delay", "ELSE"),
                WorkflowEdge("n_ai", "n_yt", ""),
                WorkflowEdge("n_delay", "n_ig", ""),
                WorkflowEdge("n_yt", "n_end", ""),
                WorkflowEdge("n_ig", "n_end", "")
            ),
            lastRunStatus = NodeRunStatus.SUCCESS.name,
            runCount = 18L,
            retryEnabled = true,
            maxRetries = 3L,
            demoData = true,
            createdAtMillis = now,
            updatedAtMillis = now
        )

        val secondWorkflow = AutomationWorkflow(
            id = "demo_wf_2",
            name = "TikTok to Facebook Cross-Post",
            description = "Detects new vertical clips, generates hashtags, and schedules Facebook Page cross-post.",
            status = WorkflowStatus.PAUSED.name,
            nodes = listOf(
                WorkflowNode("w2_trig", WorkflowNodeType.NEW_CONTENT_TRIGGER.name, "New Content Trigger", "On TikTok clip upload", 0.50, 0.14, true, NodeRunStatus.SUCCESS.name),
                WorkflowNode("w2_hash", WorkflowNodeType.HASHTAG_GENERATOR.name, "Hashtag Generator", "10 high-reach tags", 0.50, 0.40, true, NodeRunStatus.IDLE.name),
                WorkflowNode("w2_fb", WorkflowNodeType.FACEBOOK_PUBLISHING.name, "Facebook Publishing", "Post to Brand Page", 0.50, 0.66, true, NodeRunStatus.IDLE.name),
                WorkflowNode("w2_notif", WorkflowNodeType.NOTIFICATION.name, "Notification", "Send completion alert", 0.50, 0.88, true, NodeRunStatus.IDLE.name)
            ),
            edges = listOf(
                WorkflowEdge("w2_trig", "w2_hash", ""),
                WorkflowEdge("w2_hash", "w2_fb", ""),
                WorkflowEdge("w2_fb", "w2_notif", "")
            ),
            lastRunStatus = NodeRunStatus.IDLE.name,
            runCount = 6L,
            retryEnabled = true,
            maxRetries = 2L,
            demoData = true,
            createdAtMillis = now - hourMs,
            updatedAtMillis = now - hourMs
        )
        db.workflowDao().upsertAll(listOf(mainWorkflow, secondWorkflow))

        db.executionDao().upsertAll(
            listOf(
                ExecutionRecord("demo_exec_1", "demo_wf_1", "Omnichannel Viral Pipeline", "SUCCESS", "[DEMO] Executed 7 nodes across YouTube & Instagram in Demo Mode.", 1420L, 0L, true, now - hourMs, now - hourMs),
                ExecutionRecord("demo_exec_2", "demo_wf_2", "TikTok to Facebook Cross-Post", "FAILED", "[DEMO] Halted at TikTok node: Missing live TikTok OAuth token (Demo retry exhausted).", 890L, 2L, true, now - 2 * hourMs, now - 2 * hourMs)
            )
        )

        db.notificationDao().upsertAll(
            listOf(
                AppNotification("demo_notif_1", "Demo Mode Active", "Sample analytics, posts, and workflows are loaded for testing. Connect official OAuth accounts in Integrations anytime.", NotificationCategory.CONNECTION_ALERT.name, false, true, now, now),
                AppNotification("demo_notif_2", "Published: AI Workflow Launch Breakdown", "[DEMO] Completed multi-platform simulation for YouTube, Instagram, and TikTok.", NotificationCategory.PUBLISH_SUCCESS.name, false, true, now - hourMs, now - hourMs),
                AppNotification("demo_notif_3", "Upcoming Post in 4 Hours", "Behind the Scenes: Studio Tour is scheduled for Instagram & Facebook.", NotificationCategory.REMINDER.name, true, true, now - 2 * hourMs, now - 2 * hourMs)
            )
        )
    }
}
