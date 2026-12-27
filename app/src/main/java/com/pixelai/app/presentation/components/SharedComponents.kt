package com.pixelai.app.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.pixelai.app.presentation.theme.ElectricPurple
import com.pixelai.app.presentation.theme.PixelGradient
import com.pixelai.app.presentation.theme.PixelGradientVibrant
import com.pixelai.app.presentation.theme.StudioBorder
import com.pixelai.app.presentation.theme.StudioCard
import com.pixelai.app.presentation.theme.TextSecondary

@Composable
fun GradientPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false
) {
    val bgBrush = if (enabled) PixelGradient else Brush.linearGradient(listOf(StudioCard, StudioCard))
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .clickable(enabled = enabled && !isLoading) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 2.2.dp
                )
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) Color.White else TextSecondary
            )
        }
    }
}

@Composable
fun AiProcessingOverlay(
    statusText: String,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "aiPulse")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val y = size.height * (0.15f + sweep * 0.7f)
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, Color(0xFFA855F7), Color(0xFF38BDF8), Color.Transparent)
                ),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 5f
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = StudioCard.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(PixelGradientVibrant),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Non-destructive edit pipeline active",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

/**
 * Interactive draggable Before-and-After comparison slider.
 */
@Composable
fun BeforeAfterSlider(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0A0C14))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    splitFraction = (offset.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                }
            }
    ) {
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val dividerX = maxWidth * splitFraction

        // Full AFTER image base
        Image(
            bitmap = afterBitmap.asImageBitmap(),
            contentDescription = "Edited photo",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // Clipped BEFORE image on the left side
        Image(
            bitmap = beforeBitmap.asImageBitmap(),
            contentDescription = "Original photo",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(left = 0f, top = 0f, right = size.width * splitFraction, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                }
        )

        // Vertical handle line
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(2.5.dp)
                .padding(0.dp)
                .align(Alignment.CenterStart)
                .drawWithContent {
                    drawRect(
                        brush = PixelGradientVibrant,
                        topLeft = Offset(widthPx * splitFraction - 2f, 0f),
                        size = Size(5f, size.height)
                    )
                }
        )

        // Draggable knob
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = (dividerX - 20.dp).coerceAtLeast(0.dp)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PixelGradient)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = "Drag to compare",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Labels
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Text(
                "BEFORE",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = ElectricPurple.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            Text(
                "AFTER",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Interactive brush mask canvas for Object Selection & Removal.
 * Captures normalized coordinates (0f..1f) independent of screen size.
 */
@Composable
fun MaskDrawingCanvas(
    bitmap: Bitmap,
    maskPoints: List<Pair<Float, Float>>,
    brushRadiusNorm: Float,
    isEraser: Boolean,
    onAddStrokePoint: (Float, Float) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0A0C14))
            .pointerInput(isEraser, brushRadiusNorm) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                    if (isEraser) onEraseNear(nx, ny) else onAddStrokePoint(nx, ny)
                }
            }
            .pointerInput(isEraser, brushRadiusNorm) {
                detectTapGestures { pos ->
                    val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val ny = (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                    if (isEraser) onEraseNear(nx, ny) else onAddStrokePoint(nx, ny)
                }
            }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Object mask canvas",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radiusPx = brushRadiusNorm * size.minDimension
            maskPoints.forEach { (nx, ny) ->
                drawCircle(
                    color = Color(0x88A855F7),
                    radius = radiusPx,
                    center = Offset(nx * size.width, ny * size.height)
                )
            }
        }
    }
}

@Composable
fun CheckerboardBackground(
    modifier: Modifier = Modifier,
    cellSize: Dp = 14.dp
) {
    Canvas(modifier = modifier) {
        val px = cellSize.toPx()
        val cols = (size.width / px).toInt() + 1
        val rows = (size.height / px).toInt() + 1
        val light = Color(0xFF23283A)
        val dark = Color(0xFF141824)
        for (r in 0..rows) {
            for (c in 0..cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * px, r * px),
                    size = Size(px, px)
                )
            }
        }
    }
}

@Composable
fun AiUploadConsentDialog(
    onGrantConsent: () -> Unit,
    onContinueOffline: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioCard,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = ElectricPurple
            )
        },
        title = { Text("Cloud AI Upload Consent") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "To perform cloud generative edits (via your configured secure backend proxy), PixelAI uploads a resized copy of this photo over HTTPS.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    "• Your original photo always stays untouched on device.\n• Zero production API keys are stored in the app.\n• You can revoke consent or stay in Offline Mode anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onGrantConsent,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricPurple)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Agree & Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueOffline) {
                Text("Use Offline Preview")
            }
        }
    )
}
