package com.example.ui.components

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.DeviceTelemetry
import com.example.ui.theme.LocalAliumTokens

private const val CONTROL_CENTER_TAG = "ControlCenterOverlay"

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
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalAliumTokens.current

    var wifiActive by remember { mutableStateOf(readWifiActive(context)) }
    var bluetoothActive by remember { mutableStateOf(readBluetoothActive(context)) }
    var airplaneActive by remember { mutableStateOf(readAirplaneModeActive(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val refreshStates = {
            wifiActive = readWifiActive(context)
            bluetoothActive = readBluetoothActive(context)
            airplaneActive = readAirplaneModeActive(context)
        }
        refreshStates()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshStates()
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                context.unregisterReceiver(receiver)
            } catch (e: Exception) {
                Log.w(CONTROL_CENTER_TAG, "Failed to unregister control center receiver", e)
            }
        }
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
                    text = telemetry.batteryPercent?.let { "$it% Battery" } ?: "Battery --",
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
                    active = wifiActive,
                    onClick = { onOpenSettingsAction(Settings.ACTION_WIFI_SETTINGS) },
                    modifier = Modifier.weight(1f),
                )
                ControlTile(
                    icon = Icons.Rounded.Bluetooth,
                    label = "Bluetooth",
                    active = bluetoothActive,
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
                    active = airplaneActive,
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
                        } catch (e: Exception) {
                            Log.w(CONTROL_CENTER_TAG, "Unable to launch camera", e)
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassPillButton(
                    text = "Storage",
                    icon = Icons.Rounded.CleaningServices,
                    variant = LiquidGlassVariant.ACCENT_TINT,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = {
                        onDismiss()
                        onOpenStorageInspector()
                    },
                    modifier = Modifier.weight(1f),
                )

                LiquidGlassPillButton(
                    text = "Lock",
                    icon = Icons.Rounded.Lock,
                    variant = LiquidGlassVariant.CLEAR_GLASS,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    onClick = {
                        onDismiss()
                        onLockScreen()
                    },
                    modifier = Modifier.weight(1f),
                )

                LiquidGlassIconButton(
                    onClick = { onOpenSettingsAction(Settings.ACTION_SETTINGS) },
                    contentDescription = "Android Settings",
                    icon = Icons.Rounded.Settings,
                    visualSize = 48.dp,
                    shape = CircleShape,
                )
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
    LiquidGlassCard(
        shape = RoundedCornerShape(20.dp),
        variant = if (active) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS,
        elevation = if (active) 7.dp else 4.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp, horizontal = 6.dp),
        onClick = onClick,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .liquidGlassSurface(
                        shape = CircleShape,
                        variant = if (active) LiquidGlassVariant.PRIMARY else LiquidGlassVariant.CLEAR_GLASS,
                        elevation = if (active) 6.dp else 2.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else tokens.accentPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

private fun readWifiActive(context: Context): Boolean {
    try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            return true
        }
    } catch (e: Exception) {
        Log.w(CONTROL_CENTER_TAG, "ConnectivityManager Wi-Fi check failed", e)
    }
    return try {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        wm?.isWifiEnabled ?: (Settings.Global.getInt(context.contentResolver, Settings.Global.WIFI_ON, 0) != 0)
    } catch (e: Exception) {
        Log.w(CONTROL_CENTER_TAG, "WifiManager enabled check failed", e)
        false
    }
}

private fun readBluetoothActive(context: Context): Boolean {
    try {
        val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter
        if (adapter != null) {
            return adapter.isEnabled
        }
    } catch (se: SecurityException) {
        Log.w(CONTROL_CENTER_TAG, "Bluetooth adapter check missing permission, falling back to Settings.Global", se)
    } catch (e: Exception) {
        Log.w(CONTROL_CENTER_TAG, "Bluetooth adapter check failed", e)
    }
    return try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) != 0
    } catch (e: Exception) {
        Log.w(CONTROL_CENTER_TAG, "Settings.Global BLUETOOTH_ON read failed", e)
        false
    }
}

private fun readAirplaneModeActive(context: Context): Boolean {
    return try {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
    } catch (e: Exception) {
        Log.w(CONTROL_CENTER_TAG, "Settings.Global AIRPLANE_MODE_ON read failed", e)
        false
    }
}
