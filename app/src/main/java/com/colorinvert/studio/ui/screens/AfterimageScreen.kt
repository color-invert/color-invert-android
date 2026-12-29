package com.colorinvert.studio.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorinvert.studio.engine.GalleryExporter
import com.colorinvert.studio.engine.ImageEngine
import com.colorinvert.studio.engine.SampleGenerator
import com.colorinvert.studio.engine.SamplePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class IllusionPhase { IDLE, STARING, REVEAL }

@Composable
fun AfterimageScreen(onNotify: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf(SampleGenerator.load(context, SamplePreset.LANDSCAPE)) }
    var chromaBoost by remember { mutableFloatStateOf(165f) }
    var durationSec by remember { mutableFloatStateOf(15f) }
    var frames by remember { mutableStateOf<Pair<Bitmap, Bitmap>?>(null) }

    var phase by remember { mutableStateOf(IllusionPhase.IDLE) }
    var secondsLeft by remember { mutableIntStateOf(15) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    GalleryExporter.loadBitmapFromUri(context, uri, maxSide = 960)
                }
                if (bmp != null) {
                    phase = IllusionPhase.IDLE
                    sourceBitmap = bmp
                }
            }
        }
    }

    LaunchedEffect(sourceBitmap, chromaBoost) {
        frames = withContext(Dispatchers.Default) {
            ImageEngine.buildAfterimagePair(sourceBitmap, chromaBoost)
        }
    }

    LaunchedEffect(phase) {
        if (phase == IllusionPhase.STARING) {
            secondsLeft = durationSec.roundToInt()
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft -= 1
            }
            phase = IllusionPhase.REVEAL
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Negative Afterimage Lab", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Stare at the center dot on the oversaturated negative for 15 seconds — when it flips to 100% black & white, your retina paints it in full vivid color.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                val aspect = (sourceBitmap.width.toFloat() / sourceBitmap.height.toFloat()).coerceIn(0.65f, 2.0f)
                val shownBitmap = when (phase) {
                    IllusionPhase.REVEAL -> frames?.second
                    else -> frames?.first
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .background(Color(0xFF14171F)),
                    contentAlignment = Alignment.Center
                ) {
                    if (shownBitmap != null) {
                        Image(
                            bitmap = shownBitmap.asImageBitmap(),
                            contentDescription = "Afterimage optical illusion frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    // Center fixation dot
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF14171F))
                            .border(2.5.dp, Color.White, CircleShape)
                    )
                    if (phase == IllusionPhase.STARING) {
                        Text(
                            text = "${secondsLeft}s",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xCC14171F))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                val caption = when (phase) {
                    IllusionPhase.IDLE -> "Tap Start Illusion and focus steadily on the center dot."
                    IllusionPhase.STARING -> "Keep staring at the dot without moving your eyes (${secondsLeft}s)…"
                    IllusionPhase.REVEAL -> "This photo is 100% grayscale! Look away from the dot to break the illusion."
                }
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledSlider("Fixation duration", durationSec, 8f..25f, "${durationSec.roundToInt()}s") {
                    durationSec = it
                }
                LabeledSlider("Opponent chroma boost", chromaBoost, 100f..240f, "${chromaBoost.roundToInt()}%") {
                    chromaBoost = it
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { phase = IllusionPhase.STARING }
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start ${durationSec.roundToInt()}s")
                    }
                    OutlinedButton(onClick = { phase = IllusionPhase.IDLE }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val pair = frames ?: return@OutlinedButton
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    val card = ImageEngine.composeAfterimageCard(pair.first, pair.second)
                                    GalleryExporter.saveToGallery(context, card, "afterimage_illusion")
                                }
                                onNotify(if (ok) "Saved illusion card to Gallery" else "Save failed")
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Card")
                    }
                }
            }
        }
    }
}
