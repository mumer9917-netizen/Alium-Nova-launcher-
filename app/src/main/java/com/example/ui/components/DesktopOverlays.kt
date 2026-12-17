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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.example.model.AppQuickShortcutInfo
import com.example.model.BuiltInWidgetType
import com.example.model.DesktopItem
import com.example.model.FolderStyle
import com.example.model.IconFrameStyle
import com.example.model.IconPackInfo
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.SystemWidgetProviderInfo
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.AppPickerTarget
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: InstalledAppInfo,
    desktopItemId: String?,
    isInDock: Boolean,
    isLocked: Boolean,
    hasCustomIcon: Boolean,
    hasInstalledIconPacks: Boolean = false,
    dockSwipeUpAppLabel: String?,
    quickShortcuts: List<AppQuickShortcutInfo>,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onLaunchQuickShortcut: (String) -> Unit,
    onAppInfo: () -> Unit,
    onAddToDesktop: () -> Unit,
    onRenameShortcut: (() -> Unit)?,
    onChangeCustomIcon: () -> Unit,
    onChooseIconFromPack: (() -> Unit)? = null,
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
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        LiquidGlassIconButton(
                            onClick = onMoveLeft,
                            contentDescription = "Move shortcut earlier",
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            visualSize = 38.dp,
                        )
                        LiquidGlassIconButton(
                            onClick = onMoveRight,
                            contentDescription = "Move shortcut later",
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            visualSize = 38.dp,
                        )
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
                        LiquidGlassPillButton(
                            text = shortcut.shortLabel,
                            icon = Icons.Rounded.Bolt,
                            variant = LiquidGlassVariant.ACCENT_TINT,
                            onClick = { onLaunchQuickShortcut(shortcut.id) },
                        )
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
            if (hasInstalledIconPacks && onChooseIconFromPack != null) {
                ContextActionRow(
                    Icons.Rounded.Palette,
                    "Choose Icon from Icon Pack",
                    onClick = onChooseIconFromPack,
                )
            }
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
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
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
                .then(
                    when (folderStyle) {
                        FolderStyle.FROSTED_GLASS -> Modifier.liquidGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            variant = LiquidGlassVariant.CLEAR_GLASS,
                            surfaceAlphaOverride = 0.92f,
                            elevation = 14.dp,
                        )
                        FolderStyle.ACCENT_TINT -> Modifier.liquidGlassSurface(
                            shape = RoundedCornerShape(28.dp),
                            variant = LiquidGlassVariant.ACCENT_TINT,
                            elevation = 14.dp,
                        )
                        FolderStyle.DARK_MATTE, FolderStyle.MINIMAL_OUTLINE -> Modifier
                            .clip(RoundedCornerShape(28.dp))
                            .background(bgColor)
                            .border(1.5.dp, tokens.glassBorder, RoundedCornerShape(28.dp))
                    },
                )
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
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    LiquidGlassPillButton(
                        text = "Save",
                        variant = LiquidGlassVariant.PRIMARY,
                        onClick = {
                            onRenameFolder(draftName)
                            renaming = false
                        },
                    )
                } else {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { renaming = true }
                            .padding(vertical = 4.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        LiquidGlassIconButton(
                            onClick = onAddAppsClick,
                            contentDescription = "Add app to folder",
                            icon = Icons.Rounded.Add,
                            visualSize = 38.dp,
                            tint = tokens.accentPrimary,
                        )
                        LiquidGlassIconButton(
                            onClick = onDismiss,
                            contentDescription = "Close folder",
                            icon = Icons.Rounded.Close,
                            visualSize = 38.dp,
                        )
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
                            getCachedIcon = getCachedIcon,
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
    LiquidGlassCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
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
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
            LiquidGlassPillButton(
                text = "Done",
                variant = LiquidGlassVariant.PRIMARY,
                onClick = onDone,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidGlassChip(
                label = if (isDefaultHomePage) "Default" else "Set Home",
                selected = isDefaultHomePage,
                icon = Icons.Rounded.Home,
                iconSize = 15.dp,
                onClick = onSetHomePage,
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            )
            if (totalDesktopPages > 1) {
                LiquidGlassButton(
                    onClick = onRemovePage,
                    variant = LiquidGlassVariant.CLEAR_GLASS,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        "- Page",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            LiquidGlassButton(
                onClick = onAddPage,
                variant = LiquidGlassVariant.CLEAR_GLASS,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    "+ Page",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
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
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .liquidGlassSurface(
                    shape = CircleShape,
                    variant = LiquidGlassVariant.ACCENT_TINT,
                    elevation = 4.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tokens.accentPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("3D Transition Effects", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Spacer(modifier = Modifier.height(2.dp))
            TransitionEffect.entries.forEach { effect ->
                val selected = effect == currentEffect
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    variant = if (selected) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
                    elevation = if (selected) 6.dp else 3.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        onSelect(effect)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                effect.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                            )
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
            Text("Add Widgets & Shortcuts", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 4.dp,
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LiquidGlassChip(
                    label = "Alium Widgets",
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                LiquidGlassChip(
                    label = "System (${systemProviders.size})",
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (tab == 0) {
                BuiltInWidgetType.entries.forEach { widgetType ->
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        elevation = 4.dp,
                        contentPadding = PaddingValues(14.dp),
                        onClick = { onAddBuiltInWidget(widgetType) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(widgetType.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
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
                            LiquidGlassCard(
                                shape = RoundedCornerShape(16.dp),
                                elevation = 4.dp,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onAddSystemWidget(provider) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            provider.label,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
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
            }

            Spacer(modifier = Modifier.height(12.dp))
            LiquidGlassPillButton(
                text = "Pin Installed App to Page",
                icon = Icons.Rounded.AddToHomeScreen,
                variant = LiquidGlassVariant.PRIMARY,
                onClick = {
                    onDismiss()
                    onAddAppShortcut()
                },
                modifier = Modifier.fillMaxWidth(),
            )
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
    lockoutRemainingSeconds: Int = 0,
    onVerifyPin: suspend (String) -> Boolean,
    onVerifyPattern: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    var biometricAvailable by remember(context) {
        mutableStateOf(checkBiometricAvailability(context) == BiometricAvailability.AVAILABLE)
    }
    DisposableEffect(context, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailable = checkBiometricAvailability(context) == BiometricAvailability.AVAILABLE
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var pinDraft by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }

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
                            if (isVerifying || lockoutRemainingSeconds > 0) return@PatternLockPad
                            isVerifying = true
                            errorMsg = null
                            coroutineScope.launch {
                                try {
                                    if (onVerifyPattern(digits)) onUnlocked()
                                    else errorMsg = "Incorrect pattern"
                                } finally {
                                    isVerifying = false
                                }
                            }
                        },
                    )
                } else {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { next ->
                            if (!isVerifying && lockoutRemainingSeconds <= 0 && next.length <= 4 && next.all { it.isDigit() }) {
                                pinDraft = next
                                errorMsg = null
                                if (next.length == 4) {
                                    isVerifying = true
                                    coroutineScope.launch {
                                        try {
                                            if (onVerifyPin(next)) onUnlocked()
                                            else {
                                                errorMsg = "Incorrect PIN"
                                                pinDraft = ""
                                            }
                                        } finally {
                                            isVerifying = false
                                        }
                                    }
                                }
                            }
                        },
                        enabled = lockoutRemainingSeconds <= 0,
                        label = { Text("Enter 4-digit PIN") },
                        singleLine = true,
                    )
                }
                val displayedError = if (lockoutRemainingSeconds > 0) {
                    "Too many attempts. Wait ${lockoutRemainingSeconds}s."
                } else {
                    errorMsg
                }
                if (displayedError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(displayedError, color = MaterialTheme.colorScheme.error)
                }
                if (biometricEnabled && biometricAvailable) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidGlassPillButton(
                        text = "Use Fingerprint",
                        icon = Icons.Rounded.Fingerprint,
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        onClick = {
                            launchBiometricUnlock(
                                context = context,
                                title = "Unlock ${app.label}",
                                subtitle = "Verify with fingerprint or biometrics",
                                onSuccess = onUnlocked,
                                onError = { msg -> errorMsg = msg },
                            )
                        },
                    )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerAppIconPackPickerSheet(
    appLabel: String,
    iconPacks: List<IconPackInfo>,
    initialPackPackage: String?,
    loadIconPackDrawableNames: suspend (String) -> List<String>,
    loadIconPackDrawableBitmap: suspend (String, String) -> ImageBitmap?,
    onSelectIcon: (packPackage: String, drawableName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (iconPacks.isEmpty()) {
        onDismiss()
        return
    }
    val tokens = LocalAliumTokens.current
    var selectedPackPkg by remember(iconPacks, initialPackPackage) {
        mutableStateOf(
            iconPacks.firstOrNull { it.packageName == initialPackPackage }?.packageName
                ?: iconPacks.first().packageName,
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var drawableNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(selectedPackPkg) {
        isLoading = true
        drawableNames = loadIconPackDrawableNames(selectedPackPkg)
        isLoading = false
    }

    val filteredNames = remember(drawableNames, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) drawableNames else drawableNames.filter { it.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pick Icon for $appLabel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${filteredNames.size} icons available",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LiquidGlassIconButton(
                    onClick = onDismiss,
                    contentDescription = "Close icon picker",
                    icon = Icons.Rounded.Close,
                    visualSize = 38.dp,
                )
            }

            if (iconPacks.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    iconPacks.forEach { pack ->
                        LiquidGlassChip(
                            label = pack.label,
                            selected = pack.packageName == selectedPackPkg,
                            onClick = { selectedPackPkg = pack.packageName },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            androidx.compose.material3.OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search icon name (e.g. camera, chat)…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.accentPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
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
                        elevation = 6.dp,
                    ),
            )

            Spacer(modifier = Modifier.height(12.dp))
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = tokens.accentPrimary)
                }
            } else if (filteredNames.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching icons in this pack.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredNames.take(360), key = { "${selectedPackPkg}_$it" }) { drawableName ->
                        IconPackGridTile(
                            packPackage = selectedPackPkg,
                            drawableName = drawableName,
                            loadBitmap = loadIconPackDrawableBitmap,
                            onClick = { onSelectIcon(selectedPackPkg, drawableName) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackBrowserSheet(
    pack: IconPackInfo,
    isActive: Boolean,
    loadIconPackDrawableNames: suspend (String) -> List<String>,
    loadIconPackDrawableBitmap: suspend (String, String) -> ImageBitmap?,
    onApplyPack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalAliumTokens.current
    var searchQuery by remember(pack.packageName) { mutableStateOf("") }
    var drawableNames by remember(pack.packageName) { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember(pack.packageName) { mutableStateOf(true) }

    LaunchedEffect(pack.packageName) {
        isLoading = true
        drawableNames = loadIconPackDrawableNames(pack.packageName)
        isLoading = false
    }

    val filtered = remember(drawableNames, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) drawableNames else drawableNames.filter { it.lowercase().contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pack.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append("${drawableNames.size.coerceAtLeast(pack.themedCount)} themed icons")
                            if (pack.hasMasking) append(" • Adaptive masking")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiquidGlassPillButton(
                        text = if (isActive) "Active" else "Apply",
                        variant = if (isActive) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.PRIMARY,
                        enabled = !isActive,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = {
                            onApplyPack()
                            onDismiss()
                        },
                    )
                    LiquidGlassIconButton(
                        onClick = onDismiss,
                        contentDescription = "Close pack browser",
                        icon = Icons.Rounded.Close,
                        visualSize = 40.dp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search drawables in ${pack.label}…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.accentPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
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
                        elevation = 6.dp,
                    ),
            )

            Spacer(modifier = Modifier.height(12.dp))
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = tokens.accentPrimary)
                }
            } else if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No drawable entries matched your search.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 380.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered.take(360), key = { "${pack.packageName}_$it" }) { drawableName ->
                        IconPackGridTile(
                            packPackage = pack.packageName,
                            drawableName = drawableName,
                            loadBitmap = loadIconPackDrawableBitmap,
                            onClick = null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IconPackGridTile(
    packPackage: String,
    drawableName: String,
    loadBitmap: suspend (String, String) -> ImageBitmap?,
    onClick: (() -> Unit)?,
) {
    val tokens = LocalAliumTokens.current
    var bmp by remember(packPackage, drawableName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packPackage, drawableName) {
        bmp = loadBitmap(packPackage, drawableName)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(16.dp),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                elevation = 3.dp,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (bmp != null) {
                Image(
                    bitmap = bmp!!,
                    contentDescription = drawableName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = drawableName.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

