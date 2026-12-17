package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.DiyThemeConfig
import com.example.model.FolderStyle
import com.example.model.IconFrameStyle
import com.example.model.IconPackInfo
import com.example.model.IconShapeStyle
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.NotificationBadgeStyle
import com.example.ui.components.AppIconTile
import com.example.ui.components.IconPackBrowserSheet
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.components.iconShapeFor
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherUiState

@Composable
fun ThemesAndIconsScreen(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    loadPackOwnIcon: suspend (String) -> ImageBitmap? = { null },
    loadIconPackPreviews: suspend (String) -> List<ImageBitmap> = { emptyList() },
    loadIconPackDrawableNames: suspend (String) -> List<String> = { emptyList() },
    loadIconPackDrawableBitmap: suspend (String, String) -> ImageBitmap? = { _, _ -> null },
    onBack: () -> Unit,
    onRefreshIconPacks: () -> Unit = {},
    onApplyTheme: (LauncherThemePreset) -> Unit,
    onSaveDiyTheme: (DiyThemeConfig) -> Unit,
    onSelectBuiltInWallpaper: (String) -> Unit,
    onSelectCustomWallpaperUri: (android.net.Uri) -> Unit,
    onApplyWallpaperToSystem: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSelectIconPack: (String?) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var browsingPack by remember { mutableStateOf<IconPackInfo?>(null) }
    val tokens = LocalAliumTokens.current
    val settings = state.settings

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onSelectCustomWallpaperUri(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("themes_and_icons_screen"),
    ) {
        // Refined Liquid Glass Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                contentDescription = "Back",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                tint = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Theme & Icon Studio",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${LauncherThemePreset.entries.size} presets • ${state.iconPacks.size} icon packs",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            LiquidGlassIconButton(
                onClick = onRefreshIconPacks,
                contentDescription = "Refresh icon packs",
                icon = Icons.Rounded.Refresh,
                tint = tokens.accentPrimary,
            )
        }

        // Modern Floating Pill Segmented Switcher
        StudioSegmentedTabs(
            selectedIndex = selectedTab,
            onSelectTab = { selectedTab = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
        )

        when (selectedTab) {
            0 -> ThemesPresetGalleryTab(
                settings = settings,
                onApplyTheme = onApplyTheme,
                onOpenDiyTab = { selectedTab = 3 },
            )

            1 -> IconStudioTab(
                state = state,
                loadIcon = loadIcon,
                getCachedIcon = getCachedIcon,
                loadPackOwnIcon = loadPackOwnIcon,
                loadIconPackPreviews = loadIconPackPreviews,
                onSelectIconPack = onSelectIconPack,
                onBrowsePack = { browsingPack = it },
                onRefreshPacks = onRefreshIconPacks,
                onUpdateSettings = onUpdateSettings,
            )

            2 -> WallpapersStudioTab(
                settings = settings,
                onPickGallery = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onSelectBuiltInWallpaper = onSelectBuiltInWallpaper,
                onApplyWallpaperToSystem = onApplyWallpaperToSystem,
                onUpdateSettings = onUpdateSettings,
            )

            3 -> DiyThemeStudioTab(
                settings = settings,
                onSaveDiyTheme = onSaveDiyTheme,
                onUpdateSettings = onUpdateSettings,
            )
        }
    }

    browsingPack?.let { pack ->
        IconPackBrowserSheet(
            pack = pack,
            isActive = settings.selectedIconPackPackage == pack.packageName,
            loadIconPackDrawableNames = loadIconPackDrawableNames,
            loadIconPackDrawableBitmap = loadIconPackDrawableBitmap,
            onApplyPack = { onSelectIconPack(pack.packageName) },
            onDismiss = { browsingPack = null },
        )
    }
}

