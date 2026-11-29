package com.clearhome.launcher.ui

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class HorizonWallpaperStyle {
    AURORA_MOUNTAINS,
    GRADIENT_GLOW,
    RADIAL_MIST,
    SOLID,
}

private data class CuratedWallpaper(
    val id: String,
    val name: String,
    val colors: List<Long>,
    val accentHex: Long,
    val style: HorizonWallpaperStyle,
)

private val curatedWallpapers = listOf(
    CuratedWallpaper(
        id = "horizon_aurora",
        name = "Horizon Aurora",
        colors = listOf(0xFF231942, 0xFF0F172A, 0xFF042F2E),
        accentHex = 0xFF38BDF8,
        style = HorizonWallpaperStyle.AURORA_MOUNTAINS,
    ),
    CuratedWallpaper(
        id = "oled_abyss",
        name = "OLED Abyss",
        colors = listOf(0xFF000000, 0xFF050814, 0xFF000000),
        accentHex = 0xFF2DD4BF,
        style = HorizonWallpaperStyle.RADIAL_MIST,
    ),
    CuratedWallpaper(
        id = "midnight_dusk",
        name = "Midnight Dusk",
        colors = listOf(0xFF1E1B4B, 0xFF0F172A, 0xFF020617),
        accentHex = 0xFFA855F7,
        style = HorizonWallpaperStyle.GRADIENT_GLOW,
    ),
    CuratedWallpaper(
        id = "sunset_ember",
        name = "Sunset Ember",
        colors = listOf(0xFF3B0764, 0xFF831843, 0xFF1C1917),
        accentHex = 0xFFF472B6,
        style = HorizonWallpaperStyle.AURORA_MOUNTAINS,
    ),
    CuratedWallpaper(
        id = "emerald_night",
        name = "Emerald Night",
        colors = listOf(0xFF022C22, 0xFF064E3B, 0xFF090D1C),
        accentHex = 0xFF34D399,
        style = HorizonWallpaperStyle.GRADIENT_GLOW,
    ),
    CuratedWallpaper(
        id = "ocean_depth",
        name = "Ocean Depth",
        colors = listOf(0xFF0C4A6E, 0xFF0F172A, 0xFF020617),
        accentHex = 0xFF38BDF8,
        style = HorizonWallpaperStyle.RADIAL_MIST,
    ),
    CuratedWallpaper(
        id = "frosted_dawn",
        name = "Frosted Dawn",
        colors = listOf(0xFFE0E7FF, 0xFFDBEAFE, 0xFFFCE7F3),
        accentHex = 0xFF6366F1,
        style = HorizonWallpaperStyle.GRADIENT_GLOW,
    ),
    CuratedWallpaper(
        id = "pure_oled",
        name = "Pure OLED Black",
        colors = listOf(0xFF000000, 0xFF000000, 0xFF000000),
        accentHex = 0xFF000000,
        style = HorizonWallpaperStyle.SOLID,
    ),
    CuratedWallpaper(
        id = "matte_charcoal",
        name = "Matte Charcoal",
        colors = listOf(0xFF18181B, 0xFF18181B, 0xFF18181B),
        accentHex = 0xFF27272A,
        style = HorizonWallpaperStyle.SOLID,
    ),
)

