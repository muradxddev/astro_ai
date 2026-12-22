package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import org.json.JSONObject

private const val TAG = "AstraAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private val backendHttp = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { if (cont.isActive) cont.resume(it) }
    addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
    addOnCanceledListener { if (cont.isActive) cont.cancel(CancellationException("Firebase token task cancelled")) }
}

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiProviderInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val connected: Boolean,
    val models: List<String>,
    val statusLabel: String,
    val note: String,
)

object MultiAiRegistry {
    val providers: List<AiProviderInfo> = listOf(
        AiProviderInfo(
            id = "firebase_gemini",
            name = "Google Gemini (Firebase AI Logic)",
            subtitle = "Primary active intelligence core",
            connected = true,
            models = listOf("gemini-4-hydrogen", "gemini-3.5-flash-lite", "gemini-3.8-flash"),
            statusLabel = "LIVE",
            note = "Secured via Firebase App Check with automatic failover routing.",
        ),
        AiProviderInfo(
            id = "openai_adapter",
            name = "OpenAI",
            subtitle = "Optional custom HTTPS backend required",
            connected = false,
            models = listOf("GPT-4o", "o3-mini"),
            statusLabel = "BACKEND NOT CONNECTED",
            note = "Optional. Leave ASTRO_BACKEND_URL empty to keep using Gemini via Firebase AI Logic with no API key.",
        ),
        AiProviderInfo(
            id = "anthropic_adapter",
            name = "Anthropic Claude",
            subtitle = "Optional custom HTTPS backend required",
            connected = false,
            models = listOf("Claude Sonnet", "Claude Opus"),
            statusLabel = "BACKEND NOT CONNECTED",
            note = "Adapter interface ready for a future HTTPS backend relay. Never store API keys in client code.",
        ),
        AiProviderInfo(
            id = "custom_endpoint",
            name = "Custom Self-Hosted Endpoint",
            subtitle = "Optional OpenAI-compatible / vLLM / Ollama HTTPS server",
            connected = false,
            models = listOf("custom-local-llm"),
            statusLabel = "BACKEND NOT CONNECTED",
            note = "Optional. Configure a real https:// endpoint in ASTRO Cloud when deployed (no localhost/fake URLs).",
        ),
    )
}

data class AgentPlanResult(
    val summary: String,
    val steps: List<AgentStepItem>,
)

data class VideoScriptResult(
    val title: String,
    val script: String,
    val scenes: List<VideoSceneItem>,
)

interface AiBrainService {
    suspend fun streamChat(
        history: List<ChatMessageRecord>,
        userText: String,
        image: Bitmap?,
        mode: AiMode,
        personality: PersonalityStyle,
        language: VoiceLanguage,
        memoryContext: String,
        onToken: (accumulated: String, modelUsed: String) -> Unit,
    ): Pair<String, String>

    suspend fun analyzeVision(
        image: Bitmap,
        question: String,
        language: VoiceLanguage,
    ): Pair<String, String>

    suspend fun generateAgentPlan(goal: String): AgentPlanResult

    suspend fun generateVideoScript(
        prompt: String,
        mode: VideoMode,
        aspectRatio: String,
        durationSec: Int,
        visualStyle: String,
        language: String,
    ): VideoScriptResult
}

