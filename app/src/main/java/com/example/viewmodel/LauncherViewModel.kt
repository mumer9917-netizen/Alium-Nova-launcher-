package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.ContactsAndStorageHelper
import com.example.data.LauncherPreferencesRepository
import com.example.data.WeatherRepository
import com.example.model.AppQuickShortcutInfo
import com.example.model.AppStorageInfo
import com.example.model.BuiltInWidgetType
import com.example.model.ContactEntry
import com.example.model.DesktopItem
import com.example.model.DeviceTelemetry
import com.example.model.DiyThemeConfig
import com.example.model.GestureAction
import com.example.model.IconFrameStyle
import com.example.model.IconPackInfo
import com.example.model.InstalledAppInfo
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.LiveWallpaperEffect
import com.example.model.NotificationDigestItem
import com.example.model.SmartCategory
import com.example.model.SystemWidgetProviderInfo
import com.example.model.VaultLockMode
import com.example.model.WeatherInfo
import com.example.service.AliumAccessibilityService
import com.example.service.AliumNotificationListenerService
import com.example.widget.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.UUID

enum class LauncherDestination {
    HOME,
    APP_DRAWER,
    THEMES_AND_ICONS,
    SETTINGS,
    HIDDEN_VAULT,
    GLOBAL_SEARCH,
    STORAGE_INSPECTOR,
}

data class LauncherDragState(
    val app: InstalledAppInfo? = null,
    val folder: DesktopItem.AppFolder? = null,
    val desktopItemId: String? = null,
    val fromDrawer: Boolean = false,
    val fromDockIndex: Int? = null,
    val keepEditModeOnDrop: Boolean = false,
    val pointerInRoot: Offset = Offset.Zero,
)