@Composable
fun WallpaperPickerDialog(
    isInfiniteWallpaper: Boolean = false,
    onOpenSystemWallpaperPicker: () -> Unit,
    onWallpaperApplied: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPreset by remember { mutableStateOf<CuratedWallpaper?>(curatedWallpapers.first()) }
    var customPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var customPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var targetFlag by remember { mutableIntStateOf(WallpaperManager.FLAG_SYSTEM) } // Home, Lock, or Both
    var cropZoom by remember { mutableFloatStateOf(1f) } // 1f..3.5f pinch zoom
    var cropBiasX by remember { mutableFloatStateOf(0f) } // -1f..1f (horizontal pan)
    var cropBiasY by remember { mutableFloatStateOf(0f) } // -1f..1f (vertical pan)
    var showFullScreenCrop by remember { mutableStateOf(false) }
    var isApplying by remember { mutableStateOf(false) }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        customPhotoUri = uri
        selectedPreset = null
        cropZoom = 1f
        cropBiasX = 0f
        cropBiasY = 0f
        scope.launch(Dispatchers.IO) {
            val bmp = decodeScaledBitmapFromUri(context, uri, 1200, 2200)
            withContext(Dispatchers.Main) {
                customPreviewBitmap = bmp
                if (bmp != null) {
                    showFullScreenCrop = true
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Horizon Wallpapers",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Pick a photo or choose a curated Horizon backdrop",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Live Phone Wallpaper Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewAlignment = if (isInfiniteWallpaper) {
                        Alignment.Center
                    } else {
                        BiasAlignment(cropBiasX, cropBiasY)
                    }
                    val effectiveZoom = if (isInfiniteWallpaper) 1f else cropZoom
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(24.dp),
                            )
                            .then(
                                if (!isInfiniteWallpaper) {
                                    Modifier.pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            cropZoom = (cropZoom * zoom).coerceIn(1f, 3.5f)
                                            // Dragging image right reveals the left side (decreases bias)
                                            val panScale = (0.45f * cropZoom).coerceAtLeast(0.45f)
                                            cropBiasX = (cropBiasX - (pan.x / (w * panScale))).coerceIn(-1f, 1f)
                                            cropBiasY = (cropBiasY - (pan.y / (h * panScale))).coerceIn(-1f, 1f)
                                        }
                                    }
                                } else Modifier
                            ),
                    ) {
                        val photoBmp = customPreviewBitmap
                        val preset = selectedPreset
                        val zoomModifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = effectiveZoom
                                scaleY = effectiveZoom
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = (cropBiasX + 1f) / 2f,
                                    pivotFractionY = (cropBiasY + 1f) / 2f,
                                )
                            }
                        if (photoBmp != null) {
                            Image(
                                bitmap = photoBmp.asImageBitmap(),
                                contentDescription = "Selected photo wallpaper",
                                contentScale = ContentScale.Crop,
                                alignment = previewAlignment,
                                modifier = zoomModifier,
                            )
                        } else if (preset != null) {
                            val rendered = remember(preset.id) {
                                renderCuratedWallpaperBitmap(preset, 480, 640)
                            }
                            Image(
                                bitmap = rendered.asImageBitmap(),
                                contentDescription = preset.name,
                                contentScale = ContentScale.Crop,
                                alignment = previewAlignment,
                                modifier = zoomModifier,
                            )
                        }

                        // Mini simulated Home overlay (clock + dock icons) so you see how it looks behind icons
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "9:41",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.42f),
                                    modifier = if (customPreviewBitmap != null) {
                                        Modifier.clip(RoundedCornerShape(10.dp)).clickable { showFullScreenCrop = true }
                                    } else Modifier,
                                ) {
                                    Text(
                                        text = if (customPreviewBitmap != null) "Full-Screen Crop" else (preset?.name ?: "Gallery Photo"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            // Manual pan & pinch-zoom hint / Reset pill (ignored if Infinite Scrolling is on)
                            val isAdjusted = cropZoom > 1.02f || cropBiasX != 0f || cropBiasY != 0f
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.48f),
                                    modifier = if (!isInfiniteWallpaper && isAdjusted) {
                                        Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                                            cropZoom = 1f
                                            cropBiasX = 0f
                                            cropBiasY = 0f
                                        }
                                    } else Modifier,
                                ) {
                                    Text(
                                        text = when {
                                            isInfiniteWallpaper -> "Infinite Scrolling on • Auto-centered"
                                            isAdjusted -> "${String.format(java.util.Locale.US, "%.1f", cropZoom)}× • Tap to Reset"
                                            else -> "Drag & pinch to crop wallpaper"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }

                                // Mini simulated dock
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.Black.copy(alpha = 0.28f))
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    listOf(Color(0xFF22C55E), Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFF472B6)).forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(c),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Target selector: Home / Lock / Both + Apply button
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val targets = listOf(
                            "Home" to WallpaperManager.FLAG_SYSTEM,
                            "Lock" to WallpaperManager.FLAG_LOCK,
                            "Home & Lock" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
                        )
                        targets.forEach { (label, flag) ->
                            val selected = targetFlag == flag
                            if (selected) {
                                FilledTonalButton(
                                    onClick = { targetFlag = flag },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { targetFlag = flag },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (isApplying) return@Button
                            isApplying = true
                            val preset = selectedPreset
                            val uri = customPhotoUri
                            val flag = targetFlag
                            scope.launch(Dispatchers.IO) {
                                val result = runCatching {
                                    val wm = WallpaperManager.getInstance(context)
                                    val dm = context.resources.displayMetrics
                                    val screenW = dm.widthPixels.coerceAtLeast(1080)
                                    val screenH = dm.heightPixels.coerceAtLeast(1920)
                                    val targetW = if (isInfiniteWallpaper) {
                                        wm.desiredMinimumWidth.takeIf { it > screenW } ?: (screenW * 2)
                                    } else screenW
                                    val targetH = if (isInfiniteWallpaper) {
                                        wm.desiredMinimumHeight.takeIf { it >= screenH } ?: screenH
                                    } else screenH
                                    val rawBitmap = when {
                                        uri != null -> decodeScaledBitmapFromUri(context, uri, targetW, targetH)
                                            ?: throw IllegalStateException("Could not decode image")
                                        preset != null -> renderCuratedWallpaperBitmap(preset, targetW, targetH)
                                        else -> throw IllegalStateException("Select a wallpaper first")
                                    }
                                    val finalBitmap = if (!isInfiniteWallpaper && (cropZoom > 1.02f || cropBiasX != 0f || cropBiasY != 0f || uri != null)) {
                                        cropBitmapWithBias(rawBitmap, screenW, screenH, cropBiasX, cropBiasY, cropZoom).also {
                                            if (it !== rawBitmap) rawBitmap.recycle()
                                        }
                                    } else {
                                        rawBitmap
                                    }
                                    wm.setBitmap(finalBitmap, null, true, flag)
                                    finalBitmap.recycle()
                                    preset?.name ?: "Custom photo"
                                }
                                withContext(Dispatchers.Main) {
                                    isApplying = false
                                    result.onSuccess { label ->
                                        onWallpaperApplied("Applied \"$label\" wallpaper")
                                        onDismiss()
                                    }.onFailure { err ->
                                        onWallpaperApplied("Could not set wallpaper: ${err.message}")
                                    }
                                }
                            }
                        },
                        enabled = !isApplying && (selectedPreset != null || customPhotoUri != null),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isApplying) "Applying Wallpaper..." else "Set Wallpaper")
                    }
                }

                // Gallery & Curated Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = { galleryPicker.launch("image/*") },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("My Photos")
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenSystemWallpaperPicker()
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("System Picker")
                            }
                        }
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "Horizon Collection",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    items(curatedWallpapers, key = { it.id }) { preset ->
                        val isSelected = selectedPreset?.id == preset.id
                        val thumb = remember(preset.id) {
                            renderCuratedWallpaperBitmap(preset, 240, 340)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    selectedPreset = preset
                                    customPhotoUri = null
                                    customPreviewBitmap = null
                                    cropZoom = 1f
                                    cropBiasX = 0f
                                    cropBiasY = 0f
                                },
                        ) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = preset.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                        )
                                    )
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-screen exact phone-aspect crop popup when selecting a custom photo
    val fullCropBmp = customPreviewBitmap
    if (showFullScreenCrop && fullCropBmp != null) {
        FullScreenWallpaperCropPopup(
            bitmap = fullCropBmp,
            isInfiniteWallpaper = isInfiniteWallpaper,
            cropZoom = cropZoom,
            cropBiasX = cropBiasX,
            cropBiasY = cropBiasY,
            targetFlag = targetFlag,
            isApplying = isApplying,
            onCropChange = { z, bx, by ->
                cropZoom = z
                cropBiasX = bx
                cropBiasY = by
            },
            onTargetFlagChange = { targetFlag = it },
            onApply = {
                if (isApplying) return@FullScreenWallpaperCropPopup
                isApplying = true
                val uri = customPhotoUri
                val flag = targetFlag
                val z = cropZoom
                val bx = cropBiasX
                val by = cropBiasY
                scope.launch(Dispatchers.IO) {
                    val result = runCatching {
                        val wm = WallpaperManager.getInstance(context)
                        val dm = context.resources.displayMetrics
                        val screenW = dm.widthPixels.coerceAtLeast(1080)
                        val screenH = dm.heightPixels.coerceAtLeast(1920)
                        val targetW = if (isInfiniteWallpaper) {
                            wm.desiredMinimumWidth.takeIf { it > screenW } ?: (screenW * 2)
                        } else screenW
                        val targetH = if (isInfiniteWallpaper) {
                            wm.desiredMinimumHeight.takeIf { it >= screenH } ?: screenH
                        } else screenH
                        val rawBitmap = if (uri != null) {
                            decodeScaledBitmapFromUri(context, uri, targetW, targetH)
                                ?: throw IllegalStateException("Could not decode image")
                        } else {
                            fullCropBmp
                        }
                        val finalBitmap = if (!isInfiniteWallpaper) {
                            cropBitmapWithBias(rawBitmap, screenW, screenH, bx, by, z).also {
                                if (rawBitmap !== fullCropBmp && it !== rawBitmap) rawBitmap.recycle()
                            }
                        } else {
                            rawBitmap
                        }
                        wm.setBitmap(finalBitmap, null, true, flag)
                        if (finalBitmap !== fullCropBmp) finalBitmap.recycle()
                        "Custom photo"
                    }
                    withContext(Dispatchers.Main) {
                        isApplying = false
                        result.onSuccess { label ->
                            showFullScreenCrop = false
                            onWallpaperApplied("Applied \"$label\" wallpaper")
                            onDismiss()
                        }.onFailure { err ->
                            onWallpaperApplied("Could not set wallpaper: ${err.message}")
                        }
                    }
                }
            },
            onDismiss = { showFullScreenCrop = false },
        )
    }
}

