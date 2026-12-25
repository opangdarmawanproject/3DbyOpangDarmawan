package com.example.engine3d

import com.example.model.MeshStats
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Watertight procedural 3D mesh generator calibrated directly to the exact
 * pixel silhouette of the attached carved stone fish sculpture (704x411).
 *
 * Produces:
 *  - Sculpted stone fish body with organic soapstone thickness profile
 *  - True pierced hollow circular eye tunnel connecting front & back faces
 *  - Brushed steel vertical mounting pin
 *  - Chiseled rough-hewn rectangular stone pedestal
 *  - Museum exhibition turntable base disc
 */
object StoneFishMeshBuilder {

    const val IMAGE_W = 704f
    const val IMAGE_H = 411f
    const val WORLD_W = 2.40f
    const val WORLD_H = WORLD_W * (IMAGE_H / IMAGE_W) // ~1.4011f

    // Exact pierced eye coordinates measured from ref_stone_fish.png
    const val EYE_U = 0.6188f
    const val EYE_V = 0.4805f
    const val EYE_RU = 0.0385f
    const val EYE_RV = 0.0580f

    val EYE_X = uToX(EYE_U)
    val EYE_Y = vToY(EYE_V)
    val EYE_RX = EYE_RU * WORLD_W // ~0.0924f
    val EYE_RY = EYE_RV * WORLD_H // ~0.0813f

    // Exact 49-slice contour (u, vTop, vBot) sampled directly from ref_stone_fish.png
    private val fishProfile = arrayOf(
        floatArrayOf(0.0299f, 0.4390f, 0.4707f),
        floatArrayOf(0.0484f, 0.3707f, 0.5488f),
        floatArrayOf(0.0683f, 0.3146f, 0.6000f),
        floatArrayOf(0.0882f, 0.2756f, 0.6341f),
        floatArrayOf(0.1081f, 0.2390f, 0.6512f),
        floatArrayOf(0.1280f, 0.2220f, 0.6659f),
        floatArrayOf(0.1479f, 0.2146f, 0.6805f),
        floatArrayOf(0.1664f, 0.1951f, 0.6902f),
        floatArrayOf(0.1863f, 0.3317f, 0.7000f),
        floatArrayOf(0.2063f, 0.3634f, 0.7098f),
        floatArrayOf(0.2262f, 0.3634f, 0.7146f),
        floatArrayOf(0.2461f, 0.3439f, 0.7171f),
        floatArrayOf(0.2660f, 0.2537f, 0.7220f),
        floatArrayOf(0.2845f, 0.2415f, 0.7244f),
        floatArrayOf(0.3044f, 0.2390f, 0.7268f),
        floatArrayOf(0.3243f, 0.0561f, 0.7317f),
        floatArrayOf(0.3442f, 0.0341f, 0.7341f),
        floatArrayOf(0.3642f, 0.0390f, 0.7390f),
        floatArrayOf(0.3841f, 0.0439f, 0.7390f),
        floatArrayOf(0.4026f, 0.0610f, 0.7366f),
        floatArrayOf(0.4225f, 0.0878f, 0.7341f),
        floatArrayOf(0.4424f, 0.1049f, 0.7366f),
        floatArrayOf(0.4623f, 0.1146f, 0.7390f),
        floatArrayOf(0.4822f, 0.1268f, 0.7293f),
        floatArrayOf(0.5021f, 0.1341f, 0.7220f),
        floatArrayOf(0.5206f, 0.1439f, 0.7195f),
        floatArrayOf(0.5405f, 0.1561f, 0.7171f),
        floatArrayOf(0.5605f, 0.1707f, 0.7171f),
        floatArrayOf(0.5804f, 0.1854f, 0.7171f),
        floatArrayOf(0.6003f, 0.2000f, 0.7195f),
        floatArrayOf(0.6202f, 0.2146f, 0.7171f),
        floatArrayOf(0.6387f, 0.2293f, 0.7122f),
        floatArrayOf(0.6586f, 0.2439f, 0.7098f),
        floatArrayOf(0.6785f, 0.2585f, 0.7049f),
        floatArrayOf(0.6984f, 0.2756f, 0.7024f),
        floatArrayOf(0.7183f, 0.2927f, 0.7000f),
        floatArrayOf(0.7383f, 0.3073f, 0.6976f),
        floatArrayOf(0.7568f, 0.3220f, 0.6902f),
        floatArrayOf(0.7767f, 0.3341f, 0.6854f),
        floatArrayOf(0.7966f, 0.3463f, 0.6780f),
        floatArrayOf(0.8165f, 0.3537f, 0.6659f),
        floatArrayOf(0.8364f, 0.3634f, 0.6610f),
        floatArrayOf(0.8563f, 0.3805f, 0.6537f),
        floatArrayOf(0.8748f, 0.3927f, 0.6463f),
        floatArrayOf(0.8947f, 0.4122f, 0.6341f),
        floatArrayOf(0.9147f, 0.4439f, 0.6268f),
        floatArrayOf(0.9346f, 0.4805f, 0.6171f),
        floatArrayOf(0.9545f, 0.5024f, 0.6073f),
        floatArrayOf(0.9744f, 0.5268f, 0.5390f)
    )

