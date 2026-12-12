package com.clearhome.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.clearhome.launcher.model.IconOverride
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import kotlin.math.abs

data class InstalledIconPack(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
)

data class LoadedIconPack(
    val packageName: String,
    val resources: Resources,
    val componentToDrawable: Map<String, String>,
    val packageToDrawable: Map<String, String>,
    val allDrawableNames: List<String>,
    val iconBacks: List<String>,
    val iconMask: String?,
    val iconUpon: String?,
    val scale: Float,
)

/**
 * Discovers installed Android icon packs, parses their appfilter.xml mappings and fallback masks,
 * and loads themed drawables off the main thread for both global and per-app icon overrides.
 */
class IconPackManager(private val context: Context) {

    private val loadedPacks = mutableMapOf<String, LoadedIconPack>()
    private val previewCache = LruCache<String, ImageBitmap>(300)

    fun trimPreviewCache() {
        previewCache.evictAll()
    }

    private val themeIntentActions = listOf(
        "org.adw.launcher.THEMES",
        "com.gau.go.launcherex.theme",
        "com.anddoes.launcher.THEME",
        "com.dlto.atom.launcher.THEME",
        "com.fede.launcher.THEME_ICONPACK",
        "org.adw.launcher.icons.ACTION_PICK_ICON",
    )

