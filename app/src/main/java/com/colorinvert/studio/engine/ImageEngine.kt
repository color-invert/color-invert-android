package com.colorinvert.studio.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class InvertMode(val label: String, val isCreative: Boolean = false) {
    RGB("Full RGB"),
    HUE_PRESERVE("Hue-Preserving"),
    GRAYSCALE("Grayscale"),
    FILM_C41("C-41 Film"),
    FILM_BW("B&W Film"),
    SOLARIZE("Solarize", true),
    CYANOTYPE("Cyanotype", true),
    THERMAL("Thermal IR", true),
    DUOTONE("Duotone", true)
}

data class InvertParams(
    val mode: InvertMode = InvertMode.RGB,
    val strength: Float = 100f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val solarizeThreshold: Int = 128,
    val duotoneDark: RgbColor = RgbColor(14, 18, 38),
    val duotoneLight: RgbColor = RgbColor(255, 90, 54),
    val invertR: Boolean = true,
    val invertG: Boolean = true,
    val invertB: Boolean = true,
    val autoContrast: Boolean = false
)

data class PalettePair(val original: RgbColor, val inverted: RgbColor)

data class RgbHistogram(val r: FloatArray, val g: FloatArray, val b: FloatArray)

data class ProcessedResult(
    val bitmap: Bitmap,
    val histogram: RgbHistogram,
    val palette: List<PalettePair>,
    val elapsedMs: Long
)

object ImageEngine {

    private fun thermalRamp(t: Double): Triple<Double, Double, Double> {
        val stops = arrayOf(
            doubleArrayOf(0.0, 11.0, 12.0, 34.0),
            doubleArrayOf(0.25, 86.0, 18.0, 124.0),
            doubleArrayOf(0.52, 206.0, 46.0, 86.0),
            doubleArrayOf(0.78, 252.0, 166.0, 26.0),
            doubleArrayOf(1.0, 254.0, 250.0, 224.0)
        )
        val u = t.coerceIn(0.0, 1.0)
        for (i in 0 until stops.size - 1) {
            val a = stops[i]
            val b = stops[i + 1]
            if (u <= b[0]) {
                val f = (u - a[0]) / max(0.0001, b[0] - a[0])
                return Triple(
                    a[1] + (b[1] - a[1]) * f,
                    a[2] + (b[2] - a[2]) * f,
                    a[3] + (b[3] - a[3]) * f
                )
            }
        }
        return Triple(254.0, 250.0, 224.0)
    }

    private fun computeBounds(pixels: IntArray, clipFraction: Double): Pair<IntArray, IntArray> {
        val hR = IntArray(256)
        val hG = IntArray(256)
        val hB = IntArray(256)
        var total = 0
        for (px in pixels) {
            if ((px ushr 24) < 8) continue
            hR[(px ushr 16) and 0xFF]++
            hG[(px ushr 8) and 0xFF]++
            hB[px and 0xFF]++
            total++
        }
        if (total == 0) return intArrayOf(0, 0, 0) to intArrayOf(255, 255, 255)

        fun bounds(hist: IntArray): Pair<Int, Int> {
            val loT = (total * clipFraction).toInt()
            val hiT = (total * (1.0 - clipFraction)).toInt()
            var acc = 0
            var mn = 0
            var mx = 255
            var foundMin = false
            for (v in 0..255) {
                acc += hist[v]
                if (!foundMin && acc >= loT) {
                    mn = v
                    foundMin = true
                }
                if (acc >= hiT) {
                    mx = v
                    break
                }
            }
            if (mx <= mn) mx = min(255, mn + 1)
            return mn to mx
        }

        val (r0, r1) = bounds(hR)
        val (g0, g1) = bounds(hG)
        val (b0, b1) = bounds(hB)
        return intArrayOf(r0, g0, b0) to intArrayOf(r1, g1, b1)
    }

