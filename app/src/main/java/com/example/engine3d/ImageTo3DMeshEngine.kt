package com.example.engine3d

import com.example.model.CustomImageAnalysis
import com.example.model.MeshStats
import com.example.model.SculptProfile
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% On-Device, Zero-API-Key, Offline Image-to-3D Reconstruction Engine.
 *
 * Converts ANY uploaded RGB/RGBA image (cutout PNG, studio photo, or full-frame photo)
 * into a watertight, smooth-shaded 3D sculptural mesh with:
 *  - Automatic border-seeded foreground segmentation (handles transparent PNG & uniform backgrounds)
 *  - Automatic interior through-hole preservation (e.g. rings, handles, pierced eyes)
 *  - 2D Distance-Transform smooth organic thickness inflation + luminance relief sculpting
 *  - Manifold 4-step rounded chamfer side walls & museum turntable disc
 *  - Automatic visual CV telemetry (aspect ratio, coverage, holes, dominant palette)
 */
object ImageTo3DMeshEngine {

    data class ReconstructionResult(
        val mesh: StoneFishMeshBuilder.MeshData,
        val analysis: CustomImageAnalysis
    )

    /**
     * Pure Kotlin ARGB array entry point (testable directly on JVM without Android Bitmap dependency).
     */
    fun reconstructFromArgb(
        argbPixels: IntArray,
        imgW: Int,
        imgH: Int,
        displayName: String,
        profile: SculptProfile = SculptProfile.SCULPT_ORGANIC,
        depthMultiplier: Float = 1.0f,
        autoCutout: Boolean = true
    ): ReconstructionResult {
        require(imgW > 0 && imgH > 0 && argbPixels.size >= imgW * imgH) {
            "Invalid image dimensions: ${imgW}x${imgH}"
        }

        val aspect = imgW.toFloat() / imgH.toFloat()
        // Target clean grid resolution (~78 cells along longer axis) for silky 60fps & fast build
        val maxGrid = 82
        val gw: Int
        val gh: Int
        if (aspect >= 1f) {
            gw = maxGrid
            gh = (maxGrid / aspect).roundToInt().coerceIn(28, maxGrid)
        } else {
            gh = maxGrid
            gw = (maxGrid * aspect).roundToInt().coerceIn(28, maxGrid)
        }

        // Downsample image into analysis grid (gw x gh)
        val gridR = FloatArray(gw * gh)
        val gridG = FloatArray(gw * gh)
        val gridB = FloatArray(gw * gh)
        val gridA = FloatArray(gw * gh)
        val gridLum = FloatArray(gw * gh)

        for (y in 0 until gh) {
            val srcY = ((y + 0.5f) * imgH / gh).toInt().coerceIn(0, imgH - 1)
            for (x in 0 until gw) {
                val srcX = ((x + 0.5f) * imgW / gw).toInt().coerceIn(0, imgW - 1)
                val px = argbPixels[srcY * imgW + srcX]
                val idx = y * gw + x
                val a = ((px ushr 24) and 0xFF) / 255f
                val r = ((px ushr 16) and 0xFF) / 255f
                val g = ((px ushr 8) and 0xFF) / 255f
                val b = (px and 0xFF) / 255f
                gridA[idx] = a
                gridR[idx] = r
                gridG[idx] = g
                gridB[idx] = b
                gridLum[idx] = 0.299f * r + 0.587f * g + 0.114f * b
            }
        }

        // 1. Segment foreground vs background
        val mask = BooleanArray(gw * gh) { true }
        var bgModeLabel = "Frame Penuh (Bas-Relief 3D)"
        var detectedHoles = 0

        if (autoCutout) {
            // Inspect perimeter pixels to detect transparency or uniform backdrop
            var borderCount = 0
            var transparentBorder = 0
            var sumR = 0f; var sumG = 0f; var sumB = 0f
            val borderIndices = ArrayList<Int>(2 * (gw + gh))

            for (x in 0 until gw) {
                borderIndices.add(x)
                borderIndices.add((gh - 1) * gw + x)
            }
            for (y in 1 until gh - 1) {
                borderIndices.add(y * gw)
                borderIndices.add(y * gw + (gw - 1))
            }

            for (idx in borderIndices) {
                borderCount++
                if (gridA[idx] < 0.45f) {
                    transparentBorder++
                } else {
                    sumR += gridR[idx]
                    sumG += gridG[idx]
                    sumB += gridB[idx]
                }
            }

            if (transparentBorder > borderCount * 0.08f) {
                // Case A: Transparent PNG cutout
                bgModeLabel = "Alpha Transparan PNG (Otomatis)"
                for (i in 0 until gw * gh) {
                    mask[i] = gridA[i] >= 0.42f
                }
            } else {
                // Case B: Estimate border uniformity for studio/plain backdrop flood-fill
                val opaqueBorder = max(1, borderCount - transparentBorder)
                val meanR = sumR / opaqueBorder
                val meanG = sumG / opaqueBorder
                val meanB = sumB / opaqueBorder

                var varSum = 0f
                for (idx in borderIndices) {
                    if (gridA[idx] >= 0.45f) {
                        val dr = gridR[idx] - meanR
                        val dg = gridG[idx] - meanG
                        val db = gridB[idx] - meanB
                        varSum += dr * dr + dg * dg + db * db
                    }
                }
                val stdDev = sqrt(varSum / opaqueBorder)

                if (stdDev < 0.24f) {
                    // Uniform studio / solid / gradient backdrop -> BFS Flood-Fill from edges
                    val isBg = BooleanArray(gw * gh)
                    val queue = IntArray(gw * gh)
                    var qHead = 0
                    var qTail = 0
                    val colorThresh = (0.14f + stdDev * 1.15f).coerceIn(0.14f, 0.34f)

                    fun colorDistToMean(idx: Int): Float {
                        val dr = gridR[idx] - meanR
                        val dg = gridG[idx] - meanG
                        val db = gridB[idx] - meanB
                        return sqrt(dr * dr + dg * dg + db * db)
                    }

                    for (idx in borderIndices) {
                        if (!isBg[idx] && (gridA[idx] < 0.45f || colorDistToMean(idx) <= colorThresh * 1.15f)) {
                            isBg[idx] = true
                            queue[qTail++] = idx
                        }
                    }

                    val dx4 = intArrayOf(1, -1, 0, 0)
                    val dy4 = intArrayOf(0, 0, 1, -1)
                    while (qHead < qTail) {
                        val cur = queue[qHead++]
                        val cx = cur % gw
                        val cy = cur / gw
                        for (d in 0 until 4) {
                            val nx = cx + dx4[d]
                            val ny = cy + dy4[d]
                            if (nx in 0 until gw && ny in 0 until gh) {
                                val nIdx = ny * gw + nx
                                if (!isBg[nIdx]) {
                                    val dMean = colorDistToMean(nIdx)
                                    val dr = gridR[nIdx] - gridR[cur]
                                    val dg = gridG[nIdx] - gridG[cur]
                                    val db = gridB[nIdx] - gridB[cur]
                                    val dStep = sqrt(dr * dr + dg * dg + db * db)
                                    if (gridA[nIdx] < 0.45f || (dMean <= colorThresh && dStep <= 0.16f)) {
                                        isBg[nIdx] = true
                                        queue[qTail++] = nIdx
                                    }
                                }
                            }
                        }
                    }

                    // Check foreground coverage — fallback to full-frame if flood-fill ate > 94%
                    var fgCount = 0
                    for (i in 0 until gw * gh) {
                        mask[i] = !isBg[i]
                        if (mask[i]) fgCount++
                    }

                    if (fgCount < gw * gh * 0.04f) {
                        // Too little foreground left; keep full frame
                        for (i in mask.indices) mask[i] = true
                        bgModeLabel = "Frame Penuh (Fallback Kontras Rendah)"
                    } else {
                        bgModeLabel = "Segmentasi Latar Otomatis"
                        // Also detect clear interior through-holes matching studio background closely
                        val strictHoleThresh = colorThresh * 0.42f
                        val holeVisited = BooleanArray(gw * gh)
                        for (y in 2 until gh - 2) {
                            for (x in 2 until gw - 2) {
                                val start = y * gw + x
                                if (mask[start] && !holeVisited[start] && colorDistToMean(start) < strictHoleThresh) {
                                    // Collect compact interior component
                                    val comp = ArrayList<Int>(64)
                                    var hHead = 0
                                    holeVisited[start] = true
                                    comp.add(start)
                                    var touchesEdge = false
                                    while (hHead < comp.size) {
                                        val c = comp[hHead++]
                                        val cx = c % gw; val cy = c / gw
                                        if (cx <= 1 || cx >= gw - 2 || cy <= 1 || cy >= gh - 2) {
                                            touchesEdge = true
                                        }
                                        for (d in 0 until 4) {
                                            val nx = cx + dx4[d]; val ny = cy + dy4[d]
                                            if (nx in 0 until gw && ny in 0 until gh) {
                                                val nIdx = ny * gw + nx
                                                if (mask[nIdx] && !holeVisited[nIdx] && colorDistToMean(nIdx) < strictHoleThresh) {
                                                    holeVisited[nIdx] = true
                                                    comp.add(nIdx)
                                                }
                                            }
                                        }
                                    }
                                    // Keep genuine pierced holes (not tiny noise speckles and not giant white bodies)
                                    if (!touchesEdge && comp.size in 8..(fgCount / 5)) {
                                        for (idx in comp) mask[idx] = false
                                        detectedHoles++
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Count transparent interior holes for transparent PNGs too
        if (bgModeLabel.startsWith("Alpha")) {
            detectedHoles = countInteriorHoles(mask, gw, gh)
        }

        // Ensure at least 1 pixel is foreground so mesh never returns empty
        var fgTotal = 0
        var minFgX = gw; var maxFgX = 0; var minFgY = gh; var maxFgY = 0
        for (y in 0 until gh) {
            for (x in 0 until gw) {
                if (mask[y * gw + x]) {
                    fgTotal++
                    if (x < minFgX) minFgX = x
                    if (x > maxFgX) maxFgX = x
                    if (y < minFgY) minFgY = y
                    if (y > maxFgY) maxFgY = y
                }
            }
        }
        if (fgTotal < 16) {
            for (i in mask.indices) mask[i] = true
            fgTotal = gw * gh
            minFgX = 0; maxFgX = gw - 1; minFgY = 0; maxFgY = gh - 1
            bgModeLabel = "Frame Penuh (Bas-Relief 3D)"
        }

        // 2. Compute smooth 2D Distance Transform from mask boundary (two-pass Chamfer approx)
        val dist = FloatArray(gw * gh) { if (mask[it]) 9999f else 0f }
        // Border cells of the image also act as silhouette edges for full-frame slabs
        for (x in 0 until gw) {
            if (mask[x]) dist[x] = 1f
            val b = (gh - 1) * gw + x
            if (mask[b]) dist[b] = 1f
        }
        for (y in 0 until gh) {
            val l = y * gw
            val r = y * gw + gw - 1
            if (mask[l]) dist[l] = 1f
            if (mask[r]) dist[r] = 1f
        }
        // Forward pass
        for (y in 1 until gh - 1) {
            for (x in 1 until gw - 1) {
                val i = y * gw + x
                if (dist[i] > 0f) {
                    var d = dist[i]
                    d = min(d, dist[i - 1] + 1f)
                    d = min(d, dist[i - gw] + 1f)
                    d = min(d, dist[i - gw - 1] + 1.4142f)
                    d = min(d, dist[i - gw + 1] + 1.4142f)
                    dist[i] = d
                }
            }
        }
        // Backward pass
        for (y in gh - 2 downTo 1) {
            for (x in gw - 2 downTo 1) {
                val i = y * gw + x
                if (dist[i] > 0f) {
                    var d = dist[i]
                    d = min(d, dist[i + 1] + 1f)
                    d = min(d, dist[i + gw] + 1f)
                    d = min(d, dist[i + gw + 1] + 1.4142f)
                    d = min(d, dist[i + gw - 1] + 1.4142f)
                    dist[i] = d
                }
            }
        }

        // Smooth distance field twice so 3D surface curvature is velvety smooth
        val smoothDist = smoothField(smoothField(dist, mask, gw, gh), mask, gw, gh)
        var maxDist = 1f
        for (i in smoothDist.indices) {
            if (mask[i] && smoothDist[i] > maxDist) maxDist = smoothDist[i]
        }

        // Smooth luminance field slightly for subtle physical 3D micro-relief
        val smoothLum = smoothField(gridLum, mask, gw, gh)

        // 3. Map bounding box cleanly to centered museum stage world coordinates
        val objWCells = max(1, maxFgX - minFgX + 1)
        val objHCells = max(1, maxFgY - minFgY + 1)
        val objAspect = (objWCells.toFloat() / gw * aspect) / (objHCells.toFloat() / gh)

        val worldScaleW: Float
        val worldScaleH: Float
        if (objAspect >= 1f) {
            worldScaleW = 2.05f
            worldScaleH = (2.05f / objAspect).coerceAtLeast(0.75f)
        } else {
            worldScaleH = 1.42f
            worldScaleW = (1.42f * objAspect).coerceAtLeast(0.65f)
        }

        val centerGridX = (minFgX + maxFgX) * 0.5f
        val centerGridY = (minFgY + maxFgY) * 0.5f

        fun cellToWorldX(cx: Float): Float = ((cx - centerGridX) / max(1f, objWCells.toFloat())) * worldScaleW
        fun cellToWorldY(cy: Float): Float = ((centerGridY - cy) / max(1f, objHCells.toFloat())) * worldScaleH

        // Compute per-vertex half-thickness Z(x, y)
        val clampedDepth = depthMultiplier.coerceIn(0.4f, 1.9f)
        val halfZ = Array(gw + 1) { FloatArray(gh + 1) }

        for (vy in 0..gh) {
            for (vx in 0..gw) {
                val sx = vx.coerceIn(0, gw - 1)
                val sy = vy.coerceIn(0, gh - 1)
                val idx = sy * gw + sx
                val normD = (smoothDist[idx] / maxDist).coerceIn(0f, 1f)
                val lum = smoothLum[idx]

                val baseZ = when (profile) {
                    SculptProfile.SCULPT_ORGANIC -> {
                        val pillow = normD.pow(0.48f) * 0.21f
                        val relief = (lum - 0.5f) * 0.032f * normD.pow(0.25f)
                        0.022f + pillow + relief
                    }
                    SculptProfile.PLUMP_STATUE -> {
                        val sphere = sqrt((1f - (1f - normD) * (1f - normD)).coerceAtLeast(0f)) * 0.34f
                        val relief = (lum - 0.5f) * 0.028f * normD.pow(0.3f)
                        0.026f + sphere + relief
                    }
                    SculptProfile.RELIEF_SLAB -> {
                        val bevel = min(1f, normD * 5.5f).pow(0.55f) * 0.085f
                        val emboss = lum * 0.075f * min(1f, normD * 3.5f)
                        0.025f + bevel + emboss
                    }
                }
                halfZ[vx][vy] = (baseZ * clampedDepth).coerceAtLeast(0.016f)
            }
        }

        // 4. Emit Watertight Front (+Z), Back (-Z), and 4-Step Rounded Chamfer Side Walls
        val posList = ArrayList<Float>(14000 * 3)
        val uvList = ArrayList<Float>(14000 * 2)
        val metaList = ArrayList<Float>(14000 * 2)
        val triList = ArrayList<Int>(24000 * 3)
        val wireList = ArrayList<Int>(36000 * 2)

        fun addVertex(x: Float, y: Float, z: Float, u: Float, v: Float, matId: Float, faceMix: Float): Int {
            val idx = posList.size / 3
            posList.add(x); posList.add(y); posList.add(z)
            uvList.add(u); uvList.add(v)
            metaList.add(matId); metaList.add(faceMix)
            return idx
        }

        fun addTri(a: Int, b: Int, c: Int, includeWire: Boolean) {
            triList.add(a); triList.add(b); triList.add(c)
            if (includeWire) {
                wireList.add(a); wireList.add(b)
                wireList.add(b); wireList.add(c)
                wireList.add(c); wireList.add(a)
            }
        }

        val frontIdx = Array(gw + 1) { IntArray(gh + 1) { -1 } }
        val backIdx = Array(gw + 1) { IntArray(gh + 1) { -1 } }

        fun ensureVertex(vx: Int, vy: Int) {
            if (frontIdx[vx][vy] != -1) return
            val wx = cellToWorldX(vx.toFloat())
            val wy = cellToWorldY(vy.toFloat())
            val wz = halfZ[vx][vy]
            val u = (vx.toFloat() / gw).coerceIn(0.002f, 0.998f)
            val v = (vy.toFloat() / gh).coerceIn(0.002f, 0.998f)
            frontIdx[vx][vy] = addVertex(wx, wy, wz, u, v, 0f, 1.0f)
            backIdx[vx][vy] = addVertex(wx, wy, -wz, u, v, 0f, 1.0f)
        }

        // Front & back quads for every active cell
        for (cy in 0 until gh) {
            for (cx in 0 until gw) {
                if (!mask[cy * gw + cx]) continue
                ensureVertex(cx, cy)
                ensureVertex(cx + 1, cy)
                ensureVertex(cx + 1, cy + 1)
                ensureVertex(cx, cy + 1)

                // Note: cellToWorldY flips Y (cy+1 is lower than cy), so CCW front is (tl -> bl -> br -> tr)
                val fTL = frontIdx[cx][cy]
                val fTR = frontIdx[cx + 1][cy]
                val fBR = frontIdx[cx + 1][cy + 1]
                val fBL = frontIdx[cx][cy + 1]

                val wire = (cx % 2 == 0 || cy % 2 == 0)
                addTri(fTL, fBL, fBR, wire)
                addTri(fTL, fBR, fTR, wire)

                val bTL = backIdx[cx][cy]
                val bTR = backIdx[cx + 1][cy]
                val bBR = backIdx[cx + 1][cy + 1]
                val bBL = backIdx[cx][cy + 1]
                addTri(bTL, bBR, bBL, wire)
                addTri(bTL, bTR, bBR, wire)
            }
        }

        // Stitch rounded chamfer side walls along every boundary edge (both outer contour AND holes!)
        fun addSideWall(ax: Int, ay: Int, bx: Int, by: Int, outX: Float, outY: Float) {
            val steps = 4
            val xA = cellToWorldX(ax.toFloat()); val yA = cellToWorldY(ay.toFloat()); val zA = halfZ[ax][ay]
            val xB = cellToWorldX(bx.toFloat()); val yB = cellToWorldY(by.toFloat()); val zB = halfZ[bx][by]
            val uA = (ax.toFloat() / gw).coerceIn(0.002f, 0.998f)
            val vA = (ay.toFloat() / gh).coerceIn(0.002f, 0.998f)
            val uB = (bx.toFloat() / gw).coerceIn(0.002f, 0.998f)
            val vB = (by.toFloat() / gh).coerceIn(0.002f, 0.998f)
            val bulgeAmp = 0.012f * clampedDepth

            var prevA = frontIdx[ax][ay]
            var prevB = frontIdx[bx][by]
            for (step in 1..steps) {
                val t = step.toFloat() / steps
                val nextA: Int
                val nextB: Int
                if (step == steps) {
                    nextA = backIdx[ax][ay]
                    nextB = backIdx[bx][by]
                } else {
                    val phi = (t - 0.5f) * PI.toFloat()
                    val zFactor = -sin(phi)
                    val bulge = cos(phi) * bulgeAmp
                    nextA = addVertex(xA + outX * bulge, yA + outY * bulge, zA * zFactor, uA, vA, 0f, 0.35f)
                    nextB = addVertex(xB + outX * bulge, yB + outY * bulge, zB * zFactor, uB, vB, 0f, 0.35f)
                }
                addTri(prevA, nextA, nextB, includeWire = (step == 2))
                addTri(prevA, nextB, prevB, includeWire = false)
                prevA = nextA
                prevB = nextB
            }
        }

        for (cy in 0 until gh) {
            for (cx in 0 until gw) {
                if (!mask[cy * gw + cx]) continue
                // Top boundary (cy - 1 is outside) -> outward is +Y
                if (cy == 0 || !mask[(cy - 1) * gw + cx]) {
                    addSideWall(cx + 1, cy, cx, cy, 0f, 1f)
                }
                // Bottom boundary (cy + 1 is outside) -> outward is -Y
                if (cy == gh - 1 || !mask[(cy + 1) * gw + cx]) {
                    addSideWall(cx, cy + 1, cx + 1, cy + 1, 0f, -1f)
                }
                // Left boundary (cx - 1 is outside) -> outward is -X
                if (cx == 0 || !mask[cy * gw + (cx - 1)]) {
                    addSideWall(cx, cy, cx, cy + 1, -1f, 0f)
                }
                // Right boundary (cx + 1 is outside) -> outward is +X
                if (cx == gw - 1 || !mask[cy * gw + (cx + 1)]) {
                    addSideWall(cx + 1, cy + 1, cx + 1, cy, 1f, 0f)
                }
            }
        }

        // 5. Museum Exhibition Turntable Disc directly below object bottom
        val discY = cellToWorldY((maxFgY + 1).toFloat()) - 0.045f
        val discR = 1.28f
        val discSegs = 64
        val discCenterIdx = addVertex(0f, discY, 0f, 0.5f, 0.5f, 4f, 0f)
        val discRim = IntArray(discSegs)
        for (k in 0 until discSegs) {
            val a = (2.0 * PI * k / discSegs).toFloat()
            discRim[k] = addVertex(discR * cos(a), discY, discR * sin(a), 0.5f + 0.5f * cos(a), 0.5f + 0.5f * sin(a), 4f, 0f)
        }
        for (k in 0 until discSegs) {
            val next = (k + 1) % discSegs
            addTri(discCenterIdx, discRim[next], discRim[k], includeWire = false)
        }

        // 6. Smooth area-weighted normals
        val vertCount = posList.size / 3
        val normals = FloatArray(vertCount * 3)
        val triCount = triList.size / 3
        for (t in 0 until triCount) {
            val ia = triList[t * 3]; val ib = triList[t * 3 + 1]; val ic = triList[t * 3 + 2]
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

        val interleaved = FloatArray(vertCount * 10)
        for (v in 0 until vertCount) {
            val nx = normals[v * 3]; val ny = normals[v * 3 + 1]; val nz = normals[v * 3 + 2]
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
            val base = v * 10
            interleaved[base] = posList[v * 3]
            interleaved[base + 1] = posList[v * 3 + 1]
            interleaved[base + 2] = posList[v * 3 + 2]
            interleaved[base + 3] = nx / len
            interleaved[base + 4] = ny / len
            interleaved[base + 5] = nz / len
            interleaved[base + 6] = uvList[v * 2]
            interleaved[base + 7] = uvList[v * 2 + 1]
            interleaved[base + 8] = metaList[v * 2]
            interleaved[base + 9] = metaList[v * 2 + 1]
        }

        // 7. Compute On-Device Visual Telemetry (Dominant Palette, Brightness, Contrast)
        val analysis = analyzeForeground(
            displayName = displayName,
            imgW = imgW,
            imgH = imgH,
            gridR = gridR,
            gridG = gridG,
            gridB = gridB,
            gridLum = gridLum,
            mask = mask,
            fgTotal = fgTotal,
            detectedHoles = detectedHoles,
            bgModeLabel = bgModeLabel
        )

        val meshData = StoneFishMeshBuilder.MeshData(
            vertices = interleaved,
            triangleIndices = triList.toIntArray(),
            wireframeIndices = wireList.toIntArray(),
            stats = MeshStats(
                vertexCount = vertCount,
                triangleCount = triCount,
                eyeTunnelSegments = detectedHoles,
                aspectRatio = aspect
            )
        )
        return ReconstructionResult(mesh = meshData, analysis = analysis)
    }

    private fun smoothField(src: FloatArray, mask: BooleanArray, gw: Int, gh: Int): FloatArray {
        val out = src.copyOf()
        for (y in 1 until gh - 1) {
            for (x in 1 until gw - 1) {
                val i = y * gw + x
                if (!mask[i]) continue
                out[i] = (
                    src[i] * 4f +
                        src[i - 1] * 2f + src[i + 1] * 2f +
                        src[i - gw] * 2f + src[i + gw] * 2f +
                        src[i - gw - 1] + src[i - gw + 1] +
                        src[i + gw - 1] + src[i + gw + 1]
                    ) / 16f
            }
        }
        return out
    }

    private fun countInteriorHoles(mask: BooleanArray, gw: Int, gh: Int): Int {
        val visited = BooleanArray(gw * gh)
        val q = IntArray(gw * gh)
        var head = 0; var tail = 0
        // Mark outer background connected to image border
        for (x in 0 until gw) {
            if (!mask[x] && !visited[x]) { visited[x] = true; q[tail++] = x }
            val b = (gh - 1) * gw + x
            if (!mask[b] && !visited[b]) { visited[b] = true; q[tail++] = b }
        }
        for (y in 0 until gh) {
            val l = y * gw
            val r = y * gw + gw - 1
            if (!mask[l] && !visited[l]) { visited[l] = true; q[tail++] = l }
            if (!mask[r] && !visited[r]) { visited[r] = true; q[tail++] = r }
        }
        val dx = intArrayOf(1, -1, 0, 0)
        val dy = intArrayOf(0, 0, 1, -1)
        while (head < tail) {
            val cur = q[head++]
            val cx = cur % gw; val cy = cur / gw
            for (d in 0 until 4) {
                val nx = cx + dx[d]; val ny = cy + dy[d]
                if (nx in 0 until gw && ny in 0 until gh) {
                    val ni = ny * gw + nx
                    if (!mask[ni] && !visited[ni]) {
                        visited[ni] = true
                        q[tail++] = ni
                    }
                }
            }
        }
        // Count unvisited background islands >= 6 cells
        var holes = 0
        for (i in 0 until gw * gh) {
            if (!mask[i] && !visited[i]) {
                head = 0; tail = 0
                visited[i] = true
                q[tail++] = i
                var size = 0
                while (head < tail) {
                    val cur = q[head++]
                    size++
                    val cx = cur % gw; val cy = cur / gw
                    for (d in 0 until 4) {
                        val nx = cx + dx[d]; val ny = cy + dy[d]
                        if (nx in 0 until gw && ny in 0 until gh) {
                            val ni = ny * gw + nx
                            if (!mask[ni] && !visited[ni]) {
                                visited[ni] = true
                                q[tail++] = ni
                            }
                        }
                    }
                }
                if (size >= 6) holes++
            }
        }
        return holes
    }

    private fun analyzeForeground(
        displayName: String,
        imgW: Int,
        imgH: Int,
        gridR: FloatArray,
        gridG: FloatArray,
        gridB: FloatArray,
        gridLum: FloatArray,
        mask: BooleanArray,
        fgTotal: Int,
        detectedHoles: Int,
        bgModeLabel: String
    ): CustomImageAnalysis {
        // Quantized 4x4x4 RGB histogram to extract top 4 distinct dominant colors
        val bucketCount = IntArray(64)
        val bucketR = FloatArray(64)
        val bucketG = FloatArray(64)
        val bucketB = FloatArray(64)

        var lumSum = 0f
        var lumSqSum = 0f
        for (i in mask.indices) {
            if (!mask[i]) continue
            val r = gridR[i]; val g = gridG[i]; val b = gridB[i]
            val lum = gridLum[i]
            lumSum += lum
            lumSqSum += lum * lum

            val bi = ((r * 3.99f).toInt().coerceIn(0, 3) shl 4) or
                ((g * 3.99f).toInt().coerceIn(0, 3) shl 2) or
                (b * 3.99f).toInt().coerceIn(0, 3)
            bucketCount[bi]++
            bucketR[bi] += r
            bucketG[bi] += g
            bucketB[bi] += b
        }

        val sortedBuckets = (0 until 64)
            .filter { bucketCount[it] > 0 }
            .sortedByDescending { bucketCount[it] }

        val topColors = ArrayList<Int>(4)
        for (b in sortedBuckets) {
            val c = bucketCount[b]
            val r = (bucketR[b] / c * 255f).roundToInt().coerceIn(0, 255)
            val g = (bucketG[b] / c * 255f).roundToInt().coerceIn(0, 255)
            val bl = (bucketB[b] / c * 255f).roundToInt().coerceIn(0, 255)
            val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
            val tooClose = topColors.any { existing ->
                val er = (existing ushr 16) and 0xFF
                val eg = (existing ushr 8) and 0xFF
                val eb = existing and 0xFF
                abs(r - er) + abs(g - eg) + abs(bl - eb) < 75
            }
            if (!tooClose) {
                topColors.add(argb)
                if (topColors.size == 4) break
            }
        }
        if (topColors.isEmpty()) topColors.add(0xFF7B8D9B.toInt())

        val meanLum = lumSum / max(1, fgTotal)
        val lumVar = (lumSqSum / max(1, fgTotal) - meanLum * meanLum).coerceAtLeast(0f)
        val contrastStd = sqrt(lumVar)
        val contrastLabel = when {
            contrastStd > 0.24f -> "Tinggi (Detail Kuat)"
            contrastStd > 0.14f -> "Menengah (Seimbang)"
            else -> "Halus (Permukaan Merata)"
        }

        val coveragePct = (fgTotal * 100f / max(1, mask.size)).roundToInt().coerceIn(1, 100)

        return CustomImageAnalysis(
            displayName = displayName,
            widthPx = imgW,
            heightPx = imgH,
            aspectRatio = imgW.toFloat() / imgH.toFloat(),
            foregroundCoveragePct = coveragePct,
            detectedHoles = detectedHoles,
            backgroundModeLabel = bgModeLabel,
            dominantColorsArgb = topColors,
            avgBrightnessPct = (meanLum * 100f).roundToInt().coerceIn(0, 100),
            contrastScoreLabel = contrastLabel
        )
    }
}
