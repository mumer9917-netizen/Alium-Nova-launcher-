package com.example.ui.components

import android.provider.Settings
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.ClockStyle
import com.example.model.DeviceTelemetry
import com.example.model.WeatherInfo
import com.example.ui.theme.LocalAliumTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockWeatherWidget(
    clockStyle: ClockStyle,
    weather: WeatherInfo,
    useFahrenheit: Boolean,
    onClockClick: () -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isResumed) {
        while (isResumed) {
            val now = System.currentTimeMillis()
            nowMillis = now
            val msToNextMinute = (60_000L - (now % 60_000L) + 50L).coerceIn(250L, 60_050L)
            delay(msToNextMinute)
        }
    }

    val tokens = LocalAliumTokens.current
    val date = remember(nowMillis) { Date(nowMillis) }
    val timeText = remember(nowMillis) { SimpleDateFormat("hh:mm", Locale.getDefault()).format(date) }
    val amPmText = remember(nowMillis) { SimpleDateFormat("a", Locale.getDefault()).format(date) }
    val dateText = remember(nowMillis) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(date) }
    val rawTemp = weather.tempCelsius
    val unitLabel = if (useFahrenheit) "°F" else "°C"
    val displayTempText = if (rawTemp != null) {
        val converted = if (useFahrenheit) (rawTemp * 9 / 5) + 32 else rawTemp
        "$converted$unitLabel"
    } else {
        "--$unitLabel"
    }
    val weatherIcon = if (weather.weatherCode in 0..1) {
        Icons.Rounded.WbSunny
    } else {
        Icons.Rounded.Cloud
    }

    when (clockStyle) {
        ClockStyle.NOVA_DIGITAL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 8.dp,
                    )
                    .clickable(onClick = onClockClick)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("clock_weather_widget"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = amPmText,
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentPrimary,
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 7.dp),
                        )
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.widthIn(max = 175.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onRefreshWeather),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(50),
                                    variant = LiquidGlassVariant.ACCENT_TINT,
                                    elevation = 3.dp,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                imageVector = weatherIcon,
                                contentDescription = weather.conditionLabel,
                                tint = tokens.accentPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = displayTempText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${weather.city} • ${weather.conditionLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }

        ClockStyle.MINIMAL_STACK -> {
            val stackShadow = Shadow(
                color = Color.Black.copy(alpha = 0.65f),
                offset = Offset(0f, 2f),
                blurRadius = 6f,
            )
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClockClick)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("clock_weather_widget"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "$timeText $amPmText",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, shadow = stackShadow),
                    color = Color.White,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$dateText  •  ${weather.city} $displayTempText",
                    style = MaterialTheme.typography.bodyMedium.copy(shadow = stackShadow),
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        ClockStyle.ANALOG_ORBIT -> {
            val cal = remember(nowMillis) { Calendar.getInstance().apply { time = date } }
            val hourAngle = ((cal.get(Calendar.HOUR) % 12) + cal.get(Calendar.MINUTE) / 60f) * 30f
            val minAngle = cal.get(Calendar.MINUTE) * 6f
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 8.dp,
                    )
                    .clickable(onClick = onClockClick)
                    .padding(16.dp)
                    .testTag("clock_weather_widget"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f - 4f
                    drawCircle(
                        brush = Brush.sweepGradient(listOf(tokens.accentPrimary, tokens.accentSecondary, tokens.accentPrimary)),
                        radius = r,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    val hRad = Math.toRadians((hourAngle - 90f).toDouble())
                    val mRad = Math.toRadians((minAngle - 90f).toDouble())
                    drawLine(
                        color = Color.White,
                        start = center,
                        end = Offset(
                            center.x + (r * 0.5f * cos(hRad)).toFloat(),
                            center.y + (r * 0.5f * sin(hRad)).toFloat(),
                        ),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = tokens.accentPrimary,
                        start = center,
                        end = Offset(
                            center.x + (r * 0.76f * cos(mRad)).toFloat(),
                            center.y + (r * 0.76f * sin(mRad)).toFloat(),
                        ),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawCircle(color = tokens.accentSecondary, radius = 3.5.dp.toPx(), center = center)
                }

                Spacer(modifier = Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${weather.city}  $displayTempText  (${weather.conditionLabel})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.accentPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        ClockStyle.COMPACT_PILL -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        variant = LiquidGlassVariant.CLEAR_GLASS,
                        elevation = 8.dp,
                    )
                    .clickable(onClick = onClockClick)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
                    .testTag("clock_weather_widget"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$timeText $amPmText • $dateText",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onRefreshWeather),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(50),
                                variant = LiquidGlassVariant.ACCENT_TINT,
                                elevation = 2.dp,
                            )
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = null,
                            tint = tokens.accentPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = displayTempText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DesktopSearchBarWidget(
    onSearchClick: () -> Unit,
    onThemesClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(50),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                elevation = 8.dp,
            )
            .clickable(onClick = onSearchClick)
            .padding(start = 18.dp, end = 8.dp)
            .testTag("desktop_search_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = tokens.accentPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Search apps, math & web…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onThemesClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        variant = LiquidGlassVariant.ACCENT_TINT,
                        elevation = 4.dp,
                    )
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "NOVA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                    ),
                    color = tokens.accentPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun DeviceStatsWidget(
    telemetry: DeviceTelemetry,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val storageProgress = if (telemetry.totalStorageGb > 0f) {
        (telemetry.usedStorageGb / telemetry.totalStorageGb).coerceIn(0f, 1f)
    } else {
        0f
    }
    val ramProgress = if (telemetry.totalRamGb > 0f) {
        (telemetry.usedRamGb / telemetry.totalRamGb).coerceIn(0f, 1f)
    } else {
        0f
    }
    val batteryPct = telemetry.batteryPercent
    val batteryValue = if (batteryPct != null) {
        "$batteryPct%" + if (telemetry.isCharging) " (Charging)" else ""
    } else {
        "Unavailable"
    }
    val batteryProgress = if (batteryPct != null) {
        (batteryPct / 100f).coerceIn(0f, 1f)
    } else {
        0f
    }

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_stats_widget"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Device Status",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            LiquidGlassIconButton(
                onClick = onRefresh,
                contentDescription = "Refresh device telemetry",
                icon = Icons.Rounded.Refresh,
                visualSize = 36.dp,
                tint = tokens.accentPrimary,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        StatProgressRow(
            icon = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            label = "Battery",
            value = batteryValue,
            progress = batteryProgress,
            accent = tokens.accentPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        StatProgressRow(
            icon = Icons.Rounded.Storage,
            label = "Storage",
            value = String.format(Locale.US, "%.1f / %.0f GB", telemetry.usedStorageGb, telemetry.totalStorageGb),
            progress = storageProgress,
            accent = tokens.accentSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        StatProgressRow(
            icon = Icons.Rounded.Memory,
            label = "Memory",
            value = String.format(Locale.US, "%.1f / %.1f GB", telemetry.usedRamGb, telemetry.totalRamGb),
            progress = ramProgress,
            accent = tokens.accentPrimary,
        )
    }
}

@Composable
private fun StatProgressRow(
    icon: ImageVector,
    label: String,
    value: String,
    progress: Float,
    accent: Color,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = accent.copy(alpha = 0.16f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
        )
    }
}

@Composable
fun QuickTogglesWidget(
    flashlightOn: Boolean,
    onToggleFlashlight: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                variant = LiquidGlassVariant.CLEAR_GLASS,
                elevation = 8.dp,
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("quick_toggles_widget"),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        QuickToggleChip(
            icon = Icons.Rounded.Wifi,
            label = "Wi-Fi",
            active = false,
            onClick = { onOpenSettingsAction(Settings.ACTION_WIFI_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
        QuickToggleChip(
            icon = Icons.Rounded.Bluetooth,
            label = "Bluetooth",
            active = false,
            onClick = { onOpenSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
        QuickToggleChip(
            icon = if (flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            label = "Torch",
            active = flashlightOn,
            onClick = onToggleFlashlight,
            modifier = Modifier.weight(1f),
        )
        QuickToggleChip(
            icon = Icons.Rounded.Settings,
            label = "System",
            active = false,
            onClick = { onOpenSettingsAction(Settings.ACTION_SETTINGS) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun QuickToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .liquidGlassSurface(
                    shape = CircleShape,
                    variant = if (active) LiquidGlassVariant.PRIMARY else LiquidGlassVariant.CLEAR_GLASS,
                    elevation = if (active) 8.dp else 4.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