    fun processBitmap(source: Bitmap, params: InvertParams): ProcessedResult {
        val startNs = System.nanoTime()
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val dst = IntArray(src.size)

        val strength = (params.strength / 100f).coerceIn(0f, 1f).toDouble()
        val cVal = params.contrast * 1.2
        val contrastFactor = (259.0 * (cVal + 255.0)) / (255.0 * (259.0 - cVal))
        val brightOffset = params.brightness * 1.6
        val satFactor = 1.0 + params.saturation / 100.0
        val solThresh = params.solarizeThreshold.coerceIn(0, 255)
        val duoDark = params.duotoneDark
        val duoLight = params.duotoneLight

        val filmBounds = if (params.mode == InvertMode.FILM_C41 || params.mode == InvertMode.FILM_BW) {
            computeBounds(src, 0.008)
        } else {
            null
        }

        for (i in src.indices) {
            val px = src[i]
            val a0 = (px ushr 24) and 0xFF
            val r0 = (px ushr 16) and 0xFF
            val g0 = (px ushr 8) and 0xFF
            val b0 = px and 0xFF

            var r = r0.toDouble()
            var g = g0.toDouble()
            var b = b0.toDouble()

            when (params.mode) {
                InvertMode.RGB -> {
                    r = if (params.invertR) (255 - r0).toDouble() else r0.toDouble()
                    g = if (params.invertG) (255 - g0).toDouble() else g0.toDouble()
                    b = if (params.invertB) (255 - b0).toDouble() else b0.toDouble()
                }
                InvertMode.HUE_PRESERVE -> {
                    val rn = r0 / 255.0
                    val gn = g0 / 255.0
                    val bn = b0 / 255.0
                    val mx = max(rn, max(gn, bn))
                    val mn = min(rn, min(gn, bn))
                    val sum = mx + mn
                    val newL = 1.0 - sum / 2.0
                    val d = mx - mn
                    if (d < 0.0001) {
                        val v = newL * 255.0
                        r = v; g = v; b = v
                    } else {
                        val oldL = sum / 2.0
                        val oldS = if (oldL > 0.5) d / (2.0 - sum) else d / sum
                        val c = (1.0 - abs(2.0 * newL - 1.0)) * oldS
                        val scale = c / d
                        val off = newL - (mx + mn) * 0.5 * scale
                        r = (rn * scale + off) * 255.0
                        g = (gn * scale + off) * 255.0
                        b = (bn * scale + off) * 255.0
                    }
                }
                InvertMode.GRAYSCALE -> {
                    val inv = 255.0 - (0.2126 * r0 + 0.7152 * g0 + 0.0722 * b0)
                    r = inv; g = inv; b = inv
                }
                InvertMode.FILM_C41 -> {
                    val (mins, maxs) = filmBounds!!
                    val nr = ((r0 - mins[0]).toDouble() / (maxs[0] - mins[0])).coerceIn(0.0, 1.0)
                    val ng = ((g0 - mins[1]).toDouble() / (maxs[1] - mins[1])).coerceIn(0.0, 1.0)
                    val nb = ((b0 - mins[2]).toDouble() / (maxs[2] - mins[2])).coerceIn(0.0, 1.0)
                    r = (1.0 - nr).pow(0.92) * 255.0
                    g = (1.0 - ng).pow(0.95) * 255.0
                    b = (1.0 - nb) * 255.0
                }
                InvertMode.FILM_BW -> {
                    val (mins, maxs) = filmBounds!!
                    val luma = 0.299 * r0 + 0.587 * g0 + 0.114 * b0
                    val minL = min(mins[0], min(mins[1], mins[2])).toDouble()
                    val maxL = max(maxs[0], max(maxs[1], maxs[2])).toDouble()
                    val norm = ((luma - minL) / max(1.0, maxL - minL)).coerceIn(0.0, 1.0)
                    val inv = (1.0 - norm).pow(0.95) * 255.0
                    r = inv; g = inv; b = inv
                }
                InvertMode.SOLARIZE -> {
                    r = if (params.invertR && r0 >= solThresh) (255 - r0).toDouble() else r0.toDouble()
                    g = if (params.invertG && g0 >= solThresh) (255 - g0).toDouble() else g0.toDouble()
                    b = if (params.invertB && b0 >= solThresh) (255 - b0).toDouble() else b0.toDouble()
                }
                InvertMode.CYANOTYPE -> {
                    val luma = (0.2126 * r0 + 0.7152 * g0 + 0.0722 * b0) / 255.0
                    val invT = (1.0 - luma).pow(0.92)
                    r = 8.0 + (241.0 - 8.0) * invT
                    g = 32.0 + (247.0 - 32.0) * invT
                    b = 77.0 + (255.0 - 77.0) * invT
                }
                InvertMode.THERMAL -> {
                    val luma = (0.2126 * r0 + 0.7152 * g0 + 0.0722 * b0) / 255.0
                    val (tr, tg, tb) = thermalRamp(1.0 - luma)
                    r = tr; g = tg; b = tb
                }
                InvertMode.DUOTONE -> {
                    val invT = 1.0 - (0.2126 * r0 + 0.7152 * g0 + 0.0722 * b0) / 255.0
                    r = duoDark.r + (duoLight.r - duoDark.r) * invT
                    g = duoDark.g + (duoLight.g - duoDark.g) * invT
                    b = duoDark.b + (duoLight.b - duoDark.b) * invT
                }
            }

            if (strength < 1.0) {
                r = r0 + (r - r0) * strength
                g = g0 + (g - g0) * strength
                b = b0 + (b - b0) * strength
            }
            if (params.brightness != 0f || params.contrast != 0f) {
                r = contrastFactor * (r - 128.0) + 128.0 + brightOffset
                g = contrastFactor * (g - 128.0) + 128.0 + brightOffset
                b = contrastFactor * (b - 128.0) + 128.0 + brightOffset
            }
            if (params.saturation != 0f) {
                val gray = 0.2126 * r + 0.7152 * g + 0.0722 * b
                r = gray + (r - gray) * satFactor
                g = gray + (g - gray) * satFactor
                b = gray + (b - gray) * satFactor
            }

            val ri = r.roundToInt().coerceIn(0, 255)
            val gi = g.roundToInt().coerceIn(0, 255)
            val bi = b.roundToInt().coerceIn(0, 255)
            dst[i] = (a0 shl 24) or (ri shl 16) or (gi shl 8) or bi
        }

        if (params.autoContrast && params.mode != InvertMode.FILM_C41 && params.mode != InvertMode.FILM_BW) {
            val (mins, maxs) = computeBounds(dst, 0.005)
            val sR = 255.0 / max(1, maxs[0] - mins[0])
            val sG = 255.0 / max(1, maxs[1] - mins[1])
            val sB = 255.0 / max(1, maxs[2] - mins[2])
            for (i in dst.indices) {
                val px = dst[i]
                val a = (px ushr 24) and 0xFF
                val r = (((px ushr 16) and 0xFF) - mins[0]) * sR
                val g = (((px ushr 8) and 0xFF) - mins[1]) * sG
                val b = ((px and 0xFF) - mins[2]) * sB
                dst[i] = (a shl 24) or
                    (r.roundToInt().coerceIn(0, 255) shl 16) or
                    (g.roundToInt().coerceIn(0, 255) shl 8) or
                    b.roundToInt().coerceIn(0, 255)
            }
        }

        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(dst, 0, w, 0, 0, w, h)

        val hist = computeHistogram(dst)
        val palette = extractPalette(src, dst, 5)
        val elapsedMs = max(1L, (System.nanoTime() - startNs) / 1_000_000L)
        return ProcessedResult(outBmp, hist, palette, elapsedMs)
    }

