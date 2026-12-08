package com.example.launcher

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.domain.color.FolderColorExtractor
import com.example.domain.color.FolderColorPalette
import com.example.domain.model.AppInfo
import com.example.domain.model.IconShape
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppIconCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val iconPackManager: IconPackManager
) {
    private val iconCache = object : LruCache<String, ImageBitmap>(220) {}
    private val widgetPreviewCache = object : LruCache<String, ImageBitmap>(48) {}
    private val folderPaletteCache = object : LruCache<String, FolderColorPalette>(64) {}

    private val _activeIconPackFlow = MutableStateFlow("")
    val activeIconPackFlow: StateFlow<String> = _activeIconPackFlow.asStateFlow()

    @Volatile
    private var activeIconPack: String = ""

    fun setActiveIconPack(packPackageName: String) {
        if (activeIconPack != packPackageName) {
            activeIconPack = packPackageName
            iconCache.evictAll()
            folderPaletteCache.evictAll()
            _activeIconPackFlow.value = packPackageName
        }
    }

    fun getActiveIconPack(): String = activeIconPack

    fun getCachedIcon(componentKey: String): ImageBitmap? = iconCache.get("$activeIconPack::$componentKey")

    fun getCachedMaskedIcon(
        componentKey: String,
        iconShape: IconShape = IconShape.SYSTEM_DEFAULT
    ): ImageBitmap? =
        iconCache.get("mask::${iconShape.name}::$activeIconPack::$componentKey")

    suspend fun loadAppIcon(packageName: String, activityName: String): ImageBitmap? {
        val pack = activeIconPack
        val key = "$pack::$packageName/$activityName"
        iconCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val drawable = resolveRawAppDrawable(pack, packageName, activityName)
                ?: return@withContext null

            val bitmap = drawableToBitmap(drawable, targetWidth = 144, targetHeight = 144)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(key, imageBitmap)
            imageBitmap
        }
    }

    /**
     * Loads an app icon and applies the selected [iconShape] adaptive icon mask
     * via [AdaptiveIconMaskHelper] for a unified silhouette across the launcher.
     */
    suspend fun loadMaskedAppIcon(
        packageName: String,
        activityName: String,
        iconShape: IconShape = IconShape.SYSTEM_DEFAULT
    ): ImageBitmap? {
        val pack = activeIconPack
        val key = "mask::${iconShape.name}::$pack::$packageName/$activityName"
        iconCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val drawable = resolveRawAppDrawable(pack, packageName, activityName)
                ?: return@withContext null

            val maskedBitmap = AdaptiveIconMaskHelper.applyAdaptiveIconMask(
                drawable = drawable,
                iconShape = iconShape,
                targetSizePx = 144
            )
            val imageBitmap = maskedBitmap.asImageBitmap()
            iconCache.put(key, imageBitmap)
            imageBitmap
        }
    }

    private fun resolveRawAppDrawable(
        pack: String,
        packageName: String,
        activityName: String
    ): Drawable? {
        val systemDrawable = runCatching {
            context.packageManager.getActivityIcon(ComponentName(packageName, activityName))
        }.getOrElse {
            runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
        }

        val packDrawable = if (pack.isNotBlank()) {
            iconPackManager.loadIconForComponent(
                packPackageName = pack,
                packageName = packageName,
                activityName = activityName,
                originalDrawable = systemDrawable
            )
        } else null

        return packDrawable ?: systemDrawable
    }

    suspend fun loadPackageIcon(packageName: String): ImageBitmap? {
        val key = "pkg:$packageName"
        iconCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val drawable = runCatching { context.packageManager.getApplicationIcon(packageName) }.getOrNull()
                ?: return@withContext null
            val imageBitmap = drawableToBitmap(drawable, 128, 128).asImageBitmap()
            iconCache.put(key, imageBitmap)
            imageBitmap
        }
    }

    suspend fun loadWidgetPreview(providerInfo: AppWidgetProviderInfo): ImageBitmap? {
        val key = "wprev:${providerInfo.provider.flattenToShortString()}"
        widgetPreviewCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val density = context.resources.displayMetrics.densityDpi
            val drawable = runCatching {
                providerInfo.loadPreviewImage(context, density)
                    ?: providerInfo.loadIcon(context, density)
            }.getOrNull() ?: return@withContext null

            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 320
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 180
            val scale = minOf(360f / intrinsicW, 240f / intrinsicH, 1f)
            val outW = (intrinsicW * scale).toInt().coerceAtLeast(64)
            val outH = (intrinsicH * scale).toInt().coerceAtLeast(64)

            val imageBitmap = drawableToBitmap(drawable, outW, outH).asImageBitmap()
            widgetPreviewCache.put(key, imageBitmap)
            imageBitmap
        }
    }

    fun getCachedFolderPalette(apps: List<AppInfo>): FolderColorPalette? {
        val sampleApps = apps.take(4)
        if (sampleApps.isEmpty()) return null
        val key = buildFolderPaletteKey(activeIconPack, sampleApps)
        return folderPaletteCache.get(key)
    }

    /**
     * Samples the icons inside a folder on a background thread and extracts their
     * dominant and secondary accent colors for dynamic folder background tinting.
     */
    suspend fun extractFolderPalette(apps: List<AppInfo>): FolderColorPalette? {
        val sampleApps = apps.take(4)
        if (sampleApps.isEmpty()) return null

        val pack = activeIconPack
        val key = buildFolderPaletteKey(pack, sampleApps)
        folderPaletteCache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            val sampleSize = 24
            val pixelArrays = sampleApps.mapNotNull { app ->
                val drawable = resolveRawAppDrawable(pack, app.packageName, app.activityName)
                    ?: return@mapNotNull null
                val sampled = Bitmap.createBitmap(sampleSize, sampleSize, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = Canvas(sampled)
                    drawable.setBounds(0, 0, sampleSize, sampleSize)
                    drawable.draw(canvas)
                    val pixels = IntArray(sampleSize * sampleSize)
                    sampled.getPixels(pixels, 0, sampleSize, 0, 0, sampleSize, sampleSize)
                    pixels
                } finally {
                    sampled.recycle()
                }
            }

            val palette = FolderColorExtractor.extractPalette(pixelArrays)
            if (palette != null) {
                folderPaletteCache.put(key, palette)
            }
            palette
        }
    }

    private fun buildFolderPaletteKey(pack: String, apps: List<AppInfo>): String =
        "$pack::${apps.joinToString("|") { it.componentKey }}"

    fun evictPackage(packageName: String) {
        val snapshot = iconCache.snapshot()
        snapshot.keys.filter { it.contains("$packageName/") || it == "pkg:$packageName" }
            .forEach { iconCache.remove(it) }
        val paletteSnapshot = folderPaletteCache.snapshot()
        paletteSnapshot.keys.filter { it.contains("$packageName/") }
            .forEach { folderPaletteCache.remove(it) }
    }

    fun clearAll() {
        iconCache.evictAll()
        widgetPreviewCache.evictAll()
        folderPaletteCache.evictAll()
    }

    private fun drawableToBitmap(drawable: Drawable, targetWidth: Int, targetHeight: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width <= targetWidth && src.height <= targetHeight) {
                return src
            }
            return Bitmap.createScaledBitmap(src, targetWidth, targetHeight, true)
        }
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
