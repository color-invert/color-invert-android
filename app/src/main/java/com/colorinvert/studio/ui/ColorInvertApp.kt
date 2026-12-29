package com.colorinvert.studio.ui

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.colorinvert.studio.R
import com.colorinvert.studio.ui.screens.AfterimageScreen
import com.colorinvert.studio.ui.screens.ColorToolsScreen
import com.colorinvert.studio.ui.screens.CvdScreen
import com.colorinvert.studio.ui.screens.ImageLabScreen
import com.colorinvert.studio.ui.theme.ColorInvertTheme
import com.colorinvert.studio.ui.theme.OpticalInverseGold
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorInvertApp(
    incomingSharedUri: Uri?,
    onSharedUriConsumed: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    var darkroom by rememberSaveable { mutableStateOf(systemDark) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(incomingSharedUri) {
        if (incomingSharedUri != null) {
            selectedTab = 0
        }
    }

    val notify: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    ColorInvertTheme(darkroom = darkroom) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandMark()
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { darkroom = !darkroom }) {
                            Icon(
                                imageVector = if (darkroom) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "Toggle darkroom theme"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Outlined.Contrast, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_photo)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_colors)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Outlined.Visibility, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_cvd)) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Outlined.AutoFixHigh, contentDescription = null) },
                        label = { Text(stringResource(R.string.tab_illusion)) }
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> ImageLabScreen(
                        incomingSharedUri = incomingSharedUri,
                        onSharedUriConsumed = onSharedUriConsumed,
                        onNotify = notify
                    )
                    1 -> ColorToolsScreen(onNotify = notify)
                    2 -> CvdScreen(onNotify = notify)
                    3 -> AfterimageScreen(onNotify = notify)
                }
            }
        }
    }
}

@Composable
private fun BrandMark() {
    val ink = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(28.dp)) {
        val w = size.width
        drawRoundRect(color = ink, cornerRadius = CornerRadius(w * 0.22f, w * 0.22f))
        val r = w * 0.31f
        val center = Offset(w / 2f, w / 2f)
        drawCircle(color = bg, radius = r, center = center, style = Stroke(width = w * 0.055f))
        drawArc(
            color = bg,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f)
        )
        val innerR = w * 0.19f
        drawArc(
            color = accent,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - innerR, center.y - innerR),
            size = Size(innerR * 2f, innerR * 2f)
        )
        drawArc(
            color = OpticalInverseGold,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(center.x - innerR, center.y - innerR),
            size = Size(innerR * 2f, innerR * 2f)
        )
    }
}
