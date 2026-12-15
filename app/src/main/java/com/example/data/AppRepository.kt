package com.example.data

import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.util.LruCache
import android.view.View
import androidx.annotation.DrawableRes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AppQuickShortcutInfo
import com.example.model.DeviceTelemetry
import com.example.model.IconPackInfo
import com.example.model.InstalledAppInfo
import com.example.model.SmartCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStreamReader
import kotlin.math.roundToInt

class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(500)
    @Volatile private var activeIconPackPackage: String? = null
    @Volatile private var iconPackMap: Map<String, String> = emptyMap()
    @Volatile private var iconPackResources: Resources? = null
    @Volatile private var perAppCustomIcons: Map<String, String> = emptyMap()

    suspend fun loadInstalledApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val selfPackage = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .map { info ->
                val activityInfo = info.activityInfo
                val pkg = activityInfo.packageName
                val appInfo = activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                val installedAt = try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)).firstInstallTime
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0).firstInstallTime
                    }
                } catch (_: Exception) {
                    0L
                }
                InstalledAppInfo(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = label,
                    category = categorizeApp(appInfo, pkg, label, isSystem),
                    isSystemApp = isSystem,
                    firstInstallTime = installedAt,
                )
            }
            .distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    suspend fun setIconConfig(iconPackPackage: String?, customIcons: Map<String, String>) {
        if (activeIconPackPackage == iconPackPackage && perAppCustomIcons == customIcons) return
        withContext(Dispatchers.IO) {
            if (activeIconPackPackage == iconPackPackage && perAppCustomIcons == customIcons) return@withContext
            val oldPack = activeIconPackPackage
            val oldCustomIcons = perAppCustomIcons
            val packChanged = oldPack != iconPackPackage
            activeIconPackPackage = iconPackPackage
            perAppCustomIcons = customIcons
            if (packChanged) {
                iconCache.evictAll()
            } else {
                val changedKeys = (oldCustomIcons.keys + customIcons.keys).filter { key ->
                    oldCustomIcons[key] != customIcons[key]
                }
                val packPrefix = oldPack.orEmpty()
                for (compKey in changedKeys) {
                    iconCache.remove("$packPrefix:${oldCustomIcons[compKey].orEmpty()}:$compKey")
                    iconCache.remove("$packPrefix:${customIcons[compKey].orEmpty()}:$compKey")
                }
            }
            if (!packChanged) return@withContext
            if (iconPackPackage.isNullOrBlank()) {
                iconPackMap = emptyMap()
                iconPackResources = null
                return@withContext
            }
            try {
                val res = pm.getResourcesForApplication(iconPackPackage)
                iconPackResources = res
                iconPackMap = parseIconPackAppFilter(res, iconPackPackage)
            } catch (_: Exception) {
                iconPackMap = emptyMap()
                iconPackResources = null
            }
        }
    }

    fun getCachedAppIcon(
        packageName: String,
        activityName: String,
        monochrome: Boolean = false,
    ): ImageBitmap? {
        val componentKey = "$packageName/$activityName"
        if (monochrome && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            iconCache.get("mono:$componentKey")?.let { return it }
        }
        val customUri = perAppCustomIcons[componentKey]
        val cacheKey = "${activeIconPackPackage.orEmpty()}:${customUri.orEmpty()}:$componentKey"
        return iconCache.get(cacheKey)
    }

    suspend fun preloadIcons(apps: List<InstalledAppInfo>) = withContext(Dispatchers.IO) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val limit = if (powerManager?.isPowerSaveMode == true) 16 else 40
        apps.take(limit).forEachIndexed { idx, app ->
            if (getCachedAppIcon(app.packageName, app.activityName) == null) {
                getAppIcon(app.packageName, app.activityName)
            }
            if ((idx + 1) % 8 == 0) {
                yield()
            }
        }
    }

    suspend fun getAppIcon(packageName: String, activityName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val componentKey = "$packageName/$activityName"
            val customUri = perAppCustomIcons[componentKey]
            val cacheKey = "${activeIconPackPackage.orEmpty()}:${customUri.orEmpty()}:$componentKey"
            iconCache.get(cacheKey)?.let { return@withContext it }

            if (!customUri.isNullOrBlank()) {
                val customBmp = decodeUriBitmap(customUri, 160)?.asImageBitmap()
                if (customBmp != null) {
                    iconCache.put(cacheKey, customBmp)
                    return@withContext customBmp
                }
            }

            val drawable: Drawable? = try {
                loadFromIconPack(packageName, activityName)
                    ?: pm.getActivityIcon(ComponentName(packageName, activityName))
            } catch (_: Exception) {
                try {
                    pm.getApplicationIcon(packageName)
                } catch (_: Exception) {
                    null
                }
            }

            val bitmap = drawable?.let { drawableToBitmap(it, 160) }?.asImageBitmap()
            if (bitmap != null) {
                iconCache.put(cacheKey, bitmap)
            }
            bitmap
        }

    suspend fun getMonochromeAppIcon(packageName: String, activityName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@withContext null
            val cacheKey = "mono:$packageName/$activityName"
            iconCache.get(cacheKey)?.let { return@withContext it }
            val drawable = try {
                pm.getActivityIcon(ComponentName(packageName, activityName))
            } catch (_: Exception) {
                null
            }
            val monoDrawable = (drawable as? AdaptiveIconDrawable)?.monochrome ?: return@withContext null
            val bitmap = drawableToBitmap(monoDrawable, 160).asImageBitmap()
            iconCache.put(cacheKey, bitmap)
            bitmap
        }

    private fun decodeUriBitmap(uriString: String, targetSize: Int): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > targetSize * 2 &&
                (boundsOpts.outHeight / sampleSize) > targetSize * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadAppQuickShortcuts(packageName: String): List<AppQuickShortcutInfo> =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
            try {
                val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                    ?: return@withContext emptyList()
                if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
                val query = LauncherApps.ShortcutQuery().apply {
                    setPackage(packageName)
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                    )
                }
                val shortcuts: List<ShortcutInfo> = launcherApps.getShortcuts(query, Process.myUserHandle())
                    ?: return@withContext emptyList()
                shortcuts
                    .filter { it.isEnabled }
                    .take(4)
                    .map { s ->
                        AppQuickShortcutInfo(
                            id = s.id,
                            packageName = s.`package`,
                            shortLabel = (s.shortLabel ?: s.longLabel ?: s.id).toString(),
                        )
                    }
            } catch (_: Exception) {
                emptyList()
            }
        }

    fun launchAppShortcut(packageName: String, shortcutId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return false
            launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun loadFromIconPack(packageName: String, activityName: String): Drawable? {
        val packPkg = activeIconPackPackage ?: return null
        val packRes = iconPackResources ?: return null
        val componentString = "ComponentInfo{$packageName/$activityName}"
        val drawableName = iconPackMap[componentString] ?: iconPackMap[packageName] ?: return null
        val resId = packRes.getIdentifier(drawableName, "drawable", packPkg)
        if (resId == 0) return null
        return try {
            packRes.getDrawable(resId, null)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseIconPackAppFilter(res: Resources, packageName: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val xmlId = res.getIdentifier("appfilter", "xml", packageName)
            val parser: XmlPullParser = if (xmlId != 0) {
                res.getXml(xmlId)
            } else {
                val assetStream = res.assets.open("appfilter.xml")
                XmlPullParserFactory.newInstance().newPullParser().apply {
                    setInput(InputStreamReader(assetStream))
                }
            }
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        result[component] = drawable
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        }
        return result
    }

    suspend fun loadInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
        )
        val packs = mutableMapOf<String, IconPackInfo>()
        for (action in actions) {
            val intent = Intent(action)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in infos) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg != context.packageName && !packs.containsKey(pkg)) {
                    val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    packs[pkg] = IconPackInfo(pkg, label)
                }
            }
        }
        packs.values.sortedBy { it.label.lowercase() }
    }

    fun launchApp(
        packageName: String,
        activityName: String,
        hostView: View? = null,
        sourceBounds: Rect? = null,
    ): Boolean {
        val launchCtx = hostView?.context ?: context
        val optionsBundle: Bundle? = if (hostView != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                if (sourceBounds != null && sourceBounds != Rect.Zero && sourceBounds.width > 0f && sourceBounds.height > 0f) {
                    ActivityOptions.makeClipRevealAnimation(
                        hostView,
                        sourceBounds.left.roundToInt(),
                        sourceBounds.top.roundToInt(),
                        sourceBounds.width.roundToInt().coerceAtLeast(1),
                        sourceBounds.height.roundToInt().coerceAtLeast(1),
                    ).toBundle()
                } else {
                    ActivityOptions.makeScaleUpAnimation(
                        hostView,
                        (hostView.width / 2).coerceAtLeast(0),
                        (hostView.height / 2).coerceAtLeast(0),
                        1,
                        1,
                    ).toBundle()
                }
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(packageName, activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            if (optionsBundle != null) {
                launchCtx.startActivity(intent, optionsBundle)
            } else {
                launchCtx.startActivity(intent)
            }
            true
        } catch (_: Exception) {
            val fallback = pm.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (fallback != null) {
                if (optionsBundle != null) {
                    launchCtx.startActivity(fallback, optionsBundle)
                } else {
                    launchCtx.startActivity(fallback)
                }
                true
            } else {
                false
            }
        }
    }

    fun openAppInfo(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openWebSearch(query: String) {
        try {
            val encoded = Uri.encode(query)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openSystemClock() {
        try {
            val intent = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (_: Exception) {
            }
        }
    }

    fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val res = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return res?.activityInfo?.packageName == context.packageName
    }

    fun createDefaultLauncherIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun expandNotificationShade() {
        try {
            @Suppress("WrongConstant")
            val service = context.getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(service)
        } catch (_: Exception) {
            openSystemSettings(Settings.ACTION_NOTIFICATION_ASSISTANT_SETTINGS)
        }
    }

    fun toggleFlashlight(turnOn: Boolean): Boolean {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cameraManager.setTorchMode(cameraId, turnOn)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun applyDrawableAsSystemWallpaper(@DrawableRes resId: Int): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val wm = WallpaperManager.getInstance(context)
                val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return@withContext false
                wm.setBitmap(bmp)
                true
            } catch (_: Exception) {
                false
            }
        }

    fun readDeviceTelemetry(): DeviceTelemetry {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 85
        val charging = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            bm?.isCharging ?: false
        } else {
            false
        }

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes.toFloat().coerceAtLeast(1f)
        val freeBytes = stat.availableBytes.toFloat()
        val gb = 1024f * 1024f * 1024f
        val totalStorageGb = totalBytes / gb
        val usedStorageGb = ((totalBytes - freeBytes) / gb).coerceAtLeast(0f)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = (memInfo.totalMem.toFloat() / gb).coerceAtLeast(1f)
        val availRamGb = memInfo.availMem.toFloat() / gb
        val usedRamGb = (totalRamGb - availRamGb).coerceAtLeast(0.2f)

        return DeviceTelemetry(
            batteryPercent = battery,
            isCharging = charging,
            usedStorageGb = usedStorageGb,
            totalStorageGb = totalStorageGb,
            usedRamGb = usedRamGb,
            totalRamGb = totalRamGb,
        )
    }

    private fun categorizeApp(
        appInfo: ApplicationInfo,
        pkg: String,
        label: String,
        isSystem: Boolean,
    ): SmartCategory {
        val lowerPkg = pkg.lowercase()
        val lowerLabel = label.lowercase()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return SmartCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> return SmartCategory.SOCIAL
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_AUDIO -> return SmartCategory.MEDIA
                ApplicationInfo.CATEGORY_IMAGE -> return SmartCategory.PHOTOGRAPHY
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return SmartCategory.PRODUCTIVITY
            }
        }

        return when {
            listOf("whatsapp", "telegram", "facebook", "instagram", "snapchat", "messenger", "twitter", "discord", "viber", "imo", "signal", "dialer", "contacts", "messaging", "mms", "sms", "phone").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.SOCIAL

            listOf("youtube", "spotify", "netflix", "music", "video", "player", "tiktok", "vlc", "mxtech", "podcast", "radio", "soundcloud").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.MEDIA

            listOf("game", "pubg", "freefire", "ludo", "chess", "candy", "clash", "roblox", "minecraft").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.GAMES

            listOf("camera", "gallery", "photos", "snapseed", "lightroom", "canva", "editor").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.PHOTOGRAPHY

            listOf("bank", "pay", "wallet", "jazzcash", "easypaisa", "daraz", "amazon", "shop", "store", "finance", "crypto", "binance").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.FINANCE

            listOf("docs", "sheets", "drive", "notes", "keep", "calendar", "gmail", "mail", "outlook", "office", "pdf", "word", "clock", "alarm").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.PRODUCTIVITY

            isSystem && listOf("settings", "vending", "android.settings", "files", "documentsui").any {
                lowerPkg.contains(it)
            } -> SmartCategory.SYSTEM

            listOf("chrome", "browser", "maps", "translate", "calculator", "weather", "compass", "files", "search").any {
                lowerPkg.contains(it) || lowerLabel.contains(it)
            } -> SmartCategory.TOOLS

            isSystem -> SmartCategory.SYSTEM
            else -> SmartCategory.TOOLS
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, targetSize, targetSize, true)
        }
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: targetSize
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: targetSize
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return if (w != targetSize || h != targetSize) {
            Bitmap.createScaledBitmap(bitmap, targetSize, targetSize, true)
        } else {
            bitmap
        }
    }
}