    fun discoverIconPacks(): List<InstalledIconPack> {
        val pm = context.packageManager
        val foundPackages = LinkedHashSet<String>()

        for (action in themeIntentActions) {
            val intent = Intent(action)
            val resolved = runCatching {
                pm.queryIntentActivities(intent, PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg != context.packageName) {
                    foundPackages.add(pkg)
                }
            }
        }

        return foundPackages.mapNotNull { pkg ->
            runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
                val iconBmp = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()?.toBitmap128()?.asImageBitmap()
                InstalledIconPack(packageName = pkg, label = label, icon = iconBmp)
            }.getOrNull()
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    @Synchronized
    fun getLoadedPack(packPackage: String): LoadedIconPack? {
        loadedPacks[packPackage]?.let { return it }
        val parsed = parseIconPack(packPackage) ?: return null
        loadedPacks[packPackage] = parsed
        return parsed
    }

    @Synchronized
    fun clearLoadedCache() {
        loadedPacks.clear()
        previewCache.evictAll()
    }

    fun resolveAppIcon(
        component: ComponentName,
        fallbackDrawable: Drawable?,
        globalPackPackage: String?,
        maskUnthemed: Boolean,
        customOverride: IconOverride?,
    ): ImageBitmap? {
        // 1. Per-app override always wins
        if (customOverride != null) {
            loadDrawableBitmap(customOverride.packPackage, customOverride.drawableName)?.let { return it }
        }

        // 2. Global icon pack
        val packPkg = globalPackPackage?.takeIf { it.isNotBlank() } ?: return null
        val pack = getLoadedPack(packPkg) ?: return null

        val exactKey = "${component.packageName}/${component.className}"
        val shortClassKey = if (component.className.startsWith(component.packageName)) {
            "${component.packageName}/${component.className.removePrefix(component.packageName)}"
        } else null

        val drawableName = pack.componentToDrawable[exactKey]
            ?: shortClassKey?.let { pack.componentToDrawable[it] }
            ?: pack.packageToDrawable[component.packageName]

        if (drawableName != null) {
            loadDrawableBitmap(packPkg, drawableName)?.let { return it }
        }

        // 3. Fallback mask for unthemed apps
        if (maskUnthemed && fallbackDrawable != null && (pack.iconBacks.isNotEmpty() || pack.iconMask != null || pack.iconUpon != null)) {
            return compositeFallbackIcon(pack, component.packageName, fallbackDrawable)?.asImageBitmap()
        }

        return null
    }

    fun loadDrawableBitmap(packPackage: String, drawableName: String): ImageBitmap? {
        val cacheKey = "$packPackage/$drawableName"
        previewCache.get(cacheKey)?.let { return it }
        val pack = getLoadedPack(packPackage) ?: return null
        val drawable = loadRawDrawable(pack.resources, packPackage, drawableName) ?: return null
        val img = drawable.toBitmap128()?.asImageBitmap() ?: return null
        previewCache.put(cacheKey, img)
        return img
    }

    fun getPackDrawableNames(packPackage: String): List<String> {
        return getLoadedPack(packPackage)?.allDrawableNames.orEmpty()
    }

    private fun parseIconPack(packPackage: String): LoadedIconPack? {
        val resources = runCatching {
            context.packageManager.getResourcesForApplication(packPackage)
        }.getOrNull() ?: return null

        val componentMap = LinkedHashMap<String, String>()
        val packageMap = LinkedHashMap<String, String>()
        val allDrawables = LinkedHashSet<String>()
        val iconBacks = mutableListOf<String>()
        var iconMask: String? = null
        var iconUpon: String? = null
        var scale = 1.0f

        var parsedAny = false
        val xmlResId = resources.getIdentifier("appfilter", "xml", packPackage)
        if (xmlResId != 0) {
            runCatching {
                resources.getXml(xmlResId).use { parser ->
                    parseAppFilterXml(
                        parser = parser,
                        componentMap = componentMap,
                        packageMap = packageMap,
                        allDrawables = allDrawables,
                        iconBacks = iconBacks,
                        onMask = { iconMask = it },
                        onUpon = { iconUpon = it },
                        onScale = { scale = it },
                    )
                    parsedAny = true
                }
            }
        }

        if (!parsedAny) {
            // Fallback: many icon packs store appfilter.xml inside assets/
            runCatching {
                resources.assets.open("appfilter.xml").use { stream: InputStream ->
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(stream, "UTF-8")
                    parseAppFilterXml(
                        parser = parser,
                        componentMap = componentMap,
                        packageMap = packageMap,
                        allDrawables = allDrawables,
                        iconBacks = iconBacks,
                        onMask = { iconMask = it },
                        onUpon = { iconUpon = it },
                        onScale = { scale = it },
                    )
                }
            }
        }

        return LoadedIconPack(
            packageName = packPackage,
            resources = resources,
            componentToDrawable = componentMap,
            packageToDrawable = packageMap,
            allDrawableNames = allDrawables.sorted(),
            iconBacks = iconBacks,
            iconMask = iconMask,
            iconUpon = iconUpon,
            scale = scale.coerceIn(0.4f, 1.25f),
        )
    }

    private fun parseAppFilterXml(
        parser: XmlPullParser,
        componentMap: MutableMap<String, String>,
        packageMap: MutableMap<String, String>,
        allDrawables: MutableSet<String>,
        iconBacks: MutableList<String>,
        onMask: (String) -> Unit,
        onUpon: (String) -> Unit,
        onScale: (Float) -> Unit,
    ) {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name.lowercase()) {
                    "item" -> {
                        val compRaw = parser.getAttributeValue(null, "component").orEmpty()
                        val drawable = parser.getAttributeValue(null, "drawable").orEmpty().trim()
                        if (drawable.isNotBlank()) {
                            allDrawables.add(drawable)
                            val inner = compRaw
                                .removePrefix("ComponentInfo{")
                                .removeSuffix("}")
                                .trim()
                            if (inner.contains('/')) {
                                componentMap[inner] = drawable
                                val pkg = inner.substringBefore('/')
                                if (pkg.isNotBlank() && pkg !in packageMap) {
                                    packageMap[pkg] = drawable
                                }
                            }
                        }
                    }
                    "iconback" -> {
                        for (i in 0 until parser.attributeCount) {
                            val value = parser.getAttributeValue(i).orEmpty().trim()
                            if (value.isNotBlank()) iconBacks.add(value)
                        }
                    }
                    "iconmask" -> {
                        val value = parser.getAttributeValue(null, "img1").orEmpty().trim()
                        if (value.isNotBlank()) onMask(value)
                    }
                    "iconupon" -> {
                        val value = parser.getAttributeValue(null, "img1").orEmpty().trim()
                        if (value.isNotBlank()) onUpon(value)
                    }
                    "scale" -> {
                        val factor = parser.getAttributeValue(null, "factor")?.toFloatOrNull()
                        if (factor != null) onScale(factor)
                    }
                }
            }
            eventType = parser.next()
        }
    }

    private fun loadRawDrawable(resources: Resources, packPackage: String, drawableName: String): Drawable? {
        val resId = resources.getIdentifier(drawableName, "drawable", packPackage)
            .takeIf { it != 0 }
            ?: resources.getIdentifier(drawableName, "mipmap", packPackage)
        if (resId == 0) return null
        return runCatching { resources.getDrawable(resId, null) }.getOrNull()
    }

    private fun compositeFallbackIcon(pack: LoadedIconPack, seedKey: String, original: Drawable): Bitmap? {
        return runCatching {
            val size = 128
            val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)

            // 1. Draw iconback if provided
            if (pack.iconBacks.isNotEmpty()) {
                val backName = pack.iconBacks[abs(seedKey.hashCode()) % pack.iconBacks.size]
                val backBmp = loadRawDrawable(pack.resources, pack.packageName, backName)?.toBitmap128()
                if (backBmp != null) {
                    canvas.drawBitmap(backBmp, 0f, 0f, null)
                    backBmp.recycle()
                }
            }

            // 2. Draw scaled original icon (optionally masked by iconmask)
            val fgLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val fgCanvas = Canvas(fgLayer)
            val scaledSize = (size * pack.scale).toInt().coerceIn(32, size)
            val offset = (size - scaledSize) / 2
            original.setBounds(offset, offset, offset + scaledSize, offset + scaledSize)
            original.draw(fgCanvas)

            if (pack.iconMask != null) {
                val maskBmp = loadRawDrawable(pack.resources, pack.packageName, pack.iconMask)?.toBitmap128()
                if (maskBmp != null) {
                    val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                    }
                    fgCanvas.drawBitmap(maskBmp, 0f, 0f, maskPaint)
                    maskBmp.recycle()
                }
            }
            canvas.drawBitmap(fgLayer, 0f, 0f, null)
            fgLayer.recycle()

            // 3. Draw iconupon overlay if provided
            if (pack.iconUpon != null) {
                val uponBmp = loadRawDrawable(pack.resources, pack.packageName, pack.iconUpon)?.toBitmap128()
                if (uponBmp != null) {
                    canvas.drawBitmap(uponBmp, 0f, 0f, null)
                    uponBmp.recycle()
                }
            }

            result
        }.getOrNull()
    }

    private fun Drawable.toBitmap128(): Bitmap? {
        return runCatching {
            val size = 128
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            setBounds(0, 0, size, size)
            draw(canvas)
            bitmap
        }.getOrNull()
    }
}
