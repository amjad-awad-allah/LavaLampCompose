package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** What WCAG asks for normal text. */
private const val MIN_CONTRAST = 4.5f
private const val COMFORTABLE_CONTRAST = 6.5f

// The range of light that LavaShader puts on the liquid with LegibleLight
private const val BRIGHTEST = 1.3f
private const val DARKEST = 0.8f
private const val SPECULAR = 0.06f

/** Light for liquid behind text. The highlight is faint, so that it does not get too bright. */
internal val LegibleLight = LavaShaderConfig(specularIntensity = SPECULAR)

/** Black or white, whichever needs less adjustment of [palette] to be readable on it. */
internal fun legibleContentColor(palette: List<Color>): Color = contentColors.getOrCompute(palette) { colors ->
    fun score(content: Color) = colors.sumOf { contrast(it, content).coerceAtMost(COMFORTABLE_CONTRAST).toDouble() }
    if (score(Color.White) >= score(Color.Black)) Color.White else Color.Black
}

private val contentColors = LavaPaletteCache<Color>()

/**
 * Remembers what was computed for the last few palettes. Legible colors are worked out in default arguments, so
 * without this every card that scrolls into a list would repeat it. Safe to use from any thread.
 */
internal class LavaPaletteCache<T : Any> {
    private val results = LavaRecentMap<Pair<List<Color>, Color>, T>(limit = 16)

    fun getOrCompute(palette: List<Color>, content: Color = Color.Unspecified, compute: (List<Color>) -> T): T {
        val colors = palette.toList() // The caller may change its list later
        val key = colors to content
        return synchronized(results) { results[key] ?: compute(colors).also { results[key] = it } }
    }
}

/** This color, darkened or lightened as far as needed for [content] to be readable on liquid that has it. */
internal fun Color.legibleBehind(content: Color): Color {
    val away = awayFrom(content)
    for (percent in 0..100 step 4) {
        val candidate = lerp(this, away, percent / 100f)
        val isLegible = contrast(candidate.lit(BRIGHTEST, SPECULAR), content) >= MIN_CONTRAST &&
            contrast(candidate.lit(DARKEST, 0f), content) >= MIN_CONTRAST
        if (isLegible) return candidate
    }
    return away
}

/** Color for the space behind [blobs], further away from [content] than they are. */
internal fun containerBehind(blobs: List<Color>, content: Color): Color = lerp(blobs.first(), awayFrom(content), 0.45f)

/** Contrast ratio as defined by WCAG, from 1 to 21. */
internal fun contrast(a: Color, b: Color): Float {
    val first = a.luminance() + 0.05f
    val second = b.luminance() + 0.05f
    return if (first > second) first / second else second / first
}

private fun awayFrom(content: Color) = if (content.luminance() > 0.18f) Color.Black else Color.White

/** What the light of the shader makes of a color. */
private fun Color.lit(gain: Float, glint: Float) = Color(
    red = (red * gain + glint).coerceAtMost(1f),
    green = (green * gain + glint).coerceAtMost(1f),
    blue = (blue * gain + glint).coerceAtMost(1f)
)
