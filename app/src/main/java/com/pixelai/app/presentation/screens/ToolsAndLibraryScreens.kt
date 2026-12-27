package com.pixelai.app.presentation.screens

import android.content.Intent
import android.text.format.DateUtils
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pixelai.app.data.imaging.ImageEngine
import com.pixelai.app.domain.model.AppUserSettings
import com.pixelai.app.domain.model.ExportConfig
import com.pixelai.app.domain.model.ExportFormat
import com.pixelai.app.domain.model.ExportResolution
import com.pixelai.app.domain.model.ManualAdjustments
import com.pixelai.app.domain.model.PhotoFilter
import com.pixelai.app.domain.model.SavedProject
import com.pixelai.app.presentation.components.BeforeAfterSlider
import com.pixelai.app.presentation.components.GradientPrimaryButton
import com.pixelai.app.presentation.state.PixelAiUiState
import com.pixelai.app.presentation.theme.ElectricPurple
import com.pixelai.app.presentation.theme.OledBlack
import com.pixelai.app.presentation.theme.StudioBorder
import com.pixelai.app.presentation.theme.StudioCard
import com.pixelai.app.presentation.theme.StudioSurface
import com.pixelai.app.presentation.theme.SuccessMint
import com.pixelai.app.presentation.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersEffectsScreen(
    state: PixelAiUiState,
    onSelectFilter: (PhotoFilter) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onAdjust: (ManualAdjustments) -> Unit,
    onBack: () -> Unit
) {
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
                title = { Text("Filters & Effects") }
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0A0C14)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = state.previewBitmap ?: state.originalBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Filtered preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(PhotoFilter.entries) { filter ->
                    val selected = state.selectedFilter == filter
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioCard,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) ElectricPurple else StudioBorder
                        ),
                        modifier = Modifier.clickable { onSelectFilter(filter) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(filter.previewAccent)
                            )
                            Text(filter.displayName, style = MaterialTheme.typography.labelLarge)
                            Text(filter.badge, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                }
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Filter Intensity", style = MaterialTheme.typography.labelLarge)
                    Text("${(state.filterIntensity * 100).toInt()}%", color = ElectricPurple)
                }
                Slider(
                    value = state.filterIntensity,
                    onValueChange = onIntensityChange,
                    colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                )
            }

            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Blur & Vignette", style = MaterialTheme.typography.labelLarge)
                    Text("${(state.adjustments.vignette * 100).toInt()}%", color = ElectricPurple)
                }
                Slider(
                    value = state.adjustments.vignette,
                    onValueChange = { v -> onAdjust(state.adjustments.copy(vignette = v)) },
                    colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonScreen(
    state: PixelAiUiState,
    onExport: () -> Unit,
    onBack: () -> Unit
) {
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
                title = { Text("Before & After") }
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
            val orig = state.originalBitmap
            val edited = state.previewBitmap ?: orig
            if (orig != null && edited != null) {
                BeforeAfterSlider(
                    beforeBitmap = orig,
                    afterBitmap = edited,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Load a photo first to compare edits.", color = TextSecondary)
                }
            }

            Text(
                "Drag the purple handle horizontally to compare your original and edited photo.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            GradientPrimaryButton(
                text = "Export Final Photo",
                icon = Icons.Rounded.Download,
                onClick = onExport,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedProjectsScreen(
    projects: List<SavedProject>,
    onReopen: (SavedProject) -> Unit,
    onDelete: (String) -> Unit,
    onNewProject: () -> Unit,
    onBack: () -> Unit
) {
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
                title = { Text("Saved Projects (${projects.size})") }
            )
        }
    ) { padding ->
        if (projects.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("No saved projects yet", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text("Every photo you edit is stored locally in Room with its non-destructive history.", color = TextSecondary)
                Spacer(Modifier.height(20.dp))
                GradientPrimaryButton("Create Project", onClick = onNewProject)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioCard,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier.clickable { onReopen(project) }
                    ) {
                        Column {
                            AsyncImage(
                                model = File(project.thumbnailPath),
                                contentDescription = project.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(project.title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    val time = DateUtils.getRelativeTimeSpanString(
                                        project.updatedAtMillis, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
                                    )
                                    Text("${project.editCount} edits · $time", style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1)
                                }
                                IconButton(
                                    onClick = { onDelete(project.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    state: PixelAiUiState,
    onConfigChange: (ExportConfig) -> Unit,
    onSaveToGallery: () -> Unit,
    onPrepareShare: suspend () -> android.net.Uri?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg = state.exportConfig
    val estimatedKb = remember(state.previewBitmap, cfg) {
        state.previewBitmap?.let { ImageEngine.estimateExportSizeKb(it, cfg) } ?: 0
    }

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
                title = { Text("Export Photo") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            state.previewBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Export preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF0A0C14))
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Format", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = cfg.format == fmt,
                            onClick = { onConfigChange(cfg.copy(format = fmt)) },
                            label = { Text(fmt.label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Resolution", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = cfg.resolution == res,
                            onClick = { onConfigChange(cfg.copy(resolution = res)) },
                            label = { Text(res.label) }
                        )
                    }
                }
            }

            if (cfg.format != ExportFormat.PNG) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Compression Quality", style = MaterialTheme.typography.titleMedium)
                        Text("${cfg.quality}%", color = ElectricPurple, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = cfg.quality.toFloat(),
                        onValueChange = { onConfigChange(cfg.copy(quality = it.toInt())) },
                        valueRange = 50f..100f,
                        colors = SliderDefaults.colors(thumbColor = ElectricPurple, activeTrackColor = ElectricPurple)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioCard,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Estimated File Size", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        if (estimatedKb >= 1024) String.format("%.2f MB", estimatedKb / 1024f) else "$estimatedKb KB",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (state.lastExportedUri != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SuccessMint.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SuccessMint.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessMint)
                        Text("Saved cleanly to Pictures/PixelAI via MediaStore!", color = SuccessMint)
                    }
                }
            }

            GradientPrimaryButton(
                text = "Save to Gallery (${cfg.format.label})",
                icon = Icons.Rounded.Download,
                isLoading = state.isExporting,
                onClick = onSaveToGallery,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val uri = onPrepareShare() ?: return@launch
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = cfg.format.mimeType
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share PixelAI Photo"))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Share Image")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppUserSettings,
    onBackendUrlChange: (String) -> Unit,
    onOfflineModeChange: (Boolean) -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onDefaultExportChange: (ExportFormat, Int) -> Unit,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    var urlDraft by remember(settings.backendBaseUrl) { mutableStateOf(settings.backendBaseUrl) }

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
                title = { Text("Settings & Security") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioCard,
                border = BorderStroke(1.dp, StudioBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = SuccessMint)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Zero Hardcoded API Keys", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "All Gemini & generative image editing keys live strictly on your backend proxy server (/backend). The Android app only calls HTTPS endpoints.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            SettingsSwitchRow(
                title = "Offline Preview Mode",
                subtitle = "Run fast on-device edits without calling the cloud backend.",
                checked = settings.offlineDemoMode,
                onCheckedChange = onOfflineModeChange
            )

            SettingsSwitchRow(
                title = "Cloud AI Upload Consent",
                subtitle = "Allow sending resized photos over HTTPS to your backend proxy.",
                checked = settings.aiUploadConsentGranted,
                onCheckedChange = onConsentChange
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Secure Backend Proxy URL", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                Button(onClick = { onBackendUrlChange(urlDraft) }) { Text("Save Backend URL") }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Default Export Format", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = settings.defaultExportFormat == fmt,
                            onClick = { onDefaultExportChange(fmt, settings.defaultExportQuality) },
                            label = { Text(fmt.label) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onClearCache,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Clear Coil Image Cache")
            }

            Text(
                "PixelAI v1.0.0 · Kotlin · Jetpack Compose · Hilt · Room · CameraX · Coil · Retrofit",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioCard,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
