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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlin.math.abs
import coil.compose.AsyncImage
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.BuiltInWidgetType
import com.example.model.DesktopItem
import com.example.model.DiyThemeConfig
import com.example.model.DockStyle
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LiveWallpaperEffect
import com.example.model.NotificationBadgeStyle
import com.example.service.AliumNotificationListenerService
import com.example.ui.components.AppIconTile
import com.example.ui.components.ClockWeatherWidget
import com.example.ui.components.DesktopEditModeBar
import com.example.ui.components.DesktopSearchBarWidget
import com.example.ui.components.DeviceStatsWidget
import com.example.ui.components.FramedAppIconBitmap
import com.example.ui.components.LiveWallpaperCanvas
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.components.QuickTogglesWidget
import com.example.ui.components.iconShapeFor
import com.example.ui.components.pagerTransitionEffect
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherDragState
import com.example.viewmodel.LauncherUiState
import com.example.widget.LauncherWidgetHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

class LauncherDropTargets {
    val slotBounds = mutableStateMapOf<Pair<Int, Int>, Rect>()
    val dockSlotBounds = mutableStateMapOf<Int, Rect>()
    var dockAreaBounds by mutableStateOf(Rect.Zero)
    val topActionBounds = mutableStateMapOf<String, Rect>()
    var desktopAreaBounds by mutableStateOf(Rect.Zero)
    var currentDesktopPage by mutableStateOf(0)
    var currentDockPage by mutableStateOf(0)

