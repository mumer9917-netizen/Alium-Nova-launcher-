package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import com.example.model.DrawerLayoutMode
import com.example.model.InstalledAppInfo
import com.example.model.SmartCategory
import com.example.ui.components.AppIconTile
import com.example.ui.components.pagerTransitionEffect
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherDestination
import com.example.viewmodel.LauncherUiState
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    var selectedCategory by remember { mutableStateOf<SmartCategory?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(settings.autoOpenDrawerSearch) {
        if (settings.autoOpenDrawerSearch) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    BackHandler(enabled = selectedCategory != null) {
        selectedCategory = null
    }

    val filteredApps = remember(state.visibleApps, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isBlank()) state.visibleApps
        else state.visibleApps.filter { matchesFuzzyAppQuery(it, trimmed) }
    }

    val drawerBgColor = MaterialTheme.colorScheme.background.copy(
        alpha = settings.drawerTransparency.coerceIn(0.65f, 0.98f),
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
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
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to home",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search apps or initials (e.g. wa)…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.accentPrimary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentPrimary,
                    unfocusedBorderColor = tokens.glassBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(searchFocusRequester)
                    .testTag("drawer_search_input"),
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = { onNavigate(LauncherDestination.HIDDEN_VAULT) }) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Hidden Apps Vault",
                    tint = tokens.accentPrimary,
                )
            }
            IconButton(onClick = { onNavigate(LauncherDestination.SETTINGS) }) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Launcher Settings",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrawerLayoutMode.entries.forEach { mode ->
                val selected = settings.drawerLayoutMode == mode
                FilterChip(
                    selected = selected,
                    onClick = {
                        selectedCategory = null
                        onSelectLayoutMode(mode)
                    },
                    label = { Text(mode.title, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = tokens.accentPrimary.copy(alpha = 0.22f),
                        selectedLabelColor = tokens.accentPrimary,
                    ),
                    modifier = Modifier.testTag("drawer_mode_${mode.name}"),
                )
            }
        }

        if (searchQuery.isBlank() &&
            settings.showFrequentInDrawer &&
            settings.drawerLayoutMode != DrawerLayoutMode.SMART_FOLDERS &&
            state.frequentApps.isNotEmpty()
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Frequent (hold & drag to Home)",
                style = MaterialTheme.typography.labelMedium,
                color = tokens.accentPrimary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                items(state.frequentApps, key = { "freq_${it.componentKey}" }) { app ->
                    DrawerDraggableAppTile(
                        app = app,
                        iconSize = 48.dp,
                        state = state,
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
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (searchQuery.isNotBlank()) {
            VerticalAppGrid(
                apps = filteredApps,
                columns = settings.drawerColumns,
                state = state,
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
                        state = state,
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
                        state = state,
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
                        state = state,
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
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onLaunchApp: (InstalledAppInfo, Rect?) -> Unit,
    onLongPressApp: (InstalledAppInfo) -> Unit,
    onStartDragFromDrawer: (InstalledAppInfo, Offset) -> Unit,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    val haptic = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val dragThresholdPx = with(LocalDensity.current) { 10.dp.toPx() }
    var tileBounds by remember(app.componentKey) { mutableStateOf(Rect.Zero) }
    val isNew = remember(app.packageName, settings.seenPackages, app.firstInstallTime) {
        app.packageName !in settings.seenPackages &&
            app.firstInstallTime > 0L &&
            (System.currentTimeMillis() - app.firstInstallTime) < 48L * 3600L * 1000L
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                tileBounds = coords.boundsInRoot()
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
                            onLaunchApp(app, tileBounds)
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
                                val rootPos = tileBounds.topLeft + ch.position
                                onStartDragFromDrawer(app, rootPos)
                                ch.consume()
                                break
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIconTile(
            app = app,
            iconSize = iconSize,
            shapeStyle = settings.iconShape,
            frameStyle = settings.iconFrame,
            showLabel = true,
            showNotificationDot = settings.showNotificationDots,
            badgeStyle = settings.notificationBadgeStyle,
            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
            isNewInstall = isNew,
            isLocked = app.packageName in settings.lockedPackages,
            labelSizeSp = settings.labelSizeSp,
            loadIcon = loadIcon,
            getCachedIcon = getCachedIcon,
            onClick = { onLaunchApp(app, tileBounds) },
            onLongClick = { onLongPressApp(app) },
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
    state: LauncherUiState,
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(apps, key = { it.componentKey }) { app ->
            DrawerDraggableAppTile(
                app = app,
                iconSize = state.settings.iconSizeDp.dp,
                state = state,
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
    state: LauncherUiState,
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

    Row(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns.coerceIn(4, 5)),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(apps, key = { it.componentKey }) { app ->
                DrawerDraggableAppTile(
                    app = app,
                    iconSize = state.settings.iconSizeDp.dp,
                    state = state,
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
            Column(
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.take(18).forEach { letter ->
                    Text(
                        text = letter.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = tokens.accentPrimary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val targetIdx = apps.indexOfFirst {
                                    it.label.startsWith(letter, ignoreCase = true)
                                }
                                if (targetIdx >= 0) {
                                    scope.launch { gridState.animateScrollToItem(targetIdx) }
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Paged3DAppDrawer(
    apps: List<InstalledAppInfo>,
    columns: Int,
    state: LauncherUiState,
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
                    .pagerTransitionEffect(pagerState, page, state.settings.drawerTransition),
                contentPadding = PaddingValues(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(pageApps, key = { it.componentKey }) { app ->
                    DrawerDraggableAppTile(
                        app = app,
                        iconSize = state.settings.iconSizeDp.dp,
                        state = state,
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
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indices) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (i == pagerState.currentPage) 16.dp else 7.dp, 7.dp)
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
    state: LauncherUiState,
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
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onSelectCategory(null) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to folders")
                }
                Icon(
                    selectedCategory.icon,
                    contentDescription = null,
                    tint = selectedCategory.badgeColor,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${selectedCategory.title} (${catApps.size})",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            VerticalAppGrid(
                apps = catApps,
                columns = state.settings.drawerColumns,
                state = state,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.glassSurface)
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
                        .clickable { onSelectCategory(category) }
                        .padding(16.dp)
                        .testTag("smart_folder_${category.name}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(category.badgeColor.copy(alpha = 0.2f)),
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
                            Column {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${apps.size} apps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.FolderSpecial,
                            contentDescription = "Open smart folder",
                            tint = tokens.accentPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        apps.take(4).forEach { app ->
                            DrawerDraggableAppTile(
                                app = app,
                                iconSize = 46.dp,
                                state = state,
                                loadIcon = loadIcon,
                                getCachedIcon = getCachedIcon,
                                onLaunchApp = onLaunchApp,
                                onLongPressApp = onLongPressApp,
                                onStartDragFromDrawer = onStartDragFromDrawer,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat((4 - apps.take(4).size).coerceAtLeast(0)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

fun matchesFuzzyAppQuery(app: InstalledAppInfo, rawQuery: String): Boolean {
    val q = rawQuery.trim().lowercase()
    if (q.isEmpty()) return true
    val lowerLabel = app.label.lowercase()
    if (lowerLabel.contains(q) || app.packageName.lowercase().contains(q)) return true

    // Initials match (e.g. "ps" -> "Play Store", "yt" -> "YouTube")
    val words = lowerLabel.split(' ', '-', '_').filter { it.isNotEmpty() }
    val wordInitials = words.map { it.first() }.joinToString("")
    if (wordInitials.startsWith(q)) return true

    // CamelCase / uppercase initials (e.g. "wa" -> "WhatsApp")
    val camelInitials = app.label.filter { it.isUpperCase() }.lowercase()
    if (camelInitials.length >= 2 && camelInitials.startsWith(q)) return true

    // In-order subsequence match for short queries (<= 4 chars)
    if (q.length in 2..4) {
        var qi = 0
        for (ch in lowerLabel) {
            if (ch == q[qi]) {
                qi++
                if (qi == q.length) return true
            }
        }
    }
    return false
}
