package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class SmartCategory(
    val title: String,
    val icon: ImageVector,
    val badgeColor: Color,
) {
    SOCIAL("Social & Chat", Icons.Rounded.Forum, Color(0xFF38BDF8)),
    MEDIA("Media & Video", Icons.Rounded.PlayCircle, Color(0xFFFB7185)),
    GAMES("Games", Icons.Rounded.SportsEsports, Color(0xFFA78BFA)),
    PHOTOGRAPHY("Camera & Photo", Icons.Rounded.CameraAlt, Color(0xFFF472B6)),
    FINANCE("Shopping & Finance", Icons.Rounded.AccountBalanceWallet, Color(0xFF34D399)),
    PRODUCTIVITY("Productivity", Icons.Rounded.Workspaces, Color(0xFFFBBF24)),
    TOOLS("Tools & Web", Icons.Rounded.Build, Color(0xFF60A5FA)),
    SYSTEM("System Apps", Icons.Rounded.SettingsApplications, Color(0xFF94A3B8)),
}

data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: SmartCategory,
    val isSystemApp: Boolean = false,
    val firstInstallTime: Long = 0L,
) {
    val componentKey: String get() = "$packageName/$activityName"
}

enum class LauncherThemePreset(
    val title: String,
    val subtitle: String,
    val wallpaperId: String,
    val defaultIconShape: IconShapeStyle,
    val defaultIconFrame: IconFrameStyle,
    val defaultClockStyle: ClockStyle,
    val defaultDockStyle: DockStyle,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewBackground: Color,
) {
    NOVA_NEBULA(
        title = "Alium Nebula",
        subtitle = "Obsidian & Electric Cyan",
        wallpaperId = "wall_nebula",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFF00E5FF),
        previewSecondary = Color(0xFF8B5CF6),
        previewBackground = Color(0xFF0A0E17),
    ),
    PRISM_GOLD(
        title = "Prism Gold",
        subtitle = "Matte Slate & Champagne",
        wallpaperId = "wall_gold",
        defaultIconShape = IconShapeStyle.ROUNDED_SQUARE,
        defaultIconFrame = IconFrameStyle.DARK_BADGE,
        defaultClockStyle = ClockStyle.ANALOG_ORBIT,
        defaultDockStyle = DockStyle.FULL_FROSTED,
        previewPrimary = Color(0xFFF5C451),
        previewSecondary = Color(0xFFD97706),
        previewBackground = Color(0xFF111216),
    ),
    EMERALD_GLASS(
        title = "Emerald Glass",
        subtitle = "Deep Teal & Mint 3D",
        wallpaperId = "wall_emerald",
        defaultIconShape = IconShapeStyle.TEARDROP,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.MINIMAL_STACK,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFF34D399),
        previewSecondary = Color(0xFF10B981),
        previewBackground = Color(0xFF061B1A),
    ),
    SUNSET_CORAL(
        title = "Sunset Coral",
        subtitle = "Twilight Indigo & Amber",
        wallpaperId = "wall_coral",
        defaultIconShape = IconShapeStyle.CIRCLE,
        defaultIconFrame = IconFrameStyle.ORIGINAL,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.TRANSPARENT,
        previewPrimary = Color(0xFFFB7185),
        previewSecondary = Color(0xFFFBBF24),
        previewBackground = Color(0xFF161124),
    ),
    MINIMAL_LIGHT(
        title = "Minimal Pearl",
        subtitle = "Crisp Light & Cobalt",
        wallpaperId = "wall_arctic",
        defaultIconShape = IconShapeStyle.CIRCLE,
        defaultIconFrame = IconFrameStyle.ORIGINAL,
        defaultClockStyle = ClockStyle.COMPACT_PILL,
        defaultDockStyle = DockStyle.FULL_FROSTED,
        previewPrimary = Color(0xFF2563EB),
        previewSecondary = Color(0xFF0EA5E9),
        previewBackground = Color(0xFFF4F7FB),
    ),
    CYBER_PULSE(
        title = "Cyber Pulse",
        subtitle = "OLED Black & Neon Ring",
        wallpaperId = "wall_synthwave",
        defaultIconShape = IconShapeStyle.OCTAGON,
        defaultIconFrame = IconFrameStyle.NEON_RING,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.NEON_BORDER,
        previewPrimary = Color(0xFFEC4899),
        previewSecondary = Color(0xFF22D3EE),
        previewBackground = Color(0xFF05050A),
    ),
    OBSIDIAN_CRIMSON(
        title = "Obsidian Crimson",
        subtitle = "AMOLED Carbon & Neon Red",
        wallpaperId = "wall_crimson",
        defaultIconShape = IconShapeStyle.OCTAGON,
        defaultIconFrame = IconFrameStyle.NEON_RING,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.NEON_BORDER,
        previewPrimary = Color(0xFFFF3358),
        previewSecondary = Color(0xFFFF7A45),
        previewBackground = Color(0xFF090608),
    ),
    ROYAL_AMETHYST(
        title = "Royal Amethyst",
        subtitle = "Velvet Plum & Lavender",
        wallpaperId = "wall_amethyst",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.ANALOG_ORBIT,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFFC084FC),
        previewSecondary = Color(0xFFF472B6),
        previewBackground = Color(0xFF120B22),
    ),
    ARCTIC_FROST(
        title = "Arctic Frost",
        subtitle = "Glacial Blue & Frosted Ice",
        wallpaperId = "wall_arctic",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.COMPACT_PILL,
        defaultDockStyle = DockStyle.FULL_FROSTED,
        previewPrimary = Color(0xFF0284C7),
        previewSecondary = Color(0xFF14B8A6),
        previewBackground = Color(0xFFEEF6FF),
    ),
    SAKURA_GLOW(
        title = "Sakura Glow",
        subtitle = "Blush Rose & Warm Pearl",
        wallpaperId = "wall_sakura",
        defaultIconShape = IconShapeStyle.TEARDROP,
        defaultIconFrame = IconFrameStyle.ORIGINAL,
        defaultClockStyle = ClockStyle.MINIMAL_STACK,
        defaultDockStyle = DockStyle.FULL_FROSTED,
        previewPrimary = Color(0xFFE11D48),
        previewSecondary = Color(0xFFFB7185),
        previewBackground = Color(0xFFFFF5F7),
    ),
    NORDIC_FOREST(
        title = "Nordic Forest",
        subtitle = "Deep Pine & Warm Sage",
        wallpaperId = "wall_forest",
        defaultIconShape = IconShapeStyle.ROUNDED_SQUARE,
        defaultIconFrame = IconFrameStyle.DARK_BADGE,
        defaultClockStyle = ClockStyle.MINIMAL_STACK,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFF84CC16),
        previewSecondary = Color(0xFFFDE68A),
        previewBackground = Color(0xFF0B1610),
    ),
    SYNTHWAVE_84(
        title = "Synthwave '84",
        subtitle = "Retro Magenta & Horizon Gold",
        wallpaperId = "wall_synthwave",
        defaultIconShape = IconShapeStyle.ROUNDED_SQUARE,
        defaultIconFrame = IconFrameStyle.NEON_RING,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.NEON_BORDER,
        previewPrimary = Color(0xFFFF2E93),
        previewSecondary = Color(0xFFFFC857),
        previewBackground = Color(0xFF130826),
    ),
    NOTHING_MONO(
        title = "Monochrome Ink",
        subtitle = "Pure B&W Minimal Matrix",
        wallpaperId = "wall_mono",
        defaultIconShape = IconShapeStyle.CIRCLE,
        defaultIconFrame = IconFrameStyle.MONOCHROME_TINT,
        defaultClockStyle = ClockStyle.MINIMAL_STACK,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFFF8FAFC),
        previewSecondary = Color(0xFFA1A1AA),
        previewBackground = Color(0xFF080808),
    ),
    DESERT_SOLARIS(
        title = "Desert Solaris",
        subtitle = "Terracotta & Warm Amber",
        wallpaperId = "wall_solaris",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.DARK_BADGE,
        defaultClockStyle = ClockStyle.ANALOG_ORBIT,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFFF59E0B),
        previewSecondary = Color(0xFFEA580C),
        previewBackground = Color(0xFF1A100B),
    ),
    NOIR_SILK(
        title = "Noir Silk",
        subtitle = "Charcoal Waves & Mint",
        wallpaperId = "wall_noir_silk",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.DARK_BADGE,
        defaultClockStyle = ClockStyle.MINIMAL_STACK,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFFF4F6F8),
        previewSecondary = Color(0xFF22C55E),
        previewBackground = Color(0xFF0D0E12),
    ),
    SMOKED_GLASS(
        title = "Smoked Glass",
        subtitle = "Frosted Slate & Warm Sun",
        wallpaperId = "wall_smoked_glass",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.FULL_FROSTED,
        previewPrimary = Color(0xFFE7E5E4),
        previewSecondary = Color(0xFFF59E0B),
        previewBackground = Color(0xFF191A1D),
    ),
    GRAPHITE_NOIR(
        title = "Graphite Noir",
        subtitle = "Carbon Silk & Ruby",
        wallpaperId = "wall_graphite_noir",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.DARK_BADGE,
        defaultClockStyle = ClockStyle.COMPACT_PILL,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFFE4E4E7),
        previewSecondary = Color(0xFFDC2626),
        previewBackground = Color(0xFF0B0C0E),
    ),
    DIY_CUSTOM(
        title = "My DIY Theme",
        subtitle = "Custom colors & gradient studio",
        wallpaperId = "wall_nebula",
        defaultIconShape = IconShapeStyle.SQUIRCLE,
        defaultIconFrame = IconFrameStyle.GLASS_FRAME,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.GLASS_PILL,
        previewPrimary = Color(0xFF38BDF8),
        previewSecondary = Color(0xFFA855F7),
        previewBackground = Color(0xFF0B1120),
    ),
}

