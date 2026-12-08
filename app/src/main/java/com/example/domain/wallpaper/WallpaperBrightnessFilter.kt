package com.example.domain.wallpaper

/**
 * Output of the automated wallpaper brightness filter applied when the App Drawer is active.
 */
data class WallpaperBrightnessProfile(
    val estimatedLuminance: Float,
    val brightnessScale: Float,
    val topScrimAlpha: Float,
    val bottomScrimAlpha: Float
)

/**
 * Pure automated wallpaper luminance analyzer and adaptive dimming calculator.
 *
 * Samples the desktop wallpaper's perceived luminance (ITU-R BT.709) and automatically
 * determines the ideal subtle brightness attenuation and contrast veil when the App Drawer
 * is open—dimming bright/high-key wallpapers slightly more and dark wallpapers more gently
 * so frosted glass surfaces and app labels remain crisp without crushing dark details.
 */
object WallpaperBrightnessFilter {

    /**
     * Computes average perceived relative luminance [0f..1f] across an array of ARGB pixels.
     */
    fun computeLuminanceFromArgb(argbPixels: IntArray): Float {
        if (argbPixels.isEmpty()) return 0.35f
        var sum = 0.0
        for (pixel in argbPixels) {
            val r = ((pixel ushr 16) and 0xFF) / 255.0
            val g = ((pixel ushr 8) and 0xFF) / 255.0
            val b = (pixel and 0xFF) / 255.0
            sum += 0.2126 * r + 0.7152 * g + 0.0722 * b
        }
        return (sum / argbPixels.size).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Computes the automated wallpaper brightness attenuation and scrim alphas for the
     * current [drawerProgress] ([0f] = home screen desktop, [1f] = app drawer active).
     */
    fun computeAutomatedFilter(
        wallpaperLuminance: Float,
        userDimAlpha: Float,
        darkTheme: Boolean,
        glassmorphismEnabled: Boolean,
        drawerProgress: Float
    ): WallpaperBrightnessProfile {
        val lum = wallpaperLuminance.coerceIn(0f, 1f)
        val progress = drawerProgress.coerceIn(0f, 1f)
        if (progress <= 0.001f) {
            return WallpaperBrightnessProfile(
                estimatedLuminance = lum,
                brightnessScale = 1f,
                topScrimAlpha = 0f,
                bottomScrimAlpha = 0f
            )
        }

        // Effective brightness after accounting for any manual user wallpaper dim setting
        val effectiveLuminance = (lum * (1f - userDimAlpha.coerceIn(0f, 0.7f))).coerceIn(0f, 1f)

        // Brighter wallpapers receive slightly stronger automatic brightness attenuation;
        // darker wallpapers receive a lighter touch so atmospheric colors stay rich.
        val baseAttenuation = if (darkTheme) {
            0.22f + effectiveLuminance * 0.30f // 0.22 (very dark) .. 0.52 (very bright)
        } else {
            0.14f + effectiveLuminance * 0.24f // 0.14 (dark) .. 0.38 (very bright)
        }
        val glassFactor = if (glassmorphismEnabled) 1.0f else 0.85f
        val finalAttenuation = (baseAttenuation * glassFactor).coerceIn(0.12f, 0.56f)

        val brightnessScale = (1f - finalAttenuation * progress).coerceIn(0.42f, 1f)

        val rawTopScrim = (if (darkTheme) 0.20f else 0.10f) + effectiveLuminance * (if (darkTheme) 0.22f else 0.16f)
        val rawBottomScrim = rawTopScrim + (if (darkTheme) 0.12f else 0.08f)

        val topScrimAlpha = (rawTopScrim * glassFactor * progress).coerceIn(0f, 0.52f)
        val bottomScrimAlpha = (rawBottomScrim * glassFactor * progress).coerceIn(0f, 0.62f)

        return WallpaperBrightnessProfile(
            estimatedLuminance = effectiveLuminance,
            brightnessScale = brightnessScale,
            topScrimAlpha = topScrimAlpha,
            bottomScrimAlpha = bottomScrimAlpha
        )
    }
}
