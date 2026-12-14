package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.DiyThemeConfig
import com.example.model.LauncherFontStyle
import com.example.model.LauncherThemePreset

@Immutable
data class AliumTokens(
    val accentPrimary: Color,
    val accentSecondary: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val isDark: Boolean,
    val dockBackground: Color,
    val iconLabelShadow: Color,
)

val LocalAliumTokens = staticCompositionLocalOf {
    AliumTokens(
        accentPrimary = NovaCyan,
        accentSecondary = NovaViolet,
        glassSurface = NovaSurface.copy(alpha = 0.72f),
        glassBorder = Color.White.copy(alpha = 0.16f),
        isDark = true,
        dockBackground = NovaSurface.copy(alpha = 0.65f),
        iconLabelShadow = Color.Black.copy(alpha = 0.75f),
    )
}

@Composable
fun AliumNovaTheme(
    preset: LauncherThemePreset = LauncherThemePreset.NOVA_NEBULA,
    diyTheme: DiyThemeConfig = DiyThemeConfig(),
    fontStyle: LauncherFontStyle = LauncherFontStyle.OUTFIT_MODERN,
    content: @Composable () -> Unit,
) {
    val diyPrimary = Color(diyTheme.primaryColorHex)
    val diySecondary = Color(diyTheme.secondaryColorHex)

    val colorScheme = when (preset) {
        LauncherThemePreset.NOVA_NEBULA -> darkColorScheme(
            primary = NovaCyan,
            onPrimary = NovaObsidian,
            secondary = NovaViolet,
            onSecondary = Color.White,
            background = NovaObsidian,
            onBackground = NovaOnDark,
            surface = NovaSurface,
            onSurface = NovaOnDark,
            surfaceVariant = NovaSurfaceHigh,
            onSurfaceVariant = NovaMuted,
        )
        LauncherThemePreset.PRISM_GOLD -> darkColorScheme(
            primary = PrismGold,
            onPrimary = PrismSlate,
            secondary = PrismAmber,
            onSecondary = Color.White,
            background = PrismSlate,
            onBackground = NovaOnDark,
            surface = PrismSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF272A33),
            onSurfaceVariant = NovaMuted,
        )
        LauncherThemePreset.EMERALD_GLASS -> darkColorScheme(
            primary = EmeraldMint,
            onPrimary = EmeraldDeep,
            secondary = EmeraldJade,
            onSecondary = Color.White,
            background = EmeraldDeep,
            onBackground = NovaOnDark,
            surface = EmeraldSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF153E3B),
            onSurfaceVariant = Color(0xFFA7F3D0),
        )
        LauncherThemePreset.SUNSET_CORAL -> darkColorScheme(
            primary = SunsetCoral,
            onPrimary = SunsetIndigo,
            secondary = SunsetAmber,
            onSecondary = SunsetIndigo,
            background = SunsetIndigo,
            onBackground = NovaOnDark,
            surface = SunsetSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF32274D),
            onSurfaceVariant = Color(0xFFDDD6FE),
        )
        LauncherThemePreset.MINIMAL_LIGHT -> lightColorScheme(
            primary = MinimalCobalt,
            onPrimary = Color.White,
            secondary = MinimalSky,
            onSecondary = Color.White,
            background = MinimalIvory,
            onBackground = MinimalOnLight,
            surface = MinimalSurface,
            onSurface = MinimalOnLight,
            surfaceVariant = MinimalSurfaceHigh,
            onSurfaceVariant = MinimalMuted,
        )
        LauncherThemePreset.CYBER_PULSE -> darkColorScheme(
            primary = CyberMagenta,
            onPrimary = Color.White,
            secondary = CyberCyan,
            onSecondary = CyberPitch,
            background = CyberPitch,
            onBackground = NovaOnDark,
            surface = CyberSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF1D1D33),
            onSurfaceVariant = NovaMuted,
        )
        LauncherThemePreset.DIY_CUSTOM -> if (diyTheme.isDark) {
            darkColorScheme(
                primary = diyPrimary,
                onPrimary = Color(0xFF0A0E17),
                secondary = diySecondary,
                onSecondary = Color.White,
                background = Color(0xFF0B1120),
                onBackground = NovaOnDark,
                surface = Color(0xFF151E32),
                onSurface = NovaOnDark,
                surfaceVariant = Color(0xFF212D48),
                onSurfaceVariant = NovaMuted,
            )
        } else {
            lightColorScheme(
                primary = diyPrimary,
                onPrimary = Color.White,
                secondary = diySecondary,
                onSecondary = Color.White,
                background = MinimalIvory,
                onBackground = MinimalOnLight,
                surface = MinimalSurface,
                onSurface = MinimalOnLight,
                surfaceVariant = MinimalSurfaceHigh,
                onSurfaceVariant = MinimalMuted,
            )
        }
    }

    val tokens = when (preset) {
        LauncherThemePreset.NOVA_NEBULA -> AliumTokens(
            accentPrimary = NovaCyan,
            accentSecondary = NovaViolet,
            glassSurface = NovaSurface.copy(alpha = 0.74f),
            glassBorder = NovaCyan.copy(alpha = 0.25f),
            isDark = true,
            dockBackground = Color(0xFF101726).copy(alpha = 0.72f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.PRISM_GOLD -> AliumTokens(
            accentPrimary = PrismGold,
            accentSecondary = PrismAmber,
            glassSurface = PrismSurface.copy(alpha = 0.78f),
            glassBorder = PrismGold.copy(alpha = 0.28f),
            isDark = true,
            dockBackground = PrismSurface.copy(alpha = 0.75f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.EMERALD_GLASS -> AliumTokens(
            accentPrimary = EmeraldMint,
            accentSecondary = EmeraldJade,
            glassSurface = EmeraldSurface.copy(alpha = 0.74f),
            glassBorder = EmeraldMint.copy(alpha = 0.28f),
            isDark = true,
            dockBackground = EmeraldSurface.copy(alpha = 0.72f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.SUNSET_CORAL -> AliumTokens(
            accentPrimary = SunsetCoral,
            accentSecondary = SunsetAmber,
            glassSurface = SunsetSurface.copy(alpha = 0.75f),
            glassBorder = SunsetCoral.copy(alpha = 0.28f),
            isDark = true,
            dockBackground = SunsetSurface.copy(alpha = 0.74f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.MINIMAL_LIGHT -> AliumTokens(
            accentPrimary = MinimalCobalt,
            accentSecondary = MinimalSky,
            glassSurface = MinimalSurface.copy(alpha = 0.86f),
            glassBorder = MinimalCobalt.copy(alpha = 0.18f),
            isDark = false,
            dockBackground = MinimalSurface.copy(alpha = 0.85f),
            iconLabelShadow = Color.Black.copy(alpha = 0.65f),
        )
        LauncherThemePreset.CYBER_PULSE -> AliumTokens(
            accentPrimary = CyberMagenta,
            accentSecondary = CyberCyan,
            glassSurface = CyberSurface.copy(alpha = 0.78f),
            glassBorder = CyberCyan.copy(alpha = 0.34f),
            isDark = true,
            dockBackground = CyberSurface.copy(alpha = 0.78f),
            iconLabelShadow = Color.Black.copy(alpha = 0.9f),
        )
        LauncherThemePreset.DIY_CUSTOM -> AliumTokens(
            accentPrimary = diyPrimary,
            accentSecondary = diySecondary,
            glassSurface = if (diyTheme.isDark) Color(0xFF151E32).copy(alpha = 0.76f) else MinimalSurface.copy(alpha = 0.86f),
            glassBorder = diyPrimary.copy(alpha = 0.28f),
            isDark = diyTheme.isDark,
            dockBackground = if (diyTheme.isDark) Color(0xFF151E32).copy(alpha = 0.76f) else MinimalSurface.copy(alpha = 0.85f),
            iconLabelShadow = Color.Black.copy(alpha = if (diyTheme.isDark) 0.85f else 0.65f),
        )
    }

    val typography = remember(fontStyle) { typographyForFontStyle(fontStyle) }

    CompositionLocalProvider(LocalAliumTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content,
        )
    }
}
