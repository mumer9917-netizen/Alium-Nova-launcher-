package com.example.ui.components

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalAliumTokens
import kotlin.math.hypot

@Composable
fun PatternLockPad(
    onPatternComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalAliumTokens.current
    val haptic = LocalHapticFeedback.current
    val selectedIndices = remember { mutableStateListOf<Int>() }
    var currentFingerPos by remember { mutableStateOf<Offset?>(null) }

    Canvas(
        modifier = modifier
            .size(250.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        selectedIndices.clear()
                        currentFingerPos = start
                        hitTestDot(start, size.width.toFloat(), size.height.toFloat())?.let { idx ->
                            selectedIndices.add(idx)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val pos = change.position
                        currentFingerPos = pos
                        hitTestDot(pos, size.width.toFloat(), size.height.toFloat())?.let { idx ->
                            if (idx !in selectedIndices) {
                                selectedIndices.add(idx)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    },
                    onDragEnd = {
                        currentFingerPos = null
                        if (selectedIndices.size >= 4) {
                            onPatternComplete(selectedIndices.joinToString(""))
                        }
                        selectedIndices.clear()
                    },
                    onDragCancel = {
                        currentFingerPos = null
                        selectedIndices.clear()
                    },
                )
            },
    ) {
        val centers = dotCenters(size.width, size.height)

        // Draw connecting lines
        for (i in 0 until selectedIndices.size - 1) {
            val a = centers[selectedIndices[i]]
            val b = centers[selectedIndices[i + 1]]
            drawLine(
                color = tokens.accentPrimary,
                start = a,
                end = b,
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        val finger = currentFingerPos
        if (finger != null && selectedIndices.isNotEmpty()) {
            drawLine(
                color = tokens.accentPrimary.copy(alpha = 0.55f),
                start = centers[selectedIndices.last()],
                end = finger,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Draw 9 dots
        centers.forEachIndexed { idx, center ->
            val selected = idx in selectedIndices
            drawCircle(
                color = if (selected) tokens.accentPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
                radius = if (selected) 24.dp.toPx() else 16.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = if (selected) tokens.accentPrimary else Color.White.copy(alpha = 0.65f),
                radius = if (selected) 9.dp.toPx() else 6.dp.toPx(),
                center = center,
            )
        }
    }
}

private fun dotCenters(width: Float, height: Float): List<Offset> {
    val padX = width * 0.18f
    val padY = height * 0.18f
    val stepX = (width - 2f * padX) / 2f
    val stepY = (height - 2f * padY) / 2f
    return buildList {
        for (r in 0..2) {
            for (c in 0..2) {
                add(Offset(padX + c * stepX, padY + r * stepY))
            }
        }
    }
}

private fun hitTestDot(pos: Offset, width: Float, height: Float): Int? {
    val centers = dotCenters(width, height)
    val hitRadius = minOf(width, height) * 0.13f
    centers.forEachIndexed { idx, c ->
        if (hypot(pos.x - c.x, pos.y - c.y) <= hitRadius) return idx
    }
    return null
}

fun launchBiometricUnlock(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError("Fingerprint prompt requires Android 9+")
        return
    }
    try {
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Use PIN / Pattern", executor) { _, _ -> }
            .build()
        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString() ?: "Biometric unavailable")
                    }
                }
            },
        )
    } catch (e: Exception) {
        onError(e.message ?: "Biometric prompt unavailable")
    }
}
