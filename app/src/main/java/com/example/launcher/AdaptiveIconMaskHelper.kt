package com.example.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import com.example.domain.model.IconShape
import kotlin.math.roundToInt

/**
 * Helper utility that generates and applies adaptive icon masks across all supported
 * [IconShape] styles:
 * - [IconShape.SYSTEM_DEFAULT]: extracts Android's active system mask (`AdaptiveIconDrawable.iconMask`)
 * - [IconShape.SQUIRCLE]: smooth continuous-curvature superellipse squircle
 * - [IconShape.CIRCLE]: perfect circular adaptive mask
 * - [IconShape.ROUNDED_SQUARE]: balanced rounded-square adaptive mask
 */
object AdaptiveIconMaskHelper {

    private const val MASK_VIEWPORT_SIZE = 100f

    @Volatile
    private var cachedSystemMaskPath: Path? = null

    /**
     * Extracts the system's canonical 100x100 adaptive icon mask [Path] from
     * Android's [AdaptiveIconDrawable]. Falls back to a smooth squircle if the
     * platform returns an empty path.
     */
    fun extractSystemAdaptiveIconMask(): Path {
        cachedSystemMaskPath?.let { return Path(it) }

        val extracted = runCatching {
            val probe = AdaptiveIconDrawable(null, null)
            val systemPath = Path(probe.iconMask)
            val bounds = RectF()
            systemPath.computeBounds(bounds, true)
            if (!systemPath.isEmpty && bounds.width() > 1f && bounds.height() > 1f) {
                systemPath
            } else {
                createSquircleMaskPath()
            }
        }.getOrElse {
            createSquircleMaskPath()
        }

        cachedSystemMaskPath = Path(extracted)
        return Path(extracted)
    }

    /**
     * Returns the canonical 100x100 mask [Path] for the requested [iconShape].
     */
    fun createMaskPathForShape(iconShape: IconShape): Path = when (iconShape) {
        IconShape.SYSTEM_DEFAULT -> extractSystemAdaptiveIconMask()
        IconShape.SQUIRCLE -> createSquircleMaskPath()
        IconShape.CIRCLE -> createCircleMaskPath()
        IconShape.ROUNDED_SQUARE -> createRoundedSquareMaskPath()
    }

    /**
     * Scales the mask [Path] for [iconShape] to fit [targetWidth] x [targetHeight].
     */
    fun createScaledMaskPath(
        iconShape: IconShape,
        targetWidth: Float,
        targetHeight: Float
    ): Path {
        val rawPath = createMaskPathForShape(iconShape)
        val bounds = RectF()
        rawPath.computeBounds(bounds, true)

        val srcWidth = bounds.width().takeIf { it > 0f } ?: MASK_VIEWPORT_SIZE
        val srcHeight = bounds.height().takeIf { it > 0f } ?: MASK_VIEWPORT_SIZE

        val matrix = Matrix().apply {
            postTranslate(-bounds.left, -bounds.top)
            postScale(targetWidth / srcWidth, targetHeight / srcHeight)
        }
        val scaled = Path(rawPath)
        scaled.transform(matrix)
        return scaled
    }

    /**
     * Scales the extracted system adaptive icon mask [Path] to fit [targetWidth] x [targetHeight].
     */
    fun createScaledSystemMaskPath(targetWidth: Float, targetHeight: Float): Path =
        createScaledMaskPath(IconShape.SYSTEM_DEFAULT, targetWidth, targetHeight)

    /**
     * Converts the mask for [iconShape] into a Jetpack Compose [Shape] so shadows,
     * borders, previews, and click ripples align precisely with the masked icon silhouette.
     */
    fun adaptiveIconShape(iconShape: IconShape): Shape = GenericShape { size, _ ->
        val androidPath = createScaledMaskPath(iconShape, size.width, size.height)
        addPath(androidPath.asComposePath())
    }

    /**
     * Converts the extracted system adaptive icon mask into a Jetpack Compose [Shape].
     */
    fun systemAdaptiveIconShape(): Shape = adaptiveIconShape(IconShape.SYSTEM_DEFAULT)

