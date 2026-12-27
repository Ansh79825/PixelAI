package com.pixelai.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * DTOs for the secure PixelAI backend proxy.
 * All paid AI keys (Gemini + image editing models) reside exclusively on the server.
 */
data class PlanEditRequest(
    val prompt: String,
    val imageBase64: String,
    val mimeType: String = "image/jpeg",
    val conversationHistory: List<String> = emptyList()
)

data class PlanEditResponse(
    val assistantReply: String,
    val operation: String,
    val refinedPrompt: String,
    val suggestedFilter: String? = null,
    val brightnessDelta: Float = 0f,
    val contrastDelta: Float = 0f,
    val saturationDelta: Float = 0f,
    val temperatureDelta: Float = 0f
)

data class EditImageRequest(
    val prompt: String,
    val operation: String,
    val imageBase64: String,
    val maskBase64: String? = null,
    val mimeType: String = "image/jpeg",
    val preserveSubject: Boolean = true
)

data class EditImageResponse(
    val editedImageBase64: String,
    val mimeType: String = "image/png",
    val assistantNote: String = "Edit applied successfully.",
    val modelUsed: String = "gemini-nano-banana-2.1"
)

data class HealthResponse(
    val status: String,
    val planningModel: String,
    val editingModel: String
)

interface PixelAiApiService {
    @GET("api/v1/health")
    suspend fun healthCheck(): HealthResponse

    @POST("api/v1/plan-edit")
    suspend fun planEdit(@Body request: PlanEditRequest): PlanEditResponse

    @POST("api/v1/edit-image")
    suspend fun editImage(@Body request: EditImageRequest): EditImageResponse
}
