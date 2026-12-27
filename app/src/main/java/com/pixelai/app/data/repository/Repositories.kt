package com.pixelai.app.data.repository

import android.graphics.Bitmap
import com.google.gson.Gson
import com.pixelai.app.data.imaging.ImageEngine
import com.pixelai.app.data.local.EditHistoryEntity
import com.pixelai.app.data.local.ProjectDao
import com.pixelai.app.data.local.ProjectEntity
import com.pixelai.app.data.remote.EditImageRequest
import com.pixelai.app.data.remote.PixelAiApiService
import com.pixelai.app.data.remote.PlanEditRequest
import com.pixelai.app.domain.model.AiToolType
import com.pixelai.app.domain.model.BackgroundPreset
import com.pixelai.app.domain.model.EditSnapshot
import com.pixelai.app.domain.model.ManualAdjustments
import com.pixelai.app.domain.model.PhotoFilter
import com.pixelai.app.domain.model.SavedProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class AiEditOutcome(
    val assistantReply: String,
    val operationTag: String,
    val suggestedFilter: PhotoFilter? = null,
    val adjustmentTweaks: ManualAdjustments? = null,
    val generatedBitmap: Bitmap? = null,
    val usedDemoFallback: Boolean = false
)

@Singleton
class ProjectRepository @Inject constructor(
    private val dao: ProjectDao
) {
    private val gson = Gson()

    fun observeProjects(): Flow<List<SavedProject>> = dao.observeProjects().map { rows ->
        rows.map {
            SavedProject(
                id = it.id,
                title = it.title,
                originalPath = it.originalPath,
                thumbnailPath = it.thumbnailPath,
                currentAiPath = it.currentAiPath,
                lastFilter = it.lastFilter,
                editCount = it.editCount,
                updatedAtMillis = it.updatedAtMillis
            )
        }
    }

    suspend fun saveProject(
        id: String,
        title: String,
        originalPath: String,
        thumbnailPath: String,
        currentAiPath: String?,
        lastFilter: String,
        editCount: Int
    ) {
        dao.upsertProject(
            ProjectEntity(
                id = id,
                title = title,
                originalPath = originalPath,
                thumbnailPath = thumbnailPath,
                currentAiPath = currentAiPath,
                lastFilter = lastFilter,
                editCount = editCount,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun recordHistoryStep(projectId: String, step: EditSnapshot) {
        dao.insertHistoryStep(
            EditHistoryEntity(
                id = step.id,
                projectId = projectId,
                label = step.label,
                snapshotJson = gson.toJson(step),
                timestampMillis = step.timestampMillis
            )
        )
    }

    suspend fun deleteProject(id: String) {
        dao.deleteHistoryForProject(id)
        dao.deleteProject(id)
    }
}

@Singleton
class AiEditingRepository @Inject constructor(
    private val apiService: PixelAiApiService
) {
    /**
     * Routes AI requests through the configured secure backend proxy (Gemini 4 Hydrogen
     * for instruction planning + Gemini Nano Banana 2.1 for generative image editing).
     * Falls back cleanly to local preview processing when Offline Demo Mode is active.
     */
    suspend fun executePromptEdit(
        prompt: String,
        sourceBitmap: Bitmap,
        currentAdjustments: ManualAdjustments,
        conversationHistory: List<String>,
        useOfflineDemo: Boolean
    ): Result<AiEditOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            if (!useOfflineDemo) {
                val base64 = ImageEngine.toBase64(sourceBitmap)
                val plan = apiService.planEdit(
                    PlanEditRequest(
                        prompt = prompt,
                        imageBase64 = base64,
                        conversationHistory = conversationHistory
                    )
                )
                val edit = apiService.editImage(
                    EditImageRequest(
                        prompt = plan.refinedPrompt,
                        operation = plan.operation,
                        imageBase64 = base64
                    )
                )
                val editedBitmap = ImageEngine.fromBase64(edit.editedImageBase64)
                return@runCatching AiEditOutcome(
                    assistantReply = "${plan.assistantReply}\n(${edit.modelUsed})",
                    operationTag = plan.operation,
                    suggestedFilter = plan.suggestedFilter?.let { name ->
                        PhotoFilter.entries.firstOrNull { it.name.equals(name, true) }
                    },
                    generatedBitmap = editedBitmap,
                    usedDemoFallback = false
                )
            }

            // Offline intelligent preview engine so every prompt visibly edits the photo!
            delay(1150)
            simulateSmartPrompt(prompt, currentAdjustments)
        }
    }

    suspend fun executeToolEdit(
        tool: AiToolType,
        sourceBitmap: Bitmap,
        currentAdjustments: ManualAdjustments,
        useOfflineDemo: Boolean,
        customPrompt: String? = null
    ): Result<AiEditOutcome> {
        val prompt = customPrompt?.takeIf { it.isNotBlank() } ?: tool.defaultPrompt
        return executePromptEdit(
            prompt = prompt,
            sourceBitmap = sourceBitmap,
            currentAdjustments = currentAdjustments,
            conversationHistory = emptyList(),
            useOfflineDemo = useOfflineDemo
        )
    }

    suspend fun executeBackgroundSwap(
        sourceBitmap: Bitmap,
        preset: BackgroundPreset,
        useOfflineDemo: Boolean
    ): Result<AiEditOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            if (!useOfflineDemo) {
                val base64 = ImageEngine.toBase64(sourceBitmap)
                val edit = apiService.editImage(
                    EditImageRequest(
                        prompt = preset.prompt,
                        operation = if (preset == BackgroundPreset.TRANSPARENT) "BG_REMOVE" else "BG_REPLACE",
                        imageBase64 = base64,
                        preserveSubject = true
                    )
                )
                return@runCatching AiEditOutcome(
                    assistantReply = "Background updated: ${preset.label}",
                    operationTag = "BG_EDIT",
                    generatedBitmap = ImageEngine.fromBase64(edit.editedImageBase64)
                )
            }

            delay(1000)
            val resultBmp = if (preset == BackgroundPreset.SOFT_BLUR) {
                ImageEngine.renderEditedBitmap(
                    source = sourceBitmap,
                    adjustments = ManualAdjustments(blur = 0.25f, contrast = 1.08f, vignette = 0.2f),
                    cropRotate = com.pixelai.app.domain.model.CropRotateState(),
                    filter = PhotoFilter.PORTRAIT,
                    filterIntensity = 0.6f,
                    textOverlays = emptyList(),
                    stickerOverlays = emptyList()
                )
            } else {
                ImageEngine.applyLocalCutoutPreview(
                    source = sourceBitmap,
                    presetColors = preset.startColor to preset.endColor,
                    isTransparent = preset == BackgroundPreset.TRANSPARENT
                )
            }
            AiEditOutcome(
                assistantReply = "Applied '${preset.label}' backdrop (Local Preview Mode — connect secure backend for neural matting).",
                operationTag = if (preset == BackgroundPreset.TRANSPARENT) "BG_REMOVE" else "BG_REPLACE",
                generatedBitmap = resultBmp,
                usedDemoFallback = true
            )
        }
    }

    suspend fun executeObjectRemoval(
        sourceBitmap: Bitmap,
        maskPoints: List<Pair<Float, Float>>,
        brushRadiusNorm: Float,
        useOfflineDemo: Boolean
    ): Result<AiEditOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            if (!useOfflineDemo) {
                val base64 = ImageEngine.toBase64(sourceBitmap)
                val edit = apiService.editImage(
                    EditImageRequest(
                        prompt = "Remove the brushed unwanted objects cleanly and reconstruct the background seamlessly.",
                        operation = "OBJECT_REMOVE",
                        imageBase64 = base64,
                        preserveSubject = true
                    )
                )
                return@runCatching AiEditOutcome(
                    assistantReply = "Unwanted objects erased seamlessly.",
                    operationTag = "OBJECT_REMOVE",
                    generatedBitmap = ImageEngine.fromBase64(edit.editedImageBase64)
                )
            }

            delay(1050)
            val cleaned = ImageEngine.applyLocalInpaintPreview(sourceBitmap, maskPoints, brushRadiusNorm)
            AiEditOutcome(
                assistantReply = "Erased selected region (Local Inpaint Preview — connect backend proxy for generative fill).",
                operationTag = "OBJECT_REMOVE",
                generatedBitmap = cleaned,
                usedDemoFallback = true
            )
        }
    }

    private fun simulateSmartPrompt(prompt: String, current: ManualAdjustments): AiEditOutcome {
        val low = prompt.lowercase()
        return when {
            low.contains("cinematic") || low.contains("film") || low.contains("movie") -> AiEditOutcome(
                assistantReply = "Applied cinematic teal-and-amber grading with gentle contrast punch & subtle vignette.",
                operationTag = "CINEMATIC",
                suggestedFilter = PhotoFilter.CINEMATIC,
                adjustmentTweaks = current.copy(contrast = 1.22f, saturation = 1.12f, vignette = 0.34f, sharpness = 0.25f),
                usedDemoFallback = true
            )
            low.contains("light") || low.contains("studio") || low.contains("bright") || low.contains("exposure") -> AiEditOutcome(
                assistantReply = "Enhanced studio lighting, lifted shadow exposure, and balanced highlights.",
                operationTag = "AI_LIGHTING",
                suggestedFilter = PhotoFilter.PORTRAIT,
                adjustmentTweaks = current.copy(exposure = 0.22f, brightness = 0.10f, contrast = 1.12f, vignette = 0.22f),
                usedDemoFallback = true
            )
            low.contains("black") || low.contains("white") || low.contains("mono") || low.contains("noir") -> AiEditOutcome(
                assistantReply = "Converted to dramatic high-contrast Noir monochrome with crisp edges.",
                operationTag = "STYLE_NOIR",
                suggestedFilter = PhotoFilter.NOIR,
                adjustmentTweaks = current.copy(contrast = 1.3f, sharpness = 0.3f, vignette = 0.42f),
                usedDemoFallback = true
            )
            low.contains("colorize") || low.contains("vintage") || low.contains("old") || low.contains("restore") -> AiEditOutcome(
                assistantReply = "Restored clarity, balanced warm natural tones, and boosted fine detail.",
                operationTag = "RESTORE",
                suggestedFilter = PhotoFilter.GOLDEN_HOUR,
                adjustmentTweaks = current.copy(contrast = 1.18f, saturation = 1.15f, sharpness = 0.38f, temperature = 0.16f),
                usedDemoFallback = true
            )
            low.contains("cyber") || low.contains("neon") || low.contains("purple") -> AiEditOutcome(
                assistantReply = "Transformed with electric purple-blue cyberpunk neon tones.",
                operationTag = "STYLE_CYBER",
                suggestedFilter = PhotoFilter.CYBERPUNK,
                adjustmentTweaks = current.copy(contrast = 1.25f, saturation = 1.35f, vignette = 0.35f),
                usedDemoFallback = true
            )
            low.contains("snow") || low.contains("cool") || low.contains("winter") || low.contains("arctic") -> AiEditOutcome(
                assistantReply = "Shifted color grading to crisp cool arctic tones. For full neural background swap, open Remove BG or connect the backend proxy.",
                operationTag = "COOL_GRADE",
                suggestedFilter = PhotoFilter.ARCTIC,
                adjustmentTweaks = current.copy(temperature = -0.35f, contrast = 1.14f, sharpness = 0.25f),
                usedDemoFallback = true
            )
            low.contains("warm") || low.contains("sunset") || low.contains("golden") -> AiEditOutcome(
                assistantReply = "Added golden-hour warmth and soft luminous contrast.",
                operationTag = "WARM_GRADE",
                suggestedFilter = PhotoFilter.GOLDEN_HOUR,
                adjustmentTweaks = current.copy(temperature = 0.35f, exposure = 0.08f, saturation = 1.16f),
                usedDemoFallback = true
            )
            else -> AiEditOutcome(
                assistantReply = "Applied AI auto-enhance: sharpened micro-details, balanced contrast, and refined color saturation. Connect your secure backend proxy for full generative edits.",
                operationTag = "AI_ENHANCE",
                suggestedFilter = PhotoFilter.EMERALD,
                adjustmentTweaks = current.copy(contrast = 1.15f, saturation = 1.14f, sharpness = 0.35f, exposure = 0.08f),
                usedDemoFallback = true
            )
        }
    }
}
