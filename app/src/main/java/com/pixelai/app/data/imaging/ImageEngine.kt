package com.pixelai.app.data.imaging

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.pixelai.app.domain.model.CropRotateState
import com.pixelai.app.domain.model.ExportConfig
import com.pixelai.app.domain.model.ExportFormat
import com.pixelai.app.domain.model.ManualAdjustments
import com.pixelai.app.domain.model.PhotoFilter
import com.pixelai.app.domain.model.StickerOverlay
import com.pixelai.app.domain.model.TextOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * High-performance, non-destructive on-device image engine.
 * Zero deprecated RenderScript calls; uses modern MediaStore IS_PENDING export.
 */
object ImageEngine {

    private const val PREVIEW_MAX_EDGE = 1280
    private const val AI_MAX_EDGE = 1024

    suspend fun decodeUriSafely(
        context: Context,
        uri: Uri,
        maxEdge: Int = PREVIEW_MAX_EDGE
    ): Bitmap = withContext(Dispatchers.IO) {
        // Copy content URI into a local temp file with a SINGLE stream read.
        // Prevents SecurityException / null stream on cloud or Photo Picker URIs
        // when decoding bounds, pixels, and EXIF metadata.
        val tempFile = File.createTempFile("pixelai_import_", ".img", context.cacheDir)
        try {
            val copiedBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read the selected image from storage.")

            if (copiedBytes <= 0L || tempFile.length() == 0L) {
                throw IllegalStateException("Selected image appears empty. Try another photo.")
            }

            decodeLocalFileSafely(tempFile, maxEdge)
        } finally {
            tempFile.delete()
        }
    }

    suspend fun decodeFileSafely(file: File, maxEdge: Int = PREVIEW_MAX_EDGE): Bitmap =
        withContext(Dispatchers.IO) {
            decodeLocalFileSafely(file, maxEdge)
        }

    private fun decodeLocalFileSafely(file: File, maxEdge: Int): Bitmap {
        // Prefer modern ImageDecoder on API 28+ (supports JPEG, PNG, WebP, HEIC, HEIF, AVIF + auto EXIF rotation)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val longest = max(info.size.width, info.size.height)
                    if (longest > maxEdge) {
                        val scale = maxEdge.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decoded != null) return decoded
        }

