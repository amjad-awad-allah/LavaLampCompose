package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class LavaSpectrumAnalyzerTest {

    private fun analyzeTone(frequencyHz: Double): LavaSpectrumAnalyzer {
        val analyzer = LavaSpectrumAnalyzer()
        val tone = ShortArray(44100) { (sin(2 * PI * frequencyHz * it / 44100) * 2000).toInt().toShort() }
        tone.toList().chunked(1024).forEach { analyzer.analyze(it.toShortArray(), it.size) }
        return analyzer
    }

    @Test
    fun lowTonesDriveTheBassBand() {
        val result = analyzeTone(80.0)
        assertTrue(result.bass > result.mids && result.bass > result.highs)
    }

    @Test
    fun highTonesDriveTheHighsBand() {
        val result = analyzeTone(12_000.0)
        assertTrue(result.highs > result.mids && result.highs > result.bass)
    }

    @Test
    fun silenceAndEmptyReadsStayAtZero() {
        val analyzer = LavaSpectrumAnalyzer()
        analyzer.analyze(ShortArray(1024), 1024)
        analyzer.analyze(ShortArray(1024), 0)
        assertEquals(0f, analyzer.bass + analyzer.mids + analyzer.highs + analyzer.overall, 0f)
    }

    @Test
    fun bandsStayInRangeAtFullVolume() {
        val analyzer = LavaSpectrumAnalyzer()
        repeat(100) { analyzer.analyze(ShortArray(1024) { i -> if (i % 40 < 20) Short.MAX_VALUE else Short.MIN_VALUE }, 1024) }
        for (band in listOf(analyzer.bass, analyzer.mids, analyzer.highs, analyzer.overall)) assertTrue(band in 0f..1f)
    }
}