@Composable
private fun FullScreenWallpaperCropPopup(
    bitmap: Bitmap,
    isInfiniteWallpaper: Boolean,
    cropZoom: Float,
    cropBiasX: Float,
    cropBiasY: Float,
    targetFlag: Int,
    isApplying: Boolean,
    onCropChange: (zoom: Float, biasX: Float, biasY: Float) -> Unit,
    onTargetFlagChange: (Int) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val effectiveZoom = if (isInfiniteWallpaper) 1f else cropZoom
    val previewAlignment = if (isInfiniteWallpaper) Alignment.Center else BiasAlignment(cropBiasX, cropBiasY)
    val isAdjusted = cropZoom > 1.02f || cropBiasX != 0f || cropBiasY != 0f
    val latestZoom by androidx.compose.runtime.rememberUpdatedState(cropZoom)
    val latestBiasX by androidx.compose.runtime.rememberUpdatedState(cropBiasX)
    val latestBiasY by androidx.compose.runtime.rememberUpdatedState(cropBiasY)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .then(
                    if (!isInfiniteWallpaper) {
                        Modifier.pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val nextZoom = (latestZoom * zoom).coerceIn(1f, 3.5f)
                                val panScale = (0.45f * nextZoom).coerceAtLeast(0.45f)
                                val nextX = (latestBiasX - (pan.x / (w * panScale))).coerceIn(-1f, 1f)
                                val nextY = (latestBiasY - (pan.y / (h * panScale))).coerceIn(-1f, 1f)
                                onCropChange(nextZoom, nextX, nextY)
                            }
                        }
                    } else Modifier
                ),
        ) {
            // Exact 1:1 full phone screen preview
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Full-screen wallpaper preview",
                contentScale = ContentScale.Crop,
                alignment = previewAlignment,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = effectiveZoom
                        scaleY = effectiveZoom
                        transformOrigin = TransformOrigin(
                            pivotFractionX = (cropBiasX + 1f) / 2f,
                            pivotFractionY = (cropBiasY + 1f) / 2f,
                        )
                    },
            )

            // Top translucent control bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Back", tint = Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = if (!isInfiniteWallpaper && isAdjusted) {
                        Modifier.clip(RoundedCornerShape(16.dp)).clickable { onCropChange(1f, 0f, 0f) }
                    } else Modifier,
                ) {
                    Text(
                        text = when {
                            isInfiniteWallpaper -> "Infinite Scrolling on • Auto-centered"
                            isAdjusted -> "${String.format(java.util.Locale.US, "%.1f", cropZoom)}× • Tap to Reset"
                            else -> "Pinch & drag to frame"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                Spacer(Modifier.size(48.dp))
            }

            // Bottom translucent Home Dock guide + Target & Set Wallpaper controls
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Subtle simulated dock preview so you can see where dock icons will sit
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(Color(0xFF22C55E), Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFF472B6), Color(0xFFE2E8F0)).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(c.copy(alpha = 0.75f)),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val targets = listOf(
                        "Home" to WallpaperManager.FLAG_SYSTEM,
                        "Lock" to WallpaperManager.FLAG_LOCK,
                        "Home & Lock" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK),
                    )
                    targets.forEach { (label, flag) ->
                        val selected = targetFlag == flag
                        if (selected) {
                            FilledTonalButton(
                                onClick = { onTargetFlagChange(flag) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onTargetFlagChange(flag) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }

                Button(
                    onClick = onApply,
                    enabled = !isApplying,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isApplying) "Applying Wallpaper..." else "Set Wallpaper")
                }
            }
        }
    }
}

