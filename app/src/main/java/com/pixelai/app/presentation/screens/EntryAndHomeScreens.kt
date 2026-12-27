package com.pixelai.app.presentation.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.pixelai.app.domain.model.AiToolType
import com.pixelai.app.domain.model.SavedProject
import com.pixelai.app.presentation.components.GradientPrimaryButton
import com.pixelai.app.presentation.theme.CyberBlue
import com.pixelai.app.presentation.theme.ElectricPurple
import com.pixelai.app.presentation.theme.OledBlack
import com.pixelai.app.presentation.theme.PixelGradient
import com.pixelai.app.presentation.theme.PixelGradientVibrant
import com.pixelai.app.presentation.theme.StudioBorder
import com.pixelai.app.presentation.theme.StudioCard
import com.pixelai.app.presentation.theme.StudioSurface
import com.pixelai.app.presentation.theme.SuccessMint
import com.pixelai.app.presentation.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "splash")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    LaunchedEffect(Unit) {
        delay(1250)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(pulse)
                    .clip(RoundedCornerShape(28.dp))
                    .background(PixelGradientVibrant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "PixelAI",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            Text(
                text = "PixelAI",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White
            )
            Text(
                text = "INTELLIGENT PHOTO STUDIO",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                color = TextSecondary
            )
        }
    }
}

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = listOf(
        Triple("✨", "Edit With Natural Language", "Type \"Make this cinematic\" or \"Replace background with snowy mountains\" — powered by Gemini & generative AI."),
        Triple("🎛️", "Pro Non-Destructive Tools", "Fine-tune brightness, contrast, exposure, sharpness, temperature, blur, filters, crop & overlays with full Undo/Redo."),
        Triple("🔒", "Private & Offline Ready", "Your originals stay untouched. Manual edits work 100% offline, and zero API keys are embedded inside the APK.")
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDone) { Text("Skip", color = TextSecondary) }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val (emoji, title, body) = pages[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(ElectricPurple.copy(alpha = 0.45f), CyberBlue.copy(alpha = 0.12f), Color.Transparent)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = 58.sp)
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Page Indicators
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(pages.size) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(if (active) 28.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (active) ElectricPurple else StudioBorder)
                )
            }
        }

        Spacer(Modifier.height(26.dp))

        GradientPrimaryButton(
            text = if (pagerState.currentPage == pages.lastIndex) "Launch PixelAI Studio" else "Next",
            onClick = {
                if (pagerState.currentPage == pages.lastIndex) {
                    onDone()
                } else {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun HomeDashboardScreen(
    recentProjects: List<SavedProject>,
    isOfflineMode: Boolean,
    hasActiveImage: Boolean,
    onNewProject: () -> Unit,
    onOpenAiTool: (AiToolType) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenBgRemoval: () -> Unit,
    onOpenObjectRemoval: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenSettings: () -> Unit,
    onReopenProject: (SavedProject) -> Unit
) {
    Scaffold(
        containerColor = OledBlack,
        bottomBar = {
            NavigationBar(containerColor = StudioSurface, tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { if (hasActiveImage) onOpenEditor() else onNewProject() },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = "Editor") },
                    label = { Text("Editor") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = { onOpenAiTool(AiToolType.PROMPT_EDIT) },
                    icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI") },
                    label = { Text("AI Chat") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenProjects,
                    icon = { Icon(Icons.Rounded.Folder, contentDescription = "Projects") },
                    label = { Text("Projects") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PixelGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("PixelAI", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = if (isOfflineMode) "Offline Preview Ready" else "Cloud AI Connected",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOfflineMode) TextSecondary else SuccessMint
                            )
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            }

            // Hero Create Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(PixelGradient)
                        .clickable { onNewProject() }
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                "GEMINI 4 + NANO BANANA 2.1",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Edit any photo with\nAI & pro tools",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "Select from gallery, shoot with CameraX, or launch a studio sample.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                modifier = Modifier.clickable { onNewProject() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = Color(0xFF4C1D95), modifier = Modifier.size(18.dp))
                                    Text("New Edit", style = MaterialTheme.typography.labelLarge, color = Color(0xFF4C1D95))
                                }
                            }
                            if (hasActiveImage) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.clickable { onOpenEditor() }
                                ) {
                                    Text(
                                        "Resume Edit",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Studio Modules
            item {
                Text("Studio Tools", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickStudioTile(Modifier.weight(1f), "✂️", "Remove BG", "Cutout & swap", onOpenBgRemoval)
                    QuickStudioTile(Modifier.weight(1f), "🪄", "Erase Object", "Brush mask", onOpenObjectRemoval)
                    QuickStudioTile(Modifier.weight(1f), "🎨", "Filters", "10+ looks", onOpenFilters)
                }
            }

            // All 13 AI Tools Carousel
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AI Magic Suite (13)", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onOpenAiTool(AiToolType.PROMPT_EDIT) }) {
                        Text("Open Assistant")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AiToolType.entries) { tool ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = StudioCard,
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .width(142.dp)
                                .clickable {
                                    when (tool) {
                                        AiToolType.BG_REMOVE, AiToolType.BG_REPLACE -> onOpenBgRemoval()
                                        AiToolType.OBJECT_REMOVE -> onOpenObjectRemoval()
                                        else -> onOpenAiTool(tool)
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tool.emoji, fontSize = 22.sp)
                                    if (tool.isPro) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ElectricPurple.copy(alpha = 0.25f)
                                        ) {
                                            Text(
                                                "PRO",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color(0xFFE9D5FF),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(tool.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tool.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Recent Saved Projects
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Projects", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenProjects) { Text("View All") }
                }
            }

            if (recentProjects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = StudioCard,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNewProject() }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ElectricPurple, modifier = Modifier.size(30.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start your first masterpiece", style = MaterialTheme.typography.titleMedium)
                                Text("Projects save automatically in Room with full history.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                        }
                    }
                }
            } else {
                items(recentProjects.take(5), key = { it.id }) { project ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioCard,
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onReopenProject(project) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = File(project.thumbnailPath),
                                contentDescription = project.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(project.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${project.editCount} edits · ${project.lastFilter}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun QuickStudioTile(
    modifier: Modifier,
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        color = StudioCard,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(emoji, fontSize = 22.sp)
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = TextSecondary, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageSelectionScreen(
    isLoadingImage: Boolean = false,
    errorMessage: String? = null,
    onGalleryUriSelected: (android.net.Uri) -> Unit,
    onCameraFileCaptured: (File) -> Unit,
    onSampleSelected: (Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showCamera by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val openDocumentFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            localError = null
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onGalleryUriSelected(uri)
        }
    }

    val getContentFallback = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            localError = null
            onGalleryUriSelected(uri)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localError = null
            onGalleryUriSelected(uri)
        }
    }

    val launchGalleryFallback: () -> Unit = {
        runCatching {
            getContentFallback.launch("image/*")
        }.onFailure {
            runCatching {
                openDocumentFallback.launch(arrayOf("image/*"))
            }.onFailure { err ->
                localError = err.message ?: "No gallery or file app found to pick images."
            }
        }
    }

    val launchPhotoPicker: () -> Unit = {
        localError = null
        val available = runCatching {
            ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(context)
        }.getOrDefault(false)
        if (available) {
            runCatching {
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }.onFailure {
                launchGalleryFallback()
            }
        } else {
            launchGalleryFallback()
        }
    }

    val camPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            localError = null
            showCamera = true
        } else {
            localError = "Camera permission denied. Use Gallery / Files or a Studio Sample."
        }
    }

    if (showCamera) {
        EmbeddedCameraXCapture(
            onCaptured = { file ->
                showCamera = false
                onCameraFileCaptured(file)
            },
            onClose = { showCamera = false }
        )
        return
    }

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
                    title = { Text("Select Image") }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Choose a photo to start editing", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Originals are never overwritten — all edits remain non-destructive.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF3F1316),
                        border = BorderStroke(1.dp, Color(0xFFF87171)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFFECACA),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                GradientPrimaryButton(
                    text = "Open Android Photo Picker",
                    icon = Icons.Rounded.PhotoLibrary,
                    enabled = !isLoadingImage,
                    onClick = launchPhotoPicker,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioCard,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoadingImage) { launchGalleryFallback() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = ElectricPurple)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Browse Gallery / Files", style = MaterialTheme.typography.titleMedium)
                            Text("Fallback picker for all folders, Downloads & cloud photos", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioCard,
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isLoadingImage) {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (granted) showCamera = true
                            else camPermission.launch(Manifest.permission.CAMERA)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CyberBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = CyberBlue)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Capture with CameraX", style = MaterialTheme.typography.titleMedium)
                            Text("Take a fresh portrait or scene directly in-app", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Or try a Studio Sample", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val samples = listOf(
                        Triple(0, "Studio Dusk", listOf(Color(0xFF1E1B4B), Color(0xFF7C3AED))),
                        Triple(1, "Golden Horizon", listOf(Color(0xFF431407), Color(0xFFF59E0B))),
                        Triple(2, "Arctic Neon", listOf(Color(0xFF0B2620), Color(0xFF38BDF8)))
                    )
                    samples.forEach { (idx, name, colors) ->
                        Box(
                            modifier = Modifier
                                .size(width = 128.dp, height = 154.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Brush.linearGradient(colors))
                                .clickable(enabled = !isLoadingImage) { onSampleSelected(idx) }
                                .padding(14.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Text(name, style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        if (isLoadingImage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = StudioCard) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = ElectricPurple)
                        Text("Loading image…", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmbeddedCameraXCapture(
    onCaptured: (File) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }
    var busy by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        val previewView = remember { PreviewView(context) }

        DisposableEffect(lifecycleOwner) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                runCatching {
                    val provider = future.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                }
            }, ContextCompat.getMainExecutor(context))
            onDispose { runCatching { future.get().unbindAll() } }
        }

        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .size(76.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(enabled = !busy) {
                    busy = true
                    val tmp = File.createTempFile("pixelai_cam_", ".jpg", context.cacheDir)
                    imageCapture.takePicture(
                        ImageCapture.OutputFileOptions.Builder(tmp).build(),
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                busy = false
                                onCaptured(tmp)
                            }
                            override fun onError(exception: ImageCaptureException) {
                                busy = false
                                tmp.delete()
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (busy) CircularProgressIndicator(color = ElectricPurple, modifier = Modifier.size(28.dp))
        }
    }
}
