package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.AppQuickShortcutInfo
import com.example.model.BuiltInWidgetType
import com.example.model.DesktopItem
import com.example.model.FolderStyle
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.SystemWidgetProviderInfo
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.AppPickerTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: InstalledAppInfo,
    desktopItemId: String?,
    isInDock: Boolean,
    isLocked: Boolean,
    hasCustomIcon: Boolean,
    dockSwipeUpAppLabel: String?,
    quickShortcuts: List<AppQuickShortcutInfo>,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onLaunchQuickShortcut: (String) -> Unit,
    onAppInfo: () -> Unit,
    onAddToDesktop: () -> Unit,
    onRenameShortcut: (() -> Unit)?,
    onChangeCustomIcon: () -> Unit,
    onResetCustomIcon: (() -> Unit)?,
    onAssignDockSwipeUp: (() -> Unit)?,
    onMoveLeft: (() -> Unit)?,
    onMoveRight: (() -> Unit)?,
    onRemoveFromDesktop: (() -> Unit)?,
    onToggleDock: () -> Unit,
    onCreateFolder: () -> Unit,
    onToggleLockApp: () -> Unit,
    onHideApp: () -> Unit,
    onUninstall: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.category.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (desktopItemId != null && onMoveLeft != null && onMoveRight != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row {
                        IconButton(onClick = onMoveLeft) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Move shortcut earlier")
                        }
                        IconButton(onClick = onMoveRight) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Move shortcut later")
                        }
                    }
                }
            }

            if (quickShortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Quick Shortcuts",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickShortcuts.forEach { shortcut ->
                        Row(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.accentPrimary.copy(alpha = 0.14f))
                                .border(1.dp, tokens.glassBorder, RoundedCornerShape(14.dp))
                                .clickable { onLaunchQuickShortcut(shortcut.id) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = shortcut.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ContextActionRow(Icons.Rounded.OpenInNew, "Open App", onClick = onLaunch)
            ContextActionRow(Icons.Rounded.Info, "App Info & Storage", onClick = onAppInfo)
            if (desktopItemId == null) {
                ContextActionRow(Icons.Rounded.AddToHomeScreen, "Pin to Home Screen", onClick = onAddToDesktop)
            } else {
                if (onRenameShortcut != null) {
                    ContextActionRow(Icons.Rounded.Edit, "Rename Shortcut", onClick = onRenameShortcut)
                }
                ContextActionRow(
                    Icons.Rounded.RemoveCircleOutline,
                    "Remove from Home Screen",
                    onClick = { onRemoveFromDesktop?.invoke() },
                )
            }
            ContextActionRow(
                Icons.Rounded.AddPhotoAlternate,
                if (hasCustomIcon) "Change Custom Icon" else "Pick Custom Icon Photo",
                onClick = onChangeCustomIcon,
            )
            if (hasCustomIcon && onResetCustomIcon != null) {
                ContextActionRow(Icons.Rounded.Close, "Reset Custom Icon", onClick = onResetCustomIcon)
            }
            ContextActionRow(
                Icons.Rounded.Dock,
                if (isInDock) "Remove from Dock" else "Pin to Dock",
                onClick = onToggleDock,
            )
            if (isInDock && onAssignDockSwipeUp != null) {
                ContextActionRow(
                    Icons.Rounded.SwipeUp,
                    if (dockSwipeUpAppLabel != null) "Dock Swipe-Up: $dockSwipeUpAppLabel" else "Set Dock Swipe-Up App",
                    onClick = onAssignDockSwipeUp,
                )
            }
            ContextActionRow(Icons.Rounded.CreateNewFolder, "Create Folder with App", onClick = onCreateFolder)
            ContextActionRow(
                if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                if (isLocked) "Remove App Lock" else "Lock App (PIN/Pattern/Biometric)",
                onClick = onToggleLockApp,
            )
            ContextActionRow(Icons.Rounded.VisibilityOff, "Hide App in Vault", onClick = onHideApp)
            if (!app.isSystemApp) {
                ContextActionRow(
                    Icons.Rounded.Delete,
                    "Uninstall App",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onUninstall,
                )
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RenameShortcutDialog(
    currentLabel: String,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(currentLabel) { mutableStateOf(currentLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Shortcut") },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Custom label (leave blank to reset)") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun FolderPopupDialog(
    folder: DesktopItem.AppFolder,
    appsInFolder: List<InstalledAppInfo>,
    shapeStyle: IconShapeStyle,
    frameStyle: IconFrameStyle,
    folderStyle: FolderStyle,
    folderColumns: Int,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onRemoveApp: (String) -> Unit,
    onRenameFolder: (String) -> Unit,
    onAddAppsClick: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    var renaming by remember { mutableStateOf(false) }
    var draftName by remember(folder.name) { mutableStateOf(folder.name) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val scale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "folder_popup_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "folder_popup_alpha",
    )

    val bgColor = when (folderStyle) {
        FolderStyle.FROSTED_GLASS -> MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        FolderStyle.ACCENT_TINT -> tokens.accentPrimary.copy(alpha = 0.22f)
        FolderStyle.DARK_MATTE -> Color(0xFF0E131D).copy(alpha = 0.96f)
        FolderStyle.MINIMAL_OUTLINE -> Color.Black.copy(alpha = 0.72f)
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .scale(scale)
                .alpha(alpha)
                .clip(RoundedCornerShape(28.dp))
                .background(bgColor)
                .border(1.5.dp, tokens.glassBorder, RoundedCornerShape(28.dp))
                .padding(20.dp)
                .testTag("folder_popup_dialog"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (renaming) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = {
                        onRenameFolder(draftName)
                        renaming = false
                    }) {
                        Text("Save")
                    }
                } else {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { renaming = true }
                            .padding(vertical = 4.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row {
                        IconButton(onClick = onAddAppsClick) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add app to folder")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close folder")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            if (appsInFolder.isEmpty()) {
                Text(
                    text = "Tap + to add apps into this folder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(folderColumns.coerceIn(3, 4)),
                    modifier = Modifier.heightIn(max = 320.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(appsInFolder, key = { it.componentKey }) { app ->
                        AppIconTile(
                            app = app,
                            iconSize = 52.dp,
                            shapeStyle = shapeStyle,
                            frameStyle = frameStyle,
                            showLabel = true,
                            showNotificationDot = false,
                            loadIcon = loadIcon,
                            onClick = {
                                onDismiss()
                                onLaunchApp(app)
                            },
                            onLongClick = { onRemoveApp(app.componentKey) },
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tip: Long-press an app to remove from folder, tap title to rename.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun DesktopEditModeBar(
    currentDesktopPage: Int,
    totalDesktopPages: Int,
    isDefaultHomePage: Boolean,
    onWallpapers: () -> Unit,
    onThemes: () -> Unit,
    onWidgets: () -> Unit,
    onEffects: () -> Unit,
    onSettings: () -> Unit,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onSetHomePage: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tokens.glassSurface)
            .border(1.dp, tokens.glassBorder, RoundedCornerShape(22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("desktop_edit_bar"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Customize Page ${currentDesktopPage + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = "Drag Home or Dock icons to move, swap or folder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onDone,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.heightIn(min = 38.dp),
            ) {
                Text("Done", maxLines = 1)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onSetHomePage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 38.dp),
            ) {
                Icon(
                    Icons.Rounded.Home,
                    contentDescription = null,
                    tint = if (isDefaultHomePage) tokens.accentPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDefaultHomePage) "Default" else "Set Home",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (totalDesktopPages > 1) {
                OutlinedButton(
                    onClick = onRemovePage,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp),
                ) {
                    Text("- Page", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(
                onClick = onAddPage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp),
            ) {
                Text("+ Page", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            EditActionButton(Icons.Rounded.Wallpaper, "Walls", onWallpapers, Modifier.weight(1f))
            EditActionButton(Icons.Rounded.Palette, "Themes", onThemes, Modifier.weight(1f))
            EditActionButton(Icons.Rounded.Widgets, "Widgets", onWidgets, Modifier.weight(1f))
            EditActionButton(Icons.Rounded.AutoAwesome, "Effects", onEffects, Modifier.weight(1f))
            EditActionButton(Icons.Rounded.Settings, "Settings", onSettings, Modifier.weight(1f))
        }
    }
}

@Composable
private fun EditActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tokens.accentPrimary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tokens.accentPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(3.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransitionEffectsPickerSheet(
    currentEffect: TransitionEffect,
    onSelect: (TransitionEffect) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("3D Transition Effects", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            TransitionEffect.entries.forEach { effect ->
                val selected = effect == currentEffect
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) tokens.accentPrimary.copy(alpha = 0.14f)
                            else Color.Transparent,
                        )
                        .clickable {
                            onSelect(effect)
                            onDismiss()
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(effect.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            effect.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.accentPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    systemProviders: List<SystemWidgetProviderInfo>,
    onAddBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onAddSystemWidget: (SystemWidgetProviderInfo) -> Unit,
    onAddAppShortcut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    var tab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Add Widgets & Shortcuts", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("Alium Widgets", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text("System (${systemProviders.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (tab == 0) {
                BuiltInWidgetType.entries.forEach { widgetType ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { onAddBuiltInWidget(widgetType) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(widgetType.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                widgetType.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.accentPrimary)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 290.dp)) {
                    if (systemProviders.isEmpty()) {
                        item {
                            Text(
                                "No third-party Android widgets detected on this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    } else {
                        items(systemProviders, key = { it.providerComponent.flattenToShortString() }) { provider ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                    .clickable { onAddSystemWidget(provider) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        provider.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        provider.packageName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = tokens.accentPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    onDismiss()
                    onAddAppShortcut()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pin Installed App to Page")
            }
        }
    }
}

@Composable
fun AppPickerDialog(
    target: AppPickerTarget,
    apps: List<InstalledAppInfo>,
    selectedKeys: Set<String>,
    onToggleApp: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val title = when (target) {
        is AppPickerTarget.AddToDesktopPage -> "Pin App to Page ${target.pageIndex + 1}"
        is AppPickerTarget.EditDock -> "Customize Dock Apps"
        is AppPickerTarget.AddToFolder -> "Add Apps to Folder"
        is AppPickerTarget.AssignDockSwipeUp -> "Pick Swipe-Up Launch App"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(apps, key = { it.componentKey }) { app ->
                    val checked = app.componentKey in selectedKeys
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleApp(app) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (checked) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
    )
}

@Composable
fun LockedAppAuthDialog(
    app: InstalledAppInfo,
    lockMode: VaultLockMode,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onVerifyPattern: (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pinDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unlock ${app.label}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (lockMode == VaultLockMode.PATTERN_3X3) {
                    Text("Draw your pattern to open", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    PatternLockPad(
                        onPatternComplete = { digits ->
                            if (onVerifyPattern(digits)) onUnlocked()
                            else errorMsg = "Incorrect pattern"
                        },
                    )
                } else {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { next ->
                            if (next.length <= 4 && next.all { it.isDigit() }) {
                                pinDraft = next
                                errorMsg = null
                                if (next.length == 4) {
                                    if (onVerifyPin(next)) onUnlocked()
                                    else {
                                        errorMsg = "Incorrect PIN"
                                        pinDraft = ""
                                    }
                                }
                            }
                        },
                        label = { Text("Enter 4-digit PIN") },
                        singleLine = true,
                    )
                }
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error)
                }
                if (biometricEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = {
                        launchBiometricUnlock(
                            context = context,
                            title = "Unlock ${app.label}",
                            subtitle = "Verify with fingerprint or biometrics",
                            onSuccess = onUnlocked,
                            onError = { msg -> errorMsg = msg },
                        )
                    }) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Use Fingerprint")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun AccessibilityPromptDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enable Lock Screen Gesture") },
        text = {
            Text(
                "To lock your screen with Double-Tap, enable 'Alium Nova' under Android Accessibility Settings. It is only used when you trigger the lock gesture.",
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onOpenSettings()
            }) { Text("Open Accessibility") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not Now") }
        },
    )
}
