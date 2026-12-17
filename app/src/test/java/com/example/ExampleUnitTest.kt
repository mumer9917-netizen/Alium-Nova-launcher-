package com.example

import com.example.data.AppRepository
import com.example.data.ContactsAndStorageHelper
import com.example.data.IconPackEngine
import com.example.data.ParsedIconPackData
import com.example.data.VaultAttemptLimiter
import com.example.data.VaultCrypto
import com.example.data.WeatherRepository
import com.example.service.AppLockGuard
import com.example.model.AppStorageInfo
import com.example.model.BUILT_IN_WALLPAPERS
import com.example.model.DeviceTelemetry
import com.example.model.DiyThemeConfig
import com.example.model.FolderStyle
import com.example.model.GestureAction
import com.example.model.IconShapeStyle
import com.example.model.InstalledAppInfo
import com.example.model.LabelColorMode
import com.example.model.LauncherFontStyle
import com.example.model.LauncherSettings
import com.example.model.LauncherThemePreset
import com.example.model.NEW_BADGE_WINDOW_MS
import com.example.model.NotificationBadgeStyle
import com.example.model.SmartCategory
import com.example.model.StorageSortMode
import com.example.model.TransitionEffect
import com.example.model.VaultLockMode
import com.example.model.WeatherInfo
import com.example.model.computeStorageOverviewSummary
import com.example.model.filterAndSortStorageApps
import com.example.model.isNewInstallActive
import com.example.model.mergeWeatherWithCache
import com.example.model.nextNewBadgeExpiryMillis
import com.example.service.AliumNotificationListenerService
import com.example.service.NotificationSnapshotEntry
import com.example.ui.components.findIntermediateDot
import com.example.ui.screens.matchesFuzzyAppQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.io.Reader
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

class ExampleUnitTest {

