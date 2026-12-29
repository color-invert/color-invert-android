package com.colorinvert.studio.engine

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class RgbColor(val r: Int, val g: Int, val b: Int) {
    fun toArgb(alpha: Int = 255): Int =
        ((alpha and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
}

data class HslColor(val h: Double, val s: Double, val l: Double)

data class OklchColor(val l: Double, val c: Double, val h: Double)

enum class CvdProfile(val label: String, val shortNote: String) {
    NORMAL("Normal", "100% RGB"),
    PROTANOPIA("Protanopia", "L-cone 0% (~1%)"),
    PROTANOMALY("Protanomaly", "L-cone (~1%)"),
    DEUTERANOPIA("Deuteranopia", "M-cone 0% (~1%)"),
    DEUTERANOMALY("Deuteranomaly", "M-cone (~5%)"),
    TRITANOPIA("Tritanopia", "S-cone 0% (<0.01%)"),
    TRITANOMALY("Tritanomaly", "S-cone (<0.01%)"),
    ACHROMATOPSIA("Achromatopsia", "Monochrome")
}

object ColorMath {
    val srgbToLinearLut = DoubleArray(256) { i -> srgbToLinear(i) }

    fun clampInt(v: Int, lo: Int = 0, hi: Int = 255): Int = v.coerceIn(lo, hi)

    fun clampDouble(v: Double, lo: Double, hi: Double): Double = v.coerceIn(lo, hi)

    fun toHex(rgb: RgbColor): String =
        String.format("#%02X%02X%02X", clampInt(rgb.r), clampInt(rgb.g), clampInt(rgb.b))

    fun parseHex(input: String): RgbColor? {
        val clean = input.trim().removePrefix("#")
        val full = when (clean.length) {
            3 -> "${clean[0]}${clean[0]}${clean[1]}${clean[1]}${clean[2]}${clean[2]}"
            6 -> clean
            else -> return null
        }
        return try {
            RgbColor(
                r = full.substring(0, 2).toInt(16),
                g = full.substring(2, 4).toInt(16),
                b = full.substring(4, 6).toInt(16)
            )
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun srgbToLinear(c: Int): Double {
        val v = clampInt(c) / 255.0
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    fun linearToSrgb(v: Double): Int {
        val c = clampDouble(v, 0.0, 1.0)
        val s = if (c <= 0.0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - 0.055
        return clampInt((s * 255.0).roundToInt())
    }

    fun rgbToHsl(rgb: RgbColor): HslColor {
        val r = rgb.r / 255.0
        val g = rgb.g / 255.0
        val b = rgb.b / 255.0
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val d = maxV - minV
        val l = (maxV + minV) / 2.0
        var h = 0.0
        var s = 0.0
        if (d > 1e-6) {
            s = if (l > 0.5) d / (2.0 - maxV - minV) else d / (maxV + minV)
            h = when (maxV) {
                r -> (g - b) / d + (if (g < b) 6.0 else 0.0)
                g -> (b - r) / d + 2.0
                else -> (r - g) / d + 4.0
            } * 60.0
        }
        return HslColor(h, s * 100.0, l * 100.0)
    }

    fun hslToRgb(hsl: HslColor): RgbColor {
        val h = ((hsl.h % 360.0) + 360.0) % 360.0
        val s = clampDouble(hsl.s, 0.0, 100.0) / 100.0
        val l = clampDouble(hsl.l, 0.0, 100.0) / 100.0
        val c = (1.0 - abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - abs(((h / 60.0) % 2.0) - 1.0))
        val m = l - c / 2.0
        val (r1, g1, b1) = when {
            h < 60.0 -> Triple(c, x, 0.0)
            h < 120.0 -> Triple(x, c, 0.0)
            h < 180.0 -> Triple(0.0, c, x)
            h < 240.0 -> Triple(0.0, x, c)
            h < 300.0 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        return RgbColor(
            clampInt(((r1 + m) * 255.0).roundToInt()),
            clampInt(((g1 + m) * 255.0).roundToInt()),
            clampInt(((b1 + m) * 255.0).roundToInt())
        )
    }

    fun rgbToOklch(rgb: RgbColor): OklchColor {
        val r = srgbToLinear(rgb.r)
        val g = srgbToLinear(rgb.g)
        val b = srgbToLinear(rgb.b)

        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)

        val okL = 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s
        val okA = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s
        val okB = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s

        val okC = sqrt(okA * okA + okB * okB)
        var okH = Math.toDegrees(atan2(okB, okA))
        if (okH < 0) okH += 360.0

        return OklchColor(
            l = clampDouble(okL, 0.0, 1.0),
            c = okC,
            h = if (okC < 0.0001) 0.0 else okH
        )
    }

    private fun oklchToLinearRaw(l: Double, c: Double, h: Double): Triple<Double, Double, Double> {
        val rad = Math.toRadians(h)
        val a = c * cos(rad)
        val b = c * sin(rad)

        val l_ = l + 0.3963377774 * a + 0.2158037573 * b
        val m_ = l - 0.1055613458 * a - 0.0638541728 * b
        val s_ = l - 0.0894841775 * a - 1.291485548 * b

        val l3 = l_ * l_ * l_
        val m3 = m_ * m_ * m_
        val s3 = s_ * s_ * s_

        val r = +4.0767416621 * l3 - 3.3077115913 * m3 + 0.2309699292 * s3
        val g = -1.2684380046 * l3 + 2.6097574011 * m3 - 0.3413193965 * s3
        val bl = -0.0041960863 * l3 - 0.7034186147 * m3 + 1.707614701 * s3
        return Triple(r, g, bl)
    }

    fun oklchToRgb(ok: OklchColor): RgbColor {
        var (r, g, b) = oklchToLinearRaw(ok.l, ok.c, ok.h)
        fun inGamut(x: Double, y: Double, z: Double) =
            x in -0.001..1.001 && y in -0.001..1.001 && z in -0.001..1.001

        if (!inGamut(r, g, b) && ok.c > 0.0) {
            var lo = 0.0
            var hi = ok.c
            repeat(14) {
                val mid = (lo + hi) / 2.0
                val (tr, tg, tb) = oklchToLinearRaw(ok.l, mid, ok.h)
                if (inGamut(tr, tg, tb)) {
                    lo = mid
                    r = tr
                    g = tg
                    b = tb
                } else {
                    hi = mid
                }
            }
        }
        return RgbColor(linearToSrgb(r), linearToSrgb(g), linearToSrgb(b))
    }

    fun invertRgbMath(rgb: RgbColor): RgbColor =
        RgbColor(255 - rgb.r, 255 - rgb.g, 255 - rgb.b)

    fun invertOklchLightness(rgb: RgbColor): RgbColor {
        val ok = rgbToOklch(rgb)
        return oklchToRgb(OklchColor(clampDouble(1.0 - ok.l, 0.0, 1.0), ok.c, ok.h))
    }

    fun invertHueComplement(rgb: RgbColor): RgbColor {
        val hsl = rgbToHsl(rgb)
        return hslToRgb(HslColor((hsl.h + 180.0) % 360.0, hsl.s, hsl.l))
    }

    fun relativeLuminance(rgb: RgbColor): Double =
        0.2126 * srgbToLinear(rgb.r) + 0.7152 * srgbToLinear(rgb.g) + 0.0722 * srgbToLinear(rgb.b)

    fun contrastRatio(c1: RgbColor, c2: RgbColor): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    fun findAccessibleColor(target: RgbColor, fixed: RgbColor, minRatio: Double): RgbColor {
        if (contrastRatio(target, fixed) >= minRatio) return target
        val ok = rgbToOklch(target)
        val fixedLum = relativeLuminance(fixed)

        fun search(goDarker: Boolean): RgbColor? {
            var lo = if (goDarker) 0.0 else ok.l
            var hi = if (goDarker) ok.l else 1.0
            var best: RgbColor? = null
            repeat(18) {
                val mid = (lo + hi) / 2.0
                val cand = oklchToRgb(OklchColor(mid, ok.c, ok.h))
                if (contrastRatio(cand, fixed) >= minRatio) {
                    best = cand
                    if (goDarker) lo = mid else hi = mid
                } else {
                    if (goDarker) hi = mid else lo = mid
                }
            }
            return best
        }

        val preferred = if (fixedLum > 0.4) search(true) else search(false)
        if (preferred != null) return preferred
        val fallback = if (fixedLum > 0.4) search(false) else search(true)
        if (fallback != null) return fallback
        return if (fixedLum > 0.179) RgbColor(0, 0, 0) else RgbColor(255, 255, 255)
    }

    fun formatRgb(rgb: RgbColor): String = "rgb(${rgb.r}, ${rgb.g}, ${rgb.b})"

    fun formatHsl(rgb: RgbColor): String {
        val hsl = rgbToHsl(rgb)
        return "hsl(${hsl.h.roundToInt()}, ${hsl.s.roundToInt()}%, ${hsl.l.roundToInt()}%)"
    }

    fun formatOklch(rgb: RgbColor): String {
        val ok = rgbToOklch(rgb)
        return String.format("oklch(%.1f%% %.3f %.1f)", ok.l * 100.0, ok.c, ok.h)
    }

    fun cvdMatrix(profile: CvdProfile): DoubleArray = when (profile) {
        CvdProfile.NORMAL -> doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)
        CvdProfile.PROTANOPIA -> doubleArrayOf(0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998)
        CvdProfile.PROTANOMALY -> doubleArrayOf(0.458064, 0.679578, -0.137642, 0.092785, 0.846313, 0.060902, -0.007494, -0.016807, 1.024301)
        CvdProfile.DEUTERANOPIA -> doubleArrayOf(0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.01182, 0.04294, 0.968881)
        CvdProfile.DEUTERANOMALY -> doubleArrayOf(0.547494, 0.607765, -0.155259, 0.181692, 0.781742, 0.036566, -0.01041, 0.027275, 0.983136)
        CvdProfile.TRITANOPIA -> doubleArrayOf(1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.3039)
        CvdProfile.TRITANOMALY -> doubleArrayOf(1.017277, 0.027029, -0.044306, -0.006113, 0.958479, 0.047634, 0.006379, 0.248708, 0.744913)
        CvdProfile.ACHROMATOPSIA -> doubleArrayOf(0.2126, 0.7152, 0.0722, 0.2126, 0.7152, 0.0722, 0.2126, 0.7152, 0.0722)
    }

    fun simulateCvdColor(rgb: RgbColor, profile: CvdProfile, severity: Double = 1.0): RgbColor {
        if (profile == CvdProfile.NORMAL || severity <= 0.0) return rgb
        val m = cvdMatrix(profile)
        val r = srgbToLinear(rgb.r)
        val g = srgbToLinear(rgb.g)
        val b = srgbToLinear(rgb.b)
        val sr = linearToSrgb(m[0] * r + m[1] * g + m[2] * b)
        val sg = linearToSrgb(m[3] * r + m[4] * g + m[5] * b)
        val sb = linearToSrgb(m[6] * r + m[7] * g + m[8] * b)
        val f = clampDouble(severity, 0.0, 1.0)
        return RgbColor(
            clampInt((rgb.r + (sr - rgb.r) * f).roundToInt()),
            clampInt((rgb.g + (sg - rgb.g) * f).roundToInt()),
            clampInt((rgb.b + (sb - rgb.b) * f).roundToInt())
        )
    }
}