@Composable
private fun StudioSegmentedTabs(
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        Triple(0, "Themes", Icons.Rounded.Palette),
        Triple(1, "Icons", Icons.Rounded.Style),
        Triple(2, "Walls", Icons.Rounded.Wallpaper),
        Triple(3, "DIY", Icons.Rounded.Brush),
    )

    Row(
        modifier = modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(20.dp),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                elevation = 6.dp,
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { (idx, label, icon) ->
            LiquidGlassChip(
                label = label,
                selected = selectedIndex == idx,
                icon = icon,
                iconSize = 14.dp,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                onClick = { onSelectTab(idx) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemesPresetGalleryTab(
    settings: LauncherSettings,
    onApplyTheme: (LauncherThemePreset) -> Unit,
    onOpenDiyTab: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val activePreset = settings.themePreset
    val activeTitle = if (activePreset == LauncherThemePreset.DIY_CUSTOM) {
        settings.diyTheme.themeName
    } else {
        activePreset.title
    }
    val activeWall = BUILT_IN_WALLPAPERS.firstOrNull { it.id == activePreset.wallpaperId }
        ?: BUILT_IN_WALLPAPERS.first()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Spotlight Active Theme Banner Card
        item(span = { GridItemSpan(2) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 144.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.2.dp, tokens.glassBorder, RoundedCornerShape(24.dp)),
            ) {
                if (activePreset == LauncherThemePreset.DIY_CUSTOM) {
                    ProceduralWallpaperCanvas(
                        colors = listOf(
                            Color(settings.diyTheme.primaryColorHex),
                            Color(settings.diyTheme.secondaryColorHex),
                            if (settings.diyTheme.isDark) Color(0xFF0A0E17) else Color(0xFFF4F7FB),
                        ),
                        styleIndex = settings.diyTheme.gradientStyleIndex,
                    )
                } else if (activeWall.gradientColors != null) {
                    ProceduralWallpaperCanvas(colors = activeWall.gradientColors)
                } else {
                    Image(
                        painter = painterResource(id = activeWall.resId),
                        contentDescription = activeTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.78f),
                                    Color.Black.copy(alpha = 0.42f),
                                ),
                            ),
                        ),
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.accentPrimary.copy(alpha = 0.24f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "ACTIVE THEME",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = tokens.accentPrimary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = activeTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activePreset.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentPrimary)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(tokens.accentSecondary)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                            )
                        }
                        LiquidGlassPillButton(
                            text = "DIY Studio",
                            icon = Icons.Rounded.Brush,
                            variant = LiquidGlassVariant.CLEAR_GLASS,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = onOpenDiyTab,
                        )
                    }
                }
            }
        }

        items(LauncherThemePreset.entries, key = { it.name }) { preset ->
            val active = settings.themePreset == preset
            val builtInWall = BUILT_IN_WALLPAPERS.firstOrNull { it.id == preset.wallpaperId }
                ?: BUILT_IN_WALLPAPERS.first()
            val title = if (preset == LauncherThemePreset.DIY_CUSTOM) settings.diyTheme.themeName else preset.title
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                variant = if (active) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                elevation = if (active) 10.dp else 5.dp,
                contentPadding = PaddingValues(10.dp),
                onClick = {
                    if (preset == LauncherThemePreset.DIY_CUSTOM) onOpenDiyTab()
                    else onApplyTheme(preset)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_card_${preset.name}"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    if (preset == LauncherThemePreset.DIY_CUSTOM) {
                        ProceduralWallpaperCanvas(
                            colors = listOf(
                                Color(settings.diyTheme.primaryColorHex),
                                Color(settings.diyTheme.secondaryColorHex),
                                if (settings.diyTheme.isDark) Color(0xFF0A0E17) else Color(0xFFF4F7FB),
                            ),
                            styleIndex = settings.diyTheme.gradientStyleIndex,
                        )
                    } else if (builtInWall.gradientColors != null) {
                        ProceduralWallpaperCanvas(colors = builtInWall.gradientColors)
                    } else {
                        Image(
                            painter = painterResource(id = builtInWall.resId),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, preset.previewBackground.copy(alpha = 0.85f)),
                                ),
                            ),
                    )

                    // Mini Widget & Dock Hint for visual craftsmanship
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.38f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "09:41",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val pColor = if (preset == LauncherThemePreset.DIY_CUSTOM) Color(settings.diyTheme.primaryColorHex) else preset.previewPrimary
                        val sColor = if (preset == LauncherThemePreset.DIY_CUSTOM) Color(settings.diyTheme.secondaryColorHex) else preset.previewSecondary
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(pColor)
                                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(sColor)
                                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                        )
                    }

                    if (active) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(tokens.accentPrimary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Active theme",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun IconStudioTab(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    loadPackOwnIcon: suspend (String) -> ImageBitmap?,
    loadIconPackPreviews: suspend (String) -> List<ImageBitmap>,
    onSelectIconPack: (String?) -> Unit,
    onBrowsePack: (IconPackInfo) -> Unit,
    onRefreshPacks: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val settings = state.settings
    val activePack = state.iconPacks.firstOrNull { it.packageName == settings.selectedIconPackPackage }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // 1. Live Preview Stage on Wallpaper Canvas
        item {
            val currentWall = BUILT_IN_WALLPAPERS.firstOrNull { it.id == settings.wallpaperId }
                ?: BUILT_IN_WALLPAPERS.first()
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                elevation = 8.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Live Icon Stage",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Box(
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                variant = LiquidGlassVariant.ACCENT_TINT,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = activePack?.label ?: "System Default",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
                ) {
                    if (currentWall.gradientColors != null) {
                        ProceduralWallpaperCanvas(colors = currentWall.gradientColors)
                    } else {
                        Image(
                            painter = painterResource(id = currentWall.resId),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.34f)),
                    )
                    val previewApps = state.visibleApps.take(4)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        previewApps.forEachIndexed { idx, app ->
                            val previewUnread = (state.unreadBadgeCounts[app.packageName] ?: 0)
                                .let { if (it > 0) it else if (idx == 0) 14 else if (idx == 1) 128 else 0 }
                            AppIconTile(
                                app = app,
                                iconSize = settings.iconSizeDp.dp,
                                shapeStyle = settings.iconShape,
                                frameStyle = settings.iconFrame,
                                showLabel = settings.showDesktopLabels,
                                showNotificationDot = settings.showNotificationDots,
                                badgeStyle = settings.notificationBadgeStyle,
                                unreadCount = previewUnread,
                                labelSizeSp = settings.labelSizeSp,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onClick = {},
                                onLongClick = {},
                                labelColor = settings.labelColorMode.color ?: tokens.accentPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat((4 - previewApps.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${settings.iconShape.title} • ${settings.iconFrame.title} • ${settings.iconSizeDp}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 2. 3rd-Party Icon Packs (Alium Icons & Universal Packs)
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(26.dp),
                elevation = 8.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3rd-Party Icon Packs",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = "Supports Alium Icons, ADW, Nova & appfilter.xml",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        LiquidGlassIconButton(
                            onClick = onRefreshPacks,
                            contentDescription = "Rescan icon packs",
                            icon = Icons.Rounded.Refresh,
                            visualSize = 38.dp,
                            tint = tokens.accentPrimary,
                        )
                    }

                    // System Default Pack Option
                    val isDefaultSelected = settings.selectedIconPackPackage == null
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        variant = if (isDefaultSelected) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                        elevation = if (isDefaultSelected) 6.dp else 3.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = { onSelectIconPack(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .liquidGlassSurface(
                                            shape = RoundedCornerShape(12.dp),
                                            variant = LiquidGlassVariant.ACCENT_TINT,
                                            elevation = 2.dp,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Apps,
                                        contentDescription = null,
                                        tint = tokens.accentPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "System Default Icons",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Original device app icons",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isDefaultSelected) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .liquidGlassSurface(
                                            shape = RoundedCornerShape(50),
                                            variant = LiquidGlassVariant.PRIMARY,
                                            elevation = 4.dp,
                                        )
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                    }

                if (state.iconPacks.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "No external icon packs found yet",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Text(
                            text = "Install Alium Icons or any icon pack with appfilter.xml (com.alium.launcher.THEME, org.adw.launcher.THEMES, or com.novalauncher.THEME) and tap Refresh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    state.iconPacks.forEach { pack ->
                        IconPackStudioCard(
                            pack = pack,
                            isSelected = settings.selectedIconPackPackage == pack.packageName,
                            loadPackOwnIcon = loadPackOwnIcon,
                            loadIconPackPreviews = loadIconPackPreviews,
                            onApply = { onSelectIconPack(pack.packageName) },
                            onBrowse = { onBrowsePack(pack) },
                        )
                    }
                }
                }
            }
        }

        // 3. Icon Shape Card
        item {
            StudioSectionCard(title = "Icon Shape", subtitle = "Tip: Use Native for custom-shaped 3rd-party icons") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(IconShapeStyle.entries) { shapeStyle ->
                        val selected = settings.iconShape == shapeStyle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(78.dp)
                                .heightIn(min = 84.dp)
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    variant = if (selected) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                                    elevation = if (selected) 6.dp else 3.dp,
                                    borderWidth = if (selected) 1.4.dp else 1.dp,
                                )
                                .clickable { onUpdateSettings { it.copy(iconShape = shapeStyle) } }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            val boxShape = if (shapeStyle == IconShapeStyle.NATIVE) {
                                RoundedCornerShape(10.dp)
                            } else {
                                iconShapeFor(shapeStyle)
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(boxShape)
                                    .background(tokens.accentPrimary.copy(alpha = 0.30f))
                                    .border(1.5.dp, tokens.accentPrimary, boxShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (shapeStyle == IconShapeStyle.NATIVE) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = tokens.accentPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = shapeStyle.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // 4. Icon Frame & Badge Style
        item {
            StudioSectionCard(title = "Icon Frame & Finish") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(IconFrameStyle.entries) { frame ->
                        StudioSelectablePill(
                            label = frame.title,
                            selected = settings.iconFrame == frame,
                            onClick = { onUpdateSettings { it.copy(iconFrame = frame) } },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Notification Badge Style",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(NotificationBadgeStyle.entries) { style ->
                        StudioSelectablePill(
                            label = style.title,
                            selected = settings.notificationBadgeStyle == style,
                            onClick = { onUpdateSettings { it.copy(notificationBadgeStyle = style) } },
                        )
                    }
                }
            }
        }

        // 5. Icon Size & Typography Scale
        item {
            StudioSectionCard(title = "Icon & Label Sizing") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Icon Size", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${settings.iconSizeDp} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                    )
                }
                Slider(
                    value = settings.iconSizeDp.toFloat(),
                    onValueChange = { value -> onUpdateSettings { it.copy(iconSizeDp = value.toInt()) } },
                    valueRange = 44f..68f,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("App Label Text Size", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${settings.labelSizeSp} sp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                    )
                }
                Slider(
                    value = settings.labelSizeSp.toFloat(),
                    onValueChange = { value -> onUpdateSettings { it.copy(labelSizeSp = value.toInt()) } },
                    valueRange = 10f..16f,
                )
            }
        }
    }
}

