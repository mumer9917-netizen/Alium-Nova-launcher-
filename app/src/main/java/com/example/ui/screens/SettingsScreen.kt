package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.ClockStyle
import com.example.model.DockStyle
import com.example.model.DrawerLayoutMode
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.NotificationBadgeStyle
import com.example.model.TransitionEffect
import com.example.service.AliumAccessibilityService
import com.example.service.AliumNotificationListenerService
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import android.util.Log
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    state: LauncherUiState,
    onBack: () -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUpdateWeatherCity: (String) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onResetDesktop: () -> Unit,
    onResetAll: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = state.settings
    val tokens = LocalAliumTokens.current
    var showCityDialog by remember { mutableStateOf(false) }
    var pendingResetAction by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray())
                        } ?: throw IllegalStateException("Unable to open backup output stream")
                    }
                    onShowMessage("Backup exported successfully")
                } catch (e: Exception) {
                    Log.w("SettingsScreen", "Failed to write backup file $uri", e)
                    onShowMessage("Failed to write backup file")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    when {
                        json == null -> onShowMessage("Could not read backup file")
                        json.isBlank() -> onShowMessage("Backup file is empty")
                        else -> onImportBackupJson(json)
                    }
                } catch (e: Exception) {
                    Log.w("SettingsScreen", "Failed to read backup file $uri", e)
                    onShowMessage("Could not read backup file")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
            )
            Spacer(modifier = Modifier.width(6.dp))
            Image(
                painter = painterResource(id = R.drawable.alium_minimal_logo_1797411313404),
                contentDescription = "Alium Nova logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(12.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 4.dp,
                    ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Alium Settings",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Alium Nova Launcher v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    variant = if (state.isDefaultLauncher) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                    elevation = 8.dp,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (state.isDefaultLauncher) Icons.Rounded.CheckCircle else Icons.Rounded.Home,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (state.isDefaultLauncher) "Default Home Active" else "Set as Default Launcher",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (state.isDefaultLauncher) "Alium Nova handles your Home screen"
                                    else "Tap Enable to make Alium Nova your home screen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (!state.isDefaultLauncher) {
                            Spacer(modifier = Modifier.width(12.dp))
                            LiquidGlassPillButton(
                                text = "Enable",
                                onClick = onRequestSetDefaultLauncher,
                                variant = LiquidGlassVariant.PRIMARY,
                            )
                        }
                    }
                }
            }

            item {
                SettingsActionCard(
                    icon = Icons.Rounded.Palette,
                    title = "Themes, DIY Studio, Icons & Wallpapers",
                    subtitle = "${settings.themePreset.title} • ${settings.iconShape.title} • ${settings.fontStyle.title}",
                    onClick = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                )
            }

            item {
                SettingsActionCard(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Storage & App Size Inspector",
                    subtitle = "Analyze heavy apps & clear app cache",
                    onClick = { onNavigate(LauncherDestination.STORAGE_INSPECTOR) },
                )
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.GridView, title = "Desktop, Folders & Fonts") {
                    SettingsCycleRow(
                        title = "Desktop 3D Transition",
                        value = settings.desktopTransition.title,
                        onClick = {
                            val entries = TransitionEffect.entries
                            val next = entries[(entries.indexOf(settings.desktopTransition) + 1) % entries.size]
                            onUpdateSettings { it.copy(desktopTransition = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Desktop Grid Columns",
                        value = "${settings.desktopColumns} columns",
                        onClick = {
                            val next = if (settings.desktopColumns == 4) 5 else 4
                            onUpdateSettings { it.copy(desktopColumns = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Launcher Font Style",
                        value = settings.fontStyle.title,
                        onClick = {
                            val entries = LauncherFontStyle.entries
                            val next = entries[(entries.indexOf(settings.fontStyle) + 1) % entries.size]
                            onUpdateSettings { it.copy(fontStyle = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Folder Background Style",
                        value = settings.folderStyle.title,
                        onClick = {
                            val entries = FolderStyle.entries
                            val next = entries[(entries.indexOf(settings.folderStyle) + 1) % entries.size]
                            onUpdateSettings { it.copy(folderStyle = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Folder Grid Columns",
                        value = "${settings.folderColumns} columns",
                        onClick = {
                            val next = if (settings.folderColumns == 3) 4 else 3
                            onUpdateSettings { it.copy(folderColumns = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Clock Widget Style",
                        value = settings.clockStyle.title,
                        onClick = {
                            val entries = ClockStyle.entries
                            val next = entries[(entries.indexOf(settings.clockStyle) + 1) % entries.size]
                            onUpdateSettings { it.copy(clockStyle = next) }
                        },
                    )
                    SettingsToggleRow(
                        title = "Show Clock & Weather Widget",
                        checked = settings.showClockWidgetOnDesktop,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showClockWidgetOnDesktop = v) } },
                    )
                    SettingsToggleRow(
                        title = "Show Quick Search Bar",
                        checked = settings.showSearchBarOnDesktop,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showSearchBarOnDesktop = v) } },
                    )
                    SettingsToggleRow(
                        title = "Show App Labels",
                        checked = settings.showDesktopLabels,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showDesktopLabels = v) } },
                    )
                    SettingsCycleRow(
                        title = "Default Home Page",
                        value = "Page ${settings.defaultHomePageIndex.coerceIn(0, (settings.desktopPageCount - 1).coerceAtLeast(0)) + 1} of ${settings.desktopPageCount}",
                        onClick = {
                            val maxPages = settings.desktopPageCount.coerceAtLeast(1)
                            val next = (settings.defaultHomePageIndex + 1) % maxPages
                            onUpdateSettings { it.copy(defaultHomePageIndex = next) }
                        },
                    )
                    SettingsToggleRow(
                        title = "Infinite Desktop Page Loop",
                        checked = settings.infiniteDesktopLoop,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(infiniteDesktopLoop = v) } },
                    )
                }
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.NotificationsActive, title = "Live Unread Badges & Screen Lock") {
                    SettingsToggleRow(
                        title = "Show Unread Notification Badges",
                        checked = settings.showNotificationDots,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showNotificationDots = v) } },
                    )
                    SettingsCycleRow(
                        title = "Notification Badge Style",
                        value = settings.notificationBadgeStyle.title,
                        onClick = {
                            val entries = NotificationBadgeStyle.entries
                            val next = entries[(entries.indexOf(settings.notificationBadgeStyle) + 1) % entries.size]
                            onUpdateSettings { it.copy(notificationBadgeStyle = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Notification Access Permission",
                        value = if (state.notificationAccessGranted) "Active" else "Tap to Grant",
                        onClick = { AliumNotificationListenerService.openNotificationListenerSettings(context) },
                    )
                    SettingsCycleRow(
                        title = "Double-Tap Screen Lock Service",
                        value = if (state.accessibilityLockGranted) "Active" else "Tap to Enable",
                        onClick = { AliumAccessibilityService.openAccessibilitySettings(context) },
                    )
                }
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.AutoAwesome, title = "App Drawer & Smart Folders") {
                    SettingsCycleRow(
                        title = "Drawer Layout",
                        value = settings.drawerLayoutMode.title,
                        onClick = {
                            val entries = DrawerLayoutMode.entries
                            val next = entries[(entries.indexOf(settings.drawerLayoutMode) + 1) % entries.size]
                            onUpdateSettings { it.copy(drawerLayoutMode = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Paged Drawer 3D Effect",
                        value = settings.drawerTransition.title,
                        onClick = {
                            val entries = TransitionEffect.entries
                            val next = entries[(entries.indexOf(settings.drawerTransition) + 1) % entries.size]
                            onUpdateSettings { it.copy(drawerTransition = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Drawer Columns",
                        value = "${settings.drawerColumns} columns",
                        onClick = {
                            val next = if (settings.drawerColumns == 4) 5 else 4
                            onUpdateSettings { it.copy(drawerColumns = next) }
                        },
                    )
                    SettingsToggleRow(
                        title = "Auto-Focus Search on Drawer Open",
                        checked = settings.autoOpenDrawerSearch,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoOpenDrawerSearch = v) } },
                    )
                    SettingsToggleRow(
                        title = "Show Frequent Apps Row",
                        checked = settings.showFrequentInDrawer,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showFrequentInDrawer = v) } },
                    )
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Drawer Opacity", style = MaterialTheme.typography.bodyLarge)
                            Text("${(settings.drawerTransparency * 100).toInt()}%", color = tokens.accentPrimary)
                        }
                        Slider(
                            value = settings.drawerTransparency,
                            onValueChange = { v -> onUpdateSettings { it.copy(drawerTransparency = v) } },
                            valueRange = 0.65f..0.98f,
                        )
                    }
                }
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.Dock, title = "Dock Bar") {
                    SettingsToggleRow(
                        title = "Enable Bottom Dock",
                        checked = settings.dockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dockEnabled = v) } },
                    )
                    SettingsCycleRow(
                        title = "Dock Style",
                        value = settings.dockStyle.title,
                        onClick = {
                            val entries = DockStyle.entries
                            val next = entries[(entries.indexOf(settings.dockStyle) + 1) % entries.size]
                            onUpdateSettings { it.copy(dockStyle = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Dock App Slots per Page",
                        value = "${settings.dockSlotCount} icons",
                        onClick = {
                            val next = if (settings.dockSlotCount >= 5) 4 else 5
                            onUpdateSettings { it.copy(dockSlotCount = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Dock Pages (Swipeable)",
                        value = "${settings.dockPagesCount} ${if (settings.dockPagesCount == 1) "page" else "pages"}",
                        onClick = {
                            val next = (settings.dockPagesCount % 3) + 1
                            onUpdateSettings { it.copy(dockPagesCount = next) }
                        },
                    )
                    SettingsToggleRow(
                        title = "Show Dock App Labels",
                        checked = settings.showDockLabels,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showDockLabels = v) } },
                    )
                }
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.Gesture, title = "Gestures & Shortcuts") {
                    SettingsCycleRow(
                        title = "Swipe Up on Desktop",
                        value = settings.swipeUpAction.title,
                        onClick = {
                            val entries = GestureAction.entries
                            val next = entries[(entries.indexOf(settings.swipeUpAction) + 1) % entries.size]
                            onUpdateSettings { it.copy(swipeUpAction = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Swipe Down on Desktop",
                        value = settings.swipeDownAction.title,
                        onClick = {
                            val entries = GestureAction.entries
                            val next = entries[(entries.indexOf(settings.swipeDownAction) + 1) % entries.size]
                            onUpdateSettings { it.copy(swipeDownAction = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Double Tap on Desktop",
                        value = settings.doubleTapAction.title,
                        onClick = {
                            val entries = GestureAction.entries
                            val next = entries[(entries.indexOf(settings.doubleTapAction) + 1) % entries.size]
                            onUpdateSettings { it.copy(doubleTapAction = next) }
                        },
                    )
                    SettingsCycleRow(
                        title = "Two-Finger Spread",
                        value = settings.twoFingerSpreadAction.title,
                        onClick = {
                            val entries = GestureAction.entries
                            val next = entries[(entries.indexOf(settings.twoFingerSpreadAction) + 1) % entries.size]
                            onUpdateSettings { it.copy(twoFingerSpreadAction = next) }
                        },
                    )
                }
            }

            item {
                SettingsActionCard(
                    icon = Icons.Rounded.Shield,
                    title = "Hidden Apps, App Lock & Vault",
                    subtitle = "${settings.hiddenPackages.size} hidden • ${settings.lockedPackages.size} locked • ${settings.vaultLockMode.title}",
                    onClick = { onNavigate(LauncherDestination.HIDDEN_VAULT) },
                )
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.WbSunny, title = "Weather & Alium Hub") {
                    SettingsToggleRow(
                        title = "Enable Left Utility Hub (-1 Screen)",
                        checked = settings.minusOneEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(minusOneEnabled = v) } },
                    )
                    SettingsCycleRow(
                        title = "Weather City",
                        value = settings.weatherCity,
                        onClick = { showCityDialog = true },
                    )
                    SettingsToggleRow(
                        title = "Use Fahrenheit (°F)",
                        checked = settings.useFahrenheit,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(useFahrenheit = v) } },
                    )
                }
            }

            item {
                SettingsGroupCard(icon = Icons.Rounded.RestartAlt, title = "Backup, Restore & Reset") {
                    SettingsCycleRow(
                        title = "Export Launcher Backup (.json)",
                        value = "Save File",
                        onClick = { exportBackupLauncher.launch("alium_nova_backup.json") },
                    )
                    SettingsCycleRow(
                        title = "Import Launcher Backup (.json)",
                        value = "Restore File",
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
                    )
                    SettingsCycleRow(
                        title = "Reset Home Screen Layout",
                        value = "Restore defaults",
                        onClick = { pendingResetAction = "desktop" },
                    )
                    SettingsCycleRow(
                        title = "Reset All Alium Settings",
                        value = "Factory reset",
                        onClick = { pendingResetAction = "all" },
                    )
                }
            }
        }
    }

    if (showCityDialog) {
        var cityDraft by remember(settings.weatherCity) { mutableStateOf(settings.weatherCity) }
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Weather City") },
            text = {
                OutlinedTextField(
                    value = cityDraft,
                    onValueChange = { cityDraft = it },
                    label = { Text("Enter city name (e.g. Lahore, Karachi, Dubai)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateWeatherCity(cityDraft)
                    showCityDialog = false
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (pendingResetAction != null) {
        val isFactory = pendingResetAction == "all"
        AlertDialog(
            onDismissRequest = { pendingResetAction = null },
            title = {
                Text(if (isFactory) "Reset All Alium Settings?" else "Reset Home Screen Layout?")
            },
            text = {
                Text(
                    if (isFactory) {
                        "This restores all themes, gestures, dock, vault PIN/pattern, and desktop layout back to factory defaults."
                    } else {
                        "This restores your desktop shortcuts, folders, and dock apps back to default layout."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (isFactory) onResetAll() else onResetDesktop()
                    pendingResetAction = null
                }) {
                    Text("Reset", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetAction = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = RoundedCornerShape(22.dp),
        variant = LiquidGlassVariant.CLEAR_GLASS,
        elevation = 6.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tokens.accentPrimary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsGroupCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        variant = LiquidGlassVariant.CLEAR_GLASS,
        elevation = 6.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tokens.accentPrimary)
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.accentPrimary)
        }
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun SettingsCycleRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.accentPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier
                .widthIn(max = 160.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    variant = LiquidGlassVariant.ACCENT_TINT,
                    elevation = 2.dp,
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
