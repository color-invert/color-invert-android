package com.colorinvert.studio.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorinvert.studio.engine.ColorMath
import com.colorinvert.studio.engine.GalleryExporter
import com.colorinvert.studio.engine.ImageEngine
import com.colorinvert.studio.engine.InvertMode
import com.colorinvert.studio.engine.InvertParams
import com.colorinvert.studio.engine.ProcessedResult
import com.colorinvert.studio.engine.RgbColor
import com.colorinvert.studio.engine.RgbHistogram
import com.colorinvert.studio.engine.SampleGenerator
import com.colorinvert.studio.engine.SamplePreset
import com.colorinvert.studio.ui.theme.OpticalInverseGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ImageLabScreen(
    incomingSharedUri: Uri?,
    onSharedUriConsumed: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var activeSample by remember { mutableStateOf<SamplePreset?>(SamplePreset.LANDSCAPE) }
    var sourceBitmap by remember { mutableStateOf(SampleGenerator.load(context, SamplePreset.LANDSCAPE)) }
    var params by remember { mutableStateOf(InvertParams()) }
    var processed by remember { mutableStateOf<ProcessedResult?>(null) }

    var isLensMode by remember { mutableStateOf(false) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var lensX by remember { mutableFloatStateOf(0.5f) }
    var lensY by remember { mutableFloatStateOf(0.5f) }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    GalleryExporter.loadBitmapFromUri(context, uri)
                }
                if (loaded != null) {
                    activeSample = null
                    sourceBitmap = loaded
                } else {
                    onNotify("Could not decode selected image")
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            activeSample = null
            sourceBitmap = bmp.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

    LaunchedEffect(incomingSharedUri) {
        if (incomingSharedUri != null) {
            val loaded = withContext(Dispatchers.IO) {
                GalleryExporter.loadBitmapFromUri(context, incomingSharedUri)
            }
            if (loaded != null) {
                activeSample = null
                sourceBitmap = loaded
                onNotify("Loaded shared image")
            }
            onSharedUriConsumed()
        }
    }

    LaunchedEffect(sourceBitmap, params) {
        processed = withContext(Dispatchers.Default) {
            ImageEngine.processBitmap(sourceBitmap, params)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // View mode switcher + quick Gallery / Camera (uniform 40dp optical toolbar)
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
                    selected = !isLensMode,
                    onClick = { isLensMode = false },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    icon = {},
                    modifier = Modifier.height(40.dp)
                ) {
                    Text("Split", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                }
                SegmentedButton(
                    selected = isLensMode,
                    onClick = { isLensMode = true },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    icon = {},
                    modifier = Modifier.height(40.dp)
                ) {
                    Text("X-Ray", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    galleryPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("Gallery", maxLines = 1, softWrap = false, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = { cameraLauncher.launch(null) },
                modifier = Modifier.height(40.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Outlined.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(18.dp))
            }
        }

        // Interactive Optical Viewport (Split Curtain / X-Ray Spotlight Lens)
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                val aspect = (sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()).coerceIn(0.65f, 2.0f)
                val origImg = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
                val invImg = remember(processed?.bitmap) { processed?.bitmap?.asImageBitmap() }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(isLensMode) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                if (isLensMode) {
                                    lensX = (change.position.x / w).coerceIn(0.05f, 0.95f)
                                    lensY = (change.position.y / h).coerceIn(0.05f, 0.95f)
                                } else {
                                    splitFraction = (change.position.x / w).coerceIn(0f, 1f)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        if (invImg != null) {
                            if (!isLensMode) {
                                drawImage(image = invImg, dstSize = dstSize)
                                val splitX = size.width * splitFraction
                                clipRect(right = splitX) {
                                    drawImage(image = origImg, dstSize = dstSize)
                                }
                                drawLine(
                                    color = OpticalInverseGold,
                                    start = Offset(splitX, 0f),
                                    end = Offset(splitX, size.height),
                                    strokeWidth = 3.dp.toPx()
                                )
                                val handleY = size.height / 2f
                                val handleR = 16.dp.toPx()
                                drawCircle(
                                    color = Color(0xFF14171F),
                                    radius = handleR,
                                    center = Offset(splitX, handleY)
                                )
                                drawCircle(
                                    color = OpticalInverseGold,
                                    radius = handleR,
                                    center = Offset(splitX, handleY),
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                                val arrW = 4.dp.toPx()
                                val arrH = 4.5.dp.toPx()
                                val gap = 3.dp.toPx()
                                val arrows = Path().apply {
                                    // Left chevron
                                    moveTo(splitX - gap, handleY - arrH)
                                    lineTo(splitX - gap - arrW, handleY)
                                    lineTo(splitX - gap, handleY + arrH)
                                    // Right chevron
                                    moveTo(splitX + gap, handleY - arrH)
                                    lineTo(splitX + gap + arrW, handleY)
                                    lineTo(splitX + gap, handleY + arrH)
                                }
                                drawPath(arrows, color = Color.White, style = Stroke(width = 2.dp.toPx()))
                            } else {
                                drawImage(image = origImg, dstSize = dstSize)
                                val cx = size.width * lensX
                                val cy = size.height * lensY
                                val radius = min(size.width, size.height) * 0.28f
                                val circlePath = Path().apply {
                                    addOval(
                                        androidx.compose.ui.geometry.Rect(
                                            cx - radius, cy - radius, cx + radius, cy + radius
                                        )
                                    )
                                }
                                clipPath(circlePath) {
                                    drawImage(image = invImg, dstSize = dstSize)
                                }
                                drawCircle(
                                    color = OpticalInverseGold,
                                    radius = radius,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 3.dp.toPx())
                                )
                            }
                        } else {
                            drawImage(image = origImg, dstSize = dstSize)
                        }
                    }
                }

                // Extracted Dominant Palette Strip (Original -> Inverted)
                val palette = processed?.palette.orEmpty()
                if (palette.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        palette.forEach { pair ->
                            val invHex = ColorMath.toHex(pair.inverted)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                    .clickable {
                                        clipboard.setText(AnnotatedString(invHex))
                                        onNotify("Copied $invHex")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .size(width = 24.dp, height = 14.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                ) {
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(pair.original.toArgb())))
                                    Box(Modifier.weight(1f).fillMaxSize().background(Color(pair.inverted.toArgb())))
                                }
                                Text(invHex, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Built-in test samples + processing ms
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        SamplePreset.LANDSCAPE,
                        SamplePreset.UI_DARK,
                        SamplePreset.FILM_35MM,
                        SamplePreset.BLUEPRINT
                    ).forEach { preset ->
                        FilterChip(
                            selected = activeSample == preset,
                            onClick = {
                                activeSample = preset
                                sourceBitmap = SampleGenerator.load(context, preset)
                                if (preset == SamplePreset.UI_DARK) {
                                    params = params.copy(mode = InvertMode.HUE_PRESERVE)
                                } else if (preset == SamplePreset.FILM_35MM) {
                                    params = params.copy(mode = InvertMode.FILM_C41)
                                }
                            },
                            label = { Text(preset.label, fontSize = 12.sp) }
                        )
                    }
                    processed?.let { res ->
                        Text(
                            text = "${sourceBitmap.width}×${sourceBitmap.height} · ${res.elapsedMs}ms",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live Output RGB Histogram
        processed?.histogram?.let { hist ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Output RGB Histogram", style = MaterialTheme.typography.labelMedium)
                        Text("R · G · B", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    HistogramView(hist)
                }
            }
        }

        // Inversion Modes (Core + Creative Studio)
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Optical Modes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InvertMode.entries.filter { !it.isCreative }.forEach { mode ->
                        FilterChip(
                            selected = params.mode == mode,
                            onClick = { params = params.copy(mode = mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("Creative Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InvertMode.entries.filter { it.isCreative }.forEach { mode ->
                        FilterChip(
                            selected = params.mode == mode,
                            onClick = { params = params.copy(mode = mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                if (params.mode == InvertMode.SOLARIZE) {
                    LabeledSlider(
                        label = "Solarize threshold",
                        value = params.solarizeThreshold.toFloat(),
                        range = 16f..240f,
                        valueText = "${params.solarizeThreshold}",
                        onValueChange = { params = params.copy(solarizeThreshold = it.roundToInt()) }
                    )
                }

                if (params.mode == InvertMode.DUOTONE) {
                    val presets = listOf(
                        Triple("Coral", RgbColor(14, 18, 38), RgbColor(255, 90, 54)),
                        Triple("Acid", RgbColor(11, 15, 20), RgbColor(198, 255, 0)),
                        Triple("Cobalt", RgbColor(17, 26, 74), RgbColor(255, 225, 105)),
                        Triple("Moss", RgbColor(16, 42, 34), RgbColor(244, 232, 193))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { (name, dark, light) ->
                            FilterChip(
                                selected = params.duotoneDark == dark && params.duotoneLight == light,
                                onClick = { params = params.copy(duotoneDark = dark, duotoneLight = light) },
                                label = { Text(name) }
                            )
                        }
                    }
                }

                LabeledSlider("Strength", params.strength, 0f..100f, "${params.strength.roundToInt()}%") {
                    params = params.copy(strength = it)
                }
                LabeledSlider("Brightness", params.brightness, -80f..80f, "${params.brightness.roundToInt()}") {
                    params = params.copy(brightness = it)
                }
                LabeledSlider("Contrast", params.contrast, -80f..80f, "${params.contrast.roundToInt()}") {
                    params = params.copy(contrast = it)
                }
                LabeledSlider("Saturation", params.saturation, -100f..100f, "${params.saturation.roundToInt()}") {
                    params = params.copy(saturation = it)
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = params.invertR, onClick = { params = params.copy(invertR = !params.invertR) }, label = { Text("R") })
                    FilterChip(selected = params.invertG, onClick = { params = params.copy(invertG = !params.invertG) }, label = { Text("G") })
                    FilterChip(selected = params.invertB, onClick = { params = params.copy(invertB = !params.invertB) }, label = { Text("B") })
                    FilterChip(selected = params.autoContrast, onClick = { params = params.copy(autoContrast = !params.autoContrast) }, label = { Text("Auto-Contrast") })
                }
            }
        }

        // Export & Native Share Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                modifier = Modifier.weight(1f),
                onClick = {
                    val bmp = processed?.bitmap ?: return@Button
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            GalleryExporter.saveToGallery(context, bmp, "colorinvert_${params.mode.name.lowercase()}")
                        }
                        onNotify(if (ok) "Saved to Pictures/ColorInvert" else "Save failed")
                    }
                }
            ) {
                Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save PNG")
            }

            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val inv = processed?.bitmap ?: return@OutlinedButton
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            val card = ImageEngine.composeSplitComparison(
                                original = sourceBitmap,
                                inverted = inv,
                                isLensMode = isLensMode,
                                splitFraction = splitFraction,
                                lensXFraction = lensX,
                                lensYFraction = lensY
                            )
                            GalleryExporter.saveToGallery(context, card, "colorinvert_compare")
                        }
                        onNotify(if (ok) "Saved split card to Gallery" else "Save failed")
                    }
                }
            ) {
                Text("Save Split")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val bmp = processed?.bitmap ?: return@OutlinedButton
                    GalleryExporter.shareBitmap(context, bmp, "colorinvert_${params.mode.name.lowercase()}")
                }
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
            OutlinedButton(
                onClick = {
                    params = InvertParams()
                    splitFraction = 0.5f
                    lensX = 0.5f
                    lensY = 0.5f
                }
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset")
            }
        }
    }
}

@Composable
private fun HistogramView(hist: RgbHistogram) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val w = size.width
        val h = size.height
        fun drawCurve(bins: FloatArray, stroke: Color, fill: Color) {
            val path = Path().apply {
                moveTo(0f, h)
                for (i in bins.indices) {
                    val x = i.toFloat() / (bins.size - 1) * w
                    val y = h - bins[i] * (h - 4f)
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(path, color = fill)
            drawPath(path, color = stroke, style = Stroke(width = 1.5.dp.toPx()))
        }
        drawCurve(hist.r, Color(0xD9EF4444), Color(0x28EF4444))
        drawCurve(hist.g, Color(0xD922C55E), Color(0x2822C55E))
        drawCurve(hist.b, Color(0xD93B82F6), Color(0x283B82F6))
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
