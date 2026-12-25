package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine3d.StoneFish3DViewport
import com.example.engine3d.StoneFishMeshBuilder
import com.example.model.CameraPreset
import com.example.model.Hotspot3D
import com.example.model.LightingPreset
import com.example.model.ProjectedHotspot
import com.example.model.RenderMode
import com.example.model.SculptProfile
import com.example.model.StudioUiState
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.MineralTeal
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.viewmodel.StudioViewModel
import kotlin.math.roundToInt

@Composable
fun Explore3DScreen(
    uiState: StudioUiState,
    meshData: StoneFishMeshBuilder.MeshData?,
    customBitmap: Bitmap?,
    hotspots: List<Hotspot3D>,
    cameraCommand: StudioViewModel.CameraCommand?,
    onUploadImageClick: () -> Unit,
    onRestoreDefaultArtifact: () -> Unit,
    onSelectRenderMode: (RenderMode) -> Unit,
    onSelectLighting: (LightingPreset) -> Unit,
    onSelectCameraPreset: (CameraPreset) -> Unit,
    onSelectSculptProfile: (SculptProfile) -> Unit,
    onCycleDepth: () -> Unit,
    onToggleAutoCutout: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onPauseAutoRotate: () -> Unit,
    onToggleHotspots: () -> Unit,
    onToggleReferenceOverlay: () -> Unit,
    onResetCamera: () -> Unit,
    onSelectHotspot: (Hotspot3D?) -> Unit,
    onTelemetry: (Float, Float, Float, List<ProjectedHotspot>) -> Unit,
    modifier: Modifier = Modifier
) {
    val customImageBitmap = remember(customBitmap) {
        customBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        // 1. Hardware-Accelerated OpenGL ES 3.0 3D Stage
        if (meshData != null) {
            StoneFish3DViewport(
                meshData = meshData,
                customBitmap = customBitmap,
                isCustomArtifact = uiState.isCustomArtifact,
                hotspots = hotspots,
                renderMode = uiState.renderMode,
                lightingPreset = uiState.lightingPreset,
                autoRotate = uiState.autoRotate,
                cameraCommand = cameraCommand,
                onUserInteract = onPauseAutoRotate,
                onTelemetry = onTelemetry,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("viewport_3d_canvas")
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = BrassAmber)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Menyusun Geometri 3D...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Loading overlay while reconstructing an uploaded image
        if (uiState.isProcessingUpload) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianCanvas.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = BrassAmber)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Merekonstruksi Gambar ke 3D...",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "100% Offline • Tanpa API Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = MineralTeal
                        )
                    }
                }
            }
        }

        // Subtle atmospheric top & bottom vignette gradients
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianCanvas.copy(alpha = 0.90f),
                            ObsidianCanvas.copy(alpha = 0.38f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ObsidianCanvas.copy(alpha = 0.68f),
                            ObsidianCanvas.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        // 2. Projected Interactive 3D Anatomy Hotspots (default artifact)
        if (!uiState.isCustomArtifact && uiState.showHotspots && uiState.projectedHotspots.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val heightPx = with(density) { maxHeight.toPx() }
                val pinHalfPx = with(density) { 24.dp.toPx() }

                uiState.projectedHotspots.forEach { proj ->
                    if (proj.isVisible) {
                        val isSelected = uiState.selectedHotspot?.id == proj.hotspot.id
                        val pxX = (proj.normX * widthPx - pinHalfPx).roundToInt()
                        val pxY = (proj.normY * heightPx - pinHalfPx).roundToInt()
                        val pinColor = if (isSelected) BrassAmber else MineralTeal

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset { IntOffset(pxX, pxY) }
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clickable {
                                    onSelectHotspot(if (isSelected) null else proj.hotspot)
                                }
                                .testTag("hotspot_pin_${proj.hotspot.id}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(if (isSelected) 32.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) BrassAmber else ObsidianSurface.copy(alpha = 0.88f)
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.5.dp,
                                        color = pinColor,
                                        shape = CircleShape
                                    )
                            ) {
                                Text(
                                    text = proj.hotspot.badgeCode,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) ObsidianCanvas else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Top Editorial Museum Header + Upload Button + Action Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = if (uiState.isCustomArtifact) {
                            uiState.customAnalysis?.displayName ?: "Objek Kustom 3D"
                        } else {
                            stringResource(R.string.artifact_title)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "YAW ${uiState.currentYawDeg.roundToInt()}° • PITCH ${uiState.currentPitchDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrassAmber,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (uiState.meshStats.triangleCount > 0) {
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1fK", uiState.meshStats.triangleCount / 1000f)} TRIS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Glassmorphic quick-action bar (every button keeps 48.dp touch target)
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onUploadImageClick,
                            modifier = Modifier.testTag("upload_image_icon_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.cd_upload_image),
                                tint = BrassAmber,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleReferenceOverlay,
                            modifier = Modifier.testTag("toggle_reference_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.showReferenceOverlay) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_toggle_reference),
                                tint = if (uiState.showReferenceOverlay) BrassAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (!uiState.isCustomArtifact) {
                            IconButton(
                                onClick = onToggleHotspots,
                                modifier = Modifier.testTag("toggle_hotspots_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.showHotspots) Icons.Filled.Place else Icons.Outlined.Place,
                                    contentDescription = stringResource(R.string.cd_toggle_hotspots),
                                    tint = if (uiState.showHotspots) MineralTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleAutoRotate,
                            modifier = Modifier.testTag("toggle_autorotate_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.autoRotate) Icons.Filled.Pause else Icons.Filled.Autorenew,
                                contentDescription = stringResource(R.string.cd_auto_rotate),
                                tint = if (uiState.autoRotate) BrassAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onResetCamera,
                            modifier = Modifier.testTag("reset_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = stringResource(R.string.cd_reset_camera),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Prominent Zero-Permission Upload Action Strip (+ Restore Default when custom loaded)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onUploadImageClick,
                    color = BrassAmber.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("upload_image_pill_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = BrassAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Upload Gambar Lain (Offline 3D)",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrassAmber
                        )
                    }
                }

                if (uiState.isCustomArtifact) {
                    Surface(
                        onClick = onRestoreDefaultArtifact,
                        color = ObsidianSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MineralTeal.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("restore_default_fish_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = stringResource(R.string.cd_restore_default),
                                tint = MineralTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_default_artifact),
                                style = MaterialTheme.typography.labelLarge,
                                color = MineralTeal
                            )
                        }
                    }
                }
            }
        }

        // 4. Floating Picture-in-Picture Reference Photo Comparator
        AnimatedVisibility(
            visible = uiState.showReferenceOverlay,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 114.dp, end = 14.dp)
        ) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.55f)),
                tonalElevation = 8.dp,
                modifier = Modifier.width(176.dp)
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FOTO REFERENSI",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassAmber
                        )
                        val resLabel = uiState.customAnalysis?.let { "${it.widthPx}×${it.heightPx}" } ?: "704×411"
                        Text(
                            text = resLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(98.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF3F1EC))
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.isCustomArtifact && customImageBitmap != null) {
                            Image(
                                bitmap = customImageBitmap,
                                contentDescription = stringResource(R.string.cd_reference_photo),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.ref_stone_fish),
                                contentDescription = stringResource(R.string.cd_reference_photo),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        // 5. Bottom Control Stack
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = !uiState.isCustomArtifact && uiState.selectedHotspot != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                uiState.selectedHotspot?.let { spot ->
                    HotspotInspectorCard(
                        hotspot = spot,
                        onNext = {
                            val idx = hotspots.indexOfFirst { it.id == spot.id }
                            val next = hotspots[(idx + 1) % hotspots.size]
                            onSelectHotspot(next)
                        },
                        onClose = { onSelectHotspot(null) }
                    )
                }
            }

            if (uiState.selectedHotspot == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = ObsidianSurface.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (uiState.isCustomArtifact) {
                                "Geser 1 jari: Putar 360°  •  Cubit 2 jari: Zoom  •  Atur Volume di Bawah"
                            } else {
                                "Geser 1 jari: Putar 360°  •  Cubit 2 jari: Zoom  •  Ketuk Pin: Inspeksi"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Glass Studio Dock
            Surface(
                color = ObsidianSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Custom Sculpt Profile & Cutout Row when exploring an uploaded image
                    if (uiState.isCustomArtifact) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SculptProfile.entries.forEach { profile ->
                                val isSel = uiState.sculptProfile == profile
                                FilterChip(
                                    selected = isSel,
                                    onClick = { onSelectSculptProfile(profile) },
                                    label = {
                                        Text(
                                            text = profile.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MineralTeal,
                                        selectedLabelColor = ObsidianCanvas,
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("sculpt_profile_${profile.name.lowercase()}")
                                )
                            }

                            FilterChip(
                                selected = uiState.autoCutoutEnabled,
                                onClick = onToggleAutoCutout,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCut,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (uiState.autoCutoutEnabled) "Potong Latar" else "Frame Penuh",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassAmber.copy(alpha = 0.25f),
                                    selectedLabelColor = BrassAmber,
                                    selectedLeadingIconColor = BrassAmber,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("toggle_autocutout_chip")
                            )

                            FilterChip(
                                selected = false,
                                onClick = onCycleDepth,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Height,
                                        contentDescription = null,
                                        tint = BrassAmber,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "Tebal ${String.format(java.util.Locale.US, "%.1f×", uiState.depthMultiplier)}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier.testTag("cycle_depth_chip")
                            )
                        }
                    }

                    // Row: Render Modes + Lighting Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RenderMode.entries.forEach { mode ->
                            val selected = uiState.renderMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectRenderMode(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrassAmber,
                                    selectedLabelColor = ObsidianCanvas,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    selectedBorderColor = BrassAmber
                                ),
                                modifier = Modifier.testTag("render_mode_${mode.name.lowercase()}")
                            )
                        }

                        val nextLight = LightingPreset.entries[(uiState.lightingPreset.ordinal + 1) % LightingPreset.entries.size]
                        FilterChip(
                            selected = false,
                            onClick = { onSelectLighting(nextLight) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.WbSunny,
                                    contentDescription = null,
                                    tint = BrassAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = uiState.lightingPreset.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = false,
                                borderColor = BrassAmber.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("lighting_preset_button")
                        )
                    }

                    // Row: Camera Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CameraPreset.entries.forEach { preset ->
                            val isActive = uiState.activeCameraPreset == preset && !uiState.autoRotate && uiState.selectedHotspot == null
                            Surface(
                                onClick = { onSelectCameraPreset(preset) },
                                color = if (isActive) MineralTeal.copy(alpha = 0.20f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isActive) MineralTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("camera_preset_${preset.id}")
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActive) MineralTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotInspectorCard(
    hotspot: Hotspot3D,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = ObsidianSurface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BrassAmber.copy(alpha = 0.65f)),
        tonalElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hotspot_detail_card")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BrassAmber)
                    ) {
                        Text(
                            text = hotspot.badgeCode,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianCanvas
                        )
                    }
                    Column {
                        Text(
                            text = hotspot.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = hotspot.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassAmber
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_hotspot_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = hotspot.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onNext,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("next_hotspot_button")
                ) {
                    Text(
                        text = "Pin Berikutnya",
                        style = MaterialTheme.typography.labelLarge,
                        color = MineralTeal
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MineralTeal,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
