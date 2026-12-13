package com.example.data.repository

import android.util.Log
import com.example.core.AiProvider
import com.example.core.UserSettings
import com.example.data.model.SocialPlatform
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiContentRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

enum class AiToolMode(val label: String, val hint: String) {
    CAPTION("Caption Generator", "Describe your post topic, product, or mood..."),
    HASHTAGS("Hashtag Generator", "Enter topic or niche for high-reach hashtags..."),
    VIDEO_TITLE("Video Title Generator", "Describe your YouTube/TikTok video content..."),
    DESCRIPTION("Description Generator", "Summarize your video chapters, links & CTA..."),
    POST_IDEAS("Social Post Ideas", "Enter your brand niche or audience goal..."),
    REWRITER("Content Rewriter", "Paste draft text to polish and make punchier..."),
    PLATFORM_OPTIMIZER("Platform Optimizer", "Paste caption to tailor for selected platform...")
}

class AiContentRepository {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .build()
    }

    private fun createGeminiModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are an expert social media strategist and automation copywriter for FLOWX Automate. " +
                        "Deliver crisp, engaging, ready-to-publish copy tailored strictly to YouTube, Facebook, TikTok, or Instagram. " +
                        "Never include unnecessary preambles."
                )
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen uses ThinkingLevel.LOW (MINIMAL is unsupported on 4-hydrogen)
        createGeminiModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createGeminiModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val transientHttpRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted",
        "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpRegex.containsMatchIn(msg)) return false
            return transientHttpRegex.containsMatchIn(msg) || transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun runGeminiWithFallback(
        prompt: String,
        onChunk: (String) -> Unit
    ): String {
        val execute: suspend (GenerativeModel) -> String = { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { execute(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { execute(fallbackModel) }
    }

    fun buildPrompt(
        mode: AiToolMode,
        topic: String,
        platform: SocialPlatform,
        tone: String
    ): String {
        val platformGuidance = when (platform) {
            SocialPlatform.YOUTUBE -> "YouTube (SEO title/description, strong hook, clear subscribe CTA)"
            SocialPlatform.FACEBOOK -> "Facebook (conversational storytelling, shareable question)"
            SocialPlatform.TIKTOK -> "TikTok (punchy 1-2 line hook, Gen-Z/creator pacing, 3-5 niche tags)"
            SocialPlatform.INSTAGRAM -> "Instagram (aesthetic spacing, engaging first line, relevant hashtags)"
        }
        return when (mode) {
            AiToolMode.CAPTION ->
                "Write 3 distinct, high-converting social media captions for $platformGuidance in a $tone tone about:\n$topic"
            AiToolMode.HASHTAGS ->
                "Generate 15 relevant, high-reach and niche hashtags for $platformGuidance grouped by Broad, Niche, and Community for:\n$topic"
            AiToolMode.VIDEO_TITLE ->
                "Generate 6 curiosity-driven, high-CTR video titles under 70 characters for $platformGuidance about:\n$topic"
            AiToolMode.DESCRIPTION ->
                "Write a complete, structured $platformGuidance video description with a 2-sentence hook, bulleted key takeaways, and CTA for:\n$topic"
            AiToolMode.POST_IDEAS ->
                "Generate 5 actionable content post ideas for $platformGuidance in a $tone tone, including Hook, Format, and CTA for:\n$topic"
            AiToolMode.REWRITER ->
                "Rewrite and elevate the following draft for $platformGuidance in a $tone tone. Provide 2 polished variations:\n$topic"
            AiToolMode.PLATFORM_OPTIMIZER ->
                "Optimize the following draft specifically for $platformGuidance character limits, formatting, and engagement hooks:\n$topic"
        }
    }

    suspend fun generate(
        settings: UserSettings,
        prompt: String,
        onPartialUpdate: (String) -> Unit
    ): Result<String> {
        return try {
            when (settings.selectedAiProvider) {
                AiProvider.GEMINI -> {
                    val result = runGeminiWithFallback(prompt, onPartialUpdate)
                    if (result.isBlank()) {
                        Result.failure(IllegalStateException("Gemini returned an empty response."))
                    } else {
                        Result.success(result)
                    }
                }
                AiProvider.OPENAI -> {
                    val key = settings.openAiKey
                    if (key.isBlank()) {
                        return Result.failure(IllegalStateException("OpenAI API key is not configured. Add your key in Settings or switch to Gemini."))
                    }
                    val text = callOpenAiCompatible(
                        url = "https://api.openai.com/v1/chat/completions",
                        apiKey = key,
                        model = AiProvider.OPENAI.defaultModel,
                        prompt = prompt
                    )
                    onPartialUpdate(text)
                    Result.success(text)
                }
                AiProvider.GROQ -> {
                    val key = settings.groqKey
                    if (key.isBlank()) {
                        return Result.failure(IllegalStateException("Groq API key is not configured. Add your key in Settings or switch to Gemini."))
                    }
                    val text = callOpenAiCompatible(
                        url = "https://api.groq.com/openai/v1/chat/completions",
                        apiKey = key,
                        model = AiProvider.GROQ.defaultModel,
                        prompt = prompt
                    )
                    onPartialUpdate(text)
                    Result.success(text)
                }
                AiProvider.OPENROUTER -> {
                    val key = settings.openRouterKey
                    if (key.isBlank()) {
                        return Result.failure(IllegalStateException("OpenRouter API key is not configured. Add your key in Settings or switch to Gemini."))
                    }
                    val text = callOpenAiCompatible(
                        url = "https://openrouter.ai/api/v1/chat/completions",
                        apiKey = key,
                        model = AiProvider.OPENROUTER.defaultModel,
                        prompt = prompt
                    )
                    onPartialUpdate(text)
                    Result.success(text)
                }
                AiProvider.CLAUDE -> {
                    val key = settings.claudeKey
                    if (key.isBlank()) {
                        return Result.failure(IllegalStateException("Claude API key is not configured. Add your key in Settings or switch to Gemini."))
                    }
                    val text = callClaude(apiKey = key, prompt = prompt)
                    onPartialUpdate(text)
                    Result.success(text)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out", e)
            Result.failure(IllegalStateException("AI request timed out. Please try again."))
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            Result.failure(e)
        }
    }

    private suspend fun callOpenAiCompatible(
        url: String,
        apiKey: String,
        model: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply {
            put("model", model)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", "You are FLOWX Automate's social media AI strategist."))
                put(JSONObject().put("role", "user").put("content", prompt))
            })
            put("temperature", 0.7)
        }
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Provider error (${response.code}): ${raw.take(220)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
        }
    }

    private suspend fun callClaude(
        apiKey: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val bodyJson = JSONObject().apply {
            put("model", AiProvider.CLAUDE.defaultModel)
            put("max_tokens", 1024)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "user").put("content", prompt))
            })
        }
        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Claude error (${response.code}): ${raw.take(220)}")
            }
            val json = JSONObject(raw)
            json.getJSONArray("content")
                .getJSONObject(0)
                .getString("text")
                .trim()
        }
    }
}
