package com.example

import com.example.data.ContactsAndStorageHelper
import com.example.data.WeatherRepository
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.DiyThemeConfig
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.InstalledAppInfo
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.LiveWallpaperEffect
import com.example.model.NotificationBadgeStyle
import com.example.model.SmartCategory
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import com.example.service.AliumNotificationListenerService
import com.example.service.NotificationSnapshotEntry
import com.example.ui.screens.matchesFuzzyAppQuery
import com.example.model.AppStorageInfo
import com.example.model.StorageSortMode
import com.example.model.computeStorageOverviewSummary
import com.example.model.filterAndSortStorageApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allThemePresetsMapToValidWallpapers() {
        val wallpaperIds = BUILT_IN_WALLPAPERS.map { it.id }.toSet()
        assertEquals(15, LauncherThemePreset.entries.size)
        LauncherThemePreset.entries.forEach { preset ->
            assertTrue("Missing wallpaper for ${preset.name}", preset.wallpaperId in wallpaperIds)
        }
    }

    @Test
    fun defaultLauncherSettingsAreValid() {
        val defaults = LauncherSettings()
        assertEquals(4, defaults.desktopColumns)
        assertEquals(5, defaults.dockSlotCount)
        assertEquals(1, defaults.dockPagesCount)
        assertEquals(0, defaults.defaultHomePageIndex)
        assertEquals(TransitionEffect.CUBE_3D, defaults.desktopTransition)
        assertEquals(GestureAction.OPEN_DRAWER, defaults.swipeUpAction)
        assertEquals(LiveWallpaperEffect.NONE, defaults.liveWallpaperEffect)
        assertEquals(LauncherFontStyle.OUTFIT_MODERN, defaults.fontStyle)
        assertEquals(LabelColorMode.PURE_WHITE, defaults.labelColorMode)
        assertEquals(FolderStyle.FROSTED_GLASS, defaults.folderStyle)
        assertEquals(VaultLockMode.PIN_4_DIGIT, defaults.vaultLockMode)
        assertEquals(NotificationBadgeStyle.NUMERIC_PILL, defaults.notificationBadgeStyle)
        assertTrue(defaults.dockEnabled)
        assertTrue(defaults.biometricVaultEnabled)
    }

    @Test
    fun notificationAggregationCountsPastTwoForGroupedAndBundledMessages() {
        val entries = listOf(
            // Group summary claiming 15 total messages while only 2 child rows exist
            NotificationSnapshotEntry(
                packageName = "com.whatsapp",
                groupKey = "wa_group_1",
                isOngoing = false,
                isGroupSummary = true,
                number = 15,
                messagesCount = 0,
                textLinesCount = 7,
                title = "WhatsApp",
                text = "15 new messages from 3 chats",
                postTime = 1000L,
            ),
            NotificationSnapshotEntry(
                packageName = "com.whatsapp",
                groupKey = "wa_group_1",
                isOngoing = false,
                isGroupSummary = false,
                number = 0,
                messagesCount = 4,
                textLinesCount = 0,
                title = "Ali",
                text = "Are we meeting?",
                postTime = 1100L,
            ),
            NotificationSnapshotEntry(
                packageName = "com.whatsapp",
                groupKey = "wa_group_1",
                isOngoing = false,
                isGroupSummary = false,
                number = 0,
                messagesCount = 2,
                textLinesCount = 0,
                title = "Sara",
                text = "Sent a photo",
                postTime = 1200L,
            ),
            // Ongoing media player notification should NOT count as unread
            NotificationSnapshotEntry(
                packageName = "com.spotify.music",
                groupKey = "media",
                isOngoing = true,
                isGroupSummary = false,
                number = 1,
                messagesCount = 0,
                textLinesCount = 0,
                title = "Playing Track",
                text = "Artist",
                postTime = 900L,
            ),
        )

        val (counts, digest) = AliumNotificationListenerService.aggregateNotifications(entries)
        assertEquals(15, counts["com.whatsapp"])
        assertFalse("com.spotify.music" in counts)
        assertEquals(1, digest.size)
        assertEquals("Sara", digest.first().title)
        assertEquals(15, digest.first().count)
    }

    @Test
    fun transitionEffectsAndBadgeStylesConfigured() {
        assertEquals(8, TransitionEffect.entries.size)
        assertTrue(TransitionEffect.CARD_FLIP in TransitionEffect.entries)
        assertTrue(TransitionEffect.PARALLAX_GLIDE in TransitionEffect.entries)
        assertEquals(3, NotificationBadgeStyle.entries.size)
    }

    @Test
    fun fuzzyAppSearchMatchesInitialsAndSubstrings() {
        val whatsapp = InstalledAppInfo("com.whatsapp", "Main", "WhatsApp", SmartCategory.SOCIAL)
        val youtube = InstalledAppInfo("com.google.android.youtube", "Main", "YouTube", SmartCategory.MEDIA)
        val playStore = InstalledAppInfo("com.android.vending", "Main", "Play Store", SmartCategory.TOOLS)

        assertTrue(matchesFuzzyAppQuery(whatsapp, "wa"))
        assertTrue(matchesFuzzyAppQuery(youtube, "yt"))
        assertTrue(matchesFuzzyAppQuery(playStore, "ps"))
        assertTrue(matchesFuzzyAppQuery(whatsapp, "whats"))
        assertFalse(matchesFuzzyAppQuery(whatsapp, "xyz"))
    }

    @Test
    fun smartCategoriesAndRepositoriesAreConfigured() {
        val names = SmartCategory.entries.map { it.name }.toSet()
        assertTrue("SOCIAL" in names)
        assertTrue("MEDIA" in names)
        assertTrue("GAMES" in names)
        assertTrue("TOOLS" in names)
        assertNotNull(WeatherRepository())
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

    @Test
    fun storageInspectorSummaryAndSortingWorkCorrectly() {
        val apps = listOf(
            AppStorageInfo(
                packageName = "com.whatsapp",
                label = "WhatsApp",
                totalBytes = 600_000_000L,
                appBytes = 120_000_000L,
                dataBytes = 400_000_000L,
                cacheBytes = 80_000_000L,
                activityName = "Main",
                isSystemApp = false,
            ),
            AppStorageInfo(
                packageName = "com.android.chrome",
                label = "Chrome",
                totalBytes = 400_000_000L,
                appBytes = 200_000_000L,
                dataBytes = 50_000_000L,
                cacheBytes = 150_000_000L,
                activityName = "Main",
                isSystemApp = true,
            ),
            AppStorageInfo(
                packageName = "com.spotify.music",
                label = "Spotify",
                totalBytes = 310_000_000L,
                appBytes = 90_000_000L,
                dataBytes = 210_000_000L,
                cacheBytes = 10_000_000L,
                activityName = "Main",
                isSystemApp = false,
            ),
        )

        val summary = computeStorageOverviewSummary(apps, totalStorageGb = 128f, usedStorageGb = 64f)
        assertEquals(64f, summary.freeStorageGb, 0.001f)
        assertEquals(1_310_000_000L, summary.totalAppsFootprintBytes)
        assertEquals(410_000_000L, summary.totalAppBytes)
        assertEquals(660_000_000L, summary.totalDataBytes)
        assertEquals(240_000_000L, summary.totalCacheBytes)
        assertEquals(3, summary.appCount)

        val userOnlyLargest = filterAndSortStorageApps(apps, query = "", sortMode = StorageSortMode.LARGEST, hideSystemApps = true)
        assertEquals(listOf("com.whatsapp", "com.spotify.music"), userOnlyLargest.map { it.packageName })

        val allMostCache = filterAndSortStorageApps(apps, query = "", sortMode = StorageSortMode.MOST_CACHE, hideSystemApps = false)
        assertEquals(listOf("com.android.chrome", "com.whatsapp", "com.spotify.music"), allMostCache.map { it.packageName })

        val searched = filterAndSortStorageApps(apps, query = "chrome", sortMode = StorageSortMode.NAME_ASC, hideSystemApps = false)
        assertEquals(listOf("com.android.chrome"), searched.map { it.packageName })
    }
}
