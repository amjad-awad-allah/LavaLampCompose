package io.github.amjad_awad_allah.lavalamp

import android.graphics.ColorMatrixColorFilter
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/**
 * How strongly neighboring blobs melt together: they are blurred by [blurRadius] pixels, then everything below an
 * alpha threshold is cut away. The shader takes the threshold directly, the API 31 color matrix as a steep ramp.
 *
 * @param scale size of the blobs relative to those of a [LavaLamp]. Keeps the light and refraction in proportion.
 */
internal data class LavaMelt(
    val blurRadius: Float,
    val shaderThreshold: Float,
    val rampSlope: Float,
    val rampOffset: Float,
    val scale: Float = 1f
) {
    /** The same look for blobs [factor] times as large. */
    fun scaledBy(factor: Float) = copy(blurRadius = blurRadius * factor, scale = scale * factor)

    companion object {
        /** Typical blob radius of a [LavaLamp] in pixels, which the values below are tuned for. */
        private const val REFERENCE_RADIUS = 82.5f

        /** Melts blobs of any size the way [LavaViscosity.STANDARD] melts those of a [LavaLamp]. */
        fun forBlobRadius(radius: Float): LavaMelt {
            val scale = radius / REFERENCE_RADIUS
            val standard = of(LavaViscosity.STANDARD)
            return standard.scaledBy(scale)
        }

        fun of(viscosity: LavaViscosity): LavaMelt = when (viscosity) {
            LavaViscosity.WATER -> LavaMelt(18f, 0.21f, 70f, -3500f)
            LavaViscosity.STANDARD -> LavaMelt(32f, 0.20f, 45f, -2250f)
            LavaViscosity.THICK_HONEY -> LavaMelt(50f, 0.18f, 30f, -1500f)
        }
    }
}

/** Creates the blur and threshold effects that turn overlapping circles into liquid. */
internal object LavaMetaballEffect {

    /**
     * Emulators get plain circles by default, because many of them render these effects wrongly or very slowly.
     * Tests that need the real look set this to true before the lamp enters the composition.
     */
    var allowOnEmulator = false

    /**
     * Compiled on first use, once for the whole app. Effects copy the uniforms on creation, so they can share it.
     * An object of its own, so that older devices never load it.
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private object SharedShader {
        val shader = RuntimeShader(AGSL_SHADER)
    }

    /**
     * @return the effect for the blob layer, or null if this device draws plain circles. It holds a snapshot of
     * its inputs, so a change of [melt] or [shaderConfig] needs a new one. Must be called on the main thread.
     */
    fun create(melt: LavaMelt, shaderConfig: LavaShaderConfig): RenderEffect? {
        val key = melt to shaderConfig
        return recent[key] ?: build(melt, shaderConfig)?.also { recent[key] = it }
    }

    /** Effects never change, so cards of the same size in a list can share one. */
    private val recent = object : LinkedHashMap<Pair<LavaMelt, LavaShaderConfig>, RenderEffect>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<Pair<LavaMelt, LavaShaderConfig>, RenderEffect>) = size > 12
    }

    private fun build(melt: LavaMelt, shaderConfig: LavaShaderConfig): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (isEmulator() && !allowOnEmulator) return null

        val blur = android.graphics.RenderEffect.createBlurEffect(melt.blurRadius, melt.blurRadius, Shader.TileMode.CLAMP)
        val cut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderConfig.enabled) {
            refraction(melt, shaderConfig)
        } else {
            alphaRamp(melt)
        }
        return android.graphics.RenderEffect.createChainEffect(cut, blur).asComposeRenderEffect()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun refraction(melt: LavaMelt, config: LavaShaderConfig): android.graphics.RenderEffect {
        // The surface slope is measured over 2 px on a full-size blob. Smaller ones cannot be sampled in between
        // pixels, so they are measured over a whole pixel and the difference is scaled back.
        val idealStep = 2f * melt.scale
        val sampleStep = idealStep.coerceAtLeast(1f)
        val shader = SharedShader.shader
        shader.apply {
            setFloatUniform("threshold", melt.shaderThreshold)
            setFloatUniform("refractionStrength", config.refractionStrength * melt.scale)
            setFloatUniform("lightDir", config.lightDirectionX, config.lightDirectionY, 0.7f)
            setFloatUniform("lightColor", 1.0f, 1.0f, 1.0f)
            setFloatUniform("specularIntensity", config.specularIntensity)
            setFloatUniform("specularPower", config.specularPower)
            setFloatUniform("sampleStep", sampleStep)
            setFloatUniform("slopeScale", idealStep / sampleStep)
        }
        return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "inputShader")
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun alphaRamp(melt: LavaMelt): android.graphics.RenderEffect {
        val matrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, melt.rampSlope, melt.rampOffset
        )
        return android.graphics.RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
    }

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.contains("generic") ||
            Build.FINGERPRINT.contains("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.BRAND.contains("generic") ||
            Build.DEVICE.contains("generic")
}

/** Keeps the effect for blobs whose size follows the layout, rebuilding it only when that size changes. */
internal class LavaEffectCache(private val shaderConfig: LavaShaderConfig) {
    private var radius = 0f
    private var effect: RenderEffect? = null

    fun forBlobRadius(blobRadius: Float): RenderEffect? {
        if (blobRadius != radius && blobRadius > 0f) {
            radius = blobRadius
            effect = LavaMetaballEffect.create(LavaMelt.forBlobRadius(blobRadius), shaderConfig)
        }
        return effect
    }
}
