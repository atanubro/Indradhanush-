package com.example

import com.example.domain.wallpaper.WallpaperBrightnessFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperBrightnessFilterTest {

    @Test
    fun computeLuminanceFromArgbMatchesPerceivedBrightnessEndpoints() {
        val blackPixels = IntArray(16) { 0xFF000000.toInt() }
        val whitePixels = IntArray(16) { 0xFFFFFFFF.toInt() }
        val midGrayPixels = IntArray(16) { 0xFF808080.toInt() }

        assertEquals(0f, WallpaperBrightnessFilter.computeLuminanceFromArgb(blackPixels), 0.001f)
        assertEquals(1f, WallpaperBrightnessFilter.computeLuminanceFromArgb(whitePixels), 0.001f)
        val midLum = WallpaperBrightnessFilter.computeLuminanceFromArgb(midGrayPixels)
        assertTrue("Expected mid-gray luminance near 0.5, got $midLum", midLum in 0.45f..0.55f)
    }

    @Test
    fun inactiveDrawerLeavesDesktopWallpaperUnmodified() {
        val profile = WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = 0.85f,
            userDimAlpha = 0f,
            darkTheme = true,
            glassmorphismEnabled = true,
            drawerProgress = 0f
        )

        assertEquals(1f, profile.brightnessScale, 0.0001f)
        assertEquals(0f, profile.topScrimAlpha, 0.0001f)
        assertEquals(0f, profile.bottomScrimAlpha, 0.0001f)
    }

    @Test
    fun brightWallpaperReceivesStrongerAutomatedDimmingThanDarkWallpaperWhenDrawerIsOpen() {
        val brightProfile = WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = 0.85f,
            userDimAlpha = 0f,
            darkTheme = true,
            glassmorphismEnabled = true,
            drawerProgress = 1f
        )
        val darkProfile = WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = 0.12f,
            userDimAlpha = 0f,
            darkTheme = true,
            glassmorphismEnabled = true,
            drawerProgress = 1f
        )

        assertTrue(
            "Bright wallpaper brightnessScale (${brightProfile.brightnessScale}) should be lower than dark (${darkProfile.brightnessScale})",
            brightProfile.brightnessScale < darkProfile.brightnessScale
        )
        assertTrue(
            "Bright wallpaper scrim (${brightProfile.bottomScrimAlpha}) should be stronger than dark (${darkProfile.bottomScrimAlpha})",
            brightProfile.bottomScrimAlpha > darkProfile.bottomScrimAlpha
        )
        assertTrue(brightProfile.bottomScrimAlpha > brightProfile.topScrimAlpha)
    }

    @Test
    fun manualUserDimModeratesAutomatedAttenuationToAvoidOverCrushing() {
        val unDimmed = WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = 0.80f,
            userDimAlpha = 0f,
            darkTheme = true,
            glassmorphismEnabled = true,
            drawerProgress = 1f
        )
        val alreadyDimmed = WallpaperBrightnessFilter.computeAutomatedFilter(
            wallpaperLuminance = 0.80f,
            userDimAlpha = 0.55f,
            darkTheme = true,
            glassmorphismEnabled = true,
            drawerProgress = 1f
        )

        assertTrue(alreadyDimmed.brightnessScale > unDimmed.brightnessScale)
        assertTrue(alreadyDimmed.topScrimAlpha < unDimmed.topScrimAlpha)
    }
}
