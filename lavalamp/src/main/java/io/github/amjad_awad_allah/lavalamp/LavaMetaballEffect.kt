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
 */
internal data class LavaMelt(
    val blurRadius: Float,
    val shaderThreshold: Float,
    val rampSlope: Float,
    val rampOffset: Float
) {
    companion object {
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

    /** Compiles the refraction shader, or returns null if it is disabled or the device is older than API 33. */
    fun createShader(shaderConfig: LavaShaderConfig): RuntimeShader? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderConfig.enabled) RuntimeShader(AGSL_SHADER) else null

    /**
     * @param shader from [createShader]; without it, blobs are melted but not refracted.
     * @return the effect for the blob layer, or null if this device draws plain circles. It holds a snapshot of
     * its inputs, so a change of [melt] or [shaderConfig] needs a new one.
     */
    fun create(melt: LavaMelt, shaderConfig: LavaShaderConfig, shader: RuntimeShader?): RenderEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        if (isEmulator() && !allowOnEmulator) return null

        val blur = android.graphics.RenderEffect.createBlurEffect(melt.blurRadius, melt.blurRadius, Shader.TileMode.CLAMP)
        val cut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
            refraction(melt, shaderConfig, shader)
        } else {
            alphaRamp(melt)
        }
        return android.graphics.RenderEffect.createChainEffect(cut, blur).asComposeRenderEffect()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun refraction(
        melt: LavaMelt,
        config: LavaShaderConfig,
        shader: RuntimeShader
    ): android.graphics.RenderEffect {
        shader.apply {
            setFloatUniform("threshold", melt.shaderThreshold)
            setFloatUniform("refractionStrength", config.refractionStrength)
            setFloatUniform("lightDir", config.lightDirectionX, config.lightDirectionY, 0.7f)
            setFloatUniform("lightColor", 1.0f, 1.0f, 1.0f)
            setFloatUniform("specularIntensity", config.specularIntensity)
            setFloatUniform("specularPower", config.specularPower)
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
