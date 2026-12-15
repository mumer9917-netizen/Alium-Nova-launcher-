package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.LiveWallpaperEffect
import com.example.ui.theme.LocalAliumTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ProceduralWallpaperCanvas(
    colors: List<Color>,
    styleIndex: Int = 0,
    modifier: Modifier = Modifier,
) {
    val safeColors = if (colors.size >= 2) colors else listOf(Color(0xFF0A0E17), Color(0xFF1E293B))
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val brush = when (styleIndex % 3) {
            1 -> Brush.radialGradient(
                colors = safeColors,
                center = Offset(w * 0.5f, h * 0.35f),
                radius = maxOf(w, h) * 0.85f,
            )
            2 -> Brush.verticalGradient(colors = safeColors)
            else -> Brush.linearGradient(
                colors = safeColors,
                start = Offset(0f, 0f),
                end = Offset(w, h),
            )
        }
        drawRect(brush = brush)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(safeColors.first().copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.82f, h * 0.18f),
                radius = w * 0.65f,
            ),
            center = Offset(w * 0.82f, h * 0.18f),
            radius = w * 0.65f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(safeColors.last().copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.78f),
                radius = w * 0.60f,
            ),
            center = Offset(w * 0.18f, h * 0.78f),
            radius = w * 0.60f,
        )
    }
}

@Composable
fun LiveWallpaperCanvas(
    effect: LiveWallpaperEffect,
    paused: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalAliumTokens.current
    val powerManager = remember(context) {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    var isPowerSaveMode by remember {
        mutableStateOf(powerManager?.isPowerSaveMode == true)
    }
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    isPowerSaveMode = powerManager?.isPowerSaveMode == true
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldAnimate = isResumed && !paused && !isPowerSaveMode

    DisposableEffect(effect, shouldAnimate) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                tiltX = (tiltX * 0.85f) + (event.values[0] * 0.15f)
                tiltY = (tiltY * 0.85f) + (event.values[1] * 0.15f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (shouldAnimate && effect == LiveWallpaperEffect.STARFIELD_PARALLAX && sm != null && accel != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sm?.unregisterListener(listener)
        }
    }

    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "live_wallpaper")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "live_phase",
        )
        animated
    } else {
        0.35f
    }

    val stars = remember {
        val rnd = Random(42)
        List(75) {
            Triple(rnd.nextFloat(), rnd.nextFloat(), 1f + rnd.nextFloat() * 2.5f)
        }
    }

    val nodes = remember {
        val rnd = Random(99)
        List(24) {
            Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat() * 2f * PI.toFloat())
        }
    }

    val nodePositions = remember { Array(nodes.size) { Offset.Zero } }
    val auroraPaths = remember { Array(4) { Path() } }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF060913),
                        tokens.accentSecondary.copy(alpha = 0.16f),
                        Color(0xFF04060D),
                    ),
                ),
            ),
    ) {
        val w = size.width
        val h = size.height

        when (effect) {
            LiveWallpaperEffect.NONE -> Unit

            LiveWallpaperEffect.STARFIELD_PARALLAX -> {
                val px = tiltX * 6f
                val py = tiltY * 6f
                stars.forEachIndexed { idx, (sx, sy, radius) ->
                    val yShift = (sy + phase * (0.12f + (idx % 3) * 0.08f)) % 1f
                    val xPos = ((sx * w + px * radius) % w + w) % w
                    val yPos = ((yShift * h + py * radius) % h + h) % h
                    val twinkle = 0.45f + 0.55f * sin((phase * 2f * PI + idx).toFloat()).let { (it + 1f) / 2f }
                    val starColor = if (idx % 4 == 0) tokens.accentPrimary else Color.White
                    drawCircle(
                        color = starColor.copy(alpha = twinkle),
                        radius = radius * 1.4f,
                        center = Offset(xPos, yPos),
                    )
                }
            }

            LiveWallpaperEffect.NEON_PARTICLES -> {
                for (i in nodes.indices) {
                    val (nx, ny, angle) = nodes[i]
                    val dx = cos(phase * 2f * PI.toFloat() + angle) * 38f
                    val dy = sin(phase * 2f * PI.toFloat() + angle * 1.3f) * 38f
                    nodePositions[i] = Offset(
                        x = ((nx * w + dx) % w + w) % w,
                        y = ((ny * h + dy) % h + h) % h,
                    )
                }
                val maxDist = w * 0.28f
                val maxDistSq = maxDist * maxDist
                val lineStroke = 1.4.dp.toPx()
                for (i in nodePositions.indices) {
                    val a = nodePositions[i]
                    for (j in i + 1 until nodePositions.size) {
                        val b = nodePositions[j]
                        val distSq = (a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y)
                        if (distSq < maxDistSq) {
                            val alpha = (1f - kotlin.math.sqrt(distSq) / maxDist) * 0.45f
                            drawLine(
                                color = tokens.accentPrimary.copy(alpha = alpha),
                                start = a,
                                end = b,
                                strokeWidth = lineStroke,
                            )
                        }
                    }
                }
                val nodeRadius = 4.dp.toPx()
                for (idx in nodePositions.indices) {
                    val c = if (idx % 2 == 0) tokens.accentPrimary else tokens.accentSecondary
                    drawCircle(color = c.copy(alpha = 0.85f), radius = nodeRadius, center = nodePositions[idx])
                }
            }

            LiveWallpaperEffect.AURORA_WAVES -> {
                val steps = 28
                for (band in auroraPaths.indices) {
                    val path = auroraPaths[band]
                    path.reset()
                    val baseY = h * (0.28f + band * 0.16f)
                    path.moveTo(0f, baseY)
                    for (s in 0..steps) {
                        val x = w * s / steps
                        val wave = sin(s * 0.32f + phase * 2f * PI.toFloat() + band * 1.2f) * 58f
                        path.lineTo(x, baseY + wave)
                    }
                    val c = if (band % 2 == 0) tokens.accentPrimary else tokens.accentSecondary
                    drawPath(
                        path = path,
                        color = c.copy(alpha = 0.34f),
                        style = Stroke(width = (36 - band * 4).dp.toPx()),
                    )
                }
            }

            LiveWallpaperEffect.CYBER_GRID -> {
                val horizonY = h * 0.44f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(tokens.accentPrimary.copy(alpha = 0.5f), Color.Transparent),
                        center = Offset(w / 2f, horizonY),
                        radius = w * 0.48f,
                    ),
                    center = Offset(w / 2f, horizonY),
                    radius = w * 0.48f,
                )
                val vStroke = 1.3.dp.toPx()
                for (i in -6..6) {
                    drawLine(
                        color = tokens.accentPrimary.copy(alpha = 0.35f),
                        start = Offset(w / 2f + i * 18f, horizonY),
                        end = Offset(w / 2f + i * w * 0.24f, h),
                        strokeWidth = vStroke,
                    )
                }
                val hStroke = 1.2.dp.toPx()
                for (row in 0 until 12) {
                    val t = ((row / 12f) + phase) % 1f
                    val y = horizonY + (h - horizonY) * (t * t)
                    drawLine(
                        color = tokens.accentSecondary.copy(alpha = 0.15f + t * 0.4f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = hStroke,
                    )
                }
            }
        }
    }
}
