package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ContactsAndStorageHelper
import com.example.model.InstalledAppInfo
import com.example.ui.components.AppIconTile
import com.example.ui.theme.LocalAliumTokens
import com.example.viewmodel.LauncherUiState

@Composable
fun GlobalSearchOverlay(
    state: LauncherUiState,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
    onBack: () -> Unit,
    onSearchContacts: (String) -> Unit,
    onRefreshCapabilities: () -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenSystemSettings: (String) -> Unit,
    onWebSearch: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val closeThresholdPx = with(LocalDensity.current) { 54.dp.toPx() }
    var query by remember { mutableStateOf("") }
    val tokens = LocalAliumTokens.current

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onRefreshCapabilities()
        if (granted && query.isNotBlank()) {
            onSearchContacts(query)
        }
    }

    LaunchedEffect(query, state.contactsPermissionGranted) {
        if (state.contactsPermissionGranted) {
            onSearchContacts(query)
        }
    }

    val matchedApps = remember(query, state.visibleApps) {
        if (query.isBlank()) state.frequentApps
        else state.visibleApps.filter { matchesFuzzyAppQuery(it, query) }
    }

    val matchedSettings = remember(query) {
        if (query.isBlank()) emptyList()
        else ContactsAndStorageHelper.systemSettingShortcuts.filter {
            it.title.contains(query.trim(), ignoreCase = true) ||
                it.keywords.contains(query.trim(), ignoreCase = true)
        }
    }

    val quickMath = remember(query) { evaluateSimpleMath(query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .testTag("global_search_screen"),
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
                        onVerticalDrag = { _, dy ->
                            totalDy += dy
                            if (!dismissed && totalDy > closeThresholdPx) {
                                dismissed = true
                                onBack()
                            }
                        },
                    )
                }
                .padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close search")
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = "Search apps, contacts, math…",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = tokens.accentPrimary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = tokens.accentPrimary,
                    unfocusedBorderColor = tokens.glassBorder,
                ),
                modifier = Modifier.weight(1f),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (quickMath != null) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.accentPrimary.copy(alpha = 0.14f))
                            .border(1.dp, tokens.accentPrimary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = tokens.accentPrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("= $quickMath", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            // Apps horizontal strip
            item {
                Text(
                    text = if (query.isBlank()) "Frequent Apps" else "Apps (${matchedApps.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentPrimary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(matchedApps.take(12), key = { it.componentKey }) { app ->
                        AppIconTile(
                            app = app,
                            iconSize = state.settings.iconSizeDp.dp,
                            shapeStyle = state.settings.iconShape,
                            frameStyle = state.settings.iconFrame,
                            showLabel = true,
                            showNotificationDot = state.settings.showNotificationDots,
                            badgeStyle = state.settings.notificationBadgeStyle,
                            unreadCount = state.unreadBadgeCounts[app.packageName] ?: 0,
                            isLocked = app.packageName in state.settings.lockedPackages,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onClick = { onLaunchApp(app) },
                            onLongClick = {},
                            labelColor = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.width(74.dp),
                        )
                    }
                }
            }

            // Contacts section
            if (!state.contactsPermissionGranted) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Contacts, contentDescription = null, tint = tokens.accentPrimary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Search Contacts", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "Call or message people straight from search",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(onClick = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }) {
                            Text("Enable", maxLines = 1)
                        }
                    }
                }
            } else if (query.isNotBlank() && state.searchContacts.isNotEmpty()) {
                item {
                    Text("Contacts", style = MaterialTheme.typography.labelMedium, color = tokens.accentPrimary)
                }
                items(state.searchContacts, key = { "${it.id}_${it.phoneNumber}" }) { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                contact.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                contact.phoneNumber,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row {
                            IconButton(onClick = { ContactsAndStorageHelper.dialContact(context, contact.phoneNumber) }) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call ${contact.name}", tint = tokens.accentPrimary)
                            }
                            IconButton(onClick = { ContactsAndStorageHelper.smsContact(context, contact.phoneNumber) }) {
                                Icon(Icons.Rounded.Sms, contentDescription = "Message ${contact.name}", tint = tokens.accentSecondary)
                            }
                        }
                    }
                }
            }

            // System Settings matches
            if (matchedSettings.isNotEmpty()) {
                item {
                    Text("System Settings", style = MaterialTheme.typography.labelMedium, color = tokens.accentPrimary)
                }
                items(matchedSettings, key = { it.action }) { shortcut ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onOpenSystemSettings(shortcut.action) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = tokens.accentPrimary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            shortcut.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Google Web Search
            if (query.isNotBlank()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { onWebSearch(query) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = tokens.accentSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Search Google for \"$query\"",
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun evaluateSimpleMath(raw: String): String? {
    val clean = raw.replace(" ", "")
    if (clean.isEmpty()) return null
    val match = Regex("^(-?\\d+(?:\\.\\d+)?)([+\\-*/])(-?\\d+(?:\\.\\d+)?)$").matchEntire(clean) ?: return null
    val a = match.groupValues[1].toDoubleOrNull() ?: return null
    val op = match.groupValues[2]
    val b = match.groupValues[3].toDoubleOrNull() ?: return null
    val res = when (op) {
        "+" -> a + b
        "-" -> a - b
        "*" -> a * b
        "/" -> if (b != 0.0) a / b else return null
        else -> return null
    }
    return if (res % 1.0 == 0.0) {
        res.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.3f", res).trimEnd('0').trimEnd('.')
    }
}
