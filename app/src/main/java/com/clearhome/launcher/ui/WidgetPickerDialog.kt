package com.clearhome.launcher.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserManager
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private data class WidgetAppGroup(
    val packageName: String,
    val appLabel: String,
    val appIcon: Drawable?,
    val widgets: List<WidgetOption>,
)

private data class WidgetOption(
    val info: AppWidgetProviderInfo,
    val label: String,
    val variantHint: String,
    val description: String,
    val cols: Int,
    val rows: Int,
    val isResizable: Boolean,
    val previewLayoutId: Int,
    val preview: Drawable?,
)

@Composable
fun WidgetPickerDialog(
    appWidgetManager: AppWidgetManager,
    maxColumns: Int,
    maxRows: Int,
    refreshKey: Int = 0,
    onSelectWidget: (AppWidgetProviderInfo, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val groups = remember(appWidgetManager, maxColumns, maxRows, refreshKey) {
        loadWidgetGroups(context, appWidgetManager, maxColumns, maxRows)
    }

    var searchQuery by remember { mutableStateOf("") }
    var expandedPkg by remember { mutableStateOf<String?>(groups.firstOrNull()?.packageName) }

    val filteredGroups = remember(groups, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) groups
        else groups.mapNotNull { group ->
            val appMatches = group.appLabel.contains(q, ignoreCase = true)
            val matchingWidgets = if (appMatches) {
                group.widgets
            } else {
                group.widgets.filter {
                    it.label.contains(q, ignoreCase = true) ||
                        it.variantHint.contains(q, ignoreCase = true) ||
                        it.description.contains(q, ignoreCase = true)
                }
            }
            if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "Add Widget",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap any size button to add directly to Home",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Search widgets
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search widgets...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredGroups, key = { it.packageName }) { group ->
                        val isExpanded = searchQuery.isNotBlank() || expandedPkg == group.packageName
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedPkg = if (expandedPkg == group.packageName) null else group.packageName
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    val iconBmp = remember(group.packageName) { group.appIcon?.toSafeBitmap(96) }
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Widgets,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp),
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.appLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${group.widgets.size} ${if (group.widgets.size == 1) "widget" else "widgets"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (isExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        group.widgets.forEach { widget ->
                                            WidgetDesignCard(
                                                option = widget,
                                                appWidgetManager = appWidgetManager,
                                                maxColumns = maxColumns,
                                                maxRows = maxRows,
                                                onAddWithSize = { cols, rows ->
                                                    onSelectWidget(widget.info, cols, rows)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetDesignCard(
    option: WidgetOption,
    appWidgetManager: AppWidgetManager,
    maxColumns: Int,
    maxRows: Int,
    onAddWithSize: (Int, Int) -> Unit,
) {
    val generatedRemoteViews = remember(option.info.provider) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                appWidgetManager.getWidgetPreview(
                    option.info.provider,
                    option.info.profile,
                    AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                )
            }.getOrNull()
        } else null
    }
    val previewRemoteViews = remember(option.info.provider, generatedRemoteViews) {
        generatedRemoteViews ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && option.previewLayoutId != 0) {
            runCatching { RemoteViews(option.info.provider.packageName, option.previewLayoutId) }.getOrNull()
        } else null
    }
    val previewBmp = remember(option.info.provider) { option.preview?.toSafeBitmap(360) }

    val quickSizes = remember(option, maxColumns, maxRows) {
        if (option.isResizable) {
            listOf(
                2 to 1,
                2 to 2,
                4.coerceAtMost(maxColumns) to 1,
                4.coerceAtMost(maxColumns) to 2,
            ).distinct().filter { it.first <= maxColumns && it.second <= maxRows }
        } else {
            listOf(option.cols to option.rows)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onAddWithSize(option.cols, option.rows) },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewRemoteViews != null) {
                        AndroidView(
                            factory = { ctx ->
                                val density = ctx.resources.displayMetrics.density
                                val targetW = (260f * density).toInt()
                                val targetH = (140f * density).toInt()
                                val boxW = (92f * density)
                                val boxH = (68f * density)
                                val scale = minOf(boxW / targetW.toFloat(), boxH / targetH.toFloat())

                                val container = FrameLayout(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    clipChildren = true
                                    isClickable = false
                                    isFocusable = false
                                }
                                runCatching {
                                    val applied = previewRemoteViews.apply(ctx, container)
                                    applied.layoutParams = FrameLayout.LayoutParams(targetW, targetH, android.view.Gravity.CENTER)
                                    applied.scaleX = scale
                                    applied.scaleY = scale
                                    applied.isClickable = false
                                    applied.isFocusable = false
                                    container.addView(applied)
                                }
                                container
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                        )
                    } else if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = option.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (option.variantHint.isNotBlank()) {
                        Text(
                            text = option.variantHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (option.description.isNotBlank()) {
                        Text(
                            text = option.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // One-tap size buttons right on the card!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                quickSizes.forEach { (c, r) ->
                    FilledTonalButton(
                        onClick = { onAddWithSize(c, r) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                    ) {
                        Text(
                            text = "${c}×${r}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

private fun loadWidgetGroups(
    context: Context,
    appWidgetManager: AppWidgetManager,
    maxColumns: Int,
    maxRows: Int,
): List<WidgetAppGroup> {
    val pm = context.packageManager
    val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    val density = context.resources.displayMetrics.densityDpi
    val densityScale = context.resources.displayMetrics.density.coerceAtLeast(1f)

    val allProviders = userManager.userProfiles.flatMap { profile ->
        runCatching { appWidgetManager.getInstalledProvidersForProfile(profile) }.getOrDefault(emptyList())
    }.filter { info ->
        // Show only Home Screen widgets (exclude lockscreen/cover-screen/watch complications)
        (info.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
    }

    val byPackage = allProviders.groupBy { it.provider.packageName }

    return byPackage.mapNotNull { (pkg, providers) ->
        val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        val appLabel = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: pkg
        val appIcon = appInfo?.let { runCatching { pm.getApplicationIcon(it) }.getOrNull() }

        val options = providers.map { info ->
            // AppWidgetProviderInfo.minWidth/minHeight are in pixels — convert to dp before cell math
            val minWidthDp = (info.minWidth / densityScale).toInt()
            val minHeightDp = (info.minHeight / densityScale).toInt()
            val dpCols = ((minWidthDp + 30) / 70).coerceIn(1, maxColumns)
            val dpRows = ((minHeightDp + 30) / 70).coerceIn(1, maxRows)
            val cols = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                info.targetCellWidth.coerceIn(1, maxColumns)
            } else dpCols
            val rows = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                info.targetCellHeight.coerceIn(1, maxRows)
            } else dpRows
            val previewLayoutId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.previewLayout else 0
            val preview = runCatching { info.loadPreviewImage(context, density) }.getOrNull()
                ?: runCatching { info.loadIcon(context, density) }.getOrNull()
                ?: appIcon
            val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { info.loadDescription(context)?.toString().orEmpty() }.getOrDefault("")
            } else ""
            val rawLabel = info.loadLabel(pm).orEmpty().ifBlank { appLabel }
            val hint = humanizeProviderHint(info.provider.className, rawLabel)
            WidgetOption(
                info = info,
                label = rawLabel,
                variantHint = hint,
                description = desc,
                cols = cols,
                rows = rows,
                isResizable = info.resizeMode != AppWidgetProviderInfo.RESIZE_NONE,
                previewLayoutId = previewLayoutId,
                preview = preview,
            )
        }.sortedWith(compareBy<WidgetOption> { it.label }.thenBy { it.variantHint })

        if (options.isEmpty()) null else WidgetAppGroup(pkg, appLabel, appIcon, options)
    }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.appLabel })
}

/**
 * Turns a widget provider's class name (e.g. "WeatherForecastAppWidget", "DigitalClockWidgetProvider")
 * into a clean readable style hint when multiple widgets share the same label.
 */
private fun humanizeProviderHint(className: String, label: String): String {
    val simple = className.substringAfterLast('.')
        .removeSuffix("AppWidgetProvider")
        .removeSuffix("WidgetProvider")
        .removeSuffix("AppWidget")
        .removeSuffix("WidgetReceiver")
        .removeSuffix("Widget")
        .removeSuffix("Provider")
        .removePrefix("BaseApp")
        .trim()
    if (simple.isBlank()) return ""
    val spaced = simple.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ").trim()
    return if (spaced.equals(label, ignoreCase = true)) "" else spaced
}

private fun Drawable.toSafeBitmap(maxSizePx: Int): ImageBitmap? {
    return runCatching {
        val rawW = intrinsicWidth.takeIf { it > 0 } ?: maxSizePx
        val rawH = intrinsicHeight.takeIf { it > 0 } ?: maxSizePx
        val scale = (maxSizePx.toFloat() / maxOf(rawW, rawH)).coerceAtMost(1f)
        val w = (rawW * scale).toInt().coerceAtLeast(1)
        val h = (rawH * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        setBounds(0, 0, w, h)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()
}
