package com.example.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.ContactsAndStorageHelper
import com.example.data.IconPackEngine
import com.example.data.LauncherPreferencesRepository
import com.example.data.VaultAttemptLimiter
import com.example.data.VaultCrypto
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
import com.example.model.NotificationDigestItem
import com.example.model.SmartCategory
import com.example.model.SystemWidgetProviderInfo
import com.example.model.VaultLockMode
import com.example.model.WeatherInfo
import com.example.model.mergeWeatherWithCache
import com.example.service.AliumAccessibilityService
import com.example.service.AliumNotificationListenerService
import com.example.service.AppLockGuard
import com.example.widget.LauncherWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val weather: WeatherInfo = WeatherInfo("Lahore", null, null, null, "Updating…", -1, false),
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
    val iconPackPickerTargetKey: String? = null,
    val dockSwipeTargetKey: String? = null,
    val pendingLockedApp: InstalledAppInfo? = null,
    val showAccessibilityPrompt: Boolean = false,
    val showWidgetPicker: Boolean = false,
    val showEffectsPicker: Boolean = false,
    val appPickerTarget: AppPickerTarget? = null,
    val pendingBindWidgetProvider: SystemWidgetProviderInfo? = null,
    val pendingBindWidgetId: Int? = null,
    val pendingBindWidgetPageIndex: Int? = null,
    val pendingConfigureWidgetProvider: SystemWidgetProviderInfo? = null,
    val pendingConfigureWidgetId: Int? = null,
    val pendingConfigureWidgetPageIndex: Int? = null,
    val iconConfigVersion: Int = 0,
    val vaultUnlocked: Boolean = false,
    val vaultLockoutRemainingSeconds: Int = 0,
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

    private val _dragPointerInRoot = MutableStateFlow(Offset.Zero)
    val dragPointerInRoot: StateFlow<Offset> = _dragPointerInRoot.asStateFlow()

    private val _allInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private var contactsSearchJob: Job? = null
    private var refreshAppsJob: Job? = null
    private var packageRefreshJob: Job? = null
    private var vaultLockoutJob: Job? = null
    private var pendingLockedShortcutId: String? = null
    private val vaultAttemptLimiter = VaultAttemptLimiter()
    private val pendingChangedPackages = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    @Volatile private var persistedDesktopItems: List<DesktopItem> = emptyList()
    @Volatile private var persistedDockKeys: List<String>? = null
    @Volatile private var lastCapabilitiesRefreshMs = 0L
    @Volatile private var lastTelemetryRefreshMs = 0L

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val changedPkg = intent.data?.schemeSpecificPart
            if (changedPkg.isNullOrBlank() || changedPkg == getApplication<Application>().packageName) return
            val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
            if (action == Intent.ACTION_PACKAGE_REMOVED && isReplacing) {
                return
            }
            pendingChangedPackages.add(changedPkg)
            packageRefreshJob?.cancel()
            packageRefreshJob = viewModelScope.launch {
                delay(350L)
                val drained = pendingChangedPackages.toList()
                pendingChangedPackages.removeAll(drained.toSet())
                for (pkg in drained) {
                    appRepo.invalidatePackageIcons(pkg)
                }
                _uiState.update { it.copy(iconConfigVersion = appRepo.iconConfigVersion) }
                refreshAppsAndIconPacks()
            }
        }
    }

    private val memoryCallbacks = object : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            appRepo.trimMemory(level)
        }

        override fun onConfigurationChanged(newConfig: Configuration) = Unit

        @Deprecated("Deprecated in Java")
        override fun onLowMemory() {
            appRepo.clearIconCacheOnLowMemory()
        }
    }

    init {
        getApplication<Application>().registerComponentCallbacks(memoryCallbacks)
        registerPackageListener()
        observeData()
        observeFrequentApps()
        observeUnreadCounts()
        preloadCachedWeather()
        refreshAppsAndIconPacks()
        refreshWeather()
    }

    private fun preloadCachedWeather() {
        viewModelScope.launch {
            val cached = prefsRepo.loadCachedWeather() ?: return@launch
            _uiState.update { state ->
                if (state.weather.isLive) state
                else state.copy(
                    weather = cached.copy(
                        isLive = false,
                        conditionLabel = cached.conditionLabel.removeSuffix(" (Offline)") + " (Offline)",
                    ),
                )
            }
        }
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
        vaultLockoutJob?.cancel()
        _uiState.value.pendingBindWidgetId?.let { widgetHost.deleteWidgetId(it) }
        _uiState.value.pendingConfigureWidgetId?.let { widgetHost.deleteWidgetId(it) }
        widgetHost.stopListening()
        try {
            getApplication<Application>().unregisterReceiver(packageReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unregister package receiver", e)
        }
        try {
            getApplication<Application>().unregisterComponentCallbacks(memoryCallbacks)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to unregister component callbacks", e)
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
                AliumNotificationListenerService.isConnected,
            ) { counts, digest, connected ->
                if (!connected || !AliumNotificationListenerService.isPermissionGranted(getApplication())) {
                    emptyMap<String, Int>() to emptyList()
                } else {
                    counts to digest
                }
            }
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
                val fullDesktop = normalizeDesktopSlots(
                    savedDesktop ?: buildDefaultDesktop(apps),
                    settings.desktopColumns,
                )
                persistedDesktopItems = fullDesktop
                persistedDockKeys = savedDock
                val visibleDesktop = filterVisibleDesktopItems(fullDesktop, settings.hiddenPackages)

                ObservedLauncherData(
                    settings = settings,
                    allApps = apps,
                    visibleApps = visible,
                    smartFolders = smartMap,
                    dockApps = dock,
                    desktopItems = visibleDesktop,
                    iconConfigVersion = appRepo.iconConfigVersion,
                )
            }
                .flowOn(Dispatchers.Default)
                .collect { data ->
                    val hasSecret = data.settings.vaultPinHash != null || data.settings.vaultPatternHash != null
                    AppLockGuard.updateConfig(data.settings.lockedPackages, hasSecret)
                    _uiState.update { state ->
                        if (!state.isLoading &&
                            state.settings == data.settings &&
                            state.allApps == data.allApps &&
                            state.visibleApps == data.visibleApps &&
                            state.smartFolders == data.smartFolders &&
                            state.desktopItems == data.desktopItems &&
                            state.dockApps == data.dockApps &&
                            state.iconConfigVersion == data.iconConfigVersion
                        ) {
                            state
                        } else {
                            state.copy(
                                isLoading = false,
                                settings = data.settings,
                                allApps = data.allApps,
                                visibleApps = data.visibleApps,
                                smartFolders = data.smartFolders,
                                desktopItems = data.desktopItems,
                                dockApps = data.dockApps,
                                iconConfigVersion = data.iconConfigVersion,
                            )
                        }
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
            }
                .flowOn(Dispatchers.Default)
                .collect { frequent ->
                    _uiState.update { state ->
                        if (state.frequentApps == frequent) state else state.copy(frequentApps = frequent)
                    }
                }
        }
    }

    fun refreshAppsAndIconPacks() {
        refreshAppsJob?.cancel()
        refreshAppsJob = viewModelScope.launch {
            val apps = appRepo.loadInstalledApps()
            AppLockGuard.updateKnownPackages(apps.mapTo(mutableSetOf()) { it.packageName })
            _allInstalledApps.value = apps
            refreshSystemCapabilities()
            val (packs, providers, telemetry) = coroutineScope {
                val packsDeferred = async(Dispatchers.IO) { appRepo.loadInstalledIconPacks() }
                val providersDeferred = async(Dispatchers.IO) { widgetHost.getInstalledWidgetProviders() }
                val telemetryDeferred = async(Dispatchers.IO) { appRepo.readDeviceTelemetry() }
                Triple(
                    packsDeferred.await(),
                    providersDeferred.await(),
                    telemetryDeferred.await(),
                )
            }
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
                val mono = _uiState.value.settings.iconFrame == IconFrameStyle.MONOCHROME_TINT
                appRepo.preloadIcons(prioritized, monochrome = mono)
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val city = _uiState.value.settings.weatherCity
            val fetched = weatherRepo.fetchWeatherForCity(city)
            val cached = _uiState.value.weather.takeIf { it.tempCelsius != null }
                ?: prefsRepo.loadCachedWeather()
            val resolved = mergeWeatherWithCache(fetched, cached, city)
            if (resolved.isLive && resolved.tempCelsius != null) {
                prefsRepo.saveCachedWeather(resolved)
            }
            val telemetry = withContext(Dispatchers.IO) { appRepo.readDeviceTelemetry() }
            _uiState.update {
                it.copy(
                    weather = resolved,
                    telemetry = telemetry,
                )
            }
        }
    }

    fun refreshSystemCapabilities(force: Boolean = false, forceCapabilities: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (force || forceCapabilities || now - lastCapabilitiesRefreshMs >= 2_000L) {
            lastCapabilitiesRefreshMs = now
            viewModelScope.launch(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                val notifGranted = AliumNotificationListenerService.isPermissionGranted(ctx)
                if (!notifGranted) {
                    AliumNotificationListenerService.clearSnapshot()
                }
                val a11yGranted = AliumAccessibilityService.isServiceEnabled(ctx)
                val isDefault = appRepo.isDefaultLauncher()
                val contactsGranted = ContactsAndStorageHelper.hasContactsPermission(ctx)
                val usageGranted = ContactsAndStorageHelper.hasUsageStatsPermission(ctx)
                val unreadCounts = if (notifGranted && AliumNotificationListenerService.isConnected.value) {
                    AliumNotificationListenerService.unreadCounts.value
                } else {
                    emptyMap()
                }
                val digest = if (notifGranted && AliumNotificationListenerService.isConnected.value) {
                    AliumNotificationListenerService.digestItems.value
                } else {
                    emptyList()
                }
                _uiState.update { state ->
                    if (state.isDefaultLauncher == isDefault &&
                        state.notificationAccessGranted == notifGranted &&
                        state.accessibilityLockGranted == a11yGranted &&
                        state.contactsPermissionGranted == contactsGranted &&
                        state.usageStatsGranted == usageGranted &&
                        state.unreadBadgeCounts == unreadCounts &&
                        state.notificationDigest == digest
                    ) {
                        state
                    } else {
                        state.copy(
                            isDefaultLauncher = isDefault,
                            notificationAccessGranted = notifGranted,
                            accessibilityLockGranted = a11yGranted,
                            contactsPermissionGranted = contactsGranted,
                            usageStatsGranted = usageGranted,
                            unreadBadgeCounts = unreadCounts,
                            notificationDigest = digest,
                        )
                    }
                }
            }
        }
        if (force || now - lastTelemetryRefreshMs >= 10_000L) {
            lastTelemetryRefreshMs = now
            viewModelScope.launch(Dispatchers.IO) {
                val telemetry = appRepo.readDeviceTelemetry()
                _uiState.update { state ->
                    if (state.telemetry == telemetry) state else state.copy(telemetry = telemetry)
                }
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
        contactsSearchJob?.cancel()
        if (query.isBlank()) {
            _uiState.update { it.copy(searchContacts = emptyList()) }
            return
        }
        contactsSearchJob = viewModelScope.launch {
            val contacts = ContactsAndStorageHelper.searchContacts(getApplication(), query)
            ensureActive()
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
        _dragPointerInRoot.value = Offset.Zero
        _uiState.value.pendingBindWidgetId?.let { widgetHost.deleteWidgetId(it) }
        _uiState.value.pendingConfigureWidgetId?.let { widgetHost.deleteWidgetId(it) }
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
                pendingBindWidgetProvider = null,
                pendingBindWidgetId = null,
                pendingBindWidgetPageIndex = null,
                pendingConfigureWidgetProvider = null,
                pendingConfigureWidgetId = null,
                pendingConfigureWidgetPageIndex = null,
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

    fun launchAppQuickShortcut(
        packageName: String,
        shortcutId: String,
        bypassLock: Boolean = false,
    ) {
        showAppContextMenu(null)
        val settings = _uiState.value.settings
        val hasVaultSecret = settings.vaultPinHash != null || settings.vaultPatternHash != null
        if (!bypassLock && packageName in settings.lockedPackages && hasVaultSecret) {
            val app = resolveLockedAppInfo(packageName)
            pendingLockedShortcutId = shortcutId
            _uiState.update { it.copy(pendingLockedApp = app) }
            return
        }
        if (packageName in settings.lockedPackages && hasVaultSecret) {
            AppLockGuard.grantTemporaryUnlock(packageName)
        }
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

    fun setIconPackPickerTargetKey(componentKey: String?) {
        _uiState.update { it.copy(iconPackPickerTargetKey = componentKey, contextMenuApp = null) }
    }

    fun setPerAppIconFromPack(componentKey: String, packPackage: String, drawableName: String) {
        val packUri = IconPackEngine.encodePackIconUri(packPackage, drawableName)
        viewModelScope.launch {
            prefsRepo.updateSettings { s ->
                val next = s.perAppCustomIcons.toMutableMap()
                next[componentKey] = packUri
                s.copy(perAppCustomIcons = next)
            }
            _uiState.update {
                it.copy(
                    iconPackPickerTargetKey = null,
                    statusBannerMessage = "Custom icon pack icon applied",
                )
            }
        }
    }

    fun setPerAppCustomIcon(componentKey: String, uri: Uri?) {
        if (uri != null) {
            try {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (e: Exception) {
                Log.w(TAG, "Unable to persist custom icon URI permission for $uri", e)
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
        pendingLockedShortcutId = null
        _uiState.update { it.copy(pendingLockedApp = null) }
    }

    fun onLauncherResumed() {
        if (_uiState.value.pendingLockedApp == null) {
            AppLockGuard.clearTemporaryUnlock()
        }
    }

    fun requestExternalAppLockPrompt(packageName: String) {
        val settings = _uiState.value.settings
        val hasVaultSecret = settings.vaultPinHash != null || settings.vaultPatternHash != null
        if (!hasVaultSecret || packageName !in settings.lockedPackages) return
        pendingLockedShortcutId = null
        val app = resolveLockedAppInfo(packageName)
        _uiState.update {
            it.copy(
                pendingLockedApp = app,
                contextMenuApp = null,
            )
        }
    }

    fun completePendingLockedAppUnlock(hostView: View? = null) {
        val lockedApp = _uiState.value.pendingLockedApp ?: return
        val shortcutId = pendingLockedShortcutId
        pendingLockedShortcutId = null
        _uiState.update { it.copy(pendingLockedApp = null) }
        AppLockGuard.grantTemporaryUnlock(lockedApp.packageName)
        if (shortcutId != null) {
            launchAppQuickShortcut(lockedApp.packageName, shortcutId, bypassLock = true)
        } else {
            launchApp(lockedApp, bypassLock = true, hostView = hostView)
        }
    }

    private fun resolveLockedAppInfo(packageName: String): InstalledAppInfo {
        _allInstalledApps.value.firstOrNull { it.packageName == packageName }?.let { return it }
        val pm = getApplication<Application>().packageManager
        val label = try {
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString().takeIf { it.isNotBlank() } ?: packageName
        } catch (_: Exception) {
            packageName
        }
        return InstalledAppInfo(
            packageName = packageName,
            activityName = "",
            label = label,
            category = SmartCategory.TOOLS,
            isSystemApp = false,
            firstInstallTime = 0L,
        )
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
            pendingLockedShortcutId = null
            _uiState.update { it.copy(pendingLockedApp = app) }
            return
        }
        if (app.packageName in settings.lockedPackages && hasVaultSecret) {
            AppLockGuard.grantTemporaryUnlock(app.packageName)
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
            delay(350L)
            prefsRepo.recordAppLaunch(app.componentKey, app.packageName)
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
            GestureAction.EXPAND_NOTIFICATIONS -> {
                if (!appRepo.expandNotificationShade()) {
                    showBanner("Enable Alium Accessibility or swipe from top bar to expand notifications")
                }
            }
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
        _dragPointerInRoot.value = pointerInRoot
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
        _dragPointerInRoot.value = pointerInRoot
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
        _dragPointerInRoot.value = pointerInRoot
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
        if (_uiState.value.dragState == null) return
        _dragPointerInRoot.value = pointerInRoot
    }

    fun cancelDrag() {
        _dragPointerInRoot.value = Offset.Zero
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
        _dragPointerInRoot.value = Offset.Zero
        _uiState.update {
            it.copy(
                dragState = null,
                isEditMode = drag.keepEditModeOnDrop,
            )
        }

        viewModelScope.launch {
            val hiddenPackages = _uiState.value.settings.hiddenPackages
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(
                persistedDesktopItems.ifEmpty { _uiState.value.desktopItems },
                cols,
            ).toMutableList()

            val rawOccupyingIdx = all.indexOfFirst {
                it.pageIndex == targetPage && slotOf(it) == targetSlot
            }
            val occupyingIsHidden = rawOccupyingIdx >= 0 && isItemHidden(all[rawOccupyingIdx], hiddenPackages)
            val occupyingIdx = if (occupyingIsHidden) -1 else rawOccupyingIdx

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
                    if (occupyingIsHidden) {
                        val freeForHidden = findNextFreeSlot(all, targetPage, cols)
                        all[rawOccupyingIdx] = withPageAndSlot(all[rawOccupyingIdx], targetPage, freeForHidden)
                    }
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
                    val dockKeys = (persistedDockKeys ?: _uiState.value.dockApps.map { it.componentKey }).toMutableList()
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
                if (occupyingIsHidden) {
                    val freeForHidden = findNextFreeSlot(all, targetPage, cols)
                    all[rawOccupyingIdx] = withPageAndSlot(all[rawOccupyingIdx], targetPage, freeForHidden)
                }
                // Move directly into empty slot (same page or cross-page!)
                all[draggedIdx] = withPageAndSlot(draggedItem, targetPage, targetSlot)
            }
            prefsRepo.saveDesktopItems(all)
        }
    }

    fun finishDragOnDock(dockInsertIndex: Int? = null) {
        val drag = _uiState.value.dragState ?: return
        val app = drag.app
        _dragPointerInRoot.value = Offset.Zero
        _uiState.update {
            it.copy(
                dragState = null,
                isEditMode = drag.keepEditModeOnDrop,
            )
        }
        if (app == null) return

        viewModelScope.launch {
            val hiddenPackages = _uiState.value.settings.hiddenPackages
            val maxDock = _uiState.value.settings.let { it.dockSlotCount * it.dockPagesCount }
            val allSavedKeys = persistedDockKeys ?: _uiState.value.dockApps.map { it.componentKey }
            val hiddenKeys = allSavedKeys.filter { it.substringBefore('/') in hiddenPackages }
            val currentKeys = allSavedKeys.filterNot { it.substringBefore('/') in hiddenPackages }.toMutableList()
            val existingDockIdx = currentKeys.indexOf(app.componentKey)

            val desktopSnapshot = persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }

            if (drag.fromDockIndex != null || existingDockIdx >= 0) {
                // Reorder cleanly inside the Dock
                val removeIdx = if (existingDockIdx >= 0) existingDockIdx else drag.fromDockIndex
                if (removeIdx != null && removeIdx in currentKeys.indices) {
                    currentKeys.removeAt(removeIdx)
                }
                val safeIdx = (dockInsertIndex ?: currentKeys.size).coerceIn(0, currentKeys.size)
                currentKeys.add(safeIdx, app.componentKey)
                prefsRepo.saveDockComponents(currentKeys + hiddenKeys)
                if (drag.desktopItemId != null) {
                    val remainingDesktop = desktopSnapshot.filterNot { it.id == drag.desktopItemId }
                    prefsRepo.saveDesktopItems(remainingDesktop)
                }
                return@launch
            }

            if (currentKeys.size < maxDock) {
                val safeIdx = (dockInsertIndex ?: currentKeys.size).coerceIn(0, currentKeys.size)
                currentKeys.add(safeIdx, app.componentKey)
                prefsRepo.saveDockComponents(currentKeys + hiddenKeys)
                if (drag.desktopItemId != null) {
                    val remainingDesktop = desktopSnapshot.filterNot { it.id == drag.desktopItemId }
                    prefsRepo.saveDesktopItems(remainingDesktop)
                }
                showBanner("Added ${app.label} to Dock")
                return@launch
            }

            // Dock is full: replace target slot (and swap displaced app onto Desktop if dragged from Desktop!)
            val replaceIdx = (dockInsertIndex ?: currentKeys.lastIndex).coerceIn(0, currentKeys.lastIndex)
            val displacedKey = currentKeys[replaceIdx]
            currentKeys[replaceIdx] = app.componentKey
            prefsRepo.saveDockComponents(currentKeys + hiddenKeys)

            if (drag.desktopItemId != null) {
                val parts = displacedKey.split('/', limit = 2)
                val updatedDesktop = if (parts.size == 2) {
                    desktopSnapshot.map { item ->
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
                    desktopSnapshot.filterNot { it.id == drag.desktopItemId }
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
        _dragPointerInRoot.value = Offset.Zero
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
                        val nextDock = (persistedDockKeys ?: _uiState.value.dockApps.map { it.componentKey })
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
        } catch (e: Exception) {
            Log.w(TAG, "Unable to persist wallpaper URI permission for $uri", e)
        }
        viewModelScope.launch {
            prefsRepo.updateSettings {
                it.copy(
                    customWallpaperUri = uri.toString(),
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
            val currentCustom = _uiState.value.settings.perAppCustomIcons
            appRepo.setIconConfig(packageName, currentCustom, forceReload = packageName != null)
            prefsRepo.updateSettings { s ->
                s.copy(
                    selectedIconPackPackage = packageName,
                    iconFrame = if (packageName != null) IconFrameStyle.ORIGINAL else s.iconFrame,
                )
            }
            val packLabel = _uiState.value.iconPacks.firstOrNull { it.packageName == packageName }?.label
            _uiState.update {
                it.copy(
                    iconConfigVersion = appRepo.iconConfigVersion,
                    statusBannerMessage = if (packageName == null) {
                        "Restored system default icons"
                    } else {
                        "Applied ${packLabel ?: "icon pack"}"
                    },
                )
            }
            launch(Dispatchers.IO) {
                val apps = _uiState.value.visibleApps
                val priorityKeys = buildSet {
                    _uiState.value.dockApps.forEach { add(it.componentKey) }
                    _uiState.value.desktopItems.forEach { item ->
                        if (item is DesktopItem.AppShortcut) add("${item.packageName}/${item.activityName}")
                    }
                }
                val mono = _uiState.value.settings.iconFrame == IconFrameStyle.MONOCHROME_TINT
                appRepo.preloadIcons(
                    apps = apps.sortedBy { if (it.componentKey in priorityKeys) 0 else 1 },
                    monochrome = mono,
                )
            }
        }
    }

    fun applyExternalIconPackFromIntent(packageName: String) {
        viewModelScope.launch {
            if (!appRepo.isValidInstalledIconPack(packageName)) return@launch
            val packs = appRepo.loadInstalledIconPacks()
            _uiState.update { it.copy(iconPacks = packs) }
            selectIconPack(packageName)
        }
    }

    suspend fun loadPackOwnIcon(packPackage: String): ImageBitmap? =
        appRepo.loadPackOwnIcon(packPackage)

    suspend fun loadIconPackPreviews(packPackage: String): List<ImageBitmap> =
        appRepo.loadIconPackPreviews(packPackage)

    suspend fun loadIconPackDrawableNames(packPackage: String): List<String> =
        appRepo.loadIconPackDrawableNames(packPackage)

    suspend fun loadIconPackDrawableBitmap(packPackage: String, drawableName: String): ImageBitmap? =
        appRepo.loadIconPackDrawableBitmap(packPackage, drawableName)

    // Desktop, Folders, System Widgets
    fun addAppShortcutToDesktop(app: InstalledAppInfo, pageIndex: Int) {
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val current = normalizeDesktopSlots(
                persistedDesktopItems.ifEmpty { _uiState.value.desktopItems },
                cols,
            ).toMutableList()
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
            val updated = (persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }).map { item ->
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
            val hiddenPackages = _uiState.value.settings.hiddenPackages
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(
                persistedDesktopItems.ifEmpty { _uiState.value.desktopItems },
                cols,
            ).toMutableList()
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
                if (isItemHidden(all[occupantIdx], hiddenPackages)) {
                    val freeSlot = findNextFreeSlot(all, item.pageIndex, cols)
                    all[occupantIdx] = withPageAndSlot(all[occupantIdx], item.pageIndex, freeSlot)
                } else {
                    all[occupantIdx] = withPageAndSlot(all[occupantIdx], item.pageIndex, currentSlot)
                }
            }
            all[currentIndex] = withPageAndSlot(item, item.pageIndex, targetSlot)
            prefsRepo.saveDesktopItems(all)
        }
    }

    fun reorderOrMergeDesktopItems(draggedId: String, targetId: String, mergeIntoFolder: Boolean) {
        if (draggedId == targetId) return
        viewModelScope.launch {
            val cols = _uiState.value.settings.desktopColumns.coerceIn(4, 5)
            val all = normalizeDesktopSlots(
                persistedDesktopItems.ifEmpty { _uiState.value.desktopItems },
                cols,
            ).toMutableList()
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
            val snapshot = persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }
            val target = snapshot.firstOrNull { it.id == itemId }
            if (target is DesktopItem.SystemWidget) {
                widgetHost.deleteWidgetId(target.appWidgetId)
            }
            val updated = snapshot.filterNot { it.id == itemId }
            prefsRepo.saveDesktopItems(updated)
            showAppContextMenu(null)
        }
    }

    fun addWidgetToDesktop(widgetType: BuiltInWidgetType, pageIndex: Int) {
        viewModelScope.launch {
            val current = persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }.toMutableList()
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
            proceedAfterSystemWidgetBound(widgetId, provider, pageIndex)
        } else {
            _uiState.update {
                it.copy(
                    pendingBindWidgetProvider = provider,
                    pendingBindWidgetId = widgetId,
                    pendingBindWidgetPageIndex = pageIndex,
                    showWidgetPicker = false,
                )
            }
        }
    }

    fun completePendingSystemWidgetBind(granted: Boolean) {
        val current = _uiState.value
        val widgetId = current.pendingBindWidgetId
        val provider = current.pendingBindWidgetProvider
        val page = current.pendingBindWidgetPageIndex ?: current.activeDesktopPage
        _uiState.update {
            it.copy(
                pendingBindWidgetProvider = null,
                pendingBindWidgetId = null,
                pendingBindWidgetPageIndex = null,
            )
        }
        if (widgetId != null && provider != null && granted) {
            proceedAfterSystemWidgetBound(widgetId, provider, page)
        } else if (widgetId != null) {
            widgetHost.deleteWidgetId(widgetId)
        }
    }

    private fun proceedAfterSystemWidgetBound(
        widgetId: Int,
        provider: SystemWidgetProviderInfo,
        pageIndex: Int,
    ) {
        if (widgetHost.getConfigureComponent(widgetId) != null) {
            _uiState.update {
                it.copy(
                    pendingConfigureWidgetProvider = provider,
                    pendingConfigureWidgetId = widgetId,
                    pendingConfigureWidgetPageIndex = pageIndex,
                    showWidgetPicker = false,
                )
            }
        } else {
            saveBoundSystemWidget(widgetId, provider, pageIndex)
        }
    }

    fun completePendingSystemWidgetConfigure(configured: Boolean) {
        val current = _uiState.value
        val widgetId = current.pendingConfigureWidgetId
        val provider = current.pendingConfigureWidgetProvider
        val page = current.pendingConfigureWidgetPageIndex ?: current.activeDesktopPage
        _uiState.update {
            it.copy(
                pendingConfigureWidgetProvider = null,
                pendingConfigureWidgetId = null,
                pendingConfigureWidgetPageIndex = null,
            )
        }
        if (widgetId != null && provider != null && configured) {
            saveBoundSystemWidget(widgetId, provider, page)
        } else if (widgetId != null) {
            widgetHost.deleteWidgetId(widgetId)
        }
    }

    private fun saveBoundSystemWidget(widgetId: Int, provider: SystemWidgetProviderInfo, pageIndex: Int) {
        viewModelScope.launch {
            val current = persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }.toMutableList()
            if (current.any { it is DesktopItem.SystemWidget && it.appWidgetId == widgetId }) {
                return@launch
            }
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
            val current = normalizeDesktopSlots(
                persistedDesktopItems.ifEmpty { _uiState.value.desktopItems },
                cols,
            ).toMutableList()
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
            val updated = (persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }).map { item ->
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
            val updated = (persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }).mapNotNull { item ->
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
            val updated = (persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }).map { item ->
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
            val remaining = (persistedDesktopItems.ifEmpty { _uiState.value.desktopItems }).mapNotNull { item ->
                when {
                    item.pageIndex == pageIndex -> {
                        if (item is DesktopItem.SystemWidget) widgetHost.deleteWidgetId(item.appWidgetId)
                        null
                    }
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
            val allSaved = persistedDockKeys ?: _uiState.value.dockApps.map { it.componentKey }
            val hiddenKeys = allSaved.filter { it.substringBefore('/') in s.hiddenPackages }
            val visibleKeys = allSaved.filterNot { it.substringBefore('/') in s.hiddenPackages }.toMutableList()
            if (app.componentKey in visibleKeys) {
                visibleKeys.remove(app.componentKey)
            } else {
                if (visibleKeys.size >= maxSlots) {
                    visibleKeys.removeAt(visibleKeys.lastIndex)
                }
                visibleKeys.add(app.componentKey)
            }
            prefsRepo.saveDockComponents(visibleKeys + hiddenKeys)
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
            val stateSnapshot = _uiState.value
            val s = stateSnapshot.settings
            val hasSecret = s.vaultPinHash != null || s.vaultPatternHash != null
            if (!hasSecret && packageName !in s.lockedPackages) {
                showBanner("Set a PIN or Pattern in Privacy Vault first")
                showAppContextMenu(null)
                return@launch
            }
            if (packageName in s.lockedPackages && hasSecret && !stateSnapshot.vaultUnlocked) {
                showBanner("Unlock Privacy Vault to remove App Lock")
                showAppContextMenu(null)
                return@launch
            }
            prefsRepo.updateSettings { current ->
                val next = if (packageName in current.lockedPackages) {
                    current.lockedPackages - packageName
                } else {
                    current.lockedPackages + packageName
                }
                current.copy(lockedPackages = next)
            }
            showAppContextMenu(null)
        }
    }

    fun selectVaultLockMode(mode: VaultLockMode) {
        val stateSnapshot = _uiState.value
        val s = stateSnapshot.settings
        val hasSecret = s.vaultPinHash != null || s.vaultPatternHash != null
        if (hasSecret && !stateSnapshot.vaultUnlocked) {
            showBanner("Unlock Privacy Vault first")
            return
        }
        val modeHasSecret = when (mode) {
            VaultLockMode.PIN_4_DIGIT -> s.vaultPinHash != null
            VaultLockMode.PATTERN_3X3 -> s.vaultPatternHash != null
        }
        if (!modeHasSecret) {
            showBanner("Set up a ${if (mode == VaultLockMode.PIN_4_DIGIT) "PIN" else "Pattern"} first")
            return
        }
        updateSettings { it.copy(vaultLockMode = mode) }
    }

    fun setVaultPin(pin: String) {
        if (!VaultCrypto.isValidPin(pin)) {
            showBanner("Enter a valid 4-digit PIN")
            return
        }
        val stateSnapshot = _uiState.value
        val s = stateSnapshot.settings
        val hasExistingSecret = s.vaultPinHash != null || s.vaultPatternHash != null
        if (hasExistingSecret && !stateSnapshot.vaultUnlocked) {
            showBanner("Unlock Vault before changing PIN")
            return
        }
        viewModelScope.launch {
            val derived = withContext(Dispatchers.Default) { VaultCrypto.deriveSecret(pin) }
            prefsRepo.updateSettings {
                it.copy(
                    vaultPinHash = derived.hash,
                    vaultPinSalt = derived.salt,
                    vaultLockMode = VaultLockMode.PIN_4_DIGIT,
                )
            }
            vaultAttemptLimiter.recordSuccess()
            vaultLockoutJob?.cancel()
            _uiState.update {
                it.copy(
                    vaultUnlocked = true,
                    vaultLockoutRemainingSeconds = 0,
                    statusBannerMessage = "Vault PIN saved",
                )
            }
        }
    }

    fun setVaultPattern(patternDigits: String) {
        if (!VaultCrypto.isValidPattern(patternDigits)) {
            showBanner("Connect at least 4 unique dots")
            return
        }
        val stateSnapshot = _uiState.value
        val s = stateSnapshot.settings
        val hasExistingSecret = s.vaultPinHash != null || s.vaultPatternHash != null
        if (hasExistingSecret && !stateSnapshot.vaultUnlocked) {
            showBanner("Unlock Vault before changing Pattern")
            return
        }
        viewModelScope.launch {
            val derived = withContext(Dispatchers.Default) { VaultCrypto.deriveSecret(patternDigits) }
            prefsRepo.updateSettings {
                it.copy(
                    vaultPatternHash = derived.hash,
                    vaultPatternSalt = derived.salt,
                    vaultLockMode = VaultLockMode.PATTERN_3X3,
                )
            }
            vaultAttemptLimiter.recordSuccess()
            vaultLockoutJob?.cancel()
            _uiState.update {
                it.copy(
                    vaultUnlocked = true,
                    vaultLockoutRemainingSeconds = 0,
                    statusBannerMessage = "Vault Pattern saved",
                )
            }
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val nowMs = SystemClock.elapsedRealtime()
        val remainingMs = vaultAttemptLimiter.remainingCooldownMs(nowMs)
        if (remainingMs > 0L) {
            startVaultLockoutCountdown(remainingMs)
            return false
        }
        val settings = _uiState.value.settings
        val storedHash = settings.vaultPinHash ?: return false
        val result = withContext(Dispatchers.Default) {
            VaultCrypto.verifySecret(pin, storedHash, settings.vaultPinSalt)
        }
        if (result.verified) {
            vaultAttemptLimiter.recordSuccess()
            vaultLockoutJob?.cancel()
            _uiState.update { it.copy(vaultUnlocked = true, vaultLockoutRemainingSeconds = 0) }
            if (result.needsMigration) {
                viewModelScope.launch {
                    val derived = withContext(Dispatchers.Default) { VaultCrypto.deriveSecret(pin) }
                    prefsRepo.updateSettings {
                        it.copy(vaultPinHash = derived.hash, vaultPinSalt = derived.salt)
                    }
                }
            }
        } else {
            val lockoutMs = vaultAttemptLimiter.recordFailure(SystemClock.elapsedRealtime())
            if (lockoutMs > 0L) {
                startVaultLockoutCountdown(lockoutMs)
            }
        }
        return result.verified
    }

    suspend fun verifyVaultPattern(patternDigits: String): Boolean {
        val nowMs = SystemClock.elapsedRealtime()
        val remainingMs = vaultAttemptLimiter.remainingCooldownMs(nowMs)
        if (remainingMs > 0L) {
            startVaultLockoutCountdown(remainingMs)
            return false
        }
        val settings = _uiState.value.settings
        val storedHash = settings.vaultPatternHash ?: return false
        val result = withContext(Dispatchers.Default) {
            VaultCrypto.verifySecret(patternDigits, storedHash, settings.vaultPatternSalt)
        }
        if (result.verified) {
            vaultAttemptLimiter.recordSuccess()
            vaultLockoutJob?.cancel()
            _uiState.update { it.copy(vaultUnlocked = true, vaultLockoutRemainingSeconds = 0) }
            if (result.needsMigration) {
                viewModelScope.launch {
                    val derived = withContext(Dispatchers.Default) { VaultCrypto.deriveSecret(patternDigits) }
                    prefsRepo.updateSettings {
                        it.copy(vaultPatternHash = derived.hash, vaultPatternSalt = derived.salt)
                    }
                }
            }
        } else {
            val lockoutMs = vaultAttemptLimiter.recordFailure(SystemClock.elapsedRealtime())
            if (lockoutMs > 0L) {
                startVaultLockoutCountdown(lockoutMs)
            }
        }
        return result.verified
    }

    fun unlockVaultBiometric() {
        vaultAttemptLimiter.recordSuccess()
        vaultLockoutJob?.cancel()
        _uiState.update { it.copy(vaultUnlocked = true, vaultLockoutRemainingSeconds = 0) }
    }

    private fun startVaultLockoutCountdown(initialRemainingMs: Long) {
        vaultLockoutJob?.cancel()
        val initialSecs = ((initialRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        _uiState.update { it.copy(vaultLockoutRemainingSeconds = initialSecs) }
        vaultLockoutJob = viewModelScope.launch {
            while (true) {
                val remMs = vaultAttemptLimiter.remainingCooldownMs(SystemClock.elapsedRealtime())
                if (remMs <= 0L) {
                    _uiState.update { it.copy(vaultLockoutRemainingSeconds = 0) }
                    break
                }
                val secs = ((remMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                _uiState.update { it.copy(vaultLockoutRemainingSeconds = secs) }
                delay(1_000L)
            }
        }
    }

    fun updateWeatherCity(city: String) {
        viewModelScope.launch {
            val clean = city.trim().ifEmpty { "Lahore" }
            prefsRepo.updateSettings { it.copy(weatherCity = clean) }
            val fetched = weatherRepo.fetchWeatherForCity(clean)
            val cached = _uiState.value.weather.takeIf { it.tempCelsius != null }
                ?: prefsRepo.loadCachedWeather()
            val resolved = mergeWeatherWithCache(fetched, cached, clean)
            if (resolved.isLive && resolved.tempCelsius != null) {
                prefsRepo.saveCachedWeather(resolved)
            }
            _uiState.update { it.copy(weather = resolved) }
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
        val stateSnapshot = _uiState.value
        val s = stateSnapshot.settings
        val hasVaultSecret = s.vaultPinHash != null || s.vaultPatternHash != null
        if (hasVaultSecret && !stateSnapshot.vaultUnlocked) {
            showBanner("Unlock Privacy Vault before factory reset")
            return
        }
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

    private fun filterVisibleDesktopItems(
        items: List<DesktopItem>,
        hiddenPackages: Set<String>,
    ): List<DesktopItem> {
        if (hiddenPackages.isEmpty()) return items
        return items.mapNotNull { item ->
            when (item) {
                is DesktopItem.AppShortcut -> if (item.packageName in hiddenPackages) null else item
                is DesktopItem.AppFolder -> {
                    val remaining = item.appComponentKeys.filter { key ->
                        key.substringBefore('/') !in hiddenPackages
                    }
                    if (remaining.isEmpty()) null else item.copy(appComponentKeys = remaining)
                }
                else -> item
            }
        }
    }

    private fun isItemHidden(item: DesktopItem, hiddenPackages: Set<String>): Boolean {
        if (hiddenPackages.isEmpty()) return false
        return when (item) {
            is DesktopItem.AppShortcut -> item.packageName in hiddenPackages
            is DesktopItem.AppFolder -> item.appComponentKeys.all { key ->
                key.substringBefore('/') in hiddenPackages
            }
            else -> false
        }
    }

    private data class ObservedLauncherData(
        val settings: LauncherSettings,
        val allApps: List<InstalledAppInfo>,
        val visibleApps: List<InstalledAppInfo>,
        val smartFolders: Map<SmartCategory, List<InstalledAppInfo>>,
        val dockApps: List<InstalledAppInfo>,
        val desktopItems: List<DesktopItem>,
        val iconConfigVersion: Int,
    )

    companion object {
        private const val TAG = "LauncherViewModel"
    }
}
