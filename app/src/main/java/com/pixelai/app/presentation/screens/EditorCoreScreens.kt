package com.pixelai.app.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixelai.app.domain.model.AiToolType
import com.pixelai.app.domain.model.AspectRatioPreset
import com.pixelai.app.domain.model.BackgroundPreset
import com.pixelai.app.domain.model.ManualAdjustments
import com.pixelai.app.presentation.components.AiProcessingOverlay
import com.pixelai.app.presentation.components.CheckerboardBackground
import com.pixelai.app.presentation.components.GradientPrimaryButton
import com.pixelai.app.presentation.components.MaskDrawingCanvas
import com.pixelai.app.presentation.state.PixelAiUiState
import com.pixelai.app.presentation.theme.CyberBlue
import com.pixelai.app.presentation.theme.ElectricPurple
import com.pixelai.app.presentation.theme.OledBlack
import com.pixelai.app.presentation.theme.PixelGradient
import com.pixelai.app.presentation.theme.StudioBorder
import com.pixelai.app.presentation.theme.StudioCard
import com.pixelai.app.presentation.theme.StudioSurface
import com.pixelai.app.presentation.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
    state: PixelAiUiState,
    onAdjust: (ManualAdjustments, Boolean) -> Unit,
    onRotate: () -> Unit,
    onFlip: () -> Unit,
    onAspectRatio: (AspectRatioPreset) -> Unit,
    onAddText: (String) -> Unit,
    onAddSticker: (String) -> Unit,
    onClearOverlays: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenCompare: () -> Unit,
    onOpenExport: () -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    var textDraft by remember { mutableStateOf("") }
    var activeAdjIndex by remember { mutableIntStateOf(0) }

    val adjControls = listOf(
        "Brightness" to (-1f..1f),
        "Contrast" to (0.5f..2f),
        "Saturation" to (0f..2f),
        "Exposure" to (-1f..1f),
        "Sharpness" to (0f..1f),
        "Temperature" to (-1f..1f),
        "Blur" to (0f..1f),
        "Vignette" to (0f..1f)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = OledBlack,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBlack),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text(state.projectTitle, maxLines = 1) },
                    actions = {
                        IconButton(onClick = onUndo, enabled = state.canUndo) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                        }
                        IconButton(onClick = onRedo, enabled = state.canRedo) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                        }
                        IconButton(onClick = onOpenCompare) {
                            Icon(Icons.Rounded.Compare, contentDescription = "Before/After")
                        }
                        IconButton(onClick = onOpenExport) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export", tint = ElectricPurple)
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Edge-to-edge live preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0A0C14)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = state.previewBitmap ?: state.originalBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Edited image preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("No image selected", color = TextSecondary)
                    }
                }

                // Bottom Tool Drawer
                Surface(
                    color = StudioSurface,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 10.dp)
                    ) {
                        TabRow(
                            selectedTabIndex = activeTab,
                            containerColor = StudioSurface,
                            contentColor = Color.White
                        ) {
                            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Adjust") })
                            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Crop") })
                            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Text/Art") })
                            Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("More") })
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (activeTab) {
                                0 -> {
                                    // Adjustment selector pills
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        adjControls.forEachIndexed { idx, (name, _) ->
                                            FilterChip(
                                                selected = activeAdjIndex == idx,
                                                onClick = { activeAdjIndex = idx },
                                                label = { Text(name) }
                                            )
                                        }
                                    }

                                    val (label, range) = adjControls[activeAdjIndex]
                                    val adj = state.adjustments
                                    val currentVal = when (activeAdjIndex) {
                                        0 -> adj.brightness
                                        1 -> adj.contrast
                                        2 -> adj.saturation
                                        3 -> adj.exposure
                                        4 -> adj.sharpness
                                        5 -> adj.temperature
                                        6 -> adj.blur
                                        else -> adj.vignette
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            String.format("%.2f", currentVal),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricPurple
                                        )
                                    }
                                    Slider(
                                        value = currentVal,
                                        onValueChange = { v ->
                                            val updated = when (activeAdjIndex) {
                                                0 -> adj.copy(brightness = v)
                                                1 -> adj.copy(contrast = v)
                                                2 -> adj.copy(saturation = v)
                                                3 -> adj.copy(exposure = v)
                                                4 -> adj.copy(sharpness = v)
                                                5 -> adj.copy(temperature = v)
                                                6 -> adj.copy(blur = v)
                                                else -> adj.copy(vignette = v)
                                            }
                                            onAdjust(updated, false)
                                        },
                                        onValueChangeFinished = {
                                            onAdjust(state.adjustments, true)
                                        },
                                        valueRange = range,
                                        colors = SliderDefaults.colors(
                                            thumbColor = ElectricPurple,
                                            activeTrackColor = ElectricPurple
                                        )
                                    )
                                }

                                1 -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = StudioCard,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onRotate() }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.RotateRight, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Rotate 90°")
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = StudioCard,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { onFlip() }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Flip, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Flip H")
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AspectRatioPreset.entries.forEach { preset ->
                                            FilterChip(
                                                selected = state.cropRotate.aspectRatio == preset,
                                                onClick = { onAspectRatio(preset) },
                                                label = { Text(preset.label) }
                                            )
                                        }
                                    }
                                }

                                2 -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = textDraft,
                                            onValueChange = { textDraft = it },
                                            placeholder = { Text("Add caption text…") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        TextButton(onClick = {
                                            onAddText(textDraft)
                                            textDraft = ""
                                        }) { Text("Add") }
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("✨", "🔥", "💜", "🌟", "🎬", "😎", "🦋", "⚡").forEach { emoji ->
                                            Surface(
                                                shape = CircleShape,
                                                color = StudioCard,
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clickable { onAddSticker(emoji) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(emoji, fontSize = 20.sp)
                                                }
                                            }
                                        }
                                        TextButton(onClick = onClearOverlays) { Text("Clear") }
                                    }
                                }

                                3 -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GradientPrimaryButton(
                                            text = "AI Assistant",
                                            icon = Icons.Rounded.AutoAwesome,
                                            onClick = onOpenAiChat,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = StudioCard,
                                            border = BorderStroke(1.dp, StudioBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .clickable { onOpenFilters() }
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Tune, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Filters")
                                            }
                                        }
                                    }
                                    TextButton(
                                        onClick = onReset,
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Reset all edits")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.isProcessingAi) {
            AiProcessingOverlay(statusText = state.processingLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPromptEditorScreen(
    state: PixelAiUiState,
    onSubmitPrompt: (String) -> Unit,
    onQuickTool: (AiToolType) -> Unit,
    onOpenCompare: () -> Unit,
    onBack: () -> Unit
) {
    var promptText by remember { mutableStateOf("") }
    val suggestions = listOf(
        "Make this image look cinematic.",
        "Make the lighting look professional.",
        "Improve the image quality.",
        "Replace background with a snowy mountain.",
        "Convert to dramatic noir black and white.",
        "Apply purple cyberpunk neon tones."
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = OledBlack,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBlack),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricPurple)
                            Text("AI Assistant")
                        }
                    },
                    actions = {
                        IconButton(onClick = onOpenCompare) {
                            Icon(Icons.Rounded.Compare, contentDescription = "Compare")
                        }
                    }
                )
            },
            bottomBar = {
                Surface(color = StudioSurface, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            suggestions.forEach { chip ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StudioCard,
                                    border = BorderStroke(1.dp, StudioBorder),
                                    modifier = Modifier.clickable { onSubmitPrompt(chip) }
                                ) {
                                    Text(
                                        chip,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = promptText,
                                onValueChange = { promptText = it },
                                placeholder = { Text("Describe your edit…") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(PixelGradient)
                                    .clickable(enabled = promptText.isNotBlank() && !state.isProcessingAi) {
                                        onSubmitPrompt(promptText)
                                        promptText = ""
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt", tint = Color.White)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // Compact Live Preview Strip
                val bmp = state.previewBitmap ?: state.originalBitmap
                if (bmp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF0A0C14))
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Live preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Quick AI Tool Bar
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AiToolType.entries) { tool ->
                        FilterChip(
                            selected = state.selectedAiTool == tool,
                            onClick = { onQuickTool(tool) },
                            label = { Text("${tool.emoji} ${tool.title}") }
                        )
                    }
                }

                // Conversational History Thread
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.chatMessages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (msg.isUser) ElectricPurple else StudioCard,
                                border = if (msg.isUser) null else BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier.padding(
                                    start = if (msg.isUser) 44.dp else 0.dp,
                                    end = if (msg.isUser) 0.dp else 44.dp
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (msg.operationTag != null) {
                                        Text(
                                            msg.operationTag,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = CyberBlue
                                        )
                                    }
                                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.isProcessingAi) {
            AiProcessingOverlay(statusText = state.processingLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackgroundRemovalScreen(
    state: PixelAiUiState,
    onApplyPreset: (BackgroundPreset) -> Unit,
    onOpenCompare: () -> Unit,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = OledBlack,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBlack),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text("Background Studio") },
                    actions = {
                        IconButton(onClick = onOpenCompare) {
                            Icon(Icons.Rounded.Compare, contentDescription = "Compare")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    CheckerboardBackground(modifier = Modifier.fillMaxSize())
                    val bmp = state.previewBitmap ?: state.originalBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Cutout preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Text("Remove or Replace Backdrop", style = MaterialTheme.typography.titleMedium)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BackgroundPreset.entries) { preset ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { onApplyPreset(preset) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 96.dp, height = 74.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.startColor), Color(preset.endColor))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (preset == BackgroundPreset.TRANSPARENT) {
                                    Text("PNG", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                            Text(preset.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                    }
                }
            }
        }

        if (state.isProcessingAi) {
            AiProcessingOverlay(statusText = state.processingLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObjectRemovalScreen(
    state: PixelAiUiState,
    onAddPoint: (Float, Float) -> Unit,
    onEraseNear: (Float, Float) -> Unit,
    onBrushSizeChange: (Float) -> Unit,
    onToggleEraser: (Boolean) -> Unit,
    onClearMask: () -> Unit,
    onApplyRemoval: () -> Unit,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = OledBlack,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = OledBlack),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text("Object Removal") },
                    actions = {
                        IconButton(onClick = onClearMask) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear mask")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Brush over unwanted objects to highlight them in glowing purple.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                val bmp = state.previewBitmap ?: state.originalBitmap
                if (bmp != null) {
                    MaskDrawingCanvas(
                        bitmap = bmp,
                        maskPoints = state.maskPoints,
                        brushRadiusNorm = state.brushRadiusNorm,
                        isEraser = state.isEraserMode,
                        onAddStrokePoint = onAddPoint,
                        onEraseNear = onEraseNear,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !state.isEraserMode,
                        onClick = { onToggleEraser(false) },
                        label = { Text("Brush") },
                        leadingIcon = { Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = state.isEraserMode,
                        onClick = { onToggleEraser(true) },
                        label = { Text("Eraser") }
                    )
                    Spacer(Modifier.weight(1f))
                    Text("${(state.brushRadiusNorm * 1000).toInt()} px", style = MaterialTheme.typography.labelMedium, color = ElectricPurple)
                }

                Slider(
                    value = state.brushRadiusNorm,
                    onValueChange = onBrushSizeChange,
                    valueRange = 0.02f..0.11f,
                    colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                )

                GradientPrimaryButton(
                    text = "Remove Selected Object",
                    icon = Icons.Rounded.AutoAwesome,
                    enabled = state.maskPoints.isNotEmpty(),
                    onClick = onApplyRemoval,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.isProcessingAi) {
            AiProcessingOverlay(statusText = state.processingLabel)
        }
    }
}
