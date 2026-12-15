package com.example.ui.components

import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.ui.theme.LocalAliumTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlCenterSheet(
    flashlightOn: Boolean,
    telemetry: DeviceTelemetry,
    onDismiss: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onOpenStorageInspector: () -> Unit,
    onOpenClock: () -> Unit,
    onLockScreen: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalAliumTokens.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("control_center_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Alium Control Center",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${telemetry.batteryPercent}% Battery",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentPrimary,
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlTile(
                    icon = Icons.Rounded.Wifi,
                    label = "Wi-Fi",
                    active = false,
                    onClick = { onOpenSettingsAction(Settings.ACTION_WIFI_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.Bluetooth,
                    label = "Bluetooth",
                    active = false,
                    onClick = { onOpenSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = if (flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    label = if (flashlightOn) "Torch On" else "Torch",
                    active = flashlightOn,
                    onClick = onToggleFlashlight,
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.AirplanemodeActive,
                    label = "Network",
                    active = false,
                    onClick = { onOpenSettingsAction(Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlTile(
                    icon = Icons.Rounded.Brightness6,
                    label = "Display",
                    active = false,
                    onClick = { onOpenSettingsAction(Settings.ACTION_DISPLAY_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.VolumeUp,
                    label = "Sound",
                    active = false,
                    onClick = { onOpenSettingsAction(Settings.ACTION_SOUND_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.CameraAlt,
                    label = "Camera",
                    active = false,
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (_: Exception) {
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.Alarm,
                    label = "Alarms",
                    active = false,
                    onClick = onOpenClock,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.accentPrimary.copy(alpha = 0.14f))
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                        .clickable {
                            onDismiss()
                            onOpenStorageInspector()
                        }
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = tokens.accentPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Storage",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                        .clickable {
                            onDismiss()
                            onLockScreen()
                        }
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lock Screen",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .border(1.dp, tokens.glassBorder, RoundedCornerShape(18.dp))
                        .clickable { onOpenSettingsAction(Settings.ACTION_SETTINGS) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Android Settings")
                }
            }
        }
    }
}

@Composable
private fun ControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (active) tokens.accentPrimary.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            )
            .border(
                1.dp,
                if (active) tokens.accentPrimary else tokens.glassBorder,
                RoundedCornerShape(18.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (active) tokens.accentPrimary else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else tokens.accentPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}
