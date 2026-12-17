package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopItem
import com.example.model.GestureAction
import com.example.model.VaultLockMode
import com.example.service.AliumAccessibilityService
import com.example.ui.components.AccessibilityPromptDialog
import com.example.ui.components.AppContextMenuSheet
import com.example.ui.components.AppPickerDialog
import com.example.ui.components.ControlCenterSheet
import com.example.ui.components.FolderPopupDialog
import com.example.ui.components.FramedAppIconBitmap
import com.example.ui.components.LocalIconCacheVersion
import com.example.ui.components.LockedAppAuthDialog
import com.example.ui.components.PerAppIconPackPickerSheet
import com.example.ui.components.RenameShortcutDialog
import com.example.ui.components.TransitionEffectsPickerSheet
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.components.iconShapeFor
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.GlobalSearchOverlay
import com.example.ui.screens.HiddenVaultScreen
import com.example.ui.screens.HomeWorkspaceScreen
import com.example.ui.screens.LauncherDropTargets
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageInspectorScreen
import com.example.ui.screens.ThemesAndIconsScreen
import com.example.ui.screens.WallpaperBackdrop
import com.example.ui.theme.AliumNovaTheme
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.AppPickerTarget
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherDragState
import com.example.viewmodel.LauncherUiState
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private const val REQUEST_CODE_CONFIGURE_WIDGET = 4102

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIconPackIntent(intent)
        handleLockedAppIntent(intent)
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
        viewModel.onAppBackgrounded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnHome()
        }
        handleIncomingIconPackIntent(intent)
        handleLockedAppIntent(intent)
    }

    private fun handleLockedAppIntent(intent: Intent?) {
        val lockedPkg = intent?.getStringExtra(AliumAccessibilityService.EXTRA_LOCKED_PACKAGE)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return
        viewModel.requestExternalAppLockPrompt(lockedPkg)
    }

    private fun handleIncomingIconPackIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        val isApplyAction = action == "com.alium.launcher.APPLY_ICON_PACK" ||
            action == "com.novalauncher.APPLY_ICON_THEME" ||
            action == "org.adw.launcher.SET_THEME" ||
            action == "com.anddoes.launcher.SET_THEME"
        if (!isApplyAction) return
        val pkg = listOf(
            "com.alium.launcher.extra.ICON_PACK_PACKAGE",
            "icon_pack_package",
            "com.novalauncher.extra.ICON_THEME_PACKAGE",
            "com.anddoes.launcher.THEME_PACKAGE_NAME",
            "theme_package_name",
            "package_name",
            Intent.EXTRA_PACKAGE_NAME,
        ).firstNotNullOfOrNull { key ->
            intent.getStringExtra(key)?.trim()?.takeIf { it.isNotEmpty() }
        }
        if (pkg != null) {
            viewModel.applyExternalIconPackFromIntent(pkg)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemCapabilities()
        viewModel.onLauncherResumed()
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CONFIGURE_WIDGET) {
            viewModel.completePendingSystemWidgetConfigure(resultCode == Activity.RESULT_OK)
        }
    }
}

