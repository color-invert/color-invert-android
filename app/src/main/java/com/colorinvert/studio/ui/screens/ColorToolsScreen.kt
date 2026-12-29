package com.colorinvert.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorinvert.studio.engine.ColorMath
import com.colorinvert.studio.engine.RgbColor
import com.colorinvert.studio.ui.theme.FailRed
import com.colorinvert.studio.ui.theme.PassGreen
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun ColorToolsScreen(onNotify: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current

    var baseColor by remember { mutableStateOf(RgbColor(22, 50, 166)) }
    var hexInput by remember { mutableStateOf("#1632A6") }

    var fgColor by remember { mutableStateOf(RgbColor(30, 64, 255)) }
    var bgColor by remember { mutableStateOf(RgbColor(255, 255, 255)) }
    var fgText by remember { mutableStateOf("#1E40FF") }
    var bgText by remember { mutableStateOf("#FFFFFF") }

    val rgbInv = remember(baseColor) { ColorMath.invertRgbMath(baseColor) }
    val oklchInv = remember(baseColor) { ColorMath.invertOklchLightness(baseColor) }
    val hueComp = remember(baseColor) { ColorMath.invertHueComplement(baseColor) }

    val ratio = remember(fgColor, bgColor) { ColorMath.contrastRatio(fgColor, bgColor) }

    fun copyValue(text: String) {
        clipboard.setText(AnnotatedString(text))
        onNotify("Copied $text")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Color Code Inverter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(baseColor.toArgb()))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { value ->
                            hexInput = value
                            ColorMath.parseHex(value)?.let { baseColor = it }
                        },
                        label = { Text("HEX Color") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        val rnd = RgbColor(Random.nextInt(256), Random.nextInt(256), Random.nextInt(256))
                        baseColor = rnd
                        hexInput = ColorMath.toHex(rnd)
                    }) {
                        Text("Random")
                    }
                }

                LabeledSlider("Red", baseColor.r.toFloat(), 0f..255f, "${baseColor.r}") {
                    baseColor = baseColor.copy(r = it.roundToInt())
                    hexInput = ColorMath.toHex(baseColor)
                }
                LabeledSlider("Green", baseColor.g.toFloat(), 0f..255f, "${baseColor.g}") {
                    baseColor = baseColor.copy(g = it.roundToInt())
                    hexInput = ColorMath.toHex(baseColor)
                }
                LabeledSlider("Blue", baseColor.b.toFloat(), 0f..255f, "${baseColor.b}") {
                    baseColor = baseColor.copy(b = it.roundToInt())
                    hexInput = ColorMath.toHex(baseColor)
                }
            }
        }

        // 4 Swatch Cards
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SwatchResultCard("Original", "Input color", baseColor, baseColor, ::copyValue)
            SwatchResultCard("RGB Mathematical Inverse", "255 - R, 255 - G, 255 - B", rgbInv, baseColor, ::copyValue)
            SwatchResultCard("OKLCH Lightness Inverse", "Flips L -> 1 - L (Dark Mode)", oklchInv, baseColor, ::copyValue)
            SwatchResultCard("180° Hue Complement", "Opposite wheel hue", hueComp, baseColor, ::copyValue)
        }

        Spacer(Modifier.height(4.dp))
        Text("WCAG 2.1 Contrast Checker", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = fgText,
                        onValueChange = { v ->
                            fgText = v
                            ColorMath.parseHex(v)?.let { fgColor = it }
                        },
                        label = { Text("Text HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bgText,
                        onValueChange = { v ->
                            bgText = v
                            ColorMath.parseHex(v)?.let { bgColor = it }
                        },
                        label = { Text("Background HEX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val tmp = fgColor
                            fgColor = bgColor
                            bgColor = tmp
                            fgText = ColorMath.toHex(fgColor)
                            bgText = ColorMath.toHex(bgColor)
                        }
                    ) { Text("Swap") }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            fgColor = ColorMath.invertRgbMath(fgColor)
                            bgColor = ColorMath.invertRgbMath(bgColor)
                            fgText = ColorMath.toHex(fgColor)
                            bgText = ColorMath.toHex(bgColor)
                        }
                    ) { Text("Invert Pair") }
                }

                Text(
                    text = String.format("%.2f : 1", ratio),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WcagBadge("AA Normal (4.5)", ratio >= 4.5, Modifier.weight(1f))
                    WcagBadge("AA Large (3.0)", ratio >= 3.0, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WcagBadge("AAA Normal (7.0)", ratio >= 7.0, Modifier.weight(1f))
                    WcagBadge("AAA Large (4.5)", ratio >= 4.5, Modifier.weight(1f))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            fgColor = ColorMath.findAccessibleColor(fgColor, bgColor, 4.5)
                            fgText = ColorMath.toHex(fgColor)
                            onNotify("Adjusted to WCAG AA (${ColorMath.toHex(fgColor)})")
                        }
                    ) { Text("Auto-fix AA") }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            fgColor = ColorMath.findAccessibleColor(fgColor, bgColor, 7.0)
                            fgText = ColorMath.toHex(fgColor)
                            onNotify("Adjusted to WCAG AAA (${ColorMath.toHex(fgColor)})")
                        }
                    ) { Text("Auto-fix AAA") }
                }

                // Live UI Typography Specimen
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(bgColor.toArgb()))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Readable optical contrast",
                        color = Color(fgColor.toArgb()),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Verify body typography and controls against WCAG 2.1 luminance thresholds in light and dark themes.",
                        color = Color(fgColor.toArgb()),
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SwatchResultCard(
    title: String,
    subtitle: String,
    color: RgbColor,
    base: RgbColor,
    onCopy: (String) -> Unit
) {
    val hex = ColorMath.toHex(color)
    val onSwatch = if (ColorMath.contrastRatio(color, RgbColor(255, 255, 255)) >=
        ColorMath.contrastRatio(color, RgbColor(20, 23, 31))
    ) Color.White else Color(0xFF14171F)

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(color.toArgb()))
                    .clickable { onCopy(hex) }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(title, color = onSwatch, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(subtitle, color = onSwatch.copy(alpha = 0.85f), fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(hex, color = onSwatch, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    if (color != base) {
                        Text(
                            String.format("vs orig %.1f:1", ColorMath.contrastRatio(base, color)),
                            color = onSwatch.copy(alpha = 0.85f),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    ColorMath.formatRgb(color),
                    ColorMath.formatHsl(color),
                    ColorMath.formatOklch(color)
                ).forEach { code ->
                    Text(
                        text = code,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onCopy(code) }
                            .padding(vertical = 3.dp, horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WcagBadge(label: String, pass: Boolean, modifier: Modifier = Modifier) {
    val bg = if (pass) PassGreen.copy(alpha = 0.14f) else FailRed.copy(alpha = 0.14f)
    val fg = if (pass) PassGreen else FailRed
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Text(if (pass) "PASS" else "FAIL", color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
