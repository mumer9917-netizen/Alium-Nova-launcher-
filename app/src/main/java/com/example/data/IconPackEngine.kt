package com.example.data

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStreamReader
import kotlin.math.roundToInt

data class ParsedIconPackData(
    val componentMap: Map<String, String> = emptyMap(),
    val lowercaseComponentMap: Map<String, String> = emptyMap(),
    val packageFallbackMap: Map<String, String> = emptyMap(),
    val calendarComponentMap: Map<String, String> = emptyMap(),
    val calendarPackageMap: Map<String, String> = emptyMap(),
    val iconBacks: List<String> = emptyList(),
    val iconMasks: List<String> = emptyList(),
    val iconUpons: List<String> = emptyList(),
    val scaleFactor: Float = 0.78f,
    val allDrawableNames: List<String> = emptyList(),
) {
    val themedEntriesCount: Int
        get() = allDrawableNames.size.coerceAtLeast(packageFallbackMap.size)

    val hasMaskingAssets: Boolean
        get() = iconBacks.isNotEmpty() || iconMasks.isNotEmpty() || iconUpons.isNotEmpty()
}

object IconPackEngine {

    val SUPPORTED_PACK_ACTIONS = listOf(
        "com.alium.launcher.THEME",
        "com.alium.icons.THEME",
        "org.adw.launcher.THEMES",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
        "com.novalauncher.THEME",
        "com.teslacoilsw.launcher.THEME",
        "com.anddoes.launcher.THEME",
        "com.gau.go.launcherex.theme",
        "com.dlto.atom.launcher.THEME",
        "app.lawnchair.ICONPACK",
        "ch.deletescape.lawnchair.ICONPACK",
        "com.lge.launcher2.THEME",
        "com.sonymobile.home.ICON_PACK",
    )

    val SUPPORTED_MAIN_CATEGORIES = listOf(
        "com.alium.launcher.THEME",
        "com.anddoes.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK",
        "com.teslacoilsw.launcher.THEME",
    )

    const val PACK_URI_PREFIX = "pack://"

    fun encodePackIconUri(packPackage: String, drawableName: String): String {
        return "$PACK_URI_PREFIX${packPackage.trim()}/${drawableName.trim()}"
    }

    fun decodePackIconUri(uriString: String): Pair<String, String>? {
        if (!uriString.startsWith(PACK_URI_PREFIX)) return null
        val rest = uriString.removePrefix(PACK_URI_PREFIX)
        val slash = rest.indexOf('/')
        if (slash <= 0 || slash >= rest.lastIndex) return null
        val pkg = rest.substring(0, slash).trim()
        val drawable = rest.substring(slash + 1).trim()
        if (pkg.isEmpty() || drawable.isEmpty()) return null
        return pkg to drawable
    }

    fun extractPackageFromComponent(rawComponent: String): String? {
        val inner = rawComponent.trim()
            .removePrefix("ComponentInfo{")
            .removeSuffix("}")
            .trim()
        if (inner.isEmpty()) return null
        val slash = inner.indexOf('/')
        val pkg = (if (slash >= 0) inner.substring(0, slash) else inner).trim()
        return pkg.takeIf { it.isNotEmpty() && !it.contains(' ') }
    }

    fun normalizeComponentVariants(rawComponent: String): List<String> {
        val trimmed = rawComponent.trim()
        if (trimmed.isEmpty()) return emptyList()
        val inner = trimmed
            .removePrefix("ComponentInfo{")
            .removeSuffix("}")
            .trim()
        val slash = inner.indexOf('/')
        if (slash <= 0 || slash >= inner.lastIndex) {
            return listOf(trimmed)
        }
        val pkg = inner.substring(0, slash).trim()
        val cls = inner.substring(slash + 1).trim()
        if (pkg.isEmpty() || cls.isEmpty()) return listOf(trimmed)

        val variants = linkedSetOf<String>()
        variants.add("ComponentInfo{$pkg/$cls}")
        if (cls.startsWith(".")) {
            variants.add("ComponentInfo{$pkg/$pkg$cls}")
        } else if (cls.startsWith("$pkg.")) {
            variants.add("ComponentInfo{$pkg/${cls.removePrefix(pkg)}}")
        }
        return variants.toList()
    }

    fun resolvePackDrawableName(
        data: ParsedIconPackData,
        packageName: String,
        activityName: String,
        dayOfMonth: Int,
    ): String? {
        val rawComp = "ComponentInfo{$packageName/$activityName}"
        val variants = normalizeComponentVariants(rawComp)

        // 1. Dynamic calendar icon match first
        for (variant in variants) {
            val prefix = data.calendarComponentMap[variant]
                ?: data.calendarComponentMap[variant.lowercase()]
            if (!prefix.isNullOrBlank()) {
                return "$prefix$dayOfMonth"
            }
        }
        data.calendarPackageMap[packageName]?.let { prefix ->
            if (prefix.isNotBlank()) return "$prefix$dayOfMonth"
        }

        // 2. Exact & normalized component match
        for (variant in variants) {
            data.componentMap[variant]?.let { return it }
        }
        for (variant in variants) {
            data.lowercaseComponentMap[variant.lowercase()]?.let { return it }
        }

        // 3. Package-level fallback for updated activities
        return data.packageFallbackMap[packageName]
            ?: data.packageFallbackMap[packageName.lowercase()]
    }