@Composable
private fun AliumNovaRoot(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dropTargets = remember { LauncherDropTargets() }
    val currentDragState = rememberUpdatedState(state.dragState)
    val currentCustomIconTarget = rememberUpdatedState(state.customIconTargetKey)
    val dragLiftPx = with(density) { 28.dp.toPx() }

    LaunchedEffect(state.destination) {
        if (state.destination != LauncherDestination.HOME &&
            state.destination != LauncherDestination.APP_DRAWER &&
            state.destination != LauncherDestination.GLOBAL_SEARCH
        ) {
            dropTargets.clearTransient()
        }
    }

    val defaultLauncherRequester = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshSystemCapabilities(force = true)
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.completePendingSystemWidgetBind(result.resultCode == Activity.RESULT_OK)
    }

    val customIconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val key = currentCustomIconTarget.value
        if (key != null && uri != null) {
            viewModel.setPerAppCustomIcon(key, uri)
        } else {
            viewModel.setCustomIconTargetKey(null)
        }
    }

    LaunchedEffect(state.customIconTargetKey) {
        if (state.customIconTargetKey != null) {
            customIconPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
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

    LaunchedEffect(state.pendingConfigureWidgetProvider, state.pendingConfigureWidgetId) {
        val provider = state.pendingConfigureWidgetProvider
        val widgetId = state.pendingConfigureWidgetId
        if (provider != null && widgetId != null) {
            val hostActivity = context as? Activity
            val started = hostActivity != null && viewModel.widgetHost.startConfigureActivity(
                activity = hostActivity,
                appWidgetId = widgetId,
                requestCode = REQUEST_CODE_CONFIGURE_WIDGET,
            )
            if (!started) {
                viewModel.completePendingSystemWidgetConfigure(false)
            }
        }
    }

    LaunchedEffect(state.statusBannerMessage) {
        val msg = state.statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    CompositionLocalProvider(LocalIconCacheVersion provides state.iconConfigVersion) {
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val drag = currentDragState.value
                                if (drag != null) {
                                    val pressedChange = event.changes.firstOrNull { it.pressed }
                                    if (pressedChange != null) {
                                        viewModel.updateDragPointer(pressedChange.position)
                                        pressedChange.consume()
                                    } else if (event.type == PointerEventType.Release) {
                                        val releasePos = event.changes.firstOrNull()?.position
                                            ?: viewModel.dragPointerInRoot.value
                                        resolveLauncherDrop(
                                            dropPos = releasePos,
                                            visualLiftPx = dragLiftPx,
                                            dockSlotCount = state.settings.dockSlotCount,
                                            dropTargets = dropTargets,
                                            viewModel = viewModel,
                                        )
                                    } else if (event.type == PointerEventType.Unknown) {
                                        viewModel.cancelDrag()
                                    }
                                }
                            }
                        }
                    },
            ) {
                WallpaperBackdrop(
                    wallpaperId = state.settings.wallpaperId,
                    customWallpaperUri = state.settings.customWallpaperUri,
                    dimAlpha = state.settings.wallpaperDim,
                    diyTheme = state.settings.diyTheme,
                )

                val showHomeBase = state.destination == LauncherDestination.HOME ||
                    state.destination == LauncherDestination.APP_DRAWER ||
                    state.destination == LauncherDestination.GLOBAL_SEARCH

                // Keep Home mounted under App Drawer & Global Search for instant, zero-rebuild transitions!
                if (showHomeBase) {
                    HomeWorkspaceScreen(
                        state = state,
                        dragPointerFlow = viewModel.dragPointerInRoot,
                        widgetHost = viewModel.widgetHost,
                        dropTargets = dropTargets,
                        loadIcon = viewModel::loadIconBitmap,
                        getCachedIcon = viewModel::getCachedIconSync,
                        onSetActivePage = viewModel::setActiveDesktopPage,
                        onLaunchApp = { app, bounds ->
                            viewModel.launchApp(app, hostView = hostView, sourceBounds = bounds)
                        },
                        onLongPressApp = viewModel::showAppContextMenu,
                        onOpenFolder = viewModel::openFolder,
                        onNavigate = viewModel::navigateTo,
                        onSetEditMode = viewModel::setEditMode,
                        onOpenControlCenter = { viewModel.setShowControlCenter(true) },
                        onRemoveDesktopItem = viewModel::removeDesktopItem,
                        onOpenWidgetPicker = { viewModel.setShowWidgetPicker(true) },
                        onOpenEffectsPicker = { viewModel.setShowEffectsPicker(true) },
                        onAddDesktopPage = viewModel::addDesktopPage,
                        onRemoveDesktopPage = viewModel::removeDesktopPage,
                        onSetDefaultHomePage = viewModel::setDefaultHomePage,
                        onEditDock = { viewModel.setAppPickerTarget(AppPickerTarget.EditDock) },
                        onDockSwipeUp = viewModel::handleDockSwipeUp,
                        onExecuteGesture = viewModel::handleGesture,
                        onOpenClock = viewModel::openSystemClock,
                        onRefreshWeather = viewModel::refreshWeather,
                        onRefreshTelemetry = { viewModel.refreshSystemCapabilities(force = true) },
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onOpenSystemSettings = viewModel::openSystemSettings,
                        onRequestSetDefaultLauncher = {
                            defaultLauncherRequester.launch(viewModel.createDefaultLauncherIntent())
                        },
                        onDismissOnboarding = viewModel::dismissOnboarding,
                        onUpdateHubNote = viewModel::updateQuickHubNote,
                        onStartDragDesktopItem = viewModel::startDragDesktopItem,
                        onStartDragDockApp = viewModel::startDragFromDock,
                    )
                }

                AnimatedVisibility(
                    visible = state.destination == LauncherDestination.APP_DRAWER,
                    enter = slideInVertically(
                        animationSpec = tween(95, easing = FastOutSlowInEasing),
                    ) { (it * 0.22f).roundToInt() } + fadeIn(tween(80)),
                    exit = slideOutVertically(
                        animationSpec = tween(85, easing = FastOutSlowInEasing),
                    ) { (it * 0.18f).roundToInt() } + fadeOut(tween(75)),
                    label = "app_drawer_overlay",
                ) {
                    AppDrawerScreen(
                        state = state,
                        loadIcon = viewModel::loadIconBitmap,
                        getCachedIcon = viewModel::getCachedIconSync,
                        onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                        onLaunchApp = { app, bounds ->
                            viewModel.launchApp(app, hostView = hostView, sourceBounds = bounds)
                        },
                        onLongPressApp = { app -> viewModel.showAppContextMenu(app, null) },
                        onStartDragFromDrawer = viewModel::startDragFromDrawer,
                        onNavigate = viewModel::navigateTo,
                        onSelectLayoutMode = { mode ->
                            viewModel.updateSettings { it.copy(drawerLayoutMode = mode) }
                        },
                    )
                }

                AnimatedVisibility(
                    visible = state.destination == LauncherDestination.GLOBAL_SEARCH,
                    enter = slideInVertically(
                        animationSpec = tween(90, easing = FastOutSlowInEasing),
                    ) { (it * 0.18f).roundToInt() } + fadeIn(tween(80)),
                    exit = slideOutVertically(
                        animationSpec = tween(85, easing = FastOutSlowInEasing),
                    ) { (it * 0.16f).roundToInt() } + fadeOut(tween(75)),
                    label = "global_search_overlay",
                ) {
                    GlobalSearchOverlay(
                        state = state,
                        loadIcon = viewModel::loadIconBitmap,
                        getCachedIcon = viewModel::getCachedIconSync,
                        onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                        onSearchContacts = viewModel::searchContacts,
                        onRefreshCapabilities = { viewModel.refreshSystemCapabilities(force = true) },
                        onLaunchApp = { app -> viewModel.launchApp(app, hostView = hostView) },
                        onOpenSystemSettings = viewModel::openSystemSettings,
                        onWebSearch = viewModel::openWebSearch,
                    )
                }

                if (!showHomeBase) {
                    AnimatedContent(
                        targetState = state.destination,
                        transitionSpec = {
                            (scaleIn(
                                initialScale = 0.97f,
                                animationSpec = tween(110, easing = FastOutSlowInEasing),
                            ) + fadeIn(tween(95))) togetherWith fadeOut(tween(80))
                        },
                        label = "secondary_destination",
                    ) { destination ->
                        when (destination) {
                            LauncherDestination.THEMES_AND_ICONS -> ThemesAndIconsScreen(
                                state = state,
                                loadIcon = viewModel::loadIconBitmap,
                                getCachedIcon = viewModel::getCachedIconSync,
                                loadPackOwnIcon = viewModel::loadPackOwnIcon,
                                loadIconPackPreviews = viewModel::loadIconPackPreviews,
                                loadIconPackDrawableNames = viewModel::loadIconPackDrawableNames,
                                loadIconPackDrawableBitmap = viewModel::loadIconPackDrawableBitmap,
                                onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                                onRefreshIconPacks = viewModel::refreshAppsAndIconPacks,
                                onApplyTheme = viewModel::applyThemePreset,
                                onSaveDiyTheme = viewModel::saveAndApplyDiyTheme,
                                onSelectBuiltInWallpaper = viewModel::selectBuiltInWallpaper,
                                onSelectCustomWallpaperUri = viewModel::selectCustomWallpaper,
                                onApplyWallpaperToSystem = viewModel::applyBuiltInWallpaperToSystem,
                                onUpdateSettings = viewModel::updateSettings,
                                onSelectIconPack = viewModel::selectIconPack,
                            )

                            LauncherDestination.HIDDEN_VAULT -> HiddenVaultScreen(
                                state = state,
                                loadIcon = viewModel::loadIconBitmap,
                                getCachedIcon = viewModel::getCachedIconSync,
                                onBack = { viewModel.navigateTo(LauncherDestination.HOME) },
                                onSetPin = viewModel::setVaultPin,
                                onSetPattern = viewModel::setVaultPattern,
                                onVerifyPin = viewModel::verifyVaultPin,
                                onVerifyPattern = viewModel::verifyVaultPattern,
                                onBiometricSuccess = viewModel::unlockVaultBiometric,
                                onSelectLockMode = viewModel::selectVaultLockMode,
                                onLaunchApp = { app -> viewModel.launchApp(app, bypassLock = true, hostView = hostView) },
                                onToggleHideApp = viewModel::toggleAppHidden,
                                onToggleLockApp = viewModel::toggleAppLocked,
                            )

                            LauncherDestination.STORAGE_INSPECTOR -> StorageInspectorScreen(
                                state = state,
                                loadIcon = viewModel::loadIconBitmap,
                                getCachedIcon = viewModel::getCachedIconSync,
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

                            else -> Unit
                        }
                    }
                }

                // Floating Drag Ghost Preview rendered above everything
                val activeDrag = state.dragState
                if (activeDrag != null) {
                    FloatingDragIconOverlay(
                        dragState = activeDrag,
                        dragPointerFlow = viewModel.dragPointerInRoot,
                        state = state,
                        loadIcon = viewModel::loadIconBitmap,
                        getCachedIcon = viewModel::getCachedIconSync,
                        modifier = Modifier.zIndex(60f),
                    )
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
            val hasCustomIcon = contextApp.componentKey in state.settings.perAppCustomIcons
            val dockSwipeTargetKey = state.settings.dockSwipeUpShortcuts[contextApp.componentKey]
            val dockSwipeAppLabel = dockSwipeTargetKey?.let { key ->
                state.visibleApps.firstOrNull { it.componentKey == key }?.label
            }
            AppContextMenuSheet(
                app = contextApp,
                desktopItemId = desktopId,
                isInDock = inDock,
                isLocked = isLocked,
                hasCustomIcon = hasCustomIcon,
                hasInstalledIconPacks = state.iconPacks.isNotEmpty(),
                dockSwipeUpAppLabel = dockSwipeAppLabel,
                quickShortcuts = state.contextAppShortcuts,
                onDismiss = { viewModel.showAppContextMenu(null) },
                onLaunch = {
                    viewModel.showAppContextMenu(null)
                    viewModel.launchApp(contextApp, hostView = hostView)
                },
                onLaunchQuickShortcut = { shortcutId ->
                    viewModel.launchAppQuickShortcut(contextApp.packageName, shortcutId)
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
                onChangeCustomIcon = { viewModel.setCustomIconTargetKey(contextApp.componentKey) },
                onChooseIconFromPack = if (state.iconPacks.isNotEmpty()) {
                    { viewModel.setIconPackPickerTargetKey(contextApp.componentKey) }
                } else {
                    null
                },
                onResetCustomIcon = if (hasCustomIcon) {
                    {
                        viewModel.setPerAppCustomIcon(contextApp.componentKey, null)
                        viewModel.showAppContextMenu(null)
                    }
                } else {
                    null
                },
                onAssignDockSwipeUp = if (inDock) {
                    {
                        viewModel.showAppContextMenu(null)
                        viewModel.setAppPickerTarget(AppPickerTarget.AssignDockSwipeUp(contextApp.componentKey))
                    }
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

        // Per-App Icon Pack Picker Sheet
        val packPickerTargetKey = state.iconPackPickerTargetKey
        if (packPickerTargetKey != null && state.iconPacks.isNotEmpty()) {
            val targetApp = state.visibleApps.firstOrNull { it.componentKey == packPickerTargetKey }
            PerAppIconPackPickerSheet(
                appLabel = targetApp?.label ?: "App",
                iconPacks = state.iconPacks,
                initialPackPackage = state.settings.selectedIconPackPackage,
                loadIconPackDrawableNames = viewModel::loadIconPackDrawableNames,
                loadIconPackDrawableBitmap = viewModel::loadIconPackDrawableBitmap,
                onSelectIcon = { packPkg, drawableName ->
                    viewModel.setPerAppIconFromPack(packPickerTargetKey, packPkg, drawableName)
                },
                onDismiss = { viewModel.setIconPackPickerTargetKey(null) },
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
            val effectiveLockMode = when {
                state.settings.vaultLockMode == VaultLockMode.PIN_4_DIGIT && state.settings.vaultPinHash != null -> VaultLockMode.PIN_4_DIGIT
                state.settings.vaultLockMode == VaultLockMode.PATTERN_3X3 && state.settings.vaultPatternHash != null -> VaultLockMode.PATTERN_3X3
                state.settings.vaultPinHash != null -> VaultLockMode.PIN_4_DIGIT
                else -> VaultLockMode.PATTERN_3X3
            }
            LockedAppAuthDialog(
                app = lockedApp,
                lockMode = effectiveLockMode,
                biometricEnabled = state.settings.biometricVaultEnabled,
                lockoutRemainingSeconds = state.vaultLockoutRemainingSeconds,
                onVerifyPin = viewModel::verifyVaultPin,
                onVerifyPattern = viewModel::verifyVaultPattern,
                onUnlocked = { viewModel.completePendingLockedAppUnlock(hostView) },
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
                val appMap = remember(state.visibleApps) {
                    state.visibleApps.associateBy { it.componentKey }
                }
                val appsInFolder = folder.appComponentKeys.mapNotNull { appMap[it] }
                FolderPopupDialog(
                    folder = folder,
                    appsInFolder = appsInFolder,
                    shapeStyle = state.settings.iconShape,
                    frameStyle = state.settings.iconFrame,
                    folderStyle = state.settings.folderStyle,
                    folderColumns = state.settings.folderColumns,
                    loadIcon = viewModel::loadIconBitmap,
                    getCachedIcon = viewModel::getCachedIconSync,
                    onDismiss = { viewModel.openFolder(null) },
                    onLaunchApp = { app -> viewModel.launchApp(app, hostView = hostView) },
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
                is AppPickerTarget.AssignDockSwipeUp -> state.settings.dockSwipeUpShortcuts[pickerTarget.dockComponentKey]
                    ?.let { setOf(it) }
                    ?: emptySet()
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
                        is AppPickerTarget.AssignDockSwipeUp -> {
                            val next = if (app.componentKey in selectedKeys) null else app.componentKey
                            viewModel.assignDockSwipeUpApp(pickerTarget.dockComponentKey, next)
                        }
                    }
                },
                onDismiss = { viewModel.setAppPickerTarget(null) },
            )
        }
    }
    }
}

private fun resolveLauncherDrop(
    dropPos: Offset,
    visualLiftPx: Float,
    dockSlotCount: Int,
    dropTargets: LauncherDropTargets,
    viewModel: LauncherViewModel,
) {
    val liftedPos = dropPos.copy(y = (dropPos.y - visualLiftPx).coerceAtLeast(0f))

    // 1. Check top drop bar actions (Remove, App Info, Uninstall)
    val hitTopAction = dropTargets.topActionBounds.entries.firstOrNull { (_, rect) ->
        rect != Rect.Zero && (rect.contains(liftedPos) || rect.contains(dropPos))
    }
    if (hitTopAction != null) {
        viewModel.finishDragOnTopAction(hitTopAction.key)
        return
    }

    // 2. Check Dock slots & Dock bar area
    val dockHit = dropTargets.dockAreaBounds != Rect.Zero &&
        (dropTargets.dockAreaBounds.contains(liftedPos) || dropTargets.dockAreaBounds.contains(dropPos))
    if (dockHit) {
        val dockTargetPos = if (dropTargets.dockAreaBounds.contains(liftedPos)) liftedPos else dropPos
        val pageStart = dropTargets.currentDockPage * dockSlotCount
        val pageEnd = pageStart + dockSlotCount
        val activeDockSlots = dropTargets.dockSlotBounds.entries
            .filter { (idx, rect) -> idx in pageStart until pageEnd && rect != Rect.Zero }
            .ifEmpty {
                dropTargets.dockSlotBounds.entries.filter { (_, rect) -> rect != Rect.Zero }
            }
        val dockSlot = activeDockSlots.minByOrNull { (_, rect) ->
            (rect.center - dockTargetPos).getDistance()
        }
        viewModel.finishDragOnDock(dockSlot?.key)
        return
    }

    // 3. Check current Desktop page slots using visually aligned lifted position
    val currentPage = dropTargets.currentDesktopPage
    val pageSlots = dropTargets.slotBounds.entries
        .filter { (key, rect) -> key.first == currentPage && rect != Rect.Zero }

    val exactSlot = pageSlots.firstOrNull { (_, rect) -> rect.contains(liftedPos) }
        ?: pageSlots.firstOrNull { (_, rect) -> rect.contains(dropPos) }
    if (exactSlot != null) {
        viewModel.finishDragOnDesktopSlot(
            targetPage = currentPage,
            targetSlot = exactSlot.key.second,
            mergeIntoFolder = true,
        )
        return
    }

    val desktopTargetPos = if (dropTargets.desktopAreaBounds.contains(liftedPos)) liftedPos else dropPos
    if (dropTargets.desktopAreaBounds != Rect.Zero && dropTargets.desktopAreaBounds.contains(desktopTargetPos)) {
        val nearest = pageSlots.minByOrNull { (_, rect) -> (rect.center - desktopTargetPos).getDistance() }
        if (nearest != null) {
            viewModel.finishDragOnDesktopSlot(
                targetPage = currentPage,
                targetSlot = nearest.key.second,
                mergeIntoFolder = true,
            )
            return
        }
    }

    viewModel.cancelDrag()
}

@Composable
private fun FloatingDragIconOverlay(
    dragState: LauncherDragState,
    dragPointerFlow: StateFlow<Offset>,
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val density = LocalDensity.current
    val iconSize = (state.settings.iconSizeDp + 6).dp
    val halfPx = with(density) { iconSize.toPx() / 2f }
    val liftOffsetPx = with(density) { 28.dp.toPx() }
    val pointerInRoot by dragPointerFlow.collectAsStateWithLifecycle()

    var popped by remember(dragState.app?.componentKey, dragState.desktopItemId) { mutableStateOf(false) }
    LaunchedEffect(dragState.app?.componentKey, dragState.desktopItemId) {
        popped = true
    }
    val dragScale by animateFloatAsState(
        targetValue = if (popped) 1.1f else 0.96f,
        animationSpec = tween(110, easing = FastOutSlowInEasing),
        label = "floating_drag_scale",
    )

    val iconCacheVersion = LocalIconCacheVersion.current
    var bitmap by remember(dragState.app?.componentKey, iconCacheVersion) {
        mutableStateOf(
            dragState.app?.let { getCachedIcon?.invoke(it.packageName, it.activityName) },
        )
    }
    LaunchedEffect(dragState.app?.componentKey, iconCacheVersion) {
        val cached = dragState.app?.let { getCachedIcon?.invoke(it.packageName, it.activityName) }
        if (cached != null) {
            if (bitmap !== cached) bitmap = cached
        } else {
            val app = dragState.app
            bitmap = if (app != null) loadIcon(app.packageName, app.activityName) else null
        }
    }

    Box(
        modifier = modifier
            .offset {
                IntOffset(
                    x = (pointerInRoot.x - halfPx).roundToInt(),
                    y = (pointerInRoot.y - halfPx - liftOffsetPx).roundToInt(),
                )
            }
            .scale(dragScale)
            .size(iconSize + 10.dp)
            .shadow(16.dp, iconShapeFor(state.settings.iconShape))
            .clip(iconShapeFor(state.settings.iconShape))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(2.dp, tokens.accentPrimary, iconShapeFor(state.settings.iconShape))
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (dragState.app != null) {
            FramedAppIconBitmap(
                bitmap = bitmap,
                contentDescription = dragState.app.label,
                iconSize = iconSize,
                shape = iconShapeFor(state.settings.iconShape),
                frameStyle = state.settings.iconFrame,
                accentPrimary = tokens.accentPrimary,
                accentSecondary = tokens.accentSecondary,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.glassSurface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Folder,
                    contentDescription = dragState.folder?.name ?: "Folder",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(iconSize * 0.6f),
                )
            }
        }
    }
}
