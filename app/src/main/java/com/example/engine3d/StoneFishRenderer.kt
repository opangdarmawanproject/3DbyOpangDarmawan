package com.example.engine3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import com.example.R
import com.example.model.Hotspot3D
import com.example.model.LightingPreset
import com.example.model.ProjectedHotspot
import com.example.model.RenderMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class StoneFishRenderer(
    private val context: Context,
    initialMeshData: StoneFishMeshBuilder.MeshData,
    private val hotspots: List<Hotspot3D>,
    private val onCameraTelemetry: (yawDeg: Float, pitchDeg: Float, distance: Float, projected: List<ProjectedHotspot>) -> Unit
) : GLSurfaceView.Renderer {

    // Thread-safe camera & render parameters
    @Volatile var targetYawDeg: Float = 36f
    @Volatile var targetPitchDeg: Float = 16f
    @Volatile var targetDistance: Float = 2.65f
    @Volatile var targetFocusX: Float = 0f
    @Volatile var targetFocusY: Float = -0.05f

    @Volatile var autoRotate: Boolean = true
    @Volatile var renderMode: RenderMode = RenderMode.REALISTIC
    @Volatile var lightingPreset: LightingPreset = LightingPreset.MUSEUM_WARM
    @Volatile var isCustomArtifact: Boolean = false

    // Thread-safe pending mesh & texture updates (swapped cleanly on GL thread)
    private val sceneLock = Any()
    private var activeMeshData: StoneFishMeshBuilder.MeshData = initialMeshData
    private var pendingMeshData: StoneFishMeshBuilder.MeshData? = null
    private var activeCustomBitmap: Bitmap? = null
    private var pendingTextureUpdate: Boolean = false
    private var pendingCustomBitmap: Bitmap? = null

    private var currentYawDeg = 36f
    private var currentPitchDeg = 16f
    private var currentDistance = 2.65f
    private var currentFocusX = 0f
    private var currentFocusY = -0.05f

    private var viewportWidth = 1
    private var viewportHeight = 1
    private var lastFrameNanos = 0L
    private var lastTelemetryNanos = 0L

    private var mainProgram = 0
    private var wireProgram = 0
    private var textureId = 0

    private var vboId = 0
    private var iboTriId = 0
    private var iboWireId = 0

    private val modelMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val mvMatrix = FloatArray(16)

    // Uniform locations
    private var uMvpLoc = -1
    private var uModelLoc = -1
    private var uCamPosLoc = -1
    private var uTexLoc = -1
    private var uRenderModeLoc = -1
    private var uLightPresetLoc = -1
    private var uIsCustomLoc = -1

    private var uWireMvpLoc = -1

    fun updateSceneContent(
        newMesh: StoneFishMeshBuilder.MeshData,
        customBitmap: Bitmap?,
        isCustom: Boolean
    ) {
        synchronized(sceneLock) {
            if (newMesh !== activeMeshData) {
                pendingMeshData = newMesh
            }
            if (customBitmap !== activeCustomBitmap || isCustom != isCustomArtifact) {
                pendingCustomBitmap = customBitmap
                pendingTextureUpdate = true
            }
            isCustomArtifact = isCustom
        }
    }

    fun orbitBy(deltaYawDeg: Float, deltaPitchDeg: Float) {
        targetYawDeg += deltaYawDeg
        targetPitchDeg = (targetPitchDeg + deltaPitchDeg).coerceIn(-68f, 78f)
    }

    fun zoomBy(scaleFactor: Float) {
        targetDistance = (targetDistance / scaleFactor).coerceIn(1.15f, 4.4f)
    }

    fun animateCameraTo(yawDeg: Float, pitchDeg: Float, distance: Float, focusX: Float, focusY: Float) {
        val diff = ((yawDeg - currentYawDeg + 540f) % 360f) - 180f
        targetYawDeg = currentYawDeg + diff
        targetPitchDeg = pitchDeg.coerceIn(-68f, 78f)
        targetDistance = distance.coerceIn(1.15f, 4.4f)
        targetFocusX = focusX
        targetFocusY = focusY
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.043f, 0.055f, 0.071f, 1.0f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        mainProgram = createProgram(MAIN_VERTEX_SHADER, MAIN_FRAGMENT_SHADER)
        wireProgram = createProgram(WIRE_VERTEX_SHADER, WIRE_FRAGMENT_SHADER)

        uMvpLoc = GLES30.glGetUniformLocation(mainProgram, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(mainProgram, "uModel")
        uCamPosLoc = GLES30.glGetUniformLocation(mainProgram, "uCamPos")
        uTexLoc = GLES30.glGetUniformLocation(mainProgram, "uRefTex")
        uRenderModeLoc = GLES30.glGetUniformLocation(mainProgram, "uRenderMode")
        uLightPresetLoc = GLES30.glGetUniformLocation(mainProgram, "uLightPreset")
        uIsCustomLoc = GLES30.glGetUniformLocation(mainProgram, "uIsCustom")

        uWireMvpLoc = GLES30.glGetUniformLocation(wireProgram, "uMVP")

        val buffers = IntArray(3)
        GLES30.glGenBuffers(3, buffers, 0)
        vboId = buffers[0]
        iboTriId = buffers[1]
        iboWireId = buffers[2]

        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        textureId = texIds[0]

        val initialMesh: StoneFishMeshBuilder.MeshData
        val initialBmp: Bitmap?
        synchronized(sceneLock) {
            initialMesh = pendingMeshData ?: activeMeshData
            activeMeshData = initialMesh
            pendingMeshData = null
            initialBmp = if (pendingTextureUpdate) pendingCustomBitmap else activeCustomBitmap
            activeCustomBitmap = initialBmp
            pendingTextureUpdate = false
        }

        uploadMeshBuffers(initialMesh)
        uploadTexture(initialBmp)
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = width.coerceAtLeast(1)
        viewportHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
        val aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.1f, 25f)
    }

    override fun onDrawFrame(gl: GL10?) {
        // Apply any queued mesh/texture swaps cleanly on the GL thread
        var meshToUpload: StoneFishMeshBuilder.MeshData? = null
        var shouldUploadTex = false
        var bmpToUpload: Bitmap? = null
        synchronized(sceneLock) {
            if (pendingMeshData != null) {
                meshToUpload = pendingMeshData
                activeMeshData = pendingMeshData!!
                pendingMeshData = null
            }
            if (pendingTextureUpdate) {
                shouldUploadTex = true
                bmpToUpload = pendingCustomBitmap
                activeCustomBitmap = pendingCustomBitmap
                pendingTextureUpdate = false
            }
        }
        meshToUpload?.let { uploadMeshBuffers(it) }
        if (shouldUploadTex) {
            uploadTexture(bmpToUpload)
        }

        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        if (autoRotate) {
            targetYawDeg += 14f * dt
        }

        val lerpAlpha = (1f - kotlin.math.exp(-9.5f * dt)).coerceIn(0.05f, 1f)
        currentYawDeg += (targetYawDeg - currentYawDeg) * lerpAlpha
        currentPitchDeg += (targetPitchDeg - currentPitchDeg) * lerpAlpha
        currentDistance += (targetDistance - currentDistance) * lerpAlpha
        currentFocusX += (targetFocusX - currentFocusX) * lerpAlpha
        currentFocusY += (targetFocusY - currentFocusY) * lerpAlpha

        val yawRad = (currentYawDeg * PI / 180.0).toFloat()
        val pitchRad = (currentPitchDeg * PI / 180.0).toFloat()

        val camX = currentFocusX + currentDistance * cos(pitchRad) * sin(yawRad)
        val camY = currentFocusY + currentDistance * sin(pitchRad)
        val camZ = currentDistance * cos(pitchRad) * cos(yawRad)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            currentFocusX, currentFocusY, 0f,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(mvMatrix, 0, viewMatrix, 0, modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, mvMatrix, 0)

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        val stride = 10 * 4

        GLES30.glUseProgram(mainProgram)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform3f(uCamPosLoc, camX, camY, camZ)
        GLES30.glUniform1i(uRenderModeLoc, renderMode.id)
        GLES30.glUniform1i(uLightPresetLoc, lightingPreset.id)
        GLES30.glUniform1i(uIsCustomLoc, if (isCustomArtifact) 1 else 0)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(uTexLoc, 0)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 8 * 4)

        val currentMesh = activeMeshData
        if (renderMode == RenderMode.WIREFRAME) {
            GLES30.glEnable(GLES30.GL_POLYGON_OFFSET_FILL)
            GLES30.glPolygonOffset(1.2f, 1.2f)
        }
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboTriId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, currentMesh.triangleIndices.size, GLES30.GL_UNSIGNED_INT, 0)

        if (renderMode == RenderMode.WIREFRAME) {
            GLES30.glDisable(GLES30.GL_POLYGON_OFFSET_FILL)
            GLES30.glEnable(GLES30.GL_BLEND)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            GLES30.glUseProgram(wireProgram)
            GLES30.glUniformMatrix4fv(uWireMvpLoc, 1, false, mvpMatrix, 0)
            GLES30.glLineWidth(1.5f)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboWireId)
            GLES30.glDrawElements(GLES30.GL_LINES, currentMesh.wireframeIndices.size, GLES30.GL_UNSIGNED_INT, 0)
            GLES30.glDisable(GLES30.GL_BLEND)
        }

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)

        if (now - lastTelemetryNanos > 32_000_000L) {
            lastTelemetryNanos = now
            val projected = if (isCustomArtifact) emptyList() else projectHotspots(camX, camY, camZ)
            val normYaw = ((currentYawDeg % 360f) + 360f) % 360f
            onCameraTelemetry(normYaw, currentPitchDeg, currentDistance, projected)
        }
    }

    private fun projectHotspots(camX: Float, camY: Float, camZ: Float): List<ProjectedHotspot> {
        val inVec = FloatArray(4)
        val clipVec = FloatArray(4)
        return hotspots.map { hs ->
            inVec[0] = hs.worldX
            inVec[1] = hs.worldY
            inVec[2] = hs.worldZ
            inVec[3] = 1f
            Matrix.multiplyMV(clipVec, 0, mvpMatrix, 0, inVec, 0)
            val w = clipVec[3]
            if (w <= 0.05f) {
                ProjectedHotspot(hs, -1f, -1f, false, 1f)
            } else {
                val ndcX = clipVec[0] / w
                val ndcY = clipVec[1] / w
                val normX = (ndcX + 1f) * 0.5f
                val normY = (1f - ndcY) * 0.5f
                val inBounds = normX in 0.04f..0.96f && normY in 0.08f..0.88f
                val dx = camX - hs.worldX
                val dy = camY - hs.worldY
                val dz = camZ - hs.worldZ
                val dist = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
                ProjectedHotspot(
                    hotspot = hs,
                    normX = normX,
                    normY = normY,
                    isVisible = inBounds && abs(clipVec[2] / w) <= 1.0f,
                    depth = dist
                )
            }
        }
    }

    private fun uploadMeshBuffers(mesh: StoneFishMeshBuilder.MeshData) {
        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(mesh.vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(mesh.vertices)
        vBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        val tBuf: IntBuffer = ByteBuffer.allocateDirect(mesh.triangleIndices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asIntBuffer()
            .put(mesh.triangleIndices)
        tBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboTriId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, mesh.triangleIndices.size * 4, tBuf, GLES30.GL_STATIC_DRAW)

        val wBuf: IntBuffer = ByteBuffer.allocateDirect(mesh.wireframeIndices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asIntBuffer()
            .put(mesh.wireframeIndices)
        wBuf.position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboWireId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, mesh.wireframeIndices.size * 4, wBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    private fun uploadTexture(customBitmap: Bitmap?) {
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        if (customBitmap != null && !customBitmap.isRecycled) {
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, customBitmap, 0)
            GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        } else {
            val options = BitmapFactory.Options().apply { inScaled = false }
            val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.ref_stone_fish, options)
            if (bitmap != null) {
                GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
                GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
                bitmap.recycle()
            }
        }
    }

    private fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vs)
        GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val MAIN_VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aTexCoord;
            layout(location = 3) in vec2 aMeta;

            uniform mat4 uMVP;
            uniform mat4 uModel;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec2 vUv;
            out vec2 vMeta;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = mat3(uModel) * aNormal;
                vUv = aTexCoord;
                vMeta = aMeta;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val MAIN_FRAGMENT_SHADER = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec2 vUv;
            in vec2 vMeta;

            uniform vec3 uCamPos;
            uniform sampler2D uRefTex;
            uniform int uRenderMode;   // 0=Realistic, 1=Engraving/Relief, 2=Wireframe, 3=Clay
            uniform int uLightPreset;  // 0=MuseumWarm, 1=StudioNeutral, 2=RakingLight
            uniform int uIsCustom;     // 0=Default Stone Fish, 1=Custom Uploaded Image

            out vec4 fragColor;

            float hash31(vec3 p) {
                p = fract(p * vec3(443.897, 441.423, 437.195));
                p += dot(p, p.yzx + 19.19);
                return fract((p.x + p.y) * p.z);
            }

            float noise3(vec3 p) {
                vec3 i = floor(p);
                vec3 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(mix(hash31(i + vec3(0,0,0)), hash31(i + vec3(1,0,0)), f.x),
                        mix(hash31(i + vec3(0,1,0)), hash31(i + vec3(1,1,0)), f.x), f.y),
                    mix(mix(hash31(i + vec3(0,0,1)), hash31(i + vec3(1,0,1)), f.x),
                        mix(hash31(i + vec3(0,1,1)), hash31(i + vec3(1,1,1)), f.x), f.y),
                    f.z
                );
            }

            float fbm3(vec3 p) {
                float v = 0.0;
                float amp = 0.5;
                for (int i = 0; i < 4; i++) {
                    v += amp * noise3(p);
                    p = p * 2.13 + vec3(13.7, 7.1, 21.3);
                    amp *= 0.5;
                }
                return v;
            }

            void main() {
                float matId = vMeta.x;
                float faceMix = vMeta.y;
                vec3 N = normalize(vNormal);
                if (!gl_FrontFacing) N = -N;
                vec3 V = normalize(uCamPos - vWorldPos);

                // Museum turntable exhibition stage disc (matId == 4)
                if (matId > 3.5) {
                    float r = length(vWorldPos.xz);
                    float edgeFade = 1.0 - smoothstep(1.02, 1.28, r);
                    vec2 plCenter = (uIsCustom == 1) ? vec2(0.0, 0.0) : vec2(-0.11, 0.0);
                    vec2 plHalf = (uIsCustom == 1) ? vec2(0.42, 0.22) : vec2(0.28, 0.21);
                    vec2 plDelta = abs(vWorldPos.xz - plCenter) - plHalf;
                    float plDist = length(max(plDelta, 0.0));
                    float aoShadow = smoothstep(0.0, 0.36, plDist);
                    float ringOuter = smoothstep(0.012, 0.0, abs(r - 0.96)) * 0.22;
                    float ringInner = smoothstep(0.008, 0.0, abs(r - 0.56)) * 0.14;
                    float radialTick = smoothstep(0.985, 0.998, abs(cos(atan(vWorldPos.z, vWorldPos.x) * 18.0)))
                                     * smoothstep(0.05, 0.0, abs(r - 0.90)) * 0.20;
                    vec3 discCol = vec3(0.075, 0.092, 0.112) * (0.35 + 0.65 * aoShadow);
                    discCol += vec3(0.85, 0.66, 0.42) * (ringOuter + ringInner + radialTick);
                    discCol = mix(vec3(0.043, 0.055, 0.071), discCol, edgeFade);
                    fragColor = vec4(discCol, 1.0);
                    return;
                }

                vec4 texSample = texture(uRefTex, vUv);
                float lum = dot(texSample.rgb, vec3(0.299, 0.587, 0.114));
                float grainCoarse = fbm3(vWorldPos * 8.5);
                float grainFine = fbm3(vWorldPos * 28.0);

                vec3 texL = texture(uRefTex, vUv + vec2(0.0028, 0.0)).rgb;
                vec3 texD = texture(uRefTex, vUv + vec2(0.0, 0.0028)).rgb;
                float lumL = dot(texL, vec3(0.299, 0.587, 0.114));
                float lumD = dot(texD, vec3(0.299, 0.587, 0.114));

                vec3 albedo;
                float roughness = 0.42;
                float metallic = 0.03;
                float engravingMask = 0.0;

                if (uIsCustom == 1) {
                    // Universal custom uploaded image PBR shading
                    vec3 photoAlbedo = pow(clamp(texSample.rgb, 0.0, 1.0), vec3(1.04)) * 0.96;
                    // On curved chamfer side rims, softly attenuate brightness & add subtle organic grain
                    float rimMix = smoothstep(0.15, 0.65, abs(N.z)) * faceMix;
                    vec3 sideCol = photoAlbedo * (0.82 + 0.14 * grainFine);
                    albedo = mix(sideCol, photoAlbedo, rimMix);

                    // Analytical micro-relief bump from local image luminance gradient
                    float edgeStrength = abs(lum - lumL) + abs(lum - lumD);
                    engravingMask = smoothstep(0.03, 0.16, edgeStrength);
                    float dHdx = (lumL - lum) * 3.4 * rimMix + (grainFine - 0.5) * 0.12;
                    float dHdy = (lumD - lum) * 3.4 * rimMix + (grainCoarse - 0.5) * 0.12;
                    N = normalize(N + vec3(-dHdx, dHdy, 0.0) * 0.36);
                    roughness = mix(0.54, 0.36, rimMix);
                } else {
                    // Default bespoke carved stone fish shader
                    float speckles = smoothstep(0.68, 0.80, noise3(vWorldPos * 55.0));
                    float patinaZone = smoothstep(0.18, 0.68, vWorldPos.x * 0.65 + vWorldPos.y * 0.95 + 0.20);
                    vec3 coolSoapstone = mix(vec3(0.32, 0.36, 0.40), vec3(0.50, 0.54, 0.57), grainCoarse);
                    vec3 warmPatina = mix(vec3(0.54, 0.50, 0.46), vec3(0.68, 0.63, 0.57), grainFine);
                    vec3 procStone = mix(coolSoapstone, warmPatina, patinaZone * 0.82);
                    procStone *= (0.90 + 0.16 * grainFine);
                    procStone = mix(procStone, vec3(0.18, 0.20, 0.22), speckles * 0.38);

                    albedo = procStone;
                    roughness = mix(0.32, 0.62, patinaZone);
                    metallic = 0.02;

                    if (matId < 0.5) {
                        float isBgHalo = smoothstep(0.90, 0.97, lum) * (1.0 - smoothstep(0.02, 0.08, abs(N.z)));
                        float photoBlend = smoothstep(0.22, 0.72, abs(N.z)) * faceMix * (1.0 - isBgHalo) * texSample.a;
                        float localContrast = max(0.0, lum - 0.5 * (lumL + lumD));
                        engravingMask = smoothstep(0.035, 0.11, localContrast) * smoothstep(0.56, 0.74, lum) * photoBlend;

                        vec3 photoAlbedo = pow(clamp(texSample.rgb, 0.0, 1.0), vec3(1.06)) * 0.94;
                        albedo = mix(procStone, photoAlbedo, photoBlend);

                        float dHdx = (lumL - lum) * 3.8 * photoBlend + (grainFine - 0.5) * 0.22;
                        float dHdy = (lumD - lum) * 3.8 * photoBlend + (grainCoarse - 0.5) * 0.22;
                        N = normalize(N + vec3(-dHdx, dHdy, 0.0) * 0.35);
                        roughness = mix(roughness, 0.78, engravingMask);
                    } else if (matId < 1.5) {
                        vec3 innerStone = mix(vec3(0.52, 0.51, 0.49), vec3(0.70, 0.68, 0.64), grainCoarse);
                        float tunnelAO = 0.62 + 0.38 * abs(vWorldPos.z / 0.14);
                        albedo = innerStone * clamp(tunnelAO, 0.55, 1.0);
                        roughness = 0.76;
                        N = normalize(N + vec3(grainFine - 0.5) * 0.18);
                    } else if (matId < 2.5) {
                        float brush = noise3(vec3(vWorldPos.x * 12.0, vWorldPos.y * 140.0, vWorldPos.z * 12.0));
                        albedo = mix(vec3(0.62, 0.64, 0.67), vec3(0.82, 0.84, 0.86), brush);
                        roughness = 0.24;
                        metallic = 0.88;
                    } else {
                        vec3 rawGranite = mix(vec3(0.36, 0.38, 0.41), vec3(0.56, 0.57, 0.59), grainCoarse);
                        float veinBand = smoothstep(0.045, 0.012, abs(vWorldPos.y - (-0.575) + 0.014 * sin(vWorldPos.x * 16.0)));
                        rawGranite = mix(rawGranite, vec3(0.76, 0.72, 0.64), veinBand * 0.68 * (1.0 - abs(N.y)));
                        rawGranite = mix(rawGranite, vec3(0.72, 0.72, 0.71), smoothstep(0.5, 0.9, N.y) * 0.65);

                        float photoMixPlinth = smoothstep(0.6, 0.95, abs(N.z)) * faceMix * texSample.a;
                        albedo = mix(rawGranite, texSample.rgb * 0.92, photoMixPlinth * 0.85);
                        roughness = 0.84;
                        N = normalize(N + vec3(grainFine - 0.5, grainCoarse - 0.5, grainFine - 0.5) * 0.28);
                    }
                }

                // Render inspection modes
                if (uRenderMode == 1) {
                    vec3 darkSlate = vec3(0.14, 0.17, 0.21);
                    vec3 glowBone = vec3(0.96, 0.83, 0.56);
                    albedo = mix(darkSlate, glowBone, clamp(engravingMask * 1.65, 0.0, 1.0));
                    if (uIsCustom == 0 && matId > 0.5 && matId < 1.5) albedo = vec3(0.36, 0.76, 0.72);
                    roughness = 0.50;
                    metallic = 0.05;
                } else if (uRenderMode == 2) {
                    albedo = vec3(0.11, 0.14, 0.18);
                    roughness = 0.62;
                    metallic = 0.05;
                } else if (uRenderMode == 3) {
                    albedo = (uIsCustom == 0 && matId > 2.5) ? vec3(0.55, 0.50, 0.45) : vec3(0.74, 0.52, 0.41);
                    roughness = 0.46;
                    metallic = 0.02;
                }

                // Museum 3-point lighting presets
                vec3 keyDir; vec3 keyCol;
                vec3 fillDir; vec3 fillCol;
                vec3 rimDir; vec3 rimCol;
                vec3 ambientCol;

                if (uLightPreset == 0) {
                    keyDir = normalize(vec3(0.55, 0.75, 0.72));
                    keyCol = vec3(1.12, 1.04, 0.94);
                    fillDir = normalize(vec3(-0.75, 0.25, 0.55));
                    fillCol = vec3(0.34, 0.42, 0.52);
                    rimDir = normalize(vec3(-0.30, 0.55, -0.85));
                    rimCol = vec3(0.76, 0.62, 0.44);
                    ambientCol = vec3(0.26, 0.27, 0.30);
                } else if (uLightPreset == 1) {
                    keyDir = normalize(vec3(0.35, 0.65, 0.85));
                    keyCol = vec3(1.06, 1.06, 1.08);
                    fillDir = normalize(vec3(-0.65, 0.35, 0.60));
                    fillCol = vec3(0.46, 0.48, 0.50);
                    rimDir = normalize(vec3(0.10, 0.55, -0.85));
                    rimCol = vec3(0.54, 0.58, 0.64);
                    ambientCol = vec3(0.34, 0.35, 0.36);
                } else {
                    keyDir = normalize(vec3(0.94, 0.28, 0.20));
                    keyCol = vec3(1.28, 1.12, 0.92);
                    fillDir = normalize(vec3(-0.85, -0.15, 0.45));
                    fillCol = vec3(0.20, 0.28, 0.38);
                    rimDir = normalize(vec3(-0.45, 0.65, -0.62));
                    rimCol = vec3(0.88, 0.72, 0.50);
                    ambientCol = vec3(0.16, 0.18, 0.21);
                }

                float diffKey = max(dot(N, keyDir), 0.0);
                float diffFill = max(dot(N, fillDir), 0.0);
                float diffRim = max(dot(N, rimDir), 0.0);

                vec3 Hkey = normalize(keyDir + V);
                vec3 Hrim = normalize(rimDir + V);
                float shininess = mix(96.0, 10.0, roughness);
                float specKey = pow(max(dot(N, Hkey), 0.0), shininess) * mix(0.36, 1.0, metallic) * (1.0 - roughness * 0.65);
                float specRim = pow(max(dot(N, Hrim), 0.0), shininess * 0.7) * 0.28;

                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.2);
                vec3 diffuseTerm = albedo * (1.0 - metallic * 0.65) * (ambientCol + keyCol * diffKey + fillCol * diffFill + rimCol * diffRim * 0.45);
                vec3 specTint = mix(vec3(1.0), albedo, metallic);
                vec3 specTerm = specTint * (keyCol * specKey + rimCol * specRim) + rimCol * fresnel * (0.15 + 0.14 * (1.0 - roughness));

                vec3 color = diffuseTerm + specTerm;
                color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
                color = pow(clamp(color, 0.0, 1.0), vec3(1.0 / 2.15));

                fragColor = vec4(color, 1.0);
            }
        """

        private const val WIRE_VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            uniform mat4 uMVP;
            void main() {
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val WIRE_FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(0.369, 0.761, 0.718, 0.62);
            }
        """
    }
}
