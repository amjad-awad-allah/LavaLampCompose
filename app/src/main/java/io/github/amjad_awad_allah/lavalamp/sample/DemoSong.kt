package io.github.amjad_awad_allah.lavalamp.sample

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/** Songs that are synthesized on the device, so that the sample needs neither files nor licenses for its music. */
enum class DemoSong(val title: String, val artist: String, val beatsPerMinute: Int, internal val chords: List<Chord>) {
    NEON_TIDE("Neon Tide", "The Violet Hours", 112, listOf(minor(57), major(53), major(60), major(55))),
    EMBER_ROAD("Ember Road", "Slow Lanterns", 84, listOf(major(50), minor(59), major(55), major(57))),
    GLACIER("Glacier", "North of Here", 98, listOf(minor(52), major(60), major(55), major(50)))
}

/** The MIDI notes of a chord, starting with its root. */
internal class Chord(val notes: List<Int>)

private fun minor(root: Int) = Chord(listOf(root, root + 3, root + 7, root + 12))
private fun major(root: Int) = Chord(listOf(root, root + 4, root + 7, root + 12))

/**
 * Mono sound that can be repeated without a gap, and how loud its bass, mids, and highs are over time.
 *
 * @param levels Three values from 0 to 1 for each step of [LEVEL_STEP_SECONDS].
 */
class SongLoop(val samples: ShortArray, private val levels: FloatArray) {
    val seconds: Float get() = samples.size / SAMPLE_RATE.toFloat()
    private val steps = levels.size / 3

    /** Bass, mids, and highs at [atSeconds] after the start. */
    fun levelsAt(atSeconds: Float): List<Float> {
        val step = (atSeconds / LEVEL_STEP_SECONDS).toInt().mod(steps)
        return listOf(levels[step * 3], levels[step * 3 + 1], levels[step * 3 + 2])
    }

    companion object {
        const val SAMPLE_RATE = 22050
        const val LEVEL_STEP_SECONDS = 1f / 30f
    }
}

/** Plays every chord for one bar. Takes a moment, so call it off the main thread. */
fun DemoSong.render(): SongLoop {
    val rate = SongLoop.SAMPLE_RATE
    val half = rate * 30 / beatsPerMinute // Samples in half a beat
    val halvesPerChord = 8
    val size = half * halvesPerChord * chords.size
    val bass = FloatArray(size)
    val mids = FloatArray(size)
    val highs = FloatArray(size)
    val random = Random(ordinal)

    for (index in 0 until halvesPerChord * chords.size) {
        val start = index * half
        val notes = chords[index / halvesPerChord].notes
        if (index % 2 == 0) bass.addKick(start)
        bass.addNote(start, notes[0] - 24, seconds = 0.35f, volume = if (index % 2 == 0) 0.35f else 0.6f)
        mids.addNote(start, notes[ARPEGGIO[index % ARPEGGIO.size]] + 12, seconds = 0.6f, volume = 0.4f)
        if (index % 8 == 0) for (note in notes) mids.addNote(start, note, seconds = 2.4f, volume = 0.22f)
        highs.addNoise(start, random, seconds = if (index % 4 == 2) 0.16f else 0.04f, volume = if (index % 2 == 0) 0.25f else 0.5f)
    }

    val samples = ShortArray(size) { i ->
        (tanh(bass[i] * 0.8f + mids[i] * 0.6f + highs[i] * 0.35f) * 0.8f * Short.MAX_VALUE).toInt().toShort()
    }
    val stems = listOf(bass, mids, highs).map(::loudness)
    return SongLoop(samples, FloatArray(stems[0].size * 3) { stems[it % 3][it / 3] })
}

private val ARPEGGIO = intArrayOf(0, 2, 1, 3, 2, 1, 3, 2)

/** Calls [wave] with the seconds since [start]. What rings on past the end continues at the beginning of the loop. */
private inline fun FloatArray.add(start: Int, seconds: Float, wave: (Float) -> Float) {
    for (i in 0 until (seconds * SongLoop.SAMPLE_RATE).toInt()) {
        this[(start + i) % size] += wave(i / SongLoop.SAMPLE_RATE.toFloat())
    }
}

private fun FloatArray.addKick(start: Int) = add(start, seconds = 0.3f) { t ->
    // The pitch falls from 140 to 45 Hz
    val cycles = 45f * t + 95f / 30f * (1f - exp(-30f * t))
    sin(2f * PI.toFloat() * cycles) * exp(-12f * t)
}

private fun FloatArray.addNote(start: Int, midi: Int, seconds: Float, volume: Float) {
    val frequency = 440f * 2f.pow((midi - 69) / 12f)
    add(start, seconds) { t ->
        val phase = t * frequency % 1f
        val triangle = 4f * abs(phase - 0.5f) - 1f
        val attack = (t / 0.01f).coerceAtMost(1f)
        val release = ((seconds - t) / 0.03f).coerceAtMost(1f)
        triangle * attack * release * exp(-4f * t / seconds) * volume
    }
}

private fun FloatArray.addNoise(start: Int, random: Random, seconds: Float, volume: Float) {
    var last = 0f
    add(start, seconds) { t ->
        val noise = random.nextFloat() * 2f - 1f
        val high = (noise - last) / 2f // Removes the low part
        last = noise
        high * exp(-5f * t / seconds) * volume
    }
}

/** Loudness from 0 to 1 for each step, relative to the loudest one. */
private fun loudness(stem: FloatArray): FloatArray {
    val window = (SongLoop.SAMPLE_RATE * SongLoop.LEVEL_STEP_SECONDS).toInt()
    val levels = FloatArray(stem.size / window) { step ->
        var sum = 0f
        for (i in step * window until (step + 1) * window) sum += stem[i] * stem[i]
        sqrt(sum / window)
    }
    val loudest = levels.max().coerceAtLeast(1e-6f)
    return FloatArray(levels.size) { levels[it] / loudest }
}
