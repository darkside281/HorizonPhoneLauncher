package com.clearhome.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clearhome.launcher.data.AppRepository
import com.clearhome.launcher.data.AuthHelper
import com.clearhome.launcher.model.AuthUnlockMethod
import com.clearhome.launcher.model.BadgeStyle
import com.clearhome.launcher.ui.components.AppIconTile

/**
 * Clean 4-digit PIN verification dialog used for App Lock and Kids Mode Parent Exit.
 */
@Composable
fun PinVerifyDialog(
    title: String,
    subtitle: String,
    storedPinHash: String,
    canRetryBiometric: Boolean,
    onRetryBiometric: () -> Unit,
    onVerified: () -> Unit,
    onDismiss: () -> Unit,
) {
    var entered by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = errorText ?: subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                PinDotsRow(length = entered.length)
                PinKeypad(
                    onDigit = { digit ->
                        if (entered.length < 4) {
                            errorText = null
                            val next = entered + digit
                            entered = next
                            if (next.length == 4) {
                                if (AuthHelper.verifyPin(next, storedPinHash)) {
                                    onVerified()
                                } else {
                                    errorText = "Incorrect PIN. Try again."
                                    entered = ""
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (entered.isNotEmpty()) {
                            entered = entered.dropLast(1)
                            errorText = null
                        }
                    },
                )
                if (canRetryBiometric) {
                    TextButton(onClick = onRetryBiometric) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use Fingerprint / Face")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/**
 * Two-step 4-digit PIN setup dialog (enter + confirm).
 */
@Composable
fun PinSetupDialog(
    title: String,
    onPinSaved: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var entered by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = errorText ?: if (firstPin == null) "Enter a new 4-digit PIN" else "Re-enter your 4-digit PIN to confirm",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (errorText != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                PinDotsRow(length = entered.length)
                PinKeypad(
                    onDigit = { digit ->
                        if (entered.length < 4) {
                            errorText = null
                            val next = entered + digit
                            entered = next
                            if (next.length == 4) {
                                if (firstPin == null) {
                                    firstPin = next
                                    entered = ""
                                } else if (firstPin == next) {
                                    onPinSaved(next)
                                    onDismiss()
                                } else {
                                    errorText = "PINs didn't match. Start over."
                                    firstPin = null
                                    entered = ""
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (entered.isNotEmpty()) {
                            entered = entered.dropLast(1)
                            errorText = null
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PinDotsRow(length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for (i in 0 until 4) {
            val filled = i < length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (filled) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
    }
}

@Composable
private fun PinKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(56.dp))
                        "DEL" -> {
                            Surface(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onBackspace),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                                }
                            }
                        }
                        else -> {
                            Surface(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .clickable { onDigit(key) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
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

/**
 * Clean, distraction-free Kids Mode Home Screen:
 * Shows ONLY allowed apps in large tiles; blocks App Drawer, Settings, Gestures, and editing.
 * Exiting requires Parent Biometric or Parent 4-digit PIN.
 */
@Composable
fun KidsModeHomeScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    val allowedApps = remember(allApps, config.kidsAllowedAppKeys) {
        allApps.filter { it.key in config.kidsAllowedAppKeys && it.key != AppRepository.HORIZON_SETTINGS_KEY }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (config.wallpaperDimPercent.coerceIn(15, 65) / 100f)))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChildCare,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Kids Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { viewModel.requestAuth(AuthRequest.ExitKidsMode) },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Parent Exit",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Exit",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            if (allowedApps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No apps allowed yet. Tap Exit above to choose apps.",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    items(allowedApps, key = { it.key }) { app ->
                        AppIconTile(
                            entry = app,
                            iconSize = 68.dp,
                            iconShape = config.iconShape,
                            showLabel = true,
                            onWallpaper = true,
                            badgeCount = 0,
                            badgeStyle = BadgeStyle.OFF,
                            onClick = { viewModel.launchAppDirect(app) },
                            onLongClick = null,
                            onSwipeUp = null,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dedicated App Lock Settings sub-page (completely separate from Kids Mode).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockSettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    var search by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(false) }

    val selectableApps = remember(allApps, search) {
        val base = allApps.filter { it.key != AppRepository.HORIZON_SETTINGS_KEY }
        val q = search.trim()
        if (q.isBlank()) base else base.filter { it.label.contains(q, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("App Lock") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Lock sensitive apps (banking, messages, photos) right from Horizon using Fingerprint/Face or a local 4-digit PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Unlock Method",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AuthMethodSelectorRow(
                            selected = config.appLockAuthMethod,
                            onSelect = { method ->
                                viewModel.setAppLockAuthMethod(method)
                                if (method == AuthUnlockMethod.PIN_ONLY && config.appLockPinHash == null) {
                                    showPinSetup = true
                                }
                            },
                        )
                        Text(
                            text = when (config.appLockAuthMethod) {
                                AuthUnlockMethod.ALL -> "Uses Fingerprint / Face first, with 4-digit PIN fallback."
                                AuthUnlockMethod.BIOMETRIC_ONLY -> "Requires Fingerprint or Face Unlock only (no PIN fallback)."
                                AuthUnlockMethod.PIN_ONLY -> "Requires your local 4-digit PIN only (biometrics disabled)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (config.appLockAuthMethod != AuthUnlockMethod.BIOMETRIC_ONLY) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { showPinSetup = true },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (config.appLockPinHash != null) "Change 4-Digit PIN" else "Set 4-Digit PIN")
                                }
                                if (config.appLockPinHash != null) {
                                    OutlinedButton(onClick = { viewModel.setAppLockPin(null) }) {
                                        Text("Clear PIN")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Locked Apps (${config.lockedAppKeys.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search apps to lock...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            items(selectableApps, key = { it.key }) { app ->
                val locked = app.key in config.lockedAppKeys
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { viewModel.toggleLockedApp(app.key) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    app.icon?.let { bmp ->
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (app.isWorkProfile) {
                            Text("Work Profile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Checkbox(checked = locked, onCheckedChange = { viewModel.toggleLockedApp(app.key) })
                }
            }
        }
    }

    if (showPinSetup) {
        PinSetupDialog(
            title = "App Lock PIN",
            onPinSaved = { pin -> viewModel.setAppLockPin(pin) },
            onDismiss = { showPinSetup = false },
        )
    }
}

/**
 * Dedicated Kids Mode Settings sub-page (completely separate from App Lock).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KidsModeSettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val config by viewModel.config.collectAsState()
    val allApps by viewModel.allApps.collectAsState()
    var search by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(false) }

    val selectableApps = remember(allApps, search) {
        val base = allApps.filter { !it.isWorkProfile && it.key != AppRepository.HORIZON_SETTINGS_KEY }
        val q = search.trim()
        if (q.isBlank()) base else base.filter { it.label.contains(q, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Kids Mode") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Switch Horizon to a simple Kids Home Screen showing only your chosen apps. App Drawer, Settings, and gestures are disabled until a parent unlocks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Enable Kids Mode", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Show 'Enter Kids Mode' in the Home Screen long-press menu",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = config.kidsModeFeatureEnabled,
                                onCheckedChange = { viewModel.setKidsModeFeatureEnabled(it) },
                            )
                        }
                        if (config.kidsModeFeatureEnabled) {
                            FilledTonalButton(
                                onClick = { viewModel.enterKidsMode() },
                                enabled = config.kidsAllowedAppKeys.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.ChildCare, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (config.kidsAllowedAppKeys.isEmpty()) "Select Allowed Apps Below First"
                                    else "Enter Kids Mode (${config.kidsAllowedAppKeys.size} apps)",
                                )
                            }
                            HorizontalDivider()
                            Text(
                                text = "Parent Exit Method",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AuthMethodSelectorRow(
                                selected = config.kidsModeAuthMethod,
                                onSelect = { method ->
                                    viewModel.setKidsModeAuthMethod(method)
                                    if (method == AuthUnlockMethod.PIN_ONLY && config.kidsModePinHash == null) {
                                        showPinSetup = true
                                    }
                                },
                            )
                            Text(
                                text = when (config.kidsModeAuthMethod) {
                                    AuthUnlockMethod.ALL -> "Exit with Fingerprint / Face or your 4-digit Parent PIN."
                                    AuthUnlockMethod.BIOMETRIC_ONLY -> "Exit with Fingerprint or Face Unlock only (no PIN fallback)."
                                    AuthUnlockMethod.PIN_ONLY -> "Exit with your 4-digit Parent PIN only (biometrics disabled)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (config.kidsModeAuthMethod != AuthUnlockMethod.BIOMETRIC_ONLY) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { showPinSetup = true },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(if (config.kidsModePinHash != null) "Change Parent PIN" else "Set Parent 4-Digit PIN")
                                    }
                                    if (config.kidsModePinHash != null) {
                                        OutlinedButton(onClick = { viewModel.setKidsModePin(null) }) {
                                            Text("Clear PIN")
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Hide Notification / Status Bar", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        "Hide the top status & notification bar while Kids Mode is active",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = config.kidsModeHideStatusBar,
                                    onCheckedChange = { hide -> viewModel.updateConfig { it.copy(kidsModeHideStatusBar = hide) } },
                                )
                            }
                        }
                    }
                }
            }

            if (config.kidsModeFeatureEnabled) {
                item {
                    Text(
                        text = "Allowed Apps in Kids Mode (${config.kidsAllowedAppKeys.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search apps to allow...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                items(selectableApps, key = { it.key }) { app ->
                    val allowed = app.key in config.kidsAllowedAppKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.toggleKidsAllowedApp(app.key) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        app.icon?.let { bmp ->
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Checkbox(checked = allowed, onCheckedChange = { viewModel.toggleKidsAllowedApp(app.key) })
                    }
                }
            }
        }
    }

    if (showPinSetup) {
        PinSetupDialog(
            title = "Kids Mode Parent PIN",
            onPinSaved = { pin -> viewModel.setKidsModePin(pin) },
            onDismiss = { showPinSetup = false },
        )
    }
}

@Composable
private fun AuthMethodSelectorRow(
    selected: AuthUnlockMethod,
    onSelect: (AuthUnlockMethod) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AuthUnlockMethod.entries.forEach { method ->
            val isSelected = method == selected
            if (isSelected) {
                FilledTonalButton(
                    onClick = { onSelect(method) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(method.shortLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            } else {
                OutlinedButton(
                    onClick = { onSelect(method) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(method.shortLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