data class DiyThemeConfig(
    val themeName: String = "My Nova Style",
    val primaryColorHex: Long = 0xFF38BDF8,
    val secondaryColorHex: Long = 0xFFA855F7,
    val isDark: Boolean = true,
    val useCustomGradientWallpaper: Boolean = false,
    val gradientStyleIndex: Int = 0,
)

enum class LauncherFontStyle(val title: String) {
    OUTFIT_MODERN("Outfit Modern"),
    JAKARTA_CLEAN("Jakarta Clean"),
    CLASSIC_SANS("Classic Sans"),
    MONOSPACE_TECH("Tech Mono"),
}

enum class LabelColorMode(val title: String, val color: Color?) {
    PURE_WHITE("White", Color.White),
    THEME_ACCENT("Theme Accent", null),
    WARM_GOLD("Gold", Color(0xFFF5C451)),
    NEON_CYAN("Cyan", Color(0xFF22D3EE)),
    SOFT_DARK("Dark Ink", Color(0xFF0F172A)),
}

enum class FolderStyle(val title: String) {
    FROSTED_GLASS("Frosted Glass"),
    ACCENT_TINT("Theme Tint"),
    DARK_MATTE("Matte Slate"),
    MINIMAL_OUTLINE("Minimal Outline"),
}

enum class VaultLockMode(val title: String) {
    PIN_4_DIGIT("4-Digit PIN"),
    PATTERN_3X3("3x3 Pattern"),
}

