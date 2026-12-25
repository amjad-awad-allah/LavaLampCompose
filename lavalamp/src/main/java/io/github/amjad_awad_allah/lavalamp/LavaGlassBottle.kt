package io.github.amjad_awad_allah.lavalamp

import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/** Glow and tinted liquid behind the blobs. */
@Composable
internal fun GlassBottleBackdrop(
    chamber: LavaChamber,
    glassPath: Path,
    backdropColor: Color,
    backdropImage: ImageBitmap?
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Draw Ambient Backdrop Shadow Glow behind the whole lamp
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(backdropColor.copy(alpha = 0.3f), Color.Transparent),
                center = Offset(chamber.centerX, chamber.centerY),
                radius = chamber.lampHeight * 0.6f
            ),
            size = Size(chamber.width, chamber.height)
        )

        // Draw Glowing Glass Backdrop Liquid
        clipPath(glassPath) {
            if (backdropImage != null) {
                drawImage(
                    image = backdropImage,
                    dstOffset = IntOffset((chamber.centerX - chamber.lampWidth).toInt(), chamber.glassTop.toInt()),
                    dstSize = IntSize((chamber.lampWidth * 2f).toInt(), chamber.lampHeight.toInt())
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            backdropColor.copy(alpha = 0.95f),
                            backdropColor.copy(alpha = 0.7f),
                            backdropColor.copy(alpha = 0.9f)
                        ),
                        startY = chamber.glassTop,
                        endY = chamber.glassBottom
                    ),
                    topLeft = Offset(chamber.centerX - chamber.lampWidth, chamber.glassTop),
                    size = Size(chamber.lampWidth * 2f, chamber.lampHeight)
                )
            }
        }
    }
}

/** Sharp gloss reflections, metallic base, and cap in front of the blobs. */
@Composable
internal fun GlassBottleChrome(chamber: LavaChamber, glassPath: Path, noisePaint: Paint?) {
    // Cache metallic chrome resources by size; rebuilt only on resize.
    val metallicBrush = remember(chamber) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF2C2D35), // Dark chrome edge
                Color(0xFF4C4E58), // Medium metal
                Color(0xFFE2E4EB), // Bright reflective chrome core
                Color(0xFF636572), // Soft metal shadow
                Color(0xFF1E1F24)  // Dark chrome edge
            ),
            startX = chamber.centerX - chamber.lampWidth / 2f,
            endX = chamber.centerX + chamber.lampWidth / 2f
        )
    }
    val baseTopWidth = chamber.lampWidth * 0.95f
    val baseBottomWidth = chamber.lampWidth * 1.15f
    val baseHeight = chamber.lampHeight * 0.16f
    val baseBottomY = chamber.glassBottom + baseHeight
    val basePath = remember(chamber) {
        Path().apply {
            moveTo(chamber.centerX - baseTopWidth / 2f, chamber.glassBottom)
            lineTo(chamber.centerX + baseTopWidth / 2f, chamber.glassBottom)
            lineTo(chamber.centerX + baseBottomWidth / 2f, baseBottomY)
            lineTo(chamber.centerX - baseBottomWidth / 2f, baseBottomY)
            close()
        }
    }
    val capBottomWidth = chamber.lampWidth * 0.65f
    val capTopWidth = chamber.lampWidth * 0.5f
    val capHeight = chamber.lampHeight * 0.08f
    val capTopY = chamber.glassTop - capHeight
    val capPath = remember(chamber) {
        Path().apply {
            moveTo(chamber.centerX - capBottomWidth / 2f, chamber.glassTop)
            lineTo(chamber.centerX + capBottomWidth / 2f, chamber.glassTop)
            lineTo(chamber.centerX + capTopWidth / 2f, capTopY)
            lineTo(chamber.centerX - capTopWidth / 2f, capTopY)
            close()
        }
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
        // A. Draw Curved Glass Reflex Highlights (drawn on top of blurred blobs!)
        clipPath(glassPath) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.05f)
                    ),
                    start = Offset(chamber.centerX - chamber.lampWidth * 0.4f, chamber.glassTop),
                    end = Offset(chamber.centerX + chamber.lampWidth * 0.4f, chamber.glassTop)
                ),
                topLeft = Offset(chamber.centerX - chamber.lampWidth, chamber.glassTop),
                size = Size(chamber.lampWidth * 2f, chamber.lampHeight)
            )

            // Dynamic diagonal gloss highlight line
            val reflexWidth = chamber.lampWidth * 0.08f
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.12f), Color.Transparent),
                    startX = chamber.centerX - chamber.lampWidth * 0.35f,
                    endX = chamber.centerX - chamber.lampWidth * 0.35f + reflexWidth
                ),
                topLeft = Offset(chamber.centerX - chamber.lampWidth * 0.35f, chamber.glassTop),
                size = Size(reflexWidth, chamber.lampHeight)
            )
        }

        // B. Draw Solid Metallic Cap and Base (resources cached above)
        drawPath(path = basePath, brush = metallicBrush)

        // Glowing trim line
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(chamber.centerX - baseTopWidth / 2f, chamber.glassBottom),
            end = Offset(chamber.centerX + baseTopWidth / 2f, chamber.glassBottom),
            strokeWidth = 3f
        )

        drawPath(path = capPath, brush = metallicBrush)

        // C. Draw high-performance hardware tiled cinematic noise overlay (cached Paint+Shader)
        val cachedNoisePaint = noisePaint
        if (cachedNoisePaint != null) {
            drawContext.canvas.nativeCanvas.drawRect(
                0f, 0f, chamber.width, chamber.height, cachedNoisePaint
            )
        }
    }
}

/** Paint that tiles a micro-grain over the glass, or null when not [enabled]. Its bitmap is recycled on dispose. */
@Composable
internal fun rememberNoisePaint(enabled: Boolean): Paint? {
    val noiseBitmap = remember(enabled) {
        if (!enabled) null else LavaRenderUtils.generateNoiseBitmap()
    }

    val noisePaint = remember(noiseBitmap) {
        noiseBitmap?.let {
            Paint().apply {
                isAntiAlias = false
                shader = BitmapShader(it, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                color = android.graphics.Color.WHITE
            }
        }
    }

    // Explicit Lifecycle and Memory Cleanup: clear shader reference and safely recycle native bitmap on dispose.
    DisposableEffect(noiseBitmap) {
        onDispose {
            noisePaint?.shader = null
            noiseBitmap?.let { bmp ->
                if (!bmp.isRecycled) {
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (!bmp.isRecycled) {
                            bmp.recycle()
                        }
                    }
                }
            }
        }
    }

    return noisePaint
}