    @Test
    fun allThemePresetsMapToValidWallpapers() {
        val wallpaperIds = BUILT_IN_WALLPAPERS.map { it.id }.toSet()
        assertEquals(18, LauncherThemePreset.entries.size)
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
        assertEquals(7, TransitionEffect.entries.size)
        assertTrue(TransitionEffect.CARD_FLIP in TransitionEffect.entries)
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

    @Test
    fun vaultCryptoDerivesSaltedPbkdf2AndMigratesLegacySha256() {
        val d1 = VaultCrypto.deriveSecret("1234", iterations = 1_000)
        val d2 = VaultCrypto.deriveSecret("1234", iterations = 1_000)
        assertNotEquals(d1.salt, d2.salt)
        assertNotEquals(d1.hash, d2.hash)
        assertTrue(d1.hash.startsWith("pbkdf2_sha256:1000:"))

        val okResult = VaultCrypto.verifySecret("1234", d1.hash, d1.salt)
        assertTrue(okResult.verified)
        assertFalse(okResult.needsMigration)

        val badResult = VaultCrypto.verifySecret("9999", d1.hash, d1.salt)
        assertFalse(badResult.verified)
        assertFalse(badResult.needsMigration)

        val legacyHash = VaultCrypto.legacySha256Hex("0123")
        val legacyOk = VaultCrypto.verifySecret("0123", legacyHash, null)
        assertTrue(legacyOk.verified)
        assertTrue(legacyOk.needsMigration)

        val legacyBad = VaultCrypto.verifySecret("4567", legacyHash, null)
        assertFalse(legacyBad.verified)
        assertFalse(legacyBad.needsMigration)
    }

    @Test
    fun patternLockIntermediateDotDetectionFollowsAndroid3x3Rules() {
        assertEquals(1, findIntermediateDot(0, 2))
        assertEquals(3, findIntermediateDot(0, 6))
        assertEquals(4, findIntermediateDot(0, 8))
        assertEquals(4, findIntermediateDot(2, 6))
        assertEquals(4, findIntermediateDot(1, 7))
        assertEquals(4, findIntermediateDot(3, 5))
        assertEquals(7, findIntermediateDot(6, 8))
        assertEquals(5, findIntermediateDot(8, 2))

        // Knight-style or adjacent moves have no collinear midpoint
        assertNull(findIntermediateDot(0, 1))
        assertNull(findIntermediateDot(0, 5))
        assertNull(findIntermediateDot(0, 7))
        assertNull(findIntermediateDot(1, 6))
        assertNull(findIntermediateDot(4, 4))
    }

    @Test
    fun weatherAndTelemetryDefaultsRepresentUnavailableStateTruthfully() {
        val telemetry = DeviceTelemetry()
        assertNull(telemetry.batteryPercent)
        assertEquals(0f, telemetry.totalStorageGb, 0.001f)
        assertEquals(0f, telemetry.totalRamGb, 0.001f)

        val weather = WeatherInfo(city = "Lahore", conditionLabel = "Unavailable")
        assertNull(weather.tempCelsius)
        assertFalse(weather.isLive)
        assertEquals(-1, weather.weatherCode)

        val cachedWeather = WeatherInfo(
            city = "Lahore",
            tempCelsius = 31,
            conditionLabel = "Clear",
            weatherCode = 0,
            isLive = true,
            timestampMillis = 123456L,
        )
        val offlineFailedFetch = WeatherInfo(
            city = "Lahore",
            tempCelsius = null,
            conditionLabel = "Offline / No response",
            weatherCode = -1,
            isLive = false,
        )
        val preserved = mergeWeatherWithCache(offlineFailedFetch, cachedWeather, "Lahore")
        assertEquals("Lahore", preserved.city)
        assertEquals(31, preserved.tempCelsius)
        assertEquals("Clear (Offline)", preserved.conditionLabel)
        assertEquals(0, preserved.weatherCode)
        assertFalse(preserved.isLive)

        val liveFetch = WeatherInfo(
            city = "Karachi",
            tempCelsius = 29,
            conditionLabel = "Partly Cloudy",
            weatherCode = 2,
            isLive = true,
            timestampMillis = 200000L,
        )
        val fresh = mergeWeatherWithCache(liveFetch, cachedWeather, "Karachi")
        assertEquals("Karachi", fresh.city)
        assertEquals(29, fresh.tempCelsius)
        assertTrue(fresh.isLive)

        val noCacheFallback = mergeWeatherWithCache(
            offlineFailedFetch.copy(city = "Islamabad"),
            null,
            "Islamabad",
        )
        assertEquals("Islamabad", noCacheFallback.city)
        assertNull(noCacheFallback.tempCelsius)
        assertFalse(noCacheFallback.isLive)
    }

    @Test
    fun newInstallBadgeExpiresAt48HoursAndTracksNearestExpiry() {
        val installTime = 1_000_000L
        assertTrue(isNewInstallActive("com.example.fresh", emptySet(), installTime, installTime + 1_000L))
        assertFalse(isNewInstallActive("com.example.fresh", emptySet(), installTime, installTime + NEW_BADGE_WINDOW_MS))
        assertFalse(isNewInstallActive("com.example.fresh", setOf("com.example.fresh"), installTime, installTime + 1_000L))
        assertFalse(isNewInstallActive("com.example.fresh", emptySet(), 0L, installTime + 1_000L))

        val apps = listOf(
            InstalledAppInfo("com.seen", "Main", "Seen", SmartCategory.TOOLS, firstInstallTime = installTime + 500L),
            InstalledAppInfo("com.later", "Main", "Later", SmartCategory.TOOLS, firstInstallTime = installTime + 5_000L),
            InstalledAppInfo("com.sooner", "Main", "Sooner", SmartCategory.TOOLS, firstInstallTime = installTime + 1_000L),
        )
        assertEquals(
            installTime + 1_000L + NEW_BADGE_WINDOW_MS,
            nextNewBadgeExpiryMillis(apps, setOf("com.seen"), installTime + 10_000L),
        )
        assertNull(
            nextNewBadgeExpiryMillis(apps, setOf("com.seen"), installTime + 6_000L + NEW_BADGE_WINDOW_MS),
        )
    }

    @Test
    fun iconPackUriEncodingAndComponentNormalizationWorkCorrectly() {
        val uri = IconPackEngine.encodePackIconUri("com.alium.icons", "ic_whatsapp")
        assertEquals("pack://com.alium.icons/ic_whatsapp", uri)
        assertEquals("com.alium.icons" to "ic_whatsapp", IconPackEngine.decodePackIconUri(uri))
        assertNull(IconPackEngine.decodePackIconUri("content://media/external/images/1"))
        assertNull(IconPackEngine.decodePackIconUri("pack://broken"))

        val variantsShort = IconPackEngine.normalizeComponentVariants("ComponentInfo{com.example/.MainActivity}")
        assertTrue("ComponentInfo{com.example/.MainActivity}" in variantsShort)
        assertTrue("ComponentInfo{com.example/com.example.MainActivity}" in variantsShort)

        val variantsFull = IconPackEngine.normalizeComponentVariants("ComponentInfo{com.example/com.example.HomeActivity}")
        assertTrue("ComponentInfo{com.example/com.example.HomeActivity}" in variantsFull)
        assertTrue("ComponentInfo{com.example/.HomeActivity}" in variantsFull)

        assertEquals(
            "com.example",
            IconPackEngine.extractPackageFromComponent("ComponentInfo{com.example/com.example.MainActivity}"),
        )
        assertEquals(IconShapeStyle.NATIVE, IconShapeStyle.entries.first())
    }

    @Test
    fun iconPackEngineParsesAppFilterDrawableAndResolvesFallbacks() {
        val appFilterXml = """
            <resources>
                <iconback img1="iconback_one" img2="iconback_two" />
                <iconmask img1="iconmask_squircle" />
                <iconupon img1="iconupon_gloss" />
                <scale factor="0.82" />
                <item component="ComponentInfo{com.whatsapp/.Main}" drawable="whatsapp" />
                <item component="ComponentInfo{com.spotify.music/com.spotify.music.MainActivity}" drawable="spotify" />
                <calendar component="ComponentInfo{com.google.android.calendar/com.android.calendar.AllInOneActivity}" prefix="calendar_" />
            </resources>
        """.trimIndent()
        val drawableXml = """
            <resources>
                <item drawable="whatsapp" />
                <item drawable="alium_camera" />
                <item drawable="alium_dialer" />
            </resources>
        """.trimIndent()

        val parsed = IconPackEngine.parseAppFilterXml(domBackedPullParser(appFilterXml))
        assertEquals(listOf("iconback_one", "iconback_two"), parsed.iconBacks)
        assertEquals(listOf("iconmask_squircle"), parsed.iconMasks)
        assertEquals(listOf("iconupon_gloss"), parsed.iconUpons)
        assertEquals(0.82f, parsed.scaleFactor, 0.001f)
        assertTrue(parsed.hasMaskingAssets)

        // Exact & shorthand normalized match
        assertEquals(
            "whatsapp",
            IconPackEngine.resolvePackDrawableName(parsed, "com.whatsapp", "com.whatsapp.Main", dayOfMonth = 15),
        )
        // Case-insensitive match
        assertEquals(
            "spotify",
            IconPackEngine.resolvePackDrawableName(parsed, "com.spotify.music", ".mainactivity", dayOfMonth = 15),
        )
        // Package-level fallback when activity name differs
        assertEquals(
            "whatsapp",
            IconPackEngine.resolvePackDrawableName(parsed, "com.whatsapp", "com.whatsapp.HomeLauncher", dayOfMonth = 15),
        )
        // Dynamic calendar resolution with day-of-month suffix
        assertEquals(
            "calendar_27",
            IconPackEngine.resolvePackDrawableName(
                parsed,
                "com.google.android.calendar",
                "com.android.calendar.AllInOneActivity",
                dayOfMonth = 27,
            ),
        )

        val drawables = IconPackEngine.parseDrawableXml(domBackedPullParser(drawableXml))
        assertEquals(listOf("whatsapp", "alium_camera", "alium_dialer"), drawables)
    }

    @Test
    fun iconCacheMemoryBudgetBoundsAreSafe() {
        assertEquals(8 * 1024, AppRepository.computeIconCacheMaxKb(32))
        assertEquals(16 * 1024, AppRepository.computeIconCacheMaxKb(128))
        assertEquals(24 * 1024, AppRepository.computeIconCacheMaxKb(512))
    }

    @Test
    fun vaultValidationAndAttemptLimiterEnforceSecurityRules() {
        assertTrue(VaultCrypto.isValidPin("1234"))
        assertFalse(VaultCrypto.isValidPin("123"))
        assertFalse(VaultCrypto.isValidPin("12a4"))

        assertTrue(VaultCrypto.isValidPattern("0125"))
        assertFalse(VaultCrypto.isValidPattern("012"))
        assertFalse(VaultCrypto.isValidPattern("0112"))
        assertFalse(VaultCrypto.isValidPattern("0129"))

        // Missing or blank stored hashes must always fail closed
        assertFalse(VaultCrypto.verifySecret("1234", null, null).verified)
        assertFalse(VaultCrypto.verifySecret("1234", "", "abcd").verified)

        val limiter = VaultAttemptLimiter(maxFreeAttempts = 5, baseCooldownMs = 15_000L, maxCooldownMs = 60_000L)
        assertEquals(0L, limiter.remainingCooldownMs(1_000L))
        repeat(4) { idx ->
            assertEquals(0L, limiter.recordFailure(1_000L + idx))
        }
        assertEquals(15_000L, limiter.recordFailure(2_000L))
        assertEquals(10_000L, limiter.remainingCooldownMs(7_000L))
        assertEquals(30_000L, limiter.recordFailure(18_000L))
        limiter.recordSuccess()
        assertEquals(0L, limiter.remainingCooldownMs(18_001L))
    }

    @Test
    fun appLockGuardEnforcesLockAndResetsOnAppSwitchOrHome() {
        AppLockGuard.clearTemporaryUnlock()
        AppLockGuard.updateKnownPackages(setOf("com.whatsapp", "com.android.chrome"))
        AppLockGuard.updateConfig(setOf("com.whatsapp"), hasVaultSecret = true)

        val ownPkg = "com.aistudio.aliumnova.xkqvmr"

        // Unlocked/own package always allowed
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged(ownPkg, ownPkg, 1_000L),
        )
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.android.chrome", ownPkg, 1_100L),
        )

