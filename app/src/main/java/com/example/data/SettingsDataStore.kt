package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AstraAccent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.astraDataStore: DataStore<Preferences> by preferencesDataStore(name = "astra_preferences")

data class AstraPreferences(
    val darkMode: Boolean = true,
    val accent: AstraAccent = AstraAccent.CYAN_CYBER,
    val animationsEnabled: Boolean = true,
    val fontScaleMultiplier: Float = 1f,
    val avatarPersona: AvatarPersona = AvatarPersona.NOVA,
    val personality: PersonalityStyle = PersonalityStyle.FRIENDLY,
    val voiceLanguage: VoiceLanguage = VoiceLanguage.ENGLISH,
    val voiceSpeed: Float = 1.0f,
    val autoSpeakResponses: Boolean = false,
    val defaultAiMode: AiMode = AiMode.SMART,
    val memoryContextEnabled: Boolean = true,
    val customBackendUrl: String = "",
    val primaryProviderId: String = "firebase_gemini",
    val fallbackProviderId: String = "gemini_flash_lite",
    val cloudinaryCloudName: String = "",
    val cloudinaryUploadPreset: String = "",
    val cloudinarySigningEndpoint: String = "",
    val customProfileImageUrl: String = "",
    val customAvatarUrl: String = "",
)

data class OptionalBackendStatus(
    val effectiveUrl: String,
    val isConnected: Boolean,
    val statusLabel: String,
    val detail: String,
)

object BackendEndpointResolver {
    private val DISALLOWED_HOSTS = setOf("localhost", "127.0.0.1", "0.0.0.0", "10.0.2.2")

    fun resolve(prefs: AstraPreferences): OptionalBackendStatus {
        val envUrl = readOptionalBuildConfig("ASTRO_BACKEND_URL")
        val candidate = prefs.customBackendUrl.ifBlank { envUrl }.trim().trimEnd('/')
        if (candidate.isBlank()) {
            return OptionalBackendStatus(
                effectiveUrl = "",
                isConnected = false,
                statusLabel = "BACKEND NOT CONNECTED",
                detail = "No custom backend URL configured. Gemini AI (Firebase AI Logic) and Firestore continue working normally.",
            )
        }
        return if (isValidProductionHttpsUrl(candidate)) {
            OptionalBackendStatus(
                effectiveUrl = candidate,
                isConnected = true,
                statusLabel = "ENDPOINT CONFIGURED",
                detail = "Custom HTTPS backend endpoint saved. Server verification runs when backend features are invoked.",
            )
        } else {
            OptionalBackendStatus(
                effectiveUrl = "",
                isConnected = false,
                statusLabel = "BACKEND NOT CONNECTED",
                detail = "Ignored invalid or local URL. Provide a real https:// endpoint or leave blank.",
            )
        }
    }