enum class NotificationBadgeStyle(val title: String) {
    NUMERIC_PILL("Count (1..99+)"),
    MINIMAL_DOT("Minimal Dot"),
    DYNAMIC_COLOR_DOT("Accent Dot"),
}

data class BuiltInWallpaper(
    val id: String,
    val title: String,
    @DrawableRes val resId: Int,
    val gradientColors: List<Color>? = null,
)

val BUILT_IN_WALLPAPERS = listOf(
    BuiltInWallpaper("wall_nebula", "Nova Nebula", R.drawable.img_wall_nova_nebula_1797277777607),
    BuiltInWallpaper("wall_gold", "Prism Gold", R.drawable.img_wall_prism_gold_1797277774358),
    BuiltInWallpaper("wall_emerald", "Emerald Glass", R.drawable.img_wall_emerald_glass_1797277778755),
    BuiltInWallpaper("wall_coral", "Sunset Coral", R.drawable.img_wall_sunset_coral_1797277775715),
    BuiltInWallpaper(
        "wall_crimson",
        "Obsidian Crimson",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFF090608), Color(0xFF3E0B1B), Color(0xFF9E1938), Color(0xFF090608)),
    ),
    BuiltInWallpaper(
        "wall_amethyst",
        "Royal Amethyst",
        R.drawable.img_wall_sunset_coral_1797277775715,
        gradientColors = listOf(Color(0xFF120B22), Color(0xFF3B1B6E), Color(0xFF7E22CE), Color(0xFF120B22)),
    ),
    BuiltInWallpaper(
        "wall_arctic",
        "Arctic Frost",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFFDBEAFE), Color(0xFFBAE6FD), Color(0xFF99F6E4), Color(0xFFF0F9FF)),
    ),
    BuiltInWallpaper(
        "wall_sakura",
        "Sakura Glow",
        R.drawable.img_wall_sunset_coral_1797277775715,
        gradientColors = listOf(Color(0xFFFFE4E6), Color(0xFFFECDD3), Color(0xFFFDE68A), Color(0xFFFFF1F2)),
    ),
    BuiltInWallpaper(
        "wall_forest",
        "Nordic Forest",
        R.drawable.img_wall_emerald_glass_1797277778755,
        gradientColors = listOf(Color(0xFF0B1610), Color(0xFF163825), Color(0xFF2B5B34), Color(0xFF0B1610)),
    ),
    BuiltInWallpaper(
        "wall_synthwave",
        "Synthwave '84",
        R.drawable.img_wall_sunset_coral_1797277775715,
        gradientColors = listOf(Color(0xFF130826), Color(0xFF581C87), Color(0xFFDB2777), Color(0xFF090514)),
    ),
    BuiltInWallpaper(
        "wall_mono",
        "Monochrome Ink",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFF050505), Color(0xFF1A1A1A), Color(0xFF27272A), Color(0xFF050505)),
    ),
    BuiltInWallpaper(
        "wall_solaris",
        "Desert Solaris",
        R.drawable.img_wall_prism_gold_1797277774358,
        gradientColors = listOf(Color(0xFF1A100B), Color(0xFF5C2811), Color(0xFFB45309), Color(0xFF1A100B)),
    ),
    BuiltInWallpaper(
        "wall_noir_silk",
        "Noir Silk",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFF0A0B0E), Color(0xFF1E2128), Color(0xFF2E323A), Color(0xFF0A0B0E)),
    ),
    BuiltInWallpaper(
        "wall_smoked_glass",
        "Smoked Glass",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFF161719), Color(0xFF33353B), Color(0xFF494B52), Color(0xFF17181B)),
    ),
    BuiltInWallpaper(
        "wall_graphite_noir",
        "Graphite Noir",
        R.drawable.img_wall_nova_nebula_1797277777607,
        gradientColors = listOf(Color(0xFF07080A), Color(0xFF202329), Color(0xFF363A43), Color(0xFF090A0D)),
    ),
)