    /**
     * Renders any Android app [Drawable] (adaptive or legacy) into an ARGB_8888 [Bitmap]
     * and applies the selected [iconShape] adaptive mask with anti-aliased alpha compositing.
     */
    fun applyAdaptiveIconMask(
        drawable: Drawable,
        iconShape: IconShape = IconShape.SYSTEM_DEFAULT,
        targetSizePx: Int = 144,
        legacyBackdropColor: Int = Color.rgb(241, 245, 249)
    ): Bitmap {
        val size = targetSizePx.coerceAtLeast(48)
        val contentBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val contentCanvas = Canvas(contentBitmap)

        if (drawable is AdaptiveIconDrawable) {
            // Render adaptive background and foreground layers full-bleed inside safe scale
            val extraInset = (size * AdaptiveIconDrawable.getExtraInsetFraction()).roundToInt()
            val layerBoundsLeft = -extraInset
            val layerBoundsTop = -extraInset
            val layerBoundsRight = size + extraInset
            val layerBoundsBottom = size + extraInset

            drawable.background?.let { bg ->
                bg.setBounds(layerBoundsLeft, layerBoundsTop, layerBoundsRight, layerBoundsBottom)
                bg.draw(contentCanvas)
            }
            drawable.foreground?.let { fg ->
                fg.setBounds(layerBoundsLeft, layerBoundsTop, layerBoundsRight, layerBoundsBottom)
                fg.draw(contentCanvas)
            }
        } else {
            // Wrap legacy non-adaptive icons on a unified neutral plate with comfortable safe-zone inset
            contentCanvas.drawColor(legacyBackdropColor)
            val inset = (size * 0.14f).roundToInt()
            drawable.setBounds(inset, inset, size - inset, size - inset)
            drawable.draw(contentCanvas)
        }

        // Build anti-aliased alpha mask bitmap from the active iconShape Path
        val maskBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
        val maskCanvas = Canvas(maskBitmap)
        val maskPath = createScaledMaskPath(iconShape, size.toFloat(), size.toFloat())
        val maskFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        maskCanvas.drawPath(maskPath, maskFillPaint)

        // Apply DST_IN alpha mask to produce the final uniformly shaped icon
        val resultBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val resultCanvas = Canvas(resultBitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        resultCanvas.drawBitmap(contentBitmap, 0f, 0f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        resultCanvas.drawBitmap(maskBitmap, 0f, 0f, paint)
        paint.xfermode = null

        contentBitmap.recycle()
        maskBitmap.recycle()
        return resultBitmap
    }

    /**
     * Convenience wrapper applying Android's active system adaptive icon mask.
     */
    fun applySystemAdaptiveIconMask(
        drawable: Drawable,
        targetSizePx: Int = 144,
        legacyBackdropColor: Int = Color.rgb(241, 245, 249)
    ): Bitmap = applyAdaptiveIconMask(
        drawable = drawable,
        iconShape = IconShape.SYSTEM_DEFAULT,
        targetSizePx = targetSizePx,
        legacyBackdropColor = legacyBackdropColor
    )

    /**
     * Smooth superellipse squircle path in a 100x100 viewport matching Android adaptive squircles.
     */
    private fun createSquircleMaskPath(): Path = Path().apply {
        val m = MASK_VIEWPORT_SIZE
        val half = m * 0.5f
        val c1 = m * 0.88f
        val c2 = m * 0.12f
        moveTo(half, 0f)
        cubicTo(c1, 0f, m, c2, m, half)
        cubicTo(m, c1, c1, m, half, m)
        cubicTo(c2, m, 0f, c1, 0f, half)
        cubicTo(0f, c2, c2, 0f, half, 0f)
        close()
    }

    private fun createCircleMaskPath(): Path = Path().apply {
        addOval(RectF(0f, 0f, MASK_VIEWPORT_SIZE, MASK_VIEWPORT_SIZE), Path.Direction.CW)
    }

    private fun createRoundedSquareMaskPath(): Path = Path().apply {
        addRoundRect(
            RectF(0f, 0f, MASK_VIEWPORT_SIZE, MASK_VIEWPORT_SIZE),
            20f,
            20f,
            Path.Direction.CW
        )
    }
}
