package com.shashwat.liquidass.effects

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings › Blur must visibly and progressively soften the measured glass. */
class MeasuredBlurMappingTest {
    private val steps = (0..10).map { it / 10f }

    private fun k(b: Float, i: Float, detail: Boolean = true) =
        GlassSurfaceMath.measuredKernels(15.5f, 1f, b, i, detail)

    @Test fun defaultsUnchangedAtZero() {
        val a = k(0f, 0f)
        assertEquals(15.5f, a.wideSigmaDp, 1e-6f)
        assertEquals(0.33f, a.detailSigmaDp, 1e-6f)
        assertEquals(0.275f, a.detailShare, 1e-6f)
        assertEquals(0.275f * 0.5f, k(0f, 0.5f).detailShare, 1e-6f)
        assertEquals(18f, GlassSurfaceMath.measuredKernels(18f, 1f, 0f, 0f, true).wideSigmaDp, 1e-6f)
    }

    @Test fun contrastStrictlyDecreasing() {
        for (i in listOf(0f, 0.5f)) for (p in listOf(4f, 8f, 16f)) {
            var prev = Float.MAX_VALUE
            for (b in steps) {
                val c = GlassSurfaceMath.keptContrast(k(b, i), p)
                assertTrue("i=$i P=$p b=$b c=$c prev=$prev", c < prev)
                prev = c
            }
        }
    }

    @Test fun fullBlurIsClearlyBlurrier() {
        for (i in listOf(0f, 0.5f)) {
            val c0 = GlassSurfaceMath.keptContrast(k(0f, i), 8f)
            val c1 = GlassSurfaceMath.keptContrast(k(1f, i), 8f)
            assertTrue("c0=$c0 c1=$c1", c1 <= 0.35f * c0)
        }
    }

    @Test fun everyStepChangesTheLook() {
        for (i in listOf(0f, 0.5f)) {
            val c0 = GlassSurfaceMath.keptContrast(k(0f, i), 8f)
            for (n in 0 until 10) {
                val a = GlassSurfaceMath.keptContrast(k(steps[n], i), 8f)
                val b = GlassSurfaceMath.keptContrast(k(steps[n + 1], i), 8f)
                assertTrue("i=$i step $n: $a -> $b (c0 $c0)", a - b >= 0.01f * c0)
            }
        }
    }

    @Test fun kernelsMoveMonotonically() {
        for (i in listOf(0f, 0.5f)) for (n in 0 until 10) {
            val a = k(steps[n], i)
            val b = k(steps[n + 1], i)
            assertTrue(b.detailSigmaDp >= a.detailSigmaDp)
            assertTrue(b.wideSigmaDp >= a.wideSigmaDp)
            assertTrue(b.detailShare <= a.detailShare)
        }
    }

    @Test fun efficientTierStillResponds() {
        var prev = Float.MAX_VALUE
        for (b in steps) {
            val kk = k(b, 0f, detail = false)
            assertEquals(0f, kk.detailShare, 0f)
            val c = GlassSurfaceMath.keptContrast(kk, 16f)
            assertTrue("b=$b c=$c", c < prev)
            prev = c
        }
    }
}