enum class IconShapeStyle(val title: String) {
    NATIVE("Native"),
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    TEARDROP("Teardrop"),
    OCTAGON("Octagon"),
}

enum class IconFrameStyle(val title: String) {
    ORIGINAL("Original"),
    GLASS_FRAME("Glass Frame"),
    NEON_RING("Neon Ring"),
    DARK_BADGE("Dark Slate"),
    MONOCHROME_TINT("Theme Tint"),
}

enum class TransitionEffect(val title: String, val subtitle: String) {
    CLASSIC("Classic Slide", "Smooth horizontal glide"),
    CUBE_3D("3D Cube", "Perspective 3D box rotation"),
    CAROUSEL_3D("3D Carousel", "Tilted panoramic fan"),
    DEPTH_STACK("Depth Stack", "Layered card zoom"),
    ZOOM_FADE("Zoom & Fade", "Dynamic scale crossfade"),
    ACCORDION("Accordion", "Hinged fold transition"),
    CARD_FLIP("Card Flip", "Silky 3D card turn"),
}

enum class ClockStyle(val title: String) {
    NOVA_DIGITAL("Nova Digital"),
    MINIMAL_STACK("Minimal Stack"),
    ANALOG_ORBIT("Analog Orbit"),
    COMPACT_PILL("Compact Pill"),
}

