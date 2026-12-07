package com.shashwat.liquidass.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The iOS 27 measured model's maths (mirror of MeasuredGlassShaderString). */
class MeasuredGlassMathTest {
    private val darkG0 = floatArrayOf(1.317f, 1.256f, 1.314f)
    private val darkG1 = floatArrayOf(-0.427f, -0.351f, -0.429f)
    private val lightG0 = floatArrayOf(0.988f, 0.952f, 0.979f)
    private val lightG1 = floatArrayOf(-0.076f, 0.028f, -0.045f)

    private fun dark(x: FloatArray) = GlassSurfaceMath.tone(x, 0.3985f, 0f, 31.72f / 255f, 101.01f / 255f, darkG0, darkG1)
    private fun light(x: FloatArray) = GlassSurfaceMath.tone(x, 0.498f, 1f, 5.5f / 255f, 0f, lightG0, lightG1)

    @Test fun restMapHasPlateau() {
        var u = 0.14f
        while (u <= 0.38f) {
            assertEquals(0.55f, GlassSurfaceMath.restSource(u, 1f), 1e-5f)
            u += 0.01f
        }
    }

    @Test fun restMapIsIdentityInside() {
        for (u in listOf(0.76f, 0.8f, 0.9f, 1f, 3f)) {
            assertEquals(u, GlassSurfaceMath.restSource(u, 1f), 1e-5f)
            assertEquals(u, GlassSurfaceMath.restSource(u, 0f), 1e-5f)
        }
    }

    @Test fun restMapSamplesInwardOnlyAndIsContinuous() {
        for (arc in listOf(0f, 0.5f, 1f)) {
            var u = 0f
            while (u <= 1f) {
                val s = GlassSurfaceMath.restSource(u, arc)
                assertTrue("s($u) >= u at arc $arc", s >= u - 1e-6f)
                val next = GlassSurfaceMath.restSource(u + 1e-3f, arc)
                assertTrue("continuous at $u arc $arc", kotlin.math.abs(next - s) < 0.01f)
                u += 1e-3f
            }
        }
    }

    @Test fun darkToneMatchesCaptures() {
        assertEquals(31.72f / 255f, dark(floatArrayOf(0f, 0f, 0f))[0], 0.01f)
        assertEquals(0.726f, dark(floatArrayOf(1f, 1f, 1f))[0], 0.02f)
    }

    @Test fun lightToneMatchesCaptures() {
        assertEquals(0.52f, light(floatArrayOf(0f, 0f, 0f))[1], 0.02f)
        assertEquals(1f, light(floatArrayOf(1f, 1f, 1f))[1], 1e-4f)
    }

    @Test fun greysStayNeutral() {
        for (v in listOf(0f, 0.2f, 0.5f, 0.8f, 1f)) {
            for (o in listOf(dark(floatArrayOf(v, v, v)), light(floatArrayOf(v, v, v)))) {
                assertEquals(o[0], o[1], 1e-5f)
                assertEquals(o[1], o[2], 1e-5f)
            }
        }
    }

    @Test fun darkKeepsSaturation() {
        val o = dark(floatArrayOf(1f, 0f, 0f))
        assertTrue("R ${o[0]}", o[0] > 0.9f)
        assertTrue("G ${o[1]}", o[1] < 0.15f)
        assertTrue("B ${o[2]}", o[2] < 0.15f)
    }

    @Test fun rimBeadShape() {
        var peakAt = 0f
        var peak = 0f
        var d = 0f
        while (d <= 4f) {
            val b = GlassSurfaceMath.rimBead(d, 1f)
            if (b > peak) { peak = b; peakAt = d }
            d += 0.01f
        }
        assertEquals(0.33f, peakAt, 0.05f)
        assertTrue(GlassSurfaceMath.rimBead(3f, 1f) < 0.1f * peak)
        assertEquals(0f, GlassSurfaceMath.rimBead(0.33f, 0f), 0f)
        assertEquals(0f, GlassSurfaceMath.rimBead(5f, 1f), 0f)
        // Fades around the capsule ends (normal at 45 degrees).
        assertTrue(GlassSurfaceMath.rimBead(0.33f, 0.7071f) < 0.1f * peak)
    }

    @Test fun sigmaToRadiusInvertsSkia() {
        assertEquals(0f, GlassSurfaceMath.sigmaToRadius(0.5f), 1e-6f)
        assertEquals(0f, GlassSurfaceMath.sigmaToRadius(0f), 1e-6f)
        var prev = -1f
        for (i in 0..100) {
            val r = GlassSurfaceMath.sigmaToRadius(i * 0.5f)
            assertTrue(r >= prev)
            prev = r
        }
        // Skia: sigma = 0.57735 r + 0.5
        val r = GlassSurfaceMath.sigmaToRadius(15.5f)
        assertEquals(15.5f, 0.57735f * r + 0.5f, 1e-3f)
    }
}
