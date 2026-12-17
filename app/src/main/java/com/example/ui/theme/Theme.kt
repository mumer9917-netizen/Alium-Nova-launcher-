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
    val glassHighlight: Color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.88f),
    val glassRimTop: Color = if (isDark) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.94f),
    val glassRimBottom: Color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.09f),
    val glassShadow: Color = if (isDark) Color.Black.copy(alpha = 0.44f) else Color(0xFF0F172A).copy(alpha = 0.14f),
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
        LauncherThemePreset.OBSIDIAN_CRIMSON -> darkColorScheme(
            primary = CrimsonRed,
            onPrimary = Color.White,
            secondary = CrimsonOrange,
            onSecondary = CrimsonPitch,
            background = CrimsonPitch,
            onBackground = NovaOnDark,
            surface = CrimsonSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF2C1720),
            onSurfaceVariant = Color(0xFFFDA4AF),
        )
        LauncherThemePreset.ROYAL_AMETHYST -> darkColorScheme(
            primary = AmethystLavender,
            onPrimary = AmethystDeep,
            secondary = AmethystPink,
            onSecondary = AmethystDeep,
            background = AmethystDeep,
            onBackground = NovaOnDark,
            surface = AmethystSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF332054),
            onSurfaceVariant = Color(0xFFE9D5FF),
        )
        LauncherThemePreset.ARCTIC_FROST -> lightColorScheme(
            primary = ArcticBlue,
            onPrimary = Color.White,
            secondary = ArcticTeal,
            onSecondary = Color.White,
            background = ArcticBg,
            onBackground = MinimalOnLight,
            surface = ArcticSurface,
            onSurface = MinimalOnLight,
            surfaceVariant = Color(0xFFDCEAFE),
            onSurfaceVariant = MinimalMuted,
        )
        LauncherThemePreset.SAKURA_GLOW -> lightColorScheme(
            primary = SakuraRose,
            onPrimary = Color.White,
            secondary = SakuraBlush,
            onSecondary = Color.White,
            background = SakuraBg,
            onBackground = MinimalOnLight,
            surface = SakuraSurface,
            onSurface = MinimalOnLight,
            surfaceVariant = Color(0xFFFFE4E6),
            onSurfaceVariant = Color(0xFF881337),
        )
        LauncherThemePreset.NORDIC_FOREST -> darkColorScheme(
            primary = ForestSage,
            onPrimary = ForestDeep,
            secondary = ForestCream,
            onSecondary = ForestDeep,
            background = ForestDeep,
            onBackground = NovaOnDark,
            surface = ForestSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF203B2C),
            onSurfaceVariant = Color(0xFFD9F99D),
        )
        LauncherThemePreset.SYNTHWAVE_84 -> darkColorScheme(
            primary = SynthMagenta,
            onPrimary = Color.White,
            secondary = SynthGold,
            onSecondary = SynthDeep,
            background = SynthDeep,
            onBackground = NovaOnDark,
            surface = SynthSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF361B66),
            onSurfaceVariant = Color(0xFFF9A8D4),
        )
        LauncherThemePreset.NOTHING_MONO -> darkColorScheme(
            primary = MonoWhite,
            onPrimary = MonoBlack,
            secondary = MonoSilver,
            onSecondary = MonoBlack,
            background = MonoBlack,
            onBackground = MonoWhite,
            surface = MonoSurface,
            onSurface = MonoWhite,
            surfaceVariant = Color(0xFF242424),
            onSurfaceVariant = MonoSilver,
        )
        LauncherThemePreset.DESERT_SOLARIS -> darkColorScheme(
            primary = SolarisAmber,
            onPrimary = SolarisDeep,
            secondary = SolarisTerracotta,
            onSecondary = Color.White,
            background = SolarisDeep,
            onBackground = NovaOnDark,
            surface = SolarisSurface,
            onSurface = NovaOnDark,
            surfaceVariant = Color(0xFF42281A),
            onSurfaceVariant = Color(0xFFFDE68A),
        )
        LauncherThemePreset.NOIR_SILK -> darkColorScheme(
            primary = NoirSilkPearl,
            onPrimary = NoirSilkBg,
            secondary = NoirSilkMint,
            onSecondary = NoirSilkBg,
            background = NoirSilkBg,
            onBackground = NoirSilkPearl,
            surface = NoirSilkSurface,
            onSurface = NoirSilkPearl,
            surfaceVariant = NoirSilkSurfaceHigh,
            onSurfaceVariant = Color(0xFF9CA3AF),
        )
        LauncherThemePreset.SMOKED_GLASS -> darkColorScheme(
            primary = SmokedGlassPearl,
            onPrimary = SmokedGlassBg,
            secondary = SmokedGlassSun,
            onSecondary = SmokedGlassBg,
            background = SmokedGlassBg,
            onBackground = SmokedGlassPearl,
            surface = SmokedGlassSurface,
            onSurface = SmokedGlassPearl,
            surfaceVariant = SmokedGlassSurfaceHigh,
            onSurfaceVariant = Color(0xFFA1A1AA),
        )
        LauncherThemePreset.GRAPHITE_NOIR -> darkColorScheme(
            primary = GraphiteNoirSilver,
            onPrimary = GraphiteNoirBg,
            secondary = GraphiteNoirRuby,
            onSecondary = Color.White,
            background = GraphiteNoirBg,
            onBackground = GraphiteNoirSilver,
            surface = GraphiteNoirSurface,
            onSurface = GraphiteNoirSilver,
            surfaceVariant = GraphiteNoirSurfaceHigh,
            onSurfaceVariant = Color(0xFF94A3B8),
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
        LauncherThemePreset.OBSIDIAN_CRIMSON -> AliumTokens(
            accentPrimary = CrimsonRed,
            accentSecondary = CrimsonOrange,
            glassSurface = CrimsonSurface.copy(alpha = 0.78f),
            glassBorder = CrimsonRed.copy(alpha = 0.32f),
            isDark = true,
            dockBackground = CrimsonSurface.copy(alpha = 0.76f),
            iconLabelShadow = Color.Black.copy(alpha = 0.9f),
        )
        LauncherThemePreset.ROYAL_AMETHYST -> AliumTokens(
            accentPrimary = AmethystLavender,
            accentSecondary = AmethystPink,
            glassSurface = AmethystSurface.copy(alpha = 0.76f),
            glassBorder = AmethystLavender.copy(alpha = 0.30f),
            isDark = true,
            dockBackground = AmethystSurface.copy(alpha = 0.74f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.ARCTIC_FROST -> AliumTokens(
            accentPrimary = ArcticBlue,
            accentSecondary = ArcticTeal,
            glassSurface = ArcticSurface.copy(alpha = 0.86f),
            glassBorder = ArcticBlue.copy(alpha = 0.22f),
            isDark = false,
            dockBackground = ArcticSurface.copy(alpha = 0.84f),
            iconLabelShadow = Color.Black.copy(alpha = 0.6f),
        )
        LauncherThemePreset.SAKURA_GLOW -> AliumTokens(
            accentPrimary = SakuraRose,
            accentSecondary = SakuraBlush,
            glassSurface = SakuraSurface.copy(alpha = 0.88f),
            glassBorder = SakuraRose.copy(alpha = 0.20f),
            isDark = false,
            dockBackground = SakuraSurface.copy(alpha = 0.85f),
            iconLabelShadow = Color.Black.copy(alpha = 0.55f),
        )
        LauncherThemePreset.NORDIC_FOREST -> AliumTokens(
            accentPrimary = ForestSage,
            accentSecondary = ForestCream,
            glassSurface = ForestSurface.copy(alpha = 0.78f),
            glassBorder = ForestSage.copy(alpha = 0.28f),
            isDark = true,
            dockBackground = ForestSurface.copy(alpha = 0.75f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.SYNTHWAVE_84 -> AliumTokens(
            accentPrimary = SynthMagenta,
            accentSecondary = SynthGold,
            glassSurface = SynthSurface.copy(alpha = 0.76f),
            glassBorder = SynthMagenta.copy(alpha = 0.35f),
            isDark = true,
            dockBackground = SynthSurface.copy(alpha = 0.75f),
            iconLabelShadow = Color.Black.copy(alpha = 0.9f),
        )
        LauncherThemePreset.NOTHING_MONO -> AliumTokens(
            accentPrimary = MonoWhite,
            accentSecondary = MonoSilver,
            glassSurface = MonoSurface.copy(alpha = 0.82f),
            glassBorder = MonoWhite.copy(alpha = 0.24f),
            isDark = true,
            dockBackground = MonoSurface.copy(alpha = 0.80f),
            iconLabelShadow = Color.Black.copy(alpha = 0.9f),
        )
        LauncherThemePreset.DESERT_SOLARIS -> AliumTokens(
            accentPrimary = SolarisAmber,
            accentSecondary = SolarisTerracotta,
            glassSurface = SolarisSurface.copy(alpha = 0.78f),
            glassBorder = SolarisAmber.copy(alpha = 0.30f),
            isDark = true,
            dockBackground = SolarisSurface.copy(alpha = 0.76f),
            iconLabelShadow = Color.Black.copy(alpha = 0.85f),
        )
        LauncherThemePreset.NOIR_SILK -> AliumTokens(
            accentPrimary = NoirSilkPearl,
            accentSecondary = NoirSilkMint,
            glassSurface = NoirSilkSurface.copy(alpha = 0.80f),
            glassBorder = Color.White.copy(alpha = 0.14f),
            isDark = true,
            dockBackground = NoirSilkSurface.copy(alpha = 0.76f),
            iconLabelShadow = Color.Black.copy(alpha = 0.90f),
        )
        LauncherThemePreset.SMOKED_GLASS -> AliumTokens(
            accentPrimary = SmokedGlassPearl,
            accentSecondary = SmokedGlassSun,
            glassSurface = Color(0xFF34363C).copy(alpha = 0.64f),
            glassBorder = Color.White.copy(alpha = 0.24f),
            isDark = true,
            dockBackground = Color(0xFF3A3C42).copy(alpha = 0.62f),
            iconLabelShadow = Color.Black.copy(alpha = 0.82f),
        )
        LauncherThemePreset.GRAPHITE_NOIR -> AliumTokens(
            accentPrimary = GraphiteNoirSilver,
            accentSecondary = GraphiteNoirRuby,
            glassSurface = GraphiteNoirSurface.copy(alpha = 0.82f),
            glassBorder = Color.White.copy(alpha = 0.15f),
            isDark = true,
            dockBackground = GraphiteNoirSurface.copy(alpha = 0.78f),
            iconLabelShadow = Color.Black.copy(alpha = 0.90f),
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
