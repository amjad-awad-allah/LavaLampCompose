package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.amjad_awad_allah.lavalamp.LavaAppearance
import io.github.amjad_awad_allah.lavalamp.LavaColorMixing
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaGlassStyle
import io.github.amjad_awad_allah.lavalamp.LavaGravity
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampState
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaMode
import io.github.amjad_awad_allah.lavalamp.LavaParticles
import io.github.amjad_awad_allah.lavalamp.LavaPhysics
import io.github.amjad_awad_allah.lavalamp.LavaPhysicsConfig
import io.github.amjad_awad_allah.lavalamp.LavaQuality
import io.github.amjad_awad_allah.lavalamp.LavaShaderConfig
import io.github.amjad_awad_allah.lavalamp.LavaViscosity
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState
import java.util.Locale

/** Everything the lamp designer can change about a lamp. The defaults are those of the library. */
data class LampSettings(
    val style: LavaLampStyle = LavaLampStyle.CYBERPUNK,
    val containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    val gravityMode: LavaGravity = LavaGravity.UP,
    val blobCount: Int = 10,
    val blobScale: Float = 1f,
    val speed: Float = 1f,
    val interactive: Boolean = true,
    val sensorReactive: Boolean = true,
    val appearance: LavaAppearance = LavaAppearance(),
    val physics: LavaPhysics = LavaPhysics(),
    val hasParticles: Boolean = false,
    val mixesColors: Boolean = false,
    val quality: LavaQuality = LavaQuality.AUTO
)

enum class LampPreset(val label: String, val description: String, val settings: LampSettings) {
    CLASSIC(
        "Classic", "Wax that rises, cools down, and sinks again",
        LampSettings(LavaLampStyle.CLASSIC_70S, LavaContainerMode.GLASS_BOTTLE, blobCount = 8)
    ),
    HONEY(
        "Honey", "Thick liquid that melts together from far away",
        LampSettings(
            LavaLampStyle.VOLCANIC, blobCount = 8, speed = 0.6f,
            appearance = LavaAppearance(viscosity = LavaViscosity.THICK_HONEY)
        )
    ),
    WATER(
        "Water", "Small, quick droplets that hardly stick",
        LampSettings(
            LavaLampStyle.DEEP_OCEAN, blobCount = 18, blobScale = 0.7f, speed = 1.4f,
            appearance = LavaAppearance(viscosity = LavaViscosity.WATER)
        )
    ),
    PULSE(
        "Pulse", "Blobs that swell and shrink in a rhythm",
        LampSettings(LavaLampStyle.COTTON_CANDY, physics = LavaPhysics(pulseSpeed = 2f))
    ),
    WAX_RAIN(
        "Wax rain", "Gravity turned around: the liquid falls",
        LampSettings(LavaLampStyle.AURORA_FOREST, gravityMode = LavaGravity.DOWN, blobCount = 12, speed = 0.8f)
    ),
    ZERO_GRAVITY(
        "Zero gravity", "Weightless blobs among glowing dust",
        LampSettings(gravityMode = LavaGravity.ZERO_GRAVITY, speed = 0.6f, hasParticles = true)
    ),
    MIXED_COLORS(
        "Mixed colors", "Blobs that take on each other's color when they touch",
        LampSettings(LavaLampStyle.CYBERPUNK, blobCount = 8, blobScale = 1.3f, mixesColors = true)
    ),
    FLAT(
        "Flat", "The bottle as a plain silhouette",
        LampSettings(
            LavaLampStyle.LIQUID_MERCURY, LavaContainerMode.GLASS_BOTTLE, blobCount = 8,
            appearance = LavaAppearance(glassStyle = LavaGlassStyle.FLAT_2D)
        )
    )
}

@Composable
fun LavaLamp(settings: LampSettings, modifier: Modifier = Modifier, state: LavaLampState = rememberLavaLampState()) {
    LavaLamp(
        modifier = modifier,
        blobCount = settings.blobCount,
        blobScale = settings.blobScale,
        speed = settings.speed,
        interactive = settings.interactive,
        sensorReactive = settings.sensorReactive,
        gravityMode = settings.gravityMode,
        containerMode = settings.containerMode,
        mode = LavaMode.Vector(settings.style),
        appearance = settings.appearance,
        physics = settings.physics,
        particles = if (settings.hasParticles) LavaParticles() else null,
        colorMixing = if (settings.mixesColors) LavaColorMixing() else null,
        quality = settings.quality,
        state = state
    )
}

