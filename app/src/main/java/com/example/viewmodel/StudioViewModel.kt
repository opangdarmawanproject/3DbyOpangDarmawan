package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArtifactRepository
import com.example.engine3d.ImageTo3DMeshEngine
import com.example.engine3d.StoneFishMeshBuilder
import com.example.model.CameraPreset
import com.example.model.Hotspot3D
import com.example.model.LightingPreset
import com.example.model.ProjectedHotspot
import com.example.model.RenderMode
import com.example.model.SculptProfile
import com.example.model.StudioTab
import com.example.model.StudioUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

class StudioViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _meshData = MutableStateFlow<StoneFishMeshBuilder.MeshData?>(null)
    val meshData: StateFlow<StoneFishMeshBuilder.MeshData?> = _meshData.asStateFlow()

    private val _customBitmap = MutableStateFlow<Bitmap?>(null)
    val customBitmap: StateFlow<Bitmap?> = _customBitmap.asStateFlow()

    private val _cameraCommand = MutableStateFlow<CameraCommand?>(null)
    val cameraCommand: StateFlow<CameraCommand?> = _cameraCommand.asStateFlow()

    val hotspots: List<Hotspot3D> = ArtifactRepository.hotspots

    // Cached default stone fish mesh and current custom image pixels for instant parameter tweaking
    private var defaultFishMesh: StoneFishMeshBuilder.MeshData? = null
    private var cachedCustomPixels: IntArray? = null
    private var cachedCustomW: Int = 0
    private var cachedCustomH: Int = 0
    private var cachedCustomName: String = "Objek Kustom"

    data class CameraCommand(
        val id: Long,
        val yawDeg: Float,
        val pitchDeg: Float,
        val distance: Float,
        val targetX: Float,
        val targetY: Float
    )

    init {
        viewModelScope.launch(Dispatchers.Default) {
            val built = StoneFishMeshBuilder.build()
            defaultFishMesh = built
            _meshData.value = built
            _uiState.update { it.copy(meshStats = built.stats) }
        }
    }

    fun selectTab(tab: StudioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectRenderMode(mode: RenderMode) {
        _uiState.update { it.copy(renderMode = mode) }
    }

    fun selectLightingPreset(preset: LightingPreset) {
        _uiState.update { it.copy(lightingPreset = preset) }
    }

    fun toggleAutoRotate() {
        _uiState.update { it.copy(autoRotate = !it.autoRotate) }
    }

    fun pauseAutoRotateOnInteract() {
        if (_uiState.value.autoRotate) {
            _uiState.update { it.copy(autoRotate = false) }
        }
    }

    fun toggleHotspots() {
        _uiState.update {
            val next = !it.showHotspots
            it.copy(
                showHotspots = next,
                selectedHotspot = if (!next) null else it.selectedHotspot
            )
        }
    }

    fun toggleReferenceOverlay() {
        _uiState.update { it.copy(showReferenceOverlay = !it.showReferenceOverlay) }
    }

    fun applyCameraPreset(preset: CameraPreset) {
        val isCustom = _uiState.value.isCustomArtifact
        val focusX = if (isCustom && (preset == CameraPreset.PIERCED_EYE || preset == CameraPreset.PLINTH_MOUNT)) 0f else preset.targetX
        val focusY = if (isCustom && preset == CameraPreset.PLINTH_MOUNT) -0.35f else preset.targetY
        _uiState.update {
            it.copy(
                activeCameraPreset = preset,
                autoRotate = false,
                selectedHotspot = null
            )
        }
        _cameraCommand.value = CameraCommand(
            id = System.nanoTime(),
            yawDeg = preset.yawDeg,
            pitchDeg = preset.pitchDeg,
            distance = preset.distance,
            targetX = focusX,
            targetY = focusY
        )
    }

    fun resetCamera() {
        val preset = CameraPreset.THREE_QUARTER
        _uiState.update {
            it.copy(
                activeCameraPreset = preset,
                autoRotate = true,
                selectedHotspot = null
            )
        }
        _cameraCommand.value = CameraCommand(
            id = System.nanoTime(),
            yawDeg = preset.yawDeg,
            pitchDeg = preset.pitchDeg,
            distance = preset.distance,
            targetX = 0f,
            targetY = -0.04f
        )
    }

    fun selectHotspot(hotspot: Hotspot3D?) {
        if (_uiState.value.isCustomArtifact) return
        _uiState.update {
            it.copy(
                selectedHotspot = hotspot,
                autoRotate = if (hotspot != null) false else it.autoRotate
            )
        }
        if (hotspot != null) {
            _cameraCommand.value = CameraCommand(
                id = System.nanoTime(),
                yawDeg = hotspot.focusYawDeg,
                pitchDeg = hotspot.focusPitchDeg,
                distance = hotspot.focusDistance,
                targetX = hotspot.focusTargetX,
                targetY = hotspot.focusTargetY
            )
        }
    }

    /**
     * Loads any image selected from the zero-permission Android Photo Picker
     * and reconstructs a watertight 3D sculptural mesh 100% offline on-device.
     */
    fun loadCustomImageFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        _uiState.update { it.copy(isProcessingUpload = true, selectedHotspot = null) }

        viewModelScope.launch {
            try {
                val decoded = withContext(Dispatchers.IO) {
                    decodeSafelyToBitmap(appContext, uri)
                }
                if (decoded == null) {
                    _uiState.update {
                        it.copy(
                            isProcessingUpload = false,
                            exportMessage = "Gambar tidak dapat dibaca. Coba pilih file PNG/JPG lain."
                        )
                    }
                    return@launch
                }

                val (bitmap, displayName) = decoded
                val w = bitmap.width
                val h = bitmap.height
                val pixels = IntArray(w * h)
                bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

                cachedCustomPixels = pixels
                cachedCustomW = w
                cachedCustomH = h
                cachedCustomName = displayName

                val stateSnapshot = _uiState.value
                val result = withContext(Dispatchers.Default) {
                    ImageTo3DMeshEngine.reconstructFromArgb(
                        argbPixels = pixels,
                        imgW = w,
                        imgH = h,
                        displayName = displayName,
                        profile = stateSnapshot.sculptProfile,
                        depthMultiplier = stateSnapshot.depthMultiplier,
                        autoCutout = stateSnapshot.autoCutoutEnabled
                    )
                }

                _customBitmap.value = bitmap
                _meshData.value = result.mesh
                _uiState.update {
                    it.copy(
                        isCustomArtifact = true,
                        isProcessingUpload = false,
                        activeTab = StudioTab.EXPLORE_3D,
                        autoRotate = true,
                        selectedHotspot = null,
                        projectedHotspots = emptyList(),
                        meshStats = result.mesh.stats,
                        customAnalysis = result.analysis,
                        exportMessage = "Model 3D \"${result.analysis.displayName}\" selesai dibuat offline!"
                    )
                }
                resetCamera()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isProcessingUpload = false,
                        exportMessage = "Gagal memproses gambar: ${e.localizedMessage ?: "format tidak didukung"}"
                    )
                }
            }
        }
    }

    fun selectSculptProfile(profile: SculptProfile) {
        if (_uiState.value.sculptProfile == profile) return
        _uiState.update { it.copy(sculptProfile = profile) }
        rebuildCustomMeshIfLoaded()
    }

    fun cycleDepthMultiplier() {
        val next = when {
            _uiState.value.depthMultiplier < 0.85f -> 1.0f
            _uiState.value.depthMultiplier < 1.25f -> 1.45f
            else -> 0.65f
        }
        _uiState.update { it.copy(depthMultiplier = next) }
        rebuildCustomMeshIfLoaded()
    }

    fun toggleAutoCutout() {
        _uiState.update { it.copy(autoCutoutEnabled = !it.autoCutoutEnabled) }
        rebuildCustomMeshIfLoaded()
    }

    private fun rebuildCustomMeshIfLoaded() {
        val pixels = cachedCustomPixels ?: return
        if (!_uiState.value.isCustomArtifact || cachedCustomW <= 0 || cachedCustomH <= 0) return

        val snap = _uiState.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                ImageTo3DMeshEngine.reconstructFromArgb(
                    argbPixels = pixels,
                    imgW = cachedCustomW,
                    imgH = cachedCustomH,
                    displayName = cachedCustomName,
                    profile = snap.sculptProfile,
                    depthMultiplier = snap.depthMultiplier,
                    autoCutout = snap.autoCutoutEnabled
                )
            }
            _meshData.value = result.mesh
            _uiState.update {
                it.copy(
                    meshStats = result.mesh.stats,
                    customAnalysis = result.analysis
                )
            }
        }
    }

    fun restoreDefaultFishArtifact() {
        viewModelScope.launch {
            val fishMesh = defaultFishMesh ?: withContext(Dispatchers.Default) {
                StoneFishMeshBuilder.build().also { defaultFishMesh = it }
            }
            _customBitmap.value = null
            _meshData.value = fishMesh
            _uiState.update {
                it.copy(
                    isCustomArtifact = false,
                    customAnalysis = null,
                    meshStats = fishMesh.stats,
                    selectedHotspot = null,
                    exportMessage = "Kembali ke model artefak Ikan Batu Ukir"
                )
            }
            resetCamera()
        }
    }

    private fun decodeSafelyToBitmap(context: Context, uri: Uri): Pair<Bitmap, String>? {
        val resolver = context.contentResolver
        val rawName = queryDisplayName(context, uri)
            ?.substringBeforeLast('.')
            ?.trim()
            ?.take(28)
            ?.ifBlank { null }
            ?: "Objek Kustom"

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return null

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        val maxDim = 1024
        while (max(srcW / sampleSize, srcH / sampleSize) > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBmp = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val argbBmp = if (rawBmp.config == Bitmap.Config.ARGB_8888) {
            rawBmp
        } else {
            val copy = rawBmp.copy(Bitmap.Config.ARGB_8888, false)
            rawBmp.recycle()
            copy
        }
        return argbBmp to rawName
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun onRendererTelemetry(
        yawDeg: Float,
        pitchDeg: Float,
        distance: Float,
        projected: List<ProjectedHotspot>
    ) {
        _uiState.update {
            it.copy(
                currentYawDeg = yawDeg,
                currentPitchDeg = pitchDeg,
                currentZoom = distance,
                projectedHotspots = projected
            )
        }
    }

    fun clearExportMessage() {
        _uiState.update { it.copy(exportMessage = null) }
    }

    fun exportAndShareObj(context: Context) {
        val currentMesh = _meshData.value ?: return
        val isCustom = _uiState.value.isCustomArtifact
        val baseTitle = if (isCustom) cachedCustomName else "ikan_batu_ukir"
        val safeFileBase = baseTitle.lowercase().replace(Regex("[^a-z0-9_]+"), "_").ifBlank { "artefak" }

        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val outFile = File(exportDir, "${safeFileBase}_3d.obj")
                    outFile.writeText(StoneFishMeshBuilder.exportToWavefrontObj(currentMesh, baseTitle))
                    outFile
                }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "$baseTitle 3D (.OBJ Watertight Mesh)")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Mesh 3D \"$baseTitle\" (.OBJ, ${currentMesh.stats.triangleCount} segitiga) dibuat 100% offline dengan Artefak 3D."
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(shareIntent, "Bagikan / Simpan Model 3D (.OBJ)")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                _uiState.update {
                    it.copy(
                        exportMessage = "Mesh ${file.name} (${currentMesh.stats.triangleCount} segitiga) siap dibagikan!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(exportMessage = "Gagal mengekspor .OBJ: ${e.localizedMessage ?: "error"}")
                }
            }
        }
    }
}