enum class DockStyle(val title: String) {
    GLASS_PILL("Glass Pill"),
    FULL_FROSTED("Frosted Bar"),
    TRANSPARENT("Transparent"),
    NEON_BORDER("Neon Edge"),
}

enum class DrawerLayoutMode(val title: String) {
    VERTICAL_GRID("Vertical A-Z"),
    PAGED_3D("Paged 3D"),
    SMART_FOLDERS("Smart Folders"),
}

enum class GestureAction(val title: String) {
    NONE("None"),
    OPEN_DRAWER("Open App Drawer"),
    QUICK_SEARCH("Quick App & Web Search"),
    EXPAND_NOTIFICATIONS("Expand Notifications"),
    OPEN_CONTROL_CENTER("Open Control Center"),
    OPEN_HIDDEN_VAULT("Open Hidden Apps Vault"),
    OPEN_THEMES("Open Themes & Icons"),
    OPEN_SETTINGS("Open Alium Settings"),
    OPEN_EDIT_MODE("Home Screen Edit Menu"),
    LOCK_SCREEN("Lock Screen (Accessibility)"),
    OPEN_STORAGE_INSPECTOR("Storage & Apps Inspector"),
}

enum class BuiltInWidgetType(val title: String, val subtitle: String) {
    CLOCK_WEATHER("Clock & Live Weather", "Time, date & forecast"),
    SEARCH_BAR("Alium Quick Search", "Apps, contacts, settings & math"),
    DEVICE_STATS("System Status Card", "Live battery, storage & memory"),
    QUICK_TOGGLES("Quick Control Bar", "Torch, Wi-Fi, Bluetooth & Sound"),
}

sealed interface DesktopItem {
    val id: String
    val pageIndex: Int

    data class AppShortcut(
        override val id: String,
        override val pageIndex: Int,
        val packageName: String,
        val activityName: String,
        val customLabel: String? = null,
        val slotIndex: Int = -1,
    ) : DesktopItem

    data class AppFolder(
        override val id: String,
        override val pageIndex: Int,
        val name: String,
        val appComponentKeys: List<String>,
        val slotIndex: Int = -1,
    ) : DesktopItem

    data class BuiltInWidget(
        override val id: String,
        override val pageIndex: Int,
        val widgetType: BuiltInWidgetType,
    ) : DesktopItem

    data class SystemWidget(
        override val id: String,
        override val pageIndex: Int,
        val appWidgetId: Int,
        val label: String,
        val minHeightDp: Int = 140,
    ) : DesktopItem
}

