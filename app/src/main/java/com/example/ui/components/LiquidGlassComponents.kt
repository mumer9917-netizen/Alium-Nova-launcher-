package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AliumTokens
import com.example.ui.theme.LocalAliumTokens

/**
 * Liquid Glass design variants modeled after Apple / Liquid Glass interactive anatomy:
 * 1. [PRIMARY] - Tinted luminous CTA pill with specular upper sheen, bright catchlight rim, & accent glow shadow.
 * 2. [ACCENT_TINT] - Translucent tinted glass for active chips, selected segments, & highlighted controls.
 * 3. [CLEAR_GLASS] - Neutral adaptive frosted glass lens with directional top rim light & subtle depth shadow.
 */
enum class LiquidGlassVariant {
    PRIMARY,
    ACCENT_TINT,
    CLEAR_GLASS,
}

@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    variant: LiquidGlassVariant = LiquidGlassVariant.CLEAR_GLASS,
    elevation: Dp = 6.dp,
    borderWidth: Dp = 1.dp,
    specularAlphaMultiplier: Float = 1f,
    surfaceAlphaOverride: Float? = null,
    tintOverride: Color? = null,
    tokens: AliumTokens = LocalAliumTokens.current,
): Modifier {
    val accent = tintOverride ?: tokens.accentPrimary
    val accentSec = tokens.accentSecondary

    val baseGlass = if (surfaceAlphaOverride != null) {
        tokens.glassSurface.copy(alpha = surfaceAlphaOverride)
    } else {
        tokens.glassSurface
    }

    val backdropBrush = remember(variant, accent, accentSec, baseGlass, tokens.isDark, tokens.glassHighlight) {
        when (variant) {
            LiquidGlassVariant.PRIMARY -> {
                val topColor = accent.copy(alpha = 0.94f)
                val midColor = accent.copy(alpha = 0.84f)
                val botColor = accentSec.copy(alpha = 0.24f).compositeOver(accent.copy(alpha = 0.80f))
                Brush.verticalGradient(listOf(topColor, midColor, botColor))
            }
            LiquidGlassVariant.ACCENT_TINT -> {
                val topTint = accent.copy(alpha = if (tokens.isDark) 0.28f else 0.20f)
                    .compositeOver(baseGlass)
                val botTint = accent.copy(alpha = if (tokens.isDark) 0.14f else 0.10f)
                    .compositeOver(baseGlass.copy(alpha = (baseGlass.alpha * 0.92f).coerceIn(0f, 1f)))
                Brush.verticalGradient(listOf(topTint, botTint))
            }
            LiquidGlassVariant.CLEAR_GLASS -> {
                val topFrosted = tokens.glassHighlight.copy(alpha = (tokens.glassHighlight.alpha * 0.9f).coerceIn(0f, 0.92f))
                    .compositeOver(baseGlass)
                val botFrosted = baseGlass.copy(alpha = (baseGlass.alpha * 0.88f).coerceIn(0f, 1f))
                Brush.verticalGradient(listOf(topFrosted, baseGlass, botFrosted))
            }
        }
    }

    val rimBrush = remember(
        variant,
        accent,
        specularAlphaMultiplier,
        tokens.glassRimTop,
        tokens.glassBorder,
        tokens.glassRimBottom,
    ) {
        when (variant) {
            LiquidGlassVariant.PRIMARY -> Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = (0.72f * specularAlphaMultiplier).coerceIn(0f, 1f)),
                    accent.copy(alpha = 0.45f),
                    accent.copy(alpha = 0.25f),
                ),
            )
            LiquidGlassVariant.ACCENT_TINT -> Brush.verticalGradient(
                listOf(
                    accent.copy(alpha = (0.82f * specularAlphaMultiplier).coerceIn(0f, 1f)),
                    accent.copy(alpha = 0.42f),
                    accent.copy(alpha = 0.20f),
                ),
            )
            LiquidGlassVariant.CLEAR_GLASS -> Brush.verticalGradient(
                listOf(
                    tokens.glassRimTop.copy(alpha = (tokens.glassRimTop.alpha * specularAlphaMultiplier).coerceIn(0f, 1f)),
                    tokens.glassBorder.copy(alpha = 0.48f),
                    tokens.glassRimBottom,
                ),
            )
        }
    }

    val shadowColor = remember(variant, accent, tokens.isDark, tokens.glassShadow) {
        when (variant) {
            LiquidGlassVariant.PRIMARY -> accent.copy(alpha = if (tokens.isDark) 0.42f else 0.28f)
            LiquidGlassVariant.ACCENT_TINT -> accent.copy(alpha = if (tokens.isDark) 0.26f else 0.16f)
            LiquidGlassVariant.CLEAR_GLASS -> tokens.glassShadow
        }
    }

    val sheenTopAlpha = when (variant) {
        LiquidGlassVariant.PRIMARY -> (0.34f * specularAlphaMultiplier).coerceIn(0f, 0.65f)
        LiquidGlassVariant.ACCENT_TINT -> (0.22f * specularAlphaMultiplier).coerceIn(0f, 0.50f)
        LiquidGlassVariant.CLEAR_GLASS -> ((if (tokens.isDark) 0.16f else 0.44f) * specularAlphaMultiplier).coerceIn(0f, 0.65f)
    }

    return this
        .then(
            if (elevation > 0.dp) {
                Modifier.shadow(
                    elevation = elevation,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                    clip = false,
                )
            } else {
                Modifier
            },
        )
        .clip(shape)
        .background(backdropBrush)
        .drawBehind {
            // Convex upper lens specular highlight
            val sheenHeight = size.height * 0.48f
            if (sheenHeight > 1f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = sheenTopAlpha),
                            Color.White.copy(alpha = sheenTopAlpha * 0.25f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = sheenHeight,
                    ),
                    size = Size(size.width, sheenHeight),
                )
            }
            // Subtle bottom inner bounce rim for 3D meniscus feel
            val bounceHeight = (size.height * 0.18f).coerceAtMost(14.dp.toPx())
            if (bounceHeight > 1f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (tokens.isDark) 0.06f else 0.22f),
                        ),
                        startY = size.height - bounceHeight,
                        endY = size.height,
                    ),
                    topLeft = Offset(0f, size.height - bounceHeight),
                    size = Size(size.width, bounceHeight),
                )
            }
        }
        .border(BorderStroke(borderWidth, rimBrush), shape)
}

