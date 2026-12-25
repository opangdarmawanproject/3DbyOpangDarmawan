package com.example.model

enum class StudioTab(val route: String) {
    EXPLORE_3D("explore_3d"),
    ANALYSIS("artifact_analysis"),
    WORKFLOW("multi_ai_workflow")
}

enum class RenderMode(val id: Int, val label: String, val shortDesc: String) {
    REALISTIC(0, "Realistis", "Tekstur asli + pencahayaan PBR galeri"),
    ENGRAVING(1, "Ukiran / Relief", "Sorotan kontras detail & kontur"),
    WIREFRAME(2, "Wireframe", "Topologi poligon & aliran mesh 3D"),
    CLAY(3, "Clay Sculpt", "Bentuk volume murni ala ZBrush clay")
}

enum class LightingPreset(val id: Int, val label: String) {
    MUSEUM_WARM(0, "Galeri Hangat"),
    STUDIO_NEUTRAL(1, "Studio Netral"),
    RAKING_LIGHT(2, "Cahaya Samping")
}

enum class SculptProfile(val label: String, val desc: String) {
    SCULPT_ORGANIC("Pahatan", "Volume melengkung organik mengikuti siluet"),
    PLUMP_STATUE("Patung Bulat", "Volume 3D lebih tebal & membulat penuh"),
    RELIEF_SLAB("Plakat Relief", "Lempeng rata dengan relief timbul dari foto")
}

enum class CameraPreset(
    val id: String,
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val targetX: Float = 0f,
    val targetY: Float = -0.05f
) {
    PROFILE_FRONT("front", "Profil Depan", 8f, 6f, 2.75f, 0f, -0.06f),
    THREE_QUARTER("three_quarter", "Sudut 3/4", 36f, 16f, 2.65f, 0f, -0.05f),
    PIERCED_EYE("eye", "Detail Dekat", 26f, 8f, 1.38f, 0.28f, 0.03f),
    PROFILE_BACK("back", "Sisi Belakang", 174f, 8f, 2.75f, 0f, -0.06f),
    DORSAL_TOP("top", "Tampak Atas", 14f, 62f, 2.65f, 0f, 0.0f),
    PLINTH_MOUNT("plinth", "Bagian Bawah", -22f, 12f, 1.72f, -0.11f, -0.45f)
}

data class Hotspot3D(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val focusYawDeg: Float,
    val focusPitchDeg: Float,
    val focusDistance: Float,
    val focusTargetX: Float,
    val focusTargetY: Float,
    val badgeCode: String
)

data class ProjectedHotspot(
    val hotspot: Hotspot3D,
    val normX: Float,
    val normY: Float,
    val isVisible: Boolean,
    val depth: Float
)

data class MeshStats(
    val vertexCount: Int,
    val triangleCount: Int,
    val eyeTunnelSegments: Int,
    val aspectRatio: Float
)

data class CustomImageAnalysis(
    val displayName: String,
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float,
    val foregroundCoveragePct: Int,
    val detectedHoles: Int,
    val backgroundModeLabel: String,
    val dominantColorsArgb: List<Int>,
    val avgBrightnessPct: Int,
    val contrastScoreLabel: String
)

data class AnalysisMetric(
    val label: String,
    val value: String,
    val detail: String
)

data class AnalysisCardData(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val keyPoints: List<String>
)

data class WorkflowStage(
    val stepNumber: Int,
    val phaseTitle: String,
    val aiStack: List<String>,
    val objective: String,
    val technicalSteps: List<String>,
    val outputFormat: String,
    val promptTitle: String,
    val promptTemplate: String
)

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.EXPLORE_3D,
    val renderMode: RenderMode = RenderMode.REALISTIC,
    val lightingPreset: LightingPreset = LightingPreset.MUSEUM_WARM,
    val activeCameraPreset: CameraPreset = CameraPreset.THREE_QUARTER,
    val autoRotate: Boolean = true,
    val showHotspots: Boolean = true,
    val showReferenceOverlay: Boolean = false,
    val selectedHotspot: Hotspot3D? = null,
    val projectedHotspots: List<ProjectedHotspot> = emptyList(),
    val meshStats: MeshStats = MeshStats(0, 0, 32, 1.71f),
    val currentYawDeg: Float = 36f,
    val currentPitchDeg: Float = 16f,
    val currentZoom: Float = 2.65f,
    val isCustomArtifact: Boolean = false,
    val isProcessingUpload: Boolean = false,
    val sculptProfile: SculptProfile = SculptProfile.SCULPT_ORGANIC,
    val depthMultiplier: Float = 1.0f,
    val autoCutoutEnabled: Boolean = true,
    val customAnalysis: CustomImageAnalysis? = null,
    val exportMessage: String? = null
)
