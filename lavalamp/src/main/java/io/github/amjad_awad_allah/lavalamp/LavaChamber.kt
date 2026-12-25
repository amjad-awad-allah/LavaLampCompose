package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Geometry of the lamp inside a container of the given size. Shared by the simulation and the drawing.
 *
 * All lengths of the simulation are in units of a third of a dp, so that the liquid looks and moves the same on every
 * screen density. Only what comes from outside, such as touches, is in pixels.
 */
internal class LavaChamber(val width: Float, val height: Float, val pixelsPerUnit: Float = 1f) {
    val lampWidth = width * 0.55f
    val lampHeight = height * 0.75f
    val centerX = width / 2f
    val centerY = height * 0.45f
    val glassTop = centerY - lampHeight / 2f
    val glassBottom = centerY + lampHeight / 2f

    /** Size of the blobs relative to those on a full screen. Smaller containers get smaller blobs, to leave room to flow. */
    val blobFactor = (minOf(width, height) / 1000f).coerceIn(0.7f, 1f)

    /** A position in pixels, as the simulation sees it. */
    fun toUnits(pixels: Offset): Offset = pixels / pixelsPerUnit

    /** Where a fluid image is shown: stretched into the bottle, or fitted into the whole container. */
    fun imageBounds(image: ImageBitmap, containerMode: LavaContainerMode): Rect {
        if (containerMode == LavaContainerMode.GLASS_BOTTLE) {
            return Rect(Offset(centerX - lampWidth * 0.4f, glassTop + lampHeight * 0.15f), Size(lampWidth * 0.8f, lampHeight * 0.7f))
        }
        val imageRatio = image.width.toFloat() / image.height.toFloat()
        val size = if (imageRatio > width / height) Size(width, width / imageRatio) else Size(height * imageRatio, height)
        return Rect(Offset(centerX - size.width / 2f, centerY - size.height / 2f), size)
    }

    companion object {
        private const val UNITS_PER_DP = 3f

        /** @param width in pixels, like [height]. */
        fun ofPixels(width: Int, height: Int, density: Float): LavaChamber {
            val pixelsPerUnit = density / UNITS_PER_DP
            return LavaChamber(width / pixelsPerUnit, height / pixelsPerUnit, pixelsPerUnit)
        }
    }
}
