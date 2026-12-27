package com.pixelai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.pixelai.app.domain.model.PixelRoute
import com.pixelai.app.presentation.components.AiUploadConsentDialog
import com.pixelai.app.presentation.screens.AiPromptEditorScreen
import com.pixelai.app.presentation.screens.BackgroundRemovalScreen
import com.pixelai.app.presentation.screens.ComparisonScreen
import com.pixelai.app.presentation.screens.ExportScreen
import com.pixelai.app.presentation.screens.FiltersEffectsScreen
import com.pixelai.app.presentation.screens.HomeDashboardScreen
import com.pixelai.app.presentation.screens.ImageSelectionScreen
import com.pixelai.app.presentation.screens.ObjectRemovalScreen
import com.pixelai.app.presentation.screens.OnboardingScreen
import com.pixelai.app.presentation.screens.PhotoEditorScreen
import com.pixelai.app.presentation.screens.SavedProjectsScreen
import com.pixelai.app.presentation.screens.SettingsScreen
import com.pixelai.app.presentation.screens.SplashScreen
import com.pixelai.app.presentation.state.PixelAiViewModel
import com.pixelai.app.presentation.theme.PixelAiTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelAiTheme {
                PixelAiApp()
            }
        }
    }
}

@Composable
private fun PixelAiApp(viewModel: PixelAiViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val projects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessages()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = PixelRoute.Splash.route
        ) {
            composable(PixelRoute.Splash.route) {
                SplashScreen(
                    onFinished = {
                        val dest = if (settings.onboardingCompleted) PixelRoute.Home.route else PixelRoute.Onboarding.route
                        navController.navigate(dest) {
                            popUpTo(PixelRoute.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(PixelRoute.Onboarding.route) {
                OnboardingScreen(
                    onDone = {
                        viewModel.completeOnboarding()
                        navController.navigate(PixelRoute.Home.route) {
                            popUpTo(PixelRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(PixelRoute.Home.route) {
                HomeDashboardScreen(
                    recentProjects = projects,
                    isOfflineMode = settings.offlineDemoMode,
                    hasActiveImage = uiState.hasActiveImage,
                    onNewProject = { navController.navigate(PixelRoute.ImageSelection.route) },
                    onOpenAiTool = { tool ->
                        viewModel.selectAiTool(tool)
                        if (uiState.hasActiveImage) {
                            navController.navigate(PixelRoute.AiPromptEditor.route)
                        } else {
                            navController.navigate(PixelRoute.ImageSelection.route)
                        }
                    },
                    onOpenEditor = { navController.navigate(PixelRoute.PhotoEditor.route) },
                    onOpenBgRemoval = {
                        navController.navigate(
                            if (uiState.hasActiveImage) PixelRoute.BackgroundRemoval.route
                            else PixelRoute.ImageSelection.route
                        )
                    },
                    onOpenObjectRemoval = {
                        navController.navigate(
                            if (uiState.hasActiveImage) PixelRoute.ObjectRemoval.route
                            else PixelRoute.ImageSelection.route
                        )
                    },
                    onOpenFilters = {
                        navController.navigate(
                            if (uiState.hasActiveImage) PixelRoute.FiltersEffects.route
                            else PixelRoute.ImageSelection.route
                        )
                    },
                    onOpenProjects = { navController.navigate(PixelRoute.SavedProjects.route) },
                    onOpenSettings = { navController.navigate(PixelRoute.Settings.route) },
                    onReopenProject = { project ->
                        viewModel.reopenSavedProject(project) {
                            navController.navigate(PixelRoute.PhotoEditor.route)
                        }
                    }
                )
            }

            composable(PixelRoute.ImageSelection.route) {
                ImageSelectionScreen(
                    isLoadingImage = uiState.isLoadingImage,
                    errorMessage = uiState.errorMessage,
                    onGalleryUriSelected = { uri ->
                        viewModel.loadFromGalleryUri(uri) {
                            navController.navigate(PixelRoute.PhotoEditor.route) {
                                popUpTo(PixelRoute.ImageSelection.route) { inclusive = true }
                            }
                        }
                    },
                    onCameraFileCaptured = { file ->
                        viewModel.loadFromCameraFile(file) {
                            navController.navigate(PixelRoute.PhotoEditor.route) {
                                popUpTo(PixelRoute.ImageSelection.route) { inclusive = true }
                            }
                        }
                    },
                    onSampleSelected = { idx ->
                        viewModel.loadSampleStudio(idx) {
                            navController.navigate(PixelRoute.PhotoEditor.route) {
                                popUpTo(PixelRoute.ImageSelection.route) { inclusive = true }
                            }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.PhotoEditor.route) {
                PhotoEditorScreen(
                    state = uiState,
                    onAdjust = { adj, record -> viewModel.updateAdjustments(adj, record) },
                    onRotate = viewModel::rotate90,
                    onFlip = viewModel::flipHorizontal,
                    onAspectRatio = viewModel::selectAspectRatio,
                    onAddText = { viewModel.addTextOverlay(it) },
                    onAddSticker = viewModel::addSticker,
                    onClearOverlays = viewModel::clearOverlays,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onReset = viewModel::resetAllEdits,
                    onOpenAiChat = { navController.navigate(PixelRoute.AiPromptEditor.route) },
                    onOpenFilters = { navController.navigate(PixelRoute.FiltersEffects.route) },
                    onOpenCompare = { navController.navigate(PixelRoute.Comparison.route) },
                    onOpenExport = { navController.navigate(PixelRoute.Export.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.AiPromptEditor.route) {
                AiPromptEditorScreen(
                    state = uiState,
                    onSubmitPrompt = viewModel::submitAiPrompt,
                    onQuickTool = viewModel::applyQuickAiTool,
                    onOpenCompare = { navController.navigate(PixelRoute.Comparison.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.BackgroundRemoval.route) {
                BackgroundRemovalScreen(
                    state = uiState,
                    onApplyPreset = viewModel::applyBackgroundPreset,
                    onOpenCompare = { navController.navigate(PixelRoute.Comparison.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.ObjectRemoval.route) {
                ObjectRemovalScreen(
                    state = uiState,
                    onAddPoint = viewModel::addMaskPoint,
                    onEraseNear = viewModel::eraseMaskNear,
                    onBrushSizeChange = viewModel::setBrushRadius,
                    onToggleEraser = viewModel::toggleEraser,
                    onClearMask = viewModel::clearMask,
                    onApplyRemoval = viewModel::runObjectRemoval,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.FiltersEffects.route) {
                FiltersEffectsScreen(
                    state = uiState,
                    onSelectFilter = viewModel::selectFilter,
                    onIntensityChange = viewModel::updateFilterIntensity,
                    onAdjust = { viewModel.updateAdjustments(it, false) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.Comparison.route) {
                ComparisonScreen(
                    state = uiState,
                    onExport = { navController.navigate(PixelRoute.Export.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.SavedProjects.route) {
                SavedProjectsScreen(
                    projects = projects,
                    onReopen = { project ->
                        viewModel.reopenSavedProject(project) {
                            navController.navigate(PixelRoute.PhotoEditor.route)
                        }
                    },
                    onDelete = viewModel::deleteProject,
                    onNewProject = { navController.navigate(PixelRoute.ImageSelection.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.Export.route) {
                ExportScreen(
                    state = uiState,
                    onConfigChange = viewModel::updateExportConfig,
                    onSaveToGallery = viewModel::exportToGallery,
                    onPrepareShare = viewModel::prepareShareUri,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(PixelRoute.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    onBackendUrlChange = viewModel::setBackendUrl,
                    onOfflineModeChange = viewModel::setOfflineMode,
                    onConsentChange = viewModel::setAiConsent,
                    onDefaultExportChange = viewModel::setDefaultExport,
                    onClearCache = viewModel::clearImageCache,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 14.dp)
        )

        if (uiState.showConsentDialog) {
            AiUploadConsentDialog(
                onGrantConsent = viewModel::grantAiConsent,
                onContinueOffline = viewModel::continueOfflineFromConsent,
                onDismiss = viewModel::dismissConsentDialog
            )
        }
    }
}
