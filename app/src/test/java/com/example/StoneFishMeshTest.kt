package com.example

import com.example.engine3d.ImageTo3DMeshEngine
import com.example.engine3d.StoneFishMeshBuilder
import com.example.model.SculptProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class StoneFishMeshTest {

    @Test
    fun buildMesh_isWatertightValidAndExportsObj() {
        val mesh = StoneFishMeshBuilder.build()
        assertMeshValid(mesh, minVerts = 4000, minTris = 8000)
        assertTrue("Expected pierced eye tunnel edges", mesh.stats.eyeTunnelSegments > 12)

        val obj = StoneFishMeshBuilder.exportToWavefrontObj(mesh)
        assertTrue(obj.contains("o Carved_Stone_Fish_Artifact"))
        assertTrue(obj.contains("v "))
        assertTrue(obj.contains("f "))
    }

    @Test
    fun customImageEngine_reconstructsTransparentRingWithHole() {
        val w = 128
        val h = 128
        val pixels = IntArray(w * h)
        val cx = w / 2f
        val cy = h / 2f
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy))
                // Opaque terracotta ring with transparent center hole
                pixels[y * w + x] = if (r in 18f..52f) 0xFFC87D55.toInt() else 0x00000000
            }
        }

        for (profile in SculptProfile.entries) {
            val res = ImageTo3DMeshEngine.reconstructFromArgb(
                argbPixels = pixels,
                imgW = w,
                imgH = h,
                displayName = "Cincin Uji",
                profile = profile,
                depthMultiplier = 1.1f,
                autoCutout = true
            )
            assertMeshValid(res.mesh, minVerts = 1000, minTris = 1500)
            assertTrue("Expected detected center hole >= 1, got ${res.analysis.detectedHoles}", res.analysis.detectedHoles >= 1)
            assertTrue("Expected dominant color extracted", res.analysis.dominantColorsArgb.isNotEmpty())
            val obj = StoneFishMeshBuilder.exportToWavefrontObj(res.mesh, res.analysis.displayName)
            assertTrue(obj.contains("o Cincin_Uji"))
        }
    }

    @Test
    fun customImageEngine_reconstructsWhiteBackdropAndFullFrame() {
        val w = 160
        val h = 100
        val pixels = IntArray(w * h) { 0xFFFFFFFF.toInt() }
        // Solid blue oval centered on white studio backdrop
        for (y in 20 until 80) {
            for (x in 30 until 130) {
                pixels[y * w + x] = 0xFF3A5A78.toInt()
            }
        }

        val cutout = ImageTo3DMeshEngine.reconstructFromArgb(
            argbPixels = pixels,
            imgW = w,
            imgH = h,
            displayName = "Batu Biru",
            autoCutout = true
        )
        assertMeshValid(cutout.mesh, minVerts = 1000, minTris = 1500)
        assertTrue("Expected studio cutout coverage < 75%, got ${cutout.analysis.foregroundCoveragePct}", cutout.analysis.foregroundCoveragePct < 75)

        val fullFrame = ImageTo3DMeshEngine.reconstructFromArgb(
            argbPixels = pixels,
            imgW = w,
            imgH = h,
            displayName = "Plakat Penuh",
            profile = SculptProfile.RELIEF_SLAB,
            autoCutout = false
        )
        assertMeshValid(fullFrame.mesh, minVerts = 2000, minTris = 3000)
        assertTrue("Expected full frame coverage == 100%", fullFrame.analysis.foregroundCoveragePct == 100)
    }

    private fun assertMeshValid(mesh: StoneFishMeshBuilder.MeshData, minVerts: Int, minTris: Int) {
        val vertCount = mesh.vertices.size / 10
        assertTrue("Expected >= $minVerts vertices, got $vertCount", vertCount >= minVerts)
        assertTrue("Expected >= $minTris triangles, got ${mesh.stats.triangleCount}", mesh.stats.triangleCount >= minTris)
        for (value in mesh.vertices) {
            assertFalse("Vertex attribute contains NaN", value.isNaN())
            assertFalse("Vertex attribute contains Infinite", value.isInfinite())
        }
        for (idx in mesh.triangleIndices) {
            assertTrue("Triangle index out of range: $idx / $vertCount", idx in 0 until vertCount)
        }
        for (idx in mesh.wireframeIndices) {
            assertTrue("Wireframe index out of range: $idx / $vertCount", idx in 0 until vertCount)
        }
    }
}
