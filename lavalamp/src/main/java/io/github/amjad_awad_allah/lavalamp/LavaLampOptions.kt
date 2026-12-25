package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * How the glass and the surface of the liquid look. Colors are set with [LavaLampColors] or [LavaMode].
 *
 * @param glassStyle Glass and reflections of a [LavaContainerMode.GLASS_BOTTLE].
 * @param viscosity From how far away blobs melt together. Needs API 31+ and does not change how they move.
 * @param shader Refraction and light on the liquid, on API 33+.
 * @param noiseOverlay Fine grain over the glass. Only drawn for a [LavaContainerMode.GLASS_BOTTLE] with [LavaGlassStyle.REALISTIC_3D].
 * @param rotation Tilt of the whole picture in degrees.
 */
@Immutable
data class LavaAppearance(
    val glassStyle: LavaGlassStyle = LavaGlassStyle.REALISTIC_3D,
    val viscosity: LavaViscosity = LavaViscosity.STANDARD,
    val shader: LavaShaderConfig = LavaShaderConfig(),
    val noiseOverlay: Boolean = true,
    val rotation: Float = 0f
)

/**
 * How the liquid moves.
 *
 * @param flowIntensity Liveliness of the flow: scales how fast the whole simulation evolves, on top of the speed of the lamp. Cannot be negative.
 * @param pulseSpeed Speed of a rhythmic pulse in radians per simulated second, so it also follows the speed and [flowIntensity]. 0 turns it off. Cannot be negative.
 * @param forces Fine-tuning of damping, repulsion, and the influence of touch and shaking.
 */
@Immutable
data class LavaPhysics(
    val flowIntensity: Float = 0.5f,
    val pulseSpeed: Float = 0f,
    val forces: LavaPhysicsConfig = LavaPhysicsConfig()
) {
    init {
        require(flowIntensity >= 0f) { "LavaPhysics: flowIntensity cannot be negative (provided: $flowIntensity)" }
        require(pulseSpeed >= 0f) { "LavaPhysics: pulseSpeed cannot be negative (provided: $pulseSpeed)" }
    }
}

/**
 * An image that takes the place of the blobs. It bends like jelly under touch, tilt, and shaking, and swings back into
 * its shape. The parameters of the lamp that concern blobs have no effect on it.
 *
 * @param bitmap The image to show.
 * @param restorationStrength Stiffness of the springs that pull the image back into shape. 0 leaves it the way it was bent.
 * Cannot be negative.
 * @param tiltDeformation Whether tilting and shaking the device bend the image.
 */
@Immutable
data class LavaFluidImage(
    val bitmap: ImageBitmap,
    val restorationStrength: Float = 0.05f,
    val tiltDeformation: Boolean = true
) {
    init {
        require(restorationStrength >= 0f) { "LavaFluidImage: restorationStrength cannot be negative (provided: $restorationStrength)" }
    }
}

/**
 * Sound that the liquid reacts to.
 *
 * @param bands Loudness of the frequency bands from 0 to 1, for example bass, mids, and highs. Handed out to the blobs in turn.
 * @param influence Strength of the reaction: size and glow up to 1, and speed beyond that. Cannot be negative.
 */
@Immutable
data class LavaAudio(
    val bands: List<Float>,
    val influence: Float = 1f
) {
    init {
        require(influence >= 0f) { "LavaAudio: influence cannot be negative (provided: $influence)" }
    }
}

/**
 * Glowing dust that drifts through the liquid.
 *
 * @param count Number of particles. Cannot be negative.
 */
@Immutable
data class LavaParticles(val count: Int = 80) {
    init {
        require(count >= 0) { "LavaParticles: count cannot be negative (provided: $count)" }
    }
}

/**
 * Lets blobs that touch take on each other's color.
 *
 * @param rate How fast the colors approach each other.
 */
@Immutable
data class LavaColorMixing(val rate: Float = 0.5f)
