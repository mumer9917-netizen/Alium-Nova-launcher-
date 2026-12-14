package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.ContactsAndStorageHelper
import com.example.data.LauncherPreferencesRepository
import com.example.data.NewsRepository
import com.example.data.WeatherRepository
import com.example.model.AppStorageInfo
import com.example.model.BuiltInWidgetType
import com.example.model.ContactEntry
import com.example.model.DesktopItem
import com.example.model.DeviceTelemetry
import com.example.model.DiyThemeConfig
import com.example.model.GestureAction
import com.example.model.IconPackInfo
import com.example.model.InstalledAppInfo
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.NewsHeadline
import com.example.model.SmartCategory
import com.example.model.SystemWidgetProviderInfo
import com.example.model.VaultLockMode
import com.example.model.WeatherInfo
import com.example.service.AliumAccessibilityService
import com.example.service.AliumNotificationListenerService
import com.example.widget.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val notificationAccessGranted: Boolean = false,
    val accessibilityLockGranted: Boolean = false,
    val contactsPermissionGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val weather: WeatherInfo = WeatherInfo("Lahore", 26, 30, 19, "Clear Sky", 0, false),
    val newsHeadlines: List<NewsHeadline> = emptyList(),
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
    val renameShortcutItemId: String? = null,
    val pendingLockedApp: InstalledAppInfo? = null,
    val showAccessibilityPrompt: Boolean = false,
    val showWidgetPicker: Boolean = false,
    val showEffectsPicker: Boolean = false,
    val appPickerTarget: AppPickerTarget? = null,
    val pendingBindWidgetProvider: SystemWidgetProviderInfo? = null,
    val pendingBindWidgetId: Int? = null,
    val vaultUnlocked: Boolean = false,
    val statusBannerMessage: String? = null,
)

