package com.example.domain.color

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Extracted dominant and secondary accent ARGB colors representing the visual
 * palette of the app icons inside an app folder.
 */
data class FolderColorPalette(
    val primaryArgb: Int,
    val secondaryArgb: Int
)

/**
 * Pure-Kotlin dominant color extractor for app folder icons.
 * Quantizes chromatic pixels across hue buckets weighted by saturation & luminance,
 * ignoring transparent, near-black, and near-white background pixels so brand colors
 * cleanly drive dynamic folder background tinting.
 */
object FolderColorExtractor {

    private const val HUE_BINS = 24
    private const val MIN_SECONDARY_BIN_DISTANCE = 3

    fun extractPalette(iconPixelArrays: List<IntArray>): FolderColorPalette? {
        if (iconPixelArrays.isEmpty()) return null

        val binWeight = FloatArray(HUE_BINS)
        val binR = FloatArray(HUE_BINS)
        val binG = FloatArray(HUE_BINS)
        val binB = FloatArray(HUE_BINS)

        var fallbackCount = 0
        var fallbackR = 0L
        var fallbackG = 0L
        var fallbackB = 0L

        for (pixels in iconPixelArrays) {
            for (argb in pixels) {
                val alpha = (argb ushr 24) and 0xFF
                if (alpha < 128) continue

                val r = (argb ushr 16) and 0xFF
                val g = (argb ushr 8) and 0xFF
                val b = argb and 0xFF

                fallbackR += r
                fallbackG += g
                fallbackB += b
                fallbackCount++

                val rf = r / 255f
                val gf = g / 255f
                val bf = b / 255f

                val maxC = max(rf, max(gf, bf))
                val minC = min(rf, min(gf, bf))
                val delta = maxC - minC
                val value = maxC
                val saturation = if (maxC <= 0f) 0f else delta / maxC

                // Filter out dark shadows, near-white backdrops, and flat grays from hue voting
                if (saturation < 0.16f || value < 0.14f) continue
                if (saturation < 0.22f && value > 0.92f) continue

                val hue = computeHueDegrees(rf, gf, bf, maxC, delta)
                val bin = ((hue / 360f) * HUE_BINS).toInt().coerceIn(0, HUE_BINS - 1)
                val weight = saturation * saturation * (0.35f + 0.65f * value)

                binWeight[bin] += weight
                binR[bin] += r * weight
                binG[bin] += g * weight
                binB[bin] += b * weight
            }
        }

        if (fallbackCount == 0) return null

        var primaryBin = -1
        var maxPrimaryWeight = 0f
        for (i in 0 until HUE_BINS) {
            if (binWeight[i] > maxPrimaryWeight) {
                maxPrimaryWeight = binWeight[i]
                primaryBin = i
            }
        }

        // Monochrome folder fallback: use average neutral tint
        if (primaryBin == -1 || maxPrimaryWeight <= 0f) {
            val avgR = (fallbackR / fallbackCount).toInt().coerceIn(0, 255)
            val avgG = (fallbackG / fallbackCount).toInt().coerceIn(0, 255)
            val avgB = (fallbackB / fallbackCount).toInt().coerceIn(0, 255)
            val neutral = packArgb(255, avgR, avgG, avgB)
            return FolderColorPalette(primaryArgb = neutral, secondaryArgb = neutral)
        }

        val primaryArgb = binAverageArgb(binR[primaryBin], binG[primaryBin], binB[primaryBin], maxPrimaryWeight)

        // Pick a strong distinct secondary hue bin at least 45° away for ambient folder glows
        var secondaryBin = -1
        var maxSecondaryWeight = 0f
        for (i in 0 until HUE_BINS) {
            val circularDistance = min(abs(i - primaryBin), HUE_BINS - abs(i - primaryBin))
            if (circularDistance >= MIN_SECONDARY_BIN_DISTANCE && binWeight[i] > maxSecondaryWeight) {
                maxSecondaryWeight = binWeight[i]
                secondaryBin = i
            }
        }

        val secondaryArgb = if (secondaryBin != -1 && maxSecondaryWeight >= maxPrimaryWeight * 0.18f) {
            binAverageArgb(binR[secondaryBin], binG[secondaryBin], binB[secondaryBin], maxSecondaryWeight)
        } else {
            primaryArgb
        }

        return FolderColorPalette(
            primaryArgb = primaryArgb,
            secondaryArgb = secondaryArgb
        )
    }

    /**
     * Blends a vivid extracted icon color into a target base surface ARGB so folder
     * tiles and overlays remain readable, harmonious, and consistent with light/dark themes.
     */
    fun blendIntoSurface(
        baseSurfaceArgb: Int,
        dominantArgb: Int,
        tintStrength: Float,
        outputAlpha: Int = 255
    ): Int {
        val t = tintStrength.coerceIn(0f, 1f)
        val br = (baseSurfaceArgb ushr 16) and 0xFF
        val bg = (baseSurfaceArgb ushr 8) and 0xFF
        val bb = baseSurfaceArgb and 0xFF

        val dr = (dominantArgb ushr 16) and 0xFF
        val dg = (dominantArgb ushr 8) and 0xFF
        val db = dominantArgb and 0xFF

        val outR = (br + (dr - br) * t).roundToInt().coerceIn(0, 255)
        val outG = (bg + (dg - bg) * t).roundToInt().coerceIn(0, 255)
        val outB = (bb + (db - bb) * t).roundToInt().coerceIn(0, 255)
        return packArgb(outputAlpha.coerceIn(0, 255), outR, outG, outB)
    }

    private fun computeHueDegrees(r: Float, g: Float, b: Float, maxC: Float, delta: Float): Float {
        if (delta <= 0.0001f) return 0f
        val raw = when (maxC) {
            r -> ((g - b) / delta) % 6f
            g -> ((b - r) / delta) + 2f
            else -> ((r - g) / delta) + 4f
        }
        val degrees = raw * 60f
        return if (degrees < 0f) degrees + 360f else degrees
    }

    private fun binAverageArgb(sumR: Float, sumG: Float, sumB: Float, weight: Float): Int {
        val r = (sumR / weight).roundToInt().coerceIn(0, 255)
        val g = (sumG / weight).roundToInt().coerceIn(0, 255)
        val b = (sumB / weight).roundToInt().coerceIn(0, 255)
        return packArgb(255, r, g, b)
    }

    private fun packArgb(a: Int, r: Int, g: Int, b: Int): Int {
        return ((a and 0xFF) shl 24) or
            ((r and 0xFF) shl 16) or
            ((g and 0xFF) shl 8) or
            (b and 0xFF)
    }
}
