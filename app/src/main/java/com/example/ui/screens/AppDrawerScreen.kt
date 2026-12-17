package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.DrawerLayoutMode
import com.example.model.InstalledAppInfo
import com.example.model.LauncherSettings
import com.example.model.SmartCategory
import com.example.model.isNewInstallActive
import com.example.model.nextNewBadgeExpiryMillis
import com.example.ui.components.AppIconTile
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.pagerTransitionEffect
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private class TileBoundsRef(var rect: Rect = Rect.Zero)

@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onBack: () -> Unit,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    onNavigate: (LauncherDestination) -> Unit,
    onSelectLayoutMode: (DrawerLayoutMode) -> Unit,
) {
    BackHandler(onBack = onBack)

    val settings = state.settings
    val tokens = LocalAliumTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SmartCategory?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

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

    LaunchedEffect(settings.autoOpenDrawerSearch) {
        if (settings.autoOpenDrawerSearch) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            debouncedQuery = ""
        } else {
            delay(120L)
            debouncedQuery = searchQuery
        }
    }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    val indexedApps = remember(state.visibleApps) {
        state.visibleApps.map(::buildIndexedApp)
    }

    val filteredApps = remember(state.visibleApps, indexedApps, debouncedQuery) {
        val trimmed = debouncedQuery.trim().lowercase()
        if (trimmed.isBlank()) state.visibleApps
        else indexedApps.mapNotNull { entry ->
            if (matchesIndexedAppQuery(entry, trimmed)) entry.app else null
        }
    }

    val drawerBgColor = MaterialTheme.colorScheme.background.copy(
        alpha = settings.drawerTransparency.coerceIn(0.68f, 0.98f),
    )
    val density = LocalDensity.current
    val closeSwipeThresholdPx = with(density) { 54.dp.toPx() }
    val drawerPullNestedScroll = remember(closeSwipeThresholdPx) {
        object : NestedScrollConnection {
            var accumulatedPullDown = 0f

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (available.y > 0f && consumed.y == 0f) {
                        accumulatedPullDown += available.y
                        if (accumulatedPullDown >= closeSwipeThresholdPx) {
                            accumulatedPullDown = 0f
                            onBack()
                        }
                    } else if (available.y < 0f) {
                        accumulatedPullDown = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.y > 1400f && accumulatedPullDown > closeSwipeThresholdPx * 0.35f) {
                    accumulatedPullDown = 0f
                    onBack()
                } else {
                    accumulatedPullDown = 0f
                }
                return Velocity.Zero
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(drawerBgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .nestedScroll(drawerPullNestedScroll)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("app_drawer_screen"),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Liquid Glass Unified Search Pill Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    variant = LiquidGlassVariant.CLEAR_GLASS,
                    elevation = 8.dp,
                )
                .pointerInput(Unit) {
                    var totalDy = 0f
                    var dismissed = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalDy = 0f
                            dismissed = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            totalDy += dragAmount
                            if (!dismissed && totalDy > closeSwipeThresholdPx) {
                                dismissed = true
                                onBack()
                            }
                        },
                    )
                }
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassIconButton(
                onClick = onBack,
                contentDescription = "Back to home",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                visualSize = 40.dp,
                tint = MaterialTheme.colorScheme.onBackground,
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = tokens.accentPrimary,
                    modifier = Modifier.size(19.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search apps or initials…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(tokens.accentPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("drawer_search_input"),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                variant = LiquidGlassVariant.ACCENT_TINT,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = "${filteredApps.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = tokens.accentPrimary,
                        )
                    }
                }
            }

            LiquidGlassIconButton(
                onClick = { onNavigate(LauncherDestination.HIDDEN_VAULT) },
                contentDescription = "Hidden Apps Vault",
                icon = Icons.Rounded.Lock,
                visualSize = 40.dp,
                tint = tokens.accentPrimary,
            )
            LiquidGlassIconButton(
                onClick = { onNavigate(LauncherDestination.SETTINGS) },
                contentDescription = "Launcher Settings",
                icon = Icons.Rounded.Settings,
                visualSize = 40.dp,
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Liquid Glass Segmented Drawer Mode Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    variant = LiquidGlassVariant.CLEAR_GLASS,
                    elevation = 6.dp,
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerLayoutMode.entries.forEach { mode ->
                val selected = settings.drawerLayoutMode == mode
                val (modeIcon, tabLabel) = when (mode) {
                    DrawerLayoutMode.VERTICAL_GRID -> Icons.Rounded.Apps to "All Apps"
                    DrawerLayoutMode.PAGED_3D -> Icons.Rounded.ViewCarousel to "Paged 3D"
                    DrawerLayoutMode.SMART_FOLDERS -> Icons.Rounded.GridView to "Folders"
                }
                LiquidGlassChip(
                    label = tabLabel,
                    selected = selected,
                    icon = modeIcon,
                    iconSize = 15.dp,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    onClick = {
                        selectedCategory = null
                        onSelectLayoutMode(mode)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("drawer_mode_${mode.name}"),
                )
            }
        }

        if (searchQuery.isBlank() &&
            settings.showFrequentInDrawer &&
            settings.drawerLayoutMode != DrawerLayoutMode.SMART_FOLDERS &&
            state.frequentApps.isNotEmpty()
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            LiquidGlassCard(
                shape = RoundedCornerShape(22.dp),
                elevation = 6.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "FREQUENT APPS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                        color = tokens.accentPrimary,
                    )
                    Text(
                        text = "Hold & drag to Home",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.frequentApps, key = { "freq_${it.componentKey}" }) { app ->
                        DrawerDraggableAppTile(
                            app = app,
                            iconSize = 46.dp,
                            nowMillis = nowMillis,
                            settings = settings,
                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onLaunchApp = onLaunchApp,
                            onLongPressApp = onLongPressApp,
                            onStartDragFromDrawer = onStartDragFromDrawer,
                            labelColor = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.width(68.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (debouncedQuery.isNotBlank()) {
            VerticalAppGrid(
                apps = filteredApps,
                columns = settings.drawerColumns,
                nowMillis = nowMillis,
                settings = settings,
                unreadBadgeCounts = state.unreadBadgeCounts,
                loadIcon = loadIcon,
                getCachedIcon = getCachedIcon,
                onLaunchApp = onLaunchApp,
                onLongPressApp = onLongPressApp,
                onStartDragFromDrawer = onStartDragFromDrawer,
                modifier = Modifier.weight(1f),
            )
        } else {
            when (settings.drawerLayoutMode) {
                DrawerLayoutMode.VERTICAL_GRID -> {
                    VerticalAppGridWithFastScroller(
                        apps = filteredApps,
                        columns = settings.drawerColumns,
                        nowMillis = nowMillis,
                        settings = settings,
                        unreadBadgeCounts = state.unreadBadgeCounts,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartDragFromDrawer = onStartDragFromDrawer,
                        modifier = Modifier.weight(1f),
                    )
                }

                DrawerLayoutMode.PAGED_3D -> {
                    Paged3DAppDrawer(
                        apps = filteredApps,
                        columns = settings.drawerColumns,
                        nowMillis = nowMillis,
                        settings = settings,
                        unreadBadgeCounts = state.unreadBadgeCounts,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartDragFromDrawer = onStartDragFromDrawer,
                        modifier = Modifier.weight(1f),
                    )
                }

                DrawerLayoutMode.SMART_FOLDERS -> {
                    SmartFoldersDrawerContent(
                        smartFolders = state.smartFolders,
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        nowMillis = nowMillis,
                        settings = settings,
                        unreadBadgeCounts = state.unreadBadgeCounts,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartDragFromDrawer = onStartDragFromDrawer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerDraggableAppTile(
    app: InstalledAppInfo,
    iconSize: Dp,
    nowMillis: Long,
    settings: LauncherSettings,
    unreadCount: Int,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val dragThresholdPx = with(LocalDensity.current) { 10.dp.toPx() }
    val tileBoundsRef = remember(app.componentKey) { TileBoundsRef() }
    val isNew = isNewInstallActive(
        packageName = app.packageName,
        seenPackages = settings.seenPackages,
        firstInstallTime = app.firstInstallTime,
        nowMillis = nowMillis,
    )

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                tileBoundsRef.rect = coords.boundsInRoot()
            }
            .pointerInput(app.componentKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    var releasedCleanly = false
                    var movedBeforeTimeout = false

                    val timerResult = withTimeoutOrNull(viewConfig.longPressTimeoutMillis) {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull Unit
                            if (!ch.pressed) {
                                releasedCleanly = true
                                return@withTimeoutOrNull Unit
                            }
                            if (ch.isConsumed || (ch.position - startPos).getDistance() > viewConfig.touchSlop * 1.8f) {
                                movedBeforeTimeout = true
                                return@withTimeoutOrNull Unit
                            }
                        }
                    }

                    if (releasedCleanly) {
                        if (!movedBeforeTimeout) {
                            onLaunchApp(app, tileBoundsRef.rect)
                        }
                        return@awaitEachGesture
                    }

                    if (movedBeforeTimeout) {
                        return@awaitEachGesture
                    }

                    if (timerResult == null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        var dragStarted = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                if (!dragStarted) {
                                    onLongPressApp(app)
                                }
                                break
                            }
                            if (!dragStarted && (ch.position - startPos).getDistance() > dragThresholdPx) {
                                dragStarted = true
                                val rootPos = tileBoundsRef.rect.topLeft + ch.position
                                onStartDragFromDrawer(app, rootPos)
                                ch.consume()
                                break
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        AppIconTile(
            app = app,
            iconSize = iconSize,
            shapeStyle = settings.iconShape,
            frameStyle = settings.iconFrame,
            showLabel = true,
            showNotificationDot = settings.showNotificationDots,
            badgeStyle = settings.notificationBadgeStyle,
            unreadCount = unreadCount,
            isNewInstall = isNew,
            isLocked = app.packageName in settings.lockedPackages,
            labelSizeSp = settings.labelSizeSp,
            loadIcon = loadIcon,
            getCachedIcon = getCachedIcon,
            labelColor = labelColor,
            clickableEnabled = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun VerticalAppGrid(
    apps: List<InstalledAppInfo>,
    columns: Int,
    nowMillis: Long,
    settings: LauncherSettings,
    unreadBadgeCounts: Map<String, Int>,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (apps.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No matching apps found",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceIn(4, 5)),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(apps, key = { it.componentKey }) { app ->
            DrawerDraggableAppTile(
                app = app,
                iconSize = settings.iconSizeDp.dp,
                nowMillis = nowMillis,
                settings = settings,
                unreadCount = unreadBadgeCounts[app.packageName] ?: 0,
                loadIcon = loadIcon,
                getCachedIcon = getCachedIcon,
                onLaunchApp = onLaunchApp,
                onLongPressApp = onLongPressApp,
                onStartDragFromDrawer = onStartDragFromDrawer,
                labelColor = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun VerticalAppGridWithFastScroller(
    apps: List<InstalledAppInfo>,
    columns: Int,
    nowMillis: Long,
    settings: LauncherSettings,
    unreadBadgeCounts: Map<String, Int>,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val tokens = LocalAliumTokens.current
    val letters = remember(apps) {
        apps.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }.distinct()
    }
    var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columns.coerceIn(4, 5)),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(apps, key = { it.componentKey }) { app ->
                    DrawerDraggableAppTile(
                        app = app,
                        iconSize = settings.iconSizeDp.dp,
                        nowMillis = nowMillis,
                        settings = settings,
                        unreadCount = unreadBadgeCounts[app.packageName] ?: 0,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartDragFromDrawer = onStartDragFromDrawer,
                        labelColor = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (letters.size > 4) {
                val shownLetters = remember(letters) { letters.take(18) }
                Column(
                    modifier = Modifier
                        .padding(start = 6.dp, top = 8.dp, bottom = 8.dp)
                        .widthIn(min = 32.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            variant = LiquidGlassVariant.CLEAR_GLASS,
                            elevation = 6.dp,
                        )
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .pointerInput(shownLetters, apps) {
                            detectVerticalDragGestures(
                                onDragEnd = { activeScrubLetter = null },
                                onDragCancel = { activeScrubLetter = null },
                            ) { change, _ ->
                                change.consume()
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val frac = (change.position.y / h).coerceIn(0f, 0.999f)
                                val idx = (frac * shownLetters.size).toInt().coerceIn(0, shownLetters.lastIndex)
                                val letter = shownLetters[idx]
                                activeScrubLetter = letter
                                val targetIdx = apps.indexOfFirst { it.label.startsWith(letter, ignoreCase = true) }
                                if (targetIdx >= 0) {
                                    scope.launch { gridState.scrollToItem(targetIdx) }
                                }
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    shownLetters.forEach { letter ->
                        val isHighlighted = activeScrubLetter == letter
                        Text(
                            text = letter.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else tokens.accentPrimary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (isHighlighted) Modifier.background(tokens.accentPrimary) else Modifier,
                                )
                                .clickable {
                                    val targetIdx = apps.indexOfFirst {
                                        it.label.startsWith(letter, ignoreCase = true)
                                    }
                                    if (targetIdx >= 0) {
                                        scope.launch { gridState.animateScrollToItem(targetIdx) }
                                    }
                                }
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        if (activeScrubLetter != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 48.dp)
                    .size(58.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        variant = LiquidGlassVariant.PRIMARY,
                        elevation = 10.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeScrubLetter.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun Paged3DAppDrawer(
    apps: List<InstalledAppInfo>,
    columns: Int,
    nowMillis: Long,
    settings: LauncherSettings,
    unreadBadgeCounts: Map<String, Int>,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageSize = columns.coerceIn(4, 5) * 4
    val pages = remember(apps, pageSize) { apps.chunked(pageSize).ifEmpty { listOf(emptyList()) } }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val tokens = LocalAliumTokens.current

    Column(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            val pageApps = pages[page]
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns.coerceIn(4, 5)),
                modifier = Modifier
                    .fillMaxSize()
                    .pagerTransitionEffect(pagerState, page, settings.drawerTransition),
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(pageApps, key = { it.componentKey }) { app ->
                    DrawerDraggableAppTile(
                        app = app,
                        iconSize = settings.iconSizeDp.dp,
                        nowMillis = nowMillis,
                        settings = settings,
                        unreadCount = unreadBadgeCounts[app.packageName] ?: 0,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = onLongPressApp,
                        onStartDragFromDrawer = onStartDragFromDrawer,
                        labelColor = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in pages.indices) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (i == pagerState.currentPage) 18.dp else 7.dp, 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (i == pagerState.currentPage) tokens.accentPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        ),
                )
            }
        }
    }
}

@Composable
private fun SmartFoldersDrawerContent(
    smartFolders: Map<SmartCategory, List<InstalledAppInfo>>,
    selectedCategory: SmartCategory?,
    onSelectCategory: (SmartCategory?) -> Unit,
    nowMillis: Long,
    settings: LauncherSettings,
    unreadBadgeCounts: Map<String, Int>,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    if (selectedCategory != null) {
        val catApps = smartFolders[selectedCategory].orEmpty()
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 6.dp,
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassIconButton(
                    onClick = { onSelectCategory(null) },
                    contentDescription = "Back to folders",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    visualSize = 38.dp,
                )
                Icon(
                    selectedCategory.icon,
                    contentDescription = null,
                    tint = selectedCategory.badgeColor,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = selectedCategory.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            variant = LiquidGlassVariant.ACCENT_TINT,
                            tintOverride = selectedCategory.badgeColor,
                            elevation = 2.dp,
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${catApps.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = selectedCategory.badgeColor,
                    )
                }
            }
            VerticalAppGrid(
                apps = catApps,
                columns = settings.drawerColumns,
                nowMillis = nowMillis,
                settings = settings,
                unreadBadgeCounts = unreadBadgeCounts,
                loadIcon = loadIcon,
                getCachedIcon = getCachedIcon,
                onLaunchApp = onLaunchApp,
                onLongPressApp = onLongPressApp,
                onStartDragFromDrawer = onStartDragFromDrawer,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(smartFolders.entries.toList(), key = { it.key.name }) { (category, apps) ->
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 6.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onSelectCategory(category) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_folder_${category.name}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .liquidGlassSurface(
                                        shape = RoundedCornerShape(14.dp),
                                        variant = LiquidGlassVariant.ACCENT_TINT,
                                        tintOverride = category.badgeColor,
                                        elevation = 3.dp,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = category.icon,
                                    contentDescription = null,
                                    tint = category.badgeColor,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${apps.size} apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    variant = LiquidGlassVariant.ACCENT_TINT,
                                    elevation = 2.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderSpecial,
                                contentDescription = "Open smart folder",
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val previewApps = remember(apps) { apps.take(4) }
                        previewApps.forEach { app ->
                            DrawerDraggableAppTile(
                                app = app,
                                iconSize = 46.dp,
                                nowMillis = nowMillis,
                                settings = settings,
                                unreadCount = unreadBadgeCounts[app.packageName] ?: 0,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = onLongPressApp,
                                onStartDragFromDrawer = onStartDragFromDrawer,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat((4 - previewApps.size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private data class IndexedApp(
    val app: InstalledAppInfo,
    val lowerLabel: String,
    val lowerPackage: String,
    val wordInitials: String,
    val camelInitials: String,
)

private fun buildIndexedApp(app: InstalledAppInfo): IndexedApp {
    val lowerLabel = app.label.lowercase()
    val wordInitials = buildString {
        var atWordStart = true
        for (ch in lowerLabel) {
            if (ch == ' ' || ch == '-' || ch == '_') {
                atWordStart = true
            } else if (atWordStart) {
                append(ch)
                atWordStart = false
            }
        }
    }
    val camelInitials = buildString {
        for (ch in app.label) {
            if (ch.isUpperCase()) {
                append(ch.lowercaseChar())
            }
        }
    }
    return IndexedApp(
        app = app,
        lowerLabel = lowerLabel,
        lowerPackage = app.packageName.lowercase(),
        wordInitials = wordInitials,
        camelInitials = camelInitials,
    )
}

private fun matchesIndexedAppQuery(entry: IndexedApp, q: String): Boolean {
    if (q.isEmpty()) return true
    if (entry.lowerLabel.contains(q) || entry.lowerPackage.contains(q)) return true
    if (entry.wordInitials.startsWith(q)) return true
    if (entry.camelInitials.length >= 2 && entry.camelInitials.startsWith(q)) return true
    if (q.length in 2..4) {
        var qi = 0
        for (ch in entry.lowerLabel) {
            if (ch == q[qi]) {
                qi++
                if (qi == q.length) return true
            }
        }
    }
    return false
}

fun matchesFuzzyAppQuery(app: InstalledAppInfo, rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return true
    return matchesIndexedAppQuery(buildIndexedApp(app), q)
}