/** The call that shows this lamp. Leaves out whatever equals the default of the library. */
fun LampSettings.toKotlin(): String {
    val default = LampSettings()
    val arguments = Arguments().apply {
        add("modifier", "Modifier.fillMaxSize()")
        add("blobCount", blobCount, default.blobCount)
        add("blobScale", blobScale, default.blobScale)
        add("speed", speed, default.speed)
        add("interactive", interactive, default.interactive)
        add("sensorReactive", sensorReactive, default.sensorReactive)
        add("gravityMode", gravityMode, default.gravityMode)
        add("containerMode", containerMode, default.containerMode)
        if (style != default.style) add("mode", "LavaMode.Vector(LavaLampStyle.${style.name})")
        if (appearance != default.appearance) add("appearance", appearance.toKotlin())
        if (physics != default.physics) add("physics", physics.toKotlin())
        if (hasParticles) add("particles", "LavaParticles()")
        if (mixesColors) add("colorMixing", "LavaColorMixing()")
        add("quality", quality, default.quality)
    }
    return arguments.callOf("LavaLamp")
}

private fun LavaAppearance.toKotlin(): String {
    val default = LavaAppearance()
    return Arguments().apply {
        add("glassStyle", glassStyle, default.glassStyle)
        add("viscosity", viscosity, default.viscosity)
        if (shader != default.shader) add("shader", shader.toKotlin())
        add("noiseOverlay", noiseOverlay, default.noiseOverlay)
        add("rotation", rotation, default.rotation)
    }.callOf("LavaAppearance")
}

private fun LavaShaderConfig.toKotlin(): String {
    val default = LavaShaderConfig()
    return Arguments().apply {
        add("enabled", enabled, default.enabled)
        add("refractionStrength", refractionStrength, default.refractionStrength)
        add("specularIntensity", specularIntensity, default.specularIntensity)
        add("specularPower", specularPower, default.specularPower)
        add("lightDirectionX", lightDirectionX, default.lightDirectionX)
        add("lightDirectionY", lightDirectionY, default.lightDirectionY)
    }.callOf("LavaShaderConfig")
}

private fun LavaPhysics.toKotlin(): String {
    val default = LavaPhysics()
    return Arguments().apply {
        add("flowIntensity", flowIntensity, default.flowIntensity)
        add("pulseSpeed", pulseSpeed, default.pulseSpeed)
        if (forces != default.forces) add("forces", forces.toKotlin())
    }.callOf("LavaPhysics")
}

private fun LavaPhysicsConfig.toKotlin(): String {
    val default = LavaPhysicsConfig()
    return Arguments().apply {
        add("damping", damping, default.damping)
        add("softRepulsion", softRepulsion, default.softRepulsion)
        add("smoothingWeight", smoothingWeight, default.smoothingWeight)
        add("touchInfluence", touchInfluence, default.touchInfluence)
        add("shakeInfluence", shakeInfluence, default.shakeInfluence)
    }.callOf("LavaPhysicsConfig")
}

/** Named arguments of a call, one per line. */
private class Arguments {
    private val lines = mutableListOf<String>()

    fun add(name: String, code: String) {
        lines += "$name = $code"
    }

    fun <T : Any> add(name: String, value: T, default: T) {
        val code = value.toCode()
        if (code != default.toCode()) add(name, code)
    }

    fun callOf(function: String): String =
        if (lines.isEmpty()) "$function()" else lines.joinToString(",\n", "$function(\n", "\n)") { it.prependIndent("    ") }

    private fun Any.toCode(): String = when (this) {
        // Sliders give values such as 0.70000005. The locale could turn the point into a comma.
        is Float -> String.format(Locale.ROOT, "%.2f", this).trimEnd('0').trimEnd('.') + "f"
        is Enum<*> -> "${javaClass.simpleName}.$name"
        else -> toString()
    }
}
