package com.example.ui.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.example.model.TransitionEffect
import kotlin.math.absoluteValue

fun Modifier.pagerTransitionEffect(
    pagerState: PagerState,
    page: Int,
    effect: TransitionEffect,
): Modifier = graphicsLayer {
    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
    cameraDistance = 16f * density

    when (effect) {
        TransitionEffect.CLASSIC -> Unit

        TransitionEffect.CUBE_3D -> {
            if (pageOffset < -1f || pageOffset > 1f) {
                alpha = 0f
            } else {
                alpha = 1f - absOffset * 0.2f
                transformOrigin = if (pageOffset < 0f) {
                    TransformOrigin(0f, 0.5f)
                } else {
                    TransformOrigin(1f, 0.5f)
                }
                rotationY = -75f * pageOffset
            }
        }

        TransitionEffect.CAROUSEL_3D -> {
            rotationY = -28f * pageOffset
            val scale = 1f - absOffset * 0.14f
            scaleX = scale
            scaleY = scale
            alpha = 1f - absOffset * 0.35f
        }

        TransitionEffect.DEPTH_STACK -> {
            if (pageOffset <= 0f) {
                translationX = 0f
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
            } else {
                val scale = 1f - absOffset * 0.22f
                scaleX = scale
                scaleY = scale
                alpha = (1f - absOffset * 0.7f).coerceAtLeast(0f)
                translationX = size.width * -pageOffset * 0.35f
            }
        }

        TransitionEffect.ZOOM_FADE -> {
            val scale = (1f - absOffset * 0.28f).coerceAtLeast(0.72f)
            scaleX = scale
            scaleY = scale
            alpha = (1f - absOffset * 0.85f).coerceAtLeast(0f)
        }

        TransitionEffect.ACCORDION -> {
            transformOrigin = if (pageOffset < 0f) {
                TransformOrigin(1f, 0.5f)
            } else {
                TransformOrigin(0f, 0.5f)
            }
            scaleX = (1f - absOffset).coerceAtLeast(0.05f)
            alpha = 1f - absOffset * 0.3f
        }
    }
}
