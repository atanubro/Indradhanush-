package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.model.BuiltInWallpaper
import com.example.domain.model.LauncherSettings
import com.example.domain.model.WallpaperSourceType
import com.example.domain.wallpaper.WallpaperBrightnessFilter
import com.example.ui.theme.LocalUseDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

fun builtInWallpaperDrawableRes(wallpaper: BuiltInWallpaper): Int? = when (wallpaper) {
    BuiltInWallpaper.OBSIDIAN -> R.drawable.img_wallpaper_obsidian_1796658859533
    BuiltInWallpaper.HORIZON -> R.drawable.img_wallpaper_horizon_1796658861990
    BuiltInWallpaper.SANDSTONE -> R.drawable.img_wallpaper_sandstone_1796658860022
    BuiltInWallpaper.NORDIC_SLATE -> null
    BuiltInWallpaper.EMERALD_MIST -> null
}

fun isWallpaperDark(settings: LauncherSettings, systemDark: Boolean): Boolean {
    return when (settings.wallpaperSourceType) {
        WallpaperSourceType.BUILT_IN -> settings.activeBuiltInWallpaper.isDark || settings.wallpaperDimAlpha > 0.35f
        WallpaperSourceType.CUSTOM_IMAGE -> true
        WallpaperSourceType.SYSTEM_LIVE -> systemDark || settings.wallpaperDimAlpha > 0.3f
    }
}

/**
 * Builds an RGB luminance-scaling [ColorMatrix] brightness filter so desktop wallpaper
 * highlights are smoothly attenuated when the frosted-glass App Drawer is active.
 */
fun createBrightnessColorMatrix(brightnessFactor: Float): ColorMatrix {
    val scale = brightnessFactor.coerceIn(0.25f, 1.25f)
    return ColorMatrix(
        floatArrayOf(
            scale, 0f, 0f, 0f, 0f,
            0f, scale, 0f, 0f, 0f,
            0f, 0f, scale, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

@Composable
fun WallpaperLayer(
    settings: LauncherSettings,
    pageFraction: Float,
    isAppDrawerOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val darkTheme = LocalUseDarkTheme.current

    // Automatically sample desktop wallpaper luminance on a background thread so the
    // brightness filter calibrates its dimming strength to bright vs. dark wallpapers.
    var sampledLuminance by remember(
        settings.wallpaperSourceType,
        settings.builtInWallpaperId,
        settings.customWallpaperPath,
        darkTheme
    ) {
        mutableFloatStateOf(
            defaultLuminanceEstimate(settings, darkTheme)
        )
    }

    LaunchedEffect(
        settings.wallpaperSourceType,
        settings.builtInWallpaperId,
        settings.customWallpaperPath
    ) {
        delay(250)
        val measured = withContext(Dispatchers.IO) {
            sampleWallpaperLuminance(context, settings, darkTheme)
        }
        sampledLuminance = measured
    }

    // Smooth automated transition when opening or closing the App Drawer
    val drawerBrightnessProgress by animateFloatAsState(
        targetValue = if (isAppDrawerOpen && settings.autoWallpaperBrightnessFilter) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "wallpaper_drawer_brightness_filter"
    )

    val brightnessProfile = remember(
        sampledLuminance,
        settings.wallpaperDimAlpha,
        darkTheme,
        settings.glassmorphismEnabled,
        drawerBrightnessProgress
    ) {
        WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = sampledLuminance,
            userDimAlpha = settings.wallpaperDimAlpha,
            darkTheme = darkTheme,
            glassmorphismEnabled = settings.glassmorphismEnabled,
            drawerProgress = drawerBrightnessProgress
        )
    }

    val drawerBrightnessColorFilter = remember(brightnessProfile.brightnessScale, drawerBrightnessProgress) {
        if (drawerBrightnessProgress > 0.01f) {
            ColorFilter.colorMatrix(createBrightnessColorMatrix(brightnessProfile.brightnessScale))
        } else {
            null
        }
    }

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.wallpaperBlurRadiusDp > 0) {
        Modifier.blur(settings.wallpaperBlurRadiusDp.dp)
    } else {
        Modifier
    }

    val parallaxModifier = if (settings.wallpaperParallaxEnabled && settings.wallpaperSourceType != WallpaperSourceType.SYSTEM_LIVE) {
        Modifier.graphicsLayer {
            scaleX = 1.12f
            scaleY = 1.06f
            translationX = -(pageFraction - 0.5f) * size.width * 0.08f
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (settings.wallpaperSourceType) {
            WallpaperSourceType.SYSTEM_LIVE -> {
                // Transparent canvas lets Android's real system / live wallpaper show directly behind the window
                Box(modifier = Modifier.fillMaxSize())
            }
            WallpaperSourceType.CUSTOM_IMAGE -> {
                val file = File(settings.customWallpaperPath)
                if (settings.customWallpaperPath.isNotBlank() && file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = "Custom wallpaper",
                        contentScale = ContentScale.Crop,
                        colorFilter = drawerBrightnessColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(parallaxModifier)
                            .then(blurModifier)
                    )
                } else {
                    BuiltInWallpaperSurface(
                        wallpaper = BuiltInWallpaper.OBSIDIAN,
                        colorFilter = drawerBrightnessColorFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(parallaxModifier)
                            .then(blurModifier)
                    )
                }
            }
            WallpaperSourceType.BUILT_IN -> {
                BuiltInWallpaperSurface(
                    wallpaper = settings.activeBuiltInWallpaper,
                    colorFilter = drawerBrightnessColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(parallaxModifier)
                        .then(blurModifier)
                )
            }
        }

        // Configurable user dim overlay for guaranteed desktop icon contrast
        if (settings.wallpaperDimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = settings.wallpaperDimAlpha))
            )
        }

        // Automated luminance-calibrated brightness filter scrim active while the App Drawer is open
        // to subtly dim all desktop background types (including live & procedural wallpapers)
        // and elevate frosted glass depth and text legibility.
        if (drawerBrightnessProgress > 0.01f) {
            val scrimBase = if (darkTheme) Color.Black else Color(0xFF0F172A)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                scrimBase.copy(alpha = brightnessProfile.topScrimAlpha),
                                scrimBase.copy(alpha = brightnessProfile.bottomScrimAlpha)
                            )
                        )
                    )
                    .testTag("wallpaper_drawer_brightness_filter")
            )
        }
    }
}

