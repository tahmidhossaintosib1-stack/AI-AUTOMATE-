package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ConnectionStatus
import com.example.data.model.MediaType
import com.example.data.model.PostStatus
import com.example.data.model.ScheduledPost
import com.example.data.model.SocialIntegration
import com.example.data.model.SocialPlatform
import com.example.data.model.YoutubePrivacy
import com.example.ui.components.GlassCard
import com.example.ui.components.PlatformBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.brandColor
import com.example.ui.components.brandIcon
import com.example.ui.state.FlowxTab
import com.example.ui.state.PublisherDraftPrefill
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
fun PublisherScreen(
    integrationsState: StreamState<List<SocialIntegration>>,
    postsState: StreamState<List<ScheduledPost>>,
    prefill: PublisherDraftPrefill?,
    demoMode: Boolean,
    onConsumePrefill: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onPublishOrSchedule: (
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
    ) -> Unit
) {
    val colors = LocalFlowxColors.current
    val integrations = (integrationsState as? StreamState.Success)?.data.orEmpty()
    val posts = (postsState as? StreamState.Success)?.data.orEmpty()

    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var hashtagsInput by remember { mutableStateOf("#FlowxAutomate #CreatorStudio") }
    var selectedPlatforms by remember { mutableStateOf(setOf(SocialPlatform.YOUTUBE, SocialPlatform.INSTAGRAM)) }
    var activeCustomizeTab by remember { mutableStateOf<SocialPlatform?>(null) }
    var ytCaption by remember { mutableStateOf("") }
    var fbCaption by remember { mutableStateOf("") }
    var ttCaption by remember { mutableStateOf("") }
    var igCaption by remember { mutableStateOf("") }
    var ytTitle by remember { mutableStateOf("") }
    var ytPrivacy by remember { mutableStateOf(YoutubePrivacy.PUBLIC) }
    var mediaType by remember { mutableStateOf(MediaType.IMAGE) }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var scheduleOffsetHours by remember { mutableIntStateOf(6) }
    var scheduledEpochMs by remember { mutableLongStateOf(System.currentTimeMillis() + 6 * 3_600_000L) }

    LaunchedEffect(prefill) {
        if (prefill != null) {
            if (prefill.title.isNotBlank()) title = prefill.title
            if (prefill.caption.isNotBlank()) caption = prefill.caption
            if (prefill.hashtags.isNotBlank()) hashtagsInput = prefill.hashtags
            prefill.targetPlatform?.let { selectedPlatforms = selectedPlatforms + it }
            onConsumePrefill()
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
        }
    }

    val activeCaption = when (activeCustomizeTab) {
        SocialPlatform.YOUTUBE -> ytCaption.ifBlank { caption }
        SocialPlatform.FACEBOOK -> fbCaption.ifBlank { caption }
        SocialPlatform.TIKTOK -> ttCaption.ifBlank { caption }
        SocialPlatform.INSTAGRAM -> igCaption.ifBlank { caption }
        null -> caption
    }
    val activeLimit = activeCustomizeTab?.maxCaptionChars
        ?: selectedPlatforms.minOfOrNull { it.maxCaptionChars }
        ?: 2200

    val suggestedHashtags = listOf("#Automation", "#ContentCreator", "#YouTubeShorts", "#Reels", "#TikTokGrowth", "#SocialMediaTips")

    val validationWarnings = remember(selectedPlatforms, mediaType, caption, ytTitle, integrations, demoMode) {
        buildList {
            if (selectedPlatforms.isEmpty()) add("Select at least one platform.")
            if (SocialPlatform.YOUTUBE in selectedPlatforms && mediaType == MediaType.TEXT) {
                add("YouTube requires Video/Reel media; text-only posts are not supported by YouTube API.")
            }
            if (SocialPlatform.TIKTOK in selectedPlatforms && mediaType != MediaType.VIDEO && mediaType != MediaType.REEL) {
                add("TikTok Content Posting API requires vertical Video or Reel media.")
            }
            if (SocialPlatform.YOUTUBE in selectedPlatforms && ytTitle.isBlank() && title.isBlank()) {
                add("Provide a Video Title for YouTube.")
            }
            if (caption.length > activeLimit) {
                add("Caption exceeds $activeLimit character limit.")
            }
            if (!demoMode) {
                val disconnected = selectedPlatforms.filter { p ->
                    integrations.firstOrNull { it.platform == p.name }?.statusEnum == ConnectionStatus.DISCONNECTED
                }
                if (disconnected.isNotEmpty()) {
                    add("Disconnected in Live Mode: ${disconnected.joinToString { it.displayName }}.")
                }
            }
        }
    }

    val dateFormatter = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(glowColor = NeonPurple) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Universal Content Publisher", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("Prepare once, customize per platform, preview & dispatch.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        OutlinedButton(onClick = onOpenAiStudio) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI Assist")
                        }
                    }

                    // Strict 4-platform selection
                    Text("Target Platforms", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SocialPlatform.entries.forEach { platform ->
                            val selected = platform in selectedPlatforms
                            val accent = platform.brandColor()
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accent.copy(alpha = 0.2f) else colors.sidebarBackground)
                                    .border(1.dp, if (selected) accent else colors.glassBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedPlatforms = if (selected && selectedPlatforms.size > 1) {
                                            selectedPlatforms - platform
                                        } else {
                                            selectedPlatforms + platform
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("publisher_platform_${platform.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(platform.brandIcon(), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(platform.displayName, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = accent, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    // Media Picker & Type
                    Text("Media Attachment & Preview", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MediaType.entries.forEach { type ->
                            FilterChip(
                                selected = mediaType == type,
                                onClick = { mediaType = type },
                                label = { Text(type.label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                                mediaType = MediaType.IMAGE
                            }
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Image")
                        }
                        OutlinedButton(
                            onClick = {
                                mediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                                mediaType = MediaType.VIDEO
                            }
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pick Video")
                        }
                    }

                    if (selectedMediaUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = selectedMediaUri,
                                contentDescription = "Selected media preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            StatusPill(
                                label = mediaType.label,
                                accent = NeonCyan,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Campaign / Post Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publisher_title_input")
                    )

                    if (SocialPlatform.YOUTUBE in selectedPlatforms) {
                        OutlinedTextField(
                            value = ytTitle,
                            onValueChange = { ytTitle = it },
                            label = { Text("YouTube Video Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            YoutubePrivacy.entries.forEach { priv ->
                                FilterChip(
                                    selected = ytPrivacy == priv,
                                    onClick = { ytPrivacy = priv },
                                    label = { Text("YT: ${priv.label}") }
                                )
                            }
                        }
                    }

                    // Customize per-platform tabs
                    Text("Caption Editor", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = activeCustomizeTab == null,
                            onClick = { activeCustomizeTab = null },
                            label = { Text("Master Caption") }
                        )
                        selectedPlatforms.forEach { platform ->
                            FilterChip(
                                selected = activeCustomizeTab == platform,
                                onClick = { activeCustomizeTab = platform },
                                label = { Text("${platform.displayName} Override") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = when (activeCustomizeTab) {
                            SocialPlatform.YOUTUBE -> ytCaption
                            SocialPlatform.FACEBOOK -> fbCaption
                            SocialPlatform.TIKTOK -> ttCaption
                            SocialPlatform.INSTAGRAM -> igCaption
                            null -> caption
                        },
                        onValueChange = { newVal ->
                            when (activeCustomizeTab) {
                                SocialPlatform.YOUTUBE -> ytCaption = newVal
                                SocialPlatform.FACEBOOK -> fbCaption = newVal
                                SocialPlatform.TIKTOK -> ttCaption = newVal
                                SocialPlatform.INSTAGRAM -> igCaption = newVal
                                null -> caption = newVal
                            }
                        },
                        label = {
                            Text(
                                if (activeCustomizeTab == null) "Master Caption"
                                else "${activeCustomizeTab!!.displayName} Custom Caption (leave blank to inherit Master)"
                            )
                        },
                        minLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publisher_caption_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Characters: ${activeCaption.length} / $activeLimit",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeCaption.length > activeLimit) colors.error else colors.textMuted
                        )
                        Text(
                            if (activeCustomizeTab == null) "Applies to all selected" else "Platform override active",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }

                    OutlinedTextField(
                        value = hashtagsInput,
                        onValueChange = { hashtagsInput = it },
                        label = { Text("Hashtags (space or comma separated)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedHashtags.forEach { tag ->
                            StatusPill(
                                label = "+ $tag",
                                accent = NeonCyan,
                                modifier = Modifier.clickable {
                                    if (!hashtagsInput.contains(tag)) {
                                        hashtagsInput = "$hashtagsInput $tag".trim()
                                    }
                                }
                            )
                        }
                    }

                    if (validationWarnings.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.warning.copy(alpha = 0.12f))
                                .border(1.dp, colors.warning.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
                                Text("Platform Validation", style = MaterialTheme.typography.labelLarge, color = colors.warning)
                            }
                            validationWarnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                            }
                        }
                    }

                    // Schedule time presets
                    Text("Schedule Window: ${dateFormatter.format(Date(scheduledEpochMs))}", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 6, 24, 48, 72).forEach { hrs ->
                            FilterChip(
                                selected = scheduleOffsetHours == hrs,
                                onClick = {
                                    scheduleOffsetHours = hrs
                                    scheduledEpochMs = System.currentTimeMillis() + hrs * 3_600_000L
                                },
                                label = { Text("+${hrs}h") }
                            )
                        }
                    }

                    // Action Buttons
                    val parsedTags = hashtagsInput
                        .split(" ", ",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .map { if (it.startsWith("#")) it else "#$it" }
                        .distinct()

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onPublishOrSchedule(
                                    title, caption, parsedTags, selectedPlatforms.toList(),
                                    ytTitle, ytPrivacy, ytCaption, fbCaption, ttCaption, igCaption,
                                    mediaType, selectedMediaUri?.toString(), PostStatus.DRAFT, scheduledEpochMs
                                )
                            },
                            modifier = Modifier.testTag("publisher_save_draft_button")
                        ) {
                            Icon(Icons.Rounded.Drafts, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Draft")
                        }

                        Button(
                            onClick = {
                                onPublishOrSchedule(
                                    title, caption, parsedTags, selectedPlatforms.toList(),
                                    ytTitle, ytPrivacy, ytCaption, fbCaption, ttCaption, igCaption,
                                    mediaType, selectedMediaUri?.toString(), PostStatus.SCHEDULED, scheduledEpochMs
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White),
                            modifier = Modifier.testTag("publisher_schedule_button")
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Schedule Post")
                        }

                        Button(
                            onClick = {
                                onPublishOrSchedule(
                                    title, caption, parsedTags, selectedPlatforms.toList(),
                                    ytTitle, ytPrivacy, ytCaption, fbCaption, ttCaption, igCaption,
                                    mediaType, selectedMediaUri?.toString(), PostStatus.PUBLISHED, System.currentTimeMillis()
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White),
                            modifier = Modifier.testTag("publisher_publish_now_button")
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (demoMode) "Demo Publish" else "Publish Queue")
                        }
                    }
                }
            }
        }

        // Publishing Queue preview
        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publishing Queue (${posts.size})", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    posts.take(6).forEach { post ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.sidebarBackground)
                                .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(post.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    post.platformEnums.forEach { PlatformBadge(it, compact = true) }
                                }
                                if (!post.errorMessage.isNullOrBlank()) {
                                    Text(post.errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.error)
                                }
                            }
                            StatusPill(
                                post.statusEnum.label,
                                when (post.statusEnum) {
                                    PostStatus.PUBLISHED -> colors.success
                                    PostStatus.FAILED -> colors.error
                                    PostStatus.SCHEDULED -> NeonBlue
                                    PostStatus.PENDING -> colors.warning
                                    PostStatus.DRAFT -> colors.textMuted
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
