package com.example.launcher

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.res.ResourcesCompat
import com.example.domain.icons.AppFilterParser
import com.example.domain.icons.ParsedIconPackManifest
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.InputStreamReader
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

data class IconPackInfo(
    val packageName: String,
    val label: String,
    val mappedIconCount: Int = 0,
    val hasMaskingSupport: Boolean = false,
    val versionName: String = ""
)

/**
 * Full Android Icon Pack Engine.
 *
 * Scans installed third-party icon packs across ADW, Nova, Apex, GO, Lawnchair,
 * Atom, and Xperia theme intents, parses each pack's `appfilter.xml` metadata,
 * resolves explicit themed drawables & dynamic calendar icons, and composites
 * fallback `iconback` / `iconmask` / `iconupon` / `scale` styling onto unthemed apps.
 */
@Singleton
class IconPackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private companion object {
        val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.teslacoilsw.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "com.anddoes.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "com.sonymobile.home.ICON_PACK"
        )
        val ICON_PACK_MAIN_CATEGORIES = listOf(
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME"
        )
    }

    private var loadedPackPackage: String? = null
    private var packResources: Resources? = null
    private var activeManifest: ParsedIconPackManifest = ParsedIconPackManifest()
    private var cachedIconBacks: List<Bitmap> = emptyList()
    private var cachedIconMask: Bitmap? = null
    private var cachedIconUpon: Bitmap? = null

    fun getInstalledIconPacks(): List<IconPackInfo> {
        val pm = context.packageManager
        val discoveredPackages = LinkedHashSet<String>()

        for (action in ICON_PACK_ACTIONS) {
            val resolved = runCatching {
                pm.queryIntentActivities(Intent(action), 0)
            }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg != context.packageName) {
                    discoveredPackages.add(pkg)
                }
            }
        }

        for (category in ICON_PACK_MAIN_CATEGORIES) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            val resolved = runCatching {
                pm.queryIntentActivities(intent, 0)
            }.getOrDefault(emptyList())
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg != context.packageName) {
                    discoveredPackages.add(pkg)
                }
            }
        }

        return discoveredPackages.mapNotNull { pkg ->
            runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
                val versionName = runCatching {
                    pm.getPackageInfo(pkg, 0).versionName.orEmpty()
                }.getOrDefault("")
                val manifest = runCatching {
                    val res = pm.getResourcesForApplication(pkg)
                    parseAppFilterManifest(res, pkg)
                }.getOrDefault(ParsedIconPackManifest())

                IconPackInfo(
                    packageName = pkg,
                    label = label,
                    mappedIconCount = manifest.componentToDrawable.size,
                    hasMaskingSupport = manifest.hasMaskingAssets,
                    versionName = versionName
                )
            }.getOrNull()
        }.sortedBy { it.label.lowercase() }
    }

    @Synchronized
    fun loadIconPack(packPackageName: String) {
        if (packPackageName.isBlank()) {
            clearLoadedPack()
            return
        }
        if (loadedPackPackage == packPackageName && packResources != null) return

        val res = runCatching {
            context.packageManager.getResourcesForApplication(packPackageName)
        }.getOrNull()

        if (res == null) {
            clearLoadedPack()
            return
        }

        val manifest = parseAppFilterManifest(res, packPackageName)
        packResources = res
        loadedPackPackage = packPackageName
        activeManifest = manifest
        cachedIconBacks = manifest.iconBackDrawables.mapNotNull { name ->
            loadPackBitmap(res, packPackageName, name, 144)
        }
        cachedIconMask = manifest.iconMaskDrawable?.let { name ->
            loadPackBitmap(res, packPackageName, name, 144)
        }
        cachedIconUpon = manifest.iconUponDrawable?.let { name ->
            loadPackBitmap(res, packPackageName, name, 144)
        }
    }

    /**
     * Dynamically resolves a themed icon from [packPackageName] for the target app.
     *
     * Resolution order:
     * 1. Dynamic calendar drawable (`<calendar>` tag in `appfilter.xml`)
     * 2. Exact component match (`<item component="ComponentInfo{pkg/act}"/>`)
     * 3. Package-level fallback match from `appfilter.xml`
     * 4. Dynamic fallback masking (`iconback` + `scale` + `iconmask` + `iconupon`) applied to [originalDrawable]
     */
    @Synchronized
    fun loadIconForComponent(
        packPackageName: String,
        packageName: String,
        activityName: String,
        originalDrawable: Drawable? = null
    ): Drawable? {
        if (packPackageName.isBlank()) return null
        if (loadedPackPackage != packPackageName) {
            loadIconPack(packPackageName)
        }
        val res = packResources ?: return null

        val dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val drawableName = activeManifest.resolveDrawableName(
            packageName = packageName,
            activityName = activityName,
            dayOfMonth = dayOfMonth
        )

        if (!drawableName.isNullOrBlank()) {
            loadPackDrawable(res, packPackageName, drawableName)?.let { return it }
        }

        // Dynamic fallback masking for apps without an explicit icon entry in this pack
        if (originalDrawable != null && activeManifest.hasMaskingAssets) {
            val composited = applyPackMasking(
                originalDrawable = originalDrawable,
                seedKey = "$packageName/$activityName"
            )
            if (composited != null) {
                return BitmapDrawable(context.resources, composited)
            }
        }
        return null
    }

    private fun clearLoadedPack() {
        loadedPackPackage = null
        packResources = null
        activeManifest = ParsedIconPackManifest()
        cachedIconBacks = emptyList()
        cachedIconMask = null
        cachedIconUpon = null
    }

    private fun loadPackDrawable(res: Resources, packPackageName: String, drawableName: String): Drawable? {
        val cleanName = drawableName.substringBeforeLast('.')
        val drawableId = res.getIdentifier(cleanName, "drawable", packPackageName)
            .takeIf { it != 0 }
            ?: res.getIdentifier(cleanName, "mipmap", packPackageName)
        if (drawableId == 0) return null
        return runCatching {
            ResourcesCompat.getDrawable(res, drawableId, null)
        }.getOrNull()
    }

    private fun loadPackBitmap(
        res: Resources,
        packPackageName: String,
        drawableName: String,
        sizePx: Int
    ): Bitmap? {
        val drawable = loadPackDrawable(res, packPackageName, drawableName) ?: return null
        return drawableToSquareBitmap(drawable, sizePx)
    }

    private fun applyPackMasking(originalDrawable: Drawable, seedKey: String): Bitmap? {
        val size = 144
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // 1. Background plate (deterministic per app so icons remain stable across redraws)
        if (cachedIconBacks.isNotEmpty()) {
            val idx = abs(seedKey.hashCode()) % cachedIconBacks.size
            val back = cachedIconBacks[idx]
            canvas.drawBitmap(back, 0f, 0f, paint)
        }

        // 2. Original app icon scaled by pack's <scale factor="..."/>
        val scale = activeManifest.scaleFactor.coerceIn(0.55f, 1.15f)
        val scaledSize = (size * scale).roundToInt().coerceIn(32, size)
        val offset = ((size - scaledSize) / 2f)
        val originalBmp = drawableToSquareBitmap(originalDrawable, scaledSize)

        val iconLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(iconLayer)
        layerCanvas.drawBitmap(originalBmp, offset, offset, paint)

        // 3. Apply iconmask knockout (standard Android icon pack DST_OUT alpha mask)
        val mask = cachedIconMask
        if (mask != null) {
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            }
            layerCanvas.drawBitmap(mask, 0f, 0f, maskPaint)
        }

        canvas.drawBitmap(iconLayer, 0f, 0f, paint)

        // 4. Optional foreground gloss/frame overlay
        cachedIconUpon?.let { upon ->
            canvas.drawBitmap(upon, 0f, 0f, paint)
        }

        return output
    }

    private fun drawableToSquareBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    private fun parseAppFilterManifest(res: Resources, packPackageName: String): ParsedIconPackManifest {
        // 1. Standard res/xml/appfilter.xml
        val xmlResId = res.getIdentifier("appfilter", "xml", packPackageName)
        if (xmlResId != 0) {
            val parsed = runCatching {
                res.getXml(xmlResId).use { parser -> AppFilterParser.parse(parser) }
            }.getOrNull()
            if (parsed != null && (parsed.componentToDrawable.isNotEmpty() || parsed.hasMaskingAssets)) {
                return parsed
            }
        }

        // 2. Standard assets/appfilter.xml
        val fromAssets = runCatching {
            res.assets.open("appfilter.xml").use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    AppFilterParser.parse(reader)
                }
            }
        }.getOrNull()
        if (fromAssets != null && (fromAssets.componentToDrawable.isNotEmpty() || fromAssets.hasMaskingAssets)) {
            return fromAssets
        }

        // 3. Fallback res/raw/appfilter.xml
        val rawResId = res.getIdentifier("appfilter", "raw", packPackageName)
        if (rawResId != 0) {
            val fromRaw = runCatching {
                res.openRawResource(rawResId).use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                        AppFilterParser.parse(reader)
                    }
                }
            }.getOrNull()
            if (fromRaw != null) return fromRaw
        }

        return ParsedIconPackManifest()
    }
}
