package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import kotlin.math.sin

private const val COVER_SIZE = 480

fun DemoSong.drawCover(): ImageBitmap {
    val cover = ImageBitmap(COVER_SIZE, COVER_SIZE)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(cover), Size(COVER_SIZE.toFloat(), COVER_SIZE.toFloat())) {
        when (this@drawCover) {
            DemoSong.NEON_TIDE -> drawSunset()
            DemoSong.EMBER_ROAD -> drawEmbers()
            DemoSong.GLACIER -> drawMountains()
        }
    }
    return cover
}

private fun DrawScope.drawSunset() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1B0B4B), Color(0xFF6A1B9A), Color(0xFFFF2E88))))
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF4081))), radius = size.width * 0.27f, center = Offset(center.x, size.height * 0.46f))
    val sea = size.height * 0.6f
    drawRect(Color(0xFF12093A), topLeft = Offset(0f, sea))
    for (i in 0 until 9) {
        val width = size.width * (0.62f - i * 0.055f)
        drawRect(
            color = lerp(Color(0xFF00E5FF), Color(0xFFFF2E88), i / 8f),
            topLeft = Offset(center.x - width / 2f, sea + 12f + i * 20f),
            size = Size(width, 7f)
        )
    }
}

private fun DrawScope.drawEmbers() {
    drawRect(Color(0xFF2B0D05))
    val colors = listOf(Color(0xFF8E2408), Color(0xFFD84315), Color(0xFFFF8F00), Color(0xFFFFCA28), Color(0xFFFFF3C4))
    colors.forEachIndexed { i, color ->
        drawCircle(color, radius = size.width * (0.72f - i * 0.14f), center = Offset(size.width * 0.28f, size.height * 0.78f))
    }
}

private fun DrawScope.drawMountains() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B3954), Color(0xFF4FC3F7), Color(0xFFE0F7FA))))
    drawCircle(Color.White, radius = size.width * 0.08f, center = Offset(size.width * 0.72f, size.height * 0.2f))
    val colors = listOf(Color(0xFF4DB6AC), Color(0xFF1976A3), Color(0xFF0B3954))
    colors.forEachIndexed { i, color ->
        val ridge = Path().apply {
            moveTo(0f, size.height)
            for (step in 0..24) {
                val x = step / 24f
                val height = sin(x * 7f + i * 2.1f) * 0.09f + sin(x * 17f + i) * 0.035f
                lineTo(x * size.width, size.height * (0.5f + i * 0.16f - height))
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(ridge, color)
    }
}

/**
 * Lamp colors from the most common vivid colors of a picture, on a dark shade of the first. A real app could use the
 * Palette library of AndroidX instead.
 */
fun ImageBitmap.lavaColors(): LavaLampColors {
    val hues = Array(12) { FloatArray(4) } // Red, green, blue, and weight for each range of 30 degrees
    val hsv = FloatArray(3)
    val bitmap = asAndroidBitmap()
    val step = (width / 48).coerceAtLeast(1)
    for (y in 0 until height step step) {
        for (x in 0 until width step step) {
            val pixel = bitmap.getPixel(x, y)
            android.graphics.Color.colorToHSV(pixel, hsv)
            val weight = hsv[1] * hsv[2] * hsv[2]
            val hue = hues[(hsv[0] / 30f).toInt().coerceIn(0, 11)]
            val color = Color(pixel)
            hue[0] += color.red * weight
            hue[1] += color.green * weight
            hue[2] += color.blue * weight
            hue[3] += weight
        }
    }
    val total = hues.sumOf { it[3].toDouble() }.toFloat()
    val vivid = hues
        .filter { total > 0f && it[3] > total * 0.04f }
        .sortedByDescending { it[3] }
        .take(4)
        .map { Color(it[0] / it[3], it[1] / it[3], it[2] / it[3]) }
        .ifEmpty { listOf(Color.LightGray, Color.Gray) }
    return LavaLampColors(blobs = vivid, background = lerp(vivid.first(), Color.Black, 0.8f))
}