private fun cropBitmapWithBias(
    source: Bitmap,
    targetWidth: Int,
    targetHeight: Int,
    biasX: Float, // -1f..1f
    biasY: Float, // -1f..1f
    zoom: Float = 1f, // 1f..3.5f
): Bitmap {
    val srcW = source.width.toFloat().coerceAtLeast(1f)
    val srcH = source.height.toFloat().coerceAtLeast(1f)
    val dstW = targetWidth.toFloat().coerceAtLeast(1f)
    val dstH = targetHeight.toFloat().coerceAtLeast(1f)

    // Scale to fill target dimensions (center-crop scale) multiplied by pinch zoom
    val scale = maxOf(dstW / srcW, dstH / srcH) * zoom.coerceIn(1f, 3.5f)
    val scaledW = srcW * scale
    val scaledH = srcH * scale

    // Extra overflow that can be panned horizontally or vertically
    val overflowX = (scaledW - dstW).coerceAtLeast(0f)
    val overflowY = (scaledH - dstH).coerceAtLeast(0f)

    // bias -1 -> align start (0), bias 0 -> center (-overflow/2), bias +1 -> align end (-overflow)
    val tx = -overflowX * ((biasX.coerceIn(-1f, 1f) + 1f) / 2f)
    val ty = -overflowY * ((biasY.coerceIn(-1f, 1f) + 1f) / 2f)

    val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val matrix = android.graphics.Matrix().apply {
        postScale(scale, scale)
        postTranslate(tx, ty)
    }
    canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    return out
}