    fun simulateCvdBitmap(source: Bitmap, profile: CvdProfile, severity: Float): Bitmap {
        if (profile == CvdProfile.NORMAL || severity <= 0f) {
            return source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val dst = IntArray(src.size)
        val m = ColorMath.cvdMatrix(profile)
        val lut = ColorMath.srgbToLinearLut
        val f = (severity / 100f).coerceIn(0f, 1f).toDouble()

        for (i in src.indices) {
            val px = src[i]
            val a = (px ushr 24) and 0xFF
            val r0 = (px ushr 16) and 0xFF
            val g0 = (px ushr 8) and 0xFF
            val b0 = px and 0xFF
            val r = lut[r0]
            val g = lut[g0]
            val b = lut[b0]

            val sr = ColorMath.linearToSrgb(m[0] * r + m[1] * g + m[2] * b)
            val sg = ColorMath.linearToSrgb(m[3] * r + m[4] * g + m[5] * b)
            val sb = ColorMath.linearToSrgb(m[6] * r + m[7] * g + m[8] * b)

            val ri = if (f < 1.0) (r0 + (sr - r0) * f).roundToInt().coerceIn(0, 255) else sr
            val gi = if (f < 1.0) (g0 + (sg - g0) * f).roundToInt().coerceIn(0, 255) else sg
            val bi = if (f < 1.0) (b0 + (sb - b0) * f).roundToInt().coerceIn(0, 255) else sb
            dst[i] = (a shl 24) or (ri shl 16) or (gi shl 8) or bi
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(dst, 0, w, 0, 0, w, h)
        return out
    }

    fun buildAfterimagePair(source: Bitmap, chromaBoostPct: Float): Pair<Bitmap, Bitmap> {
        val w = source.width
        val h = source.height
        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        val neg = IntArray(src.size)
        val gray = IntArray(src.size)
        val boost = (chromaBoostPct / 100f).toDouble()

        for (i in src.indices) {
            val px = src[i]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val luma = (0.2126 * r + 0.7152 * g + 0.0722 * b).roundToInt().coerceIn(0, 255)
            gray[i] = (0xFF shl 24) or (luma shl 16) or (luma shl 8) or luma

            val ir = 255 - r
            val ig = 255 - g
            val ib = 255 - b
            val invLuma = 0.2126 * ir + 0.7152 * ig + 0.0722 * ib
            val nr = (invLuma + (ir - invLuma) * boost).roundToInt().coerceIn(0, 255)
            val ng = (invLuma + (ig - invLuma) * boost).roundToInt().coerceIn(0, 255)
            val nb = (invLuma + (ib - invLuma) * boost).roundToInt().coerceIn(0, 255)
            neg[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
        }

        val negBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        negBmp.setPixels(neg, 0, w, 0, 0, w, h)
        val grayBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        grayBmp.setPixels(gray, 0, w, 0, 0, w, h)
        return negBmp to grayBmp
    }

    fun composeSplitComparison(
        original: Bitmap,
        inverted: Bitmap,
        isLensMode: Boolean,
        splitFraction: Float,
        lensXFraction: Float,
        lensYFraction: Float
    ): Bitmap {
        val w = inverted.width
        val h = inverted.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E1BF00")
            style = Paint.Style.STROKE
            strokeWidth = max(4f, w * 0.005f)
        }

        if (isLensMode) {
            canvas.drawBitmap(original, 0f, 0f, null)
            val cx = w * lensXFraction.coerceIn(0f, 1f)
            val cy = h * lensYFraction.coerceIn(0f, 1f)
            val radius = min(w, h) * 0.24f
            canvas.save()
            val clipPath = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(inverted, 0f, 0f, null)
            canvas.restore()
            canvas.drawCircle(cx, cy, radius, accentPaint)
        } else {
            val splitX = (w * splitFraction.coerceIn(0f, 1f)).roundToInt()
            canvas.drawBitmap(inverted, 0f, 0f, null)
            canvas.save()
            canvas.clipRect(Rect(0, 0, splitX, h))
            canvas.drawBitmap(original, 0f, 0f, null)
            canvas.restore()
            canvas.drawLine(splitX.toFloat(), 0f, splitX.toFloat(), h.toFloat(), accentPaint)
        }
        return out
    }

    fun composeAfterimageCard(negative: Bitmap, grayscale: Bitmap): Bitmap {
        val w = negative.width
        val h = negative.height
        val pad = 28
        val header = 54
        val out = Bitmap.createBitmap(w * 2 + pad * 3, h + header + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.parseColor("#14171F"))

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8F9FA")
            textSize = 24f
            isFakeBoldText = true
        }
        canvas.drawText(
            "1. Stare at the left dot 15s   ->   2. Shift gaze to the right dot (100% B&W turns color)",
            pad.toFloat(),
            40f,
            textPaint
        )
        canvas.drawBitmap(negative, pad.toFloat(), (header + pad).toFloat(), null)
        canvas.drawBitmap(grayscale, (w + pad * 2).toFloat(), (header + pad).toFloat(), null)

        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14171F") }
        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        for (cx in listOf(pad + w / 2f, w + pad * 2 + w / 2f)) {
            val cy = header + pad + h / 2f
            canvas.drawCircle(cx, cy, 9f, dotFill)
            canvas.drawCircle(cx, cy, 9f, dotStroke)
        }
        return out
    }

    private fun computeHistogram(pixels: IntArray): RgbHistogram {
        val bins = 64
        val r = FloatArray(bins)
        val g = FloatArray(bins)
        val b = FloatArray(bins)
        val stride = max(1, pixels.size / 12000)
        var i = 0
        while (i < pixels.size) {
            val px = pixels[i]
            if ((px ushr 24) >= 8) {
                r[((px ushr 16) and 0xFF) ushr 2]++
                g[((px ushr 8) and 0xFF) ushr 2]++
                b[(px and 0xFF) ushr 2]++
            }
            i += stride
        }
        var peak = 1f
        for (k in 1 until bins - 1) {
            if (r[k] > peak) peak = r[k]
            if (g[k] > peak) peak = g[k]
            if (b[k] > peak) peak = b[k]
        }
        for (k in 0 until bins) {
            r[k] = min(1f, r[k] / peak)
            g[k] = min(1f, g[k] / peak)
            b[k] = min(1f, b[k] / peak)
        }
        return RgbHistogram(r, g, b)
    }

    private fun extractPalette(orig: IntArray, inv: IntArray, maxColors: Int): List<PalettePair> {
        class Bucket(var count: Int = 0, var or: Long = 0, var og: Long = 0, var ob: Long = 0, var ir: Long = 0, var ig: Long = 0, var ib: Long = 0)
        val map = HashMap<Int, Bucket>()
        val stride = max(1, orig.size / 3600)
        var i = 0
        while (i < orig.size) {
            val op = orig[i]
            if ((op ushr 24) >= 120) {
                val r = (op ushr 16) and 0xFF
                val g = (op ushr 8) and 0xFF
                val b = op and 0xFF
                val ip = inv[i]
                val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
                val bk = map.getOrPut(key) { Bucket() }
                bk.count++
                bk.or += r; bk.og += g; bk.ob += b
                bk.ir += (ip ushr 16) and 0xFF
                bk.ig += (ip ushr 8) and 0xFF
                bk.ib += ip and 0xFF
            }
            i += stride
        }
        val picked = mutableListOf<PalettePair>()
        for (b in map.values.sortedByDescending { it.count }) {
            val oc = RgbColor((b.or / b.count).toInt(), (b.og / b.count).toInt(), (b.ob / b.count).toInt())
            val ic = RgbColor((b.ir / b.count).toInt(), (b.ig / b.count).toInt(), (b.ib / b.count).toInt())
            val tooClose = picked.any { p ->
                val dr = p.original.r - oc.r
                val dg = p.original.g - oc.g
                val db = p.original.b - oc.b
                dr * dr + dg * dg + db * db < 2400
            }
            if (!tooClose) {
                picked.add(PalettePair(oc, ic))
                if (picked.size >= maxColors) break
            }
        }
        return picked
    }
}
