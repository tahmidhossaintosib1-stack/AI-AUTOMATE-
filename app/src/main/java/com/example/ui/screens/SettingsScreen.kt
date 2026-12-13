package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AiProvider
import com.example.core.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalFlowxColors
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPurple

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onSoundEnabledChange: (Boolean) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onDarkThemeChange: (Boolean) -> Unit,
    onDemoModeChange: (Boolean) -> Unit,
    onSaveApiKey: (AiProvider, String) -> Unit,
    onTestSound: () -> Unit
) {
    val colors = LocalFlowxColors.current

    var openAiInput by remember(settings.openAiKey) { mutableStateOf(settings.openAiKey) }
    var claudeInput by remember(settings.claudeKey) { mutableStateOf(settings.claudeKey) }
    var groqInput by remember(settings.groqKey) { mutableStateOf(settings.groqKey) }
    var openRouterInput by remember(settings.openRouterKey) { mutableStateOf(settings.openRouterKey) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            GlassCard(glowColor = NeonBlue) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("FLOWX Automate Workspace", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text("Direct access mode • Local encrypted storage & Firebase AI Logic", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                }
            }
        }

        item {
            GlassCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Studio Experience & Audio", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)

                    SettingToggleRow(
                        title = "Sound Effects",
                        subtitle = "Button clicks, workflow chimes, success & error alerts",
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundEnabledChange
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = NeonCyan)
                        Slider(
                            value = settings.soundVolume,
                            onValueChange = onSoundVolumeChange,
                            enabled = settings.soundEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = onTestSound, enabled = settings.soundEnabled) {
                            Text("Test")
                        }
                    }

                    SettingToggleRow(
                        title = "Reduced Motion",
                        subtitle = "Simplify workflow pulse animations & transitions",
                        checked = settings.reducedMotion,
                        onCheckedChange = onReducedMotionChange
                    )

                    SettingToggleRow(
                        title = "Dark Theme First",
                        subtitle = "Obsidian canvas with purple & cyan neon accents",
                        checked = settings.darkTheme,
                        onCheckedChange = onDarkThemeChange
                    )

                    SettingToggleRow(
                        title = "Demo Mode (Sandbox Testing)",
                        subtitle = "Test publishing & workflows safely without live OAuth tokens",
                        checked = settings.demoMode,
                        onCheckedChange = onDemoModeChange
                    )
                }
            }
        }

        item {
            GlassCard(glowColor = NeonPurple) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Key, contentDescription = null, tint = NeonPurple)
                            Text("AI Provider API Vault", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        StatusPill("Private Device Store", NeonCyan)
                    }
                    Text(
                        "Gemini runs natively via Firebase AI Logic & App Check (no API key or login needed). Add your own keys below if you want to switch to OpenAI, Claude, Groq, or OpenRouter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    ApiKeyRow("OpenAI API Key", openAiInput, { openAiInput = it }) {
                        onSaveApiKey(AiProvider.OPENAI, openAiInput)
                    }
                    ApiKeyRow("Claude (Anthropic) Key", claudeInput, { claudeInput = it }) {
                        onSaveApiKey(AiProvider.CLAUDE, claudeInput)
                    }
                    ApiKeyRow("Groq API Key", groqInput, { groqInput = it }) {
                        onSaveApiKey(AiProvider.GROQ, groqInput)
                    }
                    ApiKeyRow("OpenRouter API Key", openRouterInput, { openRouterInput = it }) {
                        onSaveApiKey(AiProvider.OPENROUTER, openRouterInput)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalFlowxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ApiKeyRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onSave,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = Color.White)
        ) {
            Text("Save")
        }
    }
}
