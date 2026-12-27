package com.pixelai.app.presentation.state

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import com.pixelai.app.data.imaging.ImageEngine
import com.pixelai.app.data.local.SettingsDataStore
import com.pixelai.app.data.repository.AiEditingRepository
import com.pixelai.app.data.repository.ProjectRepository
import com.pixelai.app.domain.model.AiToolType
import com.pixelai.app.domain.model.AppUserSettings
import com.pixelai.app.domain.model.AspectRatioPreset
import com.pixelai.app.domain.model.BackgroundPreset
import com.pixelai.app.domain.model.ChatMessage
import com.pixelai.app.domain.model.CropRotateState
import com.pixelai.app.domain.model.EditSnapshot
import com.pixelai.app.domain.model.ExportConfig
import com.pixelai.app.domain.model.ExportFormat
import com.pixelai.app.domain.model.ExportResolution
import com.pixelai.app.domain.model.ManualAdjustments
import com.pixelai.app.domain.model.PhotoFilter
import com.pixelai.app.domain.model.SavedProject
import com.pixelai.app.domain.model.StickerOverlay
import com.pixelai.app.domain.model.TextOverlay
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlin.math.hypot

data class PixelAiUiState(
    val activeProjectId: String = UUID.randomUUID().toString(),
    val projectTitle: String = "Untitled Edit",
    val originalPath: String? = null,
    val originalBitmap: Bitmap? = null,
    val aiBaseBitmap: Bitmap? = null,
    val currentAiPath: String? = null,
    val previewBitmap: Bitmap? = null,
    val adjustments: ManualAdjustments = ManualAdjustments(),
    val cropRotate: CropRotateState = CropRotateState(),
    val selectedFilter: PhotoFilter = PhotoFilter.ORIGINAL,
    val filterIntensity: Float = 1f,
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickerOverlays: List<StickerOverlay> = emptyList(),
    val undoStack: List<EditSnapshot> = emptyList(),
    val redoStack: List<EditSnapshot> = emptyList(),
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            isUser = false,
            text = "Upload or open a photo and tell me how to edit it. Try: \"Make this image look cinematic\" or \"Make the lighting look professional.\""
        )
    ),
    val selectedAiTool: AiToolType = AiToolType.PROMPT_EDIT,
    val maskPoints: List<Pair<Float, Float>> = emptyList(),
    val brushRadiusNorm: Float = 0.045f,
    val isEraserMode: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
    val lastExportedUri: Uri? = null,
    val isProcessingAi: Boolean = false,
    val isLoadingImage: Boolean = false,
    val processingLabel: String = "Applying AI Magic…",
    val isExporting: Boolean = false,
    val showConsentDialog: Boolean = false,
    val pendingAiAction: (() -> Unit)? = null,
    val statusBanner: String? = null,
    val errorMessage: String? = null
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasActiveImage: Boolean get() = originalBitmap != null
}

