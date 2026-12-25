package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap

/** Geometry of the lamp inside a container of the given size in pixels. Shared by the simulation and the drawing. */
internal class LavaChamber(val width: Float, val height: Float) {
    val lampWidth = width * 0.55f
    val lampHeight = height * 0.75f
    val centerX = width / 2f
    val centerY = height * 0.45f
    val glassTop = centerY - lampHeight / 2f
    val glassBottom = centerY + lampHeight / 2f

    /** Size of the blobs relative to those on a full screen. Smaller containers get smaller blobs, to leave room to flow. */
    val blobFactor = (minOf(width, height) / 1000f).coerceIn(0.7f, 1f)

    /** Size at which a fluid image is shown: stretched into the bottle, or fitted into the whole container. */
    fun imageSize(image: ImageBitmap, containerMode: LavaContainerMode): Size {
        if (containerMode == LavaContainerMode.GLASS_BOTTLE) return Size(lampWidth * 0.8f, lampHeight * 0.7f)
        val imageRatio = image.width.toFloat() / image.height.toFloat()
        return if (imageRatio > width / height) Size(width, width / imageRatio) else Size(height * imageRatio, height)
    }
}