    fun isValidProductionHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        if (trimmed.contains("YOUR_ASTRO_BACKEND_URL", ignoreCase = true)) return false
        return try {
            val host = java.net.URI(trimmed).host?.lowercase().orEmpty()
            host.isNotBlank() &&
                host !in DISALLOWED_HOSTS &&
                !host.endsWith(".local") &&
                host != "example.com" &&
                host != "api.yourdomain.com" &&
                host.contains(".")
        } catch (_: Exception) {
            false
        }
    }

    private fun readOptionalBuildConfig(fieldName: String): String = try {
        val field = com.example.BuildConfig::class.java.getDeclaredField(fieldName)
        val raw = (field.get(null) as? String).orEmpty().trim()
        if (raw.startsWith("YOUR_") || raw.equals("null", ignoreCase = true)) "" else raw
    } catch (_: Exception) {
        ""
    }
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACCENT = stringPreferencesKey("accent")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val AVATAR = stringPreferencesKey("avatar_persona")
        val PERSONALITY = stringPreferencesKey("personality_style")
        val VOICE_LANG = stringPreferencesKey("voice_language")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val DEFAULT_MODE = stringPreferencesKey("default_ai_mode")
        val MEMORY_CONTEXT = booleanPreferencesKey("memory_context_enabled")
        val BACKEND_URL = stringPreferencesKey("custom_backend_url")
        val PRIMARY_PROVIDER = stringPreferencesKey("primary_provider")
        val FALLBACK_PROVIDER = stringPreferencesKey("fallback_provider")
        val CLD_CLOUD_NAME = stringPreferencesKey("cloudinary_cloud_name")
        val CLD_PRESET = stringPreferencesKey("cloudinary_upload_preset")
        val CLD_SIGNER = stringPreferencesKey("cloudinary_signing_endpoint")
        val PROFILE_IMG_URL = stringPreferencesKey("custom_profile_image_url")
        val CUSTOM_AVATAR_URL = stringPreferencesKey("custom_avatar_url")
    }

    val preferencesFlow: Flow<AstraPreferences> = context.astraDataStore.data.map { prefs ->
        AstraPreferences(
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            accent = AstraAccent.entries.firstOrNull { it.name == prefs[Keys.ACCENT] } ?: AstraAccent.CYAN_CYBER,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            fontScaleMultiplier = (prefs[Keys.FONT_SCALE] ?: 1f).coerceIn(0.85f, 1.25f),
            avatarPersona = AvatarPersona.entries.firstOrNull { it.name == prefs[Keys.AVATAR] } ?: AvatarPersona.NOVA,
            personality = PersonalityStyle.entries.firstOrNull { it.name == prefs[Keys.PERSONALITY] } ?: PersonalityStyle.FRIENDLY,
            voiceLanguage = VoiceLanguage.entries.firstOrNull { it.name == prefs[Keys.VOICE_LANG] } ?: VoiceLanguage.ENGLISH,
            voiceSpeed = (prefs[Keys.VOICE_SPEED] ?: 1f).coerceIn(0.6f, 1.6f),
            autoSpeakResponses = prefs[Keys.AUTO_SPEAK] ?: false,
            defaultAiMode = AiMode.entries.firstOrNull { it.name == prefs[Keys.DEFAULT_MODE] } ?: AiMode.SMART,
            memoryContextEnabled = prefs[Keys.MEMORY_CONTEXT] ?: true,
            customBackendUrl = prefs[Keys.BACKEND_URL] ?: "",
            primaryProviderId = prefs[Keys.PRIMARY_PROVIDER] ?: "firebase_gemini",
            fallbackProviderId = prefs[Keys.FALLBACK_PROVIDER] ?: "gemini_flash_lite",
            cloudinaryCloudName = prefs[Keys.CLD_CLOUD_NAME] ?: "",
            cloudinaryUploadPreset = prefs[Keys.CLD_PRESET] ?: "",
            cloudinarySigningEndpoint = prefs[Keys.CLD_SIGNER] ?: "",
            customProfileImageUrl = prefs[Keys.PROFILE_IMG_URL] ?: "",
            customAvatarUrl = prefs[Keys.CUSTOM_AVATAR_URL] ?: "",
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.astraDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setAccent(accent: AstraAccent) {
        context.astraDataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.astraDataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setFontScale(scale: Float) {
        context.astraDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.25f) }
    }

    suspend fun setAvatarPersona(avatar: AvatarPersona) {
        context.astraDataStore.edit { it[Keys.AVATAR] = avatar.name }
    }

    suspend fun setPersonality(personality: PersonalityStyle) {
        context.astraDataStore.edit { it[Keys.PERSONALITY] = personality.name }
    }

    suspend fun setVoiceLanguage(language: VoiceLanguage) {
        context.astraDataStore.edit { it[Keys.VOICE_LANG] = language.name }
    }

    suspend fun setVoiceSpeed(speed: Float) {
        context.astraDataStore.edit { it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f) }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.astraDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setDefaultAiMode(mode: AiMode) {
        context.astraDataStore.edit { it[Keys.DEFAULT_MODE] = mode.name }
    }

    suspend fun setMemoryContextEnabled(enabled: Boolean) {
        context.astraDataStore.edit { it[Keys.MEMORY_CONTEXT] = enabled }
    }

    suspend fun setCustomBackendUrl(url: String) {
        context.astraDataStore.edit { it[Keys.BACKEND_URL] = url.trim().take(200) }
    }

    suspend fun setRouting(primaryId: String, fallbackId: String) {
        context.astraDataStore.edit {
            it[Keys.PRIMARY_PROVIDER] = primaryId
            it[Keys.FALLBACK_PROVIDER] = fallbackId
        }
    }

    suspend fun setCloudinaryConfig(cloudName: String, uploadPreset: String, signingEndpoint: String) {
        context.astraDataStore.edit {
            it[Keys.CLD_CLOUD_NAME] = cloudName.trim().take(120)
            it[Keys.CLD_PRESET] = uploadPreset.trim().take(120)
            it[Keys.CLD_SIGNER] = signingEndpoint.trim().take(240)
        }
    }

    suspend fun setCustomProfileImageUrl(url: String) {
        context.astraDataStore.edit { it[Keys.PROFILE_IMG_URL] = url.trim().take(1000) }
    }

    suspend fun setCustomAvatarUrl(url: String) {
        context.astraDataStore.edit { it[Keys.CUSTOM_AVATAR_URL] = url.trim().take(1000) }
    }
}
