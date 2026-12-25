package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ArtifactRepository
import com.example.model.AnalysisCardData
import com.example.model.AnalysisMetric
import com.example.model.CustomImageAnalysis
import com.example.model.Hotspot3D
import com.example.model.MeshStats
import com.example.ui.theme.BrassAmber
import com.example.ui.theme.MineralTeal
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated

@Composable
fun ArtifactAnalysisScreen(
    isCustomArtifact: Boolean,
    customBitmap: Bitmap?,
    customAnalysis: CustomImageAnalysis?,
    meshStats: MeshStats,
    onUploadImageClick: () -> Unit,
    onRestoreDefaultArtifact: () -> Unit,
    onInspectHotspotIn3D: (Hotspot3D) -> Unit,
    modifier: Modifier = Modifier
) {
    var imgScale by remember(customBitmap) { mutableFloatStateOf(1f) }
    var imgOffset by remember(customBitmap) { mutableStateOf(Offset.Zero) }
    val customImageBitmap = remember(customBitmap) {
        customBitmap?.takeIf { !it.isRecycled }?.asImageBitmap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Dossier Header + Upload Action
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isCustomArtifact) "ANALISA VISUAL ON-DEVICE (OFFLINE)" else "DOSSIER ANALISA ARTEFAK",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustomArtifact) MineralTeal else BrassAmber
                    )
                    Text(
                        text = if (isCustomArtifact) {
                            customAnalysis?.displayName ?: "Objek Kustom"
                        } else {
                            stringResource(R.string.artifact_title)
                        },
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isCustomArtifact && customAnalysis != null) {
                            "${customAnalysis.backgroundModeLabel} • ${customAnalysis.widthPx}×${customAnalysis.heightPx}px"
                        } else {
                            stringResource(R.string.artifact_subtitle)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onUploadImageClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrassAmber,
                                contentColor = ObsidianCanvas
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("analysis_upload_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.cd_upload_image),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Upload Gambar Lain",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (isCustomArtifact) {
                            OutlinedButton(
                                onClick = onRestoreDefaultArtifact,
                                border = BorderStroke(1.dp, MineralTeal.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                                modifier = Modifier.testTag("analysis_restore_default_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = stringResource(R.string.cd_restore_default),
                                    tint = MineralTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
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

            // Zoomable Reference Photo Showcase
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FOTO SUMBER ASLI (CUBIT UNTUK PERBESAR)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MineralTeal
                            )
                            if (imgScale > 1.05f) {
                                TextButton(
                                    onClick = {
                                        imgScale = 1f
                                        imgOffset = Offset.Zero
                                    },
                                    modifier = Modifier.testTag("reset_photo_zoom_button")
                                ) {
                                    Text(
                                        text = "Reset Zoom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrassAmber
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color(0xFFFDFBF7), Color(0xFFE6E1D8))
                                    )
                                )
                                .pointerInput(customBitmap) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        val nextScale = (imgScale * zoom).coerceIn(1f, 3.2f)
                                        imgScale = nextScale
                                        imgOffset = if (nextScale > 1.02f) {
                                            Offset(
                                                x = (imgOffset.x + pan.x).coerceIn(-220f, 220f),
                                                y = (imgOffset.y + pan.y).coerceIn(-140f, 140f)
                                            )
                                        } else {
                                            Offset.Zero
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomArtifact && customImageBitmap != null) {
                                Image(
                                    bitmap = customImageBitmap,
                                    contentDescription = stringResource(R.string.cd_reference_photo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .graphicsLayer(
                                            scaleX = imgScale,
                                            scaleY = imgScale,
                                            translationX = imgOffset.x,
                                            translationY = imgOffset.y
                                        )
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.ref_stone_fish),
                                    contentDescription = stringResource(R.string.cd_reference_photo),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .graphicsLayer(
                                            scaleX = imgScale,
                                            scaleY = imgScale,
                                            translationX = imgOffset.x,
                                            translationY = imgOffset.y
                                        )
                                )
                            }
                        }
                    }
                }
            }

            if (isCustomArtifact && customAnalysis != null) {
                // Live On-Device Computer Vision Metrics for Uploaded Image
                item {
                    val customMetrics = listOf(
                        AnalysisMetric(
                            "Rasio Gambar",
                            String.format(java.util.Locale.US, "%.2f : 1", customAnalysis.aspectRatio),
                            "Resolusi diproses ${customAnalysis.widthPx}×${customAnalysis.heightPx} piksel"
                        ),
                        AnalysisMetric(
                            "Cakupan Objek",
                            "${customAnalysis.foregroundCoveragePct}%",
                            customAnalysis.backgroundModeLabel
                        ),
                        AnalysisMetric(
                            "Lubang Tembus",
                            "${customAnalysis.detectedHoles}",
                            if (customAnalysis.detectedHoles > 0) "Rongga dalam dipertahankan manifold" else "Geometri solid tanpa rongga"
                        ),
                        AnalysisMetric(
                            "Kecerahan / Mesh",
                            "${customAnalysis.avgBrightnessPct}%",
                            "${meshStats.triangleCount} segitiga • ${customAnalysis.contrastScoreLabel}"
                        )
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(customMetrics[0], Modifier.weight(1f))
                            MetricTile(customMetrics[1], Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(customMetrics[2], Modifier.weight(1f))
                            MetricTile(customMetrics[3], Modifier.weight(1f))
                        }
                    }
                }

                // Dominant Extracted Palette Card
                item {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "PALET WARNA DOMINAN OBJEK",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrassAmber
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Diekstrak langsung secara offline dari piksel foreground untuk kalibrasi material PBR dan shader 3D.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                customAnalysis.dominantColorsArgb.forEach { argb ->
                                    val hex = String.format("#%06X", 0xFFFFFF and argb)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(argb))
                                                .border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(10.dp)
                                                )
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = hex,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Technical Guidance Card for the Uploaded Image
                item {
                    AnalysisDetailCard(
                        AnalysisCardData(
                            id = "custom_cv_report",
                            category = "LAPORAN REKONSTRUKSI 3D OFFLINE",
                            title = "Pemetaan Siluet & Volume Otomatis",
                            summary = "Engine on-device telah memisahkan latar belakang memakai metode ${customAnalysis.backgroundModeLabel}, menghitung jarak kontur Euclidean Distance Transform, serta membangun dinding samping melengkung kedap air (manifold) dengan ${meshStats.vertexCount} vertex.",
                            keyPoints = listOf(
                                "Mode Pahatan cocok untuk patung/benda siluet; ubah ke Patung Bulat untuk benda 3D lebih tebal atau Plakat Relief untuk foto frame penuh / koin / logo.",
                                "Jika latar belakang foto terlalu ramai, ketuk tombol \"Frame Penuh\" di tab Eksplorasi 3D agar seluruh foto berubah menjadi relief 3D timbul.",
                                "Anda dapat langsung mengekspor mesh .OBJ objek ini dari tab Workflow AI untuk dibuka di Blender, Sketchfab, atau WebGL — 100% gratis tanpa token atau API key."
                            )
                        )
                    )
                }
            } else {
                // Default Carved Stone Fish Metrics + Hotspots + Full Dossier
                item {
                    val metrics = ArtifactRepository.analysisMetrics
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(metrics[0], Modifier.weight(1f))
                            MetricTile(metrics[1], Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MetricTile(metrics[2], Modifier.weight(1f))
                            MetricTile(metrics[3], Modifier.weight(1f))
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CenterFocusStrong,
                                contentDescription = null,
                                tint = MineralTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Fokus Cepat ke Titik Anatomi 3D",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ArtifactRepository.hotspots.forEach { hs ->
                                Surface(
                                    onClick = { onInspectHotspotIn3D(hs) },
                                    color = ObsidianSurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MineralTeal.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("jump_hotspot_${hs.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MineralTeal.copy(alpha = 0.2f))
                                        ) {
                                            Text(
                                                text = hs.badgeCode,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MineralTeal
                                            )
                                        }
                                        Text(
                                            text = hs.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Filled.ViewInAr,
                                            contentDescription = null,
                                            tint = BrassAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                items(ArtifactRepository.analysisCards, key = { it.id }) { card ->
                    AnalysisDetailCard(card)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun MetricTile(
    metric: AnalysisMetric,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = metric.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = metric.value,
                style = MaterialTheme.typography.headlineMedium,
                color = BrassAmber
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = metric.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalysisDetailCard(card: AnalysisCardData) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = card.category,
                style = MaterialTheme.typography.labelMedium,
                color = BrassAmber
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = card.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = card.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                card.keyPoints.forEach { point ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MineralTeal,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
