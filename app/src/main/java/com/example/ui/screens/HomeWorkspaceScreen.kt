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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.model.DeviceTelemetry
import com.example.model.DiyThemeConfig
import com.example.model.DockStyle
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LauncherSettings
import com.example.model.NotificationBadgeStyle
import com.example.model.WeatherInfo
import com.example.model.isNewInstallActive
import com.example.model.nextNewBadgeExpiryMillis
import com.example.service.AliumNotificationListenerService
import com.example.ui.components.AppIconTile
import com.example.ui.components.ClockWeatherWidget
import com.example.ui.components.DesktopEditModeBar
import com.example.ui.components.DesktopSearchBarWidget
import com.example.ui.components.DeviceStatsWidget
import com.example.ui.components.FramedAppIconBitmap
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.components.ProceduralWallpaperCanvas
import com.example.ui.components.QuickTogglesWidget
import com.example.ui.components.iconShapeFor
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.pagerTransitionEffect
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherDragState
import com.example.viewmodel.LauncherUiState
import com.example.widget.LauncherWidgetHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
    dimAlpha: Float,
    diyTheme: DiyThemeConfig = DiyThemeConfig(),
    modifier: Modifier = Modifier,
) {
    val builtIn = remember(wallpaperId) {
        BUILT_IN_WALLPAPERS.firstOrNull { it.id == wallpaperId } ?: BUILT_IN_WALLPAPERS.first()
    }
    Box(modifier = modifier.fillMaxSize()) {
        when {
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
    dragPointerFlow: StateFlow<Offset>,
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

    LaunchedEffect(totalPagerPages) {
        if (totalPagerPages > 0 && pagerState.currentPage >= totalPagerPages) {
            pagerState.scrollToPage(totalPagerPages - 1)
        }
    }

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
    LaunchedEffect(state.dragState != null, totalPagerPages) {
        if (state.dragState == null) return@LaunchedEffect
        val edgePx = with(density) { 40.dp.toPx() }
        dragPointerFlow
            .map { dragPointer ->
                val bounds = dropTargets.desktopAreaBounds
                when {
                    bounds == Rect.Zero -> 0
                    dragPointer.x < bounds.left + edgePx -> -1
                    dragPointer.x > bounds.right - edgePx -> 1
                    else -> 0
                }
            }
            .distinctUntilChanged()
            .collectLatest { edgeDir ->
                if (edgeDir != 0) {
                    delay(420L)
                    while (true) {
                        val target = pagerState.currentPage + edgeDir
                        if (target !in 0 until totalPagerPages) break
                        pagerState.animateScrollToPage(target)
                        delay(550L)
                    }
                }
            }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            val resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            isResumed = resumed
            if (resumed) {
                nowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state.visibleApps, settings.seenPackages, nowMillis, isResumed) {
        if (!isResumed) return@LaunchedEffect
        val nextExpiry = nextNewBadgeExpiryMillis(state.visibleApps, settings.seenPackages, nowMillis)
        if (nextExpiry != null) {
            delay((nextExpiry - nowMillis + 50L).coerceAtLeast(50L))
            nowMillis = System.currentTimeMillis()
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
                    onDoubleTap = if (settings.doubleTapAction != GestureAction.NONE) {
                        {
                            if (state.destination == LauncherDestination.HOME && !state.isEditMode && state.dragState == null) {
                                onExecuteGesture(settings.doubleTapAction)
                            }
                        }
                    } else {
                        null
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
                    dragPointerFlow = dragPointerFlow,
                    dropTargets = dropTargets,
                )
            }

            if (!state.isDefaultLauncher && !state.isEditMode && state.dragState == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .heightIn(min = 48.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            variant = LiquidGlassVariant.CLEAR_GLASS,
                            elevation = 6.dp,
                        )
                        .clickable(onClick = onRequestSetDefaultLauncher)
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                        .testTag("set_default_banner"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Set Alium Nova as Default Home",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                variant = LiquidGlassVariant.ACCENT_TINT,
                                elevation = 3.dp,
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Enable",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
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
                        nowMillis = nowMillis,
                        settings = settings,
                        isEditMode = state.isEditMode,
                        isDragging = state.dragState != null,
                        draggedDesktopItemId = state.dragState?.desktopItemId,
                        unreadBadgeCounts = state.unreadBadgeCounts,
                        weather = state.weather,
                        telemetry = state.telemetry,
                        flashlightOn = state.flashlightOn,
                        isDefaultLauncher = state.isDefaultLauncher,
                        notificationAccessGranted = state.notificationAccessGranted,
                        dragPointerFlow = dragPointerFlow,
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
                    dragPointerFlow = dragPointerFlow,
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
    dragPointerFlow: StateFlow<Offset>,
    dropTargets: LauncherDropTargets,
) {
    val tokens = LocalAliumTokens.current
    val liftPx = with(LocalDensity.current) { 28.dp.toPx() }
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
                dragPointerFlow = dragPointerFlow,
                liftPx = liftPx,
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
                dragPointerFlow = dragPointerFlow,
                liftPx = liftPx,
                dropTargets = dropTargets,
                modifier = Modifier.weight(1f),
            )
            if (!dragState.app.isSystemApp) {
                DropActionPill(
                    actionKey = "uninstall",
                    icon = Icons.Rounded.Delete,
                    label = "Uninstall",
                    color = MaterialTheme.colorScheme.error,
                    dragPointerFlow = dragPointerFlow,
                    liftPx = liftPx,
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
    dragPointerFlow: StateFlow<Offset>,
    liftPx: Float,
    dropTargets: LauncherDropTargets,
    modifier: Modifier = Modifier,
) {
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val rawPointer by dragPointerFlow.collectAsStateWithLifecycle()
    val hovered by remember(liftPx) {
        derivedStateOf {
            bounds != Rect.Zero && bounds.contains(
                rawPointer.copy(y = (rawPointer.y - liftPx).coerceAtLeast(0f)),
            )
        }
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .onGloballyPositioned { coords ->
                bounds = coords.boundsInRoot()
                dropTargets.topActionBounds[actionKey] = bounds
            }
            .liquidGlassSurface(
                shape = RoundedCornerShape(50),
                variant = if (hovered) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                elevation = if (hovered) 10.dp else 6.dp,
                borderWidth = if (hovered) 1.6.dp else 1.dp,
                tintOverride = color,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(17.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DesktopPageContent(
    pageIndex: Int,
    items: List<DesktopItem>,
    appMap: Map<String, InstalledAppInfo>,
    nowMillis: Long,
    settings: LauncherSettings,
    isEditMode: Boolean,
    isDragging: Boolean,
    draggedDesktopItemId: String?,
    unreadBadgeCounts: Map<String, Int>,
    weather: WeatherInfo,
    telemetry: DeviceTelemetry,
    flashlightOn: Boolean,
    isDefaultLauncher: Boolean,
    notificationAccessGranted: Boolean,
    dragPointerFlow: StateFlow<Offset>,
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
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val resolvedLabelColor = settings.labelColorMode.color ?: tokens.accentPrimary
    val builtInWidgets = remember(items) { items.filterIsInstance<DesktopItem.BuiltInWidget>() }
    val systemWidgets = remember(items) { items.filterIsInstance<DesktopItem.SystemWidget>() }
    val gridEntries = remember(items) {
        items.filter { it !is DesktopItem.BuiltInWidget && it !is DesktopItem.SystemWidget }
    }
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
    val minSlots = if (isEditMode || isDragging) cols * 4 else cols * 3
    val highestSlot = maxOf(minSlots - 1, slottedMap.keys.maxOrNull() ?: 0)
    val rowCount = (highestSlot / cols) + 1

    val liftPx = with(LocalDensity.current) { 28.dp.toPx() }

    LazyColumn(
        modifier = modifier.padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (pageIndex == 0 && !settings.onboardingCompleted && !isEditMode && !isDragging) {
            item(key = "onboarding_card") {
                FirstRunSetupCard(
                    isDefaultLauncher = isDefaultLauncher,
                    notificationsGranted = notificationAccessGranted,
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
                    weather = weather,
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
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        surfaceAlphaOverride = 0.48f,
                        elevation = 6.dp,
                    ),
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
                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .clickable { onRemoveItem(sysWidget.id) }
                            .padding(6.dp),
                        contentAlignment = Alignment.TopEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove system widget",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        items(builtInWidgets, key = { it.id }) { widget ->
            Box {
                when (widget.widgetType) {
                    BuiltInWidgetType.CLOCK_WEATHER -> ClockWeatherWidget(
                        clockStyle = settings.clockStyle,
                        weather = weather,
                        useFahrenheit = settings.useFahrenheit,
                        onClockClick = onOpenClock,
                        onRefreshWeather = onRefreshWeather,
                    )
                    BuiltInWidgetType.SEARCH_BAR -> DesktopSearchBarWidget(
                        onSearchClick = { onNavigate(LauncherDestination.GLOBAL_SEARCH) },
                        onThemesClick = { onNavigate(LauncherDestination.THEMES_AND_ICONS) },
                    )
                    BuiltInWidgetType.DEVICE_STATS -> DeviceStatsWidget(
                        telemetry = telemetry,
                        onRefresh = onRefreshTelemetry,
                    )
                    BuiltInWidgetType.QUICK_TOGGLES -> QuickTogglesWidget(
                        flashlightOn = flashlightOn,
                        onToggleFlashlight = onToggleFlashlight,
                        onOpenSettingsAction = onOpenSystemSettings,
                    )
                }
                if (isEditMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .clickable { onRemoveItem(widget.id) }
                            .padding(4.dp),
                        contentAlignment = Alignment.TopEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove widget",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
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
                    val shortcutApp = if (entry is DesktopItem.AppShortcut) {
                        appMap["${entry.packageName}/${entry.activityName}"]
                    } else {
                        null
                    }
                    val hasRenderableEntry = when (entry) {
                        is DesktopItem.AppShortcut -> shortcutApp != null
                        is DesktopItem.AppFolder -> true
                        else -> false
                    }
                    var cellBounds by remember(pageIndex, slotIdx) { mutableStateOf(Rect.Zero) }
                    DisposableEffect(pageIndex, slotIdx) {
                        onDispose {
                            dropTargets.slotBounds.remove(pageIndex to slotIdx)
                        }
                    }
                    val isBeingDragged = hasRenderableEntry && entry != null && draggedDesktopItemId == entry.id

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 86.dp)
                            .zIndex(if (isBeingDragged) 2f else 0f)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                if (cellBounds != rect) cellBounds = rect
                                if (dropTargets.slotBounds[pageIndex to slotIdx] != rect) {
                                    dropTargets.slotBounds[pageIndex to slotIdx] = rect
                                }
                            }
                            .then(
                                if (entry != null && hasRenderableEntry) {
                                    val currentEditMode by rememberUpdatedState(isEditMode)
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
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (isDragging) {
                            DragSlotHighlightBox(
                                isBeingDragged = isBeingDragged,
                                hasRenderableEntry = hasRenderableEntry,
                                cornerRadius = 18.dp,
                                liftPx = liftPx,
                                boundsProvider = { cellBounds },
                                dragPointerFlow = dragPointerFlow,
                                accentPrimary = tokens.accentPrimary,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        when (entry) {
                            is DesktopItem.AppShortcut -> {
                                val app = appMap["${entry.packageName}/${entry.activityName}"]
                                if (app != null && !isBeingDragged) {
                                    val isNew = isNewInstallActive(
                                        packageName = app.packageName,
                                        seenPackages = settings.seenPackages,
                                        firstInstallTime = app.firstInstallTime,
                                        nowMillis = nowMillis,
                                    )
                                    val removeShortcut = remember(entry.id, onRemoveItem) { { onRemoveItem(entry.id) } }
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.TopCenter,
                                    ) {
                                        AppIconTile(
                                            app = app,
                                            iconSize = settings.iconSizeDp.dp,
                                            shapeStyle = settings.iconShape,
                                            frameStyle = settings.iconFrame,
                                            showLabel = settings.showDesktopLabels,
                                            showNotificationDot = settings.showNotificationDots,
                                            badgeStyle = settings.notificationBadgeStyle,
                                            unreadCount = unreadBadgeCounts[app.packageName] ?: 0,
                                            isNewInstall = isNew,
                                            isLocked = app.packageName in settings.lockedPackages,
                                            labelSizeSp = settings.labelSizeSp,
                                            labelColor = resolvedLabelColor,
                                            loadIcon = loadIcon,
                                            getCachedIcon = getCachedIcon,
                                            customLabel = entry.customLabel,
                                            clickableEnabled = false,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        if (isEditMode) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .minimumInteractiveComponentSize()
                                                    .clickable(onClick = removeShortcut),
                                                contentAlignment = Alignment.TopEnd,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error),
                                                    contentAlignment = Alignment.Center,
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
                            }

                            is DesktopItem.AppFolder -> {
                                if (!isBeingDragged) {
                                    val folderApps = remember(entry.appComponentKeys, appMap) {
                                        entry.appComponentKeys.mapNotNull { appMap[it] }
                                    }
                                    val removeFolder = remember(entry.id, onRemoveItem) { { onRemoveItem(entry.id) } }
                                    DesktopFolderTile(
                                        folder = entry,
                                        folderApps = folderApps,
                                        iconSize = settings.iconSizeDp.dp,
                                        folderStyle = settings.folderStyle,
                                        showLabel = settings.showDesktopLabels,
                                        labelSizeSp = settings.labelSizeSp,
                                        labelColor = resolvedLabelColor,
                                        isEditMode = isEditMode,
                                        loadIcon = loadIcon,
                                        getCachedIcon = getCachedIcon,
                                        onRemove = removeFolder,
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
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        variant = LiquidGlassVariant.ACCENT_TINT,
        elevation = 8.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Welcome to Alium Nova",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.accentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onDismiss,
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Got it", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SetupStepChip(
                label = if (isDefaultLauncher) "Default Set" else "1. Home",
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
    LiquidGlassChip(
        label = label,
        selected = done,
        onClick = onClick,
        icon = if (done) Icons.Rounded.CheckCircle else null,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier,
    )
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
    onClick: () -> Unit = {},
    onRemove: () -> Unit = {},
    clickableEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val folderBg = remember(folderStyle, tokens.glassSurface, tokens.accentPrimary) {
        when (folderStyle) {
            FolderStyle.FROSTED_GLASS -> tokens.glassSurface
            FolderStyle.ACCENT_TINT -> tokens.accentPrimary.copy(alpha = 0.22f)
            FolderStyle.DARK_MATTE -> Color(0xFF0E131D).copy(alpha = 0.85f)
            FolderStyle.MINIMAL_OUTLINE -> Color.Black.copy(alpha = 0.32f)
        }
    }
    val folderShape = remember { RoundedCornerShape(18.dp) }
    val miniIconShape = remember { RoundedCornerShape(6.dp) }
    val tileShape = remember { RoundedCornerShape(16.dp) }
    val previewApps = remember(folderApps) { folderApps.take(4) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(tileShape)
            .then(if (clickableEnabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box {
            val folderModifier = when (folderStyle) {
                FolderStyle.FROSTED_GLASS -> Modifier
                    .size(iconSize)
                    .liquidGlassSurface(
                        shape = folderShape,
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 6.dp,
                    )
                FolderStyle.ACCENT_TINT -> Modifier
                    .size(iconSize)
                    .liquidGlassSurface(
                        shape = folderShape,
                        variant = LiquidGlassVariant.ACCENT_TINT,
                        elevation = 6.dp,
                    )
                FolderStyle.DARK_MATTE, FolderStyle.MINIMAL_OUTLINE -> Modifier
                    .size(iconSize)
                    .clip(folderShape)
                    .background(folderBg)
                    .border(1.dp, tokens.glassBorder, folderShape)
            }
            Box(
                modifier = folderModifier.padding(6.dp),
            ) {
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
                                        val iconCacheVersion = com.example.ui.components.LocalIconCacheVersion.current
                                        var bmp by remember(miniApp.componentKey, iconCacheVersion) {
                                            mutableStateOf(getCachedIcon?.invoke(miniApp.packageName, miniApp.activityName))
                                        }
                                        LaunchedEffect(miniApp.componentKey, iconCacheVersion) {
                                            val cached = getCachedIcon?.invoke(miniApp.packageName, miniApp.activityName)
                                            if (cached != null) {
                                                if (bmp !== cached) bmp = cached
                                            } else {
                                                bmp = loadIcon(miniApp.packageName, miniApp.activityName)
                                            }
                                        }
                                        FramedAppIconBitmap(
                                            bitmap = bmp,
                                            contentDescription = miniApp.label,
                                            iconSize = (iconSize - 18.dp) / 2,
                                            shape = miniIconShape,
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
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.error),
                        contentAlignment = Alignment.Center,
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
    dragPointerFlow: StateFlow<Offset>,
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

    val dockPages = remember(dockApps, dockSlotCount, dockPagesCount) {
        val chunked = dockApps.chunked(dockSlotCount.coerceIn(4, 5))
        List(dockPagesCount.coerceIn(1, 3)) { idx -> chunked.getOrNull(idx).orEmpty() }
    }
    val dockPagerState = rememberPagerState(pageCount = { dockPages.size })

    LaunchedEffect(dockPagerState.currentPage) {
        dropTargets.currentDockPage = dockPagerState.currentPage
    }

    val dockModifier = when (dockStyle) {
        DockStyle.GLASS_PILL -> Modifier.liquidGlassSurface(
            shape = RoundedCornerShape(30.dp),
            variant = LiquidGlassVariant.CLEAR_GLASS,
            elevation = 10.dp,
        )
        DockStyle.FULL_FROSTED -> Modifier.liquidGlassSurface(
            shape = RoundedCornerShape(22.dp),
            variant = LiquidGlassVariant.CLEAR_GLASS,
            surfaceAlphaOverride = 0.84f,
            elevation = 8.dp,
        )
        DockStyle.TRANSPARENT -> Modifier
        DockStyle.NEON_BORDER -> Modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(30.dp),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                surfaceAlphaOverride = 0.62f,
                elevation = 8.dp,
                borderWidth = 0.dp,
            )
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(listOf(tokens.accentPrimary, tokens.accentSecondary)),
                shape = RoundedCornerShape(30.dp),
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
                verticalAlignment = Alignment.Top,
            ) {
                for (slot in 0 until dockSlotCount) {
                    val app = pageApps.getOrNull(slot)
                    val globalSlotIdx = dPage * dockSlotCount + slot
                    val hasCustomSwipeShortcut = app != null && app.componentKey in dockSwipeUpShortcuts
                    var dockCellBounds by remember(globalSlotIdx) { mutableStateOf(Rect.Zero) }
                    DisposableEffect(globalSlotIdx) {
                        onDispose {
                            dropTargets.dockSlotBounds.remove(globalSlotIdx)
                        }
                    }
                    val isBeingDragged = dragState?.fromDockIndex == globalSlotIdx
                    val currentEditMode by rememberUpdatedState(isEditMode)
                    val currentApp by rememberUpdatedState(app)
                    val currentCustomSwipe by rememberUpdatedState(hasCustomSwipeShortcut)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                if (dockCellBounds != rect) dockCellBounds = rect
                                if (dropTargets.dockSlotBounds[globalSlotIdx] != rect) {
                                    dropTargets.dockSlotBounds[globalSlotIdx] = rect
                                }
                            }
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
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        if (isDragging) {
                            DragSlotHighlightBox(
                                isBeingDragged = isBeingDragged,
                                hasRenderableEntry = app != null,
                                cornerRadius = 16.dp,
                                liftPx = liftPx,
                                boundsProvider = { dockCellBounds },
                                dragPointerFlow = dragPointerFlow,
                                accentPrimary = tokens.accentPrimary,
                                emptyBorderAlpha = 0.16f,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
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
private fun DragSlotHighlightBox(
    isBeingDragged: Boolean,
    hasRenderableEntry: Boolean,
    cornerRadius: androidx.compose.ui.unit.Dp,
    liftPx: Float,
    boundsProvider: () -> Rect,
    dragPointerFlow: StateFlow<Offset>,
    accentPrimary: Color,
    emptyBorderAlpha: Float = 0.14f,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (isBeingDragged) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(Color.White.copy(alpha = 0.10f)),
        )
        return
    }
    val rawPointer by dragPointerFlow.collectAsStateWithLifecycle()
    val isHoverTarget by remember(liftPx) {
        derivedStateOf {
            val rect = boundsProvider()
            rect != Rect.Zero && rect.contains(
                rawPointer.copy(y = (rawPointer.y - liftPx).coerceAtLeast(0f)),
            )
        }
    }
    val decoModifier = when {
        isHoverTarget -> modifier
            .clip(shape)
            .background(accentPrimary.copy(alpha = 0.28f))
            .border(1.8.dp, accentPrimary, shape)
        !hasRenderableEntry -> modifier
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = emptyBorderAlpha), shape)
        else -> null
    }
    if (decoModifier != null) {
        Box(modifier = decoModifier)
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
                LiquidGlassIconButton(
                    onClick = onOpenControlCenter,
                    contentDescription = "Control Center",
                    icon = Icons.Rounded.Widgets,
                    tint = tokens.accentPrimary,
                )
                LiquidGlassIconButton(
                    onClick = { onNavigate(LauncherDestination.SETTINGS) },
                    contentDescription = "Settings",
                    icon = Icons.Rounded.Settings,
                    tint = tokens.accentPrimary,
                )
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
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = tokens.accentPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Notification Digest",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (!state.notificationAccessGranted) {
                    LiquidGlassPillButton(
                        text = "Enable",
                        variant = LiquidGlassVariant.ACCENT_TINT,
                        onClick = { AliumNotificationListenerService.openNotificationListenerSettings(context) },
                    )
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
        LiquidGlassCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = tokens.accentPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Notes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (noteDraft != state.settings.quickHubNote) {
                    LiquidGlassPillButton(
                        text = "Save",
                        variant = LiquidGlassVariant.PRIMARY,
                        onClick = { onUpdateHubNote(noteDraft) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                placeholder = { Text("Jot down a quick reminder…") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Frequent Apps Card
        if (state.frequentApps.isNotEmpty()) {
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Frequent Apps",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 6.dp,
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick,
        modifier = modifier.heightIn(min = 78.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = title, tint = tokens.accentPrimary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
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

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        onClick = onOpenStorageInspector,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_storage_summary_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(12.dp),
                        variant = LiquidGlassVariant.ACCENT_TINT,
                        elevation = 3.dp,
                    ),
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
            LiquidGlassIconButton(
                onClick = onRefresh,
                contentDescription = "Refresh storage summary",
                icon = Icons.Rounded.Refresh,
                visualSize = 36.dp,
                tint = tokens.accentPrimary,
            )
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