data class LauncherSettings(
    val themePreset: LauncherThemePreset = LauncherThemePreset.NOVA_NEBULA,
    val diyTheme: DiyThemeConfig = DiyThemeConfig(),
    val wallpaperId: String = "wall_nebula",
    val customWallpaperUri: String? = null,
    val wallpaperDim: Float = 0.18f,
    val desktopColumns: Int = 4,
    val iconSizeDp: Int = 56,
    val labelSizeSp: Int = 12,
    val labelColorMode: LabelColorMode = LabelColorMode.PURE_WHITE,
    val fontStyle: LauncherFontStyle = LauncherFontStyle.OUTFIT_MODERN,
    val folderStyle: FolderStyle = FolderStyle.FROSTED_GLASS,
    val folderColumns: Int = 3,
    val showDesktopLabels: Boolean = true,
    val showSearchBarOnDesktop: Boolean = true,
    val showClockWidgetOnDesktop: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.NOVA_DIGITAL,
    val desktopTransition: TransitionEffect = TransitionEffect.CUBE_3D,
    val drawerTransition: TransitionEffect = TransitionEffect.DEPTH_STACK,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.VERTICAL_GRID,
    val drawerColumns: Int = 4,
    val showFrequentInDrawer: Boolean = true,
    val drawerTransparency: Float = 0.88f,
    val autoOpenDrawerSearch: Boolean = false,
    val dockEnabled: Boolean = true,
    val dockSlotCount: Int = 5,
    val dockPagesCount: Int = 1,
    val dockStyle: DockStyle = DockStyle.GLASS_PILL,
    val showDockLabels: Boolean = false,
    val dockSwipeUpShortcuts: Map<String, String> = emptyMap(),
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val iconFrame: IconFrameStyle = IconFrameStyle.GLASS_FRAME,
    val selectedIconPackPackage: String? = null,
    val perAppCustomIcons: Map<String, String> = emptyMap(),
    val showNotificationDots: Boolean = true,
    val notificationBadgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.NUMERIC_PILL,
    val swipeUpAction: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeDownAction: GestureAction = GestureAction.EXPAND_NOTIFICATIONS,
    val doubleTapAction: GestureAction = GestureAction.QUICK_SEARCH,
    val twoFingerSpreadAction: GestureAction = GestureAction.OPEN_HIDDEN_VAULT,
    val minusOneEnabled: Boolean = true,
    val weatherCity: String = "Lahore",
    val useFahrenheit: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val vaultLockMode: VaultLockMode = VaultLockMode.PIN_4_DIGIT,
    val vaultPinHash: String? = null,
    val vaultPinSalt: String? = null,
    val vaultPatternHash: String? = null,
    val vaultPatternSalt: String? = null,
    val biometricVaultEnabled: Boolean = true,
    val desktopPageCount: Int = 2,
    val infiniteDesktopLoop: Boolean = false,
    val defaultHomePageIndex: Int = 0,
    val onboardingCompleted: Boolean = false,
    val quickHubNote: String = "",
    val seenPackages: Set<String> = emptySet(),
)

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val themedCount: Int = 0,
    val hasMasking: Boolean = false,
)

data class WeatherInfo(
    val city: String,
    val tempCelsius: Int? = null,
    val highCelsius: Int? = null,
    val lowCelsius: Int? = null,
    val conditionLabel: String,
    val weatherCode: Int = -1,
    val isLive: Boolean = false,
    val timestampMillis: Long = 0L,
)

fun mergeWeatherWithCache(
    fetched: WeatherInfo,
    cached: WeatherInfo?,
    @Suppress("UNUSED_PARAMETER") requestedCity: String,
): WeatherInfo {
    if (fetched.isLive && fetched.tempCelsius != null) {
        return fetched
    }
    if (cached != null && cached.tempCelsius != null) {
        val baseCondition = cached.conditionLabel.removeSuffix(" (Offline)").ifBlank { "Saved" }
        return cached.copy(
            isLive = false,
            conditionLabel = "$baseCondition (Offline)",
        )
    }
    return fetched
}

data class DeviceTelemetry(
    val batteryPercent: Int? = null,
    val isCharging: Boolean = false,
    val usedStorageGb: Float = 0f,
    val totalStorageGb: Float = 0f,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 0f,
)

data class ContactEntry(
    val id: String,
    val name: String,
    val phoneNumber: String,
)

data class SystemSettingShortcut(
    val title: String,
    val keywords: String,
    val action: String,
)

