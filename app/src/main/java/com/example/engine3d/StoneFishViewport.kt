package com.example.engine3d

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.Hotspot3D
import com.example.model.LightingPreset
import com.example.model.ProjectedHotspot
import com.example.model.RenderMode
import com.example.viewmodel.StudioViewModel

@SuppressLint("ViewConstructor")
class InteractiveStoneFishGLView(
    context: Context,
    val renderer: StoneFishRenderer,
    private val onUserInteract: () -> Unit
) : GLSurfaceView(context) {

    private var prevX = 0f
    private var prevY = 0f
    private var isScaling = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                isScaling = true
                onUserInteract()
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                renderer.zoomBy(detector.scaleFactor)
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                isScaling = false
            }
        }
    )

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                prevX = event.x
                prevY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isScaling && event.pointerCount == 1) {
                    val dx = event.x - prevX
                    val dy = event.y - prevY
                    if (kotlin.math.abs(dx) > 1.5f || kotlin.math.abs(dy) > 1.5f) {
                        onUserInteract()
                        renderer.orbitBy(deltaYawDeg = -dx * 0.34f, deltaPitchDeg = dy * 0.28f)
                    }
                }
                prevX = event.x
                prevY = event.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return true
    }
}

@Composable
fun StoneFish3DViewport(
    meshData: StoneFishMeshBuilder.MeshData,
    customBitmap: Bitmap?,
    isCustomArtifact: Boolean,
    hotspots: List<Hotspot3D>,
    renderMode: RenderMode,
    lightingPreset: LightingPreset,
    autoRotate: Boolean,
    cameraCommand: StudioViewModel.CameraCommand?,
    onUserInteract: () -> Unit,
    onTelemetry: (Float, Float, Float, List<ProjectedHotspot>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Keep single GL renderer instance alive across mesh/texture swaps for seamless transitions
    val renderer = remember {
        StoneFishRenderer(
            context = context.applicationContext,
            initialMeshData = meshData,
            hotspots = hotspots,
            onCameraTelemetry = onTelemetry
        )
    }

    val glView = remember(renderer) {
        InteractiveStoneFishGLView(
            context = context,
            renderer = renderer,
            onUserInteract = onUserInteract
        )
    }

    LaunchedEffect(meshData, customBitmap, isCustomArtifact) {
        renderer.updateSceneContent(
            newMesh = meshData,
            customBitmap = customBitmap,
            isCustom = isCustomArtifact
        )
    }
    LaunchedEffect(renderMode) {
        renderer.renderMode = renderMode
    }
    LaunchedEffect(lightingPreset) {
        renderer.lightingPreset = lightingPreset
    }
    LaunchedEffect(autoRotate) {
        renderer.autoRotate = autoRotate
    }
    LaunchedEffect(cameraCommand?.id) {
        cameraCommand?.let { cmd ->
            renderer.animateCameraTo(
                yawDeg = cmd.yawDeg,
                pitchDeg = cmd.pitchDeg,
                distance = cmd.distance,
                focusX = cmd.targetX,
                focusY = cmd.targetY
            )
        }
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}
