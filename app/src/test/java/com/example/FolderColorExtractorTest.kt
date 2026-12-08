package com.example

import com.example.domain.color.FolderColorExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderColorExtractorTest {

    @Test
    fun extractPalette_returnsNullForEmptyOrFullyTransparentPixels() {
        assertNull(FolderColorExtractor.extractPalette(emptyList()))
        val transparentIcon = IntArray(64) { 0x00FF0000 }
        assertNull(FolderColorExtractor.extractPalette(listOf(transparentIcon)))
    }

    @Test
    fun extractPalette_ignoresWhiteAndBlackBackdropsToFindDominantIconHue() {
        val whitePixels = IntArray(80) { 0xFFFFFFFF.toInt() }
        val blackPixels = IntArray(40) { 0xFF000000.toInt() }
        val emeraldPixels = IntArray(30) { 0xFF10B981.toInt() }
        val combined = whitePixels + blackPixels + emeraldPixels

        val palette = FolderColorExtractor.extractPalette(listOf(combined))
        assertNotNull(palette)
        val r = (palette!!.primaryArgb ushr 16) and 0xFF
        val g = (palette.primaryArgb ushr 8) and 0xFF
        val b = palette.primaryArgb and 0xFF

        assertTrue("Expected green channel to dominate ($r,$g,$b)", g > r && g > b)
    }

    @Test
    fun extractPalette_extractsPrimaryAndDistinctSecondaryAcrossMultipleIcons() {
        val cobaltIcon = IntArray(100) { 0xFF2563EB.toInt() } // Strong blue
        val coralIcon = IntArray(50) { 0xFFF97316.toInt() }   // Distinct orange

        val palette = FolderColorExtractor.extractPalette(listOf(cobaltIcon, coralIcon))
        assertNotNull(palette)

        val primaryBlue = palette!!.primaryArgb and 0xFF
        val primaryRed = (palette.primaryArgb ushr 16) and 0xFF
        assertTrue("Primary should be cobalt blue", primaryBlue > primaryRed)

        val secondaryRed = (palette.secondaryArgb ushr 16) and 0xFF
        val secondaryBlue = palette.secondaryArgb and 0xFF
        assertTrue("Secondary should be warm coral/orange", secondaryRed > secondaryBlue)
    }

    @Test
    fun extractPalette_fallsBackGracefullyForMonochromeIcons() {
        val grayIcon = IntArray(64) { 0xFF808080.toInt() }
        val palette = FolderColorExtractor.extractPalette(listOf(grayIcon))
        assertNotNull(palette)
        assertEquals(0xFF808080.toInt(), palette!!.primaryArgb)
    }

    @Test
    fun blendIntoSurface_interpolatesChannelsAndAppliesOutputAlpha() {
        val blended = FolderColorExtractor.blendIntoSurface(
            baseSurfaceArgb = 0xFF000000.toInt(),
            dominantArgb = 0xFF64C8FA.toInt(),
            tintStrength = 0.5f,
            outputAlpha = 200
        )
        assertEquals(200, (blended ushr 24) and 0xFF)
        assertEquals(50, (blended ushr 16) and 0xFF)
        assertEquals(100, (blended ushr 8) and 0xFF)
        assertEquals(125, blended and 0xFF)
    }
}
