package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopItem
import com.example.model.GestureAction
import com.example.service.AliumAccessibilityService
import com.example.ui.components.AccessibilityPromptDialog
import com.example.ui.components.AppContextMenuSheet
import com.example.ui.components.AppPickerDialog
import com.example.ui.components.ControlCenterSheet
import com.example.ui.components.FolderPopupDialog
import com.example.ui.components.LockedAppAuthDialog
import com.example.ui.components.RenameShortcutDialog
import com.example.ui.components.TransitionEffectsPickerSheet
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.GlobalSearchOverlay
import com.example.ui.screens.HiddenVaultScreen
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageInspectorScreen
import com.example.ui.screens.ThemesAndIconsScreen
import com.example.ui.screens.WallpaperBackdrop
import com.example.ui.theme.AliumNovaTheme
import com.example.viewmodel.AppPickerTarget
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherUiState
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            AliumNovaRoot(
                state = state,
                viewModel = viewModel,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetHost.startListening()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHost.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnHome()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemCapabilities()
    }
}

@Composable
private fun AliumNovaRoot(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val defaultLauncherRequester = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemCapabilities()
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.completePendingSystemWidgetBind(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(state.pendingBindWidgetProvider, state.pendingBindWidgetId) {
        val provider = state.pendingBindWidgetProvider
        val widgetId = state.pendingBindWidgetId
        if (provider != null && widgetId != null) {
            widgetBindLauncher.launch(
                viewModel.widgetHost.createBindPermissionIntent(widgetId, provider.providerComponent),
            )
        }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    AliumNovaTheme(
        preset = state.settings.themePreset,
        diyTheme = state.settings.diyTheme,
        fontStyle = state.settings.fontStyle,
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding(),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) { _ ->
            Box(modifier = Modifier.fillMaxSize()) {
                WallpaperBackdrop(
                    wallpaperId = state.settings.wallpaperId,
                    customWallpaperUri = state.settings.customWallpaperUri,
                    liveEffect = state.settings.liveWallpaperEffect,
                    dimAlpha = state.settings.wallpaperDim,
                )

                AnimatedContent(
                    targetState = state.destination,
                    transitionSpec = {
                        when (targetState) {
                            LauncherDestination.APP_DRAWER,
                            LauncherDestination.GLOBAL_SEARCH ->
                                (slideInVertically { it / 3 } + fadeIn()) togetherWith fadeOut()
                            LauncherDestination.HOME ->
                                fadeIn() togetherWith (slideOutVertically { it / 4 } + fadeOut())
                            else -> fadeIn() togetherWith fadeOut()
                        }
                    },
                    label = "launcher_destination",
                ) { destination ->
                    when (destination) {
                        LauncherDestination.HOME -> HomeWorkspaceScreen(
                            state = state,
                            widgetHost = viewModel.widgetHost,
                            loadIcon = viewModel::loadIconBitmap,
                            onSetActivePage = viewModel::setActiveDesktopPage,
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onLongPressApp = viewModel::showAppContextMenu,
                            onOpenFolder = viewModel::openFolder,
                            onNavigate = viewModel::navigateTo,
                            onSetEditMode = viewModel::setEditMode,
                            onOpenControlCenter = { viewModel.setShowControlCenter(true) },
                            onRemoveDesktopItem = viewModel::removeDesktopItem,
                            onReorderOrMergeItems = viewModel::reorderOrMergeDesktopItems,
                            onOpenWidgetPicker = { viewModel.setShowWidgetPicker(true) },
                            onOpenEffectsPicker = { viewModel.setShowEffectsPicker(true) },
                            onAddDesktopPage = viewModel::addDesktopPage,
                            onEditDock = { viewModel.setAppPickerTarget(AppPickerTarget.EditDock) },
                            onExecuteGesture = viewModel::handleGesture,
                            onOpenClock = viewModel::openSystemClock,
                            onRefreshWeatherAndNews = viewModel::refreshWeatherAndNews,
                            onRefreshTelemetry = viewModel::refreshSystemCapabilities,
                            onToggleFlashlight = viewModel::toggleFlashlight,
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onOpenUrl = viewModel::openUrl,
                            onRequestSetDefaultLauncher = {
                                defaultLauncherRequester.launch(viewModel.createDefaultLauncherIntent())
                            },
                        )

                        LauncherDestination.APP_DRAWER -> AppDrawerScreen(
                            state = state,
                            loadIcon = viewModel::loadIconBitmap,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onLongPressApp = { app -> viewModel.showAppContextMenu(app, null) },
                            onNavigate = viewModel::navigateTo,
                            onSelectLayoutMode = { mode ->
                                viewModel.updateSettings { it.copy(drawerLayoutMode = mode) }
                            },
                        )

                        LauncherDestination.THEMES_AND_ICONS -> ThemesAndIconsScreen(
                            state = state,
                            loadIcon = viewModel::loadIconBitmap,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onApplyTheme = viewModel::applyThemePreset,
                            onSaveDiyTheme = viewModel::saveAndApplyDiyTheme,
                            onSelectBuiltInWallpaper = viewModel::selectBuiltInWallpaper,
                            onSelectCustomWallpaperUri = viewModel::selectCustomWallpaper,
                            onSelectLiveWallpaper = { effect ->
                                viewModel.updateSettings { it.copy(liveWallpaperEffect = effect) }
                            },
                            onApplyWallpaperToSystem = viewModel::applyBuiltInWallpaperToSystem,
                            onUpdateSettings = viewModel::updateSettings,
                            onSelectIconPack = viewModel::selectIconPack,
                        )

                        LauncherDestination.HIDDEN_VAULT -> HiddenVaultScreen(
                            state = state,
                            loadIcon = viewModel::loadIconBitmap,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onSetPin = viewModel::setVaultPin,
                            onSetPattern = viewModel::setVaultPattern,
                            onVerifyPin = viewModel::verifyVaultPin,
                            onVerifyPattern = viewModel::verifyVaultPattern,
                            onBiometricSuccess = viewModel::unlockVaultBiometric,
                            onSelectLockMode = { mode ->
                                viewModel.updateSettings { it.copy(vaultLockMode = mode) }
                            },
                            onLaunchApp = { app -> viewModel.launchApp(app, bypassLock = true) },
                            onToggleHideApp = viewModel::toggleAppHidden,
                            onToggleLockApp = viewModel::toggleAppLocked,
                        )

                        LauncherDestination.GLOBAL_SEARCH -> GlobalSearchOverlay(
                            state = state,
                            loadIcon = viewModel::loadIconBitmap,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onSearchContacts = viewModel::searchContacts,
                            onRefreshCapabilities = viewModel::refreshSystemCapabilities,
                            onLaunchApp = { app -> viewModel.launchApp(app) },
                            onOpenSystemSettings = viewModel::openSystemSettings,
                            onWebSearch = viewModel::openWebSearch,
                        )

                        LauncherDestination.STORAGE_INSPECTOR -> StorageInspectorScreen(
                            state = state,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onRefresh = viewModel::refreshStorageInspector,
                            onOpenAppStorageInfo = viewModel::openPackageAppInfo,
                        )

                        LauncherDestination.SETTINGS -> SettingsScreen(
                            state = state,
                            onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                            onNavigate = viewModel::navigateTo,
                            onRequestSetDefaultLauncher = {
                                defaultLauncherRequester.launch(viewModel.createDefaultLauncherIntent())
                            },
                            onUpdateSettings = viewModel::updateSettings,
                            onUpdateWeatherCity = viewModel::updateWeatherCity,
                            onExportBackupJson = viewModel::exportBackupJson,
                            onImportBackupJson = viewModel::importBackupJson,
                            onShowMessage = viewModel::showBanner,
                            onResetDesktop = viewModel::resetDesktopToDefaults,
                            onResetAll = viewModel::resetAllLauncherSettings,
                        )
                    }
                }
            }
        }

        // Control Center Bottom Sheet
        if (state.showControlCenter) {
            ControlCenterSheet(
                flashlightOn = state.flashlightOn,
                telemetry = state.telemetry,
                onDismiss = { viewModel.setShowControlCenter(false) },
                onToggleFlashlight = viewModel::toggleFlashlight,
                onOpenSettingsAction = viewModel::openSystemSettings,
                onOpenStorageInspector = { viewModel.navigateTo(LauncherDestination.STORAGE_INSPECTOR) },
                onOpenClock = viewModel::openSystemClock,
                onLockScreen = { viewModel.handleGesture(GestureAction.LOCK_SCREEN) },
            )
        }

        // Context Menu Bottom Sheet
        val contextApp = state.contextMenuApp
        if (contextApp != null) {
            val inDock = state.dockApps.any { it.componentKey == contextApp.componentKey }
            val desktopId = state.contextMenuDesktopItemId
            val isLocked = contextApp.packageName in state.settings.lockedPackages
            AppContextMenuSheet(
                app = contextApp,
                desktopItemId = desktopId,
                isInDock = inDock,
                isLocked = isLocked,
                onDismiss = { viewModel.showAppContextMenu(null) },
                onLaunch = {
                    viewModel.showAppContextMenu(null)
                    viewModel.launchApp(contextApp)
                },
                onAppInfo = { viewModel.openAppInfo(contextApp) },
                onAddToDesktop = {
                    viewModel.addAppShortcutToDesktop(contextApp, state.activeDesktopPage)
                    viewModel.showAppContextMenu(null)
                },
                onRenameShortcut = if (desktopId != null) {
                    { viewModel.setRenameShortcutItemId(desktopId) }
                } else {
                    null
                },
                onMoveLeft = if (desktopId != null) {
                    { viewModel.moveDesktopItem(desktopId, -1) }
                } else {
                    null
                },
                onMoveRight = if (desktopId != null) {
                    { viewModel.moveDesktopItem(desktopId, +1) }
                } else {
                    null
                },
                onRemoveFromDesktop = if (desktopId != null) {
                    { viewModel.removeDesktopItem(desktopId) }
                } else {
                    null
                },
                onToggleDock = {
                    viewModel.toggleDockApp(contextApp)
                    viewModel.showAppContextMenu(null)
                },
                onCreateFolder = {
                    viewModel.createFolderFromApp(contextApp, state.activeDesktopPage)
                },
                onToggleLockApp = { viewModel.toggleAppLocked(contextApp.packageName) },
                onHideApp = { viewModel.toggleAppHidden(contextApp.packageName) },
                onUninstall = { viewModel.uninstallApp(contextApp) },
            )
        }

        // Rename Desktop Shortcut Dialog
        val renameId = state.renameShortcutItemId
        if (renameId != null) {
            val shortcut = state.desktopItems.filterIsInstance<DesktopItem.AppShortcut>().firstOrNull { it.id == renameId }
            val app = shortcut?.let { sc ->
                state.visibleApps.firstOrNull { it.packageName == sc.packageName && it.activityName == sc.activityName }
            }
            RenameShortcutDialog(
                currentLabel = shortcut?.customLabel ?: app?.label.orEmpty(),
                onSave = { newLabel -> viewModel.renameDesktopShortcut(renameId, newLabel) },
                onDismiss = { viewModel.setRenameShortcutItemId(null) },
            )
        }

        // Locked App Auth Dialog
        val lockedApp = state.pendingLockedApp
        if (lockedApp != null) {
            LockedAppAuthDialog(
                app = lockedApp,
                lockMode = state.settings.vaultLockMode,
                biometricEnabled = state.settings.biometricVaultEnabled,
                onVerifyPin = viewModel::verifyVaultPin,
                onVerifyPattern = viewModel::verifyVaultPattern,
                onUnlocked = {
                    viewModel.dismissPendingLockedApp()
                    viewModel.launchApp(lockedApp, bypassLock = true)
                },
                onDismiss = viewModel::dismissPendingLockedApp,
            )
        }

        // Accessibility Lock Prompt Dialog
        if (state.showAccessibilityPrompt) {
            AccessibilityPromptDialog(
                onOpenSettings = { AliumAccessibilityService.openAccessibilitySettings(context) },
                onDismiss = viewModel::dismissAccessibilityPrompt,
            )
        }

        // Open Folder Dialog
        val openFolderId = state.openFolderId
        if (openFolderId != null) {
            val folder = state.desktopItems
                .filterIsInstance<DesktopItem.AppFolder>()
                .firstOrNull { it.id == openFolderId }
            if (folder != null) {
                val appMap = state.visibleApps.associateBy { it.componentKey }
                val appsInFolder = folder.appComponentKeys.mapNotNull { appMap[it] }
                FolderPopupDialog(
                    folder = folder,
                    appsInFolder = appsInFolder,
                    shapeStyle = state.settings.iconShape,
                    frameStyle = state.settings.iconFrame,
                    folderStyle = state.settings.folderStyle,
                    folderColumns = state.settings.folderColumns,
                    loadIcon = viewModel::loadIconBitmap,
                    onDismiss = { viewModel.openFolder(null) },
                    onLaunchApp = { app -> viewModel.launchApp(app) },
                    onRemoveApp = { key -> viewModel.removeAppFromFolder(folder.id, key) },
                    onRenameFolder = { newName -> viewModel.renameFolder(folder.id, newName) },
                    onAddAppsClick = {
                        viewModel.setAppPickerTarget(AppPickerTarget.AddToFolder(folder.id))
                    },
                )
            }
        }

        // 3D Effects Picker
        if (state.showEffectsPicker) {
            TransitionEffectsPickerSheet(
                currentEffect = state.settings.desktopTransition,
                onSelect = { effect ->
                    viewModel.updateSettings { it.copy(desktopTransition = effect) }
                },
                onDismiss = { viewModel.setShowEffectsPicker(false) },
            )
        }

        // Widget Picker
        if (state.showWidgetPicker) {
            WidgetPickerSheet(
                systemProviders = state.systemWidgetProviders,
                onAddBuiltInWidget = { wType ->
                    viewModel.addWidgetToDesktop(wType, state.activeDesktopPage)
                },
                onAddSystemWidget = { provider ->
                    viewModel.requestAddSystemWidget(provider, state.activeDesktopPage)
                },
                onAddAppShortcut = {
                    viewModel.setAppPickerTarget(AppPickerTarget.AddToDesktopPage(state.activeDesktopPage))
                },
                onDismiss = { viewModel.setShowWidgetPicker(false) },
            )
        }

        // App Picker Dialog
        val pickerTarget = state.appPickerTarget
        if (pickerTarget != null) {
            val selectedKeys = when (pickerTarget) {
                is AppPickerTarget.EditDock -> state.dockApps.map { it.componentKey }.toSet()
                is AppPickerTarget.AddToFolder -> {
                    val f = state.desktopItems
                        .filterIsInstance<DesktopItem.AppFolder>()
                        .firstOrNull { it.id == pickerTarget.folderId }
                    f?.appComponentKeys?.toSet().orEmpty()
                }
                is AppPickerTarget.AddToDesktopPage -> state.desktopItems
                    .filterIsInstance<DesktopItem.AppShortcut>()
                    .filter { it.pageIndex == pickerTarget.pageIndex }
                    .map { "${it.packageName}/${it.activityName}" }
                    .toSet()
            }
            AppPickerDialog(
                target = pickerTarget,
                apps = state.visibleApps,
                selectedKeys = selectedKeys,
                onToggleApp = { app ->
                    when (pickerTarget) {
                        is AppPickerTarget.EditDock -> viewModel.toggleDockApp(app)
                        is AppPickerTarget.AddToFolder -> {
                            if (app.componentKey in selectedKeys) {
                                viewModel.removeAppFromFolder(pickerTarget.folderId, app.componentKey)
                            } else {
                                viewModel.addAppToFolder(pickerTarget.folderId, app)
                            }
                        }
                        is AppPickerTarget.AddToDesktopPage -> {
                            viewModel.addAppShortcutToDesktop(app, pickerTarget.pageIndex)
                        }
                    }
                },
                onDismiss = { viewModel.setAppPickerTarget(null) },
            )
        }
    }
}
