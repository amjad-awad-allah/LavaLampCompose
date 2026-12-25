package io.github.amjad_awad_allah.lavalamp

import kotlin.math.sin

/**
 * Path of the liquid in a [LavaCard] as a plain function of time. x and y are fractions of the width and height.
 * Every blob swings around a place of its own, wide enough to reach its neighbors, so that they meet and part.
 */
internal object LavaCardMotion {
    const val BLOB_COUNT = 6

    fun x(index: Int, seconds: Float): Float =
        (index + 0.5f) / BLOB_COUNT + 0.13f * sin(seconds * (0.23f + 0.031f * index) + index * 2.4f) +
            0.05f * sin(seconds * 0.51f + index * 4.1f)

    fun y(index: Int, seconds: Float): Float =
        0.5f + 0.42f * sin(seconds * (0.31f + 0.027f * ((index * 5) % BLOB_COUNT)) + index * 1.7f) +
            0.08f * sin(seconds * 0.67f + index * 3.3f)

    /** Relative to the largest blob. */
    fun radius(index: Int): Float = if (index % 2 == 0) 1f else 0.76f
}
