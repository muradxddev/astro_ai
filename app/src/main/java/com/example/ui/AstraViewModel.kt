package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AgentStatus
import com.example.data.AgentStepItem
import com.example.data.AgentTaskRecord
import com.example.data.AiBrainService
import com.example.data.AiMode
import com.example.data.AndroidControlService
import com.example.data.AstraPreferences
import com.example.data.AstraRepository
import com.example.data.AstraUiState
import com.example.data.AvatarPersona
import com.example.data.ChatMessageRecord
import com.example.data.CloudinaryConfig
import com.example.data.CloudinaryService
import com.example.data.ConversationRecord
import com.example.data.FirebaseAiEngine
import com.example.data.LifeItemRecord
import com.example.data.LifeItemType
import com.example.data.MediaAssetRecord
import com.example.data.MediaPurpose
import com.example.data.MediaResourceType
import com.example.data.MemoryCategory
import com.example.data.MemoryEntryRecord
import com.example.data.PersonalityStyle
import com.example.data.SettingsDataStore
import com.example.data.VideoMode
import com.example.data.VideoProjectRecord
import com.example.data.VideoSceneItem
import com.example.data.VoiceEngine
import com.example.data.VoiceLanguage
import com.example.ui.theme.AstraAccent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AstraViewModel"

class AstraViewModel(
    appContext: Context,
    private val repository: AstraRepository,
    private val aiEngine: AiBrainService,
    private val settingsStore: SettingsDataStore,
    val controlService: AndroidControlService,
    val voiceEngine: VoiceEngine,
    val cloudinaryService: CloudinaryService,
) : ViewModel() {

    val preferences: StateFlow<AstraPreferences> = settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AstraPreferences())

    private fun <T> Flow<T>.asAstraUiState(errorFallback: String): StateFlow<AstraUiState<T>> =
        map<T, AstraUiState<T>> { AstraUiState.Success(it) }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr == null && error is CancellationException) throw error
                emit(AstraUiState.Error((firestoreErr ?: error).message ?: errorFallback))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AstraUiState.Loading)

    val conversationsState: StateFlow<AstraUiState<List<ConversationRecord>>> =
        repository.observeConversations().asAstraUiState("Failed to load conversations")

    val memoriesState: StateFlow<AstraUiState<List<MemoryEntryRecord>>> =
        repository.observeMemories().asAstraUiState("Failed to load memories")

    val agentTasksState: StateFlow<AstraUiState<List<AgentTaskRecord>>> =
        repository.observeAgentTasks().asAstraUiState("Failed to load agent tasks")

    val videoProjectsState: StateFlow<AstraUiState<List<VideoProjectRecord>>> =
        repository.observeVideoProjects().asAstraUiState("Failed to load video projects")

    val lifeItemsState: StateFlow<AstraUiState<List<LifeItemRecord>>> =
        repository.observeLifeItems().asAstraUiState("Failed to load life items")

    val mediaAssetsState: StateFlow<AstraUiState<List<MediaAssetRecord>>> =
        repository.observeMediaAssets().asAstraUiState("Failed to load cloud media")

    // Active Chat State
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<AstraUiState<List<ChatMessageRecord>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf<AstraUiState<List<ChatMessageRecord>>>(AstraUiState.Success(emptyList()))
            } else {
                repository.observeMessages(convId)
                    .map<List<ChatMessageRecord>, AstraUiState<List<ChatMessageRecord>>> { AstraUiState.Success(it) }
                    .catch { error ->
                        val firestoreErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreErr == null && error is CancellationException) throw error
                        emit(AstraUiState.Error((firestoreErr ?: error).message ?: "Failed to load messages"))
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AstraUiState.Success(emptyList()))

    private val _selectedAiMode = MutableStateFlow(AiMode.SMART)
    val selectedAiMode: StateFlow<AiMode> = _selectedAiMode.asStateFlow()

    private val _streamingText = MutableStateFlow<String?>(null)
    val streamingText: StateFlow<String?> = _streamingText.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _activeModelLabel = MutableStateFlow("gemini-4-hydrogen")
    val activeModelLabel: StateFlow<String> = _activeModelLabel.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _voiceReply = MutableStateFlow("")
    val voiceReply: StateFlow<String> = _voiceReply.asStateFlow()

    private val _voiceTranscript = MutableStateFlow("")
    val voiceTranscript: StateFlow<String> = _voiceTranscript.asStateFlow()

    private val _visionResult = MutableStateFlow<AstraUiState<String>?>(null)
    val visionResult: StateFlow<AstraUiState<String>?> = _visionResult.asStateFlow()

    private val _agentPlanning = MutableStateFlow(false)
    val agentPlanning: StateFlow<Boolean> = _agentPlanning.asStateFlow()

    private val _videoGenerating = MutableStateFlow(false)
    val videoGenerating: StateFlow<Boolean> = _videoGenerating.asStateFlow()

    private val _sessionAiCalls = MutableStateFlow(0)
    val sessionAiCalls: StateFlow<Int> = _sessionAiCalls.asStateFlow()

    // Cloudinary Upload State
    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    private var activeChatJob: Job? = null

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(msg: String) {
        _bannerMessage.value = msg
    }

    fun clearChatError() {
        _chatError.value = null
    }

    fun selectAiMode(mode: AiMode) {
        _selectedAiMode.value = mode
        viewModelScope.launch { settingsStore.setDefaultAiMode(mode) }
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
        _chatError.value = null
    }

    fun startNewChat() {
        activeChatJob?.cancel()
        _isGenerating.value = false
        _streamingText.value = null
        _activeConversationId.value = null
        _chatError.value = null
    }

    fun stopGeneration() {
        activeChatJob?.cancel()
        _isGenerating.value = false
        _streamingText.value = null
    }

    private fun buildMemoryContext(): String {
        if (!preferences.value.memoryContextEnabled) return ""
        val memories = (memoriesState.value as? AstraUiState.Success)?.data.orEmpty()
        return memories
            .filter { !it.privateEntry }
            .sortedByDescending { it.importance }
            .take(6)
            .joinToString("\n") { "- [${it.resolvedCategory().label}] ${it.title}: ${it.content}" }
    }

    fun sendChatMessage(
        text: String,
        attachedImage: Bitmap? = null,
        speakResult: Boolean = false,
    ) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && attachedImage == null) return
        if (_isGenerating.value) return

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            _chatError.value = null
            _isGenerating.value = true
            _streamingText.value = ""
            try {
                val mode = _selectedAiMode.value
                val prefs = preferences.value
                var convId = _activeConversationId.value
                val historySnapshot = (activeMessagesState.value as? AstraUiState.Success)?.data.orEmpty()

                if (convId.isNullOrBlank()) {
                    val created = repository.createConversation(
                        title = cleanText.ifBlank { "Visual Query" }.take(52),
                        mode = mode,
                    )
                    convId = created.getOrThrow()
                    _activeConversationId.value = convId
                }

                repository.addMessage(
                    conversationId = convId,
                    role = "user",
                    text = cleanText.ifBlank { "Analyze attached image." },
                    mode = mode,
                    modelUsed = "user",
                    hasImage = attachedImage != null,
                ).getOrThrow()

                val (reply, modelUsed) = aiEngine.streamChat(
                    history = historySnapshot,
                    userText = cleanText,
                    image = attachedImage,
                    mode = mode,
                    personality = prefs.personality,
                    language = prefs.voiceLanguage,
                    memoryContext = buildMemoryContext(),
                    onToken = { accumulated, used ->
                        _streamingText.value = accumulated
                        _activeModelLabel.value = used
                    },
                )

                repository.addMessage(
                    conversationId = convId,
                    role = "model",
                    text = reply,
                    mode = mode,
                    modelUsed = modelUsed,
                )

                repository.updateConversationMeta(
                    conversationId = convId,
                    mode = mode,
                    lastMessage = reply.take(160),
                    messageCount = (historySnapshot.size + 2).toLong(),
                )

                _sessionAiCalls.value += 1
                _streamingText.value = null
                _isGenerating.value = false

                if (speakResult || prefs.autoSpeakResponses) {
                    voiceEngine.speak(reply, prefs.voiceLanguage, prefs.voiceSpeed)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatError.value = "ASTRO timed out waiting for the AI model. Please retry."
                _streamingText.value = null
                _isGenerating.value = false
            } catch (e: CancellationException) {
                _streamingText.value = null
                _isGenerating.value = false
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatError.value = e.localizedMessage ?: "AI request failed."
                _streamingText.value = null
                _isGenerating.value = false
            }
        }
    }

    fun regenerateLastResponse() {
        val messages = (activeMessagesState.value as? AstraUiState.Success)?.data.orEmpty()
        val lastUser = messages.lastOrNull { it.role == "user" } ?: return
        sendChatMessage(lastUser.text)
    }

    fun editMessage(messageId: String, newText: String) {
        val convId = _activeConversationId.value ?: return
        if (newText.isBlank()) return
        viewModelScope.launch {
            repository.updateMessageText(convId, messageId, newText)
                .onSuccess { showBanner("Message updated.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update message.") }
        }
    }

    fun togglePinConversation(conv: ConversationRecord) {
        viewModelScope.launch {
            repository.updateConversationMeta(conv.id, pinned = !conv.pinned)
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update conversation.") }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
                .onSuccess {
                    if (_activeConversationId.value == conversationId) _activeConversationId.value = null
                    showBanner("Conversation deleted.")
                }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to delete conversation.") }
        }
    }

    // ---- Voice Assistant ----

    fun askVoiceAssistant(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        _voiceTranscript.value = clean
        _voiceReply.value = ""
        viewModelScope.launch {
            _isGenerating.value = true
            try {
                val prefs = preferences.value
                val (reply, modelUsed) = aiEngine.streamChat(
                    history = emptyList(),
                    userText = clean,
                    image = null,
                    mode = AiMode.SMART,
                    personality = prefs.personality,
                    language = prefs.voiceLanguage,
                    memoryContext = buildMemoryContext(),
                    onToken = { accumulated, used ->
                        _voiceReply.value = accumulated
                        _activeModelLabel.value = used
                    },
                )
                _voiceReply.value = reply
                _sessionAiCalls.value += 1
                voiceEngine.speak(reply, prefs.voiceLanguage, prefs.voiceSpeed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI failed", e)
                _voiceReply.value = "Error: ${e.localizedMessage ?: "Voice AI request failed."}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    fun updateVoiceTranscript(text: String) {
        _voiceTranscript.value = text
    }

    // ---- Vision ----

    fun analyzeImage(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _visionResult.value = AstraUiState.Loading
            try {
                val (analysis, modelUsed) = aiEngine.analyzeVision(
                    image = bitmap,
                    question = question,
                    language = preferences.value.voiceLanguage,
                )
                _activeModelLabel.value = modelUsed
                _sessionAiCalls.value += 1
                _visionResult.value = AstraUiState.Success(analysis)
            } catch (e: TimeoutCancellationException) {
                _visionResult.value = AstraUiState.Error("Vision analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision failed", e)
                _visionResult.value = AstraUiState.Error(e.localizedMessage ?: "Vision analysis failed.")
            }
        }
    }

    // ---- Autonomous Agent ----

    fun planAgentTask(goal: String) {
        val clean = goal.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _agentPlanning.value = true
            try {
                val plan = aiEngine.generateAgentPlan(clean)
                val needsApproval = plan.steps.any { it.requiresApproval }
                val logs = listOf(
                    "Plan generated via Gemini AI Logic (${plan.steps.size} steps).",
                    "External tools are verified before execution; disconnected tools remain paused honestly.",
                )
                repository.createAgentTask(
                    goal = clean,
                    status = if (needsApproval) AgentStatus.AWAITING_APPROVAL else AgentStatus.PAUSED,
                    summary = plan.summary,
                    steps = plan.steps,
                    logs = logs,
                ).onSuccess {
                    _sessionAiCalls.value += 1
                    showBanner("Agent plan created and saved.")
                }.onFailure {
                    showBanner(it.localizedMessage ?: "Failed to save agent plan.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Agent planning failed", e)
                showBanner(e.localizedMessage ?: "Failed to plan task.")
            } finally {
                _agentPlanning.value = false
            }
        }
    }

    fun updateAgentTaskStatus(task: AgentTaskRecord, newStatus: AgentStatus, logEntry: String) {
        viewModelScope.launch {
            val updatedLogs = (task.logs + logEntry).takeLast(40)
            repository.updateAgentTask(task.id, newStatus, task.summary, task.parsedSteps(), updatedLogs)
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update task.") }
        }
    }

    fun approveAgentStep(task: AgentTaskRecord, stepIndex: Int) {
        viewModelScope.launch {
            val steps = task.parsedSteps().toMutableList()
            if (stepIndex !in steps.indices) return@launch
            val current = steps[stepIndex]
            val newStepStatus = if (current.tool == "gemini_core") "COMPLETED" else "BLOCKED_DISCONNECTED"
            steps[stepIndex] = current.copy(status = newStepStatus, requiresApproval = false)
            val logMsg = if (current.tool == "gemini_core") {
                "Step ${stepIndex + 1} (${current.stepTitle}) marked ready/approved."
            } else {
                "Step ${stepIndex + 1} approved by user, paused because '${current.tool}' provider is not connected."
            }
            val nextStatus = when {
                steps.all { it.status == "COMPLETED" } -> AgentStatus.COMPLETED
                steps.any { it.status == "BLOCKED_DISCONNECTED" } -> AgentStatus.PAUSED
                else -> AgentStatus.RUNNING
            }
            repository.updateAgentTask(
                task.id,
                nextStatus,
                task.summary,
                steps,
                (task.logs + logMsg).takeLast(40),
            ).onFailure { showBanner(it.localizedMessage ?: "Failed to update step.") }
        }
    }

    fun deleteAgentTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteAgentTask(taskId)
                .onSuccess { showBanner("Agent task removed.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to remove task.") }
        }
    }

    // ---- Video Creator Studio ----

    fun generateAndSaveVideoProject(
        prompt: String,
        mode: VideoMode,
        aspectRatio: String,
        durationSec: Int,
        visualStyle: String,
        language: String,
        voiceover: String,
        subtitlesEnabled: Boolean,
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            showBanner("Enter a video concept or prompt first.")
            return
        }
        viewModelScope.launch {
            _videoGenerating.value = true
            try {
                val result = aiEngine.generateVideoScript(
                    prompt = clean,
                    mode = mode,
                    aspectRatio = aspectRatio,
                    durationSec = durationSec,
                    visualStyle = visualStyle,
                    language = language,
                )
                repository.saveVideoProject(
                    existingId = null,
                    title = result.title,
                    mode = mode,
                    prompt = clean,
                    script = result.script,
                    aspectRatio = aspectRatio,
                    durationSec = durationSec,
                    visualStyle = visualStyle,
                    language = language,
                    voiceover = voiceover,
                    subtitlesEnabled = subtitlesEnabled,
                    status = "SCRIPT_READY",
                    scenes = result.scenes,
                ).onSuccess {
                    _sessionAiCalls.value += 1
                    showBanner("Script & storyboard saved! Connect a T2V provider to render.")
                }.onFailure {
                    showBanner(it.localizedMessage ?: "Failed to save video project.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video script generation failed", e)
                showBanner(e.localizedMessage ?: "Video script generation failed.")
            } finally {
                _videoGenerating.value = false
            }
        }
    }

    fun saveVideoProjectDraft(project: VideoProjectRecord, updatedScenes: List<VideoSceneItem>, status: String) {
        viewModelScope.launch {
            val mode = VideoMode.entries.firstOrNull { it.name == project.mode } ?: VideoMode.SCRIPT_TO_VIDEO
            repository.saveVideoProject(
                existingId = project.id,
                title = project.title,
                mode = mode,
                prompt = project.prompt,
                script = project.script,
                aspectRatio = project.aspectRatio,
                durationSec = project.durationSec.toInt(),
                visualStyle = project.visualStyle,
                language = project.language,
                voiceover = project.voiceover,
                subtitlesEnabled = project.subtitlesEnabled,
                status = status,
                scenes = updatedScenes,
            ).onSuccess { showBanner("Project updated.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update project.") }
        }
    }

    fun deleteVideoProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteVideoProject(projectId)
                .onSuccess { showBanner("Video project deleted.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to delete project.") }
        }
    }

    // ---- Memory ----

    fun saveMemory(
        existingId: String?,
        title: String,
        content: String,
        category: MemoryCategory,
        importance: Int,
        privateEntry: Boolean,
    ) {
        viewModelScope.launch {
            val res = if (existingId == null) {
                repository.addMemory(title, content, category, importance, privateEntry)
            } else {
                repository.updateMemory(existingId, title, content, category, importance, privateEntry)
            }
            res.onSuccess { showBanner(if (existingId == null) "Memory saved." else "Memory updated.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to save memory.") }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
                .onSuccess { showBanner("Memory removed.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to remove memory.") }
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
                .onSuccess { showBanner("All memories cleared.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to clear memories.") }
        }
    }

    // ---- Life Items ----

    fun addLifeItem(
        type: LifeItemType,
        title: String,
        details: String,
        category: String,
        amount: Double = 0.0,
        dueLabel: String = "",
    ) {
        viewModelScope.launch {
            repository.addLifeItem(type, title, details, category, amount, dueLabel)
                .onSuccess { showBanner("${type.label.dropLast(1)} added.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to save item.") }
        }
    }

    fun toggleLifeItem(item: LifeItemRecord) {
        viewModelScope.launch {
            repository.toggleLifeItem(item.id, !item.completed)
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update item.") }
        }
    }

    fun deleteLifeItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteLifeItem(itemId)
                .onSuccess { showBanner("Item deleted.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to delete item.") }
        }
    }

    // ---- Cloudinary Media Storage ----

    fun currentCloudinaryConfig(): CloudinaryConfig =
        cloudinaryService.resolveConfig(preferences.value)

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun uploadMedia(
        uri: Uri,
        resourceType: MediaResourceType,
        purpose: MediaPurpose,
        title: String,
    ) {
        if (_isUploadingMedia.value) return
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            _uploadError.value = "Sign in with Google before uploading to Cloudinary."
            return
        }
        val config = currentCloudinaryConfig()
        if (!config.isConfigured) {
            _uploadError.value = "Cloudinary is not configured yet. Set Cloud Name and Upload Preset or Signing Endpoint in Cloud settings."
            return
        }
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _uploadError.value = null
            _uploadProgress.value = 0.02f
            try {
                val uploadRes = cloudinaryService.uploadMediaUri(
                    uri = uri,
                    resourceType = resourceType,
                    purpose = purpose,
                    config = config,
                    userId = uid,
                    onProgress = { progress ->
                        _uploadProgress.value = progress
                    },
                )
                val uploaded = uploadRes.getOrElse { err ->
                    _uploadError.value = err.localizedMessage ?: "Cloudinary upload failed."
                    return@launch
                }
                val resolvedTitle = title.trim().ifBlank {
                    "${purpose.label} ${if (resourceType == MediaResourceType.VIDEO) "Video" else "Image"}"
                }
                repository.addMediaAsset(
                    title = resolvedTitle,
                    uploadResult = uploaded,
                    purpose = purpose,
                ).onSuccess {
                    when (purpose) {
                        MediaPurpose.PROFILE -> {
                            if (resourceType == MediaResourceType.IMAGE) {
                                settingsStore.setCustomProfileImageUrl(uploaded.secureUrl)
                            }
                        }
                        MediaPurpose.AVATAR -> {
                            if (resourceType == MediaResourceType.IMAGE) {
                                settingsStore.setCustomAvatarUrl(uploaded.secureUrl)
                            }
                        }
                        else -> Unit
                    }
                    showBanner(
                        if (purpose == MediaPurpose.PROFILE || purpose == MediaPurpose.AVATAR) {
                            "${purpose.label} uploaded to Cloudinary and applied."
                        } else {
                            "Uploaded to Cloudinary (${uploaded.uploadMode})."
                        },
                    )
                }.onFailure { err ->
                    _uploadError.value = "Uploaded to Cloudinary, but failed to save metadata: ${err.localizedMessage}"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cloudinary upload failed", e)
                _uploadError.value = e.localizedMessage ?: "Upload failed."
            } finally {
                _isUploadingMedia.value = false
                _uploadProgress.value = null
            }
        }
    }

    fun renameMediaAsset(asset: MediaAssetRecord, newTitle: String, newPurpose: MediaPurpose) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateMediaAssetMeta(asset.id, clean, newPurpose)
                .onSuccess { showBanner("Media details updated.") }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to update media.") }
        }
    }

    fun setAsProfileImage(asset: MediaAssetRecord) {
        if (asset.resolvedResourceType() != MediaResourceType.IMAGE) {
            showBanner("Select an image asset for your profile photo.")
            return
        }
        viewModelScope.launch {
            settingsStore.setCustomProfileImageUrl(asset.secureUrl)
            showBanner("Profile photo updated from Cloudinary.")
        }
    }

    fun setAsCustomAvatar(asset: MediaAssetRecord) {
        if (asset.resolvedResourceType() != MediaResourceType.IMAGE) {
            showBanner("Select an image asset for your AI avatar.")
            return
        }
        viewModelScope.launch {
            settingsStore.setCustomAvatarUrl(asset.secureUrl)
            showBanner("AI avatar updated from Cloudinary.")
        }
    }

    fun deleteMediaAsset(asset: MediaAssetRecord, attemptRemoteDelete: Boolean) {
        viewModelScope.launch {
            val config = currentCloudinaryConfig()
            var remoteNote = "Removed from cloud library."
            if (attemptRemoteDelete && config.isSignedReady) {
                val remoteRes = cloudinaryService.requestRemoteDelete(
                    publicId = asset.publicId,
                    resourceType = asset.resolvedResourceType(),
                    config = config,
                )
                remoteNote = remoteRes.getOrElse { err ->
                    showBanner("Remote delete failed (${err.localizedMessage}). Firestore entry kept.")
                    return@launch
                }
            } else if (attemptRemoteDelete && !config.isSignedReady) {
                remoteNote = "Removed from Firestore library. Remote file deletion requires a signed backend endpoint."
            }
            repository.deleteMediaAsset(asset.id)
                .onSuccess {
                    if (preferences.value.customProfileImageUrl == asset.secureUrl) {
                        settingsStore.setCustomProfileImageUrl("")
                    }
                    if (preferences.value.customAvatarUrl == asset.secureUrl) {
                        settingsStore.setCustomAvatarUrl("")
                    }
                    showBanner(remoteNote)
                }
                .onFailure { showBanner(it.localizedMessage ?: "Failed to delete asset metadata.") }
        }
    }

    // ---- Settings ----

    fun setDarkMode(enabled: Boolean) { viewModelScope.launch { settingsStore.setDarkMode(enabled) } }
    fun setAccent(accent: AstraAccent) { viewModelScope.launch { settingsStore.setAccent(accent) } }
    fun setAnimations(enabled: Boolean) { viewModelScope.launch { settingsStore.setAnimationsEnabled(enabled) } }
    fun setFontScale(scale: Float) { viewModelScope.launch { settingsStore.setFontScale(scale) } }
    fun setAvatar(avatar: AvatarPersona) { viewModelScope.launch { settingsStore.setAvatarPersona(avatar) } }
    fun setPersonality(style: PersonalityStyle) { viewModelScope.launch { settingsStore.setPersonality(style) } }
    fun setVoiceLanguage(lang: VoiceLanguage) { viewModelScope.launch { settingsStore.setVoiceLanguage(lang) } }
    fun setVoiceSpeed(speed: Float) { viewModelScope.launch { settingsStore.setVoiceSpeed(speed) } }
    fun setAutoSpeak(enabled: Boolean) { viewModelScope.launch { settingsStore.setAutoSpeak(enabled) } }
    fun setMemoryContext(enabled: Boolean) { viewModelScope.launch { settingsStore.setMemoryContextEnabled(enabled) } }
    fun setBackendUrl(url: String) {
        viewModelScope.launch {
            val trimmed = url.trim().trimEnd('/')
            when {
                trimmed.isEmpty() -> {
                    settingsStore.setCustomBackendUrl("")
                    showBanner("Custom backend cleared — running in Backend Not Connected mode.")
                }
                com.example.data.BackendEndpointResolver.isValidProductionHttpsUrl(trimmed) -> {
                    settingsStore.setCustomBackendUrl(trimmed)
                    showBanner("Custom HTTPS backend URL saved.")
                }
                else -> {
                    showBanner("Please enter a valid production https:// URL (no localhost or placeholder) or leave empty.")
                }
            }
        }
    }
    fun setRouting(primary: String, fallback: String) { viewModelScope.launch { settingsStore.setRouting(primary, fallback); showBanner("Routing policy updated.") } }
    fun setCloudinaryConfig(cloudName: String, uploadPreset: String, signingEndpoint: String) {
        viewModelScope.launch {
            settingsStore.setCloudinaryConfig(cloudName, uploadPreset, signingEndpoint)
            showBanner("Cloudinary settings saved locally.")
        }
    }
    fun setCustomProfileImageUrl(url: String) {
        viewModelScope.launch {
            settingsStore.setCustomProfileImageUrl(url)
            showBanner(if (url.isBlank()) "Custom profile photo cleared." else "Profile photo updated.")
        }
    }
    fun setCustomAvatarUrl(url: String) {
        viewModelScope.launch {
            settingsStore.setCustomAvatarUrl(url)
            showBanner(if (url.isBlank()) "Custom AI avatar cleared." else "AI avatar updated.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val app = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AstraViewModel(
                        appContext = app,
                        repository = AstraRepository(app),
                        aiEngine = FirebaseAiEngine(),
                        settingsStore = SettingsDataStore(app),
                        controlService = AndroidControlService(app),
                        voiceEngine = VoiceEngine(app),
                        cloudinaryService = CloudinaryService(app),
                    ) as T
                }
            }
        }
    }
}