        // Fallback to BitmapFactory + guarded ExifInterface
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        } else 1

        val raw = runCatching {
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            )
        }.getOrNull() ?: throw IllegalStateException("Unsupported or corrupted image format.")

        val rotation = runCatching { exifRotationDegrees(ExifInterface(file.absolutePath)) }
            .getOrDefault(0f)
        return downscale(rotateBitmap(raw, rotation), maxEdge)
    }

    suspend fun saveBitmapToInternal(context: Context, bitmap: Bitmap, folder: String = "projects"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val file = File(dir, "px_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            file.absolutePath
        }

    suspend fun toBase64(bitmap: Bitmap, mime: String = "image/jpeg"): String =
        withContext(Dispatchers.IO) {
            val scaled = downscale(bitmap, AI_MAX_EDGE)
            val stream = ByteArrayOutputStream()
            val format = if (mime.contains("png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            scaled.compress(format, 86, stream)
            Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        }

    fun fromBase64(base64: String): Bitmap {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Invalid image returned from AI server.")
    }

    suspend fun renderEditedBitmap(
        source: Bitmap,
        adjustments: ManualAdjustments,
        cropRotate: CropRotateState,
        filter: PhotoFilter,
        filterIntensity: Float,
        textOverlays: List<TextOverlay>,
        stickerOverlays: List<StickerOverlay>
    ): Bitmap = withContext(Dispatchers.Default) {
        // 1. Crop & Rotate
        var working = applyCropRotate(source, cropRotate)

        // 2. Apply Filter + Manual ColorMatrix
        val matrix = buildCombinedColorMatrix(adjustments, filter, filterIntensity.coerceIn(0f, 1f))
        val colorOut = Bitmap.createBitmap(working.width, working.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(colorOut)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(working, 0f, 0f, paint)
        working = colorOut

        // 3. Fast multi-pass Blur (no deprecated RenderScript)
        if (adjustments.blur > 0.03f) {
            working = applyFastBlur(working, adjustments.blur)
        }

        // 4. Lightweight edge Sharpness accent
        if (adjustments.sharpness > 0.04f) {
            working = applyFastSharpen(working, adjustments.sharpness)
        }

        // 5. Vignette radial falloff
        if (adjustments.vignette > 0.02f) {
            val vCanvas = Canvas(working)
            val radius = max(working.width, working.height) * 0.72f
            val alpha = (adjustments.vignette * 195).roundToInt().coerceIn(0, 220)
            val shader = RadialGradient(
                working.width / 2f,
                working.height / 2f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            vCanvas.drawRect(0f, 0f, working.width.toFloat(), working.height.toFloat(), Paint().apply {
                this.shader = shader
            })
        }

        // 6. Text & Sticker Overlays
        if (textOverlays.isNotEmpty() || stickerOverlays.isNotEmpty()) {
            val overlayCanvas = Canvas(working)
            val minSide = min(working.width, working.height).toFloat()

            textOverlays.forEach { overlay ->
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = overlay.colorHex.toInt()
                    textSize = (overlay.sizeSp / 320f) * minSide
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    setShadowLayer(textSize * 0.14f, 0f, textSize * 0.06f, Color.argb(180, 0, 0, 0))
                }
                val x = overlay.normalizedX * working.width
                val y = overlay.normalizedY * working.height
                overlayCanvas.drawText(overlay.text, x, y, textPaint)
            }

            stickerOverlays.forEach { sticker ->
                val sPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = (0.13f * minSide * sticker.scale)
                    textAlign = Paint.Align.CENTER
                }
                val x = sticker.normalizedX * working.width
                val y = sticker.normalizedY * working.height
                overlayCanvas.drawText(sticker.emoji, x, y, sPaint)
            }
        }

        working
    }

    suspend fun exportToGallery(
        context: Context,
        bitmap: Bitmap,
        config: ExportConfig
    ): Uri = withContext(Dispatchers.IO) {
        val finalBitmap = if (config.resolution.maxEdgePx != null) {
            downscale(bitmap, config.resolution.maxEdgePx)
        } else bitmap

        val fileName = "PixelAI_${System.currentTimeMillis()}.${config.format.extension}"
        val compressFormat = compressFormatFor(config.format)

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, config.format.mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PixelAI")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Failed to create MediaStore entry.")

        runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                finalBitmap.compress(compressFormat, config.quality.coerceIn(50, 100), out)
            } ?: throw IllegalStateException("Failed to write output stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        }.onFailure {
            resolver.delete(uri, null, null)
            throw it
        }

        uri
    }

    suspend fun createShareUri(context: Context, bitmap: Bitmap, format: ExportFormat = ExportFormat.JPEG): Uri =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "PixelAI_share.${format.extension}")
            FileOutputStream(file).use { out ->
                bitmap.compress(compressFormatFor(format), 92, out)
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }

    fun estimateExportSizeKb(bitmap: Bitmap, config: ExportConfig): Int {
        val scaledEdge = config.resolution.maxEdgePx ?: max(bitmap.width, bitmap.height)
        val ratio = (scaledEdge.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1)).coerceAtMost(1f)
        val pixels = (bitmap.width * ratio) * (bitmap.height * ratio)
        val bytesPerPixel = when (config.format) {
            ExportFormat.PNG -> 1.15f
            ExportFormat.WEBP -> 0.14f + (config.quality / 100f) * 0.25f
            ExportFormat.JPEG -> 0.18f + (config.quality / 100f) * 0.38f
        }
        return ((pixels * bytesPerPixel) / 1024f).roundToInt().coerceAtLeast(12)
    }

    /**
     * Generates a rich sample studio photograph so users can test PixelAI immediately on emulators.
     */
    fun generateSampleStudioBitmap(styleIndex: Int = 0): Bitmap {
        val w = 960
        val h = 1200
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val (c1, c2, accent) = when (styleIndex % 3) {
            0 -> Triple(Color.parseColor("#131B3A"), Color.parseColor("#4C1D95"), Color.parseColor("#38BDF8"))
            1 -> Triple(Color.parseColor("#2A1A14"), Color.parseColor("#9A3412"), Color.parseColor("#FBBF24"))
            else -> Triple(Color.parseColor("#0B2620"), Color.parseColor("#1E3A8A"), Color.parseColor("#A78BFA"))
        }

        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        })

        // Ambient glow orb (sky/lighting)
        c.drawCircle(w * 0.72f, h * 0.24f, 290f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.72f, h * 0.24f, 290f,
                intArrayOf(Color.argb(210, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
        })

        // Stylized mountain silhouette
        val path = android.graphics.Path().apply {
            moveTo(0f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.48f)
            lineTo(w * 0.48f, h * 0.66f)
            lineTo(w * 0.73f, h * 0.40f)
            lineTo(w.toFloat(), h * 0.68f)
            lineTo(w.toFloat(), h.toFloat())
            lineTo(0f, h.toFloat())
            close()
        }
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 10, 14, 28) })

        // Reflective foreground horizon
        c.drawRect(0f, h * 0.72f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = LinearGradient(0f, h * 0.72f, 0f, h.toFloat(), Color.argb(120, 15, 23, 42), Color.rgb(6, 8, 16), Shader.TileMode.CLAMP)
        })

        // Subject silhouette / portrait centerpiece
        c.drawCircle(w * 0.44f, h * 0.56f, 82f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 241, 245, 249) })
        c.drawRoundRect(
            RectF(w * 0.30f, h * 0.64f, w * 0.58f, h * 0.88f),
            90f, 90f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(w * 0.30f, h * 0.64f, w * 0.58f, h * 0.88f, Color.parseColor("#E2E8F0"), Color.parseColor("#94A3B8"), Shader.TileMode.CLAMP)
            }
        )

        // Subtle stars / bokeh dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(150, 255, 255, 255) }
        listOf(0.15f to 0.16f, 0.28f to 0.26f, 0.56f to 0.14f, 0.85f to 0.38f, 0.12f to 0.42f).forEach { (fx, fy) ->
            c.drawCircle(w * fx, h * fy, 4.5f, dotPaint)
        }

        // Studio badge
        c.drawText(
            "PIXELAI SAMPLE STUDIO",
            w * 0.5f,
            h * 0.94f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                textSize = 24f
                letterSpacing = 0.2f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
        )

        return bmp
    }

    private fun applyCropRotate(source: Bitmap, state: CropRotateState): Bitmap {
        var working = source
        val targetRatio = state.aspectRatio.ratio
        if (targetRatio != null) {
            val currentRatio = working.width.toFloat() / working.height.toFloat()
            val (cropW, cropH) = if (currentRatio > targetRatio) {
                (working.height * targetRatio).roundToInt() to working.height
            } else {
                working.width to (working.width / targetRatio).roundToInt()
            }
            val startX = ((working.width - cropW) / 2).coerceAtLeast(0)
            val startY = ((working.height - cropH) / 2).coerceAtLeast(0)
            working = Bitmap.createBitmap(
                working, startX, startY,
                cropW.coerceAtMost(working.width - startX),
                cropH.coerceAtMost(working.height - startY)
            )
        }

        if (state.rotationDegrees % 360 != 0 || state.flipHorizontal) {
            val matrix = Matrix().apply {
                if (state.flipHorizontal) postScale(-1f, 1f)
                if (state.rotationDegrees % 360 != 0) postRotate(state.rotationDegrees.toFloat())
            }
            working = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
        }
        return working
    }

    private fun buildCombinedColorMatrix(
        adj: ManualAdjustments,
        filter: PhotoFilter,
        intensity: Float
    ): ColorMatrix {
        val result = ColorMatrix()

        // Exposure multiplier
        val expScale = 2f.pow(adj.exposure * 0.85f)
        // Contrast + Brightness
        val contrast = adj.contrast.coerceIn(0.4f, 2.2f)
        val brightness = adj.brightness * 95f
        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness

        result.postConcat(ColorMatrix(floatArrayOf(
            contrast * expScale, 0f, 0f, 0f, translate,
            0f, contrast * expScale, 0f, 0f, translate,
            0f, 0f, contrast * expScale, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )))

        // Saturation
        result.postConcat(ColorMatrix().apply { setSaturation(adj.saturation.coerceIn(0f, 2.5f)) })

        // Temperature (warm/cool channel shift)
        val temp = adj.temperature * 34f
        if (temp != 0f) {
            result.postConcat(ColorMatrix(floatArrayOf(
                1f, 0f, 0f, 0f, temp,
                0f, 1f, 0f, 0f, temp * 0.25f,
                0f, 0f, 1f, 0f, -temp,
                0f, 0f, 0f, 1f, 0f
            )))
        }

        // Filter preset blended by intensity
        if (filter != PhotoFilter.ORIGINAL && intensity > 0f) {
            val preset = filterMatrix(filter).array
            val identity = ColorMatrix().array
            val blended = FloatArray(20) { i ->
                identity[i] + (preset[i] - identity[i]) * intensity
            }
            result.postConcat(ColorMatrix(blended))
        }

        return result
    }

    private fun filterMatrix(filter: PhotoFilter): ColorMatrix = when (filter) {
        PhotoFilter.ORIGINAL -> ColorMatrix()
        PhotoFilter.CINEMATIC -> ColorMatrix(floatArrayOf(
            1.12f, 0f, 0f, 0f, -10f,
            0f, 1.04f, 0f, 0f, -4f,
            0f, 0f, 1.16f, 0f, 8f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.MOODY -> ColorMatrix(floatArrayOf(
            0.86f, 0.08f, 0f, 0f, -18f,
            0.05f, 0.85f, 0.06f, 0f, -14f,
            0f, 0.08f, 0.96f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.GOLDEN_HOUR -> ColorMatrix(floatArrayOf(
            1.18f, 0.05f, 0f, 0f, 14f,
            0f, 1.06f, 0f, 0f, 6f,
            0f, 0f, 0.82f, 0f, -14f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.NOIR -> ColorMatrix().apply { setSaturation(0f) }.apply {
            postConcat(ColorMatrix(floatArrayOf(
                1.28f, 0f, 0f, 0f, -24f,
                0f, 1.28f, 0f, 0f, -24f,
                0f, 0f, 1.28f, 0f, -24f,
                0f, 0f, 0f, 1f, 0f
            )))
        }
        PhotoFilter.CYBERPUNK -> ColorMatrix(floatArrayOf(
            1.22f, 0f, 0.14f, 0f, 6f,
            0f, 0.84f, 0.16f, 0f, -6f,
            0.18f, 0f, 1.32f, 0f, 20f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.VINTAGE -> ColorMatrix(floatArrayOf(
            0.96f, 0.20f, 0.06f, 0f, 10f,
            0.08f, 0.92f, 0.08f, 0f, 4f,
            0.04f, 0.12f, 0.72f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.ARCTIC -> ColorMatrix(floatArrayOf(
            0.90f, 0f, 0.08f, 0f, -4f,
            0f, 1.02f, 0.06f, 0f, 4f,
            0.04f, 0.08f, 1.22f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.PORTRAIT -> ColorMatrix(floatArrayOf(
            1.08f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.02f, 0.02f, 0f, 6f,
            0f, 0.02f, 1.00f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        ))
        PhotoFilter.EMERALD -> ColorMatrix(floatArrayOf(
            0.92f, 0f, 0f, 0f, -6f,
            0f, 1.18f, 0.05f, 0f, 8f,
            0f, 0.08f, 1.08f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f
        ))
    }

    private fun applyFastBlur(source: Bitmap, amount: Float): Bitmap {
        val factor = (1f + amount * 14f).roundToInt().coerceIn(2, 16)
        val sw = (source.width / factor).coerceAtLeast(16)
        val sh = (source.height / factor).coerceAtLeast(16)
        val tiny = Bitmap.createScaledBitmap(source, sw, sh, true)
        return Bitmap.createScaledBitmap(tiny, source.width, source.height, true)
    }

    private fun applyFastSharpen(source: Bitmap, amount: Float): Bitmap {
        val blurred = applyFastBlur(source, 0.14f)
        val w = source.width
        val h = source.height
        val srcPx = IntArray(w * h)
        val blurPx = IntArray(w * h)
        source.getPixels(srcPx, 0, w, 0, 0, w, h)
        blurred.getPixels(blurPx, 0, w, 0, 0, w, h)
        val strength = amount * 0.85f
        for (i in srcPx.indices) {
            val sp = srcPx[i]
            val bp = blurPx[i]
            val r = (Color.red(sp) + ((Color.red(sp) - Color.red(bp)) * strength)).roundToInt().coerceIn(0, 255)
            val g = (Color.green(sp) + ((Color.green(sp) - Color.green(bp)) * strength)).roundToInt().coerceIn(0, 255)
            val b = (Color.blue(sp) + ((Color.blue(sp) - Color.blue(bp)) * strength)).roundToInt().coerceIn(0, 255)
            srcPx[i] = Color.argb(Color.alpha(sp), r, g, b)
        }
        return Bitmap.createBitmap(srcPx, w, h, Bitmap.Config.ARGB_8888)
    }

    fun applyLocalCutoutPreview(source: Bitmap, presetColors: Pair<Long, Long>, isTransparent: Boolean): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw replacement backdrop first
        if (!isTransparent) {
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), Paint().apply {
                shader = LinearGradient(
                    0f, 0f, out.width.toFloat(), out.height.toFloat(),
                    presetColors.first.toInt(), presetColors.second.toInt(),
                    Shader.TileMode.CLAMP
                )
            })
        }

        // Feathered elliptical subject isolation preview for offline demo mode
        val mask = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val mCanvas = Canvas(mask)
        val cx = source.width / 2f
        val cy = source.height * 0.56f
        val rx = source.width * 0.40f
        val ry = source.height * 0.44f
        val mPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, max(rx, ry),
                intArrayOf(Color.WHITE, Color.WHITE, Color.TRANSPARENT),
                floatArrayOf(0f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        mCanvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), mPaint)

        val subject = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val sCanvas = Canvas(subject)
        sCanvas.drawBitmap(source, 0f, 0f, null)
        sCanvas.drawBitmap(mask, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.drawBitmap(subject, 0f, 0f, null)
        return out
    }

    fun applyLocalInpaintPreview(source: Bitmap, maskPoints: List<Pair<Float, Float>>, radiusNorm: Float): Bitmap {
        if (maskPoints.isEmpty()) return source
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val blurred = applyFastBlur(source, 0.85f)
        val canvas = Canvas(out)
        val maskBmp = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val mCanvas = Canvas(maskBmp)
        val brushPx = radiusNorm * min(source.width, source.height)
        val brush = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        maskPoints.forEach { (nx, ny) ->
            mCanvas.drawCircle(nx * source.width, ny * source.height, brushPx, brush)
        }
        val patch = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val pCanvas = Canvas(patch)
        pCanvas.drawBitmap(blurred, Rect(0, 0, blurred.width, blurred.height), Rect(0, 0, out.width, out.height), null)
        pCanvas.drawBitmap(maskBmp, 0f, 0f, Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        canvas.drawBitmap(patch, 0f, 0f, null)
        return out
    }

    private fun compressFormatFor(format: ExportFormat): Bitmap.CompressFormat = when (format) {
        ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    private fun exifRotationDegrees(exif: ExifInterface): Float = when (
        exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    ) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) bitmap.recycle()
        return rotated
    }

    private fun downscale(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val scale = maxEdge.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).roundToInt().coerceAtLeast(1),
            (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun computeInSampleSize(width: Int, height: Int, targetMax: Int): Int {
        var sample = 1
        val longest = max(width, height)
        while ((longest / sample) > targetMax * 2) sample *= 2
        return sample
    }
}
