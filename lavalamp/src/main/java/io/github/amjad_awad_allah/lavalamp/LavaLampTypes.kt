package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.random.Random

/**
 * Design Presets for the Lava Lamp Component.
 */
enum class LavaLampStyle(val colors: List<Color>, val backgroundColor: Color, val chamberBackdrop: Color) {
    CYBERPUNK(
        colors = listOf(Color(0xFF8A2BE2), Color(0xFF0000FF), Color(0xFFFF1493), Color(0xFF00FFFF)),
        backgroundColor = Color(0xFF06060E),
        chamberBackdrop = Color(0xFF140826) // Deep violet inner glass glow
    ),
    VOLCANIC(
        colors = listOf(Color(0xFFFF3300), Color(0xFFFF6600), Color(0xFFFF9900), Color(0xFFCC0000)),
        backgroundColor = Color(0xFF0D0303),
        chamberBackdrop = Color(0xFF260808) // Deep crimson inner glass glow
    ),
    LIQUID_MERCURY(
        colors = listOf(Color(0xFFE6E6FA), Color(0xFFD8BFD8), Color(0xFFB0C4DE), Color(0xFF778899)),
        backgroundColor = Color(0xFF080A0E),
        chamberBackdrop = Color(0xFF131722) // Cool metallic blue-grey glow
    ),
    AURORA_FOREST(
        colors = listOf(Color(0xFF00FFCC), Color(0xFF00FF66), Color(0xFF3399FF), Color(0xFF1A237E)),
        backgroundColor = Color(0xFF02070D),
        chamberBackdrop = Color(0xFF051D1F) // Deep teal inner glass glow
    ),
    CLASSIC_70S(
        colors = listOf(Color(0xFFFFEE58), Color(0xFFFF9800), Color(0xFFFF5722), Color(0xFFE64A19)),
        backgroundColor = Color(0xFF1A0A00),
        chamberBackdrop = Color(0xFF331400) // Warm orange/red glow
    ),
    DEEP_OCEAN(
        colors = listOf(Color(0xFF00BFFF), Color(0xFF1E90FF), Color(0xFF4169E1), Color(0xFF00008B)),
        backgroundColor = Color(0xFF000511),
        chamberBackdrop = Color(0xFF001133) // Deep blue bioluminescence
    ),
    COTTON_CANDY(
        colors = listOf(Color(0xFFFFB6C1), Color(0xFFFF69B4), Color(0xFF87CEFA), Color(0xFFE0FFFF)),
        backgroundColor = Color(0xFF1F1A24),
        chamberBackdrop = Color(0xFF2D2338) // Soft pastel violet glow
    )
}

/**
 * Physics-Based Blob representing a real lava lamp bubble inside the glass chamber.
 */
internal class LavaBlob(
    var color: Color, // Mutable color to update styles instantly in place
    var baseRadius: Float,
    var x: Float = -1f,
    var y: Float = -1f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val phaseX: Float = Random.nextFloat() * 2f * Math.PI.toFloat(),
    val scalePhase: Float = Random.nextFloat() * 2f * Math.PI.toFloat(),
    val scaleSpeed: Float = Random.nextFloat() * 0.3f + 0.1f,
    var imageIndex: Int = 0, // Identifies which PNG asset texture from the custom image list this blob represents
    val id: Int = Random.nextInt(),
    var connectedBlobId: Int = -1, // ID of elastically bound blob, -1 if none
    var isAttachedToFinger: Boolean = false, // If dragged directly by the finger
    var snapRecoilTime: Float = -1f, // Time counter for post-split surface tension springy recoil

    // Caching fields for performance
    var cachedBrush: Brush? = null,
    var cachedBrushColor: Color? = null
) {
    /** True for the droplet end of a parent/daughter connection. See [LavaTether]. */
    var isDaughter: Boolean = false

    /** Shared by all parts of a blob that was split by a shake, until they have melted together again. */
    var splitGroup: LavaSplitGroup? = null

    /** Radius that the blob is growing to, or -1 if it is not. */
    var growTo: Float = -1f

    /** Share of the full buoyancy that drives this blob, so that they do not all move as one. */
    val lift: Float = Random.nextFloat() * 0.8f + 0.5f

    /** From 1 (follows gravityMode) to -1 (on the way back). Only used in the glass bottle, and changes at its ends. */
    var warmth: Float = Random.nextFloat() * 2f - 1f

    /** Start and end of a running color fade. See [LavaSimulation.recolorBlobs]. */
    var fadeFrom: Color = color
    var fadeTo: Color? = null
}