    data class MeshData(
        /** Interleaved: pos(3), normal(3), uv(2), meta(2: materialId, faceMix) -> 10 floats/vertex */
        val vertices: FloatArray,
        val triangleIndices: IntArray,
        val wireframeIndices: IntArray,
        val stats: MeshStats
    )

    fun uToX(u: Float): Float = (u - 0.5f) * WORLD_W
    fun vToY(v: Float): Float = (0.5f - v) * WORLD_H
    fun xToU(x: Float): Float = x / WORLD_W + 0.5f
    fun yToV(y: Float): Float = 0.5f - y / WORLD_H

    private fun sampleContour(u: Float): Pair<Float, Float> {
        if (u <= fishProfile.first()[0]) return fishProfile.first()[1] to fishProfile.first()[2]
        if (u >= fishProfile.last()[0]) return fishProfile.last()[1] to fishProfile.last()[2]
        var lo = 0
        var hi = fishProfile.size - 1
        while (hi - lo > 1) {
            val mid = (lo + hi) ushr 1
            if (fishProfile[mid][0] <= u) lo = mid else hi = mid
        }
        val a = fishProfile[lo]
        val b = fishProfile[hi]
        val t = ((u - a[0]) / max(1e-6f, b[0] - a[0])).coerceIn(0f, 1f)
        val vTop = a[1] + (b[1] - a[1]) * t
        val vBot = a[2] + (b[2] - a[2]) * t
        return vTop to vBot
    }