@HiltViewModel
class PixelAiViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val projectRepository: ProjectRepository,
    private val aiRepository: AiEditingRepository,
    private val settingsDataStore: SettingsDataStore,
    private val imageLoader: ImageLoader
) : ViewModel() {

    private val _uiState = MutableStateFlow(PixelAiUiState())
    val uiState: StateFlow<PixelAiUiState> = _uiState.asStateFlow()

    val settings: StateFlow<AppUserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppUserSettings())

    val savedProjects: StateFlow<List<SavedProject>> = projectRepository.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var renderJob: Job? = null

    fun completeOnboarding() {
        viewModelScope.launch { settingsDataStore.setOnboardingCompleted(true) }
    }

    fun loadFromGalleryUri(uri: Uri, onReady: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true, errorMessage = null) }
            runCatching {
                val bmp = ImageEngine.decodeUriSafely(context, uri)
                val savedPath = ImageEngine.saveBitmapToInternal(context, bmp, "originals")
                initNewProject(bmp, savedPath, "Gallery Edit")
            }.onSuccess {
                _uiState.update { it.copy(isLoadingImage = false) }
                onReady()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        errorMessage = err.message ?: "Failed to load selected photo. Try Browse Gallery / Files."
                    )
                }
            }
        }
    }

    fun loadFromCameraFile(file: File, onReady: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true, errorMessage = null) }
            runCatching {
                val bmp = ImageEngine.decodeFileSafely(file)
                file.delete()
                val savedPath = ImageEngine.saveBitmapToInternal(context, bmp, "originals")
                initNewProject(bmp, savedPath, "Camera Shot")
            }.onSuccess {
                _uiState.update { it.copy(isLoadingImage = false) }
                onReady()
            }.onFailure { err ->
                file.delete()
                _uiState.update {
                    it.copy(
                        isLoadingImage = false,
                        errorMessage = err.message ?: "Camera import failed."
                    )
                }
            }
        }
    }

    fun loadSampleStudio(styleIndex: Int, onReady: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true, errorMessage = null) }
            runCatching {
                val bmp = ImageEngine.generateSampleStudioBitmap(styleIndex)
                val savedPath = ImageEngine.saveBitmapToInternal(context, bmp, "originals")
                val name = when (styleIndex % 3) {
                    0 -> "Studio Dusk"
                    1 -> "Golden Horizon"
                    else -> "Arctic Neon"
                }
                initNewProject(bmp, savedPath, name)
            }.onSuccess {
                _uiState.update { it.copy(isLoadingImage = false) }
                onReady()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isLoadingImage = false, errorMessage = err.message ?: "Failed to load sample.")
                }
            }
        }
    }

    fun reopenSavedProject(project: SavedProject, onReady: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val orig = ImageEngine.decodeFileSafely(File(project.originalPath))
                val aiBmp = project.currentAiPath?.let { path ->
                    runCatching { ImageEngine.decodeFileSafely(File(path)) }.getOrNull()
                }
                val filter = PhotoFilter.entries.firstOrNull { it.name == project.lastFilter }
                    ?: PhotoFilter.ORIGINAL
                _uiState.value = PixelAiUiState(
                    activeProjectId = project.id,
                    projectTitle = project.title,
                    originalPath = project.originalPath,
                    originalBitmap = orig,
                    aiBaseBitmap = aiBmp,
                    currentAiPath = project.currentAiPath,
                    previewBitmap = aiBmp ?: orig,
                    selectedFilter = filter
                )
                scheduleRender()
            }.onSuccess {
                onReady()
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Could not reopen project.") }
            }
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch { projectRepository.deleteProject(id) }
    }

    private suspend fun initNewProject(bitmap: Bitmap, originalPath: String, title: String) {
        val projectId = UUID.randomUUID().toString()
        _uiState.value = PixelAiUiState(
            activeProjectId = projectId,
            projectTitle = title,
            originalPath = originalPath,
            originalBitmap = bitmap,
            previewBitmap = bitmap,
            exportConfig = ExportConfig(
                format = settings.value.defaultExportFormat,
                quality = settings.value.defaultExportQuality
            )
        )
        projectRepository.saveProject(
            id = projectId,
            title = title,
            originalPath = originalPath,
            thumbnailPath = originalPath,
            currentAiPath = null,
            lastFilter = PhotoFilter.ORIGINAL.name,
            editCount = 0
        )
    }

    private fun pushSnapshot(label: String) {
        val s = _uiState.value
        val snapshot = EditSnapshot(
            label = label,
            adjustments = s.adjustments,
            cropRotate = s.cropRotate,
            filter = s.selectedFilter,
            filterIntensity = s.filterIntensity,
            textOverlays = s.textOverlays,
            stickerOverlays = s.stickerOverlays,
            aiImagePath = s.currentAiPath
        )
        _uiState.update {
            it.copy(
                undoStack = (it.undoStack + snapshot).takeLast(25),
                redoStack = emptyList()
            )
        }
        viewModelScope.launch {
            projectRepository.recordHistoryStep(s.activeProjectId, snapshot)
        }
    }

    fun updateAdjustments(adjustments: ManualAdjustments, recordHistory: Boolean = false, label: String = "Adjust") {
        if (recordHistory) pushSnapshot(label)
        _uiState.update { it.copy(adjustments = adjustments) }
        scheduleRender()
    }

    fun selectFilter(filter: PhotoFilter) {
        pushSnapshot("Filter: ${filter.displayName}")
        _uiState.update { it.copy(selectedFilter = filter) }
        scheduleRender()
        persistCurrentProject()
    }

    fun updateFilterIntensity(intensity: Float) {
        _uiState.update { it.copy(filterIntensity = intensity.coerceIn(0f, 1f)) }
        scheduleRender()
    }

    fun rotate90() {
        pushSnapshot("Rotate 90°")
        _uiState.update {
            it.copy(cropRotate = it.cropRotate.copy(rotationDegrees = (it.cropRotate.rotationDegrees + 90) % 360))
        }
        scheduleRender()
    }

    fun flipHorizontal() {
        pushSnapshot("Flip Horizontal")
        _uiState.update {
            it.copy(cropRotate = it.cropRotate.copy(flipHorizontal = !it.cropRotate.flipHorizontal))
        }
        scheduleRender()
    }

    fun selectAspectRatio(preset: AspectRatioPreset) {
        pushSnapshot("Crop ${preset.label}")
        _uiState.update {
            it.copy(cropRotate = it.cropRotate.copy(aspectRatio = preset))
        }
        scheduleRender()
    }

    fun addTextOverlay(text: String, colorHex: Long = 0xFFFFFFFF) {
        val clean = text.trim()
        if (clean.isBlank()) return
        pushSnapshot("Add Text")
        _uiState.update {
            it.copy(textOverlays = it.textOverlays + TextOverlay(text = clean, colorHex = colorHex))
        }
        scheduleRender()
    }

    fun addSticker(emoji: String) {
        pushSnapshot("Add Sticker")
        _uiState.update {
            it.copy(stickerOverlays = it.stickerOverlays + StickerOverlay(emoji = emoji))
        }
        scheduleRender()
    }

    fun clearOverlays() {
        if (_uiState.value.textOverlays.isEmpty() && _uiState.value.stickerOverlays.isEmpty()) return
        pushSnapshot("Clear Overlays")
        _uiState.update { it.copy(textOverlays = emptyList(), stickerOverlays = emptyList()) }
        scheduleRender()
    }

    fun resetAllEdits() {
        pushSnapshot("Reset All")
        _uiState.update {
            it.copy(
                aiBaseBitmap = null,
                currentAiPath = null,
                adjustments = ManualAdjustments(),
                cropRotate = CropRotateState(),
                selectedFilter = PhotoFilter.ORIGINAL,
                filterIntensity = 1f,
                textOverlays = emptyList(),
                stickerOverlays = emptyList(),
                maskPoints = emptyList()
            )
        }
        scheduleRender()
    }

    fun undo() {
        val s = _uiState.value
        if (s.undoStack.isEmpty()) return
        val currentSnapshot = EditSnapshot(
            label = "Redo",
            adjustments = s.adjustments,
            cropRotate = s.cropRotate,
            filter = s.selectedFilter,
            filterIntensity = s.filterIntensity,
            textOverlays = s.textOverlays,
            stickerOverlays = s.stickerOverlays,
            aiImagePath = s.currentAiPath
        )
        val previous = s.undoStack.last()
        viewModelScope.launch {
            val aiBmp = previous.aiImagePath?.let { path ->
                runCatching { ImageEngine.decodeFileSafely(File(path)) }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    undoStack = it.undoStack.dropLast(1),
                    redoStack = it.redoStack + currentSnapshot,
                    adjustments = previous.adjustments,
                    cropRotate = previous.cropRotate,
                    selectedFilter = previous.filter,
                    filterIntensity = previous.filterIntensity,
                    textOverlays = previous.textOverlays,
                    stickerOverlays = previous.stickerOverlays,
                    currentAiPath = previous.aiImagePath,
                    aiBaseBitmap = aiBmp
                )
            }
            scheduleRender()
        }
    }

    fun redo() {
        val s = _uiState.value
        if (s.redoStack.isEmpty()) return
        val currentSnapshot = EditSnapshot(
            label = "Undo",
            adjustments = s.adjustments,
            cropRotate = s.cropRotate,
            filter = s.selectedFilter,
            filterIntensity = s.filterIntensity,
            textOverlays = s.textOverlays,
            stickerOverlays = s.stickerOverlays,
            aiImagePath = s.currentAiPath
        )
        val next = s.redoStack.last()
        viewModelScope.launch {
            val aiBmp = next.aiImagePath?.let { path ->
                runCatching { ImageEngine.decodeFileSafely(File(path)) }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    redoStack = it.redoStack.dropLast(1),
                    undoStack = it.undoStack + currentSnapshot,
                    adjustments = next.adjustments,
                    cropRotate = next.cropRotate,
                    selectedFilter = next.filter,
                    filterIntensity = next.filterIntensity,
                    textOverlays = next.textOverlays,
                    stickerOverlays = next.stickerOverlays,
                    currentAiPath = next.aiImagePath,
                    aiBaseBitmap = aiBmp
                )
            }
            scheduleRender()
        }
    }

    private fun scheduleRender() {
        val s = _uiState.value
        val base = s.aiBaseBitmap ?: s.originalBitmap ?: return
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            val rendered = ImageEngine.renderEditedBitmap(
                source = base,
                adjustments = s.adjustments,
                cropRotate = s.cropRotate,
                filter = s.selectedFilter,
                filterIntensity = s.filterIntensity,
                textOverlays = s.textOverlays,
                stickerOverlays = s.stickerOverlays
            )
            _uiState.update { it.copy(previewBitmap = rendered) }
        }
    }

    fun selectAiTool(tool: AiToolType) {
        _uiState.update { it.copy(selectedAiTool = tool) }
    }

    fun submitAiPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank()) return
        ensureConsentThenRun {
            runPromptEditInternal(prompt)
        }
    }

    fun applyQuickAiTool(tool: AiToolType) {
        ensureConsentThenRun {
            runPromptEditInternal(tool.defaultPrompt, tool.title)
        }
    }

    fun applyBackgroundPreset(preset: BackgroundPreset) {
        val base = _uiState.value.previewBitmap ?: _uiState.value.originalBitmap ?: return
        ensureConsentThenRun {
            viewModelScope.launch {
                pushSnapshot("BG: ${preset.label}")
                _uiState.update {
                    it.copy(isProcessingAi = true, processingLabel = "Replacing background (${preset.label})…")
                }
                val result = aiRepository.executeBackgroundSwap(
                    sourceBitmap = base,
                    preset = preset,
                    useOfflineDemo = settings.value.offlineDemoMode
                )
                handleAiResult(result, "BG: ${preset.label}")
            }
        }
    }

    fun addMaskPoint(nx: Float, ny: Float) {
        _uiState.update { it.copy(maskPoints = it.maskPoints + (nx to ny)) }
    }

    fun eraseMaskNear(nx: Float, ny: Float) {
        val radius = _uiState.value.brushRadiusNorm * 1.4f
        _uiState.update { state ->
            state.copy(maskPoints = state.maskPoints.filter { (px, py) -> hypot(px - nx, py - ny) > radius })
        }
    }

    fun setBrushRadius(radiusNorm: Float) {
        _uiState.update { it.copy(brushRadiusNorm = radiusNorm.coerceIn(0.02f, 0.11f)) }
    }

    fun toggleEraser(enabled: Boolean) {
        _uiState.update { it.copy(isEraserMode = enabled) }
    }

    fun clearMask() {
        _uiState.update { it.copy(maskPoints = emptyList()) }
    }

    fun runObjectRemoval() {
        val s = _uiState.value
        val base = s.previewBitmap ?: s.originalBitmap ?: return
        if (s.maskPoints.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Brush over an unwanted object first.") }
            return
        }
        ensureConsentThenRun {
            viewModelScope.launch {
                pushSnapshot("Object Removal")
                _uiState.update { it.copy(isProcessingAi = true, processingLabel = "Removing brushed objects…") }
                val result = aiRepository.executeObjectRemoval(
                    sourceBitmap = base,
                    maskPoints = s.maskPoints,
                    brushRadiusNorm = s.brushRadiusNorm,
                    useOfflineDemo = settings.value.offlineDemoMode
                )
                _uiState.update { it.copy(maskPoints = emptyList()) }
                handleAiResult(result, "Object Removal")
            }
        }
    }

    private fun runPromptEditInternal(prompt: String, label: String = "AI Prompt") {
        val s = _uiState.value
        val base = s.previewBitmap ?: s.originalBitmap ?: return
        viewModelScope.launch {
            pushSnapshot(label)
            _uiState.update {
                it.copy(
                    isProcessingAi = true,
                    processingLabel = "Understanding prompt with Gemini…",
                    chatMessages = it.chatMessages + ChatMessage(isUser = true, text = prompt)
                )
            }
            val result = aiRepository.executePromptEdit(
                prompt = prompt,
                sourceBitmap = base,
                currentAdjustments = s.adjustments,
                conversationHistory = s.chatMessages.takeLast(6).map { "${if (it.isUser) "User" else "AI"}: ${it.text}" },
                useOfflineDemo = settings.value.offlineDemoMode
            )
            handleAiResult(result, label)
        }
    }

    private suspend fun handleAiResult(
        result: Result<com.pixelai.app.data.repository.AiEditOutcome>,
        label: String
    ) {
        result.onSuccess { outcome ->
            val newAiPath = outcome.generatedBitmap?.let { bmp ->
                ImageEngine.saveBitmapToInternal(context, bmp, "ai_layers")
            }
            _uiState.update { state ->
                state.copy(
                    isProcessingAi = false,
                    aiBaseBitmap = outcome.generatedBitmap ?: state.aiBaseBitmap,
                    currentAiPath = newAiPath ?: state.currentAiPath,
                    selectedFilter = outcome.suggestedFilter ?: state.selectedFilter,
                    adjustments = outcome.adjustmentTweaks ?: state.adjustments,
                    chatMessages = state.chatMessages + ChatMessage(
                        isUser = false,
                        text = outcome.assistantReply,
                        operationTag = outcome.operationTag
                    ),
                    statusBanner = "$label applied${if (outcome.usedDemoFallback) " (Offline Preview)" else ""}"
                )
            }
            scheduleRender()
            persistCurrentProject()
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isProcessingAi = false,
                    errorMessage = err.message ?: "AI request failed. Check connection or use Offline Mode.",
                    chatMessages = it.chatMessages + ChatMessage(
                        isUser = false,
                        text = "Couldn't complete edit: ${err.message ?: "Network/server error"}"
                    )
                )
            }
        }
    }

    private fun ensureConsentThenRun(action: () -> Unit) {
        if (settings.value.offlineDemoMode || settings.value.aiUploadConsentGranted) {
            action()
        } else {
            _uiState.update { it.copy(showConsentDialog = true, pendingAiAction = action) }
        }
    }

    fun grantAiConsent() {
        viewModelScope.launch {
            settingsDataStore.setAiUploadConsent(true)
            val action = _uiState.value.pendingAiAction
            _uiState.update { it.copy(showConsentDialog = false, pendingAiAction = null) }
            action?.invoke()
        }
    }

    fun continueOfflineFromConsent() {
        viewModelScope.launch {
            settingsDataStore.setOfflineDemoMode(true)
            val action = _uiState.value.pendingAiAction
            _uiState.update { it.copy(showConsentDialog = false, pendingAiAction = null) }
            action?.invoke()
        }
    }

    fun dismissConsentDialog() {
        _uiState.update { it.copy(showConsentDialog = false, pendingAiAction = null) }
    }

    fun updateExportConfig(config: ExportConfig) {
        _uiState.update { it.copy(exportConfig = config) }
    }

    fun exportToGallery() {
        val bmp = _uiState.value.previewBitmap ?: _uiState.value.originalBitmap ?: return
        val cfg = _uiState.value.exportConfig
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            runCatching {
                ImageEngine.exportToGallery(context, bmp, cfg)
            }.onSuccess { uri ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        lastExportedUri = uri,
                        statusBanner = "Saved ${cfg.format.label} to Pictures/PixelAI!"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isExporting = false, errorMessage = err.message ?: "Export failed.")
                }
            }
        }
    }

    suspend fun prepareShareUri(): Uri? {
        val bmp = _uiState.value.previewBitmap ?: _uiState.value.originalBitmap ?: return null
        return runCatching { ImageEngine.createShareUri(context, bmp, _uiState.value.exportConfig.format) }.getOrNull()
    }

    fun persistCurrentProject() {
        val s = _uiState.value
        val orig = s.originalPath ?: return
        val thumbBmp = s.previewBitmap ?: s.originalBitmap ?: return
        viewModelScope.launch {
            val thumbPath = runCatching {
                ImageEngine.saveBitmapToInternal(context, thumbBmp, "thumbs")
            }.getOrDefault(orig)
            projectRepository.saveProject(
                id = s.activeProjectId,
                title = s.projectTitle,
                originalPath = orig,
                thumbnailPath = thumbPath,
                currentAiPath = s.currentAiPath,
                lastFilter = s.selectedFilter.name,
                editCount = s.undoStack.size
            )
        }
    }

    // Settings mutations
    fun setBackendUrl(url: String) = viewModelScope.launch { settingsDataStore.setBackendUrl(url) }
    fun setOfflineMode(enabled: Boolean) = viewModelScope.launch { settingsDataStore.setOfflineDemoMode(enabled) }
    fun setAiConsent(granted: Boolean) = viewModelScope.launch { settingsDataStore.setAiUploadConsent(granted) }
    fun setDefaultExport(format: ExportFormat, quality: Int) = viewModelScope.launch {
        settingsDataStore.setDefaultExport(format, quality)
    }

    fun clearImageCache() {
        viewModelScope.launch {
            imageLoader.memoryCache?.clear()
            imageLoader.diskCache?.clear()
            _uiState.update { it.copy(statusBanner = "Image cache cleared") }
        }
    }

    fun consumeMessages() {
        _uiState.update { it.copy(statusBanner = null, errorMessage = null) }
    }
}
