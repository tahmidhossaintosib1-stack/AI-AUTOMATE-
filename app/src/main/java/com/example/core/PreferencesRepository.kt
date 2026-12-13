package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.flowxPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "flowx_settings")

enum class AiProvider(val displayName: String, val requiresUserKey: Boolean, val defaultModel: String) {
    GEMINI("Gemini (Firebase AI Logic)", false, "gemini-4-hydrogen"),
    OPENAI("OpenAI", true, "gpt-4o-mini"),
    CLAUDE("Claude (Anthropic)", true, "claude-3-5-sonnet-latest"),
    GROQ("Groq", true, "llama-3.3-70b-versatile"),
    OPENROUTER("OpenRouter", true, "google/gemini-2.0-flash-001")
}

data class UserSettings(
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.65f,
    val reducedMotion: Boolean = false,
    val darkTheme: Boolean = true,
    val demoMode: Boolean = true,
    val selectedAiProvider: AiProvider = AiProvider.GEMINI,
    val openAiKey: String = "",
    val claudeKey: String = "",
    val groqKey: String = "",
    val openRouterKey: String = "",
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val OPENAI_KEY = stringPreferencesKey("openai_key")
        val CLAUDE_KEY = stringPreferencesKey("claude_key")
        val GROQ_KEY = stringPreferencesKey("groq_key")
        val OPENROUTER_KEY = stringPreferencesKey("openrouter_key")
    }

    val settingsFlow: Flow<UserSettings> = context.flowxPrefsDataStore.data.map { prefs ->
        val providerName = prefs[Keys.AI_PROVIDER] ?: AiProvider.GEMINI.name
        val provider = enumValues<AiProvider>().firstOrNull { it.name == providerName } ?: AiProvider.GEMINI
        UserSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.65f,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            demoMode = prefs[Keys.DEMO_MODE] ?: true,
            selectedAiProvider = provider,
            openAiKey = prefs[Keys.OPENAI_KEY] ?: "",
            claudeKey = prefs[Keys.CLAUDE_KEY] ?: "",
            groqKey = prefs[Keys.GROQ_KEY] ?: "",
            openRouterKey = prefs[Keys.OPENROUTER_KEY] ?: "",
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.flowxPrefsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.flowxPrefsDataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setReducedMotion(reduced: Boolean) {
        context.flowxPrefsDataStore.edit { it[Keys.REDUCED_MOTION] = reduced }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.flowxPrefsDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setDemoMode(demo: Boolean) {
        context.flowxPrefsDataStore.edit { it[Keys.DEMO_MODE] = demo }
    }

    suspend fun setAiProvider(provider: AiProvider) {
        context.flowxPrefsDataStore.edit { it[Keys.AI_PROVIDER] = provider.name }
    }

    suspend fun setProviderApiKey(provider: AiProvider, key: String) {
        context.flowxPrefsDataStore.edit { prefs ->
            when (provider) {
                AiProvider.OPENAI -> prefs[Keys.OPENAI_KEY] = key.trim()
                AiProvider.CLAUDE -> prefs[Keys.CLAUDE_KEY] = key.trim()
                AiProvider.GROQ -> prefs[Keys.GROQ_KEY] = key.trim()
                AiProvider.OPENROUTER -> prefs[Keys.OPENROUTER_KEY] = key.trim()
                AiProvider.GEMINI -> Unit
            }
        }
    }
}