@Composable
private fun IconPackStudioCard(
    pack: IconPackInfo,
    isSelected: Boolean,
    loadPackOwnIcon: suspend (String) -> ImageBitmap?,
    loadIconPackPreviews: suspend (String) -> List<ImageBitmap>,
    onApply: () -> Unit,
    onBrowse: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    var ownIcon by remember(pack.packageName) { mutableStateOf<ImageBitmap?>(null) }
    var previews by remember(pack.packageName) { mutableStateOf<List<ImageBitmap>>(emptyList()) }

    LaunchedEffect(pack.packageName) {
        ownIcon = loadPackOwnIcon(pack.packageName)
        previews = loadIconPackPreviews(pack.packageName)
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        variant = if (isSelected) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
        elevation = if (isSelected) 7.dp else 4.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onApply,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            variant = LiquidGlassVariant.CLEAR_GLASS,
                            elevation = 3.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ownIcon != null) {
                        Image(
                            bitmap = ownIcon!!,
                            contentDescription = pack.label,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                        )
                    } else {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = pack.label,
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pack.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            if (pack.themedCount > 0) append("${pack.themedCount} icons")
                            else append("Icon Pack")
                            if (pack.hasMasking) append(" • Masking")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassIconButton(
                    onClick = onBrowse,
                    contentDescription = "Browse ${pack.label} icons",
                    icon = Icons.Rounded.GridView,
                    visualSize = 40.dp,
                    tint = tokens.accentPrimary,
                )
                LiquidGlassPillButton(
                    text = if (isSelected) "Active" else "Apply",
                    variant = if (isSelected) LiquidGlassVariant.PRIMARY else LiquidGlassVariant.CLEAR_GLASS,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = onApply,
                )
            }
        }

        if (previews.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                previews.take(5).forEach { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp),
                    )
                }
                repeat((5 - previews.size.coerceAtMost(5)).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.size(34.dp))
                }
            }
        }
    }
}