/** @param radius of the blob before it was split. */
internal class LavaSplitGroup(val radius: Float) {
    /** Real time since the last shake. */
    var secondsApart: Float = 0f
}

/**
 * Represents an ambient micro-particle (dust) drifting inside the lava lamp fluid.
 */
internal class LavaParticle(
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    val radius: Float = Random.nextFloat() * 1.5f + 1f,
    val alpha: Float = Random.nextFloat() * 0.4f + 0.15f,
    val speedPhase: Float = Random.nextFloat() * 2f * Math.PI.toFloat()
)

/**
 * Defines the rendering mode for the lava lamp blobs (programmatic vector gradients vs custom PNG assets).
 */
sealed interface LavaMode {
    /** Renders procedural vector gradient blobs using a design preset or custom colors. Null or empty [customColors] fall back to the [style] colors. */
    data class Vector(val style: LavaLampStyle = LavaLampStyle.CYBERPUNK, val customColors: List<Color>? = null) : LavaMode
    /** Renders custom [ImageBitmap] textures melted into floating liquid blobs. Fine image detail is lost on API 31+. */
    data class Png(val images: List<ImageBitmap>) : LavaMode
}

/**
 * Defines the background rendering styles (classic gradient, transparent, or custom overlays).
 */
sealed interface LavaBackground {
    /** Renders the ambient gradient backdrop matching the current [LavaLampStyle]. */
    object StyleBackdrop : LavaBackground
    /** Renders a transparent background, suitable for overlaying the lava lamp on custom layouts. */
    object Transparent : LavaBackground
    /** Renders user-provided background images for the chamber interior and/or whole container. */
    data class Custom(
        val chamberImage: ImageBitmap? = null,
        val wholeImage: ImageBitmap? = null
    ) : LavaBackground
}

/**
 * Defines whether the fluid is displayed inside a classic glass bottle (GLASS_BOTTLE)
 * or floats freely across the full screen as a background layer (AMBIENT_BACKGROUND).
 *
 * Usage:
 *   containerMode = LavaContainerMode.GLASS_BOTTLE      // Classic lava lamp (default)
 *   containerMode = LavaContainerMode.AMBIENT_BACKGROUND // Free-flowing background fluid
 */
enum class LavaContainerMode {
    /** Classic lava lamp with glass chamber, chrome caps, and base. (Default) */
    GLASS_BOTTLE,
    /** Blobs float freely across the full screen with no container. Use as UI background. */
    AMBIENT_BACKGROUND
}

/**
 * Defines the direction of physics gravity inside the chamber.
 */
enum class LavaGravity {
    /** Buoyancy drives blobs up (Classic lava lamp behavior). In the glass bottle they cool down at the top and sink again. */
    UP,
    /** Gravity pulls blobs down (Like raindrops or heavy falling wax). In the glass bottle they float up again from the bottom. */
    DOWN,
    /** Zero gravity, blobs just drift and bounce slowly in space. */
    ZERO_GRAVITY
}

/**
 * Defines the visual rendering style of the glass bottle (if containerMode is GLASS_BOTTLE).
 */
enum class LavaGlassStyle {
    /** Highly reflective, skeuomorphic glass and metallic caps (Default). */
    REALISTIC_3D,
    /** Flat, minimal silhouette vector style without gloss or shadows. */
    FLAT_2D
}

/**
 * Defines the visual viscosity of the fluid: from how far away blobs appear to merge (API 31+).
 */
enum class LavaViscosity {
    /** Thin, fast-separating droplets. */
    WATER,
    /** Default lava lamp wax behavior. */
    STANDARD,
    /** Thick, sticky blobs that merge from far away and stretch heavily. */
    THICK_HONEY
}

/**
 * Tuning parameters for the high-fidelity viscous fluid physics engine.
 */
data class LavaPhysicsConfig(
    val damping: Float = 0.95f,
    val softRepulsion: Float = 120f,
    val smoothingWeight: Float = 0.05f,
    val touchInfluence: Float = 1.0f,
    val shakeInfluence: Float = 1.0f
)

/**
 * Tuning parameters for the 3D AGSL Refraction shader.
 */
data class LavaShaderConfig(
    val enabled: Boolean = true,
    val refractionStrength: Float = 12f,
    val specularIntensity: Float = 0.75f,
    val specularPower: Float = 25f,
    val lightDirectionX: Float = 0.5f,
    val lightDirectionY: Float = -0.5f
)