    fun clearTransient() {
        slotBounds.clear()
        dockSlotBounds.clear()
        topActionBounds.clear()
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaperId: String,
    customWallpaperUri: String?,
    liveEffect: LiveWallpaperEffect,
    dimAlpha: Float,
    diyTheme: DiyThemeConfig = DiyThemeConfig(),
    pausedLiveWallpaper: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val builtIn = remember(wallpaperId) {
        BUILT_IN_WALLPAPERS.firstOrNull { it.id == wallpaperId } ?: BUILT_IN_WALLPAPERS.first()
    }
    Box(modifier = modifier.fillMaxSize()) {
        when {
            liveEffect != LiveWallpaperEffect.NONE -> {
                LiveWallpaperCanvas(
                    effect = liveEffect,
                    paused = pausedLiveWallpaper,
                )
            }
            !customWallpaperUri.isNullOrBlank() -> {
                AsyncImage(
                    model = customWallpaperUri,
                    contentDescription = "Custom wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            diyTheme.useCustomGradientWallpaper -> {
                val baseBg = if (diyTheme.isDark) Color(0xFF0A0E17) else Color(0xFFF4F7FB)
                ProceduralWallpaperCanvas(
                    colors = listOf(
                        Color(diyTheme.primaryColorHex),
                        Color(diyTheme.secondaryColorHex),
                        baseBg,
                    ),
                    styleIndex = diyTheme.gradientStyleIndex,
                )
            }
            builtIn.gradientColors != null -> {
                ProceduralWallpaperCanvas(colors = builtIn.gradientColors)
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
    dropTargets: LauncherDropTargets,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onSetActivePage: (Int) -> Unit,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onSetEditMode: (Boolean) -> Unit,
    onOpenControlCenter: () -> Unit,
    onRemoveDesktopItem: (String) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenEffectsPicker: () -> Unit,
    onAddDesktopPage: () -> Unit,
    onRemoveDesktopPage: (Int) -> Unit,
    onSetDefaultHomePage: (Int) -> Unit,
    onEditDock: () -> Unit,
    onDockSwipeUp: (InstalledAppInfo) -> Unit,
    onExecuteGesture: (GestureAction) -> Unit,
    onOpenClock: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onUpdateHubNote: (String) -> Unit,
    onStartDragDesktopItem: (DesktopItem, InstalledAppInfo?, Offset) -> Unit,
    onStartDragDockApp: (InstalledAppInfo, Int, Offset) -> Unit,
) {
    BackHandler(enabled = state.isEditMode && state.destination == LauncherDestination.HOME) {
        onSetEditMode(false)
    }

    val settings = state.settings
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val hasMinusOne = settings.minusOneEnabled
    val desktopCount = settings.desktopPageCount.coerceIn(1, 6)
    val useLoopMultiplier = settings.infiniteDesktopLoop && !hasMinusOne && desktopCount > 1
    val totalPagerPages = when {
        useLoopMultiplier -> desktopCount * 100
        hasMinusOne -> desktopCount + 1
        else -> desktopCount
    }
    val initialHomeOffset = settings.defaultHomePageIndex.coerceIn(0, desktopCount - 1)
    val initialPage = when {
        useLoopMultiplier -> (desktopCount * 50) + initialHomeOffset
        hasMinusOne -> 1 + initialHomeOffset
        else -> initialHomeOffset
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, (totalPagerPages - 1).coerceAtLeast(0)),
        pageCount = { totalPagerPages },
    )

    LaunchedEffect(pagerState.currentPage, hasMinusOne, desktopCount, useLoopMultiplier) {
        val desktopIdx = when {
            useLoopMultiplier -> pagerState.currentPage % desktopCount
            hasMinusOne -> (pagerState.currentPage - 1).coerceIn(0, desktopCount - 1)
            else -> pagerState.currentPage.coerceIn(0, desktopCount - 1)
        }
        dropTargets.currentDesktopPage = desktopIdx
        onSetActivePage(desktopIdx)
    }

    // Cross-page auto-scroll when dragging near left/right edge
    val dragPointer = state.dragState?.pointerInRoot
    LaunchedEffect(dragPointer, state.dragState != null) {
        if (dragPointer == null) return@LaunchedEffect
        val bounds = dropTargets.desktopAreaBounds
        if (bounds == Rect.Zero) return@LaunchedEffect
        val edgePx = with(density) { 40.dp.toPx() }
        if (dragPointer.x < bounds.left + edgePx) {
            delay(420L)
            val prev = pagerState.currentPage - 1
            if (prev >= 0) {
                pagerState.animateScrollToPage(prev)
            }
        } else if (dragPointer.x > bounds.right - edgePx) {
            delay(420L)
            val next = pagerState.currentPage + 1
            if (next < totalPagerPages) {
                pagerState.animateScrollToPage(next)
            }
        }
    }

    val appMap = remember(state.visibleApps) {
        state.visibleApps.associateBy { it.componentKey }
    }

    var dragDeltaY by remember { mutableFloatStateOf(0f) }
    var verticalGestureHandled by remember { mutableStateOf(false) }
    var workspaceHeightPx by remember { mutableFloatStateOf(0f) }
    val currentIsHomeDestination by rememberUpdatedState(state.destination == LauncherDestination.HOME)
    val currentIsEditMode by rememberUpdatedState(state.isEditMode)
    val currentIsDragging by rememberUpdatedState(state.dragState != null)
    val currentIsMinusOne by rememberUpdatedState(hasMinusOne && pagerState.currentPage == 0)
    val currentSwipeUpAction by rememberUpdatedState(settings.swipeUpAction)
    val currentSwipeDownAction by rememberUpdatedState(settings.swipeDownAction)
    val currentDockApps by rememberUpdatedState(state.dockApps)
    val currentDockShortcuts by rememberUpdatedState(settings.dockSwipeUpShortcuts)
    val bottomZoneSwipeThresholdPx = with(density) { 38.dp.toPx() }
    val regularSwipeThresholdPx = with(density) { 52.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { workspaceHeightPx = it.height.toFloat() }
            // Bottom-quarter & global swipe-up/down responder for instant drawer launch
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    if (!currentIsHomeDestination || currentIsEditMode || currentIsDragging || currentIsMinusOne) {
                        return@awaitEachGesture
                    }
                    val startPos = down.position
                    val inBottomQuarter = workspaceHeightPx > 0f &&
                        startPos.y >= workspaceHeightPx * 0.62f

                    // Respect dock icons that explicitly have a custom per-icon swipe-up shortcut
                    val onCustomDockShortcutSlot = if (inBottomQuarter &&
                        dropTargets.dockAreaBounds != Rect.Zero &&
                        dropTargets.dockAreaBounds.contains(startPos)
                    ) {
                        val hitDockIdx = dropTargets.dockSlotBounds.entries
                            .firstOrNull { (_, rect) -> rect != Rect.Zero && rect.contains(startPos) }
                            ?.key
                        val dockApp = if (hitDockIdx != null) currentDockApps.getOrNull(hitDockIdx) else null
                        dockApp != null && dockApp.componentKey in currentDockShortcuts
                    } else {
                        false
                    }
                    if (!inBottomQuarter || onCustomDockShortcutSlot) {
                        return@awaitEachGesture
                    }

                    var triggered = false
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val dx = ch.position.x - startPos.x
                        val dy = ch.position.y - startPos.y
                        if (!triggered && dy < -bottomZoneSwipeThresholdPx && abs(dy) > abs(dx) * 1.2f) {
                            triggered = true
                            ch.consume()
                            onExecuteGesture(currentSwipeUpAction)
                            break
                        }
                        if (abs(dx) > bottomZoneSwipeThresholdPx && abs(dx) > abs(dy) * 1.5f) {
                            // Horizontal pager swipe — yield immediately
                            break
                        }
                    }
                }
            }
            .pointerInput(
                settings.swipeUpAction,
                settings.swipeDownAction,
                settings.doubleTapAction,
                state.isEditMode,
                state.dragState != null,
                state.destination,
            ) {
                detectTapGestures(
                    onDoubleTap = {
                        if (state.destination == LauncherDestination.HOME && !state.isEditMode && state.dragState == null) {
                            onExecuteGesture(settings.doubleTapAction)
                        }
                    },
                    onLongPress = {
                        if (state.destination == LauncherDestination.HOME && state.dragState == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSetEditMode(!state.isEditMode)
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        dragDeltaY = 0f
                        verticalGestureHandled = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        dragDeltaY += dragAmount
                        if (!verticalGestureHandled &&
                            currentIsHomeDestination &&
                            !currentIsEditMode &&
                            !currentIsDragging &&
                            !currentIsMinusOne
                        ) {
                            if (dragDeltaY < -regularSwipeThresholdPx) {
                                verticalGestureHandled = true
                                change.consume()
                                onExecuteGesture(currentSwipeUpAction)
                            } else if (dragDeltaY > regularSwipeThresholdPx * 1.35f) {
                                verticalGestureHandled = true
                                change.consume()
                                onExecuteGesture(currentSwipeDownAction)
                            }
                        }
                    },
                    onDragEnd = {
                        dragDeltaY = 0f
                        verticalGestureHandled = false
                    },
                    onDragCancel = {
                        dragDeltaY = 0f
                        verticalGestureHandled = false
                    },
                )
            }
            .pointerInput(settings.twoFingerSpreadAction) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentIsHomeDestination) return@awaitEachGesture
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
            .displayCutoutPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Floating Drop Bar when dragging an app/shortcut
            AnimatedVisibility(
                visible = state.dragState != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
            ) {
                DragTopActionBar(
                    dragState = state.dragState,
                    dropTargets = dropTargets,
                )
            }

            if (!state.isDefaultLauncher && !state.isEditMode && state.dragState == null) {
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
                userScrollEnabled = state.destination == LauncherDestination.HOME && state.dragState == null && !state.isEditMode,
                beyondViewportPageCount = 1,
                flingBehavior = PagerDefaults.flingBehavior(state = pagerState),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        dropTargets.desktopAreaBounds = coords.boundsInRoot()
                    },
            ) { page ->
                val isUtilityPage = hasMinusOne && page == 0
                val pageModifier = Modifier
                    .fillMaxSize()
                    .pagerTransitionEffect(
                        pagerState = pagerState,
                        page = page,
                        effect = settings.desktopTransition,
                        gentleUtilityPage = isUtilityPage,
                    )

                if (isUtilityPage) {
                    MinusOneUtilityPage(
                        state = state,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onNavigate = onNavigate,
                        onOpenControlCenter = onOpenControlCenter,
                        onRefreshWeather = onRefreshWeather,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSystemSettings = onOpenSystemSettings,
                        onOpenClock = onOpenClock,
                        onUpdateHubNote = onUpdateHubNote,
                        modifier = pageModifier,
                    )
                } else {
                    val desktopPageIdx = when {
                        useLoopMultiplier -> page % desktopCount
                        hasMinusOne -> page - 1
                        else -> page
                    }
                    val pageItems = remember(state.desktopItems, desktopPageIdx) {
                        state.desktopItems.filter { it.pageIndex == desktopPageIdx }
                    }
                    DesktopPageContent(
                        pageIndex = desktopPageIdx,
                        items = pageItems,
                        appMap = appMap,
                        state = state,
                        widgetHost = widgetHost,
                        dropTargets = dropTargets,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onOpenFolder = onOpenFolder,
                        onRemoveItem = onRemoveDesktopItem,
                        onNavigate = onNavigate,
                        onOpenClock = onOpenClock,
                        onRefreshWeather = onRefreshWeather,
                        onRefreshTelemetry = onRefreshTelemetry,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSystemSettings = onOpenSystemSettings,
                        onRequestSetDefaultLauncher = onRequestSetDefaultLauncher,
                        onDismissOnboarding = onDismissOnboarding,
                        onStartDragDesktopItem = onStartDragDesktopItem,
                        modifier = pageModifier,
                    )
                }
            }

            // Page indicator dots
            val displayDotCount = desktopCount + if (hasMinusOne) 1 else 0
            val activeDotIndex = when {
                hasMinusOne -> pagerState.currentPage.coerceIn(0, displayDotCount - 1)
                useLoopMultiplier -> pagerState.currentPage % desktopCount
                else -> pagerState.currentPage.coerceIn(0, displayDotCount - 1)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until displayDotCount) {
                    val isCurrent = i == activeDotIndex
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
                visible = state.isEditMode && state.dragState == null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                DesktopEditModeBar(
                    currentDesktopPage = state.activeDesktopPage,
                    totalDesktopPages = desktopCount,
                    isDefaultHomePage = state.activeDesktopPage == settings.defaultHomePageIndex,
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
                    onRemovePage = { onRemoveDesktopPage(state.activeDesktopPage) },
                    onSetHomePage = { onSetDefaultHomePage(state.activeDesktopPage) },
                    onDone = { onSetEditMode(false) },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            if (settings.dockEnabled) {
                LauncherDockBar(
                    dockApps = state.dockApps,
                    dockStyle = settings.dockStyle,
                    dockSlotCount = settings.dockSlotCount,
                    dockPagesCount = settings.dockPagesCount,
                    dockSwipeUpShortcuts = settings.dockSwipeUpShortcuts,
                    showLabels = settings.showDockLabels,
                    shapeStyle = settings.iconShape,
                    frameStyle = settings.iconFrame,
                    showNotificationDots = settings.showNotificationDots,
                    badgeStyle = settings.notificationBadgeStyle,
                    unreadCounts = state.unreadBadgeCounts,
                    lockedPackages = settings.lockedPackages,
                    labelSizeSp = settings.labelSizeSp,
                    labelColor = settings.labelColorMode.color ?: tokens.accentPrimary,
                    dropTargets = dropTargets,
                    isEditMode = state.isEditMode,
                    dragState = state.dragState,
                    loadIcon = loadIcon,
                    getCachedIcon = getCachedIcon,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = { app -> onLongPressApp(app, null) },
                    onStartDragDockApp = onStartDragDockApp,
                    onDockSwipeUp = onDockSwipeUp,
                    onEditDock = onEditDock,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            } else if (!state.isEditMode) {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun DragTopActionBar(
    dragState: com.example.viewmodel.LauncherDragState?,
    dropTargets: LauncherDropTargets,
) {
    val tokens = LocalAliumTokens.current
    val liftPx = with(LocalDensity.current) { 28.dp.toPx() }
    val pointer = dragState?.pointerInRoot?.let { p ->
        p.copy(y = (p.y - liftPx).coerceAtLeast(0f))
    } ?: Offset.Zero
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (dragState?.desktopItemId != null || dragState?.fromDockIndex != null) {
            DropActionPill(
                actionKey = "remove",
                icon = Icons.Rounded.RemoveCircleOutline,
                label = "Remove",
                color = tokens.accentPrimary,
                pointer = pointer,
                dropTargets = dropTargets,
                modifier = Modifier.weight(1f),
            )
        }
        if (dragState?.app != null) {
            DropActionPill(
                actionKey = "info",
                icon = Icons.Rounded.Info,
                label = "App Info",
                color = tokens.accentSecondary,
                pointer = pointer,
                dropTargets = dropTargets,
                modifier = Modifier.weight(1f),
            )
            if (!dragState.app.isSystemApp) {
                DropActionPill(
                    actionKey = "uninstall",
                    icon = Icons.Rounded.Delete,
                    label = "Uninstall",
                    color = MaterialTheme.colorScheme.error,
                    pointer = pointer,
                    dropTargets = dropTargets,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DropActionPill(
    actionKey: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    pointer: Offset,
    dropTargets: LauncherDropTargets,
    modifier: Modifier = Modifier,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val hovered = bounds != Rect.Zero && bounds.contains(pointer)
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .onGloballyPositioned { coords ->
                bounds = coords.boundsInRoot()
                dropTargets.topActionBounds[actionKey] = bounds
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (hovered) color.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.65f))
            .border(
                width = if (hovered) 2.dp else 1.dp,
                color = if (hovered) color else color.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DesktopPageContent(
    pageIndex: Int,
    items: List<DesktopItem>,
    appMap: Map<String, InstalledAppInfo>,
    state: LauncherUiState,
    widgetHost: LauncherWidgetHost,
    dropTargets: LauncherDropTargets,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo, String?) -> Unit,
    onOpenFolder: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onOpenClock: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onRequestSetDefaultLauncher: () -> Unit,
    onDismissOnboarding: () -> Unit,
    onStartDragDesktopItem: (DesktopItem, InstalledAppInfo?, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val resolvedLabelColor = settings.labelColorMode.color ?: tokens.accentPrimary
    val builtInWidgets = items.filterIsInstance<DesktopItem.BuiltInWidget>()
    val systemWidgets = items.filterIsInstance<DesktopItem.SystemWidget>()
    val gridEntries = items.filter { it !is DesktopItem.BuiltInWidget && it !is DesktopItem.SystemWidget }
    val cols = settings.desktopColumns.coerceIn(4, 5)

    val slottedMap = remember(gridEntries) {
        val map = mutableMapOf<Int, DesktopItem>()
        var fallback = 0
        gridEntries.forEach { item ->
            val rawSlot = when (item) {
                is DesktopItem.AppShortcut -> item.slotIndex
                is DesktopItem.AppFolder -> item.slotIndex
                else -> -1
            }
            var target = if (rawSlot >= 0) rawSlot else fallback
            while (target in map) target++
            map[target] = item
            fallback = target + 1
        }
        map.toMap()
    }
    val minSlots = if (state.isEditMode || state.dragState != null) cols * 4 else cols * 3
    val highestSlot = maxOf(minSlots - 1, slottedMap.keys.maxOrNull() ?: 0)
    val rowCount = (highestSlot / cols) + 1

    val liftPx = with(LocalDensity.current) { 28.dp.toPx() }
    val dragPointer = state.dragState?.pointerInRoot?.let { p ->
        p.copy(y = (p.y - liftPx).coerceAtLeast(0f))
    }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (pageIndex == 0 && !settings.onboardingCompleted && !state.isEditMode && state.dragState == null) {
            item(key = "onboarding_card") {
                FirstRunSetupCard(
                    isDefaultLauncher = state.isDefaultLauncher,
                    notificationsGranted = state.notificationAccessGranted,
                    onSetDefault = onRequestSetDefaultLauncher,
                    onEnableNotifications = { onNavigate(LauncherDestination.SETTINGS) },
                    onOpenThemes = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                    onDismiss = onDismissOnboarding,
                )
            }
        }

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

        items(rowCount, key = { r -> "slot_row_${pageIndex}_$r" }) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (col in 0 until cols) {
                    val slotIdx = rowIndex * cols + col
                    val entry = slottedMap[slotIdx]
                    var cellBounds by remember(pageIndex, slotIdx) { mutableStateOf(Rect.Zero) }
                    val isBeingDragged = entry != null && state.dragState?.desktopItemId == entry.id
                    val isHoverTarget = dragPointer != null &&
                        cellBounds != Rect.Zero &&
                        cellBounds.contains(dragPointer) &&
                        !isBeingDragged

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 86.dp)
                            .zIndex(if (isBeingDragged) 2f else 0f)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                cellBounds = rect
                                dropTargets.slotBounds[pageIndex to slotIdx] = rect
                            }
                            .then(
                                when {
                                    isHoverTarget -> Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(tokens.accentPrimary.copy(alpha = 0.28f))
                                        .border(1.8.dp, tokens.accentPrimary, RoundedCornerShape(18.dp))
                                    state.dragState != null && entry == null -> Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                    isBeingDragged -> Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                    else -> Modifier
                                },
                            )
                            .then(
                                if (entry != null) {
                                    val shortcutApp = if (entry is DesktopItem.AppShortcut) {
                                        appMap["${entry.packageName}/${entry.activityName}"]
                                    } else {
                                        null
                                    }
                                    val currentEditMode by rememberUpdatedState(state.isEditMode)
                                    val currentEntry by rememberUpdatedState(entry)
                                    val currentShortcutApp by rememberUpdatedState(shortcutApp)
                                    // Do NOT include state.isEditMode in pointerInput keys so toggling edit mode on drag start never cancels the gesture!
                                    Modifier.pointerInput(entry.id, shortcutApp?.componentKey) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val startPos = down.position
                                            val editModeAtDown = currentEditMode
                                            val timeout = if (editModeAtDown) 140L else viewConfig.longPressTimeoutMillis
                                            var releasedCleanly = false
                                            var movedBeforeTimeout = false
                                            var quickEditDrag = false
                                            var upConsumedByChild = false

                                            val timerResult = withTimeoutOrNull(timeout) {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull Unit
                                                    if (!ch.pressed) {
                                                        upConsumedByChild = ch.isConsumed
                                                        releasedCleanly = true
                                                        return@withTimeoutOrNull Unit
                                                    }
                                                    val dist = (ch.position - startPos).getDistance()
                                                    if (editModeAtDown && dist > 16f) {
                                                        quickEditDrag = true
                                                        return@withTimeoutOrNull Unit
                                                    } else if (!editModeAtDown && (ch.isConsumed || dist > viewConfig.touchSlop * 1.8f)) {
                                                        movedBeforeTimeout = true
                                                        return@withTimeoutOrNull Unit
                                                    }
                                                }
                                            }

                                            if (releasedCleanly) {
                                                if (!upConsumedByChild && !movedBeforeTimeout) {
                                                    val targetEntry = currentEntry
                                                    when (targetEntry) {
                                                        is DesktopItem.AppShortcut -> currentShortcutApp?.let { app ->
                                                            onLaunchApp(app, cellBounds)
                                                        }
                                                        is DesktopItem.AppFolder -> onOpenFolder(targetEntry.id)
                                                        else -> Unit
                                                    }
                                                }
                                                return@awaitEachGesture
                                            }

                                            if (movedBeforeTimeout) {
                                                return@awaitEachGesture
                                            }

                                            // Long-press timeout expired (timerResult == null) or quickEditDrag in edit mode
                                            if (timerResult == null || quickEditDrag) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                var dragStarted = false
                                                val targetEntry = currentEntry
                                                val targetApp = currentShortcutApp
                                                if (quickEditDrag) {
                                                    dragStarted = true
                                                    onStartDragDesktopItem(targetEntry, targetApp, cellBounds.topLeft + startPos)
                                                }
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) {
                                                        if (!dragStarted) {
                                                            if (targetApp != null) {
                                                                onLongPressApp(targetApp, targetEntry.id)
                                                            } else if (targetEntry is DesktopItem.AppFolder) {
                                                                onOpenFolder(targetEntry.id)
                                                            }
                                                        }
                                                        break
                                                    }
                                                    val dist = (ch.position - startPos).getDistance()
                                                    if (!dragStarted && dist > 18f) {
                                                        dragStarted = true
                                                        val rootPos = cellBounds.topLeft + ch.position
                                                        onStartDragDesktopItem(targetEntry, targetApp, rootPos)
                                                    }
                                                    if (dragStarted) {
                                                        ch.consume()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (entry) {
                            is DesktopItem.AppShortcut -> {
                                val app = appMap["${entry.packageName}/${entry.activityName}"]
                                if (app != null && !isBeingDragged) {
                                    val isNew = app.packageName !in settings.seenPackages &&
                                        app.firstInstallTime > 0L &&
                                        (System.currentTimeMillis() - app.firstInstallTime) < 48L * 3600L * 1000L
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppIconTile(
                                            app = app,
                                            iconSize = settings.iconSizeDp.dp,
                                            shapeStyle = settings.iconShape,
                                            frameStyle = settings.iconFrame,
                                            showLabel = settings.showDesktopLabels,
                                            showNotificationDot = settings.showNotificationDots,
                                            badgeStyle = settings.notificationBadgeStyle,
                                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                                            isNewInstall = isNew,
                                            isLocked = app.packageName in settings.lockedPackages,
                                            labelSizeSp = settings.labelSizeSp,
                                            labelColor = resolvedLabelColor,
                                            loadIcon = loadIcon,
                                            getCachedIcon = getCachedIcon,
                                            customLabel = entry.customLabel,
                                            onClick = { onLaunchApp(app, cellBounds) },
                                            onLongClick = { onLongPressApp(app, entry.id) },
                                            clickableEnabled = false,
                                            modifier = Modifier.fillMaxWidth(),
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
                                if (!isBeingDragged) {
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
                                        getCachedIcon = getCachedIcon,
                                        onClick = { onOpenFolder(entry.id) },
                                        onRemove = { onRemoveItem(entry.id) },
                                        clickableEnabled = false,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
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
private fun FirstRunSetupCard(
    isDefaultLauncher: Boolean,
    notificationsGranted: Boolean,
    onSetDefault: () -> Unit,
    onEnableNotifications: () -> Unit,
    onOpenThemes: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.glassSurface)
            .border(1.dp, tokens.accentPrimary.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Welcome to Alium Nova 2.0.3",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.accentPrimary,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("Got it")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SetupStepChip(
                label = if (isDefaultLauncher) "Default Set" else "1. Default Home",
                done = isDefaultLauncher,
                onClick = onSetDefault,
                modifier = Modifier.weight(1f),
            )
            SetupStepChip(
                label = if (notificationsGranted) "Badges On" else "2. Badges",
                done = notificationsGranted,
                onClick = onEnableNotifications,
                modifier = Modifier.weight(1f),
            )
            SetupStepChip(
                label = "3. Themes",
                done = false,
                onClick = onOpenThemes,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SetupStepChip(
    label: String,
    done: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Row(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (done) tokens.accentPrimary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (done) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DesktopFolderTile(
    folder: DesktopItem.AppFolder,
    folderApps: List<InstalledAppInfo>,
    iconSize: androidx.compose.ui.unit.Dp,
    folderStyle: FolderStyle,
    showLabel: Boolean,
    labelSizeSp: Int,
    labelColor: Color,
    isEditMode: Boolean,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    clickableEnabled: Boolean = true,
    modifier: Modifier = Modifier,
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
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(if (clickableEnabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 4.dp),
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
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (miniApp != null) {
                                        var bmp by remember(miniApp.componentKey) {
                                            mutableStateOf(getCachedIcon?.invoke(miniApp.packageName, miniApp.activityName))
                                        }
                                        LaunchedEffect(miniApp.componentKey) {
                                            if (bmp == null) {
                                                bmp = loadIcon(miniApp.packageName, miniApp.activityName)
                                            }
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherDockBar(
    dockApps: List<InstalledAppInfo>,
    dockStyle: DockStyle,
    dockSlotCount: Int,
    dockPagesCount: Int,
    dockSwipeUpShortcuts: Map<String, String>,
    showLabels: Boolean,
    shapeStyle: IconShapeStyle,
    frameStyle: IconFrameStyle,
    showNotificationDots: Boolean,
    badgeStyle: NotificationBadgeStyle,
    unreadCounts: Map<String, Int>,
    lockedPackages: Set<String>,
    labelSizeSp: Int,
    labelColor: Color,
    dropTargets: LauncherDropTargets,
    isEditMode: Boolean,
    dragState: LauncherDragState?,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragDockApp: (InstalledAppInfo, Int, Offset) -> Unit,
    onDockSwipeUp: (InstalledAppInfo) -> Unit,
    onEditDock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val density = LocalDensity.current
    val isDragging = dragState != null
    val liftPx = with(density) { 28.dp.toPx() }
    val dockSwipeThresholdPx = with(density) { 48.dp.toPx() }
    val dragPointer = dragState?.pointerInRoot?.let { p ->
        p.copy(y = (p.y - liftPx).coerceAtLeast(0f))
    }

    val dockPages = remember(dockApps, dockSlotCount, dockPagesCount) {
        val chunked = dockApps.chunked(dockSlotCount.coerceIn(4, 5))
        List(dockPagesCount.coerceIn(1, 3)) { idx -> chunked.getOrNull(idx).orEmpty() }
    }
    val dockPagerState = rememberPagerState(pageCount = { dockPages.size })

    LaunchedEffect(dockPagerState.currentPage) {
        dropTargets.currentDockPage = dockPagerState.currentPage
    }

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                dropTargets.dockAreaBounds = coords.boundsInRoot()
            }
            .then(dockModifier)
            .then(
                if (isDragging) {
                    Modifier.border(1.5.dp, tokens.accentPrimary.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("launcher_dock"),
    ) {
        HorizontalPager(
            state = dockPagerState,
            userScrollEnabled = dockPages.size > 1 && !isDragging,
            modifier = Modifier.fillMaxWidth(),
        ) { dPage ->
            val pageApps = dockPages[dPage]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (slot in 0 until dockSlotCount) {
                    val app = pageApps.getOrNull(slot)
                    val globalSlotIdx = dPage * dockSlotCount + slot
                    val hasCustomSwipeShortcut = app != null && app.componentKey in dockSwipeUpShortcuts
                    var dockCellBounds by remember(globalSlotIdx) { mutableStateOf(Rect.Zero) }
                    val isBeingDragged = dragState?.fromDockIndex == globalSlotIdx
                    val isHoverTarget = dragPointer != null &&
                        dockCellBounds != Rect.Zero &&
                        dockCellBounds.contains(dragPointer) &&
                        !isBeingDragged
                    val currentEditMode by rememberUpdatedState(isEditMode)
                    val currentApp by rememberUpdatedState(app)
                    val currentCustomSwipe by rememberUpdatedState(hasCustomSwipeShortcut)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                dockCellBounds = rect
                                dropTargets.dockSlotBounds[globalSlotIdx] = rect
                            }
                            .then(
                                when {
                                    isHoverTarget -> Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(tokens.accentPrimary.copy(alpha = 0.28f))
                                        .border(1.8.dp, tokens.accentPrimary, RoundedCornerShape(16.dp))
                                    isDragging && app == null -> Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                                    isBeingDragged -> Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                    else -> Modifier
                                },
                            )
                            .then(
                                if (app != null) {
                                    Modifier.pointerInput(globalSlotIdx, app.componentKey) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val startPos = down.position
                                            val editModeAtDown = currentEditMode
                                            val timeout = if (editModeAtDown) 140L else viewConfig.longPressTimeoutMillis
                                            var releasedCleanly = false
                                            var movedBeforeTimeout = false
                                            var quickEditDrag = false
                                            var customSwipeTriggered = false
                                            var upConsumedByChild = false

                                            val timerResult = withTimeoutOrNull(timeout) {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull Unit
                                                    if (!ch.pressed) {
                                                        upConsumedByChild = ch.isConsumed
                                                        releasedCleanly = true
                                                        return@withTimeoutOrNull Unit
                                                    }
                                                    val delta = ch.position - startPos
                                                    val dist = delta.getDistance()
                                                    if (currentCustomSwipe && !editModeAtDown &&
                                                        delta.y < -dockSwipeThresholdPx &&
                                                        abs(delta.y) > abs(delta.x) * 1.2f
                                                    ) {
                                                        customSwipeTriggered = true
                                                        ch.consume()
                                                        currentApp?.let(onDockSwipeUp)
                                                        return@withTimeoutOrNull Unit
                                                    }
                                                    if (editModeAtDown && dist > 16f) {
                                                        quickEditDrag = true
                                                        return@withTimeoutOrNull Unit
                                                    } else if (!editModeAtDown && (ch.isConsumed || dist > viewConfig.touchSlop * 1.8f)) {
                                                        movedBeforeTimeout = true
                                                        return@withTimeoutOrNull Unit
                                                    }
                                                }
                                            }

                                            if (customSwipeTriggered || movedBeforeTimeout) {
                                                return@awaitEachGesture
                                            }

                                            if (releasedCleanly) {
                                                if (!upConsumedByChild) {
                                                    currentApp?.let { target ->
                                                        onLaunchApp(target, dockCellBounds)
                                                    }
                                                }
                                                return@awaitEachGesture
                                            }

                                            if (timerResult == null || quickEditDrag) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                var dragStarted = false
                                                val targetApp = currentApp ?: return@awaitEachGesture
                                                if (quickEditDrag) {
                                                    dragStarted = true
                                                    onStartDragDockApp(targetApp, globalSlotIdx, dockCellBounds.topLeft + startPos)
                                                }
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) {
                                                        if (!dragStarted) {
                                                            onLongPressApp(targetApp)
                                                        }
                                                        break
                                                    }
                                                    val dist = (ch.position - startPos).getDistance()
                                                    if (!dragStarted && dist > 18f) {
                                                        dragStarted = true
                                                        onStartDragDockApp(targetApp, globalSlotIdx, dockCellBounds.topLeft + ch.position)
                                                    }
                                                    if (dragStarted) {
                                                        ch.consume()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Modifier.combinedClickable(
                                        onClick = {},
                                        onLongClick = onEditDock,
                                    )
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (app != null && !isBeingDragged) {
                            AppIconTile(
                                app = app,
                                iconSize = 48.dp,
                                shapeStyle = shapeStyle,
                                frameStyle = frameStyle,
                                showLabel = showLabels,
                                showNotificationDot = showNotificationDots,
                                badgeStyle = badgeStyle,
                                unreadCount = unreadCounts[app.packageName] ?: 0,
                                isLocked = app.packageName in lockedPackages,
                                labelSizeSp = labelSizeSp,
                                labelColor = labelColor,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onClick = { onLaunchApp(app, dockCellBounds) },
                                onLongClick = { onLongPressApp(app) },
                                clickableEnabled = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            Spacer(modifier = Modifier.size(48.dp))
                        }
                    }
                }
            }
        }
        if (dockPages.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                for (i in dockPages.indices) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = if (i == dockPagerState.currentPage) 12.dp else 5.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == dockPagerState.currentPage) tokens.accentPrimary
                                else Color.White.copy(alpha = 0.35f),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MinusOneUtilityPage(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onOpenControlCenter: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshTelemetry: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onOpenClock: () -> Unit,
    onUpdateHubNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val context = androidx.compose.ui.platform.LocalContext.current
    var noteDraft by remember(state.settings.quickHubNote) { mutableStateOf(state.settings.quickHubNote) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Weather, storage & quick controls",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onOpenControlCenter,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(tokens.glassSurface)
                        .border(1.dp, tokens.glassBorder, CircleShape),
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = "Control Center", tint = tokens.accentPrimary)
                }
                IconButton(
                    onClick = { onNavigate(LauncherDestination.SETTINGS) },
                    modifier = Modifier
                        .size(44.dp)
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
            onRefreshWeather = onRefreshWeather,
        )

        // Live Notification Digest Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.glassSurface)
                .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = tokens.accentPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Notification Digest",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!state.notificationAccessGranted) {
                    TextButton(
                        onClick = { AliumNotificationListenerService.openNotificationListenerSettings(context) },
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Text("Enable")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            if (!state.notificationAccessGranted) {
                Text(
                    text = "Allow Notification Access for live unread counts (up to 99+) and message previews here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (state.notificationDigest.isEmpty()) {
                Text(
                    text = "All caught up! No unread notifications.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                state.notificationDigest.take(4).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (item.count > 99) "99+" else item.count.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.accentPrimary.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        StorageHubSummaryCard(
            usedGb = state.telemetry.usedStorageGb,
            totalGb = state.telemetry.totalStorageGb,
            onRefresh = onRefreshTelemetry,
            onOpenStorageInspector = { onNavigate(LauncherDestination.STORAGE_INSPECTOR) },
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

        // Quick Hub Notes Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(tokens.glassSurface)
                .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = tokens.accentPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Notes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (noteDraft != state.settings.quickHubNote) {
                    TextButton(onClick = { onUpdateHubNote(noteDraft) }) {
                        Text("Save")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                placeholder = { Text("Jot down a quick reminder…") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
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
                            badgeStyle = state.settings.notificationBadgeStyle,
                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                            isLocked = app.packageName in state.settings.lockedPackages,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onClick = { onLaunchApp(app, null) },
                            onLongClick = {},
                            modifier = Modifier.weight(1f),
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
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

@Composable
private fun StorageHubSummaryCard(
    usedGb: Float,
    totalGb: Float,
    onRefresh: () -> Unit,
    onOpenStorageInspector: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val safeTotal = totalGb.coerceAtLeast(1f)
    val used = usedGb.coerceIn(0f, safeTotal)
    val free = (safeTotal - used).coerceAtLeast(0f)
    val progress = (used / safeTotal).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.glassSurface)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenStorageInspector)
            .padding(16.dp)
            .testTag("hub_storage_summary_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tokens.accentPrimary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Storage Inspector",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = String.format(
                        java.util.Locale.US,
                        "%.1f GB free of %.0f GB",
                        free,
                        safeTotal,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh storage summary",
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(tokens.accentPrimary, tokens.accentSecondary),
                        ),
                    ),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%.1f GB used", used),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Inspect Apps & Cache",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentPrimary,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
