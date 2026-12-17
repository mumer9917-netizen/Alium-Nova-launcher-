package com.example.data

import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.util.Log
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
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

class AppRepository(private val context: Context) {

    private data class MaskingAssets(
        val backs: List<Bitmap>,
        val mask: Bitmap?,
        val upon: Bitmap?,
    )

    private val pm: PackageManager = context.packageManager
    private val iconCache = LruCache<String, ImageBitmap>(600)
    private val failedCustomIconUris = ConcurrentHashMap.newKeySet<String>()
    private val iconLock = Any()
    @Volatile private var activeIconPackPackage: String? = null
    @Volatile private var parsedIconPack: ParsedIconPackData = ParsedIconPackData()
    @Volatile private var iconPackResources: Resources? = null
    @Volatile private var maskingAssets: MaskingAssets? = null
    @Volatile private var perAppCustomIcons: Map<String, String> = emptyMap()
    @Volatile var iconConfigVersion: Int = 0
        private set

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

    suspend fun setIconConfig(
        iconPackPackage: String?,
        customIcons: Map<String, String>,
        forceReload: Boolean = false,
    ) {
        if (!forceReload && activeIconPackPackage == iconPackPackage && perAppCustomIcons == customIcons) return
        withContext(Dispatchers.IO) {
            synchronized(iconLock) {
                if (!forceReload && activeIconPackPackage == iconPackPackage && perAppCustomIcons == customIcons) {
                    return@withContext
                }
                val oldPack = activeIconPackPackage
                val oldCustomIcons = perAppCustomIcons
                val packChanged = oldPack != iconPackPackage || forceReload
                activeIconPackPackage = iconPackPackage
                perAppCustomIcons = customIcons
                if (packChanged) {
                    iconCache.evictAll()
                    failedCustomIconUris.clear()
                    if (iconPackPackage.isNullOrBlank()) {
                        parsedIconPack = ParsedIconPackData()
                        iconPackResources = null
                        maskingAssets = null
                    } else {
                        try {
                            val res = pm.getResourcesForApplication(iconPackPackage)
                            val parsed = IconPackEngine.loadParsedIconPack(res, iconPackPackage)
                            iconPackResources = res
                            parsedIconPack = parsed
                            maskingAssets = if (parsed.hasMaskingAssets) {
                                loadMaskingAssets(res, iconPackPackage, parsed)
                            } else {
                                null
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed to load icon pack $iconPackPackage", e)
                            parsedIconPack = ParsedIconPackData()
                            iconPackResources = null
                            maskingAssets = null
                        }
                    }
                } else {
                    val changedKeys = (oldCustomIcons.keys + customIcons.keys).filter { key ->
                        oldCustomIcons[key] != customIcons[key]
                    }
                    val packPrefix = oldPack.orEmpty()
                    for (compKey in changedKeys) {
                        oldCustomIcons[compKey]?.let { failedCustomIconUris.remove(it) }
                        customIcons[compKey]?.let { failedCustomIconUris.remove(it) }
                        iconCache.remove("$packPrefix:${oldCustomIcons[compKey].orEmpty()}:$compKey")
                        iconCache.remove("$packPrefix:${customIcons[compKey].orEmpty()}:$compKey")
                    }
                }
                iconConfigVersion += 1
            }
        }
    }

    suspend fun invalidatePackageIcons(changedPackage: String?) {
        if (changedPackage.isNullOrBlank()) return
        if (changedPackage == activeIconPackPackage) {
            setIconConfig(activeIconPackPackage, perAppCustomIcons, forceReload = true)
            return
        }
        withContext(Dispatchers.IO) {
            synchronized(iconLock) {
                val snapshot = iconCache.snapshot()
                for (key in snapshot.keys) {
                    if (key.contains(":$changedPackage/") || key.endsWith(":$changedPackage") || key.startsWith("mono:$changedPackage/")) {
                        iconCache.remove(key)
                    }
                }
                iconConfigVersion += 1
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
            val packPkgSnapshot = activeIconPackPackage.orEmpty()
            val cacheKey = "$packPkgSnapshot:${customUri.orEmpty()}:$componentKey"
            iconCache.get(cacheKey)?.let { return@withContext it }

            if (!customUri.isNullOrBlank()) {
                val packPair = IconPackEngine.decodePackIconUri(customUri)
                if (packPair != null) {
                    val packIconBmp = loadIconPackDrawableBitmap(packPair.first, packPair.second)
                    if (packIconBmp != null) {
                        iconCache.put(cacheKey, packIconBmp)
                        return@withContext packIconBmp
                    }
                } else if (customUri !in failedCustomIconUris) {
                    val customBmp = decodeUriBitmap(customUri, 160)?.asImageBitmap()
                    if (customBmp != null) {
                        iconCache.put(cacheKey, customBmp)
                        return@withContext customBmp
                    }
                    failedCustomIconUris.add(customUri)
                }
            }

            val packBitmap = loadFromIconPackBitmap(packageName, activityName)
            if (packBitmap != null) {
                val imgBmp = packBitmap.asImageBitmap()
                iconCache.put(cacheKey, imgBmp)
                return@withContext imgBmp
            }

            val drawable: Drawable? = try {
                pm.getActivityIcon(ComponentName(packageName, activityName))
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
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return null
            }
            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > targetSize * 2 ||
                (boundsOpts.outHeight / sampleSize) > targetSize * 2
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            if (raw.width == targetSize && raw.height == targetSize) {
                return raw
            }
            val scaled = Bitmap.createScaledBitmap(raw, targetSize, targetSize, true)
            if (scaled !== raw) {
                raw.recycle()
            }
            scaled
        } catch (e: Exception) {
            Log.w(TAG, "Failed to decode custom icon bitmap for $uriString", e)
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

    private fun loadMaskingAssets(
        res: Resources,
        packPkg: String,
        parsed: ParsedIconPackData,
    ): MaskingAssets? {
        val backs = parsed.iconBacks.mapNotNull { loadPackDrawableBitmapRaw(res, packPkg, it, 160) }
        val mask = parsed.iconMasks.firstOrNull()?.let { loadPackDrawableBitmapRaw(res, packPkg, it, 160) }
        val upon = parsed.iconUpons.firstOrNull()?.let { loadPackDrawableBitmapRaw(res, packPkg, it, 160) }
        if (backs.isEmpty() && mask == null && upon == null) return null
        return MaskingAssets(backs = backs, mask = mask, upon = upon)
    }

    private fun loadPackDrawableBitmapRaw(
        res: Resources,
        packPkg: String,
        drawableName: String,
        targetSize: Int,
    ): Bitmap? {
        val resId = resolvePackDrawableId(res, packPkg, drawableName)
        if (resId == 0) return null
        return try {
            res.getDrawable(resId, null)?.let { drawableToBitmap(it, targetSize) }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolvePackDrawableId(res: Resources, packPkg: String, drawableName: String): Int {
        val clean = drawableName.trim()
        if (clean.isEmpty()) return 0
        val exact = res.getIdentifier(clean, "drawable", packPkg)
        if (exact != 0) return exact
        val lower = clean.lowercase()
        if (lower != clean) {
            val lowerId = res.getIdentifier(lower, "drawable", packPkg)
            if (lowerId != 0) return lowerId
        }
        return res.getIdentifier(clean, "mipmap", packPkg)
    }

    private fun loadFromIconPackBitmap(packageName: String, activityName: String): Bitmap? {
        val packPkg = activeIconPackPackage ?: return null
        val packRes = iconPackResources ?: return null
        val parsed = parsedIconPack
        val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val drawableName = IconPackEngine.resolvePackDrawableName(
            data = parsed,
            packageName = packageName,
            activityName = activityName,
            dayOfMonth = dayOfMonth,
        )
        if (!drawableName.isNullOrBlank()) {
            loadPackDrawableBitmapRaw(packRes, packPkg, drawableName, 160)?.let { return it }
        }

        val masking = maskingAssets ?: return null
        val systemDrawable: Drawable = try {
            pm.getActivityIcon(ComponentName(packageName, activityName))
        } catch (_: Exception) {
            try {
                pm.getApplicationIcon(packageName)
            } catch (_: Exception) {
                return null
            }
        }
        val appBitmap = drawableToBitmap(systemDrawable, 160)
        val chosenBack = if (masking.backs.isNotEmpty()) {
            masking.backs[abs(packageName.hashCode()) % masking.backs.size]
        } else {
            null
        }
        return IconPackEngine.renderMaskedIconBitmap(
            appBitmap = appBitmap,
            scaleFactor = parsed.scaleFactor,
            iconBack = chosenBack,
            iconMask = masking.mask,
            iconUpon = masking.upon,
            targetSize = 160,
        )
    }

    suspend fun loadInstalledIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val candidates = linkedMapOf<String, String>()
        val selfPkg = context.packageName

        fun addCandidate(pkg: String, label: String?) {
            if (pkg == selfPkg) return
            val cleanLabel = label?.trim().orEmpty().ifBlank { pkg }
            if (!candidates.containsKey(pkg)) {
                candidates[pkg] = cleanLabel
            }
        }

        // 1. Standard action-based icon pack discovery (Alium, ADW, Nova, Apex, Lawnchair, etc.)
        for (action in IconPackEngine.SUPPORTED_PACK_ACTIONS) {
            val intent = Intent(action)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in infos) {
                val pkg = info.activityInfo?.packageName ?: continue
                addCandidate(pkg, info.loadLabel(pm)?.toString())
            }
        }

        // 2. Category-based icon pack discovery (MAIN + pack categories)
        for (category in IconPackEngine.SUPPORTED_MAIN_CATEGORIES) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            for (info in infos) {
                val pkg = info.activityInfo?.packageName ?: continue
                addCandidate(pkg, info.loadLabel(pm)?.toString())
            }
        }

        // 3. Fallback scan of non-system apps containing appfilter.xml (catches custom Alium Icons APKs even without standard launcher categories)
        try {
            val installed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
            for (pkgInfo in installed) {
                val pkg = pkgInfo.packageName ?: continue
                if (pkg == selfPkg || candidates.containsKey(pkg)) continue
                val appInfo = pkgInfo.applicationInfo ?: continue
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (isSystem && !isUpdatedSystem) continue
                try {
                    val res = pm.getResourcesForApplication(pkg)
                    if (IconPackEngine.hasAppFilter(res, pkg)) {
                        val label = appInfo.loadLabel(pm)?.toString()
                        addCandidate(pkg, label)
                    }
                } catch (_: Exception) {
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback icon pack scan skipped", e)
        }

        candidates.entries.map { (pkg, label) ->
            val metadata = try {
                val res = pm.getResourcesForApplication(pkg)
                IconPackEngine.loadParsedIconPack(res, pkg)
            } catch (_: Exception) {
                ParsedIconPackData()
            }
            IconPackInfo(
                packageName = pkg,
                label = label,
                themedCount = metadata.themedEntriesCount,
                hasMasking = metadata.hasMaskingAssets,
            )
        }.sortedBy { it.label.lowercase() }
    }

    suspend fun isValidInstalledIconPack(packageName: String): Boolean = withContext(Dispatchers.IO) {
        if (packageName.isBlank() || packageName == context.packageName) return@withContext false
        try {
            val res = pm.getResourcesForApplication(packageName)
            if (IconPackEngine.hasAppFilter(res, packageName)) return@withContext true
            val packs = loadInstalledIconPacks()
            packs.any { it.packageName == packageName }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadPackOwnIcon(packPackage: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "pack_own:$packPackage"
        iconCache.get(cacheKey)?.let { return@withContext it }
        try {
            val d = pm.getApplicationIcon(packPackage)
            val bmp = drawableToBitmap(d, 128).asImageBitmap()
            iconCache.put(cacheKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    suspend fun loadIconPackPreviews(packPackage: String, limit: Int = 5): List<ImageBitmap> =
        withContext(Dispatchers.IO) {
            try {
                val res = pm.getResourcesForApplication(packPackage)
                val parsed = IconPackEngine.loadParsedIconPack(res, packPackage)
                val preferredKeywords = listOf(
                    "whatsapp", "chrome", "camera", "instagram", "youtube",
                    "spotify", "settings", "gallery", "messages", "phone", "dialer", "gmail",
                )
                val prioritized = buildList {
                    for (kw in preferredKeywords) {
                        val hit = parsed.allDrawableNames.firstOrNull { it.contains(kw, ignoreCase = true) }
                        if (hit != null && hit !in this) add(hit)
                        if (size >= limit) break
                    }
                    for (name in parsed.allDrawableNames) {
                        if (size >= limit) break
                        if (name !in this) add(name)
                    }
                }
                prioritized.mapNotNull { name ->
                    loadIconPackDrawableBitmap(packPackage, name)
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun loadIconPackDrawableNames(packPackage: String): List<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = pm.getResourcesForApplication(packPackage)
                IconPackEngine.loadParsedIconPack(res, packPackage).allDrawableNames
            } catch (_: Exception) {
                emptyList()
            }
        }

    suspend fun loadIconPackDrawableBitmap(packPackage: String, drawableName: String): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "pack_entry:$packPackage/$drawableName"
            iconCache.get(cacheKey)?.let { return@withContext it }
            try {
                val res = pm.getResourcesForApplication(packPackage)
                val bmp = loadPackDrawableBitmapRaw(res, packPackage, drawableName, 144)?.asImageBitmap()
                if (bmp != null) {
                    iconCache.put(cacheKey, bmp)
                }
                bmp
            } catch (_: Exception) {
                null
            }
        }

    fun launchApp(
        packageName: String,
        activityName: String,
        hostView: View? = null,
        sourceBounds: Rect? = null,
    ): Boolean {
        val launchCtx = hostView?.context ?: context
        val optionsBundle: Bundle? = if (hostView != null && hostView.isAttachedToWindow && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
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

        val directStarted = try {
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
        } catch (e: Exception) {
            Log.w(TAG, "Primary launch failed for $packageName/$activityName", e)
            false
        }
        if (directStarted) return true

        val fallback = try {
            pm.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback launch lookup failed for $packageName", e)
            null
        } ?: return false

        if (optionsBundle != null) {
            try {
                launchCtx.startActivity(fallback, optionsBundle)
                return true
            } catch (e: Exception) {
                Log.w(TAG, "Animated fallback launch failed for $packageName", e)
            }
        }
        return try {
            launchCtx.startActivity(fallback)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Fallback launch failed for $packageName", e)
            false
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

    fun expandNotificationShade(): Boolean {
        if (com.example.service.AliumAccessibilityService.tryExpandNotifications()) {
            return true
        }
        return try {
            @Suppress("WrongConstant", "PrivateApi")
            val service = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(service)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to expand notification shade", e)
            false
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
        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        val rawCapacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val batteryFromProp = rawCapacity?.takeIf { it in 0..100 }
        val batteryFromIntent = if (batteryIntent != null) {
            val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else null
        } else {
            null
        }
        val battery: Int? = batteryFromProp ?: batteryFromIntent

        val charging = if (batteryIntent != null) {
            val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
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

    companion object {
        private const val TAG = "AppRepository"
    }
}
