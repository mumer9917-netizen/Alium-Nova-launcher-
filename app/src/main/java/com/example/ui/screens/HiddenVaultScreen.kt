package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.InstalledAppInfo
import com.example.model.VaultLockMode
import com.example.ui.components.AppIconTile
import com.example.ui.components.PatternLockPad
import com.example.ui.components.launchBiometricUnlock
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherUiState

@Composable
fun HiddenVaultScreen(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onBack: () -> Unit,
    onSetPin: (String) -> Unit,
    onSetPattern: (String) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onVerifyPattern: (String) -> Boolean,
    onBiometricSuccess: () -> Unit,
    onSelectLockMode: (VaultLockMode) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onToggleLockApp: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val tokens = LocalAliumTokens.current
    val settings = state.settings
    val hasSecret = when (settings.vaultLockMode) {
        VaultLockMode.PIN_4_DIGIT -> settings.vaultPinHash != null
        VaultLockMode.PATTERN_3X3 -> settings.vaultPatternHash != null
    }
    var pinInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var showManageDialog by remember { mutableStateOf(false) }
    var showSetupPinDialog by remember { mutableStateOf(false) }
    var showSetupPatternDialog by remember { mutableStateOf(false) }
    var vaultTab by remember { mutableIntStateOf(0) }

    val hiddenApps = remember(state.allApps, settings.hiddenPackages) {
        state.allApps.filter { it.packageName in settings.hiddenPackages }
    }
    val lockedApps = remember(state.allApps, settings.lockedPackages) {
        state.allApps.filter { it.packageName in settings.lockedPackages }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("hidden_vault_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Privacy Vault",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!hasSecret || state.vaultUnlocked) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showManageDialog = true },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (vaultTab == 0) "Hide Apps" else "Lock Apps", maxLines = 1)
                }
            }
        }

        if (hasSecret && !state.vaultUnlocked) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(tokens.accentPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(32.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (settings.vaultLockMode == VaultLockMode.PATTERN_3X3) {
                    Text("Draw Pattern to Unlock Vault", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(12.dp))
                    PatternLockPad(
                        onPatternComplete = { digits ->
                            val ok = onVerifyPattern(digits)
                            if (!ok) authError = "Incorrect pattern. Try again."
                        },
                    )
                } else {
                    Text("Enter 4-Digit Vault PIN", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        for (i in 0 until 4) {
                            val filled = i < pinInput.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) tokens.accentPrimary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                    ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    PinKeypad(
                        onDigit = { digit ->
                            if (pinInput.length < 4) {
                                authError = null
                                val next = pinInput + digit
                                pinInput = next
                                if (next.length == 4) {
                                    val ok = onVerifyPin(next)
                                    if (!ok) {
                                        authError = "Incorrect PIN. Try again."
                                        pinInput = ""
                                    }
                                }
                            }
                        },
                        onBackspace = {
                            if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                        },
                    )
                }

                if (authError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(authError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                if (settings.biometricVaultEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = {
                        launchBiometricUnlock(
                            context = context,
                            title = "Unlock Alium Vault",
                            subtitle = "Use your fingerprint or biometrics",
                            onSuccess = onBiometricSuccess,
                            onError = { msg -> authError = msg },
                        )
                    }) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Fingerprint")
                    }
                }
            }
        } else {
            // Security Setup Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tokens.accentPrimary.copy(alpha = 0.14f))
                    .border(1.dp, tokens.accentPrimary.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Text("Vault & App Lock Security", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.vaultLockMode == VaultLockMode.PIN_4_DIGIT,
                        onClick = {
                            if (settings.vaultPinHash == null) showSetupPinDialog = true
                            else onSelectLockMode(VaultLockMode.PIN_4_DIGIT)
                        },
                        label = { Text("4-Digit PIN") },
                    )
                    FilterChip(
                        selected = settings.vaultLockMode == VaultLockMode.PATTERN_3X3,
                        onClick = {
                            if (settings.vaultPatternHash == null) showSetupPatternDialog = true
                            else onSelectLockMode(VaultLockMode.PATTERN_3X3)
                        },
                        label = { Text("3x3 Pattern") },
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showSetupPinDialog = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(if (settings.vaultPinHash == null) "Set PIN" else "Change PIN", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showSetupPatternDialog = true },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(if (settings.vaultPatternHash == null) "Set Pattern" else "Change Pattern", maxLines = 1)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = vaultTab) {
                Tab(
                    selected = vaultTab == 0,
                    onClick = { vaultTab = 0 },
                    text = { Text("Hidden (${hiddenApps.size})") },
                )
                Tab(
                    selected = vaultTab == 1,
                    onClick = { vaultTab = 1 },
                    text = { Text("Locked (${lockedApps.size})") },
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (vaultTab == 0) {
                if (hiddenApps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("No hidden apps yet", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Hidden apps vanish from Home & App Drawer.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(hiddenApps, key = { it.componentKey }) { app ->
                            AppIconTile(
                                app = app,
                                iconSize = settings.iconSizeDp.dp,
                                shapeStyle = settings.iconShape,
                                frameStyle = settings.iconFrame,
                                showLabel = true,
                                showNotificationDot = false,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onToggleHideApp(app.packageName) },
                                labelColor = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            } else {
                if (lockedApps.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("No locked apps yet", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Locked apps ask for PIN, Pattern, or Fingerprint on launch.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(lockedApps, key = { it.componentKey }) { app ->
                            AppIconTile(
                                app = app,
                                iconSize = settings.iconSizeDp.dp,
                                shapeStyle = settings.iconShape,
                                frameStyle = settings.iconFrame,
                                showLabel = true,
                                showNotificationDot = false,
                                isLocked = true,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onToggleLockApp(app.packageName) },
                                labelColor = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSetupPinDialog) {
        SetPinDialog(
            onDismiss = { showSetupPinDialog = false },
            onSave = { newPin ->
                onSetPin(newPin)
                showSetupPinDialog = false
            },
        )
    }

    if (showSetupPatternDialog) {
        SetPatternDialog(
            onDismiss = { showSetupPatternDialog = false },
            onSave = { digits ->
                onSetPattern(digits)
                showSetupPatternDialog = false
            },
        )
    }

    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            title = { Text(if (vaultTab == 0) "Select Apps to Hide" else "Select Apps to Lock") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(state.allApps, key = { it.componentKey }) { app ->
                        val active = if (vaultTab == 0) {
                            app.packageName in settings.hiddenPackages
                        } else {
                            app.packageName in settings.lockedPackages
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (vaultTab == 0) onToggleHideApp(app.packageName)
                                    else onToggleLockApp(app.packageName)
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = if (active) Icons.Rounded.CheckCircle else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = if (active) tokens.accentPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) { Text("Done") }
            },
        )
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
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(64.dp))
                        "DEL" -> Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable(onClick = onBackspace),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit")
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onDigit(key) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(key, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create 4-Digit PIN") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = draft.padEnd(4, '•'), style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(12.dp))
                PinKeypad(
                    onDigit = { if (draft.length < 4) draft += it },
                    onBackspace = { if (draft.isNotEmpty()) draft = draft.dropLast(1) },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (draft.length == 4) onSave(draft) },
                enabled = draft.length == 4,
            ) { Text("Save PIN") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun SetPatternDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Draw 3x3 Pattern (Min 4 Dots)") },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PatternLockPad(onPatternComplete = { digits -> onSave(digits) })
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
