package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.example.model.TransitionEffect
import kotlin.math.absoluteValue
import kotlin.math.sign

fun Modifier.pagerTransitionEffect(
    pagerState: PagerState,
    page: Int,
    effect: TransitionEffect,
    gentleUtilityPage: Boolean = false,
): Modifier = graphicsLayer {
    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
    val eased = FastOutSlowInEasing.transform(absOffset)
    cameraDistance = 30f * density

    if (gentleUtilityPage) {
        alpha = (1f - eased * 0.25f).coerceIn(0f, 1f)
        val scale = 1f - eased * 0.04f
        scaleX = scale
        scaleY = scale
        return@graphicsLayer
    }

    when (effect) {
        TransitionEffect.CLASSIC -> {
            alpha = 1f - eased * 0.08f
        }

        TransitionEffect.CUBE_3D -> {
            if (pageOffset < -1f || pageOffset > 1f) {
                alpha = 0f
            } else {
                alpha = 1f - eased * 0.16f
                transformOrigin = if (pageOffset < 0f) {
                    TransformOrigin(0f, 0.5f)
                } else {
                    TransformOrigin(1f, 0.5f)
                }
                rotationY = -62f * eased * pageOffset.sign
            }
        }

        TransitionEffect.CAROUSEL_3D -> {
            rotationY = -22f * eased * pageOffset.sign
            val scale = 1f - eased * 0.11f
            scaleX = scale
            scaleY = scale
            alpha = 1f - eased * 0.28f
        }

        TransitionEffect.DEPTH_STACK -> {
            if (pageOffset <= 0f) {
                translationX = 0f
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
            } else {
                val scale = 1f - eased * 0.18f
                scaleX = scale
                scaleY = scale
                alpha = (1f - eased * 0.65f).coerceAtLeast(0f)
                translationX = size.width * -pageOffset * 0.28f
            }
        }

        TransitionEffect.ZOOM_FADE -> {
            val scale = (1f - eased * 0.22f).coerceAtLeast(0.78f)
            scaleX = scale
            scaleY = scale
            alpha = (1f - eased * 0.80f).coerceAtLeast(0f)
        }

        TransitionEffect.ACCORDION -> {
            transformOrigin = if (pageOffset < 0f) {
                TransformOrigin(1f, 0.5f)
            } else {
                TransformOrigin(0f, 0.5f)
            }
            scaleX = (1f - eased * 0.92f).coerceAtLeast(0.08f)
            alpha = 1f - eased * 0.24f
        }

        TransitionEffect.CARD_FLIP -> {
            if (absOffset > 0.5f) {
                alpha = 0f
            } else {
                alpha = 1f - (eased * 1.4f).coerceAtMost(0.6f)
                rotationY = -90f * pageOffset
                val scale = 1f - eased * 0.12f
                scaleX = scale
                scaleY = scale
            }
        }

        TransitionEffect.PARALLAX_GLIDE -> {
            translationX = size.width * pageOffset * 0.18f
            val scale = 1f - eased * 0.06f
            scaleX = scale
            scaleY = scale
            alpha = 1f - eased * 0.22f
        }
    }
}
