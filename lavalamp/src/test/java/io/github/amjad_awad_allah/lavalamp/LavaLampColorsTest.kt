package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LavaLampColorsTest {
    @Test
    fun `equal colors are equal, so recomposition does not restart the fade`() {
        assertEquals(
            LavaLampColors(listOf(Color.Red, Color.Blue), Color.White),
            LavaLampColors(listOf(Color.Red, Color.Blue), Color.White, chamberBackdrop = Color.White)
        )
    }

    @Test
    fun `later changes to the passed list have no effect`() {
        val source = mutableListOf(Color.Red)
        val colors = LavaLampColors(source, Color.White)
        source.clear()
        assertEquals(listOf(Color.Red), colors.blobs)
    }

    @Test
    fun `an empty list is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { LavaLampColors(emptyList(), Color.White) }
    }

    @Test
    fun `presets keep their colors`() {
        val colors = LavaLampStyle.VOLCANIC.toColors()
        assertEquals(LavaLampStyle.VOLCANIC.colors, colors.blobs)
        assertEquals(LavaLampStyle.VOLCANIC.backgroundColor, colors.background)
        assertEquals(LavaLampStyle.VOLCANIC.chamberBackdrop, colors.chamberBackdrop)
    }
}