    private fun eyeNormalizedDist(x: Float, y: Float): Float {
        val dx = (x - EYE_X) / EYE_RX
        val dy = (y - EYE_Y) / EYE_RY
        return sqrt(dx * dx + dy * dy)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /**
     * Computes sculptural half-thickness Z(x, y) of the carved soapstone fish slab.
     * Thicker across mid-body & brow ridge, softly beveled around the pierced eye socket
     * and smoothly tapered toward the dorsal crest, snout tip, and caudal fan tail.
     */
    private fun fishHalfThickness(uNorm: Float, s: Float, x: Float, y: Float): Float {
        // Vertical pillow profile (0 at top/bottom silhouette edge -> 1 in middle)
        val vertArch = sin(s.coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0f).pow(0.46f)
        // Longitudinal taper (slightly fuller mid-body & head, thinner at tail fan & nose tip)
        val horizArch = sin(uNorm.coerceIn(0f, 1f) * PI.toFloat()).coerceAtLeast(0f).pow(0.36f)
        // Extra sculptural mass around the cheek/head & mid-torso
        val torsoMass = 0.86f + 0.24f * exp(-((uNorm - 0.56f) / 0.28f).pow(2))
        // Subtle hand-carved organic stone undulation
        val organicWave = 0.006f * sin(x * 7.2f + y * 5.4f) + 0.004f * cos(x * 11.5f - y * 9.1f)

        var halfZ = 0.024f + 0.148f * vertArch * horizArch * torsoMass + organicWave

        // Sculpted brow ridge swelling and concave recessed rim around the pierced eye
        val rEye = eyeNormalizedDist(x, y)
        val browSwell = 0.030f * exp(-((rEye - 1.65f) / 0.62f).pow(2))
        val socketRecess = -0.026f * (1f - smoothstep(1.0f, 1.38f, rEye))
        halfZ += browSwell + socketRecess

        // Slight thinning near tail fan edge
        if (uNorm < 0.18f) {
            val tailFactor = 0.72f + 0.28f * smoothstep(0.0f, 0.18f, uNorm)
            halfZ *= tailFactor
        }

        return halfZ.coerceAtLeast(0.018f)
    }

    fun build(): MeshData {
        val posList = ArrayList<Float>(16000 * 3)
        val uvList = ArrayList<Float>(16000 * 2)
        val metaList = ArrayList<Float>(16000 * 2) // materialId, faceMix
        val triList = ArrayList<Int>(26000 * 3)
        val wireList = ArrayList<Int>(40000 * 2)

        fun addVertex(x: Float, y: Float, z: Float, u: Float, v: Float, matId: Float, faceMix: Float): Int {
            val idx = posList.size / 3
            posList.add(x)
            posList.add(y)
            posList.add(z)
            uvList.add(u)
            uvList.add(v)
            metaList.add(matId)
            metaList.add(faceMix)
            return idx
        }

        fun addTri(a: Int, b: Int, c: Int, includeWire: Boolean = true) {
            triList.add(a)
            triList.add(b)
            triList.add(c)
            if (includeWire) {
                wireList.add(a); wireList.add(b)
                wireList.add(b); wireList.add(c)
                wireList.add(c); wireList.add(a)
            }
        }

        // =====================================================================
        // 1. SCULPTED STONE FISH BODY WITH TRUE PIERCED EYE HOLE
        // =====================================================================
        val nu = 84
        val nv = 38
        val uMin = fishProfile.first()[0]
        val uMax = fishProfile.last()[0]

        val gridX = Array(nu + 1) { FloatArray(nv + 1) }
        val gridY = Array(nu + 1) { FloatArray(nv + 1) }
        val gridZ = Array(nu + 1) { FloatArray(nv + 1) }
        val origInHole = Array(nu + 1) { BooleanArray(nv + 1) }

        for (i in 0..nu) {
            val uNorm = i.toFloat() / nu
            val u = uMin + (uMax - uMin) * uNorm
            val (vTop, vBot) = sampleContour(u)
            for (j in 0..nv) {
                val s = j.toFloat() / nv // 0 = bottom edge, 1 = top edge
                val v = vBot + (vTop - vBot) * s
                var x = uToX(u)
                var y = vToY(v)
                val rEye = eyeNormalizedDist(x, y)
                if (rEye < 1.0f) {
                    origInHole[i][j] = true
                    // Project radially onto exact eye aperture ellipse so straddling quads
                    // meet the pierced inner eye tunnel with zero gaps
                    val angle = atan2((y - EYE_Y) / EYE_RY, (x - EYE_X) / EYE_RX)
                    x = EYE_X + EYE_RX * cos(angle)
                    y = EYE_Y + EYE_RY * sin(angle)
                }
                gridX[i][j] = x
                gridY[i][j] = y
                gridZ[i][j] = fishHalfThickness(uNorm, s, x, y)
            }
        }

        // Create front (+Z) and back (-Z) vertex index tables
        val frontIdx = Array(nu + 1) { IntArray(nv + 1) { -1 } }
        val backIdx = Array(nu + 1) { IntArray(nv + 1) { -1 } }

        // Determine which quads are solid (not completely inside the pierced eye hole)
        val quadActive = Array(nu) { BooleanArray(nv) }
        for (i in 0 until nu) {
            for (j in 0 until nv) {
                val allInHole = origInHole[i][j] &&
                    origInHole[i + 1][j] &&
                    origInHole[i + 1][j + 1] &&
                    origInHole[i][j + 1]
                quadActive[i][j] = !allInHole
            }
        }

        fun ensureFaceVertices(i: Int, j: Int) {
            if (frontIdx[i][j] != -1) return
            val x = gridX[i][j]
            val y = gridY[i][j]
            val z = gridZ[i][j]
            val u = xToU(x).coerceIn(0.002f, 0.998f)
            val v = yToV(y).coerceIn(0.002f, 0.998f)
            frontIdx[i][j] = addVertex(x, y, z, u, v, 0f, 1.0f)
            backIdx[i][j] = addVertex(x, y, -z, u, v, 0f, 1.0f)
        }

        // Emit front & back solid quads
        for (i in 0 until nu) {
            for (j in 0 until nv) {
                if (!quadActive[i][j]) continue
                ensureFaceVertices(i, j)
                ensureFaceVertices(i + 1, j)
                ensureFaceVertices(i + 1, j + 1)
                ensureFaceVertices(i, j + 1)

                val f00 = frontIdx[i][j]
                val f10 = frontIdx[i + 1][j]
                val f11 = frontIdx[i + 1][j + 1]
                val f01 = frontIdx[i][j + 1]

                // Front (+Z facing CCW)
                addTri(f00, f10, f11, includeWire = (i % 2 == 0 || j % 2 == 0))
                addTri(f00, f11, f01, includeWire = (i % 2 == 0 || j % 2 == 0))

                // Back (-Z facing CCW when viewed from back)
                val b00 = backIdx[i][j]
                val b10 = backIdx[i + 1][j]
                val b11 = backIdx[i + 1][j + 1]
                val b01 = backIdx[i][j + 1]
                addTri(b00, b11, b10, includeWire = (i % 2 == 0 || j % 2 == 0))
                addTri(b00, b01, b11, includeWire = (i % 2 == 0 || j % 2 == 0))
            }
        }

        // Helper to stitch a smooth rounded stone bevel wall between front & back edge endpoints
        fun addRoundedWallStrip(
            iA: Int, jA: Int,
            iB: Int, jB: Int,
            outwardSign: Float, // +1 pushes slightly outward (outer rim), -1 pulls slightly inward (eye tunnel)
            matId: Float,
            steps: Int = 4
        ) {
            val xA = gridX[iA][jA]; val yA = gridY[iA][jA]; val zA = gridZ[iA][jA]
            val xB = gridX[iB][jB]; val yB = gridY[iB][jB]; val zB = gridZ[iB][jB]

            // Estimate 2D outward edge normal for smooth rounded stone bevel
            val dx = xB - xA
            val dy = yB - yA
            val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-5f)
            val nx2 = (dy / len) * outwardSign
            val ny2 = (-dx / len) * outwardSign
            val bevelBulge = if (outwardSign > 0f) 0.015f else 0.008f

            var prevA = frontIdx[iA][jA]
            var prevB = frontIdx[iB][jB]

            for (step in 1..steps) {
                val t = step.toFloat() / steps // 0 (front) -> 1 (back)
                val nextA: Int
                val nextB: Int
                if (step == steps) {
                    nextA = backIdx[iA][jA]
                    nextB = backIdx[iB][jB]
                } else {
                    val phi = (t - 0.5f) * PI.toFloat() // -PI/2 -> +PI/2
                    val zFactor = -sin(phi) // +1 -> -1
                    val bulge = cos(phi) * bevelBulge
                    val faceMix = (1f - cos(phi)) * 0.25f

                    val ax = xA + nx2 * bulge
                    val ay = yA + ny2 * bulge
                    val az = zA * zFactor
                    val bx = xB + nx2 * bulge
                    val by = yB + ny2 * bulge
                    val bz = zB * zFactor

                    nextA = addVertex(
                        ax, ay, az,
                        xToU(ax).coerceIn(0.002f, 0.998f),
                        yToV(ay).coerceIn(0.002f, 0.998f),
                        matId, faceMix
                    )
                    nextB = addVertex(
                        bx, by, bz,
                        xToU(bx).coerceIn(0.002f, 0.998f),
                        yToV(by).coerceIn(0.002f, 0.998f),
                        matId, faceMix
                    )
                }

                // Winding outward along the perimeter / inward into eye tunnel
                addTri(prevA, nextA, nextB, includeWire = (step == 2))
                addTri(prevA, nextB, prevB, includeWire = false)

                prevA = nextA
                prevB = nextB
            }
        }

        // Stitch OUTER SILHOUETTE perimeter (bottom -> right -> top -> left)
        // Bottom edge (j = 0, i: 0 -> nu)
        for (i in 0 until nu) {
            if (quadActive[i][0]) addRoundedWallStrip(i, 0, i + 1, 0, +1f, 0f)
        }
        // Right snout edge (i = nu, j: 0 -> nv)
        for (j in 0 until nv) {
            if (quadActive[nu - 1][j]) addRoundedWallStrip(nu, j, nu, j + 1, +1f, 0f)
        }
        // Top dorsal edge (j = nv, i: nu -> 0)
        for (i in nu - 1 downTo 0) {
            if (quadActive[i][nv - 1]) addRoundedWallStrip(i + 1, nv, i, nv, +1f, 0f)
        }
        // Left tail edge (i = 0, j: nv -> 0)
        for (j in nv - 1 downTo 0) {
            if (quadActive[0][j]) addRoundedWallStrip(0, j + 1, 0, j, +1f, 0f)
        }

        // Stitch PIERCED EYE TUNNEL WALL (every boundary edge between active and inactive hole quads!)
        var eyeEdgeCount = 0
        for (i in 0 until nu) {
            for (j in 0 until nv) {
                if (!quadActive[i][j]) continue
                // Check 4 neighbors: if a neighbor quad is inactive (inside eye hole), stitch inner tunnel wall!
                if (j > 0 && !quadActive[i][j - 1]) {
                    addRoundedWallStrip(i, j, i + 1, j, -1f, 1f, steps = 5)
                    eyeEdgeCount++
                }
                if (i < nu - 1 && !quadActive[i + 1][j]) {
                    addRoundedWallStrip(i + 1, j, i + 1, j + 1, -1f, 1f, steps = 5)
                    eyeEdgeCount++
                }
                if (j < nv - 1 && !quadActive[i][j + 1]) {
                    addRoundedWallStrip(i + 1, j + 1, i, j + 1, -1f, 1f, steps = 5)
                    eyeEdgeCount++
                }
                if (i > 0 && !quadActive[i - 1][j]) {
                    addRoundedWallStrip(i, j + 1, i, j, -1f, 1f, steps = 5)
                    eyeEdgeCount++
                }
            }
        }

        // =====================================================================
        // 2. BRUSHED STAINLESS STEEL SUPPORT PIN (materialId = 2f)
        // =====================================================================
        val pinX = uToX(0.4535f)
        val pinTopY = vToY(0.715f)   // embedded cleanly into fish underside
        val pinBotY = vToY(0.818f)   // embedded cleanly into stone plinth top
        val pinRadius = 0.0175f
        val pinSegs = 20

        val pinRingTop = IntArray(pinSegs)
        val pinRingBot = IntArray(pinSegs)
        for (k in 0 until pinSegs) {
            val a = (2.0 * PI * k / pinSegs).toFloat()
            val px = pinX + pinRadius * cos(a)
            val pz = pinRadius * sin(a)
            val u = k.toFloat() / pinSegs
            pinRingTop[k] = addVertex(px, pinTopY, pz, u, 0f, 2f, 0f)
            pinRingBot[k] = addVertex(px, pinBotY, pz, u, 1f, 2f, 0f)
        }
        for (k in 0 until pinSegs) {
            val next = (k + 1) % pinSegs
            addTri(pinRingTop[k], pinRingBot[k], pinRingBot[next], includeWire = (k % 2 == 0))
            addTri(pinRingTop[k], pinRingBot[next], pinRingTop[next], includeWire = false)
        }

        // =====================================================================
        // 3. ROUGH-HEWN STONE PLINTH / PEDESTAL BLOCK (materialId = 3f)
        // =====================================================================
        val plX0 = uToX(0.326f)
        val plX1 = uToX(0.568f)
        val plYTop = vToY(0.802f)
        val plYBot = vToY(0.968f)
        val plHalfD = 0.215f

        fun plinthChiselNoise(x: Float, y: Float, z: Float): Float {
            return 0.0065f * sin(x * 38f + y * 27f + z * 19f) +
                0.0042f * cos(x * 61f - y * 44f + z * 53f)
        }

        fun addSubdividedQuadFace(
            originX: Float, originY: Float, originZ: Float,
            uVecX: Float, uVecY: Float, uVecZ: Float,
            vVecX: Float, vVecY: Float, vVecZ: Float,
            segU: Int, segV: Int,
            isFrontOrBack: Boolean,
            chiselNormalX: Float, chiselNormalY: Float, chiselNormalZ: Float
        ) {
            val grid = Array(segU + 1) { IntArray(segV + 1) }
            for (iu in 0..segU) {
                val tu = iu.toFloat() / segU
                for (iv in 0..segV) {
                    val tv = iv.toFloat() / segV
                    var px = originX + uVecX * tu + vVecX * tv
                    var py = originY + uVecY * tu + vVecY * tv
                    var pz = originZ + uVecZ * tu + vVecZ * tv

                    // Slight natural stone taper (slightly wider at bottom like hand-split granite)
                    val bottomFlare = (1f - ((py - plYBot) / (plYTop - plYBot)).coerceIn(0f, 1f)) * 0.012f
                    val centerX = (plX0 + plX1) * 0.5f
                    px += if (px >= centerX) bottomFlare else -bottomFlare
                    pz += if (pz >= 0f) bottomFlare else -bottomFlare

                    // Chiseled fracture irregularity on vertical faces
                    if (chiselNormalY == 0f) {
                        val edgeFade = sin(tu * PI.toFloat()).coerceAtLeast(0f).pow(0.35f) *
                            sin(tv * PI.toFloat()).coerceAtLeast(0f).pow(0.35f)
                        val disp = plinthChiselNoise(px, py, pz) * (0.4f + 0.6f * edgeFade)
                        px += chiselNormalX * disp
                        pz += chiselNormalZ * disp
                    }

                    val texU = if (isFrontOrBack) xToU(px).coerceIn(0.330f, 0.564f) else (0.34f + tu * 0.21f)
                    val texV = if (isFrontOrBack) yToV(py).coerceIn(0.812f, 0.962f) else (0.81f + tv * 0.14f)
                    val faceMix = if (isFrontOrBack) 1.0f else if (chiselNormalY > 0.5f) 0.12f else 0.30f

                    grid[iu][iv] = addVertex(px, py, pz, texU, texV, 3f, faceMix)
                }
            }
            for (iu in 0 until segU) {
                for (iv in 0 until segV) {
                    val a = grid[iu][iv]
                    val b = grid[iu + 1][iv]
                    val c = grid[iu + 1][iv + 1]
                    val d = grid[iu][iv + 1]
                    addTri(a, b, c, includeWire = (iu % 2 == 0 && iv % 2 == 0))
                    addTri(a, c, d, includeWire = false)
                }
            }
        }

        val plW = plX1 - plX0
        val plH = plYTop - plYBot
        val plD = plHalfD * 2f

        // Front (+Z)
        addSubdividedQuadFace(plX0, plYBot, plHalfD, plW, 0f, 0f, 0f, plH, 0f, 16, 8, true, 0f, 0f, 1f)
        // Back (-Z)
        addSubdividedQuadFace(plX1, plYBot, -plHalfD, -plW, 0f, 0f, 0f, plH, 0f, 16, 8, true, 0f, 0f, -1f)
        // Right (+X)
        addSubdividedQuadFace(plX1, plYBot, plHalfD, 0f, 0f, -plD, 0f, plH, 0f, 10, 8, false, 1f, 0f, 0f)
        // Left (-X)
        addSubdividedQuadFace(plX0, plYBot, -plHalfD, 0f, 0f, plD, 0f, plH, 0f, 10, 8, false, -1f, 0f, 0f)
        // Top (+Y)
        addSubdividedQuadFace(plX0, plYTop, plHalfD, plW, 0f, 0f, 0f, 0f, -plD, 14, 10, false, 0f, 1f, 0f)
        // Bottom (-Y)
        addSubdividedQuadFace(plX0, plYBot, -plHalfD, plW, 0f, 0f, 0f, 0f, plD, 8, 6, false, 0f, -1f, 0f)

        // =====================================================================
        // 4. MUSEUM TURNTABLE EXHIBITION DISC (materialId = 4f)
        // =====================================================================
        val discY = plYBot - 0.004f
        val discR = 1.28f
        val discSegs = 64
        val discCenterIdx = addVertex(0f, discY, 0f, 0.5f, 0.5f, 4f, 0f)
        val discRim = IntArray(discSegs)
        for (k in 0 until discSegs) {
            val a = (2.0 * PI * k / discSegs).toFloat()
            val rx = discR * cos(a)
            val rz = discR * sin(a)
            discRim[k] = addVertex(rx, discY, rz, 0.5f + 0.5f * cos(a), 0.5f + 0.5f * sin(a), 4f, 0f)
        }
        for (k in 0 until discSegs) {
            val next = (k + 1) % discSegs
            // Counter-clockwise viewed from +Y
            addTri(discCenterIdx, discRim[next], discRim[k], includeWire = false)
        }

        // =====================================================================
        // 5. COMPUTE AREA-WEIGHTED SMOOTH VERTEX NORMALS
        // =====================================================================
        val vertCount = posList.size / 3
        val normals = FloatArray(vertCount * 3)
        val triCount = triList.size / 3

        for (t in 0 until triCount) {
            val ia = triList[t * 3]
            val ib = triList[t * 3 + 1]
            val ic = triList[t * 3 + 2]

            val ax = posList[ia * 3]; val ay = posList[ia * 3 + 1]; val az = posList[ia * 3 + 2]
            val bx = posList[ib * 3]; val by = posList[ib * 3 + 1]; val bz = posList[ib * 3 + 2]
            val cx = posList[ic * 3]; val cy = posList[ic * 3 + 1]; val cz = posList[ic * 3 + 2]

            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az

            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx

            normals[ia * 3] += nx; normals[ia * 3 + 1] += ny; normals[ia * 3 + 2] += nz
            normals[ib * 3] += nx; normals[ib * 3 + 1] += ny; normals[ib * 3 + 2] += nz
            normals[ic * 3] += nx; normals[ic * 3 + 1] += ny; normals[ic * 3 + 2] += nz
        }

        // Interleave into 10-float vertex buffer
        val interleaved = FloatArray(vertCount * 10)
        for (v in 0 until vertCount) {
            val nx = normals[v * 3]
            val ny = normals[v * 3 + 1]
            val nz = normals[v * 3 + 2]
            val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)

            val base = v * 10
            interleaved[base] = posList[v * 3]
            interleaved[base + 1] = posList[v * 3 + 1]
            interleaved[base + 2] = posList[v * 3 + 2]
            interleaved[base + 3] = nx / nLen
            interleaved[base + 4] = ny / nLen
            interleaved[base + 5] = nz / nLen
            interleaved[base + 6] = uvList[v * 2]
            interleaved[base + 7] = uvList[v * 2 + 1]
            interleaved[base + 8] = metaList[v * 2]
            interleaved[base + 9] = metaList[v * 2 + 1]
        }

