package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AiMode(val displayName: String, val subtitle: String, val systemHint: String) {
    NORMAL("Normal", "Balanced & fast", "Respond clearly, concisely, and helpfully."),
    SMART("Smart", "Nuanced synthesis", "Provide structured, insightful, high-signal answers."),
    DEEP_THINKING("Deep Think", "Multi-step reasoning", "Analyze carefully step by step before giving your answer."),
    RESEARCH("Research", "Thorough briefing", "Break the topic into key angles, facts, tradeoffs, and clear recommendations."),
    CREATIVE("Creative", "Imaginative craft", "Think vividly and craft engaging, original prose or concepts."),
    AGENT("Agent", "Action-oriented plan", "Structure your response as a clear executable workflow with explicit tool approvals."),
}

enum class MemoryCategory(val label: String) {
    SHORT_TERM("Short-Term"),
    LONG_TERM("Long-Term"),
    PREFERENCE("Preferences"),
    FACT("Personal Facts"),
    TASK("Important Tasks"),
    PROJECT("Projects"),
    PERSONALITY("Personality"),
}

enum class AgentStatus(val label: String) {
    PLANNING("Planning"),
    AWAITING_APPROVAL("Approval Needed"),
    RUNNING("Running"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    STOPPED("Stopped"),
}

enum class LifeItemType(val label: String) {
    TASK("Tasks"),
    REMINDER("Reminders"),
    NOTE("Notes"),
    HABIT("Habits"),
    EXPENSE("Expenses"),
}

enum class AvatarPersona(
    val id: String,
    val displayName: String,
    val roleLabel: String,
    val description: String,
) {
    NOVA("nova", "Nova", "Female AI Avatar", "Warm, sharp, anime-inspired holographic companion with cyan glow."),
    ORION("orion", "Orion", "Male AI Avatar", "Calm, strategic, futuristic intelligence officer with indigo edge."),
    CORE("core", "Astra Core", "Neural Orb", "Minimalist living energy sphere reactive to voice and thought."),
}

enum class PersonalityStyle(val label: String, val promptDirective: String) {
    FRIENDLY("Friendly", "Use a warm, encouraging, approachable tone."),
    PROFESSIONAL("Professional", "Use a crisp, executive, polished tone."),
    FUNNY("Funny", "Add subtle witty charm while remaining genuinely useful."),
    SERIOUS("Serious", "Stay focused, analytical, and direct with no fluff."),
    COMPANION("Companion", "Be empathetic, attentive, and conversational like a trusted partner."),
}

enum class VoiceLanguage(val label: String, val localeTag: String) {
    ENGLISH("English", "en-US"),
    BANGLA("বাংলা (Bangla)", "bn-BD"),
    BANGLISH("Banglish", "en-US"),
}

enum class VideoMode(val label: String, val shortLabel: String) {
    TEXT_TO_VIDEO("Text to Video", "Text → Video"),
    IMAGE_TO_VIDEO("Image to Video", "Image → Video"),
    SCRIPT_TO_VIDEO("Script to Video", "Script → Video"),
    STORY_VIDEO("AI Story Video", "Story"),
    YOUTUBE_SHORTS("YouTube Shorts", "Shorts"),
    TIKTOK_REELS("TikTok & Reels", "Reels"),
    LONG_YOUTUBE("Long-form YouTube", "Long-form"),
    CINEMATIC("Cinematic Video", "Cinematic"),
    EXPLAINER("Explainer Video", "Explainer"),
    ANIME("Anime Video", "Anime"),
}

@Keep
@IgnoreExtraProperties
data class ConversationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Conversation",
    val mode: String = AiMode.NORMAL.name,
    val pinned: Boolean = false,
    val lastMessage: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedMode(): AiMode =
        AiMode.entries.firstOrNull { it.name == mode } ?: AiMode.NORMAL
}

@Keep
@IgnoreExtraProperties
data class ChatMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val mode: String = AiMode.NORMAL.name,
    val modelUsed: String = "",
    val hasImage: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MemoryEntryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = MemoryCategory.LONG_TERM.name,
    val importance: Long = 3L,
    val privateEntry: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedCategory(): MemoryCategory =
        MemoryCategory.entries.firstOrNull { it.name == category } ?: MemoryCategory.LONG_TERM
}