        // Locked app prompts unlock, then debounces rapid duplicate events
        assertEquals(
            AppLockGuard.LockAction.PROMPT_UNLOCK,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 2_000L),
        )
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 2_200L),
        )

        // Granting temporary unlock allows app + transient SystemUI/IME without re-locking
        AppLockGuard.grantTemporaryUnlock("com.whatsapp")
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 3_500L),
        )
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.android.systemui", ownPkg, 4_000L),
        )
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 4_500L),
        )

        // Switching to another known installed app invalidates temporary unlock -> returning re-locks
        assertEquals(
            AppLockGuard.LockAction.ALLOW,
            AppLockGuard.onWindowStateChanged("com.android.chrome", ownPkg, 5_000L),
        )
        assertEquals(
            AppLockGuard.LockAction.PROMPT_UNLOCK,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 6_000L),
        )

        // Returning home also clears temporary unlock
        AppLockGuard.grantTemporaryUnlock("com.whatsapp")
        AppLockGuard.clearTemporaryUnlock()
        assertEquals(
            AppLockGuard.LockAction.PROMPT_UNLOCK,
            AppLockGuard.onWindowStateChanged("com.whatsapp", ownPkg, 7_500L),
        )
        AppLockGuard.clearTemporaryUnlock()
        AppLockGuard.updateConfig(emptySet(), hasVaultSecret = false)
    }

    private fun domBackedPullParser(xml: String): XmlPullParser {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(xml.byteInputStream())
        val events = mutableListOf<Pair<Int, Element?>>()
        fun walk(el: Element) {
            events += XmlPullParser.START_TAG to el
            val children = el.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node is Element) walk(node)
            }
            events += XmlPullParser.END_TAG to el
        }
        walk(doc.documentElement)
        events += XmlPullParser.END_DOCUMENT to null

        return object : XmlPullParser {
            var index = -1
            private fun currentEl(): Element? = events.getOrNull(index)?.second

            override fun getEventType(): Int =
                if (index < 0) XmlPullParser.START_DOCUMENT else events[index].first

            override fun next(): Int {
                if (index < events.lastIndex) index++
                return getEventType()
            }

            override fun getName(): String? = currentEl()?.tagName
            override fun getAttributeCount(): Int = currentEl()?.attributes?.length ?: 0
            override fun getAttributeValue(i: Int): String? = currentEl()?.attributes?.item(i)?.nodeValue
            override fun getAttributeValue(ns: String?, name: String): String? =
                currentEl()?.getAttribute(name)?.takeIf { it.isNotEmpty() || currentEl()?.hasAttribute(name) == true }

            override fun setFeature(name: String?, state: Boolean) {}
            override fun getFeature(name: String?): Boolean = false
            override fun setProperty(name: String?, value: Any?) {}
            override fun getProperty(name: String?): Any? = null
            override fun setInput(reader: Reader?) {}
            override fun setInput(inputStream: InputStream?, inputEncoding: String?) {}
            override fun getInputEncoding(): String? = null
            override fun defineEntityReplacementText(entityName: String?, replacementText: String?) {}
            override fun getNamespaceCount(depth: Int): Int = 0
            override fun getNamespacePrefix(pos: Int): String? = null
            override fun getNamespaceUri(pos: Int): String? = null
            override fun getNamespace(prefix: String?): String? = null
            override fun getDepth(): Int = 0
            override fun getPositionDescription(): String = ""
            override fun getLineNumber(): Int = 0
            override fun getColumnNumber(): Int = 0
            override fun isWhitespace(): Boolean = false
            override fun getText(): String? = null
            override fun getTextCharacters(holderForStartAndLength: IntArray?): CharArray? = null
            override fun getNamespace(): String? = null
            override fun getPrefix(): String? = null
            override fun isEmptyElementTag(): Boolean = false
            override fun getAttributeNamespace(index: Int): String = ""
            override fun getAttributeName(index: Int): String? = currentEl()?.attributes?.item(index)?.nodeName
            override fun getAttributePrefix(index: Int): String? = null
            override fun getAttributeType(index: Int): String = "CDATA"
            override fun isAttributeDefault(index: Int): Boolean = false
            override fun nextToken(): Int = next()
            override fun require(type: Int, namespace: String?, name: String?) {}
            override fun nextText(): String = ""
            override fun nextTag(): Int = next()
        }
    }
}