class FirebaseAiEngine : AiBrainService {
    private val agentPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "One-sentence executive summary of the plan"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stepTitle" to Schema.string(description = "Short actionable step title"),
                        "tool" to Schema.enumeration(
                            values = listOf(
                                "gemini_core",
                                "web_search",
                                "file_manager",
                                "calendar",
                                "email",
                                "android_control",
                                "video_provider",
                                "image_provider",
                                "voice_tts",
                            ),
                            description = "Tool category needed for this step",
                        ),
                        "requiresApproval" to Schema.boolean(description = "True if consequential or external action"),
                        "detail" to Schema.string(description = "Concrete description of what this step does and what connection is required"),
                    ),
                ),
                description = "Ordered list of 4 to 7 workflow steps",
            ),
        ),
    )

    private val videoScriptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Compelling short title for the video"),
            "script" to Schema.string(description = "Full narration script ready for voiceover"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based scene number"),
                        "visualPrompt" to Schema.string(description = "Detailed visual generation prompt for this scene"),
                        "narration" to Schema.string(description = "Voiceover line for this scene"),
                        "cameraMove" to Schema.string(description = "Camera movement direction"),
                        "durationSec" to Schema.integer(description = "Scene duration in seconds"),
                    ),
                ),
                description = "3 to 6 sequential storyboard scenes",
            ),
        ),
    )

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemInstruction) },
    )

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = agentPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text("You are ASTRO Agent Planner. Decompose the user's goal into honest, realistic steps. Mark external actions (email, calendar, web_search, video_provider, image_provider, android_control) with requiresApproval=true when appropriate.")
            },
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = agentPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text("You are ASTRO Agent Planner. Decompose the user's goal into honest, realistic steps. Mark external actions with requiresApproval=true when appropriate.")
            },
        )
    }

    private val primaryVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoScriptSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content {
                text("You are ASTRO Video Studio Director. Craft engaging scripts and vivid storyboard scenes tailored to the requested format, style, aspect ratio, duration, and language.")
            },
        )
    }

    private val fallbackVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoScriptSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = content {
                text("You are ASTRO Video Studio Director. Craft engaging scripts and vivid storyboard scenes tailored to the requested format, style, aspect ratio, duration, and language.")
            },
        )
    }

    private val primaryVisionModel by lazy {
        buildTextModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemInstruction = "You are ASTRO Vision, a precise visual intelligence assistant. Identify objects, read visible text accurately, and answer visual questions clearly.",
        )
    }

    private val fallbackVisionModel by lazy {
        buildTextModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemInstruction = "You are ASTRO Vision, a precise visual intelligence assistant. Identify objects, read visible text accurately, and answer visual questions clearly.",
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    override suspend fun streamChat(
        history: List<ChatMessageRecord>,
        userText: String,
        image: Bitmap?,
        mode: AiMode,
        personality: PersonalityStyle,
        language: VoiceLanguage,
        memoryContext: String,
        onToken: (accumulated: String, modelUsed: String) -> Unit,
    ): Pair<String, String> {
        // Optional Cloudflare free-tier backend path for authenticated Chat + Voice.
        // If no real HTTPS Worker URL is configured, keep the existing Firebase AI Logic path.
        if (image == null && BuildConfig.ASTRO_BACKEND_URL.startsWith("https://")) {
            return callAstroBackend(history, userText, language, mode, personality, memoryContext, onToken)
        }

        val langDirective = when (language) {
            VoiceLanguage.ENGLISH -> "Reply in English unless the user writes in another language."
            VoiceLanguage.BANGLA -> "Reply naturally in Bangla (বাংলা) script unless asked otherwise."
            VoiceLanguage.BANGLISH -> "Understand Banglish (Bangla written in Latin letters) and reply in clear, friendly Banglish or English matching the user."
        }
        val sysPrompt = buildString {
            appendLine("You are ASTRO AI, a futuristic, intelligent, reliable personal AI assistant.")
            appendLine(mode.systemHint)
            appendLine(personality.promptDirective)
            appendLine(langDirective)
            if (memoryContext.isNotBlank()) {
                appendLine("Relevant user-approved memories for context:")
                appendLine(memoryContext.take(1200))
            }
            appendLine("Be honest about capabilities: never pretend you executed external phone actions, emails, or video renders that are not actually connected.")
        }

        val primaryThinking = if (mode == AiMode.DEEP_THINKING) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val primary = buildTextModel(PRIMARY_MODEL, primaryThinking, sysPrompt)
        val fallback = buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysPrompt)

        val chatHistory: List<Content> = history.takeLast(14).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val userContent: Content = content(role = "user") {
            if (image != null) image(image)
            text(userText.ifBlank { "Please analyze the attached image." })
        }

        return runWithFallback(primary, fallback) { model, usedName ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onToken(buffer.toString(), usedName)
                }
            }
            val result = buffer.toString().trim()
            if (result.isEmpty()) {
                throw IllegalStateException("ASTRO returned an empty response. Please try again.")
            }
            result to usedName
        }
    }

    private suspend fun callAstroBackend(
        history: List<ChatMessageRecord>,
        userText: String,
        language: VoiceLanguage,
        mode: AiMode,
        personality: PersonalityStyle,
        memoryContext: String,
        onToken: (String, String) -> Unit,
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("Sign in with Google before using ASTRO backend.")
        val idToken = user.getIdToken(false).awaitResult().token
            ?: throw IllegalStateException("Firebase did not provide an ID token.")
        val languageHint = when (language) {
            VoiceLanguage.ENGLISH -> "Reply in English unless user uses another language."
            VoiceLanguage.BANGLA -> "Reply naturally in Bangla script."
            VoiceLanguage.BANGLISH -> "Understand Banglish and reply in friendly Banglish or English."
        }
        val contextPrompt = buildString {
            append("Mode: ${mode.name}. Personality: ${personality.name}. $languageHint ")
            if (memoryContext.isNotBlank()) append("Relevant user-approved memory: ${memoryContext.take(1200)}. ")
            append("You are ASTRO AI. Be accurate and do not claim unavailable actions were performed.")
        }
        val historyJson = org.json.JSONArray().apply {
            history.takeLast(12).forEach { item ->
                put(JSONObject().put("role", if (item.role == "model") "assistant" else "user").put("content", item.text.take(6000)))
            }
        }
        val payload = JSONObject().put("message", userText).put("system", contextPrompt).put("history", historyJson)
        val endpoint = BuildConfig.ASTRO_BACKEND_URL.trimEnd('/') + "/v1/chat"
        val request = Request.Builder().url(endpoint)
            .header("Authorization", "Bearer $idToken")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        backendHttp.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IllegalStateException("ASTRO backend HTTP ${response.code}: ${raw.take(300)}")
            val result = JSONObject(raw)
            val reply = result.optString("reply").trim()
            if (reply.isEmpty()) throw IllegalStateException("ASTRO backend returned an empty reply.")
            val provider = result.optString("provider", "backend")
            val model = result.optString("model", provider)
            onToken(reply, "$provider · $model")
            reply to "$provider · $model"
        }
    }

    override suspend fun analyzeVision(
        image: Bitmap,
        question: String,
        language: VoiceLanguage,
    ): Pair<String, String> {
        val langHint = when (language) {
            VoiceLanguage.BANGLA -> "Respond in Bangla (বাংলা)."
            VoiceLanguage.BANGLISH -> "Respond in clear Banglish or English."
            VoiceLanguage.ENGLISH -> "Respond in English."
        }
        val prompt = content {
            image(image)
            text("${question.ifBlank { "Describe what you see in detail, identify key objects, and extract any readable text." }}\n$langHint")
        }
        return runWithFallback(primaryVisionModel, fallbackVisionModel) { model, usedName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            val text = buffer.toString().trim()
            if (text.isEmpty()) throw IllegalStateException("Vision model returned an empty analysis.")
            text to usedName
        }
    }

    override suspend fun generateAgentPlan(goal: String): AgentPlanResult {
        val jsonRaw = runWithFallback(primaryPlanModel, fallbackPlanModel) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream("Goal: $goal\nCreate a concrete 4-6 step execution workflow.")
                .collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            buffer.toString()
        }
        val obj = JSONObject(jsonRaw)
        val summary = obj.optString("summary", "Structured workflow plan generated for your goal.")
        val arr = obj.optJSONArray("steps")
        val steps = mutableListOf<AgentStepItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val tool = item.optString("tool", "gemini_core")
                steps.add(
                    AgentStepItem(
                        stepTitle = item.optString("stepTitle", "Step ${i + 1}"),
                        tool = tool,
                        status = if (tool == "gemini_core") "READY" else "DISCONNECTED_TOOL",
                        requiresApproval = item.optBoolean("requiresApproval", tool != "gemini_core"),
                        detail = item.optString("detail", ""),
                    ),
                )
            }
        }
        return AgentPlanResult(summary = summary, steps = steps)
    }

    override suspend fun generateVideoScript(
        prompt: String,
        mode: VideoMode,
        aspectRatio: String,
        durationSec: Int,
        visualStyle: String,
        language: String,
    ): VideoScriptResult {
        val requestPrompt = buildString {
            appendLine("Mode: ${mode.label}")
            appendLine("Aspect ratio: $aspectRatio")
            appendLine("Target total duration: ${durationSec}s")
            appendLine("Visual style: $visualStyle")
            appendLine("Language: $language")
            appendLine("Concept / Prompt: $prompt")
            appendLine("Generate a cohesive script and 4 to 6 storyboard scenes matching the total duration.")
        }
        val jsonRaw = runWithFallback(primaryVideoModel, fallbackVideoModel) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(requestPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val obj = JSONObject(jsonRaw)
        val title = obj.optString("title", "ASTRO Video Project")
        val script = obj.optString("script", "")
        val arr = obj.optJSONArray("scenes")
        val scenes = mutableListOf<VideoSceneItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                scenes.add(
                    VideoSceneItem(
                        sceneNumber = item.optInt("sceneNumber", i + 1),
                        visualPrompt = item.optString("visualPrompt", ""),
                        narration = item.optString("narration", ""),
                        cameraMove = item.optString("cameraMove", "Smooth push-in"),
                        durationSec = item.optInt("durationSec", 6).coerceIn(2, 120),
                    ),
                )
            }
        }
        return VideoScriptResult(title = title, script = script, scenes = scenes)
    }
}