private fun defaultLuminanceEstimate(settings: LauncherSettings, darkTheme: Boolean): Float {
    return when (settings.wallpaperSourceType) {
        WallpaperSourceType.BUILT_IN -> when (settings.activeBuiltInWallpaper) {
            BuiltInWallpaper.SANDSTONE -> 0.72f
            BuiltInWallpaper.HORIZON -> 0.44f
            BuiltInWallpaper.EMERALD_MIST -> 0.22f
            BuiltInWallpaper.NORDIC_SLATE -> 0.18f
            BuiltInWallpaper.OBSIDIAN -> 0.14f
        }
        WallpaperSourceType.CUSTOM_IMAGE -> 0.48f
        WallpaperSourceType.SYSTEM_LIVE -> if (darkTheme) 0.36f else 0.62f
    }
}

private fun sampleWallpaperLuminance(
    context: Context,
    settings: LauncherSettings,
    darkTheme: Boolean
): Float {
    val fallback = defaultLuminanceEstimate(settings, darkTheme)
    return runCatching {
        val bitmap: Bitmap? = when (settings.wallpaperSourceType) {
            WallpaperSourceType.CUSTOM_IMAGE -> {
                val file = File(settings.customWallpaperPath)
                if (settings.customWallpaperPath.isNotBlank() && file.exists()) {
                    decodeSampledThumbnail { opts -> BitmapFactory.decodeFile(file.absolutePath, opts) }
                } else null
            }
            WallpaperSourceType.BUILT_IN -> {
                val resId = builtInWallpaperDrawableRes(settings.activeBuiltInWallpaper)
                if (resId != null) {
                    decodeSampledThumbnail { opts -> BitmapFactory.decodeResource(context.resources, resId, opts) }
                } else null
            }
            WallpaperSourceType.SYSTEM_LIVE -> null
        }

        if (bitmap == null) {
            fallback
        } else {
            val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            WallpaperBrightnessFilter.computeLuminanceFromArgb(pixels)
        }
    }.getOrDefault(fallback)
}

private fun decodeSampledThumbnail(decode: (BitmapFactory.Options) -> Bitmap?): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    decode(bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 128 || bounds.outHeight / sampleSize > 128) {
        sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return decode(opts)
}

@Composable
fun BuiltInWallpaperSurface(
    wallpaper: BuiltInWallpaper,
    colorFilter: ColorFilter? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val drawableRes = builtInWallpaperDrawableRes(wallpaper)
    if (drawableRes != null) {
        val placeholderBaseColor = when (wallpaper) {
            BuiltInWallpaper.OBSIDIAN -> Color(0xFF0B1020)
            BuiltInWallpaper.HORIZON -> Color(0xFF1D1836)
            BuiltInWallpaper.SANDSTONE -> Color(0xFFD9C7B4)
            else -> Color(0xFF0B0F19)
        }
        val request = remember(context, drawableRes) {
            ImageRequest.Builder(context)
                .data(drawableRes)
                .crossfade(160)
                .build()
        }
        Box(modifier = modifier.background(placeholderBaseColor)) {
            AsyncImage(
                model = request,
                contentDescription = wallpaper.title,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        // Architectural atmospheric procedural wallpapers
        Canvas(modifier = modifier) {
            when (wallpaper) {
                BuiltInWallpaper.NORDIC_SLATE -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B1120),
                                Color(0xFF17253B),
                                Color(0xFF0F172A)
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x553B82F6), Color.Transparent),
                            center = Offset(size.width * 0.82f, size.height * 0.22f),
                            radius = size.width * 0.85f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x446366F1), Color.Transparent),
                            center = Offset(size.width * 0.15f, size.height * 0.78f),
                            radius = size.width * 0.75f
                        )
                    )
                }
                BuiltInWallpaper.EMERALD_MIST -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF041C1A),
                                Color(0xFF0A2E2A),
                                Color(0xFF06151C)
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x5510B981), Color.Transparent),
                            center = Offset(size.width * 0.25f, size.height * 0.28f),
                            radius = size.width * 0.9f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x440EA5E9), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.72f),
                            radius = size.width * 0.75f
                        )
                    )
                }
                else -> {
                    drawRect(Color(0xFF0B0F19))
                }
            }
        }
    }
}
