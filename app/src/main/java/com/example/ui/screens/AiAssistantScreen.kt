package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AiProvider
import com.example.core.UserSettings
import com.example.data.model.SocialPlatform
import com.example.data.repository.AiToolMode
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.state.AiUiState
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    settings: UserSettings,
    aiState: AiUiState,
    onSelectProvider: (AiProvider) -> Unit,
    onGenerate: (AiToolMode, String, SocialPlatform, String) -> Unit,
    onSendToPublisher: (String, SocialPlatform) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalFlowxColors.current
    val clipboard = LocalClipboardManager.current

    var selectedMode by remember { mutableStateOf(AiToolMode.CAPTION) }
    var selectedPlatform by remember { mutableStateOf(SocialPlatform.YOUTUBE) }
    var selectedTone by remember { mutableStateOf("Energetic & High-CTR") }
    var promptInput by remember { mutableStateOf("") }

    val tones = listOf("Energetic & High-CTR", "Professional SaaS", "Casual Creator", "Storytelling")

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
                            Text("AI Content Assistant", style = MaterialTheme.typography.headlineSmall, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("Powered by Gemini AI Logic & configurable 3P providers", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        StatusPill(settings.selectedAiProvider.defaultModel, NeonCyan)
                    }

                    // Configurable AI Providers
                    Text("AI Provider", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = settings.selectedAiProvider == provider,
                                onClick = { onSelectProvider(provider) },
                                label = { Text(provider.displayName.substringBefore(" (")) }
                            )
                        }
                    }

                    if (settings.selectedAiProvider.requiresUserKey) {
                        val hasKey = when (settings.selectedAiProvider) {
                            AiProvider.OPENAI -> settings.openAiKey.isNotBlank()
                            AiProvider.CLAUDE -> settings.claudeKey.isNotBlank()
                            AiProvider.GROQ -> settings.groqKey.isNotBlank()
                            AiProvider.OPENROUTER -> settings.openRouterKey.isNotBlank()
                            AiProvider.GEMINI -> true
                        }
                        if (!hasKey) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${settings.selectedAiProvider.displayName} requires your own API key.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warning,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = onOpenSettings) { Text("Add Key") }
                            }
                        }
                    }

                    // 7 AI Tool Modes
                    Text("Generator Tool", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiToolMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    // Target Platform (4 platforms)
                    Text("Target Platform", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SocialPlatform.entries.forEach { platform ->
                            FilterChip(
                                selected = selectedPlatform == platform,
                                onClick = { selectedPlatform = platform },
                                label = { Text(platform.displayName) }
                            )
                        }
                    }

                    // Tone selector
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        tones.forEach { tone ->
                            FilterChip(
                                selected = selectedTone == tone,
                                onClick = { selectedTone = tone },
                                label = { Text(tone) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptInput,
                        onValueChange = { promptInput = it },
                        label = { Text(selectedMode.hint) },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )

                    Button(
                        onClick = { onGenerate(selectedMode, promptInput, selectedPlatform, selectedTone) },
                        enabled = aiState !is AiUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_generate_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White)
                    ) {
                        if (aiState is AiUiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Generating...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate ${selectedMode.label}")
                        }
                    }
                }
            }
        }

        item {
            when (aiState) {
                is AiUiState.Idle -> {
                    GlassCard {
                        Text(
                            "Ready. Choose a tool above, enter your topic or draft, and generate platform-tailored copy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
                is AiUiState.Loading -> {
                    GlassCard(glowColor = NeonCyan) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = NeonCyan)
                            Text("Streaming response from ${settings.selectedAiProvider.displayName}...", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
                is AiUiState.Streaming -> {
                    GlassCard(glowColor = NeonCyan) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill("Streaming...", NeonCyan)
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
                is AiUiState.Success -> {
                    GlassCard(glowColor = colors.success) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill("Generated Ready", colors.success)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { clipboard.setText(AnnotatedString(aiState.text)) }
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy")
                                    }
                                    Button(
                                        onClick = { onSendToPublisher(aiState.text, selectedPlatform) },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple, contentColor = Color.White)
                                    ) {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Use in Publisher")
                                    }
                                }
                            }
                            Text(aiState.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                        }
                    }
                }
                is AiUiState.Error -> {
                    GlassCard(glowColor = colors.error) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill("Generation Error", colors.error)
                            Text(aiState.message, style = MaterialTheme.typography.bodyMedium, color = colors.error)
                        }
                    }
                }
            }
        }
    }
}
