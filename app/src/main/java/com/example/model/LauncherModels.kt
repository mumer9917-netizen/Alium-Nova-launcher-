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
        wallpaperId = "wall_nebula",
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
        wallpaperId = "wall_nebula",
        defaultIconShape = IconShapeStyle.OCTAGON,
        defaultIconFrame = IconFrameStyle.NEON_RING,
        defaultClockStyle = ClockStyle.NOVA_DIGITAL,
        defaultDockStyle = DockStyle.NEON_BORDER,
        previewPrimary = Color(0xFFEC4899),
        previewSecondary = Color(0xFF22D3EE),
        previewBackground = Color(0xFF05050A),
    ),
    DIY_CUSTOM(
        title = "My DIY Theme",
        subtitle = "Custom colors & layout",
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
)

enum class LiveWallpaperEffect(val title: String, val subtitle: String) {
    NONE("Static Wallpaper", "Use HD or gallery photo"),
    STARFIELD_PARALLAX("Cosmic Starfield", "Interactive stars & tilt parallax"),
    NEON_PARTICLES("Neon Constellation", "Floating linked nodes & touch ripples"),
    AURORA_WAVES("Aurora Silk", "Flowing luminous gradient waves"),
    CYBER_GRID("Cyber Horizon", "3D scrolling neon perspective grid"),
}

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

data class BuiltInWallpaper(
    val id: String,
    val title: String,
    @DrawableRes val resId: Int,
)

val BUILT_IN_WALLPAPERS = listOf(
    BuiltInWallpaper("wall_nebula", "Nova Nebula", R.drawable.img_wall_nova_nebula_1797277777607),
    BuiltInWallpaper("wall_gold", "Prism Gold", R.drawable.img_wall_prism_gold_1797277774358),
    BuiltInWallpaper("wall_emerald", "Emerald Glass", R.drawable.img_wall_emerald_glass_1797277778755),
    BuiltInWallpaper("wall_coral", "Sunset Coral", R.drawable.img_wall_sunset_coral_1797277775715),
)

enum class IconShapeStyle(val title: String) {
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
    ) : DesktopItem

    data class AppFolder(
        override val id: String,
        override val pageIndex: Int,
        val name: String,
        val appComponentKeys: List<String>,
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
    val liveWallpaperEffect: LiveWallpaperEffect = LiveWallpaperEffect.NONE,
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
    val dockEnabled: Boolean = true,
    val dockSlotCount: Int = 5,
    val dockStyle: DockStyle = DockStyle.GLASS_PILL,
    val showDockLabels: Boolean = false,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val iconFrame: IconFrameStyle = IconFrameStyle.GLASS_FRAME,
    val selectedIconPackPackage: String? = null,
    val showNotificationDots: Boolean = true,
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
    val vaultPatternHash: String? = null,
    val biometricVaultEnabled: Boolean = true,
    val desktopPageCount: Int = 2,
)

data class IconPackInfo(
    val packageName: String,
    val label: String,
)

data class WeatherInfo(
    val city: String,
    val tempCelsius: Int,
    val highCelsius: Int,
    val lowCelsius: Int,
    val conditionLabel: String,
    val weatherCode: Int,
    val isLive: Boolean,
)

data class DeviceTelemetry(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = false,
    val usedStorageGb: Float = 42.0f,
    val totalStorageGb: Float = 128.0f,
    val usedRamGb: Float = 3.2f,
    val totalRamGb: Float = 8.0f,
)

data class NewsHeadline(
    val title: String,
    val source: String,
    val url: String,
    val publishedAt: String,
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
)

data class SystemWidgetProviderInfo(
    val providerComponent: android.content.ComponentName,
    val label: String,
    val packageName: String,
    val minHeightDp: Int,
)
