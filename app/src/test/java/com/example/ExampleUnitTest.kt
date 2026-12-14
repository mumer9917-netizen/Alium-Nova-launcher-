package com.example

import com.example.data.ContactsAndStorageHelper
import com.example.data.NewsRepository
import com.example.data.WeatherRepository
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.DiyThemeConfig
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.LiveWallpaperEffect
import com.example.model.SmartCategory
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allThemePresetsMapToValidWallpapers() {
        val wallpaperIds = BUILT_IN_WALLPAPERS.map { it.id }.toSet()
        LauncherThemePreset.entries.forEach { preset ->
            assertTrue("Missing wallpaper for ${preset.name}", preset.wallpaperId in wallpaperIds)
        }
    }

    @Test
    fun defaultLauncherSettingsAreValid() {
        val defaults = LauncherSettings()
        assertEquals(4, defaults.desktopColumns)
        assertEquals(5, defaults.dockSlotCount)
        assertEquals(TransitionEffect.CUBE_3D, defaults.desktopTransition)
        assertEquals(GestureAction.OPEN_DRAWER, defaults.swipeUpAction)
        assertEquals(LiveWallpaperEffect.NONE, defaults.liveWallpaperEffect)
        assertEquals(LauncherFontStyle.OUTFIT_MODERN, defaults.fontStyle)
        assertEquals(LabelColorMode.PURE_WHITE, defaults.labelColorMode)
        assertEquals(FolderStyle.FROSTED_GLASS, defaults.folderStyle)
        assertEquals(VaultLockMode.PIN_4_DIGIT, defaults.vaultLockMode)
        assertTrue(defaults.dockEnabled)
        assertTrue(defaults.biometricVaultEnabled)
    }

    @Test
    fun smartCategoriesAndRepositoriesAreConfigured() {
        val names = SmartCategory.entries.map { it.name }.toSet()
        assertTrue("SOCIAL" in names)
        assertTrue("MEDIA" in names)
        assertTrue("GAMES" in names)
        assertTrue("TOOLS" in names)
        assertNotNull(WeatherRepository())
        assertNotNull(NewsRepository())
    }

    @Test
    fun diyThemeAndShortcutsContainExpectedDefaults() {
        val diy = DiyThemeConfig()
        assertEquals("My Nova Style", diy.themeName)
        assertTrue(diy.isDark)

        val shortcuts = ContactsAndStorageHelper.systemSettingShortcuts
        assertTrue(shortcuts.size >= 10)
        assertTrue(shortcuts.any { it.title.contains("Wi-Fi", ignoreCase = true) })
        assertTrue(shortcuts.any { it.title.contains("Default Apps", ignoreCase = true) })
        assertFalse(LiveWallpaperEffect.entries.isEmpty())
    }
}