sealed interface AppPickerTarget {
    data class AddToDesktopPage(val pageIndex: Int) : AppPickerTarget
    data object EditDock : AppPickerTarget
    data class AddToFolder(val folderId: String) : AppPickerTarget
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepo = AppRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val weatherRepo = WeatherRepository()
    private val newsRepo = NewsRepository()
    val widgetHost = LauncherWidgetHost(application)

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _allInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshAppsAndIconPacks()
        }
    }

    init {
        registerPackageListener()
        observeData()
        observeUnreadCounts()
        refreshAppsAndIconPacks()
        refreshWeatherAndNews()
    }

    private fun registerPackageListener() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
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

    private fun observeUnreadCounts() {
        viewModelScope.launch {
            AliumNotificationListenerService.unreadCounts.collect { counts ->
                _uiState.update { it.copy(unreadBadgeCounts = counts) }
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
                prefsRepo.launchCountsFlow,
            ) { settings, apps, savedDesktop, savedDock, launchCounts ->
                appRepo.setIconPack(settings.selectedIconPackPackage)

                val visible = apps.filter { it.packageName !in settings.hiddenPackages }
                val smartMap = SmartCategory.entries
                    .associateWith { cat -> visible.filter { it.category == cat } }
                    .filterValues { it.isNotEmpty() }

                val frequent = visible
                    .sortedByDescending { launchCounts[it.componentKey] ?: 0 }
                    .take(5)

                val dock = resolveDockApps(visible, savedDock, settings.dockSlotCount)
                val desktop = savedDesktop ?: buildDefaultDesktop(visible)

                Triple(settings, Triple(visible, smartMap, frequent), Triple(dock, desktop, apps))
            }.collect { (settings, appTriple, layoutTriple) ->
                val (visible, smartMap, frequent) = appTriple
                val (dock, desktop, allApps) = layoutTriple
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        settings = settings,
                        allApps = allApps,
                        visibleApps = visible,
                        frequentApps = frequent,
                        smartFolders = smartMap,
                        desktopItems = desktop,
                        dockApps = dock,
                        isDefaultLauncher = appRepo.isDefaultLauncher(),
                    )
                }
            }
        }
    }

    fun refreshAppsAndIconPacks() {
        viewModelScope.launch {
            val apps = appRepo.loadInstalledApps()
            val packs = appRepo.loadInstalledIconPacks()
            val providers = withContext(Dispatchers.IO) { widgetHost.getInstalledWidgetProviders() }
            _allInstalledApps.value = apps
            refreshSystemCapabilities()
            _uiState.update {
                it.copy(
                    iconPacks = packs,
                    systemWidgetProviders = providers,
                    telemetry = appRepo.readDeviceTelemetry(),
                )
            }
            if (prefsRepo.desktopItemsFlow.first() == null && apps.isNotEmpty()) {
                prefsRepo.saveDesktopItems(buildDefaultDesktop(apps))
            }
            if (prefsRepo.dockComponentsFlow.first() == null && apps.isNotEmpty()) {
                val defaultDock = pickSmartDockDefaults(apps, _uiState.value.settings.dockSlotCount)
                prefsRepo.saveDockComponents(defaultDock.map { it.componentKey })
            }
        }
    }

    fun refreshWeatherAndNews() {
        viewModelScope.launch {
            val city = _uiState.value.settings.weatherCity
            val weather = weatherRepo.fetchWeatherForCity(city)
            val headlines = newsRepo.fetchTopHeadlines()
            val telemetry = appRepo.readDeviceTelemetry()
            _uiState.update {
                it.copy(
                    weather = weather,
                    newsHeadlines = headlines,
                    telemetry = telemetry,
                )
            }
        }
    }

    fun refreshSystemCapabilities() {
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(
                isDefaultLauncher = appRepo.isDefaultLauncher(),
                notificationAccessGranted = AliumNotificationListenerService.isPermissionGranted(ctx),
                accessibilityLockGranted = AliumAccessibilityService.isServiceEnabled(),
                contactsPermissionGranted = ContactsAndStorageHelper.hasContactsPermission(ctx),
                usageStatsGranted = ContactsAndStorageHelper.hasUsageStatsPermission(ctx),
                telemetry = appRepo.readDeviceTelemetry(),
            )
        }
    }

    fun refreshStorageInspector() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStorage = true) }
            val list = ContactsAndStorageHelper.inspectInstalledAppsStorage(
                getApplication(),
                _allInstalledApps.value,
            )
            _uiState.update {
                it.copy(
                    appStorageList = list,
                    isLoadingStorage = false,
                    usageStatsGranted = ContactsAndStorageHelper.hasUsageStatsPermission(getApplication()),
                    telemetry = appRepo.readDeviceTelemetry(),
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

    suspend fun loadIconBitmap(packageName: String, activityName: String): ImageBitmap? {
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
                pendingLockedApp = null,
                showWidgetPicker = false,
                showEffectsPicker = false,
                appPickerTarget = null,
                vaultUnlocked = false,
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
            it.copy(contextMenuApp = app, contextMenuDesktopItemId = desktopItemId)
        }
    }

    fun setRenameShortcutItemId(itemId: String?) {
        _uiState.update { it.copy(renameShortcutItemId = itemId, contextMenuApp = null) }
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

    fun launchApp(app: InstalledAppInfo, bypassLock: Boolean = false) {
        val settings = _uiState.value.settings
        val hasVaultSecret = settings.vaultPinHash != null || settings.vaultPatternHash != null
        if (!bypassLock && app.packageName in settings.lockedPackages && hasVaultSecret) {
            _uiState.update { it.copy(pendingLockedApp = app) }
            return
        }
        viewModelScope.launch {
            prefsRepo.incrementLaunchCount(app.componentKey)
        }
        val launched = appRepo.launchApp(app.packageName, app.activityName)
        if (!launched) {
            _uiState.update { it.copy(statusBannerMessage = "Unable to launch ${app.label}") }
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

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        } catch (_: Exception) {
        }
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

    // Theme, DIY & Icon Customization
    fun applyThemePreset(preset: LauncherThemePreset) {
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    themePreset = preset,
                    wallpaperId = preset.wallpaperId,
                    customWallpaperUri = null,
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
                    liveWallpaperEffect = com.example.model.LiveWallpaperEffect.NONE,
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
                    liveWallpaperEffect = com.example.model.LiveWallpaperEffect.NONE,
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

    // Desktop, Drag-and-Drop Reorder, Folders, System Widgets
    fun addAppShortcutToDesktop(app: InstalledAppInfo, pageIndex: Int) {
        viewModelScope.launch {
            val current = _uiState.value.desktopItems.toMutableList()
            val exists = current.any {
                it is DesktopItem.AppShortcut &&
                    it.pageIndex == pageIndex &&
                    it.packageName == app.packageName &&
                    it.activityName == app.activityName
            }
            if (!exists) {
                current.add(
                    DesktopItem.AppShortcut(
                        id = UUID.randomUUID().toString(),
                        pageIndex = pageIndex,
                        packageName = app.packageName,
                        activityName = app.activityName,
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
            val all = _uiState.value.desktopItems.toMutableList()
            val currentIndex = all.indexOfFirst { it.id == itemId }
            if (currentIndex < 0) return@launch
            val item = all[currentIndex]
            val pageGridItems = all.filter { it.pageIndex == item.pageIndex && it !is DesktopItem.BuiltInWidget && it !is DesktopItem.SystemWidget }
            val idxInPage = pageGridItems.indexOfFirst { it.id == itemId }
            val targetIdxInPage = idxInPage + delta
            if (targetIdxInPage !in pageGridItems.indices) return@launch
            val swapTargetId = pageGridItems[targetIdxInPage].id
            val swapGlobalIdx = all.indexOfFirst { it.id == swapTargetId }
            if (swapGlobalIdx >= 0) {
                val tmp = all[currentIndex]
                all[currentIndex] = all[swapGlobalIdx]
                all[swapGlobalIdx] = tmp
                prefsRepo.saveDesktopItems(all)
            }
        }
    }

    fun reorderOrMergeDesktopItems(draggedId: String, targetId: String, mergeIntoFolder: Boolean) {
        if (draggedId == targetId) return
        viewModelScope.launch {
            val all = _uiState.value.desktopItems.toMutableList()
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

            // Reorder swap
            all[draggedIdx] = target
            all[targetIdx] = dragged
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
            val current = _uiState.value.desktopItems.toMutableList()
            val folder = DesktopItem.AppFolder(
                id = UUID.randomUUID().toString(),
                pageIndex = pageIndex,
                name = folderName,
                appComponentKeys = listOf(app.componentKey),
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
            }
        }
    }

    fun toggleDockApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            val maxSlots = _uiState.value.settings.dockSlotCount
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
            val defaultDock = pickSmartDockDefaults(apps, _uiState.value.settings.dockSlotCount)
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
        topShortcuts.forEach { app ->
            items.add(
                DesktopItem.AppShortcut(
                    id = "def_${app.componentKey}",
                    pageIndex = 0,
                    packageName = app.packageName,
                    activityName = app.activityName,
                ),
            )
        }
        val socialKeys = apps.filter { it.category == SmartCategory.SOCIAL }.take(4).map { it.componentKey }
        if (socialKeys.isNotEmpty()) {
            items.add(
                DesktopItem.AppFolder(
                    id = "def_folder_social",
                    pageIndex = 0,
                    name = "Social",
                    appComponentKeys = socialKeys,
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
        apps.drop(8).take(8).forEach { app ->
            items.add(
                DesktopItem.AppShortcut(
                    id = "def_p1_${app.componentKey}",
                    pageIndex = 1,
                    packageName = app.packageName,
                    activityName = app.activityName,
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

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
