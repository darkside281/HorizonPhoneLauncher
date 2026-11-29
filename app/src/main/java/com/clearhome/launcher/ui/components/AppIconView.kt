package com.clearhome.launcher.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.model.IconShapeStyle

fun IconShapeStyle.toComposeShape(): Shape = when (this) {
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(24)
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(36)
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.TEARDROP -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomStartPercent = 50, bottomEndPercent = 14)
    IconShapeStyle.SHARP -> RoundedCornerShape(10)
}

@Composable
fun rememberDrawableBitmap(drawable: Drawable?, key: Any?): ImageBitmap? {
    return remember(key, drawable) {
        drawable?.toImageBitmap(128)
    }
}

private fun Drawable.toImageBitmap(sizePx: Int): ImageBitmap? {
    return runCatching {
        val width = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
        val height = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    entry: AppEntry,
    labelOverride: String? = null,
    iconSize: Dp = 54.dp,
    iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    showLabel: Boolean = true,
    onWallpaper: Boolean = true,
    isDimmed: Boolean = false,
    badgeCount: Int = 0,
    badgeStyle: BadgeStyle = BadgeStyle.DOT,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onSwipeUp: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val bitmap = entry.icon
    val swipeModifier = if (onSwipeUp != null) {
        Modifier.pointerInput(entry.key, onSwipeUp) {
            var totalDragY = 0f
            var fired = false
            detectVerticalDragGestures(
                onDragStart = {
                    totalDragY = 0f
                    fired = false
                },
                onVerticalDrag = { _, dragAmount ->
                    totalDragY += dragAmount
                    if (!fired && totalDragY < -56f) {
                        fired = true
                        onSwipeUp()
                    }
                },
            )
        }
    } else Modifier

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Column(
        modifier = modifier
            .then(swipeModifier)
            .clip(RoundedCornerShape(14.dp))
            .then(clickModifier)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .alpha(if (isDimmed) 0.45f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val clipShape = iconShape.toComposeShape()
        Box(modifier = Modifier.size(iconSize)) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = labelOverride ?: entry.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(clipShape),
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = clipShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Default.Android,
                        contentDescription = entry.label,
                        modifier = Modifier.padding(10.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            NotificationBadgeOverlay(
                count = badgeCount,
                style = badgeStyle,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            AutoScalingAppLabel(
                text = labelOverride ?: entry.label,
                onWallpaper = onWallpaper,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconTile(
    name: String,
    previewApps: List<AppEntry>,
    folderKey: Any = name,
    iconSize: Dp = 54.dp,
    iconShape: IconShapeStyle = IconShapeStyle.ROUNDED_SQUARE,
    folderBackgroundColor: Color? = null,
    showLabel: Boolean = true,
    onWallpaper: Boolean = true,
    badgeCount: Int = 0,
    badgeStyle: BadgeStyle = BadgeStyle.DOT,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onSwipeUp: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val swipeModifier = if (onSwipeUp != null) {
        Modifier.pointerInput(folderKey, onSwipeUp) {
            var totalDragY = 0f
            var fired = false
            detectVerticalDragGestures(
                onDragStart = {
                    totalDragY = 0f
                    fired = false
                },
                onVerticalDrag = { _, dragAmount ->
                    totalDragY += dragAmount
                    if (!fired && totalDragY < -56f) {
                        fired = true
                        onSwipeUp()
                    }
                },
            )
        }
    } else Modifier

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Column(
        modifier = modifier
            .then(swipeModifier)
            .clip(RoundedCornerShape(14.dp))
            .then(clickModifier)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = iconShape.toComposeShape(),
                color = folderBackgroundColor ?: MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                tonalElevation = 4.dp,
            ) {
                val miniApps = previewApps.take(4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (rowIdx in 0 until 2) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (colIdx in 0 until 2) {
                                val app = miniApps.getOrNull(rowIdx * 2 + colIdx)
                                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    if (app != null) {
                                        val bmp = app.icon
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(4.dp)),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            NotificationBadgeOverlay(
                count = badgeCount,
                style = badgeStyle,
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            AutoScalingAppLabel(
                text = name,
                onWallpaper = onWallpaper,
            )
        }
    }
}

@Composable
private fun AutoScalingAppLabel(
    text: String,
    onWallpaper: Boolean,
    modifier: Modifier = Modifier,
) {
    val trimmed = text.trim()
    val isSingleWord = !trimmed.contains(' ') && !trimmed.contains('-') && !trimmed.contains('\n')
    val initialFontSize = if (isSingleWord) {
        when {
            trimmed.length >= 14 -> 8.2f
            trimmed.length >= 12 -> 9.0f
            trimmed.length >= 10 -> 10.0f
            else -> 11.0f
        }
    } else 11.0f
    var fontSizeSp by remember(trimmed) { mutableFloatStateOf(initialFontSize) }
    val minFontSizeSp = if (isSingleWord) 7.5f else 8.0f

    Text(
        text = trimmed,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 2f).sp,
            letterSpacing = if (fontSizeSp < 10f) (-0.2f).sp else 0.sp,
            color = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface,
            shadow = if (onWallpaper) {
                Shadow(color = Color.Black.copy(alpha = 0.75f), offset = Offset(0f, 1.5f), blurRadius = 4f)
            } else null,
        ),
        maxLines = if (isSingleWord) 1 else 2,
        softWrap = !isSingleWord,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        onTextLayout = { result ->
            if (fontSizeSp <= minFontSizeSp) return@Text
            val needsShrink = if (isSingleWord) {
                result.didOverflowWidth || result.hasVisualOverflow
            } else {
                var splitMidWord = false
                if (result.lineCount >= 2) {
                    val line2Start = result.getLineStart(1)
                    if (line2Start > 0 && line2Start < trimmed.length) {
                        val prevChar = trimmed[line2Start - 1]
                        val currChar = trimmed[line2Start]
                        if (prevChar.isLetterOrDigit() && currChar.isLetterOrDigit()) {
                            splitMidWord = true
                        }
                    }
                }
                splitMidWord
            }
            if (needsShrink) {
                fontSizeSp = (fontSizeSp - 0.8f).coerceAtLeast(minFontSizeSp)
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun NotificationBadgeOverlay(
    count: Int,
    style: BadgeStyle,
    modifier: Modifier = Modifier,
) {
    if (count <= 0 || style == BadgeStyle.OFF) return
    when (style) {
        BadgeStyle.OFF -> Unit
        BadgeStyle.DOT -> {
            Box(
                modifier = modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        BadgeStyle.COUNT -> {
            Box(
                modifier = modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
