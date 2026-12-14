package com.example.ui.screens

import android.widget.TextView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.BuiltInWidgetType
import com.example.model.DesktopItem
import com.example.model.DockStyle
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LiveWallpaperEffect
import com.example.ui.components.AppIconTile
import com.example.ui.components.ClockWeatherWidget
import com.example.ui.components.DesktopEditModeBar
import com.example.ui.components.DesktopSearchBarWidget
import com.example.ui.components.DeviceStatsWidget
import com.example.ui.components.FramedAppIconBitmap
import com.example.ui.components.LiveWallpaperCanvas
import com.example.ui.components.QuickTogglesWidget
import com.example.ui.components.iconShapeFor
import com.example.ui.components.pagerTransitionEffect
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherUiState
import com.example.widget.LauncherWidgetHost

@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String?,
    liveEffect: LiveWallpaperEffect,
    dimAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val builtIn = remember(wallpaperId) {
        BUILT_IN_WALLPAPERS.firstOrNull { it.id == wallpaperId } ?: BUILT_IN_WALLPAPERS.first()
    }
    Box(modifier = modifier.fillMaxSize()) {
        when {
            liveEffect != LiveWallpaperEffect.NONE -> {
                LiveWallpaperCanvas(effect = liveEffect)
            }
            !customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = customWallpaperUri,
                    contentDescription = "Custom wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = builtIn.resId),
                    contentDescription = builtIn.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.75f))),
        )
    }
}

