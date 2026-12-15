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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.DiyThemeConfig
import com.example.model.FolderStyle
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.LiveWallpaperEffect
import com.example.model.NotificationBadgeStyle
import com.example.ui.components.AppIconTile
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.components.iconShapeFor
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherUiState

@Composable
fun ThemesAndIconsScreen(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onBack: () -> Unit,
    onApplyTheme: (LauncherThemePreset) -> Unit,
    onSaveDiyTheme: (DiyThemeConfig) -> Unit,
    onSelectBuiltInWallpaper: (String) -> Unit,
    onSelectCustomWallpaperUri: (android.net.Uri) -> Unit,
    onSelectLiveWallpaper: (LiveWallpaperEffect) -> Unit,
    onApplyWallpaperToSystem: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSelectIconPack: (String?) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Alium Themes & Icons",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "Themes, DIY studio, live wallpapers & icon packs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Themes", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Icons", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Rounded.Style, contentDescription = null) },
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Walls", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Rounded.Wallpaper, contentDescription = "Wallpapers") },
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("DIY", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Rounded.Brush, contentDescription = null) },
            )
        }

        when (selectedTab) {
            0 -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(LauncherThemePreset.entries, key = { it.name }) { preset ->
                        val active = settings.themePreset == preset
                        val builtInWall = BUILT_IN_WALLPAPERS.firstOrNull { it.id == preset.wallpaperId }
                            ?: BUILT_IN_WALLPAPERS.first()
                        val title = if (preset == LauncherThemePreset.DIY_CUSTOM) settings.diyTheme.themeName else preset.title
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) tokens.accentPrimary else tokens.glassBorder,
                                    shape = RoundedCornerShape(22.dp),
                                )
                                .clickable {
                                    if (preset == LauncherThemePreset.DIY_CUSTOM) selectedTab = 3
                                    else onApplyTheme(preset)
                                }
                                .padding(10.dp)
                                .testTag("theme_card_${preset.name}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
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
                                                listOf(Color.Transparent, preset.previewBackground.copy(alpha = 0.80f)),
                                            ),
                                        ),
                                )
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
                                            .background(pColor),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(sColor),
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
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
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

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                                .padding(16.dp),
                        ) {
                            Text("Live Icon & Label Preview", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(12.dp))
                            val previewApps = state.visibleApps.take(4)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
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
                    }

                    item {
                        Text("Notification Badge Style", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(NotificationBadgeStyle.entries) { style ->
                                val selected = settings.notificationBadgeStyle == style
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) tokens.accentPrimary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accentPrimary else tokens.glassBorder,
                                            RoundedCornerShape(16.dp),
                                        )
                                        .clickable { onUpdateSettings { it.copy(notificationBadgeStyle = style) } }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        style.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text("Icon Shape", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(IconShapeStyle.entries) { shapeStyle ->
                                val selected = settings.iconShape == shapeStyle
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) tokens.accentPrimary.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accentPrimary else tokens.glassBorder,
                                            RoundedCornerShape(16.dp),
                                        )
                                        .clickable { onUpdateSettings { it.copy(iconShape = shapeStyle) } }
                                        .padding(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(iconShapeFor(shapeStyle))
                                            .background(tokens.accentPrimary.copy(alpha = 0.35f))
                                            .border(1.5.dp, tokens.accentPrimary, iconShapeFor(shapeStyle)),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(shapeStyle.title, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    item {
                        Text("Icon Frame & Finish", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(IconFrameStyle.entries) { frame ->
                                val selected = settings.iconFrame == frame
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) tokens.accentPrimary.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accentPrimary else tokens.glassBorder,
                                            RoundedCornerShape(16.dp),
                                        )
                                        .clickable { onUpdateSettings { it.copy(iconFrame = frame) } }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        frame.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Icon Size", style = MaterialTheme.typography.titleMedium)
                                Text("${settings.iconSizeDp} dp", color = tokens.accentPrimary)
                            }
                            Slider(
                                value = settings.iconSizeDp.toFloat(),
                                onValueChange = { value -> onUpdateSettings { it.copy(iconSizeDp = value.toInt()) } },
                                valueRange = 44f..68f,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("App Label Text Size", style = MaterialTheme.typography.titleMedium)
                                Text("${settings.labelSizeSp} sp", color = tokens.accentPrimary)
                            }
                            Slider(
                                value = settings.labelSizeSp.toFloat(),
                                onValueChange = { value -> onUpdateSettings { it.copy(labelSizeSp = value.toInt()) } },
                                valueRange = 10f..16f,
                            )
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                        ) {
                            Text("Installed Icon Packs", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectIconPack(null) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "System Default Icons",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (settings.selectedIconPackPackage == null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.accentPrimary)
                                }
                            }
                            if (state.iconPacks.isEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "No third-party icon packs detected on device. Install any ADW/Nova icon pack from Google Play to apply it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                state.iconPacks.forEach { pack ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectIconPack(pack.packageName) }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            pack.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (settings.selectedIconPackPackage == pack.packageName) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.accentPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
                        Text("Interactive Live Wallpapers (3D & Parallax)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiveWallpaperEffect.entries.forEach { effect ->
                                val selected = settings.liveWallpaperEffect == effect
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) tokens.accentPrimary.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surface,
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) tokens.accentPrimary else tokens.glassBorder,
                                            RoundedCornerShape(16.dp),
                                        )
                                        .clickable { onSelectLiveWallpaper(effect) }
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.accentPrimary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(effect.title, style = MaterialTheme.typography.titleMedium)
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                effect.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.accentPrimary)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("pick_gallery_wallpaper_btn"),
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Pick Custom Wallpaper from Gallery", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Wallpaper Contrast Dim", style = MaterialTheme.typography.titleMedium)
                                Text("${(settings.wallpaperDim * 100).toInt()}%", color = tokens.accentPrimary)
                            }
                            Slider(
                                value = settings.wallpaperDim,
                                onValueChange = { dim -> onUpdateSettings { it.copy(wallpaperDim = dim) } },
                                valueRange = 0f..0.65f,
                            )
                        }
                    }

                    item {
                        Text("Built-in Alium HD & Gradient Wallpapers", style = MaterialTheme.typography.titleMedium)
                    }

                    item {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(BUILT_IN_WALLPAPERS, key = { it.id }) { wall ->
                                val selected = settings.liveWallpaperEffect == LiveWallpaperEffect.NONE &&
                                    settings.customWallpaperUri == null &&
                                    !settings.diyTheme.useCustomGradientWallpaper &&
                                    settings.wallpaperId == wall.id
                                Column(
                                    modifier = Modifier.width(96.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.58f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) tokens.accentPrimary else tokens.glassBorder,
                                                shape = RoundedCornerShape(16.dp),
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
                                                    .padding(6.dp)
                                                    .size(22.dp)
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
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val currentBuiltIn = BUILT_IN_WALLPAPERS.firstOrNull { it.id == settings.wallpaperId }
                            ?: BUILT_IN_WALLPAPERS.first()
                        OutlinedButton(
                            onClick = { onApplyWallpaperToSystem(currentBuiltIn.resId) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp),
                        ) {
                            Text(
                                text = "Set '${currentBuiltIn.title}' as System Wallpaper",
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            3 -> {
                DiyThemeStudioTab(
                    settings = settings,
                    onSaveDiyTheme = onSaveDiyTheme,
                    onUpdateSettings = onUpdateSettings,
                )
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
        0xFFF5C451, 0xFF34D399, 0xFFFB7185, 0xFF2563EB,
        0xFFFF6B35, 0xFF10B981, 0xFFE11D48, 0xFFA855F7,
    )
    val gradientStyles = listOf("Diagonal", "Radial", "Silk")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text("DIY Theme & Gradient Studio", style = MaterialTheme.typography.titleLarge)
            Text(
                "Create your own Alium Nova color, gradient backdrop & typography theme",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(20.dp)),
            ) {
                val baseBg = if (isDark) Color(0xFF0A0E17) else Color(0xFFF4F7FB)
                ProceduralWallpaperCanvas(
                    colors = listOf(Color(primaryHex), Color(secondaryHex), baseBg),
                    styleIndex = gradientStyleIndex,
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(primaryHex)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(secondaryHex)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = themeName.ifBlank { "My Nova Style" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = themeName,
                onValueChange = { themeName = it },
                label = { Text("Theme Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Text("Primary Accent Color", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(colorSwatches) { hex ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (primaryHex == hex) 3.dp else 1.dp,
                                color = if (primaryHex == hex) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                            )
                            .clickable { primaryHex = hex },
                    )
                }
            }
        }

        item {
            Text("Secondary Accent Color", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(colorSwatches) { hex ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (secondaryHex == hex) 3.dp else 1.dp,
                                color = if (secondaryHex == hex) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                            )
                            .clickable { secondaryHex = hex },
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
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
                        style = MaterialTheme.typography.titleMedium,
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
                        style = MaterialTheme.typography.titleMedium,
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
                            val selected = gradientStyleIndex == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) tokens.accentPrimary.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) tokens.accentPrimary else tokens.glassBorder,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clickable { gradientStyleIndex = idx },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        item {
            Text("Launcher Font Style", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LauncherFontStyle.entries) { font ->
                    val selected = settings.fontStyle == font
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) tokens.accentPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (selected) tokens.accentPrimary else tokens.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { onUpdateSettings { it.copy(fontStyle = font) } }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(font.title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Text("App Label Color", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LabelColorMode.entries) { mode ->
                    val selected = settings.labelColorMode == mode
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) tokens.accentPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (selected) tokens.accentPrimary else tokens.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { onUpdateSettings { it.copy(labelColorMode = mode) } }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(mode.title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Text("Folder Background Style", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FolderStyle.entries) { fStyle ->
                    val selected = settings.folderStyle == fStyle
                    Box(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) tokens.accentPrimary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (selected) tokens.accentPrimary else tokens.glassBorder, RoundedCornerShape(14.dp))
                            .clickable { onUpdateSettings { it.copy(folderStyle = fStyle) } }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(fStyle.title, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item {
            Button(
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
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Text("Save & Apply My DIY Theme")
            }
        }
    }
}
