package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SocialPlatform(
    val displayName: String,
    val maxCaptionChars: Int,
    val supportedMediaLabel: String,
    val oauthLabel: String
) {
    YOUTUBE("YouTube", 5000, "Video & Shorts", "Google OAuth 2.0"),
    FACEBOOK("Facebook", 2200, "Text, Image & Video", "Meta Graph OAuth"),
    TIKTOK("TikTok", 2200, "Vertical Video", "TikTok Login Kit OAuth"),
    INSTAGRAM("Instagram", 2200, "Image, Video & Reels", "Instagram Professional OAuth");

    companion object {
        fun safeValueOf(raw: String): SocialPlatform =
            enumValues<SocialPlatform>().firstOrNull { it.name == raw } ?: YOUTUBE
    }
}

enum class ConnectionStatus(val label: String) {
    DISCONNECTED("Disconnected"),
    DEMO_CONNECTED("Demo Mode"),
    OAUTH_CONFIGURED("OAuth Configured");

    companion object {
        fun safeValueOf(raw: String): ConnectionStatus =
            enumValues<ConnectionStatus>().firstOrNull { it.name == raw } ?: DISCONNECTED
    }
}

enum class MediaType(val label: String) {
    TEXT("Text"),
    IMAGE("Image"),
    VIDEO("Video"),
    REEL("Reel");

