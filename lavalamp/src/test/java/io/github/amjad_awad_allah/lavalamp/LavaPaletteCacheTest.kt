package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class LavaPaletteCacheTest {
    @Test
    fun samePaletteIsComputedOnce() {
        val first = LavaCardDefaults.colors(listOf(Color.Red, Color.Blue))
        assertSame(first, LavaCardDefaults.colors(listOf(Color.Red, Color.Blue)))
        assertNotEquals(first, LavaCardDefaults.colors(listOf(Color.Red, Color.Blue), content = Color.Black))
        assertNotEquals(first, LavaCardDefaults.colors(listOf(Color.Blue, Color.Red)))
    }

    @Test
    fun changingTheListLaterDoesNotSpoilTheResult() {
        val palette = mutableListOf(Color.Red, Color.Blue)
        val before = LavaButtonDefaults.colors(palette)
        palette[0] = Color.Green
        assertNotEquals(before, LavaButtonDefaults.colors(palette))
        assertSame(before, LavaButtonDefaults.colors(listOf(Color.Red, Color.Blue)))
    }

    @Test
    fun onlyRecentPalettesAreKept() {
        var computed = 0
        val cache = LavaPaletteCache<Int>()
        for (i in 0..100) cache.getOrCompute(listOf(Color(i, 0, 0))) { ++computed }
        assertEquals(101, cache.getOrCompute(listOf(Color(100, 0, 0))) { ++computed })
        assertEquals(102, cache.getOrCompute(listOf(Color(0, 0, 0))) { ++computed })
    }
}