@Composable
private fun WallpapersStudioTab(
    settings: LauncherSettings,
    onPickGallery: () -> Unit,
    onSelectBuiltInWallpaper: (String) -> Unit,
    onApplyWallpaperToSystem: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val currentBuiltIn = BUILT_IN_WALLPAPERS.firstOrNull { it.id == settings.wallpaperId }
        ?: BUILT_IN_WALLPAPERS.first()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidGlassPillButton(
                        text = "Pick Custom Wallpaper from Gallery",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        variant = LiquidGlassVariant.PRIMARY,
                        onClick = onPickGallery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_gallery_wallpaper_btn"),
                    )

                    LiquidGlassPillButton(
                        text = "Set '${currentBuiltIn.title}' as System Wallpaper",
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        onClick = { onApplyWallpaperToSystem(currentBuiltIn.resId) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        item {
            StudioSectionCard(title = "Backdrop Contrast Dim") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Scrim Opacity", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${(settings.wallpaperDim * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                    )
                }
                Slider(
                    value = settings.wallpaperDim,
                    onValueChange = { dim -> onUpdateSettings { it.copy(wallpaperDim = dim) } },
                    valueRange = 0f..0.65f,
                )
            }
        }

        item {
            StudioSectionCard(
                title = "Alium HD & Procedural Wallpapers",
                subtitle = "Tap any canvas to apply immediately",
            ) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(BUILT_IN_WALLPAPERS, key = { it.id }) { wall ->
                        val selected = settings.customWallpaperUri == null &&
                            !settings.diyTheme.useCustomGradientWallpaper &&
                            settings.wallpaperId == wall.id
                        Column(
                            modifier = Modifier.width(104.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.60f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) tokens.accentPrimary else tokens.glassBorder,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clickable { onSelectBuiltInWallpaper(wall.id) },
                            ) {
                                if (wall.gradientColors != null) {
                                    ProceduralWallpaperCanvas(colors = wall.gradientColors)
                                } else {
                                    Image(
                                        painter = painterResource(id = wall.resId),
                                        contentDescription = wall.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(tokens.accentPrimary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected wallpaper",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = wall.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiyThemeStudioTab(
    settings: LauncherSettings,
    onSaveDiyTheme: (DiyThemeConfig) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val tokens = LocalAliumTokens.current
    var themeName by remember(settings.diyTheme.themeName) { mutableStateOf(settings.diyTheme.themeName) }
    var primaryHex by remember(settings.diyTheme.primaryColorHex) { mutableLongStateOf(settings.diyTheme.primaryColorHex) }
    var secondaryHex by remember(settings.diyTheme.secondaryColorHex) { mutableLongStateOf(settings.diyTheme.secondaryColorHex) }
    var isDark by remember(settings.diyTheme.isDark) { mutableStateOf(settings.diyTheme.isDark) }
    var useGradientWallpaper by remember(settings.diyTheme.useCustomGradientWallpaper) {
        mutableStateOf(settings.diyTheme.useCustomGradientWallpaper)
    }
    var gradientStyleIndex by remember(settings.diyTheme.gradientStyleIndex) {
        mutableIntStateOf(settings.diyTheme.gradientStyleIndex)
    }

    val colorSwatches = listOf(
        0xFF00E5FF, 0xFF38BDF8, 0xFF8B5CF6, 0xFFEC4899,
        0xFFF5C451, 0xFF34D399, 0xFF22C55E, 0xFFDC2626,
        0xFFF4F6F8, 0xFFE7E5E4, 0xFFFB7185, 0xFF2563EB,
        0xFFFF6B35, 0xFF10B981, 0xFFE11D48, 0xFFA855F7,
    )
    val gradientStyles = listOf("Diagonal", "Radial", "Silk")

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(24.dp)),
            ) {
                val baseBg = if (isDark) Color(0xFF0A0E17) else Color(0xFFF4F7FB)
                ProceduralWallpaperCanvas(
                    colors = listOf(Color(primaryHex), Color(secondaryHex), baseBg),
                    styleIndex = gradientStyleIndex,
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, baseBg.copy(alpha = 0.65f)),
                            ),
                        ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(primaryHex))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(secondaryHex))
                            .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = themeName.ifBlank { "My Nova Style" },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) Color.White else Color(0xFF0F172A),
                        )
                        Text(
                            text = "${gradientStyles.getOrElse(gradientStyleIndex) { "Silk" }} • ${if (isDark) "Dark" else "Light"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) Color.White.copy(alpha = 0.75f) else Color(0xFF334155),
                        )
                    }
                }
            }
        }

        item {
            StudioSectionCard(title = "Theme Identity & Palette") {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it },
                    label = { Text("Theme Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Primary Accent", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(colorSwatches) { hex ->
                        ColorSwatchCircle(
                            hex = hex,
                            selected = primaryHex == hex,
                            onClick = { primaryHex = hex },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("Secondary Accent", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(colorSwatches) { hex ->
                        ColorSwatchCircle(
                            hex = hex,
                            selected = secondaryHex == hex,
                            onClick = { secondaryHex = hex },
                        )
                    }
                }
            }
        }

        item {
            StudioSectionCard(title = "Surface & Gradient Backdrop") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { isDark = !isDark },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Dark Surface Mode",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = isDark, onCheckedChange = { isDark = it })
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { useGradientWallpaper = !useGradientWallpaper },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Use Custom Gradient Wallpaper",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(checked = useGradientWallpaper, onCheckedChange = { useGradientWallpaper = it })
                }
                if (useGradientWallpaper) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        gradientStyles.forEachIndexed { idx, label ->
                            LiquidGlassChip(
                                label = label,
                                selected = gradientStyleIndex == idx,
                                onClick = { gradientStyleIndex = idx },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item {
            StudioSectionCard(title = "Typography & Surfaces") {
                Text("Launcher Font Style", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LauncherFontStyle.entries) { font ->
                        StudioSelectablePill(
                            label = font.title,
                            selected = settings.fontStyle == font,
                            onClick = { onUpdateSettings { it.copy(fontStyle = font) } },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("App Label Color", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LabelColorMode.entries) { mode ->
                        StudioSelectablePill(
                            label = mode.title,
                            selected = settings.labelColorMode == mode,
                            onClick = { onUpdateSettings { it.copy(labelColorMode = mode) } },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Folder Background Style", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FolderStyle.entries) { fStyle ->
                        StudioSelectablePill(
                            label = fStyle.title,
                            selected = settings.folderStyle == fStyle,
                            onClick = { onUpdateSettings { it.copy(folderStyle = fStyle) } },
                        )
                    }
                }
            }
        }

        item {
            LiquidGlassPillButton(
                text = "Save & Apply My DIY Theme",
                icon = Icons.Rounded.Check,
                variant = LiquidGlassVariant.PRIMARY,
                onClick = {
                    onSaveDiyTheme(
                        DiyThemeConfig(
                            themeName = themeName.trim().ifEmpty { "My Nova Style" },
                            primaryColorHex = primaryHex,
                            secondaryColorHex = secondaryHex,
                            isDark = isDark,
                            useCustomGradientWallpaper = useGradientWallpaper,
                            gradientStyleIndex = gradientStyleIndex,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        elevation = 6.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun StudioSelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    LiquidGlassChip(
        label = label,
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(50),
    )
}

@Composable
private fun ColorSwatchCircle(
    hex: Long,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(hex))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected color",
                tint = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
