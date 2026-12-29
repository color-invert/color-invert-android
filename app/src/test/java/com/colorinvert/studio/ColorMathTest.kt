package com.colorinvert.studio

import com.colorinvert.studio.engine.ColorMath
import com.colorinvert.studio.engine.CvdProfile
import com.colorinvert.studio.engine.RgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMathTest {

    @Test
    fun rgbMathInverseMatchesExactComplement() {
        val cobalt = ColorMath.parseHex("#1E40FF")!!
        assertEquals(RgbColor(30, 64, 255), cobalt)
        assertEquals("#E1BF00", ColorMath.toHex(ColorMath.invertRgbMath(cobalt)))
    }

    @Test
    fun oklchLightnessInversePreservesBlueHue() {
        val deepBlue = ColorMath.parseHex("#1632A6")!!
        val inv = ColorMath.invertOklchLightness(deepBlue)
        assertTrue("Expected lighter blue, got ${ColorMath.toHex(inv)}", inv.b > inv.r && inv.g > 100)
    }

    @Test
    fun hueComplementRotates180Degrees() {
        val cobalt = RgbColor(30, 64, 255)
        val comp = ColorMath.invertHueComplement(cobalt)
        assertTrue("Expected warm gold complement", comp.r > 200 && comp.g > 150 && comp.b < 60)
    }

    @Test
    fun wcagContrastAndAutoFixReachTargets() {
        val bw = ColorMath.contrastRatio(RgbColor(0, 0, 0), RgbColor(255, 255, 255))
        assertEquals(21.0, bw, 0.01)

        val paleBlue = ColorMath.parseHex("#88A0FF")!!
        val white = RgbColor(255, 255, 255)
        assertTrue(ColorMath.contrastRatio(paleBlue, white) < 4.5)

        val fixedAA = ColorMath.findAccessibleColor(paleBlue, white, 4.5)
        val fixedAAA = ColorMath.findAccessibleColor(paleBlue, white, 7.0)
        assertTrue(ColorMath.contrastRatio(fixedAA, white) >= 4.5)
        assertTrue(ColorMath.contrastRatio(fixedAAA, white) >= 7.0)
    }

    @Test
    fun achromatopsiaProducesMonochromeGray() {
        val sim = ColorMath.simulateCvdColor(RgbColor(220, 38, 38), CvdProfile.ACHROMATOPSIA)
        assertEquals(sim.r, sim.g)
        assertEquals(sim.g, sim.b)
    }
}