    fun loadParsedIconPack(res: Resources, packageName: String): ParsedIconPackData {
        val fromAppFilter = loadXmlFromPack(res, packageName, "appfilter")?.useParser { parser ->
            parseAppFilterXml(parser)
        } ?: ParsedIconPackData()

        val drawableXmlList = loadXmlFromPack(res, packageName, "drawable")?.useParser { parser ->
            parseDrawableXml(parser)
        }.orEmpty()

        val mergedDrawables = (fromAppFilter.allDrawableNames + drawableXmlList).distinct()
        return fromAppFilter.copy(allDrawableNames = mergedDrawables)
    }

    fun hasAppFilter(res: Resources, packageName: String): Boolean {
        if (res.getIdentifier("appfilter", "xml", packageName) != 0) return true
        if (res.getIdentifier("appfilter", "raw", packageName) != 0) return true
        return try {
            res.assets.open("appfilter.xml").close()
            true
        } catch (_: Exception) {
            false
        }
    }

    private sealed class PackXmlSource {
        data class ResourceXml(val parser: android.content.res.XmlResourceParser) : PackXmlSource()
        data class StreamXml(val reader: InputStreamReader, val parser: XmlPullParser) : PackXmlSource()

        inline fun <T> useParser(block: (XmlPullParser) -> T): T {
            return when (this) {
                is ResourceXml -> try {
                    block(parser)
                } finally {
                    try {
                        parser.close()
                    } catch (_: Exception) {
                    }
                }
                is StreamXml -> try {
                    block(parser)
                } finally {
                    try {
                        reader.close()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    private fun loadXmlFromPack(res: Resources, packageName: String, baseName: String): PackXmlSource? {
        val xmlId = res.getIdentifier(baseName, "xml", packageName)
        if (xmlId != 0) {
            return try {
                PackXmlSource.ResourceXml(res.getXml(xmlId))
            } catch (_: Exception) {
                null
            }
        }
        val rawId = res.getIdentifier(baseName, "raw", packageName)
        if (rawId != 0) {
            return try {
                val reader = InputStreamReader(res.openRawResource(rawId))
                val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
                    setInput(reader)
                }
                PackXmlSource.StreamXml(reader, parser)
            } catch (_: Exception) {
                null
            }
        }
        return try {
            val reader = InputStreamReader(res.assets.open("$baseName.xml"))
            val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
                setInput(reader)
            }
            PackXmlSource.StreamXml(reader, parser)
        } catch (_: Exception) {
            null
        }
    }

    fun parseAppFilterXml(parser: XmlPullParser): ParsedIconPackData {
        val componentMap = linkedMapOf<String, String>()
        val lowercaseComponentMap = linkedMapOf<String, String>()
        val packageFallbackMap = linkedMapOf<String, String>()
        val calendarComponentMap = linkedMapOf<String, String>()
        val calendarPackageMap = linkedMapOf<String, String>()
        val iconBacks = mutableListOf<String>()
        val iconMasks = mutableListOf<String>()
        val iconUpons = mutableListOf<String>()
        val allDrawables = linkedSetOf<String>()
        var scaleFactor = 0.78f

        try {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name.lowercase()) {
                        "item" -> {
                            val component = parser.getAttributeValue(null, "component")?.trim()
                            val drawable = parser.getAttributeValue(null, "drawable")?.trim()
                            if (!drawable.isNullOrBlank()) {
                                allDrawables.add(drawable)
                                if (!component.isNullOrBlank()) {
                                    for (variant in normalizeComponentVariants(component)) {
                                        componentMap.putIfAbsent(variant, drawable)
                                        lowercaseComponentMap.putIfAbsent(variant.lowercase(), drawable)
                                    }
                                    extractPackageFromComponent(component)?.let { pkg ->
                                        packageFallbackMap.putIfAbsent(pkg, drawable)
                                        packageFallbackMap.putIfAbsent(pkg.lowercase(), drawable)
                                    }
                                }
                            }
                        }

                        "calendar" -> {
                            val component = parser.getAttributeValue(null, "component")?.trim()
                            val prefix = parser.getAttributeValue(null, "prefix")?.trim()
                            if (!component.isNullOrBlank() && !prefix.isNullOrBlank()) {
                                for (variant in normalizeComponentVariants(component)) {
                                    calendarComponentMap.putIfAbsent(variant, prefix)
                                    calendarComponentMap.putIfAbsent(variant.lowercase(), prefix)
                                }
                                extractPackageFromComponent(component)?.let { pkg ->
                                    calendarPackageMap.putIfAbsent(pkg, prefix)
                                }
                            }
                        }

                        "iconback" -> {
                            for (i in 0 until parser.attributeCount) {
                                val value = parser.getAttributeValue(i)?.trim()
                                if (!value.isNullOrBlank()) iconBacks.add(value)
                            }
                        }

                        "iconmask" -> {
                            for (i in 0 until parser.attributeCount) {
                                val value = parser.getAttributeValue(i)?.trim()
                                if (!value.isNullOrBlank()) iconMasks.add(value)
                            }
                        }

                        "iconupon" -> {
                            for (i in 0 until parser.attributeCount) {
                                val value = parser.getAttributeValue(i)?.trim()
                                if (!value.isNullOrBlank()) iconUpons.add(value)
                            }
                        }

                        "scale" -> {
                            val factorRaw = parser.getAttributeValue(null, "factor")?.trim()
                            val parsed = factorRaw?.toFloatOrNull()
                            if (parsed != null && parsed.isFinite()) {
                                scaleFactor = parsed.coerceIn(0.35f, 1.25f)
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        }

        return ParsedIconPackData(
            componentMap = componentMap,
            lowercaseComponentMap = lowercaseComponentMap,
            packageFallbackMap = packageFallbackMap,
            calendarComponentMap = calendarComponentMap,
            calendarPackageMap = calendarPackageMap,
            iconBacks = iconBacks.distinct(),
            iconMasks = iconMasks.distinct(),
            iconUpons = iconUpons.distinct(),
            scaleFactor = scaleFactor,
            allDrawableNames = allDrawables.toList(),
        )
    }

    fun parseDrawableXml(parser: XmlPullParser): List<String> {
        val names = linkedSetOf<String>()
        try {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name.equals("item", ignoreCase = true)) {
                    val drawable = parser.getAttributeValue(null, "drawable")?.trim()
                    if (!drawable.isNullOrBlank()) {
                        names.add(drawable)
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
        }
        return names.toList()
    }

    fun renderMaskedIconBitmap(
        appBitmap: Bitmap,
        scaleFactor: Float,
        iconBack: Bitmap?,
        iconMask: Bitmap?,
        iconUpon: Bitmap?,
        targetSize: Int,
    ): Bitmap {
        val result = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(result)
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 1. Optional IconBack plate
        if (iconBack != null) {
            val scaledBack = Bitmap.createScaledBitmap(iconBack, targetSize, targetSize, true)
            resultCanvas.drawBitmap(scaledBack, 0f, 0f, bitmapPaint)
            if (scaledBack !== iconBack) scaledBack.recycle()
        }

        // 2. Masked & scaled foreground app icon
        val fgSize = (targetSize * scaleFactor.coerceIn(0.35f, 1.25f)).roundToInt().coerceAtLeast(1)
        val fgLayer = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val fgCanvas = Canvas(fgLayer)
        val scaledApp = Bitmap.createScaledBitmap(appBitmap, fgSize, fgSize, true)
        val offset = (targetSize - fgSize) / 2f
        fgCanvas.drawBitmap(scaledApp, offset, offset, bitmapPaint)
        if (scaledApp !== appBitmap) scaledApp.recycle()

        if (iconMask != null) {
            val scaledMask = Bitmap.createScaledBitmap(iconMask, targetSize, targetSize, true)
            val centerAlpha = (scaledMask.getPixel(targetSize / 2, targetSize / 2) ushr 24) and 0xFF
            val cornerAlpha = (scaledMask.getPixel(2, 2) ushr 24) and 0xFF
            val mode = when {
                cornerAlpha >= 128 && centerAlpha < 128 -> PorterDuff.Mode.DST_OUT
                centerAlpha >= 128 && cornerAlpha < 128 -> PorterDuff.Mode.DST_IN
                else -> null
            }
            if (mode != null) {
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    xfermode = PorterDuffXfermode(mode)
                }
                fgCanvas.drawBitmap(scaledMask, 0f, 0f, maskPaint)
            }
            if (scaledMask !== iconMask) scaledMask.recycle()
        }

        resultCanvas.drawBitmap(fgLayer, 0f, 0f, bitmapPaint)
        fgLayer.recycle()

        // 3. Optional IconUpon overlay
        if (iconUpon != null) {
            val scaledUpon = Bitmap.createScaledBitmap(iconUpon, targetSize, targetSize, true)
            resultCanvas.drawBitmap(scaledUpon, 0f, 0f, bitmapPaint)
            if (scaledUpon !== iconUpon) scaledUpon.recycle()
        }

        return result
    }
}
