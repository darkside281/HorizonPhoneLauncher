package com.clearhome.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.clearhome.launcher.data.IconPackManager
import com.clearhome.launcher.data.InstalledIconPack
import com.clearhome.launcher.model.AppEntry
import com.clearhome.launcher.model.IconOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GlobalIconPackDialog(
    installedPacks: List<InstalledIconPack>,
    selectedPackPackage: String?,
    customOverrideCount: Int = 0,
    onSelectPack: (String?) -> Unit,
    onClearAllOverrides: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Icon Pack") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyColumn(
                    modifier = Modifier.height(if (installedPacks.isEmpty()) 130.dp else 300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item {
                        IconPackRow(
                            label = "System Default",
                            subtitle = "Original app icons",
                            icon = null,
                            selected = selectedPackPackage == null,
                            onClick = {
                                onSelectPack(null)
                                onDismiss()
                            },
                        )
                    }
                    items(installedPacks, key = { it.packageName }) { pack ->
                        IconPackRow(
                            label = pack.label,
                            subtitle = pack.packageName,
                            icon = pack.icon,
                            selected = selectedPackPackage == pack.packageName,
                            onClick = {
                                onSelectPack(pack.packageName)
                                onDismiss()
                            },
                        )
                    }
                }
                if (customOverrideCount > 0) {
                    OutlinedButton(
                        onClick = {
                            onClearAllOverrides()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Reset $customOverrideCount Per-App Icon ${if (customOverrideCount == 1) "Override" else "Overrides"}")
                    }
                }
                if (installedPacks.isEmpty()) {
                    Text(
                        text = "No icon packs detected yet. Install any standard Android icon pack from the Play Store or F-Droid and it will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun IconPackRow(
    label: String,
    subtitle: String,
    icon: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Apps,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun EditAppIconDialog(
    app: AppEntry,
    currentOverride: IconOverride?,
    globalPackPackage: String?,
    installedPacks: List<InstalledIconPack>,
    iconPackManager: IconPackManager,
    onSelectOverride: (IconOverride?) -> Unit,
    onDismiss: () -> Unit,
) {
    var activePackPkg by remember(installedPacks, currentOverride, globalPackPackage) {
        mutableStateOf(
            currentOverride?.packPackage
                ?: globalPackPackage?.takeIf { pkg -> installedPacks.any { it.packageName == pkg } }
                ?: installedPacks.firstOrNull()?.packageName,
        )
    }
    var query by remember { mutableStateOf("") }
    var drawableNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(activePackPkg) {
        val pkg = activePackPkg
        if (pkg == null) {
            drawableNames = emptyList()
            isLoading = false
        } else {
            isLoading = true
            drawableNames = withContext(Dispatchers.IO) {
                iconPackManager.getPackDrawableNames(pkg)
            }
            isLoading = false
        }
    }

    val filteredNames = remember(drawableNames, query) {
        val q = query.trim().lowercase()
        val list = if (q.isBlank()) drawableNames else drawableNames.filter { it.lowercase().contains(q) }
        list.take(240)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                app.icon?.let { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                }
                Text(
                    text = "Edit Icon — ${app.label}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (currentOverride != null) {
                    OutlinedButton(
                        onClick = {
                            onSelectOverride(null)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Reset to Default Icon")
                    }
                }

                if (installedPacks.isEmpty()) {
                    Text(
                        text = "No icon packs installed yet. Install any standard Android icon pack from the Play Store or F-Droid to customize individual app icons.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        installedPacks.forEach { pack ->
                            FilterChip(
                                selected = activePackPkg == pack.packageName,
                                onClick = { activePackPkg = pack.packageName },
                                label = { Text(pack.label, maxLines = 1) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search icons (e.g. camera, mail)...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (isLoading) {
                        Text(
                            text = "Loading icons...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (filteredNames.isEmpty()) {
                        Text(
                            text = if (query.isBlank()) "This icon pack has no browsable icons." else "No icons match \"$query\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val pkg = activePackPkg
                        if (pkg != null) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentPadding = PaddingValues(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(filteredNames, key = { "$pkg/$it" }) { drawableName ->
                                    val isCurrent = currentOverride?.packPackage == pkg &&
                                        currentOverride.drawableName == drawableName
                                    IconPackGridCell(
                                        packPackage = pkg,
                                        drawableName = drawableName,
                                        iconPackManager = iconPackManager,
                                        selected = isCurrent,
                                        onClick = {
                                            onSelectOverride(IconOverride(pkg, drawableName))
                                            onDismiss()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
private fun IconPackGridCell(
    packPackage: String,
    drawableName: String,
    iconPackManager: IconPackManager,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bmp by produceState<ImageBitmap?>(initialValue = null, packPackage, drawableName) {
        value = withContext(Dispatchers.IO) {
            iconPackManager.loadDrawableBitmap(packPackage, drawableName)
        }
    }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            )
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp!!,
                contentDescription = drawableName,
                modifier = Modifier.size(42.dp),
            )
        }
    }
}
