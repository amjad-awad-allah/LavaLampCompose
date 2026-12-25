package io.github.amjad_awad_allah.lavalamp.sample

import io.github.amjad_awad_allah.lavalamp.LavaAppearance
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaPhysics
import io.github.amjad_awad_allah.lavalamp.LavaPhysicsConfig
import io.github.amjad_awad_allah.lavalamp.LavaViscosity
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class LampSettingsTest {
    @Test
    fun `code leaves out defaults`() {
        assertEquals("LavaLamp(\n    modifier = Modifier.fillMaxSize()\n)", LampSettings().toKotlin())
    }

    @Test
    fun `code nests options and rounds numbers in any locale`() {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            val settings = LampSettings(
                style = LavaLampStyle.VOLCANIC,
                blobCount = 12,
                speed = 0.70000005f,
                appearance = LavaAppearance(viscosity = LavaViscosity.WATER),
                physics = LavaPhysics(forces = LavaPhysicsConfig(softRepulsion = 100f)),
                hasParticles = true
            )
            val expected = """
                LavaLamp(
                    modifier = Modifier.fillMaxSize(),
                    blobCount = 12,
                    speed = 0.7f,
                    mode = LavaMode.Vector(LavaLampStyle.VOLCANIC),
                    appearance = LavaAppearance(
                        viscosity = LavaViscosity.WATER
                    ),
                    physics = LavaPhysics(
                        forces = LavaPhysicsConfig(
                            softRepulsion = 100f
                        )
                    ),
                    particles = LavaParticles()
                )
            """.trimIndent()
            assertEquals(expected, settings.toKotlin())
        } finally {
            Locale.setDefault(previous)
        }
    }
}
