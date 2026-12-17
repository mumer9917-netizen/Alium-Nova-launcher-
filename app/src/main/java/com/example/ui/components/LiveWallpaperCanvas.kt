package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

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
                colors = listOf(safeColors.first().copy(alpha = 0.24f), Color.Transparent),
                center = Offset(w * 0.82f, h * 0.18f),
                radius = w * 0.65f,
            ),
            center = Offset(w * 0.82f, h * 0.18f),
            radius = w * 0.65f,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(safeColors.last().copy(alpha = 0.20f), Color.Transparent),
                center = Offset(w * 0.18f, h * 0.78f),
                radius = w * 0.60f,
            ),
            center = Offset(w * 0.18f, h * 0.78f),
            radius = w * 0.60f,
        )
    }
}
