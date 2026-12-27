package com.pixelai.app.domain.model

import androidx.compose.ui.graphics.Color
import java.util.UUID

/**
 * Full manual adjustment parameters — strictly non-destructive until export.
 */
data class ManualAdjustments(
    val brightness: Float = 0f,     // -1f..1f
    val contrast: Float = 1f,       // 0.5f..2f
    val saturation: Float = 1f,     // 0f..2f
    val exposure: Float = 0f,       // -1f..1f
    val sharpness: Float = 0f,      // 0f..1f
    val temperature: Float = 0f,    // -1f (cool)..1f (warm)
    val blur: Float = 0f,           // 0f..1f
    val vignette: Float = 0f        // 0f..1f
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 1f && saturation == 1f &&
            exposure == 0f && sharpness == 0f && temperature == 0f &&
            blur == 0f && vignette == 0f
}

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
    LANDSCAPE("16:9", 16f / 9f),
    STORY("9:16", 9f / 16f)
}

data class CropRotateState(
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.FREE
)

enum class PhotoFilter(
    val displayName: String,
    val badge: String,
    val previewAccent: Color
) {
    ORIGINAL("Original", "None", Color(0xFF64748B)),
    CINEMATIC("Cinematic", "Film", Color(0xFF0EA5E9)),
    MOODY("Moody", "Dark", Color(0xFF6366F1)),
    GOLDEN_HOUR("Golden", "Warm", Color(0xFFF59E0B)),
    NOIR("Noir B&W", "Mono", Color(0xFF94A3B8)),
    CYBERPUNK("Cyber", "Neon", Color(0xFFD946EF)),
    VINTAGE("Vintage", "Retro", Color(0xFFEA580C)),
    ARCTIC("Arctic", "Cool", Color(0xFF38BDF8)),
    PORTRAIT("Portrait", "Soft", Color(0xFFEC4899)),
    EMERALD("Emerald", "Vivid", Color(0xFF10B981))
}

data class TextOverlay(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.5f,
    val colorHex: Long = 0xFFFFFFFF,
    val sizeSp: Float = 26f
)

data class StickerOverlay(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String,
    val normalizedX: Float = 0.5f,
    val normalizedY: Float = 0.35f,
    val scale: Float = 1f
)

enum class AiToolType(
    val title: String,
    val subtitle: String,
    val defaultPrompt: String,
    val emoji: String,
    val isPro: Boolean = false
) {
    PROMPT_EDIT("AI Prompt Edit", "Edit with natural language", "Make this image look cinematic with rich teal and amber tones", "✨"),
    BG_REMOVE("Remove BG", "Isolate main subject", "Remove the background cleanly and keep the subject crisp with natural hair edges", "✂️"),
    BG_REPLACE("Replace BG", "Swap any scenery", "Replace the background with a dramatic snowy mountain peak at golden hour", "🏔️"),
    OBJECT_REMOVE("Object Erase", "Brush & remove clutter", "Remove the brushed unwanted objects seamlessly and fill matching texture", "🪄"),
    AUTO_ENHANCE("AI Enhance", "Boost clarity & detail", "Improve overall image quality, dynamic range, clarity, and balanced colors", "⚡"),
    UPSCALE("AI Upscale", "2× crisp resolution", "Upscale image sharpness, fine textures, and edge fidelity without artifacts", "🔍", true),
    RESTORE("Old Restore", "Fix faded photos", "Restore this old photograph by removing scratches, noise, and recovering natural tones", "🕰️"),
    COLORIZE("Colorize B&W", "Add natural colors", "Colorize this black and white photograph with realistic, historically natural colors", "🎨"),
    OUTPAINT("Outpaint", "Extend canvas borders", "Expand the canvas borders naturally matching the existing scene and perspective", "🖼️", true),
    GEN_FILL("Generative Fill", "Create new elements", "Add soft atmospheric fog and warm volumetric sunbeams in the background", "🌈"),
    LIGHTING("AI Lighting", "Studio relighting", "Make the lighting look like a professional softbox studio portrait", "💡"),
    STYLE_TRANSFER("Style Art", "Artistic transform", "Transform into a refined cinematic digital oil painting keeping subject identity", "🎭"),
    AUTO_RETOUCH("Auto Retouch", "Balanced portrait polish", "Apply natural portrait retouching, balanced skin tones, and crisp eyes", "💫")
}

enum class BackgroundPreset(val label: String, val prompt: String, val startColor: Long, val endColor: Long) {
    TRANSPARENT("Transparent", "Transparent PNG cutout", 0xFF1F2937, 0xFF374151),
    SNOWY_MOUNTAIN("Snowy Peak", "Replace background with a majestic snowy mountain range at sunrise", 0xFF38BDF8, 0xFF1E3A8A),
    STUDIO_PURPLE("Studio Glow", "Replace background with a sleek dark purple and blue studio backdrop", 0xFF7C3AED, 0xFF1D4ED8),
    SUNSET_BEACH("Sunset Beach", "Replace background with a warm tropical sunset beach with soft bokeh", 0xFFF97316, 0xFF7C2D12),
    CYBER_CITY("Cyber Neon", "Replace background with a rainy futuristic neon city street at night", 0xFFD946EF, 0xFF0F172A),
    SOFT_BLUR("Portrait Blur", "Keep original scene but apply natural DSLR f/1.4 background bokeh blur", 0xFF334155, 0xFF0F172A)
}

data class EditSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val adjustments: ManualAdjustments = ManualAdjustments(),
    val cropRotate: CropRotateState = CropRotateState(),
    val filter: PhotoFilter = PhotoFilter.ORIGINAL,
    val filterIntensity: Float = 1f,
    val textOverlays: List<TextOverlay> = emptyList(),
    val stickerOverlays: List<StickerOverlay> = emptyList(),
    val aiImagePath: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val operationTag: String? = null,
    val appliedAdjustmentsSummary: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class SavedProject(
    val id: String,
    val title: String,
    val originalPath: String,
    val thumbnailPath: String,
    val currentAiPath: String?,
    val lastFilter: String,
    val editCount: Int,
    val updatedAtMillis: Long
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

enum class ExportResolution(val label: String, val maxEdgePx: Int?) {
    ORIGINAL("Original", null),
    UHD_4K("4K (3840px)", 3840),
    FHD_1080("1080p", 1920),
    HD_720("720p", 1280)
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.JPEG,
    val resolution: ExportResolution = ExportResolution.ORIGINAL,
    val quality: Int = 92
)

data class AppUserSettings(
    val backendBaseUrl: String = "https://api.pixelai.example.com/",
    val aiUploadConsentGranted: Boolean = false,
    val offlineDemoMode: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val defaultExportFormat: ExportFormat = ExportFormat.JPEG,
    val defaultExportQuality: Int = 92
)

sealed class PixelRoute(val route: String) {
    data object Splash : PixelRoute("splash")
    data object Onboarding : PixelRoute("onboarding")
    data object Home : PixelRoute("home")
    data object ImageSelection : PixelRoute("image_selection")
    data object PhotoEditor : PixelRoute("photo_editor")
    data object AiPromptEditor : PixelRoute("ai_prompt_editor")
    data object BackgroundRemoval : PixelRoute("background_removal")
    data object ObjectRemoval : PixelRoute("object_removal")
    data object FiltersEffects : PixelRoute("filters_effects")
    data object Comparison : PixelRoute("comparison")
    data object SavedProjects : PixelRoute("saved_projects")
    data object Export : PixelRoute("export")
    data object Settings : PixelRoute("settings")
}