    companion object {
        fun safeValueOf(raw: String): MediaType =
            enumValues<MediaType>().firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class PostStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    PENDING("Pending"),
    PUBLISHED("Published"),
    FAILED("Failed");

    companion object {
        fun safeValueOf(raw: String): PostStatus =
            enumValues<PostStatus>().firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class YoutubePrivacy(val label: String) {
    PUBLIC("Public"),
    UNLISTED("Unlisted"),
    PRIVATE("Private");

    companion object {
        fun safeValueOf(raw: String): YoutubePrivacy =
            enumValues<YoutubePrivacy>().firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class WorkflowStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    DRAFT("Draft");

    companion object {
        fun safeValueOf(raw: String): WorkflowStatus =
            enumValues<WorkflowStatus>().firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class NodeRunStatus(val label: String) {
    IDLE("Idle"),
    SUCCESS("Success"),
    WARNING("Warning"),
    FAILED("Failed");

    companion object {
        fun safeValueOf(raw: String): NodeRunStatus =
            enumValues<NodeRunStatus>().firstOrNull { it.name == raw } ?: IDLE
    }
}

enum class WorkflowNodeType(
    val category: String,
    val defaultTitle: String,
    val defaultSubtitle: String
) {
    SCHEDULE_TRIGGER("Triggers", "Schedule Trigger", "Every morning 9:00 AM"),
    MANUAL_TRIGGER("Triggers", "Manual Trigger", "Run on button tap"),
    NEW_CONTENT_TRIGGER("Triggers", "New Content Trigger", "On publisher queue item"),
    AI_CAPTION_GENERATOR("AI Studio", "AI Caption Generator", "Gemini Flash prompt"),
    HASHTAG_GENERATOR("AI Studio", "Hashtag Generator", "Auto-tag trending topics"),
    YOUTUBE_PUBLISHING("Social Actions", "YouTube Publishing", "Upload video & metadata"),
    FACEBOOK_PUBLISHING("Social Actions", "Facebook Publishing", "Post to connected Page"),
    TIKTOK_PUBLISHING("Social Actions", "TikTok Publishing", "Publish vertical clip"),
    INSTAGRAM_PUBLISHING("Social Actions", "Instagram Publishing", "Publish Reel or Post"),
    DELAY("Logic", "Delay", "Wait 15 minutes"),
    IF_ELSE("Logic", "IF / ELSE", "Check engagement score"),
    NOTIFICATION("System", "Notification", "Send status alert"),
    END_WORKFLOW("System", "End Workflow", "Complete pipeline");

    companion object {
        fun safeValueOf(raw: String): WorkflowNodeType =
            enumValues<WorkflowNodeType>().firstOrNull { it.name == raw } ?: MANUAL_TRIGGER
    }
}

enum class NotificationCategory(val label: String) {
    PUBLISH_SUCCESS("Published"),
    PUBLISH_FAILED("Failed"),
    REMINDER("Reminder"),
    CONNECTION_ALERT("Connection"),
    AUTOMATION_ERROR("Automation Error");

    companion object {
        fun safeValueOf(raw: String): NotificationCategory =
            enumValues<NotificationCategory>().firstOrNull { it.name == raw } ?: REMINDER
    }
}

@Entity(tableName = "integrations")
data class SocialIntegration(
    @PrimaryKey val id: String = "",
    val platform: String = SocialPlatform.YOUTUBE.name,
    val status: String = ConnectionStatus.DISCONNECTED.name,
    val accountName: String = "",
    val accountHandle: String? = null,
    val channelOrPageId: String? = null,
    val followersCount: Long = 0L,
    val viewsCount: Long = 0L,
    val demoData: Boolean = false,
    val permissionsNote: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val platformEnum: SocialPlatform get() = SocialPlatform.safeValueOf(platform)
    val statusEnum: ConnectionStatus get() = ConnectionStatus.safeValueOf(status)
}

@Entity(tableName = "posts")
data class ScheduledPost(
    @PrimaryKey val id: String = "",
    val title: String = "",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val platforms: List<String> = listOf(SocialPlatform.YOUTUBE.name),
    val youtubeTitle: String? = null,
    val youtubePrivacy: String? = null,
    val youtubeCaption: String? = null,
    val facebookCaption: String? = null,
    val tiktokCaption: String? = null,
    val instagramCaption: String? = null,
    val mediaType: String = MediaType.TEXT.name,
    val mediaUri: String? = null,
    val status: String = PostStatus.DRAFT.name,
    val scheduledEpochMs: Long = System.currentTimeMillis(),
    val errorMessage: String? = null,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val demoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val statusEnum: PostStatus get() = PostStatus.safeValueOf(status)
    val mediaTypeEnum: MediaType get() = MediaType.safeValueOf(mediaType)
    val platformEnums: List<SocialPlatform> get() = platforms.map { SocialPlatform.safeValueOf(it) }
}

data class WorkflowNode(
    val nodeId: String = "",
    val type: String = WorkflowNodeType.MANUAL_TRIGGER.name,
    val title: String = "",
    val subtitle: String = "",
    val x: Double = 0.5,
    val y: Double = 0.2,
    val enabled: Boolean = true,
    val status: String = NodeRunStatus.IDLE.name,
    val configTarget: String = "",
    val configDetail: String = "",
    val delayMinutes: Long = 15L,
) {
    val nodeTypeEnum: WorkflowNodeType get() = WorkflowNodeType.safeValueOf(type)
    val statusEnum: NodeRunStatus get() = NodeRunStatus.safeValueOf(status)
}

data class WorkflowEdge(
    val fromId: String = "",
    val toId: String = "",
    val label: String = "",
)

@Entity(tableName = "workflows")
data class AutomationWorkflow(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val description: String = "",
    val status: String = WorkflowStatus.DRAFT.name,
    val nodes: List<WorkflowNode> = emptyList(),
    val edges: List<WorkflowEdge> = emptyList(),
    val lastRunStatus: String = NodeRunStatus.IDLE.name,
    val runCount: Long = 0L,
    val retryEnabled: Boolean = true,
    val maxRetries: Long = 3L,
    val demoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val statusEnum: WorkflowStatus get() = WorkflowStatus.safeValueOf(status)
    val lastRunEnum: NodeRunStatus get() = NodeRunStatus.safeValueOf(lastRunStatus)
}

@Entity(tableName = "executions")
data class ExecutionRecord(
    @PrimaryKey val id: String = "",
    val workflowId: String = "",
    val workflowName: String = "",
    val status: String = "SUCCESS",
    val summary: String = "",
    val durationMs: Long = 0L,
    val retryAttempt: Long = 0L,
    val demoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class AppNotification(
    @PrimaryKey val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = NotificationCategory.REMINDER.name,
    val readFlag: Boolean = false,
    val demoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.safeValueOf(category)
}
