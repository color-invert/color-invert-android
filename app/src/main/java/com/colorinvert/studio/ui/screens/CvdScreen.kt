package com.colorinvert.studio.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorinvert.studio.engine.ColorMath
import com.colorinvert.studio.engine.CvdProfile
import com.colorinvert.studio.engine.GalleryExporter
import com.colorinvert.studio.engine.ImageEngine
import com.colorinvert.studio.engine.RgbColor
import com.colorinvert.studio.engine.SampleGenerator
import com.colorinvert.studio.engine.SamplePreset
import com.colorinvert.studio.ui.theme.OpticalInverseGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun CvdScreen(onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf(SampleGenerator.load(context, SamplePreset.CVD_CHART)) }
    var simulatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var profile by remember { mutableStateOf(CvdProfile.DEUTERANOPIA) }
    var severity by remember { mutableFloatStateOf(100f) }
    var isSplit by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    GalleryExporter.loadBitmapFromUri(context, uri)
                }
                if (bmp != null) sourceBitmap = bmp
            }
        }
    }

    LaunchedEffect(sourceBitmap, profile, severity) {
        simulatedBitmap = withContext(Dispatchers.Default) {
            ImageEngine.simulateCvdBitmap(sourceBitmap, profile, severity)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                SegmentedButton(
                    selected = !isSplit,
                    onClick = { isSplit = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = {},
                    modifier = Modifier.height(40.dp)
                ) { Text("Full", maxLines = 1, softWrap = false, fontSize = 13.sp) }
                SegmentedButton(
                    selected = isSplit,
                    onClick = { isSplit = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = {},
                    modifier = Modifier.height(40.dp)
                ) { Text("Split", maxLines = 1, softWrap = false, fontSize = 13.sp) }
            }

            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Load Photo", maxLines = 1, softWrap = false, fontSize = 13.sp)
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                val aspect = (sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()).coerceIn(0.65f, 2.0f)
                val origImg = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
                val simImg = remember(simulatedBitmap) { simulatedBitmap?.asImageBitmap() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .pointerInput(isSplit) {
                            if (isSplit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    splitFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        if (simImg != null) {
                            drawImage(simImg, dstSize = dst)
                            if (isSplit) {
                                val sx = size.width * splitFraction
                                clipRect(right = sx) {
                                    drawImage(origImg, dstSize = dst)
                                }
                                drawLine(
                                    color = OpticalInverseGold,
                                    start = Offset(sx, 0f),
                                    end = Offset(sx, size.height),
                                    strokeWidth = 3.dp.toPx()
                                )
                            }
                        } else {
                            drawImage(origImg, dstSize = dst)
                        }
                    }
                }

                // Live status palette strip
                val testColors = listOf(
                    RgbColor(220, 38, 38),
                    RgbColor(22, 163, 74),
                    RgbColor(234, 179, 8),
                    RgbColor(37, 99, 235),
                    RgbColor(147, 51, 234)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .horizontalScroll(rememberScrollState())
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    testColors.forEach { c ->
                        val sim = ColorMath.simulateCvdColor(c, profile, severity / 100.0)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.size(24.dp, 14.dp).clip(RoundedCornerShape(999.dp))) {
                                Box(Modifier.weight(1f).fillMaxSize().background(Color(c.toArgb())))
                                Box(Modifier.weight(1f).fillMaxSize().background(Color(sim.toArgb())))
                            }
                            Text(ColorMath.toHex(sim), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${profile.label} · ${profile.shortNote}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CvdProfile.entries.forEach { p ->
                        FilterChip(
                            selected = profile == p,
                            onClick = { profile = p },
                            label = { Text(p.label) }
                        )
                    }
                }

                LabeledSlider(
                    label = "Simulation severity",
                    value = severity,
                    range = 0f..100f,
                    valueText = "${severity.roundToInt()}%"
                ) { severity = it }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SamplePreset.CVD_CHART, SamplePreset.UI_DARK, SamplePreset.LANDSCAPE).forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { sourceBitmap = SampleGenerator.load(context, preset) },
                            label = { Text(preset.label, fontSize = 12.sp) }
                        )
                    }
                }

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val bmp = simulatedBitmap ?: return@Button
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                GalleryExporter.saveToGallery(context, bmp, "cvd_${profile.name.lowercase()}")
                            }
                            onNotify(if (ok) "Saved simulated PNG to Gallery" else "Save failed")
                        }
                    }
                ) {
                    Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Simulated PNG")
                }
            }
        }
    }
}
