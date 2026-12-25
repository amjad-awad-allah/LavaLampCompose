package io.github.amjad_awad_allah.lavalamp.sample

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DemoSongTest {
    @Test
    fun `songs are audible and their levels stay between 0 and 1`() {
        for (song in DemoSong.entries) {
            val loop = song.render()
            assertTrue("$song is silent", loop.samples.maxOf { abs(it.toInt()) } > 10_000)

            val steps = (loop.seconds / SongLoop.LEVEL_STEP_SECONDS).toInt()
            val levels = List(steps) { loop.levelsAt(it * SongLoop.LEVEL_STEP_SECONDS) }
            for (band in 0..2) {
                assertTrue("$song leaves the range", levels.all { it[band] in 0f..1f })
                assertTrue("band $band of $song does not move", levels.maxOf { it[band] } - levels.minOf { it[band] } > 0.5f)
            }
        }
    }

    @Test
    fun `levels repeat with the loop`() {
        val loop = DemoSong.NEON_TIDE.render()
        assertEquals(loop.levelsAt(0f), loop.levelsAt(loop.seconds + 0.01f))
    }
}
