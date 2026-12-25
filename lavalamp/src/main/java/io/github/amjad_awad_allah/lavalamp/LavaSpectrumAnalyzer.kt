package io.github.amjad_awad_allah.lavalamp

import kotlin.math.abs

/**
 * Splits PCM samples into three rough bands with first-order IIR filters and smooths them over time.
 * Holds the filter state of a single recording session and is not thread-safe.
 */
internal class LavaSpectrumAnalyzer {
    var bass = 0f
        private set
    var mids = 0f
        private set
    var highs = 0f
        private set
    var overall = 0f
        private set

    private var lowPass = 0f
    private var bandPass = 0f
    private var highPass = 0f
    private var previousSample = 0f

    fun analyze(buffer: ShortArray, size: Int) {
        if (size <= 0) return
        var totalBass = 0f
        var totalMids = 0f
        var totalHighs = 0f
        var totalAbs = 0f

        for (i in 0 until size) {
            val sample = buffer[i].toFloat() / 32768f
            totalAbs += abs(sample)

            lowPass = lowPass * (1f - BASS_ALPHA) + sample * BASS_ALPHA
            totalBass += abs(lowPass)

            // What remains above the bass band, with its highest frequencies smoothed away
            bandPass = bandPass * (1f - MIDS_ALPHA) + (sample - lowPass) * MIDS_ALPHA
            totalMids += abs(bandPass)

            highPass = HIGHS_ALPHA * (highPass + sample - previousSample)
            previousSample = sample
            totalHighs += abs(highPass)
        }

        bass = smooth(bass, totalBass / size * 12f)
        mids = smooth(mids, totalMids / size * 12f)
        highs = smooth(highs, totalHighs / size * 15f)
        overall = smooth(overall, totalAbs / size * 6f)
    }

    private fun smooth(previous: Float, amplified: Float): Float =
        previous * (1f - SMOOTHING) + amplified.coerceIn(0f, 1f) * SMOOTHING

    // Approximate cutoff frequencies at the 44.1 kHz sample rate used by LavaAudioProcessor
    private companion object {
        const val BASS_ALPHA = 0.05f // Low-pass, ~350 Hz
        const val MIDS_ALPHA = 0.35f // Upper edge, ~3 kHz
        const val HIGHS_ALPHA = 0.45f // High-pass, ~8.6 kHz
        const val SMOOTHING = 0.18f
    }
}
