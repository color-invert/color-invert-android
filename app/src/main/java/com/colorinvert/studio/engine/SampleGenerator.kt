package com.colorinvert.studio.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.colorinvert.studio.R

enum class SamplePreset(val label: String) {
    LANDSCAPE("Macaw"),
    UI_DARK("UI Dark Mode"),
    FILM_35MM("35mm Film"),
    BLUEPRINT("Blueprint"),
    CVD_CHART("CVD Flat-Lay")
}

object SampleGenerator {

    fun load(context: Context, preset: SamplePreset): Bitmap {
        val resId = when (preset) {
            SamplePreset.LANDSCAPE -> R.drawable.sample_photo
            SamplePreset.UI_DARK -> R.drawable.sample_ui
            SamplePreset.FILM_35MM -> R.drawable.sample_film
            SamplePreset.BLUEPRINT -> R.drawable.sample_blueprint
            SamplePreset.CVD_CHART -> R.drawable.sample_cvd
        }
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: create(preset)
    }

    fun create(preset: SamplePreset, w: Int = 960, h: Int = 600): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        when (preset) {
            SamplePreset.LANDSCAPE -> drawLandscape(c, w.toFloat(), h.toFloat(), p)
            SamplePreset.UI_DARK -> drawUiDashboard(c, w.toFloat(), h.toFloat(), p)
            SamplePreset.FILM_35MM -> {
                val positive = create(SamplePreset.LANDSCAPE, w, h)
                val px = IntArray(w * h)
                positive.getPixels(px, 0, w, 0, 0, w, h)
                for (i in px.indices) {
                    val v = px[i]
                    val ir = 1.0 - ((v ushr 16) and 0xFF) / 255.0
                    val ig = 1.0 - ((v ushr 8) and 0xFF) / 255.0
                    val ib = 1.0 - (v and 0xFF) / 255.0
                    val r = ((0.36 + ir * 0.56) * 255).toInt().coerceIn(0, 255)
                    val g = ((0.18 + ig * 0.42) * 255).toInt().coerceIn(0, 255)
                    val b = ((0.06 + ib * 0.25) * 255).toInt().coerceIn(0, 255)
                    px[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
                bmp.setPixels(px, 0, w, 0, 0, w, h)
                p.color = Color.parseColor("#8A461C")
                c.drawRect(0f, 0f, w.toFloat(), 44f, p)
                c.drawRect(0f, h - 44f, w.toFloat(), h.toFloat(), p)
                p.color = Color.parseColor("#1E1109")
                var x = 22f
                while (x < w - 20f) {
                    c.drawRect(x, 10f, x + 32f, 34f, p)
                    c.drawRect(x, h - 34f, x + 32f, h - 10f, p)
                    x += 64f
                }
            }
            SamplePreset.BLUEPRINT -> drawBlueprint(c, w.toFloat(), h.toFloat(), p)
            SamplePreset.CVD_CHART -> drawCvdChart(c, w.toFloat(), h.toFloat(), p)
        }
        return bmp
    }

    private fun drawLandscape(c: Canvas, w: Float, h: Float, p: Paint) {
        p.shader = LinearGradient(
            0f, 0f, 0f, h * 0.68f,
            intArrayOf(
                Color.parseColor("#102542"),
                Color.parseColor("#2E5B9A"),
                Color.parseColor("#F27D52"),
                Color.parseColor("#FFD166")
            ),
            floatArrayOf(0f, 0.45f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w, h, p)

        p.shader = RadialGradient(
            w * 0.62f, h * 0.48f, 170f,
            intArrayOf(Color.parseColor("#FFF8DC"), Color.parseColor("#B8FFD166"), Color.TRANSPARENT),
            floatArrayOf(0f, 0.3f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(w * 0.62f, h * 0.48f, 170f, p)
        p.shader = null

        fun drawRidge(color: String, pts: List<Pair<Float, Float>>) {
            p.color = Color.parseColor(color)
            val path = Path().apply {
                moveTo(0f, h * pts[0].second)
                for (pt in pts.drop(1)) lineTo(w * pt.first, h * pt.second)
                lineTo(w, h); lineTo(0f, h); close()
            }
            c.drawPath(path, p)
        }
        drawRidge("#31456A", listOf(0f to 0.65f, 0.16f to 0.42f, 0.34f to 0.56f, 0.52f to 0.36f, 0.74f to 0.54f, 0.9f to 0.44f, 1f to 0.56f))
        drawRidge("#1B2A44", listOf(0f to 0.72f, 0.24f to 0.52f, 0.45f to 0.67f, 0.68f to 0.5f, 0.88f to 0.66f, 1f to 0.6f))

        p.shader = LinearGradient(
            0f, h * 0.68f, 0f, h,
            intArrayOf(Color.parseColor("#D96B43"), Color.parseColor("#243B64"), Color.parseColor("#0F1B33")),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, h * 0.68f, w, h, p)
        p.shader = null

        val swatches = listOf("#D93829", "#F29F05", "#2FA84F", "#1E64F0", "#7B3FE4", "#FFFFFF", "#14171F")
        swatches.forEachIndexed { idx, hex ->
            p.color = Color.parseColor(hex)
            c.drawRect(28f + idx * 34f, h - 48f, 56f + idx * 34f, h - 26f, p)
        }
    }

    private fun drawUiDashboard(c: Canvas, w: Float, h: Float, p: Paint) {
        c.drawColor(Color.parseColor("#F7F8FA"))
        p.color = Color.WHITE
        c.drawRect(0f, 0f, 210f, h, p)
        p.color = Color.parseColor("#E3E7EE")
        c.drawRect(210f, 0f, 212f, h, p)

        p.color = Color.parseColor("#14171F")
        p.textSize = 24f; p.isFakeBoldText = true
        c.drawText("Analytics", 26f, 52f, p)

        val nav = listOf("Overview", "Traffic", "Revenue", "Alerts", "Settings")
        nav.forEachIndexed { i, label ->
            if (i == 0) {
                p.color = Color.parseColor("#EEF2FF")
                c.drawRoundRect(RectF(16f, 76f, 194f, 114f), 8f, 8f, p)
                p.color = Color.parseColor("#1E40FF")
            } else {
                p.color = Color.parseColor("#525B6C")
            }
            p.textSize = 18f; p.isFakeBoldText = i == 0
            c.drawText(label, 30f, 102f + i * 48f, p)
        }

        val metrics = listOf(
            Triple("Active Users", "48,920", "#16A34A"),
            Triple("Conversion", "4.86%", "#1E40FF"),
            Triple("Latency", "118 ms", "#D97706")
        )
        metrics.forEachIndexed { idx, (label, value, col) ->
            val x = 240f + idx * 232f
            p.color = Color.WHITE
            c.drawRoundRect(RectF(x, 76f, x + 214f, 190f), 10f, 10f, p)
            p.color = Color.parseColor("#5A6475"); p.textSize = 15f; p.isFakeBoldText = false
            c.drawText(label, x + 18f, 108f, p)
            p.color = Color.parseColor("#14171F"); p.textSize = 30f; p.isFakeBoldText = true
            c.drawText(value, x + 18f, 152f, p)
            p.color = Color.parseColor(col); p.textSize = 15f
            c.drawText("+12.4%", x + 18f, 178f, p)
        }

        p.color = Color.WHITE
        c.drawRoundRect(RectF(240f, 218f, 922f, 562f), 10f, 10f, p)
        val bars = listOf(130f, 185f, 160f, 230f, 200f, 250f, 215f, 270f, 240f)
        bars.forEachIndexed { i, bh ->
            p.color = Color.parseColor(if (i % 2 == 0) "#1E40FF" else "#0EA5E9")
            val bx = 280f + i * 68f
            c.drawRoundRect(RectF(bx, 524f - bh, bx + 38f, 524f), 6f, 6f, p)
        }
    }

    private fun drawBlueprint(c: Canvas, w: Float, h: Float, p: Paint) {
        c.drawColor(Color.WHITE)
        p.color = Color.parseColor("#E5E7EB")
        p.strokeWidth = 1f
        var x = 0f
        while (x <= w) { c.drawLine(x, 0f, x, h, p); x += 32f }
        var y = 0f
        while (y <= h) { c.drawLine(0f, y, w, y, p); y += 32f }

        p.color = Color.parseColor("#111827")
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        c.drawRect(76f, 72f, w - 76f, h - 72f, p)
        c.drawCircle(w * 0.42f, h * 0.5f, 130f, p)
        c.drawCircle(w * 0.56f, h * 0.5f, 90f, p)
        c.drawLine(110f, h * 0.5f, w - 110f, h * 0.5f, p)

        p.style = Paint.Style.FILL
        p.textSize = 24f; p.isFakeBoldText = true
        c.drawText("OPTICAL SCHEMATIC // REV 4.2", 104f, 120f, p)
        p.textSize = 18f; p.isFakeBoldText = false
        c.drawText("f = 50.0mm   N = 1.4   ISO 100", 104f, h - 98f, p)
    }

    private fun drawCvdChart(c: Canvas, w: Float, h: Float, p: Paint) {
        c.drawColor(Color.WHITE)
        p.color = Color.parseColor("#14171F")
        p.textSize = 24f; p.isFakeBoldText = true
        c.drawText("Status & Color Wheel Test", 40f, 58f, p)

        val pills = listOf(
            Triple("Error / Critical", "#DC2626", "#FFFFFF"),
            Triple("Success / Healthy", "#16A34A", "#FFFFFF"),
            Triple("Warning / Pending", "#EAB308", "#14171F"),
            Triple("Info / Active", "#2563EB", "#FFFFFF"),
            Triple("Accent / Violet", "#9333EA", "#FFFFFF")
        )
        pills.forEachIndexed { idx, (label, bg, fg) ->
            val y = 86f + idx * 58f
            p.color = Color.parseColor(bg)
            c.drawRoundRect(RectF(40f, y, 300f, y + 42f), 8f, 8f, p)
            p.color = Color.parseColor(fg); p.textSize = 18f; p.isFakeBoldText = true
            c.drawText(label, 58f, y + 28f, p)
        }

        // Color wheel on right
        val cx = w * 0.70f
        val cy = h * 0.52f
        val oval = RectF(cx - 190f, cy - 190f, cx + 190f, cy + 190f)
        for (deg in 0 until 360 step 3) {
            p.color = Color.HSVToColor(floatArrayOf(deg.toFloat(), 0.85f, 0.92f))
            c.drawArc(oval, deg.toFloat(), 4f, true, p)
        }
        p.color = Color.WHITE
        c.drawCircle(cx, cy, 78f, p)
        p.color = Color.parseColor("#16A34A")
        c.drawCircle(cx, cy, 62f, p)
        p.color = Color.parseColor("#DC2626")
        p.textSize = 58f; p.isFakeBoldText = true
        p.textAlign = Paint.Align.CENTER
        c.drawText("74", cx, cy + 20f, p)
        p.textAlign = Paint.Align.LEFT
    }
}
