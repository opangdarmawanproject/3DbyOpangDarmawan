package com.example

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.engine3d.StoneFishMeshBuilder
import com.example.model.StudioTab
import com.example.model.StudioUiState
import com.example.ui.screens.ArtifactAnalysisScreen
import com.example.ui.screens.Explore3DScreen
import com.example.ui.screens.WorkflowScreen
import com.example.ui.theme.Artefak3DTheme
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            Artefak3DTheme {
                ArtefakStudioApp()
            }
        }
    }
}

@Composable
private fun ArtefakStudioApp(
    viewModel: StudioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val meshData by viewModel.meshData.collectAsStateWithLifecycle()
    val customBitmap by viewModel.customBitmap.collectAsStateWithLifecycle()
    val cameraCommand by viewModel.cameraCommand.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Zero-permission Android Photo Picker (100% Google Play & Android 14+ compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.loadCustomImageFromUri(context, uri)
        }
    }

    val launchImagePicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BackHandler(enabled = uiState.activeTab != StudioTab.EXPLORE_3D) {
        viewModel.selectTab(StudioTab.EXPLORE_3D)
    }

    LaunchedEffect(uiState.exportMessage) {
        uiState.exportMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearExportMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 640.dp

        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                StudioNavigationRail(
                    activeTab = uiState.activeTab,
                    onSelectTab = viewModel::selectTab
                )
                Scaffold(
                    containerColor = ObsidianCanvas,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    StudioScreenContent(
                        activeTab = uiState.activeTab,
                        uiState = uiState,
                        meshData = meshData,
                        customBitmap = customBitmap,
                        cameraCommand = cameraCommand,
                        viewModel = viewModel,
                        onUploadImageClick = launchImagePicker,
                        onExportObj = { viewModel.exportAndShareObj(context) },
                        onPromptCopied = { title ->
                            scope.launch { snackbarHostState.showSnackbar("Disalin: $title") }
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    StudioBottomBar(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            ) { innerPadding ->
                StudioScreenContent(
                    activeTab = uiState.activeTab,
                    uiState = uiState,
                    meshData = meshData,
                    customBitmap = customBitmap,
                    cameraCommand = cameraCommand,
                    viewModel = viewModel,
                    onUploadImageClick = launchImagePicker,
                    onExportObj = { viewModel.exportAndShareObj(context) },
                    onPromptCopied = { title ->
                        scope.launch { snackbarHostState.showSnackbar("Disalin: $title") }
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun StudioScreenContent(
    activeTab: StudioTab,
    uiState: StudioUiState,
    meshData: StoneFishMeshBuilder.MeshData?,
    customBitmap: Bitmap?,
    cameraCommand: StudioViewModel.CameraCommand?,
    viewModel: StudioViewModel,
    onUploadImageClick: () -> Unit,
    onExportObj: () -> Unit,
    onPromptCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultTitle = stringResource(R.string.artifact_title)
    val activeTitle = if (uiState.isCustomArtifact) {
        uiState.customAnalysis?.displayName ?: "Objek Kustom 3D"
    } else {
        defaultTitle
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (activeTab) {
            StudioTab.EXPLORE_3D -> Explore3DScreen(
                uiState = uiState,
                meshData = meshData,
                customBitmap = customBitmap,
                hotspots = viewModel.hotspots,
                cameraCommand = cameraCommand,
                onUploadImageClick = onUploadImageClick,
                onRestoreDefaultArtifact = viewModel::restoreDefaultFishArtifact,
                onSelectRenderMode = viewModel::selectRenderMode,
                onSelectLighting = viewModel::selectLightingPreset,
                onSelectCameraPreset = viewModel::applyCameraPreset,
                onSelectSculptProfile = viewModel::selectSculptProfile,
                onCycleDepth = viewModel::cycleDepthMultiplier,
                onToggleAutoCutout = viewModel::toggleAutoCutout,
                onToggleAutoRotate = viewModel::toggleAutoRotate,
                onPauseAutoRotate = viewModel::pauseAutoRotateOnInteract,
                onToggleHotspots = viewModel::toggleHotspots,
                onToggleReferenceOverlay = viewModel::toggleReferenceOverlay,
                onResetCamera = viewModel::resetCamera,
                onSelectHotspot = viewModel::selectHotspot,
                onTelemetry = viewModel::onRendererTelemetry
            )

            StudioTab.ANALYSIS -> ArtifactAnalysisScreen(
                isCustomArtifact = uiState.isCustomArtifact,
                customBitmap = customBitmap,
                customAnalysis = uiState.customAnalysis,
                meshStats = uiState.meshStats,
                onUploadImageClick = onUploadImageClick,
                onRestoreDefaultArtifact = viewModel::restoreDefaultFishArtifact,
                onInspectHotspotIn3D = { hotspot ->
                    viewModel.selectTab(StudioTab.EXPLORE_3D)
                    viewModel.selectHotspot(hotspot)
                }
            )

            StudioTab.WORKFLOW -> WorkflowScreen(
                activeModelTitle = activeTitle,
                meshStats = uiState.meshStats,
                onUploadImageClick = onUploadImageClick,
                onExportObj = onExportObj,
                onOpen3DViewer = { viewModel.selectTab(StudioTab.EXPLORE_3D) },
                onPromptCopied = onPromptCopied
            )
        }
    }
}

@Composable
private fun StudioBottomBar(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    NavigationBar(
        containerColor = ObsidianSurface,
        tonalElevation = 0.dp
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val label = when (tab) {
                StudioTab.EXPLORE_3D -> stringResource(R.string.tab_explore_3d)
                StudioTab.ANALYSIS -> stringResource(R.string.tab_analysis)
                StudioTab.WORKFLOW -> stringResource(R.string.tab_workflow)
            }
            val icon = when (tab) {
                StudioTab.EXPLORE_3D -> if (selected) Icons.Filled.ViewInAr else Icons.Outlined.ViewInAr
                StudioTab.ANALYSIS -> if (selected) Icons.Filled.Biotech else Icons.Outlined.Biotech
                StudioTab.WORKFLOW -> if (selected) Icons.Filled.AccountTree else Icons.Outlined.AccountTree
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = ObsidianCanvas,
                    selectedTextColor = BrassAmber,
                    indicatorColor = BrassAmber,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("nav_tab_${tab.route}")
            )
        }
    }
}

@Composable
private fun StudioNavigationRail(
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    NavigationRail(
        containerColor = ObsidianSurface,
        windowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.fillMaxHeight()
    ) {
        StudioTab.entries.forEach { tab ->
            val selected = activeTab == tab
            val label = when (tab) {
                StudioTab.EXPLORE_3D -> stringResource(R.string.tab_explore_3d)
                StudioTab.ANALYSIS -> stringResource(R.string.tab_analysis)
                StudioTab.WORKFLOW -> stringResource(R.string.tab_workflow)
            }
            val icon = when (tab) {
                StudioTab.EXPLORE_3D -> if (selected) Icons.Filled.ViewInAr else Icons.Outlined.ViewInAr
                StudioTab.ANALYSIS -> if (selected) Icons.Filled.Biotech else Icons.Outlined.Biotech
                StudioTab.WORKFLOW -> if (selected) Icons.Filled.AccountTree else Icons.Outlined.AccountTree
            }
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(imageVector = icon, contentDescription = label) },
                label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ObsidianCanvas,
                    selectedTextColor = BrassAmber,
                    indicatorColor = BrassAmber,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("rail_tab_${tab.route}")
            )
        }
    }
}