@Composable
fun HomeWorkspaceScreen(
    state: LauncherUiState,
    widgetHost: LauncherWidgetHost,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onSetActivePage: (Int) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onLongPressApp: (InstalledAppInfo, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onSetEditMode: (Boolean) -> Unit,
    onOpenControlCenter: () -> Unit,
    onRemoveDesktopItem: (String) -> Unit,
    onReorderOrMergeItems: (String, String, Boolean) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenEffectsPicker: () -> Unit,
    onAddDesktopPage: () -> Unit,
    onEditDock: () -> Unit,
    onExecuteGesture: (GestureAction) -> Unit,
    onOpenClock: () -> Unit,
    onRefreshWeatherAndNews: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
) {
    BackHandler(enabled = state.isEditMode) {
        onSetEditMode(false)
    }

    val settings = state.settings
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current

    val hasMinusOne = settings.minusOneEnabled
    val totalPagerPages = settings.desktopPageCount + if (hasMinusOne) 1 else 0
    val initialPage = if (hasMinusOne) 1 else 0

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { totalPagerPages },
    )

    LaunchedEffect(pagerState.currentPage, hasMinusOne) {
        val desktopIdx = if (hasMinusOne) (pagerState.currentPage - 1).coerceAtLeast(0) else pagerState.currentPage
        onSetActivePage(desktopIdx)
    }

    val appMap = remember(state.visibleApps) {
        state.visibleApps.associateBy { it.componentKey }
    }

    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(
                settings.swipeUpAction,
                settings.swipeDownAction,
                settings.doubleTapAction,
                state.isEditMode,
            ) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!state.isEditMode) {
                            onExecuteGesture(settings.doubleTapAction)
                        }
                    },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSetEditMode(!state.isEditMode)
                    },
                )
            }
            .pointerInput(settings.swipeUpAction, settings.swipeDownAction, state.isEditMode) {
                if (!state.isEditMode) {
                    detectVerticalDragGestures(
                        onDragStart = { dragDeltaY = 0f },
                        onVerticalDrag = { _, dragAmount -> dragDeltaY += dragAmount },
                        onDragEnd = {
                            if (dragDeltaY < -110f) {
                                onExecuteGesture(settings.swipeUpAction)
                            } else if (dragDeltaY > 110f) {
                                onExecuteGesture(settings.swipeDownAction)
                            }
                            dragDeltaY = 0f
                        },
                    )
                }
            }
            .pointerInput(settings.twoFingerSpreadAction) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalZoom = 1f
                    var triggered = false
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size >= 2 && !triggered) {
                            totalZoom *= event.calculateZoom()
                            if (totalZoom > 1.24f) {
                                triggered = true
                                onExecuteGesture(settings.twoFingerSpreadAction)
                            } else if (totalZoom < 0.80f) {
                                triggered = true
                                onSetEditMode(true)
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!state.isDefaultLauncher && !state.isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tokens.glassSurface)
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onRequestSetDefaultLauncher)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("set_default_banner"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Set Alium Nova as Default Home Launcher",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Enable",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !state.isEditMode,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val modifier = Modifier
                    .fillMaxSize()
                    .pagerTransitionEffect(pagerState, page, settings.desktopTransition)

                if (hasMinusOne && page == 0) {
                    MinusOneUtilityPage(
                        state = state,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onNavigate = onNavigate,
                        onOpenControlCenter = onOpenControlCenter,
                        onRefreshWeatherAndNews = onRefreshWeatherAndNews,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSystemSettings = onOpenSystemSettings,
                        onOpenClock = onOpenClock,
                        onOpenUrl = onOpenUrl,
                        modifier = modifier,
                    )
                } else {
                    val desktopPageIdx = if (hasMinusOne) page - 1 else page
                    val pageItems = remember(state.desktopItems, desktopPageIdx) {
                        state.desktopItems.filter { it.pageIndex == desktopPageIdx }
                    }
                    DesktopPageContent(
                        pageIndex = desktopPageIdx,
                        items = pageItems,
                        appMap = appMap,
                        state = state,
                        widgetHost = widgetHost,
                        loadIcon = loadIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onOpenFolder = onOpenFolder,
                        onRemoveItem = onRemoveDesktopItem,
                        onReorderOrMergeItems = onReorderOrMergeItems,
                        onNavigate = onNavigate,
                        onOpenClock = onOpenClock,
                        onRefreshWeather = onRefreshWeatherAndNews,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSystemSettings = onOpenSystemSettings,
                        modifier = modifier,
                    )
                }
            }

            // Page indicator dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until totalPagerPages) {
                    val isCurrent = i == pagerState.currentPage
                    val isUtility = hasMinusOne && i == 0
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = if (isCurrent) 18.dp else 7.dp, height = 7.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> tokens.accentPrimary
                                    isUtility -> tokens.accentSecondary.copy(alpha = 0.65f)
                                    else -> Color.White.copy(alpha = 0.35f)
                                },
                            ),
                    )
                }
            }

            AnimatedVisibility(
                visible = state.isEditMode,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                DesktopEditModeBar(
                    onWallpapers = {
                        onSetEditMode(false)
                        onNavigate(LauncherDestination.THEMES_AND_ICONS)
                    },
                    onThemes = {
                        onSetEditMode(false)
                        onNavigate(LauncherDestination.THEMES_AND_ICONS)
                    },
                    onWidgets = onOpenWidgetPicker,
                    onEffects = onOpenEffectsPicker,
                    onSettings = {
                        onSetEditMode(false)
                        onNavigate(LauncherDestination.SETTINGS)
                    },
                    onAddPage = onAddDesktopPage,
                    onDone = { onSetEditMode(false) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            if (!state.isEditMode && settings.dockEnabled) {
                LauncherDockBar(
                    dockApps = state.dockApps,
                    dockStyle = settings.dockStyle,
                    showLabels = settings.showDockLabels,
                    shapeStyle = settings.iconShape,
                    frameStyle = settings.iconFrame,
                    showNotificationDots = settings.showNotificationDots,
                    unreadCounts = state.unreadBadgeCounts,
                    lockedPackages = settings.lockedPackages,
                    labelSizeSp = settings.labelSizeSp,
                    labelColor = settings.labelColorMode.color ?: tokens.accentPrimary,
                    loadIcon = loadIcon,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = { app -> onLongPressApp(app, null) },
                    onOpenDrawer = { onNavigate(LauncherDestination.APP_DRAWER) },
                    onEditDock = onEditDock,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            } else if (!state.isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    IconButton(
                        onClick = { onNavigate(LauncherDestination.APP_DRAWER) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(tokens.glassSurface)
                            .testTag("open_drawer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Open App Drawer",
                            tint = tokens.accentPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopPageContent(
    pageIndex: Int,
    items: List<DesktopItem>,
    appMap: Map<String, InstalledAppInfo>,
    state: LauncherUiState,
    widgetHost: LauncherWidgetHost,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onLongPressApp: (InstalledAppInfo, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onReorderOrMergeItems: (String, String, Boolean) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onOpenClock: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    val tokens = LocalAliumTokens.current
    val resolvedLabelColor = settings.labelColorMode.color ?: tokens.accentPrimary
    val builtInWidgets = items.filterIsInstance<DesktopItem.BuiltInWidget>()
    val systemWidgets = items.filterIsInstance<DesktopItem.SystemWidget>()
    val gridEntries = items.filter { it !is DesktopItem.BuiltInWidget && it !is DesktopItem.SystemWidget }
    val cols = settings.desktopColumns.coerceIn(4, 5)
    val rows = gridEntries.chunked(cols)

    val itemBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    var draggingItemId by remember { mutableStateOf<String?>(null) }
    var hoverTargetId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (pageIndex == 0 && settings.showClockWidgetOnDesktop) {
            item(key = "header_clock_widget") {
                ClockWeatherWidget(
                    clockStyle = settings.clockStyle,
                    weather = state.weather,
                    useFahrenheit = settings.useFahrenheit,
                    onClockClick = onOpenClock,
                    onRefreshWeather = onRefreshWeather,
                )
            }
        }

        if (pageIndex == 0 && settings.showSearchBarOnDesktop) {
            item(key = "header_search_bar") {
                DesktopSearchBarWidget(
                    onSearchClick = { onNavigate(LauncherDestination.GLOBAL_SEARCH) },
                    onThemesClick = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                )
            }
        }

        items(systemWidgets, key = { it.id }) { sysWidget ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sysWidget.minHeightDp.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.glassSurface.copy(alpha = 0.45f))
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp)),
            ) {
                AndroidView(
                    factory = { ctx ->
                        widgetHost.createWidgetView(sysWidget.appWidgetId)
                            ?: TextView(ctx).apply {
                                text = "${sysWidget.label} (Widget unavailable)"
                                setTextColor(android.graphics.Color.WHITE)
                                setPadding(24, 24, 24, 24)
                            }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (state.isEditMode) {
                    IconButton(
                        onClick = { onRemoveItem(sysWidget.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove system widget",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        items(builtInWidgets, key = { it.id }) { widget ->
            Box {
                when (widget.widgetType) {
                    BuiltInWidgetType.CLOCK_WEATHER -> ClockWeatherWidget(
                        clockStyle = settings.clockStyle,
                        weather = state.weather,
                        useFahrenheit = settings.useFahrenheit,
                        onClockClick = onOpenClock,
                        onRefreshWeather = onRefreshWeather,
                    )
                    BuiltInWidgetType.SEARCH_BAR -> DesktopSearchBarWidget(
                        onSearchClick = { onNavigate(LauncherDestination.GLOBAL_SEARCH) },
                        onThemesClick = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                    )
                    BuiltInWidgetType.DEVICE_STATS -> DeviceStatsWidget(
                        telemetry = state.telemetry,
                        onRefresh = onRefreshTelemetry,
                    )
                    BuiltInWidgetType.QUICK_TOGGLES -> QuickTogglesWidget(
                        flashlightOn = state.flashlightOn,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSettingsAction = onOpenSystemSettings,
                    )
                }
                if (state.isEditMode) {
                    IconButton(
                        onClick = { onRemoveItem(widget.id) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove widget",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        items(rows) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                for (col in 0 until cols) {
                    val entry = rowItems.getOrNull(col)
                    if (entry == null) {
                        Spacer(modifier = Modifier.weight(1f))
                        continue
                    }

                    val isBeingDragged = draggingItemId == entry.id
                    val isHoverTarget = hoverTargetId == entry.id && draggingItemId != entry.id
                    var myBounds by remember(entry.id) { mutableStateOf(Rect.Zero) }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(if (isBeingDragged) 2f else 0f)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                myBounds = rect
                                itemBoundsMap[entry.id] = rect
                            }
                            .then(
                                if (isHoverTarget) {
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.accentPrimary.copy(alpha = 0.25f))
                                        .border(1.5.dp, tokens.accentPrimary, RoundedCornerShape(18.dp))
                                } else if (isBeingDragged) {
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                } else {
                                    Modifier
                                },
                            )
                            .pointerInput(state.isEditMode, entry.id) {
                                if (state.isEditMode) {
                                    var totalOffset = Offset.Zero
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingItemId = entry.id
                                            totalOffset = Offset.Zero
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            totalOffset += dragAmount
                                            val fingerInRoot = myBounds.center + totalOffset
                                            val hit = itemBoundsMap.entries.firstOrNull { (id, rect) ->
                                                id != entry.id && rect.contains(fingerInRoot)
                                            }?.key
                                            hoverTargetId = hit
                                        },
                                        onDragEnd = {
                                            val target = hoverTargetId
                                            if (target != null) {
                                                onReorderOrMergeItems(entry.id, target, true)
                                            }
                                            draggingItemId = null
                                            hoverTargetId = null
                                        },
                                        onDragCancel = {
                                            draggingItemId = null
                                            hoverTargetId = null
                                        },
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (entry) {
                            is DesktopItem.AppShortcut -> {
                                val app = appMap["${entry.packageName}/${entry.activityName}"]
                                if (app != null) {
                                    Box {
                                        AppIconTile(
                                            app = app,
                                            iconSize = settings.iconSizeDp.dp,
                                            shapeStyle = settings.iconShape,
                                            frameStyle = settings.iconFrame,
                                            showLabel = settings.showDesktopLabels,
                                            showNotificationDot = settings.showNotificationDots,
                                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                                            isLocked = app.packageName in settings.lockedPackages,
                                            labelSizeSp = settings.labelSizeSp,
                                            labelColor = resolvedLabelColor,
                                            loadIcon = loadIcon,
                                            customLabel = entry.customLabel,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app, entry.id) },
                                        )
                                        if (state.isEditMode) {
                                            IconButton(
                                                onClick = { onRemoveItem(entry.id) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.error),
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Remove shortcut",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is DesktopItem.AppFolder -> {
                                val folderApps = entry.appComponentKeys.mapNotNull { appMap[it] }
                                DesktopFolderTile(
                                    folder = entry,
                                    folderApps = folderApps,
                                    iconSize = settings.iconSizeDp.dp,
                                    folderStyle = settings.folderStyle,
                                    showLabel = settings.showDesktopLabels,
                                    labelSizeSp = settings.labelSizeSp,
                                    labelColor = resolvedLabelColor,
                                    isEditMode = state.isEditMode,
                                    loadIcon = loadIcon,
                                    onClick = { onOpenFolder(entry.id) },
                                    onRemove = { onRemoveItem(entry.id) },
                                )
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopFolderTile(
    folder: DesktopItem.AppFolder,
    folderApps: List<InstalledAppInfo>,
    iconSize: androidx.compose.ui.unit.Dp,
    folderStyle: FolderStyle,
    showLabel: Boolean,
    labelSizeSp: Int,
    labelColor: Color,
    isEditMode: Boolean,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val folderBg = when (folderStyle) {
        FolderStyle.FROSTED_GLASS -> tokens.glassSurface
        FolderStyle.ACCENT_TINT -> tokens.accentPrimary.copy(alpha = 0.22f)
        FolderStyle.DARK_MATTE -> Color(0xFF0E131D).copy(alpha = 0.85f)
        FolderStyle.MINIMAL_OUTLINE -> Color.Black.copy(alpha = 0.32f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(18.dp))
                    .background(folderBg)
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                    .padding(6.dp),
            ) {
                val previewApps = folderApps.take(4)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until 2) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (c in 0 until 2) {
                                val idx = r * 2 + c
                                val miniApp = previewApps.getOrNull(idx)
                                Box(modifier = Modifier.weight(1f)) {
                                    if (miniApp != null) {
                                        var bmp by remember(miniApp.componentKey) {
                                            mutableStateOf<ImageBitmap?>(null)
                                        }
                                        LaunchedEffect(miniApp.componentKey) {
                                            bmp = loadIcon(miniApp.packageName, miniApp.activityName)
                                        }
                                        FramedAppIconBitmap(
                                            bitmap = bmp,
                                            contentDescription = miniApp.label,
                                            iconSize = (iconSize - 18.dp) / 2,
                                            shape = RoundedCornerShape(6.dp),
                                            frameStyle = IconFrameStyle.ORIGINAL,
                                            accentPrimary = tokens.accentPrimary,
                                            accentSecondary = tokens.accentSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (isEditMode) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Remove folder",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        if (showLabel) {
            val clampedSp = labelSizeSp.coerceIn(10, 16)
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = clampedSp.sp,
                    lineHeight = (clampedSp + 4).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = tokens.iconLabelShadow,
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherDockBar(
    dockApps: List<InstalledAppInfo>,
    dockStyle: DockStyle,
    showLabels: Boolean,
    shapeStyle: IconShapeStyle,
    frameStyle: IconFrameStyle,
    showNotificationDots: Boolean,
    unreadCounts: Map<String, Int>,
    lockedPackages: Set<String>,
    labelSizeSp: Int,
    labelColor: Color,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onEditDock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val dockModifier = when (dockStyle) {
        DockStyle.GLASS_PILL -> Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(tokens.dockBackground)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(28.dp))
        DockStyle.FULL_FROSTED -> Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f))
        DockStyle.TRANSPARENT -> Modifier
        DockStyle.NEON_BORDER -> Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.6f))
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(listOf(tokens.accentPrimary, tokens.accentSecondary)),
                shape = RoundedCornerShape(28.dp),
            )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(dockModifier)
            .combinedClickable(
                onClick = {},
                onLongClick = onEditDock,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("launcher_dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dockApps.forEach { app ->
            AppIconTile(
                app = app,
                iconSize = 48.dp,
                shapeStyle = shapeStyle,
                frameStyle = frameStyle,
                showLabel = showLabels,
                showNotificationDot = showNotificationDots,
                unreadCount = unreadCounts[app.packageName] ?: 0,
                isLocked = app.packageName in lockedPackages,
                labelSizeSp = labelSizeSp,
                labelColor = labelColor,
                loadIcon = loadIcon,
                onClick = { onLaunchApp(app) },
                onLongClick = { onLongPressApp(app) },
                modifier = Modifier.weight(1f),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDrawer)
                .padding(vertical = 4.dp)
                .testTag("dock_drawer_button"),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(iconShapeFor(shapeStyle))
                    .background(tokens.accentPrimary.copy(alpha = 0.22f))
                    .border(1.dp, tokens.accentPrimary.copy(alpha = 0.55f), iconShapeFor(shapeStyle)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = "All Apps Drawer",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }
            if (showLabels) {
                val clampedSp = labelSizeSp.coerceIn(10, 16)
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "Apps",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = clampedSp.sp,
                        lineHeight = (clampedSp + 4).sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = tokens.iconLabelShadow,
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f,
                        ),
                    ),
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun MinusOneUtilityPage(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onOpenControlCenter: () -> Unit,
    onRefreshWeatherAndNews: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onOpenClock: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Alium Nova Hub",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Weather, headlines, storage & quick controls",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenControlCenter,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tokens.glassSurface)
                        .border(1.dp, tokens.glassBorder, CircleShape),
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = "Control Center", tint = tokens.accentPrimary)
                }
                IconButton(
                    onClick = { onNavigate(LauncherDestination.SETTINGS) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(tokens.glassSurface)
                        .border(1.dp, tokens.glassBorder, CircleShape),
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = tokens.accentPrimary)
                }
            }
        }

        ClockWeatherWidget(
            clockStyle = state.settings.clockStyle,
            weather = state.weather,
            useFahrenheit = state.settings.useFahrenheit,
            onClockClick = onOpenClock,
            onRefreshWeather = onRefreshWeatherAndNews,
        )

        DeviceStatsWidget(
            telemetry = state.telemetry,
            onRefresh = onRefreshTelemetry,
        )

        QuickTogglesWidget(
            flashlightOn = state.flashlightOn,
            onToggleFlashlight = onToggleFlashlight,
            onOpenSettingsAction = onOpenSystemSettings,
        )

        // Quick Launcher Shortcuts (Themes, Vault, Storage Inspector, Settings)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HubShortcutCard(
                icon = Icons.Rounded.Palette,
                title = "Themes",
                onClick = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                modifier = Modifier.weight(1f),
            )
            HubShortcutCard(
                icon = Icons.Rounded.Shield,
                title = "Vault",
                onClick = { onNavigate(LauncherDestination.HIDDEN_VAULT) },
                modifier = Modifier.weight(1f),
            )
            HubShortcutCard(
                icon = Icons.Rounded.CleaningServices,
                title = "Storage",
                onClick = { onNavigate(LauncherDestination.STORAGE_INSPECTOR) },
                modifier = Modifier.weight(1f),
            )
            HubShortcutCard(
                icon = Icons.Rounded.Tune,
                title = "Settings",
                onClick = { onNavigate(LauncherDestination.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }

        // Frequent Apps Card
        if (state.frequentApps.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tokens.glassSurface)
                    .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
            ) {
                Text(
                    text = "Frequent Apps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    state.frequentApps.take(4).forEach { app ->
                        AppIconTile(
                            app = app,
                            iconSize = 48.dp,
                            shapeStyle = state.settings.iconShape,
                            frameStyle = state.settings.iconFrame,
                            showLabel = true,
                            showNotificationDot = state.settings.showNotificationDots,
                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                            isLocked = app.packageName in state.settings.lockedPackages,
                            loadIcon = loadIcon,
                            onClick = { onLaunchApp(app) },
                            onLongClick = {},
                            modifier = Modifier.weight(1f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Live News Headlines Feed
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.glassSurface)
                .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = tokens.accentPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Top Headlines",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(onClick = onRefreshWeatherAndNews, modifier = Modifier.size(30.dp)) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refresh news",
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            state.newsHeadlines.take(5).forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenUrl(item.url) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.source} • ${item.publishedAt}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentPrimary,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HubShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.glassSurface)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = title, tint = tokens.accentPrimary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