data class AppStorageInfo(
    val packageName: String,
    val label: String,
    val totalBytes: Long,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    val activityName: String = "",
    val isSystemApp: Boolean = false,
)

enum class StorageSortMode(val title: String) {
    LARGEST("Largest"),
    MOST_CACHE("Most Cache"),
    NAME_ASC("A-Z"),
}

data class StorageOverviewSummary(
    val appCount: Int,
    val totalAppsFootprintBytes: Long,
    val totalAppBytes: Long,
    val totalDataBytes: Long,
    val totalCacheBytes: Long,
    val freeStorageGb: Float,
)

fun computeStorageOverviewSummary(
    apps: List<AppStorageInfo>,
    totalStorageGb: Float,
    usedStorageGb: Float,
): StorageOverviewSummary {
    var codeSum = 0L
    var dataSum = 0L
    var cacheSum = 0L
    var totalSum = 0L
    for (item in apps) {
        codeSum += item.appBytes.coerceAtLeast(0L)
        dataSum += item.dataBytes.coerceAtLeast(0L)
        cacheSum += item.cacheBytes.coerceAtLeast(0L)
        totalSum += item.totalBytes.coerceAtLeast(0L)
    }
    val freeGb = (totalStorageGb - usedStorageGb).coerceAtLeast(0f)
    return StorageOverviewSummary(
        appCount = apps.size,
        totalAppsFootprintBytes = totalSum,
        totalAppBytes = codeSum,
        totalDataBytes = dataSum,
        totalCacheBytes = cacheSum,
        freeStorageGb = freeGb,
    )
}

fun filterAndSortStorageApps(
    apps: List<AppStorageInfo>,
    query: String,
    sortMode: StorageSortMode,
    hideSystemApps: Boolean,
): List<AppStorageInfo> {
    val q = query.trim().lowercase()
    val filtered = apps.filter { item ->
        (!hideSystemApps || !item.isSystemApp) &&
            (q.isEmpty() || item.label.lowercase().contains(q) || item.packageName.lowercase().contains(q))
    }
    return when (sortMode) {
        StorageSortMode.LARGEST -> filtered.sortedByDescending { it.totalBytes }
        StorageSortMode.MOST_CACHE -> filtered.sortedWith(
            compareByDescending<AppStorageInfo> { it.cacheBytes }.thenByDescending { it.totalBytes },
        )
        StorageSortMode.NAME_ASC -> filtered.sortedBy { it.label.lowercase() }
    }
}

data class SystemWidgetProviderInfo(
    val providerComponent: android.content.ComponentName,
    val label: String,
    val packageName: String,
    val minHeightDp: Int,
)

data class NotificationDigestItem(
    val packageName: String,
    val title: String,
    val text: String,
    val count: Int,
)

data class AppQuickShortcutInfo(
    val id: String,
    val packageName: String,
    val shortLabel: String,
)

const val NEW_BADGE_WINDOW_MS: Long = 48L * 3600L * 1000L

fun isNewInstallActive(
    packageName: String,
    seenPackages: Set<String>,
    firstInstallTime: Long,
    nowMillis: Long,
): Boolean {
    if (packageName in seenPackages || firstInstallTime <= 0L) return false
    val ageMs = nowMillis - firstInstallTime
    return ageMs in 0L until NEW_BADGE_WINDOW_MS
}

fun nextNewBadgeExpiryMillis(
    apps: List<InstalledAppInfo>,
    seenPackages: Set<String>,
    nowMillis: Long,
): Long? {
    var nearestExpiry: Long? = null
    for (app in apps) {
        if (app.packageName in seenPackages || app.firstInstallTime <= 0L) continue
        val expiry = app.firstInstallTime + NEW_BADGE_WINDOW_MS
        if (expiry > nowMillis && (nearestExpiry == null || expiry < nearestExpiry)) {
            nearestExpiry = expiry
        }
    }
    return nearestExpiry
}
