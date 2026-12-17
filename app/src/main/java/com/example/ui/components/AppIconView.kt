package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IconFrameStyle
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.NotificationBadgeStyle
import com.example.ui.theme.LocalAliumTokens
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

val LocalIconCacheVersion = compositionLocalOf { 0 }

fun iconShapeFor(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.NATIVE -> RectangleShape
    IconShapeStyle.SQUIRCLE -> RoundedCornerShape(30)
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.ROUNDED_SQUARE -> RoundedCornerShape(18)
    IconShapeStyle.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomEndPercent = 14,
        bottomStartPercent = 50,
    )
    IconShapeStyle.OCTAGON -> GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy)
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45.0) - 22.5)
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private val DYNAMIC_BADGE_PALETTE = listOf(
    Color(0xFF22C55E),
    Color(0xFF3B82F6),
    Color(0xFFEC4899),
    Color(0xFFF59E0B),
    Color(0xFF8B5CF6),
    Color(0xFF06B6D4),
    Color(0xFFEF4444),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledAppInfo,
    iconSize: Dp,
    shapeStyle: IconShapeStyle,
    frameStyle: IconFrameStyle,
    showLabel: Boolean,
    showNotificationDot: Boolean,
    loadIcon: suspend (String, String) -> ImageBitmap?,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    customLabel: String? = null,
    labelColor: Color = Color.White,
    labelSizeSp: Int = 12,
    unreadCount: Int = 0,
    badgeStyle: NotificationBadgeStyle = NotificationBadgeStyle.NUMERIC_PILL,
    isNewInstall: Boolean = false,
    isLocked: Boolean = false,
    clickableEnabled: Boolean = true,
    getCachedIcon: ((String, String) -> ImageBitmap?)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalAliumTokens.current
    val interactionSource = if (clickableEnabled) remember { MutableInteractionSource() } else null
    val isPressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val scale = if (clickableEnabled) {
        animateFloatAsState(
            targetValue = if (isPressed) 0.90f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "icon_press_scale",
        ).value
    } else {
        1f
    }

    val iconCacheVersion = LocalIconCacheVersion.current
    var bitmap by remember(app.componentKey, frameStyle, iconCacheVersion) {
        mutableStateOf(getCachedIcon?.invoke(app.packageName, app.activityName))
    }
    LaunchedEffect(app.componentKey, frameStyle, iconCacheVersion) {
        val cached = getCachedIcon?.invoke(app.packageName, app.activityName)
        if (cached != null) {
            if (bitmap !== cached) bitmap = cached
        } else {
            bitmap = loadIcon(app.packageName, app.activityName)
        }
    }

    val shape = remember(shapeStyle) { iconShapeFor(shapeStyle) }
    val dynamicBadgeColor = remember(app.packageName) {
        DYNAMIC_BADGE_PALETTE[abs(app.packageName.hashCode()) % DYNAMIC_BADGE_PALETTE.size]
    }

    Column(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .then(if (clickableEnabled && scale != 1f) Modifier.scale(scale) else Modifier)
            .then(
                if (clickableEnabled && interactionSource != null) {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        },
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag("app_tile_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            FramedAppIconBitmap(
                bitmap = bitmap,
                contentDescription = customLabel ?: app.label,
                iconSize = iconSize,
                shape = shape,
                frameStyle = frameStyle,
                accentPrimary = tokens.accentPrimary,
                accentSecondary = tokens.accentSecondary,
            )
            if (showNotificationDot && unreadCount > 0) {
                when (badgeStyle) {
                    NotificationBadgeStyle.NUMERIC_PILL -> {
                        Box(
                            modifier = Modifier
                                .offset(x = 4.dp, y = (-4).dp)
                                .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                                .clip(CircleShape)
                                .background(tokens.accentPrimary)
                                .border(1.5.dp, Color.Black.copy(alpha = 0.7f), CircleShape)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    NotificationBadgeStyle.MINIMAL_DOT -> {
                        Box(
                            modifier = Modifier
                                .offset(x = 2.dp, y = (-2).dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(tokens.accentPrimary)
                                .border(1.5.dp, Color.Black.copy(alpha = 0.7f), CircleShape),
                        )
                    }
                    NotificationBadgeStyle.DYNAMIC_COLOR_DOT -> {
                        Box(
                            modifier = Modifier
                                .offset(x = 3.dp, y = (-3).dp)
                                .sizeIn(minWidth = 16.dp, minHeight = 16.dp)
                                .clip(CircleShape)
                                .background(dynamicBadgeColor)
                                .border(1.5.dp, Color.Black.copy(alpha = 0.7f), CircleShape)
                                .padding(horizontal = 3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                        }
                    }
                }
            } else if (isNewInstall) {
                Box(
                    modifier = Modifier
                        .offset(x = 3.dp, y = (-3).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tokens.accentSecondary)
                        .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "NEW",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 7.sp,
                            lineHeight = 8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked app",
                        tint = tokens.accentPrimary,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }

        if (showLabel) {
            val clampedSp = labelSizeSp.coerceIn(10, 16)
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = customLabel ?: app.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = clampedSp.sp,
                    lineHeight = (clampedSp + 4).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = tokens.iconLabelShadow,
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f,
                    ),
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun FramedAppIconBitmap(
    bitmap: ImageBitmap?,
    contentDescription: String,
    iconSize: Dp,
    shape: Shape,
    frameStyle: IconFrameStyle,
    accentPrimary: Color,
    accentSecondary: Color,
    modifier: Modifier = Modifier,
) {
    val isNativeOriginal = frameStyle == IconFrameStyle.ORIGINAL && shape === RectangleShape
    val frameModifier = when (frameStyle) {
        IconFrameStyle.ORIGINAL -> if (isNativeOriginal) Modifier else Modifier.clip(shape)
        IconFrameStyle.GLASS_FRAME -> Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.13f))
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape)
            .padding(4.dp)
            .clip(shape)
        IconFrameStyle.NEON_RING -> Modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.55f))
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(listOf(accentPrimary, accentSecondary)),
                shape = shape,
            )
            .padding(4.dp)
            .clip(shape)
        IconFrameStyle.DARK_BADGE -> Modifier
            .clip(shape)
            .background(Color(0xFF161B26))
            .border(1.dp, accentPrimary.copy(alpha = 0.3f), shape)
            .padding(5.dp)
            .clip(shape)
        IconFrameStyle.MONOCHROME_TINT -> Modifier
            .clip(shape)
            .background(accentPrimary.copy(alpha = 0.16f))
            .border(1.dp, accentPrimary.copy(alpha = 0.4f), shape)
            .padding(4.dp)
            .clip(shape)
    }

    val colorFilter = remember(frameStyle) {
        if (frameStyle == IconFrameStyle.MONOCHROME_TINT) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.15f) })
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(iconSize)
            .then(frameModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = if (frameStyle == IconFrameStyle.ORIGINAL) ContentScale.Fit else ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = accentPrimary,
                modifier = Modifier.size(iconSize * 0.55f),
            )
        }
    }
}