private fun decodeScaledBitmapFromUri(
    context: Context,
    uri: Uri,
    reqWidth: Int,
    reqHeight: Int,
): Bitmap? {
    return runCatching {
        // ImageDecoder (API 28+) automatically handles JPEG EXIF rotation and color spaces
        val source = android.graphics.ImageDecoder.createSource(context.contentResolver, uri)
        android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width.coerceAtLeast(1)
            val srcH = info.size.height.coerceAtLeast(1)
            val maxW = (reqWidth * 2).coerceAtLeast(1080)
            val maxH = (reqHeight * 2).coerceAtLeast(1920)
            val scale = minOf(maxW.toFloat() / srcW, maxH.toFloat() / srcH, 1f)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (srcW * scale).toInt().coerceAtLeast(1),
                    (srcH * scale).toInt().coerceAtLeast(1),
                )
            }
        }
    }.getOrNull()
}

private fun renderCuratedWallpaperBitmap(
    preset: CuratedWallpaper,
    width: Int,
    height: Int,
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val w = width.toFloat()
    val h = height.toFloat()

    // Base background gradient or solid fill
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (preset.style == HorizonWallpaperStyle.SOLID) {
        bgPaint.color = preset.colors.first().toInt()
        canvas.drawRect(0f, 0f, w, h, bgPaint)
        return bmp
    } else {
        bgPaint.shader = LinearGradient(
            0f, 0f, w * 0.4f, h,
            preset.colors.map { it.toInt() }.toIntArray(),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, bgPaint)
    }

    // Atmospheric radial glow
    val accentInt = preset.accentHex.toInt()
    val glowAlpha = if (preset.style == HorizonWallpaperStyle.RADIAL_MIST) 0x55 else 0x44
    val glowColor = (glowAlpha shl 24) or (accentInt and 0x00FFFFFF)
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            w * 0.52f, h * 0.36f, w * 0.78f,
            intArrayOf(glowColor, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(w * 0.52f, h * 0.36f, w * 0.78f, glowPaint)

    if (preset.style == HorizonWallpaperStyle.AURORA_MOUNTAINS) {
        // Flowing aurora ribbon
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = w * 0.08f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                0f, h * 0.52f, w, h * 0.34f,
                intArrayOf(0xCC2DD4BF.toInt(), (0xDD000000.toInt() or (accentInt and 0x00FFFFFF)), 0xCCF472B6.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        val ribbonPath = Path().apply {
            moveTo(-w * 0.1f, h * 0.56f)
            quadTo(w * 0.32f, h * 0.24f, w * 0.56f, h * 0.42f)
            quadTo(w * 0.80f, h * 0.58f, w * 1.1f, h * 0.32f)
        }
        canvas.drawPath(ribbonPath, ribbonPaint)

        // Subtle horizon mountain silhouette
        val mountainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6090D1C.toInt()
            style = Paint.Style.FILL
        }
        val mountainPath = Path().apply {
            moveTo(0f, h * 0.78f)
            lineTo(w * 0.32f, h * 0.58f)
            lineTo(w * 0.54f, h * 0.69f)
            lineTo(w * 0.76f, h * 0.55f)
            lineTo(w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(mountainPath, mountainPaint)
    }

    return bmp
}