@Keep
@IgnoreExtraProperties
data class AgentStepItem(
    val stepTitle: String = "",
    val tool: String = "gemini_core",
    val status: String = "PENDING",
    val requiresApproval: Boolean = false,
    val detail: String = "",
)

@Keep
@IgnoreExtraProperties
data class AgentTaskRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val goal: String = "",
    val status: String = AgentStatus.PLANNING.name,
    val summary: String = "",
    val steps: List<Map<String, Any>> = emptyList(),
    val logs: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedStatus(): AgentStatus =
        AgentStatus.entries.firstOrNull { it.name == status } ?: AgentStatus.PLANNING

    fun parsedSteps(): List<AgentStepItem> = steps.map { map ->
        AgentStepItem(
            stepTitle = (map["stepTitle"] as? String).orEmpty(),
            tool = (map["tool"] as? String) ?: "gemini_core",
            status = (map["status"] as? String) ?: "PENDING",
            requiresApproval = (map["requiresApproval"] as? Boolean) ?: false,
            detail = (map["detail"] as? String).orEmpty(),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class VideoSceneItem(
    val sceneNumber: Int = 1,
    val visualPrompt: String = "",
    val narration: String = "",
    val cameraMove: String = "Slow push-in",
    val durationSec: Int = 5,
)

@Keep
@IgnoreExtraProperties
data class VideoProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = VideoMode.SCRIPT_TO_VIDEO.name,
    val prompt: String = "",
    val script: String = "",
    val aspectRatio: String = "9:16",
    val durationSec: Long = 30L,
    val visualStyle: String = "Cinematic Sci-Fi",
    val language: String = "English",
    val voiceover: String = "Nova Warm",
    val subtitlesEnabled: Boolean = true,
    val status: String = "DRAFT",
    val scenes: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedScenes(): List<VideoSceneItem> = scenes.mapIndexed { idx, map ->
        VideoSceneItem(
            sceneNumber = (map["sceneNumber"] as? Number)?.toInt() ?: (idx + 1),
            visualPrompt = (map["visualPrompt"] as? String).orEmpty(),
            narration = (map["narration"] as? String).orEmpty(),
            cameraMove = (map["cameraMove"] as? String) ?: "Smooth dolly",
            durationSec = (map["durationSec"] as? Number)?.toInt() ?: 5,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LifeItemRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = LifeItemType.TASK.name,
    val title: String = "",
    val details: String = "",
    val category: String = "Personal",
    val completed: Boolean = false,
    val amount: Double = 0.0,
    val dueLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedType(): LifeItemType =
        LifeItemType.entries.firstOrNull { it.name == itemType } ?: LifeItemType.TASK
}

sealed interface AstraUiState<out T> {
    data object Loading : AstraUiState<Nothing>
    data class Success<T>(val data: T) : AstraUiState<T>
    data class Error(val message: String) : AstraUiState<Nothing>
}

enum class MediaResourceType(val label: String) {
    IMAGE("Image"),
    VIDEO("Video"),
}

enum class MediaPurpose(val label: String, val folderName: String) {
    GALLERY("Gallery", "gallery"),
    PROFILE("Profile Photo", "profile"),
    AVATAR("AI Avatar", "avatars"),
    GENERATED_IMAGE("AI Image", "generated_images"),
    GENERATED_VIDEO("AI Video", "generated_videos"),
}

@Keep
@IgnoreExtraProperties
data class MediaAssetRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val publicId: String = "",
    val secureUrl: String = "",
    val thumbnailUrl: String = "",
    val resourceType: String = MediaResourceType.IMAGE.name,
    val purpose: String = MediaPurpose.GALLERY.name,
    val format: String = "",
    val bytes: Long = 0L,
    val width: Long = 0L,
    val height: Long = 0L,
    val durationSec: Double = 0.0,
    val uploadMode: String = "UNSIGNED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedResourceType(): MediaResourceType =
        MediaResourceType.entries.firstOrNull { it.name == resourceType } ?: MediaResourceType.IMAGE

    fun resolvedPurpose(): MediaPurpose =
        MediaPurpose.entries.firstOrNull { it.name == purpose } ?: MediaPurpose.GALLERY
}