/**
 * Tactile Liquid Glass pill/rounded button with spring compression, height-balanced 48dp target,
 * directional rim light, and crisp high-contrast content.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: LiquidGlassVariant = LiquidGlassVariant.PRIMARY,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    tintOverride: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalAliumTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "liquid_btn_scale",
    )
    val elevation by animateDpAsState(
        targetValue = when {
            !enabled -> 0.dp
            pressed -> 2.dp
            variant == LiquidGlassVariant.PRIMARY -> 10.dp
            else -> 6.dp
        },
        label = "liquid_btn_elevation",
    )
    val specularBoost by animateFloatAsState(
        targetValue = if (pressed && enabled) 1.38f else 1f,
        label = "liquid_btn_specular",
    )

    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f)
        variant == LiquidGlassVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        variant == LiquidGlassVariant.ACCENT_TINT -> tintOverride ?: tokens.accentPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val effectiveVariant = if (enabled) variant else LiquidGlassVariant.CLEAR_GLASS

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.62f
            }
            .heightIn(min = 48.dp)
            .liquidGlassSurface(
                shape = shape,
                variant = effectiveVariant,
                elevation = elevation,
                specularAlphaMultiplier = specularBoost,
                tintOverride = tintOverride,
                tokens = tokens,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Convenience overload for icon + single-line label Liquid Glass button.
 */
@Composable
fun LiquidGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    variant: LiquidGlassVariant = LiquidGlassVariant.PRIMARY,
    enabled: Boolean = true,
    tintOverride: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
) {
    LiquidGlassButton(
        onClick = onClick,
        modifier = modifier,
        variant = variant,
        enabled = enabled,
        contentPadding = contentPadding,
        tintOverride = tintOverride,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 48dp-minimum-touch-target circular or squircle Liquid Glass icon lens button.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    contentDescription: String?,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    visualSize: Dp = 42.dp,
    variant: LiquidGlassVariant = LiquidGlassVariant.CLEAR_GLASS,
    tint: Color? = null,
    shape: Shape = CircleShape,
) {
    val tokens = LocalAliumTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "liquid_icon_scale",
    )
    val specularBoost by animateFloatAsState(
        targetValue = if (pressed) 1.45f else 1f,
        label = "liquid_icon_specular",
    )

    val resolvedTint = tint ?: when (variant) {
        LiquidGlassVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimary
        LiquidGlassVariant.ACCENT_TINT -> tokens.accentPrimary
        LiquidGlassVariant.CLEAR_GLASS -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .size(visualSize)
                .liquidGlassSurface(
                    shape = shape,
                    variant = variant,
                    elevation = if (pressed) 2.dp else 6.dp,
                    specularAlphaMultiplier = specularBoost,
                    tokens = tokens,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = resolvedTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Selectable Liquid Glass chip/pill for filters, settings choices, and segmented tabs.
 */
@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconSize: Dp = 16.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
) {
    val tokens = LocalAliumTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "liquid_chip_scale",
    )

    val variant = if (selected) LiquidGlassVariant.ACCENT_TINT else LiquidGlassVariant.CLEAR_GLASS
    val fgColor = if (selected) tokens.accentPrimary else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .liquidGlassSurface(
                shape = shape,
                variant = variant,
                elevation = if (selected) 6.dp else 3.dp,
                borderWidth = if (selected) 1.25.dp else 1.dp,
                specularAlphaMultiplier = if (pressed) 1.4f else 1f,
                tokens = tokens,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(iconSize),
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Frosted Liquid Glass Card container for widgets, settings sections, and hub cards.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    variant: LiquidGlassVariant = LiquidGlassVariant.CLEAR_GLASS,
    elevation: Dp = 8.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    surfaceAlphaOverride: Float? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalAliumTokens.current
    if (onClick == null) {
        Column(
            modifier = modifier
                .liquidGlassSurface(
                    shape = shape,
                    variant = variant,
                    elevation = elevation,
                    surfaceAlphaOverride = surfaceAlphaOverride,
                    tokens = tokens,
                )
                .padding(contentPadding),
            content = content,
        )
    } else {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (pressed) 0.985f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "liquid_card_scale",
        )

        Column(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .liquidGlassSurface(
                    shape = shape,
                    variant = variant,
                    elevation = elevation,
                    specularAlphaMultiplier = if (pressed) 1.3f else 1f,
                    surfaceAlphaOverride = surfaceAlphaOverride,
                    tokens = tokens,
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = Color.White),
                    onClick = onClick,
                )
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Box-based Liquid Glass container for overlays, dock capsules, and banner rows.
 */
@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    variant: LiquidGlassVariant = LiquidGlassVariant.CLEAR_GLASS,
    elevation: Dp = 8.dp,
    surfaceAlphaOverride: Float? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalAliumTokens.current
    Box(
        modifier = modifier.liquidGlassSurface(
            shape = shape,
            variant = variant,
            elevation = elevation,
            surfaceAlphaOverride = surfaceAlphaOverride,
            tokens = tokens,
        ),
        contentAlignment = contentAlignment,
        content = content,
    )
}
