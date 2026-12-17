package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContactsAndStorageHelper
import com.example.model.AppStorageInfo
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.StorageOverviewSummary
import com.example.model.StorageSortMode
import com.example.model.computeStorageOverviewSummary
import com.example.model.filterAndSortStorageApps
import com.example.ui.components.FramedAppIconBitmap
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassChip
import com.example.ui.components.LiquidGlassIconButton
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.components.iconShapeFor
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherUiState
import java.util.Locale

@Composable
fun StorageInspectorScreen(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap? = { _, _ -> null },
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAppStorageInfo: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val tokens = LocalAliumTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(StorageSortMode.LARGEST) }
    var hideSystemApps by remember { mutableStateOf(true) }

    val summary = remember(state.appStorageList, state.telemetry) {
        computeStorageOverviewSummary(
            apps = state.appStorageList,
            totalStorageGb = state.telemetry.totalStorageGb,
            usedStorageGb = state.telemetry.usedStorageGb,
        )
    }

    val filteredApps = remember(state.appStorageList, searchQuery, sortMode, hideSystemApps) {
        filterAndSortStorageApps(
            apps = state.appStorageList,
            query = searchQuery,
            sortMode = sortMode,
            hideSystemApps = hideSystemApps,
        )
    }

    val maxDisplayedBytes = remember(filteredApps) {
        filteredApps.maxOfOrNull { it.totalBytes }?.coerceAtLeast(1L) ?: 1L
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("storage_inspector_screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                LiquidGlassIconButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Storage Inspector",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (summary.appCount > 0) {
                            "${summary.appCount} apps analyzed • ${formatBytes(summary.totalAppsFootprintBytes)}"
                        } else {
                            "Analyze app sizes & reclaim cache"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            LiquidGlassIconButton(
                onClick = onRefresh,
                icon = Icons.Rounded.Refresh,
                contentDescription = "Refresh sizes",
                tint = tokens.accentPrimary,
                variant = LiquidGlassVariant.ACCENT_TINT,
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "storage_hero") {
                StorageOverviewHeroCard(
                    summary = summary,
                    totalStorageGb = state.telemetry.totalStorageGb,
                    usedStorageGb = state.telemetry.usedStorageGb,
                    usageStatsGranted = state.usageStatsGranted,
                    onOpenSystemStorage = { ContactsAndStorageHelper.openSystemStorageSettings(context) },
                )
            }

            if (!state.usageStatsGranted) {
                item(key = "usage_access_banner") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        variant = LiquidGlassVariant.ACCENT_TINT,
                        elevation = 8.dp,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Text(
                            text = "Unlock Exact Cache & User Data",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Currently estimating APK base sizes. Grant Usage Access to measure exact app cache & user data.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LiquidGlassPillButton(
                            text = "Grant Usage Access",
                            onClick = { ContactsAndStorageHelper.openUsageStatsSettings(context) },
                            variant = LiquidGlassVariant.PRIMARY,
                        )
                    }
                }
            }

            item(key = "storage_controls") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Search installed apps…",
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
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                variant = LiquidGlassVariant.CLEAR_GLASS,
                                elevation = 8.dp,
                            ),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StorageSortMode.entries.forEach { mode ->
                            LiquidGlassChip(
                                label = mode.title,
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                shape = RoundedCornerShape(50),
                            )
                        }
                        LiquidGlassChip(
                            label = if (hideSystemApps) "User Apps" else "All Apps",
                            selected = !hideSystemApps,
                            onClick = { hideSystemApps = !hideSystemApps },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }

            item(key = "storage_list_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Showing ${filteredApps.size} apps • Tap any app to clear cache",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (state.isLoadingStorage) {
                item(key = "storage_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = tokens.accentPrimary)
                    }
                }
            } else if (filteredApps.isEmpty()) {
                item(key = "storage_empty") {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 6.dp,
                        contentPadding = PaddingValues(24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching apps found",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try clearing the filter or switching from User Apps to All Apps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filteredApps.take(80), key = { it.packageName }) { item ->
                    AppStorageRowCard(
                        item = item,
                        maxBytes = maxDisplayedBytes,
                        usageStatsGranted = state.usageStatsGranted,
                        iconShape = state.settings.iconShape,
                        iconFrame = state.settings.iconFrame,
                        loadIcon = loadIcon,
                        getCachedIcon = getCachedIcon,
                        onClick = { onOpenAppStorageInfo(item.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageOverviewHeroCard(
    summary: StorageOverviewSummary,
    totalStorageGb: Float,
    usedStorageGb: Float,
    usageStatsGranted: Boolean,
    onOpenSystemStorage: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val safeTotalGb = totalStorageGb.coerceAtLeast(1f)
    val usedProgress = (usedStorageGb / safeTotalGb).coerceIn(0f, 1f)
    val cacheColor = Color(0xFFF59E0B)
    val totalMeasured = summary.totalAppsFootprintBytes.coerceAtLeast(1L).toFloat()
    val codeRatio = (summary.totalAppBytes / totalMeasured).coerceIn(0f, 1f)
    val dataRatio = (summary.totalDataBytes / totalMeasured).coerceIn(0f, 1f)
    val cacheRatio = (summary.totalCacheBytes / totalMeasured).coerceIn(0f, 1f)

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("storage_overview_card"),
        shape = RoundedCornerShape(24.dp),
        variant = LiquidGlassVariant.CLEAR_GLASS,
        elevation = 8.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device Storage",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f GB used of %.0f GB", usedStorageGb, totalStorageGb),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(50),
                            variant = LiquidGlassVariant.ACCENT_TINT,
                            elevation = 2.dp,
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f GB Free", summary.freeStorageGb),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.accentPrimary,
                        maxLines = 1,
                    )
                }
            }

        // Device total used bar
        LinearProgressIndicator(
            progress = { usedProgress },
            color = tokens.accentPrimary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
        )

        // Segmented app footprint breakdown bar (APK vs Data vs Cache)
        if (summary.totalAppsFootprintBytes > 0L) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
            ) {
                if (codeRatio > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(codeRatio)
                            .fillMaxHeight()
                            .background(tokens.accentPrimary),
                    )
                }
                if (dataRatio > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(dataRatio)
                            .fillMaxHeight()
                            .background(tokens.accentSecondary),
                    )
                }
                if (cacheRatio > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(cacheRatio)
                            .fillMaxHeight()
                            .background(cacheColor),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StorageBreakdownPill(
                label = "App APK",
                value = formatBytes(summary.totalAppBytes),
                dotColor = tokens.accentPrimary,
                modifier = Modifier.weight(1f),
            )
            StorageBreakdownPill(
                label = "User Data",
                value = if (usageStatsGranted) formatBytes(summary.totalDataBytes) else "Locked",
                dotColor = tokens.accentSecondary,
                modifier = Modifier.weight(1f),
            )
            StorageBreakdownPill(
                label = "Cache",
                value = if (usageStatsGranted) formatBytes(summary.totalCacheBytes) else "Locked",
                dotColor = cacheColor,
                modifier = Modifier.weight(1f),
            )
        }

            LiquidGlassPillButton(
                text = "Open Android Storage Manager",
                icon = Icons.Rounded.CleaningServices,
                onClick = onOpenSystemStorage,
                variant = LiquidGlassVariant.CLEAR_GLASS,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StorageBreakdownPill(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(14.dp),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                elevation = 2.dp,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AppStorageRowCard(
    item: AppStorageInfo,
    maxBytes: Long,
    usageStatsGranted: Boolean,
    iconShape: IconShapeStyle,
    iconFrame: IconFrameStyle,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)?,
    onClick: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val iconCacheVersion = com.example.ui.components.LocalIconCacheVersion.current
    val shape = remember(iconShape) { iconShapeFor(iconShape) }
    var iconBitmap by remember(item.packageName, item.activityName, iconFrame, iconCacheVersion) {
        mutableStateOf(getCachedIcon?.invoke(item.packageName, item.activityName))
    }
    LaunchedEffect(item.packageName, item.activityName, iconFrame, iconCacheVersion) {
        val cached = getCachedIcon?.invoke(item.packageName, item.activityName)
        if (cached != null) {
            if (iconBitmap !== cached) iconBitmap = cached
        } else {
            iconBitmap = loadIcon(item.packageName, item.activityName)
        }
    }

    val heavyCache = usageStatsGranted && item.cacheBytes >= 50L * 1024L * 1024L
    val ratio = (item.totalBytes.toFloat() / maxBytes.toFloat()).coerceIn(0.03f, 1f)

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        variant = LiquidGlassVariant.CLEAR_GLASS,
        elevation = 4.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                FramedAppIconBitmap(
                    bitmap = iconBitmap,
                    contentDescription = item.label,
                    iconSize = 44.dp,
                    shape = shape,
                    frameStyle = iconFrame,
                    accentPrimary = tokens.accentPrimary,
                    accentSecondary = tokens.accentSecondary,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (item.isSystemApp) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SYS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val detail = if (usageStatsGranted) {
                        "APK ${formatBytes(item.appBytes)} • Data ${formatBytes(item.dataBytes)} • Cache ${formatBytes(item.cacheBytes)}"
                    } else {
                        item.packageName
                    }
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (heavyCache) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatBytes(item.totalBytes),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = tokens.accentPrimary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = "Open storage settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        LinearProgressIndicator(
            progress = { ratio },
            color = if (heavyCache) Color(0xFFF59E0B) else tokens.accentPrimary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
        )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val kb = bytes / 1024f
    val mb = kb / 1024f
    return when {
        mb >= 1024f -> String.format(Locale.US, "%.2f GB", mb / 1024f)
        mb >= 1f -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1f))
    }
}