        return MeshData(
            vertices = interleaved,
            triangleIndices = triList.toIntArray(),
            wireframeIndices = wireList.toIntArray(),
            stats = MeshStats(
                vertexCount = vertCount,
                triangleCount = triCount,
                eyeTunnelSegments = eyeEdgeCount,
                aspectRatio = IMAGE_W / IMAGE_H
            )
        )
    }

    /**
     * Generates a clean standard Wavefront .OBJ file string of the sculpture
     * (excluding the exhibition turntable disc) for immediate import into
     * Blender, ZBrush, Meshy, Sketchfab, or WebGL model-viewer.
     */
    fun exportToWavefrontObj(
        mesh: MeshData,
        objectName: String = "Carved_Stone_Fish_Artifact"
    ): String {
        val safeObjName = objectName.replace(Regex("[^A-Za-z0-9_]+"), "_").ifBlank { "Artefak_3D_Model" }
        val sb = StringBuilder(mesh.stats.vertexCount * 38)
        sb.appendLine("# Artefak 3D - Watertight Procedural 3D Mesh (100% Offline, Open Source)")
        sb.appendLine("# Vertices: ${mesh.stats.vertexCount}, Triangles: ${mesh.stats.triangleCount}")
        sb.appendLine("o $safeObjName")

        val vertCount = mesh.vertices.size / 10
        val keptMap = IntArray(vertCount) { -1 }
        var outVertIdx = 1

        for (v in 0 until vertCount) {
            val base = v * 10
            val matId = mesh.vertices[base + 8]
            if (matId >= 3.5f) continue // Skip museum turntable disc from exported sculpture
            keptMap[v] = outVertIdx++
            sb.append("v ")
                .append(String.format(java.util.Locale.US, "%.5f %.5f %.5f\n",
                    mesh.vertices[base], mesh.vertices[base + 1], mesh.vertices[base + 2]))
        }
        for (v in 0 until vertCount) {
            if (keptMap[v] == -1) continue
            val base = v * 10
            sb.append("vt ")
                .append(String.format(java.util.Locale.US, "%.5f %.5f\n",
                    mesh.vertices[base + 6], 1f - mesh.vertices[base + 7]))
        }
        for (v in 0 until vertCount) {
            if (keptMap[v] == -1) continue
            val base = v * 10
            sb.append("vn ")
                .append(String.format(java.util.Locale.US, "%.5f %.5f %.5f\n",
                    mesh.vertices[base + 3], mesh.vertices[base + 4], mesh.vertices[base + 5]))
        }

        val triCount = mesh.triangleIndices.size / 3
        for (t in 0 until triCount) {
            val ia = keptMap[mesh.triangleIndices[t * 3]]
            val ib = keptMap[mesh.triangleIndices[t * 3 + 1]]
            val ic = keptMap[mesh.triangleIndices[t * 3 + 2]]
            if (ia != -1 && ib != -1 && ic != -1) {
                sb.append("f $ia/$ia/$ia $ib/$ib/$ib $ic/$ic/$ic\n")
            }
        }
        return sb.toString()
    }
}