data class LauncherUiState(
    val isLoading: Boolean = true,
    val destination: LauncherDestination = LauncherDestination.HOME,
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<InstalledAppInfo> = emptyList(),
    val visibleApps: List<InstalledAppInfo> = emptyList(),
    val frequentApps: List<InstalledAppInfo> = emptyList(),
    val smartFolders: Map<SmartCategory, List<InstalledAppInfo>> = emptyMap(),
    val desktopItems: List<DesktopItem> = emptyList(),
    val dockApps: List<InstalledAppInfo> = emptyList(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val systemWidgetProviders: List<SystemWidgetProviderInfo> = emptyList(),
    val unreadBadgeCounts: Map<String, Int> = emptyMap(),
    val notificationDigest: List<NotificationDigestItem> = emptyList(),
    val notificationAccessGranted: Boolean = false,
    val accessibilityLockGranted: Boolean = false,
    val contactsPermissionGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val weather: WeatherInfo = WeatherInfo("Lahore", 26, 30, 19, "Clear Sky", 0, false),
    val appStorageList: List<AppStorageInfo> = emptyList(),
    val isLoadingStorage: Boolean = false,
    val searchContacts: List<ContactEntry> = emptyList(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val isDefaultLauncher: Boolean = false,
    val flashlightOn: Boolean = false,
    val isEditMode: Boolean = false,
    val showControlCenter: Boolean = false,
    val activeDesktopPage: Int = 0,
    val openFolderId: String? = null,
    val contextMenuApp: InstalledAppInfo? = null,
    val contextMenuDesktopItemId: String? = null,
    val contextAppShortcuts: List<AppQuickShortcutInfo> = emptyList(),
    val renameShortcutItemId: String? = null,
    val customIconTargetKey: String? = null,
    val dockSwipeTargetKey: String? = null,
    val pendingLockedApp: InstalledAppInfo? = null,
    val showAccessibilityPrompt: Boolean = false,
    val showWidgetPicker: Boolean = false,
    val showEffectsPicker: Boolean = false,
    val appPickerTarget: AppPickerTarget? = null,
    val pendingBindWidgetProvider: SystemWidgetProviderInfo? = null,
    val pendingBindWidgetId: Int? = null,
    val vaultUnlocked: Boolean = false,
    val dragState: LauncherDragState? = null,
    val statusBannerMessage: String? = null,
)

sealed interface AppPickerTarget {
    data class AddToDesktopPage(val pageIndex: Int) : AppPickerTarget
    data object EditDock : AppPickerTarget
    data class AddToFolder(val folderId: String) : AppPickerTarget
    data class AssignDockSwipeUp(val dockComponentKey: String) : AppPickerTarget
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepo = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val weatherRepo = WeatherRepository()
    val widgetHost = LauncherWidgetHost(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _allInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    @Volatile private var lastCapabilitiesRefreshMs = 0L
    @Volatile private var lastTelemetryRefreshMs = 0L

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAppsAndIconPacks()
        }
    }

    init {
        registerPackageListener()
        observeData()
        observeFrequentApps()
        observeUnreadCounts()
        refreshAppsAndIconPacks()
        refreshWeather()
    }

    private fun registerPackageListener() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val app = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            app.registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            app.registerReceiver(packageReceiver, filter)
        }
    }

    override fun onCleared() {
        super.onCleared()
        widgetHost.stopListening()
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.vaultUnlocked) {
            _uiState.update { it.copy(vaultUnlocked = false) }
        }
        if (_uiState.value.dragState != null) {
            cancelDrag()
        }
    }

    private fun observeUnreadCounts() {
        viewModelScope.launch {
            combine(
                AliumNotificationListenerService.unreadCounts,
                AliumNotificationListenerService.digestItems,
            ) { counts, digest -> counts to digest }
                .collect { (counts, digest) ->
                    _uiState.update {
                        it.copy(
                            unreadBadgeCounts = counts,
                            notificationDigest = digest,
                        )
                    }
                }
        }
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                prefsRepo.settingsFlow,
                _allInstalledApps,
                prefsRepo.desktopItemsFlow,
                prefsRepo.dockComponentsFlow,
            ) { settings, apps, savedDesktop, savedDock ->
                appRepo.setIconConfig(settings.selectedIconPackPackage, settings.perAppCustomIcons)

                val visible = apps.filter { it.packageName !in settings.hiddenPackages }
                val smartMap = SmartCategory.entries
                    .associateWith { cat -> visible.filter { it.category == cat } }
                    .filterValues { it.isNotEmpty() }

                val maxDockApps = settings.dockSlotCount * settings.dockPagesCount
                val dock = resolveDockApps(visible, savedDock, maxDockApps)
                val desktop = normalizeDesktopSlots(
                    savedDesktop ?: buildDefaultDesktop(visible),
                    settings.desktopColumns,
                )

                Triple(settings, Pair(visible, smartMap), Triple(dock, desktop, apps))
            }.collect { (settings, appPair, layoutTriple) ->
                val (visible, smartMap) = appPair
                val (dock, desktop, allApps) = layoutTriple
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        settings = settings,
                        allApps = allApps,
                        visibleApps = visible,
                        smartFolders = smartMap,
                        desktopItems = desktop,
                        dockApps = dock,
                    )
                }
            }
        }
    }

    private fun observeFrequentApps() {
        viewModelScope.launch {
            combine(
                _allInstalledApps,
                prefsRepo.settingsFlow.map { it.hiddenPackages }.distinctUntilChanged(),
                prefsRepo.launchCountsFlow,
            ) { apps, hiddenPackages, launchCounts ->
                apps.asSequence()
                    .filter { it.packageName !in hiddenPackages }
                    .sortedByDescending { launchCounts[it.componentKey] ?: 0 }
                    .take(5)
                    .toList()
            }.collect { frequent ->
                _uiState.update { state ->
                    if (state.frequentApps == frequent) state else state.copy(frequentApps = frequent)
                }
            }
        }
    }

    fun refreshAppsAndIconPacks() {
        viewModelScope.launch {
            val apps = appRepo.loadInstalledApps()
            val packs = appRepo.loadInstalledIconPacks()
            val providers = withContext(Dispatchers.IO) { widgetHost.getInstalledWidgetProviders() }
            val telemetry = withContext(Dispatchers.IO) { appRepo.readDeviceTelemetry() }
            _allInstalledApps.value = apps
            refreshSystemCapabilities()
            _uiState.update {
                it.copy(
                    iconPacks = packs,
                    systemWidgetProviders = providers,
                    telemetry = telemetry,
                )
            }
            if (prefsRepo.desktopItemsFlow.first() == null && apps.isNotEmpty()) {
                prefsRepo.saveDesktopItems(buildDefaultDesktop(apps))
            }
            if (prefsRepo.dockComponentsFlow.first() == null && apps.isNotEmpty()) {
                val maxDock = _uiState.value.settings.let { it.dockSlotCount * it.dockPagesCount }
                val defaultDock = pickSmartDockDefaults(apps, maxDock)
                prefsRepo.saveDockComponents(defaultDock.map { it.componentKey })
            }
            launch(Dispatchers.IO) {
                val priorityKeys = buildSet {
                    _uiState.value.dockApps.forEach { add(it.componentKey) }
                    _uiState.value.desktopItems.forEach { item ->
                        if (item is DesktopItem.AppShortcut) add("${item.packageName}/${item.activityName}")
                        if (item is DesktopItem.AppFolder) item.appComponentKeys.take(4).forEach(::add)
                    }
                }
                val prioritized = apps.sortedBy { if (it.componentKey in priorityKeys) 0 else 1 }
                appRepo.preloadIcons(prioritized)
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val city = _uiState.value.settings.weatherCity
            val weather = weatherRepo.fetchWeatherForCity(city)
            val telemetry = withContext(Dispatchers.IO) { appRepo.readDeviceTelemetry() }
            _uiState.update {
                it.copy(
                    weather = weather,
                    telemetry = telemetry,
                )
            }
        }
    }

    fun refreshSystemCapabilities(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (force || now - lastCapabilitiesRefreshMs >= 2_000L) {
            lastCapabilitiesRefreshMs = now
            val ctx = getApplication<Application>()
            _uiState.update {
                it.copy(
                    isDefaultLauncher = appRepo.isDefaultLauncher(),
                    notificationAccessGranted = AliumNotificationListenerService.isPermissionGranted(ctx),
                    accessibilityLockGranted = AliumAccessibilityService.isServiceEnabled(),
                    contactsPermissionGranted = ContactsAndStorageHelper.hasContactsPermission(ctx),
                    usageStatsGranted = ContactsAndStorageHelper.hasUsageStatsPermission(ctx),
                )
            }
        }
        if (force || now - lastTelemetryRefreshMs >= 10_000L) {
            lastTelemetryRefreshMs = now
            viewModelScope.launch(Dispatchers.IO) {
                val telemetry = appRepo.readDeviceTelemetry()
                _uiState.update { it.copy(telemetry = telemetry) }
            }
        }
    }

    fun refreshStorageInspector() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStorage = true) }
            val apps = _allInstalledApps.value.ifEmpty {
                appRepo.loadInstalledApps().also { loaded ->
                    if (loaded.isNotEmpty()) _allInstalledApps.value = loaded
                }
            }
            val list = ContactsAndStorageHelper.inspectInstalledAppsStorage(
                getApplication(),
                apps,
            )
            val telemetry = withContext(Dispatchers.IO) { appRepo.readDeviceTelemetry() }
            _uiState.update {
                it.copy(
                    appStorageList = list,
                    isLoadingStorage = false,
                    usageStatsGranted = ContactsAndStorageHelper.hasUsageStatsPermission(getApplication()),
                    telemetry = telemetry,
                )
            }
        }
    }

    fun searchContacts(query: String) {
        viewModelScope.launch {
            val contacts = ContactsAndStorageHelper.searchContacts(getApplication(), query)
            _uiState.update { it.copy(searchContacts = contacts) }
        }
    }

    fun getCachedIconSync(packageName: String, activityName: String): ImageBitmap? {
        val mono = _uiState.value.settings.iconFrame == IconFrameStyle.MONOCHROME_TINT
        return appRepo.getCachedAppIcon(packageName, activityName, monochrome = mono)
    }

    suspend fun loadIconBitmap(packageName: String, activityName: String): ImageBitmap? {
        val frame = _uiState.value.settings.iconFrame
        if (frame == IconFrameStyle.MONOCHROME_TINT) {
            appRepo.getMonochromeAppIcon(packageName, activityName)?.let { return it }
        }
        return appRepo.getAppIcon(packageName, activityName)
    }

    fun navigateTo(destination: LauncherDestination) {
        _uiState.update {
            it.copy(
                destination = destination,
                isEditMode = false,
                showControlCenter = false,
                contextMenuApp = null,
                openFolderId = null,
            )
        }
        if (destination == LauncherDestination.HOME) {
            refreshSystemCapabilities()
        } else if (destination == LauncherDestination.STORAGE_INSPECTOR) {
            refreshStorageInspector()
        }
    }

    fun returnHome() {
        _uiState.update {
            it.copy(
                destination = LauncherDestination.HOME,
                isEditMode = false,
                showControlCenter = false,
                openFolderId = null,
                contextMenuApp = null,
                renameShortcutItemId = null,
                customIconTargetKey = null,
                dockSwipeTargetKey = null,
                pendingLockedApp = null,
                showWidgetPicker = false,
                showEffectsPicker = false,
                appPickerTarget = null,
                vaultUnlocked = false,
                dragState = null,
            )
        }
    }

    fun setActiveDesktopPage(page: Int) {
        _uiState.update { it.copy(activeDesktopPage = page) }
    }

    fun setEditMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isEditMode = enabled,
                showControlCenter = false,
                contextMenuApp = null,
                openFolderId = null,
            )
        }
    }

    fun setShowControlCenter(show: Boolean) {
        _uiState.update { it.copy(showControlCenter = show) }
    }

    fun openFolder(folderId: String?) {
        _uiState.update { it.copy(openFolderId = folderId) }
    }

    fun showAppContextMenu(app: InstalledAppInfo?, desktopItemId: String? = null) {
        _uiState.update {
            it.copy(
                contextMenuApp = app,
                contextMenuDesktopItemId = desktopItemId,
                contextAppShortcuts = emptyList(),
            )
        }
        if (app != null) {
            viewModelScope.launch {
                val shortcuts = appRepo.loadAppQuickShortcuts(app.packageName)
                _uiState.update { current ->
                    if (current.contextMenuApp?.packageName == app.packageName) {
                        current.copy(contextAppShortcuts = shortcuts)
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun launchAppQuickShortcut(packageName: String, shortcutId: String) {
        showAppContextMenu(null)
        if (!appRepo.launchAppShortcut(packageName, shortcutId)) {
            showBanner("Set Alium Nova as Default Launcher to launch app shortcuts")
        }
    }

    fun setRenameShortcutItemId(itemId: String?) {
        _uiState.update { it.copy(renameShortcutItemId = itemId, contextMenuApp = null) }
    }

    fun setCustomIconTargetKey(componentKey: String?) {
        _uiState.update { it.copy(customIconTargetKey = componentKey, contextMenuApp = null) }
    }

    fun setPerAppCustomIcon(componentKey: String, uri: Uri?) {
        if (uri != null) {
            try {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Exception) {
            }
        }
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val next = s.perAppCustomIcons.toMutableMap()
                if (uri == null) {
                    next.remove(componentKey)
                } else {
                    next[componentKey] = uri.toString()
                }
                s.copy(perAppCustomIcons = next)
            }
            _uiState.update {
                it.copy(
                    customIconTargetKey = null,
                    statusBannerMessage = if (uri == null) "Restored default app icon" else "Custom icon applied",
                )
            }
        }
    }

    fun assignDockSwipeUpApp(dockKey: String, targetKey: String?) {
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val next = s.dockSwipeUpShortcuts.toMutableMap()
                if (targetKey.isNullOrBlank()) next.remove(dockKey) else next[dockKey] = targetKey
                s.copy(dockSwipeUpShortcuts = next)
            }
            _uiState.update {
                it.copy(
                    appPickerTarget = null,
                    statusBannerMessage = if (targetKey == null) "Cleared dock swipe-up action" else "Dock swipe-up shortcut saved",
                )
            }
        }
    }

    fun handleDockSwipeUp(dockApp: InstalledAppInfo) {
        val targetKey = _uiState.value.settings.dockSwipeUpShortcuts[dockApp.componentKey]
        val targetApp = targetKey?.let { key ->
            _uiState.value.visibleApps.firstOrNull { it.componentKey == key }
        }
        if (targetApp != null) {
            launchApp(targetApp)
        } else {
            handleGesture(_uiState.value.settings.swipeUpAction)
        }
    }

    fun dismissPendingLockedApp() {
        _uiState.update { it.copy(pendingLockedApp = null) }
    }

    fun dismissAccessibilityPrompt() {
        _uiState.update { it.copy(showAccessibilityPrompt = false) }
    }

    fun setShowWidgetPicker(show: Boolean) {
        _uiState.update { it.copy(showWidgetPicker = show) }
    }

    fun setShowEffectsPicker(show: Boolean) {
        _uiState.update { it.copy(showEffectsPicker = show) }
    }

    fun setAppPickerTarget(target: AppPickerTarget?) {
        _uiState.update { it.copy(appPickerTarget = target) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    fun dismissOnboarding() {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(onboardingCompleted = true) }
        }
    }

    fun updateQuickHubNote(note: String) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(quickHubNote = note) }
        }
    }

    fun launchApp(
        app: InstalledAppInfo,
        bypassLock: Boolean = false,
        hostView: View? = null,
        sourceBounds: Rect? = null,
    ) {
        val settings = _uiState.value.settings
        val hasVaultSecret = settings.vaultPinHash != null || settings.vaultPatternHash != null
        if (!bypassLock && app.packageName in settings.lockedPackages && hasVaultSecret) {
            _uiState.update { it.copy(pendingLockedApp = app) }
            return
        }
        val launched = appRepo.launchApp(
            packageName = app.packageName,
            activityName = app.activityName,
            hostView = hostView,
            sourceBounds = sourceBounds,
        )
        if (!launched) {
            _uiState.update { it.copy(statusBannerMessage = "Unable to launch ${app.label}") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(450L)
            prefsRepo.incrementLaunchCount(app.componentKey)
            if (app.packageName !in settings.seenPackages) {
                prefsRepo.updateSettings { it.copy(seenPackages = it.seenPackages + app.packageName) }
            }
        }
    }

    fun openAppInfo(app: InstalledAppInfo) {
        appRepo.openAppInfo(app.packageName)
        showAppContextMenu(null)
    }

    fun openPackageAppInfo(packageName: String) {
        appRepo.openAppInfo(packageName)
    }

    fun uninstallApp(app: InstalledAppInfo) {
        appRepo.uninstallApp(app.packageName)
        showAppContextMenu(null)
    }

    fun openWebSearch(query: String) {
        appRepo.openWebSearch(query)
    }

    fun openSystemClock() {
        appRepo.openSystemClock()
    }

    fun openSystemSettings(action: String = android.provider.Settings.ACTION_SETTINGS) {
        appRepo.openSystemSettings(action)
    }

    fun createDefaultLauncherIntent(): Intent = appRepo.createDefaultLauncherIntent()

    fun toggleFlashlight() {
        val next = !_uiState.value.flashlightOn
        val ok = appRepo.toggleFlashlight(next)
        _uiState.update {
            if (ok) it.copy(flashlightOn = next)
            else it.copy(statusBannerMessage = "Flashlight hardware not available on this device")
        }
    }

    fun handleGesture(action: GestureAction) {
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_DRAWER -> navigateTo(LauncherDestination.APP_DRAWER)
            GestureAction.QUICK_SEARCH -> navigateTo(LauncherDestination.GLOBAL_SEARCH)
            GestureAction.EXPAND_NOTIFICATIONS -> appRepo.expandNotificationShade()
            GestureAction.OPEN_CONTROL_CENTER -> setShowControlCenter(true)
            GestureAction.OPEN_HIDDEN_VAULT -> navigateTo(LauncherDestination.HIDDEN_VAULT)
            GestureAction.OPEN_THEMES -> navigateTo(LauncherDestination.THEMES_AND_ICONS)
            GestureAction.OPEN_SETTINGS -> navigateTo(LauncherDestination.SETTINGS)
            GestureAction.OPEN_EDIT_MODE -> setEditMode(true)
            GestureAction.LOCK_SCREEN -> {
                if (!AliumAccessibilityService.tryLockScreen()) {
                    _uiState.update { it.copy(showAccessibilityPrompt = true) }
                }
            }
            GestureAction.OPEN_STORAGE_INSPECTOR -> navigateTo(LauncherDestination.STORAGE_INSPECTOR)
        }
    }

    // Free Drag & Drop across App Drawer, Home Grid Slots, Pages & Dock
    fun startDragFromDrawer(app: InstalledAppInfo, pointerInRoot: Offset) {
        _uiState.update {
            it.copy(
                destination = LauncherDestination.HOME,
                isEditMode = true,
                contextMenuApp = null,
                showControlCenter = false,
                openFolderId = null,
                dragState = LauncherDragState(
                    app = app,
                    fromDrawer = true,
                    keepEditModeOnDrop = false,
                    pointerInRoot = pointerInRoot,
                ),
            )
        }
    }

    fun startDragFromDock(
        app: InstalledAppInfo,
        dockIndex: Int,
        pointerInRoot: Offset,
    ) {
        _uiState.update {
            it.copy(
                isEditMode = true,
                contextMenuApp = null,
                showControlCenter = false,
                openFolderId = null,
                dragState = LauncherDragState(
                    app = app,
                    fromDockIndex = dockIndex,
                    fromDrawer = false,
                    keepEditModeOnDrop = it.isEditMode,
                    pointerInRoot = pointerInRoot,
                ),
            )
        }
    }

    fun startDragDesktopItem(
        item: DesktopItem,
        app: InstalledAppInfo?,
        pointerInRoot: Offset,
    ) {
        _uiState.update {
            it.copy(
                isEditMode = true,
                contextMenuApp = null,
                dragState = LauncherDragState(
                    app = app,
                    folder = item as? DesktopItem.AppFolder,
                    desktopItemId = item.id,
                    fromDrawer = false,
                    keepEditModeOnDrop = it.isEditMode,
                    pointerInRoot = pointerInRoot,
                ),
            )
        }
    }

    fun updateDragPointer(pointerInRoot: Offset) {
        _uiState.update { state ->
            val current = state.dragState ?: return@update state
            state.copy(dragState = current.copy(pointerInRoot = pointerInRoot))
        }
    }

    fun cancelDrag() {
        _uiState.update { state ->
            val drag = state.dragState
            state.copy(
                dragState = null,
                isEditMode = drag?.keepEditModeOnDrop ?: state.isEditMode,
            )
        }
    }

    fun finishDragOnDesktopSlot(
        targetPage: Int,
        targetSlot: Int,
        mergeIntoFolder: Boolean = true,
    ) {
        val drag = _uiState.value.dragState ?: return
        _uiState.update {
            it.copy(
                dragState = null,
                isEditMode = drag.keepEditModeOnDrop,
            )
        }

        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(_uiState.value.desktopItems, cols).toMutableList()

            val occupyingIdx = all.indexOfFirst {
                it.pageIndex == targetPage && slotOf(it) == targetSlot
            }

            if ((drag.fromDrawer || drag.fromDockIndex != null) && drag.app != null) {
                val app = drag.app
                if (occupyingIdx >= 0) {
                    val occupant = all[occupyingIdx]
                    if (mergeIntoFolder && occupant is DesktopItem.AppShortcut) {
                        val folder = DesktopItem.AppFolder(
                            id = UUID.randomUUID().toString(),
                            pageIndex = targetPage,
                            name = "New Folder",
                            appComponentKeys = listOf(
                                "${occupant.packageName}/${occupant.activityName}",
                                app.componentKey,
                            ).distinct(),
                            slotIndex = targetSlot,
                        )
                        all[occupyingIdx] = folder
                        prefsRepo.saveDesktopItems(all)
                    } else if (mergeIntoFolder && occupant is DesktopItem.AppFolder) {
                        if (app.componentKey !in occupant.appComponentKeys) {
                            all[occupyingIdx] = occupant.copy(
                                appComponentKeys = occupant.appComponentKeys + app.componentKey,
                            )
                            prefsRepo.saveDesktopItems(all)
                        }
                    } else {
                        val freeSlot = findNextFreeSlot(all, targetPage, cols)
                        all.add(
                            DesktopItem.AppShortcut(
                                id = UUID.randomUUID().toString(),
                                pageIndex = targetPage,
                                packageName = app.packageName,
                                activityName = app.activityName,
                                slotIndex = freeSlot,
                            ),
                        )
                        prefsRepo.saveDesktopItems(all)
                    }
                } else {
                    all.add(
                        DesktopItem.AppShortcut(
                            id = UUID.randomUUID().toString(),
                            pageIndex = targetPage,
                            packageName = app.packageName,
                            activityName = app.activityName,
                            slotIndex = targetSlot,
                        ),
                    )
                    prefsRepo.saveDesktopItems(all)
                }

                if (drag.fromDockIndex != null) {
                    val dockKeys = _uiState.value.dockApps.map { it.componentKey }.toMutableList()
                    if (dockKeys.remove(app.componentKey)) {
                        prefsRepo.saveDockComponents(dockKeys)
                    }
                }
                return@launch
            }

            val draggedId = drag.desktopItemId ?: return@launch
            val draggedIdx = all.indexOfFirst { it.id == draggedId }
            if (draggedIdx < 0) return@launch
            val draggedItem = all[draggedIdx]
            val oldPage = draggedItem.pageIndex
            val oldSlot = slotOf(draggedItem)

            if (occupyingIdx == draggedIdx) return@launch

            if (occupyingIdx >= 0) {
                val targetItem = all[occupyingIdx]
                if (mergeIntoFolder && draggedItem is DesktopItem.AppShortcut) {
                    val draggedKey = "${draggedItem.packageName}/${draggedItem.activityName}"
                    when (targetItem) {
                        is DesktopItem.AppShortcut -> {
                            val targetKey = "${targetItem.packageName}/${targetItem.activityName}"
                            val folder = DesktopItem.AppFolder(
                                id = UUID.randomUUID().toString(),
                                pageIndex = targetPage,
                                name = "New Folder",
                                appComponentKeys = listOf(targetKey, draggedKey).distinct(),
                                slotIndex = targetSlot,
                            )
                            all[occupyingIdx] = folder
                            all.removeAt(draggedIdx)
                            prefsRepo.saveDesktopItems(all)
                            return@launch
                        }
                        is DesktopItem.AppFolder -> {
                            if (draggedKey !in targetItem.appComponentKeys) {
                                all[occupyingIdx] = targetItem.copy(
                                    appComponentKeys = targetItem.appComponentKeys + draggedKey,
                                )
                            }
                            all.removeAt(draggedIdx)
                            prefsRepo.saveDesktopItems(all)
                            return@launch
                        }
                        else -> Unit
                    }
                }
                // Swap slots & pages cleanly
                all[draggedIdx] = withPageAndSlot(draggedItem, targetPage, targetSlot)
                all[occupyingIdx] = withPageAndSlot(targetItem, oldPage, oldSlot)
            } else {
                // Move directly into empty slot (same page or cross-page!)
                all[draggedIdx] = withPageAndSlot(draggedItem, targetPage, targetSlot)
            }
            prefsRepo.saveDesktopItems(all)
        }
    }

    fun finishDragOnDock(dockInsertIndex: Int? = null) {
        val drag = _uiState.value.dragState ?: return
        val app = drag.app
        _uiState.update {
            it.copy(
                dragState = null,
                isEditMode = drag.keepEditModeOnDrop,
            )
        }
        if (app == null) return

        viewModelScope.launch {
            val maxDock = _uiState.value.settings.let { it.dockSlotCount * it.dockPagesCount }
            val currentKeys = _uiState.value.dockApps.map { it.componentKey }.toMutableList()
            val existingDockIdx = currentKeys.indexOf(app.componentKey)

            if (drag.fromDockIndex != null || existingDockIdx >= 0) {
                // Reorder cleanly inside the Dock
                val removeIdx = if (existingDockIdx >= 0) existingDockIdx else drag.fromDockIndex
                if (removeIdx != null && removeIdx in currentKeys.indices) {
                    currentKeys.removeAt(removeIdx)
                }
                val safeIdx = (dockInsertIndex ?: currentKeys.size).coerceIn(0, currentKeys.size)
                currentKeys.add(safeIdx, app.componentKey)
                prefsRepo.saveDockComponents(currentKeys)
                if (drag.desktopItemId != null) {
                    val remainingDesktop = _uiState.value.desktopItems.filterNot { it.id == drag.desktopItemId }
                    prefsRepo.saveDesktopItems(remainingDesktop)
                }
                return@launch
            }

            if (currentKeys.size < maxDock) {
                val safeIdx = (dockInsertIndex ?: currentKeys.size).coerceIn(0, currentKeys.size)
                currentKeys.add(safeIdx, app.componentKey)
                prefsRepo.saveDockComponents(currentKeys)
                if (drag.desktopItemId != null) {
                    val remainingDesktop = _uiState.value.desktopItems.filterNot { it.id == drag.desktopItemId }
                    prefsRepo.saveDesktopItems(remainingDesktop)
                }
                showBanner("Added ${app.label} to Dock")
                return@launch
            }

            // Dock is full: replace target slot (and swap displaced app onto Desktop if dragged from Desktop!)
            val replaceIdx = (dockInsertIndex ?: currentKeys.lastIndex).coerceIn(0, currentKeys.lastIndex)
            val displacedKey = currentKeys[replaceIdx]
            currentKeys[replaceIdx] = app.componentKey
            prefsRepo.saveDockComponents(currentKeys)

            if (drag.desktopItemId != null) {
                val parts = displacedKey.split('/', limit = 2)
                val updatedDesktop = if (parts.size == 2) {
                    _uiState.value.desktopItems.map { item ->
                        if (item.id == drag.desktopItemId && item is DesktopItem.AppShortcut) {
                            item.copy(
                                packageName = parts[0],
                                activityName = parts[1],
                                customLabel = null,
                            )
                        } else {
                            item
                        }
                    }
                } else {
                    _uiState.value.desktopItems.filterNot { it.id == drag.desktopItemId }
                }
                prefsRepo.saveDesktopItems(updatedDesktop)
                showBanner("Swapped ${app.label} with Dock slot")
            } else {
                showBanner("Placed ${app.label} in Dock")
            }
        }
    }

    fun finishDragOnTopAction(action: String) {
        val drag = _uiState.value.dragState ?: return
        _uiState.update {
            it.copy(
                dragState = null,
                isEditMode = drag.keepEditModeOnDrop,
            )
        }
        when (action) {
            "remove" -> {
                if (drag.fromDockIndex != null && drag.app != null) {
                    viewModelScope.launch {
                        val nextDock = _uiState.value.dockApps
                            .map { it.componentKey }
                            .filterNot { it == drag.app.componentKey }
                        prefsRepo.saveDockComponents(nextDock)
                        showBanner("Removed ${drag.app.label} from Dock")
                    }
                } else {
                    drag.desktopItemId?.let { removeDesktopItem(it) }
                }
            }
            "info" -> drag.app?.let { openAppInfo(it) }
            "uninstall" -> drag.app?.let {
                if (!it.isSystemApp) uninstallApp(it)
            }
        }
    }

    // Theme, DIY & Icon Customization
    fun applyThemePreset(preset: LauncherThemePreset) {
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    themePreset = preset,
                    wallpaperId = preset.wallpaperId,
                    customWallpaperUri = null,
                    diyTheme = it.diyTheme.copy(useCustomGradientWallpaper = false),
                    iconShape = preset.defaultIconShape,
                    iconFrame = preset.defaultIconFrame,
                    clockStyle = preset.defaultClockStyle,
                    dockStyle = preset.defaultDockStyle,
                )
            }
            _uiState.update { it.copy(statusBannerMessage = "Applied ${preset.title} theme") }
        }
    }

    fun saveAndApplyDiyTheme(diyConfig: DiyThemeConfig) {
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    themePreset = LauncherThemePreset.DIY_CUSTOM,
                    diyTheme = diyConfig,
                    customWallpaperUri = if (diyConfig.useCustomGradientWallpaper) null else it.customWallpaperUri,
                    liveWallpaperEffect = if (diyConfig.useCustomGradientWallpaper) LiveWallpaperEffect.NONE else it.liveWallpaperEffect,
                )
            }
            _uiState.update { it.copy(statusBannerMessage = "Applied DIY theme '${diyConfig.themeName}'") }
        }
    }

    fun selectBuiltInWallpaper(wallpaperId: String) {
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    wallpaperId = wallpaperId,
                    customWallpaperUri = null,
                    liveWallpaperEffect = LiveWallpaperEffect.NONE,
                    diyTheme = it.diyTheme.copy(useCustomGradientWallpaper = false),
                )
            }
        }
    }

    fun selectCustomWallpaper(uri: Uri) {
        try {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: Exception) {
        }
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    customWallpaperUri = uri.toString(),
                    liveWallpaperEffect = LiveWallpaperEffect.NONE,
                    diyTheme = it.diyTheme.copy(useCustomGradientWallpaper = false),
                )
            }
        }
    }

    fun applyBuiltInWallpaperToSystem(@DrawableRes resId: Int) {
        viewModelScope.launch {
            val ok = appRepo.applyDrawableAsSystemWallpaper(resId)
            _uiState.update {
                it.copy(
                    statusBannerMessage = if (ok) "System wallpaper updated" else "Updated Alium Nova wallpaper",
                )
            }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            prefsRepo.updateSettings(transform)
        }
    }

    fun selectIconPack(packageName: String?) {
        viewModelScope.launch {
            prefsRepo.updateSettings { it.copy(selectedIconPackPackage = packageName) }
            _uiState.update {
                it.copy(
                    statusBannerMessage = if (packageName == null) {
                        "Restored default app icons"
                    } else {
                        "Applied external icon pack"
                    },
                )
            }
        }
    }

    // Desktop, Folders, System Widgets
    fun addAppShortcutToDesktop(app: InstalledAppInfo, pageIndex: Int) {
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val current = normalizeDesktopSlots(_uiState.value.desktopItems, cols).toMutableList()
            val exists = current.any {
                it is DesktopItem.AppShortcut &&
                    it.pageIndex == pageIndex &&
                    it.packageName == app.packageName &&
                    it.activityName == app.activityName
            }
            if (!exists) {
                val nextSlot = findNextFreeSlot(current, pageIndex, cols)
                current.add(
                    DesktopItem.AppShortcut(
                        id = UUID.randomUUID().toString(),
                        pageIndex = pageIndex,
                        packageName = app.packageName,
                        activityName = app.activityName,
                        slotIndex = nextSlot,
                    ),
                )
                prefsRepo.saveDesktopItems(current)
            }
        }
    }

    fun renameDesktopShortcut(itemId: String, newLabel: String?) {
        viewModelScope.launch {
            val clean = newLabel?.trim()?.takeIf { it.isNotEmpty() }
            val updated = _uiState.value.desktopItems.map { item ->
                if (item is DesktopItem.AppShortcut && item.id == itemId) {
                    item.copy(customLabel = clean)
                } else {
                    item
                }
            }
            prefsRepo.saveDesktopItems(updated)
            setRenameShortcutItemId(null)
        }
    }

    fun moveDesktopItem(itemId: String, delta: Int) {
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(_uiState.value.desktopItems, cols).toMutableList()
            val currentIndex = all.indexOfFirst { it.id == itemId }
            if (currentIndex < 0) return@launch
            val item = all[currentIndex]
            val currentSlot = slotOf(item)
            val targetSlot = (currentSlot + delta).coerceAtLeast(0)
            if (targetSlot == currentSlot) return@launch

            val occupantIdx = all.indexOfFirst {
                it.id != itemId && it.pageIndex == item.pageIndex && slotOf(it) == targetSlot
            }
            if (occupantIdx >= 0) {
                all[occupantIdx] = withPageAndSlot(all[occupantIdx], item.pageIndex, currentSlot)
            }
            all[currentIndex] = withPageAndSlot(item, item.pageIndex, targetSlot)
            prefsRepo.saveDesktopItems(all)
        }
    }

    fun reorderOrMergeDesktopItems(draggedId: String, targetId: String, mergeIntoFolder: Boolean) {
        if (draggedId == targetId) return
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(_uiState.value.desktopItems, cols).toMutableList()
            val draggedIdx = all.indexOfFirst { it.id == draggedId }
            val targetIdx = all.indexOfFirst { it.id == targetId }
            if (draggedIdx < 0 || targetIdx < 0) return@launch

            val dragged = all[draggedIdx]
            val target = all[targetIdx]

            if (mergeIntoFolder && dragged is DesktopItem.AppShortcut) {
                val draggedKey = "${dragged.packageName}/${dragged.activityName}"
                when (target) {
                    is DesktopItem.AppShortcut -> {
                        val targetKey = "${target.packageName}/${target.activityName}"
                        val folder = DesktopItem.AppFolder(
                            id = UUID.randomUUID().toString(),
                            pageIndex = target.pageIndex,
                            name = "New Folder",
                            appComponentKeys = listOf(targetKey, draggedKey).distinct(),
                            slotIndex = slotOf(target),
                        )
                        all[targetIdx] = folder
                        all.removeAt(draggedIdx)
                        prefsRepo.saveDesktopItems(all)
                        return@launch
                    }
                    is DesktopItem.AppFolder -> {
                        if (draggedKey !in target.appComponentKeys) {
                            all[targetIdx] = target.copy(appComponentKeys = target.appComponentKeys + draggedKey)
                        }
                        all.removeAt(draggedIdx)
                        prefsRepo.saveDesktopItems(all)
                        return@launch
                    }
                    else -> Unit
                }
            }

            val draggedSlot = slotOf(dragged)
            val targetSlot = slotOf(target)
            all[draggedIdx] = withPageAndSlot(dragged, target.pageIndex, targetSlot)
            all[targetIdx] = withPageAndSlot(target, dragged.pageIndex, draggedSlot)
            prefsRepo.saveDesktopItems(all)
        }
    }

    fun removeDesktopItem(itemId: String) {
        viewModelScope.launch {
            val target = _uiState.value.desktopItems.firstOrNull { it.id == itemId }
            if (target is DesktopItem.SystemWidget) {
                widgetHost.deleteWidgetId(target.appWidgetId)
            }
            val updated = _uiState.value.desktopItems.filterNot { it.id == itemId }
            prefsRepo.saveDesktopItems(updated)
            showAppContextMenu(null)
        }
    }

    fun addWidgetToDesktop(widgetType: BuiltInWidgetType, pageIndex: Int) {
        viewModelScope.launch {
            val current = _uiState.value.desktopItems.toMutableList()
            current.add(
                DesktopItem.BuiltInWidget(
                    id = UUID.randomUUID().toString(),
                    pageIndex = pageIndex,
                    widgetType = widgetType,
                ),
            )
            prefsRepo.saveDesktopItems(current)
            setShowWidgetPicker(false)
        }
    }

    fun requestAddSystemWidget(provider: SystemWidgetProviderInfo, pageIndex: Int) {
        val widgetId = widgetHost.allocateWidgetId()
        val bound = widgetHost.tryBindWidget(widgetId, provider.providerComponent)
        if (bound) {
            saveBoundSystemWidget(widgetId, provider, pageIndex)
        } else {
            _uiState.update {
                it.copy(
                    pendingBindWidgetProvider = provider,
                    pendingBindWidgetId = widgetId,
                    showWidgetPicker = false,
                )
            }
        }
    }

    fun completePendingSystemWidgetBind(granted: Boolean) {
        val widgetId = _uiState.value.pendingBindWidgetId
        val provider = _uiState.value.pendingBindWidgetProvider
        val page = _uiState.value.activeDesktopPage
        _uiState.update { it.copy(pendingBindWidgetProvider = null, pendingBindWidgetId = null) }
        if (widgetId != null && provider != null && granted) {
            saveBoundSystemWidget(widgetId, provider, page)
        } else if (widgetId != null) {
            widgetHost.deleteWidgetId(widgetId)
        }
    }

    private fun saveBoundSystemWidget(widgetId: Int, provider: SystemWidgetProviderInfo, pageIndex: Int) {
        viewModelScope.launch {
            val current = _uiState.value.desktopItems.toMutableList()
            current.add(
                DesktopItem.SystemWidget(
                    id = UUID.randomUUID().toString(),
                    pageIndex = pageIndex,
                    appWidgetId = widgetId,
                    label = provider.label,
                    minHeightDp = provider.minHeightDp,
                ),
            )
            prefsRepo.saveDesktopItems(current)
            setShowWidgetPicker(false)
            showBanner("Added ${provider.label} widget")
        }
    }

    fun createFolderFromApp(app: InstalledAppInfo, pageIndex: Int, folderName: String = "Folder") {
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val current = normalizeDesktopSlots(_uiState.value.desktopItems, cols).toMutableList()
            val slot = findNextFreeSlot(current, pageIndex, cols)
            val folder = DesktopItem.AppFolder(
                id = UUID.randomUUID().toString(),
                pageIndex = pageIndex,
                name = folderName,
                appComponentKeys = listOf(app.componentKey),
                slotIndex = slot,
            )
            current.add(folder)
            prefsRepo.saveDesktopItems(current)
            showAppContextMenu(null)
            openFolder(folder.id)
        }
    }

    fun addAppToFolder(folderId: String, app: InstalledAppInfo) {
        viewModelScope.launch {
            val updated = _uiState.value.desktopItems.map { item ->
                if (item is DesktopItem.AppFolder && item.id == folderId) {
                    if (app.componentKey in item.appComponentKeys) item
                    else item.copy(appComponentKeys = item.appComponentKeys + app.componentKey)
                } else {
                    item
                }
            }
            prefsRepo.saveDesktopItems(updated)
        }
    }

    fun removeAppFromFolder(folderId: String, componentKey: String) {
        viewModelScope.launch {
            val updated = _uiState.value.desktopItems.mapNotNull { item ->
                if (item is DesktopItem.AppFolder && item.id == folderId) {
                    val remaining = item.appComponentKeys - componentKey
                    if (remaining.isEmpty()) null else item.copy(appComponentKeys = remaining)
                } else {
                    item
                }
            }
            prefsRepo.saveDesktopItems(updated)
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        viewModelScope.launch {
            val clean = newName.trim().ifEmpty { "Folder" }
            val updated = _uiState.value.desktopItems.map { item ->
                if (item is DesktopItem.AppFolder && item.id == folderId) {
                    item.copy(name = clean)
                } else {
                    item
                }
            }
            prefsRepo.saveDesktopItems(updated)
        }
    }

    fun addDesktopPage() {
        viewModelScope.launch {
            val currentCount = _uiState.value.settings.desktopPageCount
            if (currentCount < 6) {
                prefsRepo.updateSettings { it.copy(desktopPageCount = currentCount + 1) }
                showBanner("Added Home Page ${currentCount + 1}")
            }
        }
    }

    fun removeDesktopPage(pageIndex: Int) {
        viewModelScope.launch {
            val currentCount = _uiState.value.settings.desktopPageCount
            if (currentCount <= 1) {
                showBanner("At least 1 Home Page is required")
                return@launch
            }
            val remaining = _uiState.value.desktopItems.mapNotNull { item ->
                when {
                    item.pageIndex == pageIndex -> null
                    item.pageIndex > pageIndex -> shiftItemPage(item, item.pageIndex - 1)
                    else -> item
                }
            }
            prefsRepo.saveDesktopItems(remaining)
            prefsRepo.updateSettings { s ->
                val nextCount = (s.desktopPageCount - 1).coerceAtLeast(1)
                s.copy(
                    desktopPageCount = nextCount,
                    defaultHomePageIndex = s.defaultHomePageIndex.coerceIn(0, nextCount - 1),
                )
            }
            showBanner("Removed Home Page ${pageIndex + 1}")
        }
    }

    fun setDefaultHomePage(pageIndex: Int) {
        viewModelScope.launch {
            val maxIdx = (_uiState.value.settings.desktopPageCount - 1).coerceAtLeast(0)
            val safe = pageIndex.coerceIn(0, maxIdx)
            prefsRepo.updateSettings { it.copy(defaultHomePageIndex = safe) }
            showBanner("Page ${safe + 1} set as Default Home")
        }
    }

    fun toggleDockApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            val s = _uiState.value.settings
            val maxSlots = s.dockSlotCount * s.dockPagesCount
            val currentKeys = _uiState.value.dockApps.map { it.componentKey }.toMutableList()
            if (app.componentKey in currentKeys) {
                currentKeys.remove(app.componentKey)
            } else {
                if (currentKeys.size >= maxSlots) {
                    currentKeys.removeAt(currentKeys.lastIndex)
                }
                currentKeys.add(app.componentKey)
            }
            prefsRepo.saveDockComponents(currentKeys)
        }
    }

    // Hidden Apps, App Lock, PIN & Pattern Vault
    fun toggleAppHidden(packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val next = if (packageName in s.hiddenPackages) {
                    s.hiddenPackages - packageName
                } else {
                    s.hiddenPackages + packageName
                }
                s.copy(hiddenPackages = next)
            }
            showAppContextMenu(null)
        }
    }

    fun toggleAppLocked(packageName: String) {
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val next = if (packageName in s.lockedPackages) {
                    s.lockedPackages - packageName
                } else {
                    s.lockedPackages + packageName
                }
                s.copy(lockedPackages = next)
            }
            showAppContextMenu(null)
        }
    }

    fun setVaultPin(pin: String) {
        viewModelScope.launch {
            val hash = sha256(pin)
            prefsRepo.updateSettings {
                it.copy(vaultPinHash = hash, vaultLockMode = VaultLockMode.PIN_4_DIGIT)
            }
            _uiState.update { it.copy(vaultUnlocked = true, statusBannerMessage = "Vault PIN saved") }
        }
    }

    fun setVaultPattern(patternDigits: String) {
        viewModelScope.launch {
            val hash = sha256(patternDigits)
            prefsRepo.updateSettings {
                it.copy(vaultPatternHash = hash, vaultLockMode = VaultLockMode.PATTERN_3X3)
            }
            _uiState.update { it.copy(vaultUnlocked = true, statusBannerMessage = "Vault Pattern saved") }
        }
    }

    fun verifyVaultPin(pin: String): Boolean {
        val stored = _uiState.value.settings.vaultPinHash ?: return true
        val matches = stored == sha256(pin)
        if (matches) {
            _uiState.update { it.copy(vaultUnlocked = true) }
        }
        return matches
    }

    fun verifyVaultPattern(patternDigits: String): Boolean {
        val stored = _uiState.value.settings.vaultPatternHash ?: return true
        val matches = stored == sha256(patternDigits)
        if (matches) {
            _uiState.update { it.copy(vaultUnlocked = true) }
        }
        return matches
    }

    fun unlockVaultBiometric() {
        _uiState.update { it.copy(vaultUnlocked = true) }
    }

    fun updateWeatherCity(city: String) {
        viewModelScope.launch {
            val clean = city.trim().ifEmpty { "Lahore" }
            prefsRepo.updateSettings { it.copy(weatherCity = clean) }
            val weather = weatherRepo.fetchWeatherForCity(clean)
            _uiState.update { it.copy(weather = weather) }
        }
    }

    // Backup & Restore JSON
    suspend fun exportBackupJson(): String = prefsRepo.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val ok = prefsRepo.importBackupJson(json)
            _uiState.update {
                it.copy(
                    statusBannerMessage = if (ok) "Backup restored successfully" else "Invalid backup file",
                )
            }
        }
    }

    fun resetDesktopToDefaults() {
        viewModelScope.launch {
            val apps = _allInstalledApps.value
            prefsRepo.saveDesktopItems(buildDefaultDesktop(apps))
            val s = _uiState.value.settings
            val defaultDock = pickSmartDockDefaults(apps, s.dockSlotCount * s.dockPagesCount)
            prefsRepo.saveDockComponents(defaultDock.map { it.componentKey })
            _uiState.update { it.copy(statusBannerMessage = "Desktop layout reset") }
        }
    }

    fun resetAllLauncherSettings() {
        viewModelScope.launch {
            prefsRepo.resetAll()
            val apps = _allInstalledApps.value
            if (apps.isNotEmpty()) {
                prefsRepo.saveDesktopItems(buildDefaultDesktop(apps))
                val defaultDock = pickSmartDockDefaults(apps, 5)
                prefsRepo.saveDockComponents(defaultDock.map { it.componentKey })
            }
            _uiState.update { it.copy(statusBannerMessage = "All Alium Nova settings restored") }
        }
    }

    private fun buildDefaultDesktop(apps: List<InstalledAppInfo>): List<DesktopItem> {
        val items = mutableListOf<DesktopItem>()
        val topShortcuts = apps.take(8)
        topShortcuts.forEachIndexed { idx, app ->
            items.add(
                DesktopItem.AppShortcut(
                    id = "def_${app.componentKey}",
                    pageIndex = 0,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    slotIndex = idx,
                ),
            )
        }
        var p0Slot = topShortcuts.size
        val socialKeys = apps.filter { it.category == SmartCategory.SOCIAL }.take(4).map { it.componentKey }
        if (socialKeys.isNotEmpty()) {
            items.add(
                DesktopItem.AppFolder(
                    id = "def_folder_social",
                    pageIndex = 0,
                    name = "Social",
                    appComponentKeys = socialKeys,
                    slotIndex = p0Slot++,
                ),
            )
        }
        val toolKeys = apps.filter { it.category == SmartCategory.TOOLS }.take(4).map { it.componentKey }
        if (toolKeys.isNotEmpty()) {
            items.add(
                DesktopItem.AppFolder(
                    id = "def_folder_tools",
                    pageIndex = 0,
                    name = "Smart Tools",
                    appComponentKeys = toolKeys,
                    slotIndex = p0Slot,
                ),
            )
        }
        items.add(
            DesktopItem.BuiltInWidget(
                id = "def_widget_stats",
                pageIndex = 1,
                widgetType = BuiltInWidgetType.DEVICE_STATS,
            ),
        )
        items.add(
            DesktopItem.BuiltInWidget(
                id = "def_widget_toggles",
                pageIndex = 1,
                widgetType = BuiltInWidgetType.QUICK_TOGGLES,
            ),
        )
        apps.drop(8).take(8).forEachIndexed { idx, app ->
            items.add(
                DesktopItem.AppShortcut(
                    id = "def_p1_${app.componentKey}",
                    pageIndex = 1,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    slotIndex = idx,
                ),
            )
        }
        return items
    }

    private fun resolveDockApps(
        visibleApps: List<InstalledAppInfo>,
        savedDockKeys: List<String>?,
        maxSlots: Int,
    ): List<InstalledAppInfo> {
        if (savedDockKeys != null) {
            val map = visibleApps.associateBy { it.componentKey }
            return savedDockKeys.mapNotNull { map[it] }.take(maxSlots)
        }
        return pickSmartDockDefaults(visibleApps, maxSlots)
    }

    private fun pickSmartDockDefaults(
        apps: List<InstalledAppInfo>,
        maxSlots: Int,
    ): List<InstalledAppInfo> {
        val keywords = listOf("dialer", "phone", "messaging", "sms", "chrome", "browser", "camera", "settings")
        val picked = mutableListOf<InstalledAppInfo>()
        for (kw in keywords) {
            val match = apps.firstOrNull { app ->
                app !in picked && (
                    app.packageName.lowercase().contains(kw) ||
                        app.label.lowercase().contains(kw)
                    )
            }
            if (match != null) picked.add(match)
            if (picked.size >= maxSlots) break
        }
        for (app in apps) {
            if (picked.size >= maxSlots) break
            if (app !in picked) picked.add(app)
        }
        return picked
    }

    private fun normalizeDesktopSlots(items: List<DesktopItem>, columns: Int): List<DesktopItem> {
        val byPageUsed = mutableMapOf<Int, MutableSet<Int>>()
        return items.map { item ->
            when (item) {
                is DesktopItem.AppShortcut -> {
                    val used = byPageUsed.getOrPut(item.pageIndex) { mutableSetOf() }
                    var slot = item.slotIndex
                    if (slot < 0 || slot in used) {
                        slot = 0
                        while (slot in used) slot++
                    }
                    used.add(slot)
                    if (slot == item.slotIndex) item else item.copy(slotIndex = slot)
                }
                is DesktopItem.AppFolder -> {
                    val used = byPageUsed.getOrPut(item.pageIndex) { mutableSetOf() }
                    var slot = item.slotIndex
                    if (slot < 0 || slot in used) {
                        slot = 0
                        while (slot in used) slot++
                    }
                    used.add(slot)
                    if (slot == item.slotIndex) item else item.copy(slotIndex = slot)
                }
                else -> item
            }
        }
    }

    private fun findNextFreeSlot(items: List<DesktopItem>, pageIndex: Int, columns: Int): Int {
        val used = items
            .filter { it.pageIndex == pageIndex }
            .mapNotNull {
                when (it) {
                    is DesktopItem.AppShortcut -> it.slotIndex
                    is DesktopItem.AppFolder -> it.slotIndex
                    else -> null
                }
            }
            .toSet()
        var candidate = 0
        while (candidate in used) candidate++
        return candidate
    }

    private fun slotOf(item: DesktopItem): Int = when (item) {
        is DesktopItem.AppShortcut -> item.slotIndex.coerceAtLeast(0)
        is DesktopItem.AppFolder -> item.slotIndex.coerceAtLeast(0)
        else -> 0
    }

    private fun withPageAndSlot(item: DesktopItem, pageIndex: Int, slotIndex: Int): DesktopItem =
        when (item) {
            is DesktopItem.AppShortcut -> item.copy(pageIndex = pageIndex, slotIndex = slotIndex)
            is DesktopItem.AppFolder -> item.copy(pageIndex = pageIndex, slotIndex = slotIndex)
            is DesktopItem.BuiltInWidget -> item.copy(pageIndex = pageIndex)
            is DesktopItem.SystemWidget -> item.copy(pageIndex = pageIndex)
        }

    private fun shiftItemPage(item: DesktopItem, newPage: Int): DesktopItem =
        when (item) {
            is DesktopItem.AppShortcut -> item.copy(pageIndex = newPage)
            is DesktopItem.AppFolder -> item.copy(pageIndex = newPage)
            is DesktopItem.BuiltInWidget -> item.copy(pageIndex = newPage)
            is DesktopItem.SystemWidget -> item.copy(pageIndex = newPage)
        }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
