package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.BuiltInWidgetType
import com.example.model.ClockStyle
import com.example.model.DesktopItem
import com.example.model.DiyThemeConfig
import com.example.model.DockStyle
import com.example.model.DrawerLayoutMode
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.LiveWallpaperEffect
import com.example.model.NotificationBadgeStyle
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "alium_nova_prefs",
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DIY_THEME_NAME = stringPreferencesKey("diy_theme_name")
        val DIY_PRIMARY_HEX = longPreferencesKey("diy_primary_hex")
        val DIY_SECONDARY_HEX = longPreferencesKey("diy_secondary_hex")
        val DIY_IS_DARK = booleanPreferencesKey("diy_is_dark")
        val DIY_CUSTOM_GRADIENT = booleanPreferencesKey("diy_custom_gradient")
        val DIY_GRADIENT_STYLE = intPreferencesKey("diy_gradient_style")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val LIVE_WALLPAPER_EFFECT = stringPreferencesKey("live_wallpaper_effect")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val DESKTOP_COLUMNS = intPreferencesKey("desktop_columns")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val LABEL_SIZE_SP = intPreferencesKey("label_size_sp")
        val LABEL_COLOR_MODE = stringPreferencesKey("label_color_mode")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val FOLDER_STYLE = stringPreferencesKey("folder_style")
        val FOLDER_COLUMNS = intPreferencesKey("folder_columns")
        val SHOW_DESKTOP_LABELS = booleanPreferencesKey("show_desktop_labels")
        val SHOW_SEARCH_BAR = booleanPreferencesKey("show_search_bar")
        val SHOW_CLOCK_WIDGET = booleanPreferencesKey("show_clock_widget")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val DESKTOP_TRANSITION = stringPreferencesKey("desktop_transition")
        val DRAWER_TRANSITION = stringPreferencesKey("drawer_transition")
        val DRAWER_LAYOUT_MODE = stringPreferencesKey("drawer_layout_mode")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val SHOW_FREQUENT_DRAWER = booleanPreferencesKey("show_frequent_drawer")
        val DRAWER_TRANSPARENCY = floatPreferencesKey("drawer_transparency")
        val AUTO_OPEN_DRAWER_SEARCH = booleanPreferencesKey("auto_open_drawer_search")
        val DOCK_ENABLED = booleanPreferencesKey("dock_enabled")
        val DOCK_SLOT_COUNT = intPreferencesKey("dock_slot_count")
        val DOCK_PAGES_COUNT = intPreferencesKey("dock_pages_count")
        val DOCK_STYLE = stringPreferencesKey("dock_style")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val DOCK_SWIPE_UP_JSON = stringPreferencesKey("dock_swipe_up_json")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_FRAME = stringPreferencesKey("icon_frame")
        val ICON_PACK_PKG = stringPreferencesKey("icon_pack_pkg")
        val PER_APP_CUSTOM_ICONS_JSON = stringPreferencesKey("per_app_custom_icons_json")
        val SHOW_NOTIFICATION_DOTS = booleanPreferencesKey("show_notification_dots")
        val NOTIFICATION_BADGE_STYLE = stringPreferencesKey("notification_badge_style")
        val GESTURE_SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
        val GESTURE_SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
        val GESTURE_DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
        val GESTURE_SPREAD = stringPreferencesKey("gesture_spread")
        val MINUS_ONE_ENABLED = booleanPreferencesKey("minus_one_enabled")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val VAULT_LOCK_MODE = stringPreferencesKey("vault_lock_mode")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PATTERN_HASH = stringPreferencesKey("vault_pattern_hash")
        val BIOMETRIC_VAULT = booleanPreferencesKey("biometric_vault")
        val DESKTOP_PAGE_COUNT = intPreferencesKey("desktop_page_count")
        val INFINITE_DESKTOP_LOOP = booleanPreferencesKey("infinite_desktop_loop")
        val DEFAULT_HOME_PAGE_INDEX = intPreferencesKey("default_home_page_index")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val QUICK_HUB_NOTE = stringPreferencesKey("quick_hub_note")
        val SEEN_PACKAGES = stringSetPreferencesKey("seen_packages")
        val DESKTOP_ITEMS_JSON = stringPreferencesKey("desktop_items_json")
        val DOCK_APPS_JSON = stringPreferencesKey("dock_apps_json")
        val LAUNCH_COUNTS_JSON = stringPreferencesKey("launch_counts_json")
        val DESKTOP_INITIALIZED = booleanPreferencesKey("desktop_initialized")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { readSettings(it) }

    val desktopItemsFlow: Flow<List<DesktopItem>?> = context.launcherDataStore.data.map { p ->
        val initialized = p[Keys.DESKTOP_INITIALIZED] ?: false
        if (!initialized) return@map null
        deserializeDesktopItems(p[Keys.DESKTOP_ITEMS_JSON] ?: "[]")
    }

    val dockComponentsFlow: Flow<List<String>?> = context.launcherDataStore.data.map { p ->
        val raw = p[Keys.DOCK_APPS_JSON] ?: return@map null
        val arr = JSONArray(raw)
        List(arr.length()) { idx -> arr.getString(idx) }
    }

    val launchCountsFlow: Flow<Map<String, Int>> = context.launcherDataStore.data.map { p ->
        val raw = p[Keys.LAUNCH_COUNTS_JSON] ?: return@map emptyMap()
        val obj = JSONObject(raw)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, obj.optInt(k, 0))
            }
        }
    }

    private fun readSettings(p: Preferences): LauncherSettings = LauncherSettings(
        themePreset = enumOrDefault(p[Keys.THEME_PRESET], LauncherThemePreset.NOVA_NEBULA),
        diyTheme = DiyThemeConfig(
            themeName = p[Keys.DIY_THEME_NAME] ?: "My Nova Style",
            primaryColorHex = p[Keys.DIY_PRIMARY_HEX] ?: 0xFF38BDF8,
            secondaryColorHex = p[Keys.DIY_SECONDARY_HEX] ?: 0xFFA855F7,
            isDark = p[Keys.DIY_IS_DARK] ?: true,
            useCustomGradientWallpaper = p[Keys.DIY_CUSTOM_GRADIENT] ?: false,
            gradientStyleIndex = p[Keys.DIY_GRADIENT_STYLE] ?: 0,
        ),
        wallpaperId = p[Keys.WALLPAPER_ID] ?: "wall_nebula",
        customWallpaperUri = p[Keys.CUSTOM_WALLPAPER_URI],
        liveWallpaperEffect = enumOrDefault(p[Keys.LIVE_WALLPAPER_EFFECT], LiveWallpaperEffect.NONE),
        wallpaperDim = p[Keys.WALLPAPER_DIM] ?: 0.18f,
        desktopColumns = p[Keys.DESKTOP_COLUMNS] ?: 4,
        iconSizeDp = p[Keys.ICON_SIZE_DP] ?: 56,
        labelSizeSp = p[Keys.LABEL_SIZE_SP] ?: 12,
        labelColorMode = enumOrDefault(p[Keys.LABEL_COLOR_MODE], LabelColorMode.PURE_WHITE),
        fontStyle = enumOrDefault(p[Keys.FONT_STYLE], LauncherFontStyle.OUTFIT_MODERN),
        folderStyle = enumOrDefault(p[Keys.FOLDER_STYLE], FolderStyle.FROSTED_GLASS),
        folderColumns = p[Keys.FOLDER_COLUMNS] ?: 3,
        showDesktopLabels = p[Keys.SHOW_DESKTOP_LABELS] ?: true,
        showSearchBarOnDesktop = p[Keys.SHOW_SEARCH_BAR] ?: true,
        showClockWidgetOnDesktop = p[Keys.SHOW_CLOCK_WIDGET] ?: true,
        clockStyle = enumOrDefault(p[Keys.CLOCK_STYLE], ClockStyle.NOVA_DIGITAL),
        desktopTransition = enumOrDefault(p[Keys.DESKTOP_TRANSITION], TransitionEffect.CUBE_3D),
        drawerTransition = enumOrDefault(p[Keys.DRAWER_TRANSITION], TransitionEffect.DEPTH_STACK),
        drawerLayoutMode = enumOrDefault(p[Keys.DRAWER_LAYOUT_MODE], DrawerLayoutMode.VERTICAL_GRID),
        drawerColumns = p[Keys.DRAWER_COLUMNS] ?: 4,
        showFrequentInDrawer = p[Keys.SHOW_FREQUENT_DRAWER] ?: true,
        drawerTransparency = p[Keys.DRAWER_TRANSPARENCY] ?: 0.88f,
        autoOpenDrawerSearch = p[Keys.AUTO_OPEN_DRAWER_SEARCH] ?: false,
        dockEnabled = p[Keys.DOCK_ENABLED] ?: true,
        dockSlotCount = p[Keys.DOCK_SLOT_COUNT] ?: 5,
        dockPagesCount = (p[Keys.DOCK_PAGES_COUNT] ?: 1).coerceIn(1, 3),
        dockStyle = enumOrDefault(p[Keys.DOCK_STYLE], DockStyle.GLASS_PILL),
        showDockLabels = p[Keys.SHOW_DOCK_LABELS] ?: false,
        dockSwipeUpShortcuts = jsonToStringMap(p[Keys.DOCK_SWIPE_UP_JSON]),
        iconShape = enumOrDefault(p[Keys.ICON_SHAPE], IconShapeStyle.SQUIRCLE),
        iconFrame = enumOrDefault(p[Keys.ICON_FRAME], IconFrameStyle.GLASS_FRAME),
        selectedIconPackPackage = p[Keys.ICON_PACK_PKG],
        perAppCustomIcons = jsonToStringMap(p[Keys.PER_APP_CUSTOM_ICONS_JSON]),
        showNotificationDots = p[Keys.SHOW_NOTIFICATION_DOTS] ?: true,
        notificationBadgeStyle = enumOrDefault(p[Keys.NOTIFICATION_BADGE_STYLE], NotificationBadgeStyle.NUMERIC_PILL),
        swipeUpAction = enumOrDefault(p[Keys.GESTURE_SWIPE_UP], GestureAction.OPEN_DRAWER),
        swipeDownAction = enumOrDefault(p[Keys.GESTURE_SWIPE_DOWN], GestureAction.EXPAND_NOTIFICATIONS),
        doubleTapAction = enumOrDefault(p[Keys.GESTURE_DOUBLE_TAP], GestureAction.QUICK_SEARCH),
        twoFingerSpreadAction = enumOrDefault(p[Keys.GESTURE_SPREAD], GestureAction.OPEN_HIDDEN_VAULT),
        minusOneEnabled = p[Keys.MINUS_ONE_ENABLED] ?: true,
        weatherCity = p[Keys.WEATHER_CITY] ?: "Lahore",
        useFahrenheit = p[Keys.USE_FAHRENHEIT] ?: false,
        hiddenPackages = p[Keys.HIDDEN_PACKAGES] ?: emptySet(),
        lockedPackages = p[Keys.LOCKED_PACKAGES] ?: emptySet(),
        vaultLockMode = enumOrDefault(p[Keys.VAULT_LOCK_MODE], VaultLockMode.PIN_4_DIGIT),
        vaultPinHash = p[Keys.VAULT_PIN_HASH],
        vaultPatternHash = p[Keys.VAULT_PATTERN_HASH],
        biometricVaultEnabled = p[Keys.BIOMETRIC_VAULT] ?: true,
        desktopPageCount = (p[Keys.DESKTOP_PAGE_COUNT] ?: 2).coerceIn(1, 6),
        infiniteDesktopLoop = p[Keys.INFINITE_DESKTOP_LOOP] ?: false,
        defaultHomePageIndex = (p[Keys.DEFAULT_HOME_PAGE_INDEX] ?: 0).coerceAtLeast(0),
        onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
        quickHubNote = p[Keys.QUICK_HUB_NOTE] ?: "",
        seenPackages = p[Keys.SEEN_PACKAGES] ?: emptySet(),
    )

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.launcherDataStore.edit { p ->
            val updated = transform(readSettings(p))
            writeSettings(p, updated)
        }
    }

    private fun writeSettings(
        p: androidx.datastore.preferences.core.MutablePreferences,
        updated: LauncherSettings,
    ) {
        p[Keys.THEME_PRESET] = updated.themePreset.name
        p[Keys.DIY_THEME_NAME] = updated.diyTheme.themeName
        p[Keys.DIY_PRIMARY_HEX] = updated.diyTheme.primaryColorHex
        p[Keys.DIY_SECONDARY_HEX] = updated.diyTheme.secondaryColorHex
        p[Keys.DIY_IS_DARK] = updated.diyTheme.isDark
        p[Keys.DIY_CUSTOM_GRADIENT] = updated.diyTheme.useCustomGradientWallpaper
        p[Keys.DIY_GRADIENT_STYLE] = updated.diyTheme.gradientStyleIndex
        p[Keys.WALLPAPER_ID] = updated.wallpaperId
        if (updated.customWallpaperUri != null) {
            p[Keys.CUSTOM_WALLPAPER_URI] = updated.customWallpaperUri
        } else {
            p.remove(Keys.CUSTOM_WALLPAPER_URI)
        }
        p[Keys.LIVE_WALLPAPER_EFFECT] = updated.liveWallpaperEffect.name
        p[Keys.WALLPAPER_DIM] = updated.wallpaperDim
        p[Keys.DESKTOP_COLUMNS] = updated.desktopColumns
        p[Keys.ICON_SIZE_DP] = updated.iconSizeDp
        p[Keys.LABEL_SIZE_SP] = updated.labelSizeSp
        p[Keys.LABEL_COLOR_MODE] = updated.labelColorMode.name
        p[Keys.FONT_STYLE] = updated.fontStyle.name
        p[Keys.FOLDER_STYLE] = updated.folderStyle.name
        p[Keys.FOLDER_COLUMNS] = updated.folderColumns
        p[Keys.SHOW_DESKTOP_LABELS] = updated.showDesktopLabels
        p[Keys.SHOW_SEARCH_BAR] = updated.showSearchBarOnDesktop
        p[Keys.SHOW_CLOCK_WIDGET] = updated.showClockWidgetOnDesktop
        p[Keys.CLOCK_STYLE] = updated.clockStyle.name
        p[Keys.DESKTOP_TRANSITION] = updated.desktopTransition.name
        p[Keys.DRAWER_TRANSITION] = updated.drawerTransition.name
        p[Keys.DRAWER_LAYOUT_MODE] = updated.drawerLayoutMode.name
        p[Keys.DRAWER_COLUMNS] = updated.drawerColumns
        p[Keys.SHOW_FREQUENT_DRAWER] = updated.showFrequentInDrawer
        p[Keys.DRAWER_TRANSPARENCY] = updated.drawerTransparency
        p[Keys.AUTO_OPEN_DRAWER_SEARCH] = updated.autoOpenDrawerSearch
        p[Keys.DOCK_ENABLED] = updated.dockEnabled
        p[Keys.DOCK_SLOT_COUNT] = updated.dockSlotCount
        p[Keys.DOCK_PAGES_COUNT] = updated.dockPagesCount
        p[Keys.DOCK_STYLE] = updated.dockStyle.name
        p[Keys.SHOW_DOCK_LABELS] = updated.showDockLabels
        p[Keys.DOCK_SWIPE_UP_JSON] = stringMapToJson(updated.dockSwipeUpShortcuts)
        p[Keys.ICON_SHAPE] = updated.iconShape.name
        p[Keys.ICON_FRAME] = updated.iconFrame.name
        if (updated.selectedIconPackPackage != null) {
            p[Keys.ICON_PACK_PKG] = updated.selectedIconPackPackage
        } else {
            p.remove(Keys.ICON_PACK_PKG)
        }
        p[Keys.PER_APP_CUSTOM_ICONS_JSON] = stringMapToJson(updated.perAppCustomIcons)
        p[Keys.SHOW_NOTIFICATION_DOTS] = updated.showNotificationDots
        p[Keys.NOTIFICATION_BADGE_STYLE] = updated.notificationBadgeStyle.name
        p[Keys.GESTURE_SWIPE_UP] = updated.swipeUpAction.name
        p[Keys.GESTURE_SWIPE_DOWN] = updated.swipeDownAction.name
        p[Keys.GESTURE_DOUBLE_TAP] = updated.doubleTapAction.name
        p[Keys.GESTURE_SPREAD] = updated.twoFingerSpreadAction.name
        p[Keys.MINUS_ONE_ENABLED] = updated.minusOneEnabled
        p[Keys.WEATHER_CITY] = updated.weatherCity
        p[Keys.USE_FAHRENHEIT] = updated.useFahrenheit
        p[Keys.HIDDEN_PACKAGES] = updated.hiddenPackages
        p[Keys.LOCKED_PACKAGES] = updated.lockedPackages
        p[Keys.VAULT_LOCK_MODE] = updated.vaultLockMode.name
        if (updated.vaultPinHash != null) {
            p[Keys.VAULT_PIN_HASH] = updated.vaultPinHash
        } else {
            p.remove(Keys.VAULT_PIN_HASH)
        }
        if (updated.vaultPatternHash != null) {
            p[Keys.VAULT_PATTERN_HASH] = updated.vaultPatternHash
        } else {
            p.remove(Keys.VAULT_PATTERN_HASH)
        }
        p[Keys.BIOMETRIC_VAULT] = updated.biometricVaultEnabled
        p[Keys.DESKTOP_PAGE_COUNT] = updated.desktopPageCount
        p[Keys.INFINITE_DESKTOP_LOOP] = updated.infiniteDesktopLoop
        p[Keys.DEFAULT_HOME_PAGE_INDEX] = updated.defaultHomePageIndex
        p[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
        p[Keys.QUICK_HUB_NOTE] = updated.quickHubNote
        p[Keys.SEEN_PACKAGES] = updated.seenPackages
    }

    suspend fun saveDesktopItems(items: List<DesktopItem>) {
        context.launcherDataStore.edit { p ->
            p[Keys.DESKTOP_INITIALIZED] = true
            p[Keys.DESKTOP_ITEMS_JSON] = serializeDesktopItems(items)
        }
    }

    suspend fun saveDockComponents(componentKeys: List<String>) {
        val arr = JSONArray()
        componentKeys.forEach { arr.put(it) }
        context.launcherDataStore.edit { p ->
            p[Keys.DOCK_APPS_JSON] = arr.toString()
        }
    }

    suspend fun incrementLaunchCount(componentKey: String) {
        context.launcherDataStore.edit { p ->
            val obj = try {
                JSONObject(p[Keys.LAUNCH_COUNTS_JSON] ?: "{}")
            } catch (_: Exception) {
                JSONObject()
            }
            obj.put(componentKey, obj.optInt(componentKey, 0) + 1)
            p[Keys.LAUNCH_COUNTS_JSON] = obj.toString()
        }
    }

    suspend fun exportBackupJson(): String {
        val prefs = context.launcherDataStore.data.first()
        val s = readSettings(prefs)
        val root = JSONObject().apply {
            put("version", 2)
            put("themePreset", s.themePreset.name)
            put("diyThemeName", s.diyTheme.themeName)
            put("diyPrimaryHex", s.diyTheme.primaryColorHex)
            put("diySecondaryHex", s.diyTheme.secondaryColorHex)
            put("diyIsDark", s.diyTheme.isDark)
            put("diyUseCustomGradient", s.diyTheme.useCustomGradientWallpaper)
            put("diyGradientStyle", s.diyTheme.gradientStyleIndex)
            put("wallpaperId", s.wallpaperId)
            put("liveWallpaperEffect", s.liveWallpaperEffect.name)
            put("wallpaperDim", s.wallpaperDim.toDouble())
            put("desktopColumns", s.desktopColumns)
            put("iconSizeDp", s.iconSizeDp)
            put("labelSizeSp", s.labelSizeSp)
            put("labelColorMode", s.labelColorMode.name)
            put("fontStyle", s.fontStyle.name)
            put("folderStyle", s.folderStyle.name)
            put("folderColumns", s.folderColumns)
            put("desktopTransition", s.desktopTransition.name)
            put("drawerTransition", s.drawerTransition.name)
            put("drawerLayoutMode", s.drawerLayoutMode.name)
            put("autoOpenDrawerSearch", s.autoOpenDrawerSearch)
            put("dockStyle", s.dockStyle.name)
            put("dockSlotCount", s.dockSlotCount)
            put("dockPagesCount", s.dockPagesCount)
            put("iconShape", s.iconShape.name)
            put("iconFrame", s.iconFrame.name)
            put("notificationBadgeStyle", s.notificationBadgeStyle.name)
            put("weatherCity", s.weatherCity)
            put("desktopPageCount", s.desktopPageCount)
            put("infiniteDesktopLoop", s.infiniteDesktopLoop)
            put("defaultHomePageIndex", s.defaultHomePageIndex)
            put("quickHubNote", s.quickHubNote)
            put("dockSwipeUpShortcuts", stringMapToJson(s.dockSwipeUpShortcuts))
            put("desktopItems", JSONArray(prefs[Keys.DESKTOP_ITEMS_JSON] ?: "[]"))
            put("dockApps", JSONArray(prefs[Keys.DOCK_APPS_JSON] ?: "[]"))
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(json: String): Boolean {
        return try {
            val root = JSONObject(json)
            context.launcherDataStore.edit { p ->
                val cur = readSettings(p)
                val next = cur.copy(
                    themePreset = enumOrDefault(root.optString("themePreset"), cur.themePreset),
                    diyTheme = DiyThemeConfig(
                        themeName = root.optString("diyThemeName", cur.diyTheme.themeName),
                        primaryColorHex = root.optLong("diyPrimaryHex", cur.diyTheme.primaryColorHex),
                        secondaryColorHex = root.optLong("diySecondaryHex", cur.diyTheme.secondaryColorHex),
                        isDark = root.optBoolean("diyIsDark", cur.diyTheme.isDark),
                        useCustomGradientWallpaper = root.optBoolean("diyUseCustomGradient", cur.diyTheme.useCustomGradientWallpaper),
                        gradientStyleIndex = root.optInt("diyGradientStyle", cur.diyTheme.gradientStyleIndex),
                    ),
                    wallpaperId = root.optString("wallpaperId", cur.wallpaperId),
                    liveWallpaperEffect = enumOrDefault(root.optString("liveWallpaperEffect"), cur.liveWallpaperEffect),
                    wallpaperDim = root.optDouble("wallpaperDim", cur.wallpaperDim.toDouble()).toFloat(),
                    desktopColumns = root.optInt("desktopColumns", cur.desktopColumns).coerceIn(4, 5),
                    iconSizeDp = root.optInt("iconSizeDp", cur.iconSizeDp).coerceIn(44, 68),
                    labelSizeSp = root.optInt("labelSizeSp", cur.labelSizeSp).coerceIn(10, 16),
                    labelColorMode = enumOrDefault(root.optString("labelColorMode"), cur.labelColorMode),
                    fontStyle = enumOrDefault(root.optString("fontStyle"), cur.fontStyle),
                    folderStyle = enumOrDefault(root.optString("folderStyle"), cur.folderStyle),
                    folderColumns = root.optInt("folderColumns", cur.folderColumns).coerceIn(3, 4),
                    desktopTransition = enumOrDefault(root.optString("desktopTransition"), cur.desktopTransition),
                    drawerTransition = enumOrDefault(root.optString("drawerTransition"), cur.drawerTransition),
                    drawerLayoutMode = enumOrDefault(root.optString("drawerLayoutMode"), cur.drawerLayoutMode),
                    autoOpenDrawerSearch = root.optBoolean("autoOpenDrawerSearch", cur.autoOpenDrawerSearch),
                    dockStyle = enumOrDefault(root.optString("dockStyle"), cur.dockStyle),
                    dockSlotCount = root.optInt("dockSlotCount", cur.dockSlotCount).coerceIn(4, 5),
                    dockPagesCount = root.optInt("dockPagesCount", cur.dockPagesCount).coerceIn(1, 3),
                    iconShape = enumOrDefault(root.optString("iconShape"), cur.iconShape),
                    iconFrame = enumOrDefault(root.optString("iconFrame"), cur.iconFrame),
                    notificationBadgeStyle = enumOrDefault(root.optString("notificationBadgeStyle"), cur.notificationBadgeStyle),
                    weatherCity = root.optString("weatherCity", cur.weatherCity),
                    desktopPageCount = root.optInt("desktopPageCount", cur.desktopPageCount).coerceIn(1, 6),
                    infiniteDesktopLoop = root.optBoolean("infiniteDesktopLoop", cur.infiniteDesktopLoop),
                    defaultHomePageIndex = root.optInt("defaultHomePageIndex", cur.defaultHomePageIndex).coerceAtLeast(0),
                    quickHubNote = root.optString("quickHubNote", cur.quickHubNote),
                    dockSwipeUpShortcuts = jsonToStringMap(root.optString("dockSwipeUpShortcuts").takeIf { it.isNotBlank() }),
                )
                writeSettings(p, next)
                root.optJSONArray("desktopItems")?.let {
                    p[Keys.DESKTOP_INITIALIZED] = true
                    p[Keys.DESKTOP_ITEMS_JSON] = it.toString()
                }
                root.optJSONArray("dockApps")?.let {
                    p[Keys.DOCK_APPS_JSON] = it.toString()
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun resetAll() {
        context.launcherDataStore.edit { it.clear() }
    }

    private fun serializeDesktopItems(items: List<DesktopItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("pageIndex", item.pageIndex)
                when (item) {
                    is DesktopItem.AppShortcut -> {
                        put("type", "shortcut")
                        put("packageName", item.packageName)
                        put("activityName", item.activityName)
                        put("slotIndex", item.slotIndex)
                        item.customLabel?.let { put("customLabel", it) }
                    }
                    is DesktopItem.AppFolder -> {
                        put("type", "folder")
                        put("name", item.name)
                        put("slotIndex", item.slotIndex)
                        val keysArr = JSONArray()
                        item.appComponentKeys.forEach { keysArr.put(it) }
                        put("apps", keysArr)
                    }
                    is DesktopItem.BuiltInWidget -> {
                        put("type", "widget")
                        put("widgetType", item.widgetType.name)
                    }
                    is DesktopItem.SystemWidget -> {
                        put("type", "system_widget")
                        put("appWidgetId", item.appWidgetId)
                        put("label", item.label)
                        put("minHeightDp", item.minHeightDp)
                    }
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun deserializeDesktopItems(json: String): List<DesktopItem> {
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val page = obj.optInt("pageIndex", 0)
                    when (obj.optString("type")) {
                        "shortcut" -> add(
                            DesktopItem.AppShortcut(
                                id = id,
                                pageIndex = page,
                                packageName = obj.optString("packageName"),
                                activityName = obj.optString("activityName"),
                                customLabel = obj.optString("customLabel").takeIf { it.isNotEmpty() },
                                slotIndex = obj.optInt("slotIndex", -1),
                            ),
                        )
                        "folder" -> {
                            val appsArr = obj.optJSONArray("apps") ?: JSONArray()
                            val keys = List(appsArr.length()) { idx -> appsArr.getString(idx) }
                            add(
                                DesktopItem.AppFolder(
                                    id = id,
                                    pageIndex = page,
                                    name = obj.optString("name", "Folder"),
                                    appComponentKeys = keys,
                                    slotIndex = obj.optInt("slotIndex", -1),
                                ),
                            )
                        }
                        "widget" -> {
                            val wType = enumOrDefault(obj.optString("widgetType"), BuiltInWidgetType.DEVICE_STATS)
                            add(
                                DesktopItem.BuiltInWidget(
                                    id = id,
                                    pageIndex = page,
                                    widgetType = wType,
                                ),
                            )
                        }
                        "system_widget" -> add(
                            DesktopItem.SystemWidget(
                                id = id,
                                pageIndex = page,
                                appWidgetId = obj.optInt("appWidgetId", -1),
                                label = obj.optString("label", "Widget"),
                                minHeightDp = obj.optInt("minHeightDp", 140),
                            ),
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun jsonToStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (v.isNotBlank()) put(k, v)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun stringMapToJson(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return try {
            enumValueOf<T>(value)
        } catch (_: Exception) {
            default
        }
    }
}
