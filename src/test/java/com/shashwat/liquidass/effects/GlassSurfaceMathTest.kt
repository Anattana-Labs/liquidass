package com.shashwat.liquidass.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassSurfaceMathTest {
    // The dark face matrix the app builds (saturation 1.3, levels black 0.125, gain from white 1.125
    // with the 0.65 roll-off), written out so this test needs no Android ColorMatrix.
    private val darkFace: FloatArray = run {
        val s = 1.3f
        val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
        val sat = floatArrayOf(
            lr * (1 - s) + s, lg * (1 - s), lb * (1 - s), 0f, 0f,
            lr * (1 - s), lg * (1 - s) + s, lb * (1 - s), 0f, 0f,
            lr * (1 - s), lg * (1 - s), lb * (1 - s) + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        val black = 0.125f
        val gain = (1.125f - black) * (1f - 0.65f * 0.5f)
        // sat x levels (levels applied after saturation), as ColorMatrix.timesAssign does.
        FloatArray(20) { i ->
            val row = i / 5; val col = i % 5
            if (row == 3) sat[i] else if (col < 4) sat[i] * gain else black * 255f
        }
    }

    private val samples = listOf(
        floatArrayOf(0f, 0f, 0f, 1f),
        floatArrayOf(1f, 1f, 1f, 1f),
        floatArrayOf(0.2f, 0.5f, 0.9f, 1f),
        floatArrayOf(0.9f, 0.1f, 0.3f, 1f),
        floatArrayOf(0.5f, 0.5f, 0.5f, 0.6f),
    )

    @Test
    fun shaderMatrixMatchesAndroidColorFilter_whenKneeIsOff() {
        val (m, o) = GlassSurfaceMath.toShaderMatrix(darkFace)
        for (c in samples) {
            val android = GlassSurfaceMath.applyColorMatrix(darkFace, c)
            val shader = GlassSurfaceMath.shaderFace(m, o, lumaMax = 2f, rgba = c)
            for (i in 0 until 4) assertEquals("channel $i of ${c.toList()}", android[i], shader[i], 1e-5f)
        }
    }

    @Test
    fun matrixIsColumnMajorWithOffsetsIn01() {
        val values = FloatArray(20) { it.toFloat() }
        val (m, o) = GlassSurfaceMath.toShaderMatrix(values)
        assertEquals(values[1], m[4], 0f)   // row 0, col 1 -> column 1 slot 0
        assertEquals(values[5], m[1], 0f)   // row 1, col 0 -> column 0 slot 1
        assertEquals(values[4] / 255f, o[0], 1e-6f)
        assertEquals(values[19] / 255f, o[3], 1e-6f)
    }

    @Test
    fun lumaKneeOnlyDimsColoursAboveTheCap() {
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        val (m, o) = GlassSurfaceMath.toShaderMatrix(identity)
        val dim = floatArrayOf(0.3f, 0.3f, 0.3f, 1f)
        assertEquals(0.3f, GlassSurfaceMath.shaderFace(m, o, 0.82f, dim)[0], 1e-6f)
        val white = GlassSurfaceMath.shaderFace(m, o, 0.82f, floatArrayOf(1f, 1f, 1f, 1f))
        assertEquals(0.82f + 0.18f * 0.25f, white[0], 1e-5f)
        // Monotonic: brighter input never comes out darker.
        var last = -1f
        for (i in 0..100) {
            val v = i / 100f
            val out = GlassSurfaceMath.shaderFace(m, o, 0.82f, floatArrayOf(v, v, v, 1f))[0]
            assertTrue("not monotonic at $v", out >= last - 1e-6f)
            last = out
        }
    }

    @Test
    fun outerRayOnlyInsideTheRimBand() {
        assertEquals(0.6f, GlassSurfaceMath.rimWeight(0f, 6f, 0.6f), 1e-6f)
        assertEquals(0.3f, GlassSurfaceMath.rimWeight(3f, 6f, 0.6f), 1e-6f)
        assertEquals(0f, GlassSurfaceMath.rimWeight(6f, 6f, 0.6f), 0f)
        assertEquals(0f, GlassSurfaceMath.rimWeight(20f, 6f, 0.6f), 0f)
        assertEquals(0f, GlassSurfaceMath.rimWeight(0f, 6f, 0f), 0f)
    }

    /**
     * Cost check on a real surface size: the phone tab bar capsule, 360 x 62 dp at density 3.
     * Old chain: colorFilter pass (1 read / px) + blur + lens (1 read / px) = 2 reads in 2 passes.
     * New chain: blur + surface (1 read / px, 2 inside the 2 dp rim band) = 1 pass.
     */
    @Test
    fun fullSurfaceReadsFewerPixelsThanTheOldChain() {
        val density = 3f
        val w = (360 * density).toInt(); val h = (62 * density).toInt()
        val refractionHeight = 20f * density * 0.5f
        val rimWidth = 2f * density
        var newReads = 0L
        var pixels = 0L
        for (y in 0 until h) for (x in 0 until w) {
            val inset = minOf(minOf(x, w - 1 - x), minOf(y, h - 1 - y)).toFloat()
            newReads += GlassSurfaceMath.tapsAt(inset, refractionHeight, rimWidth, 0.6f)
            pixels++
        }
        val oldReads = 2L * pixels
        val perPixel = newReads.toDouble() / pixels
        assertTrue("new chain reads $perPixel per px, must stay well under the old 2.0", perPixel < 1.15)
        assertTrue(newReads < oldReads)
    }

    @Test
    fun circleMapIsTheLensProfile() {
        assertEquals(0f, GlassSurfaceMath.circleMap(0f), 1e-6f)
        assertEquals(1f, GlassSurfaceMath.circleMap(1f), 1e-6f)
        assertTrue(GlassSurfaceMath.circleMap(0.5f) < 0.5f)
    }

    @Test fun rimReadsStayInsideTheLayer() {
        val w = 120f
        // Inside: untouched.
        assertEquals(40f, GlassSurfaceMath.keepInside(40f, w), 1e-6f)
        // Past either edge: mirrored back in, never outside (outside reads are transparent).
        assertEquals(117f, GlassSurfaceMath.keepInside(123f, w), 1e-6f)
        assertEquals(3f, GlassSurfaceMath.keepInside(-3f, w), 1e-6f)
        var p = -20f
        while (p <= w + 20f) {
            val v = GlassSurfaceMath.keepInside(p, w)
            assertTrue("read $p -> $v", v >= 0.5f && v <= w - 0.5f)
            p += 0.25f
        }
    }

    @Test fun cornerRadiusFollowsTheQuadrant() {
        // A sheet rounded only at the top: the bottom corners must stay square.
        val radii = floatArrayOf(28f, 28f, 0f, 0f)
        assertEquals(28f, GlassSurfaceMath.radiusAt(-10f, -10f, radii), 0f)
        assertEquals(28f, GlassSurfaceMath.radiusAt(10f, -10f, radii), 0f)
        assertEquals(0f, GlassSurfaceMath.radiusAt(10f, 10f, radii), 0f)
        assertEquals(0f, GlassSurfaceMath.radiusAt(-10f, 10f, radii), 0f)
    }
}
