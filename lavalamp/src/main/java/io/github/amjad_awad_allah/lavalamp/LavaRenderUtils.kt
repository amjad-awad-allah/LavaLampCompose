package io.github.amjad_awad_allah.lavalamp

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Path
import java.nio.ByteBuffer
import java.util.Random

/**
 * Internal rendering geometry and bitmap utilities for LavaLamp.
 */
internal object LavaRenderUtils {

    /**
     * Builds the tapered curved glass bottle chamber silhouette path.
     */
    fun buildGlassBottlePath(
        lampWidth: Float,
        lampHeight: Float,
        glassTop: Float,
        glassBottom: Float,
        centerX: Float,
        centerY: Float
    ): Path = Path().apply {
        val bottomWidth = lampWidth * 0.95f
        val topWidth = lampWidth * 0.65f

        moveTo(centerX - bottomWidth / 2f, glassBottom)
        cubicTo(
            centerX - lampWidth * 0.48f, centerY + lampHeight * 0.2f,
            centerX - lampWidth * 0.38f, centerY - lampHeight * 0.2f,
            centerX - topWidth / 2f, glassTop
        )
        lineTo(centerX + topWidth / 2f, glassTop)
        cubicTo(
            centerX + lampWidth * 0.38f, centerY - lampHeight * 0.2f,
            centerX + lampWidth * 0.48f, centerY + lampHeight * 0.2f,
            centerX + bottomWidth / 2f, glassBottom
        )
        close()
    }

    /**
     * Generates a 128x128 ALPHA_8 micro-grain noise bitmap for tactile matte finish.
     */
    fun generateNoiseBitmap(): Bitmap {
        val w = 128
        val h = 128
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        val pixels = ByteArray(w * h)
        val random = Random()
        for (i in pixels.indices) {
            pixels[i] = random.nextInt(15).toByte()
        }
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(pixels))
        return bitmap
    }
}
