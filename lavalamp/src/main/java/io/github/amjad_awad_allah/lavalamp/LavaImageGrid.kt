package io.github.amjad_awad_allah.lavalamp

import kotlin.math.sqrt

/**
 * Splits a rectangle into exactly [count] cells that cover it completely.
 *
 * When [count] does not fill a regular grid, some rows get fewer (wider) cells instead of leaving holes.
 */
internal class LavaImageGrid(val count: Int) {
    private val columns = sqrt(count.toDouble()).toInt().coerceAtLeast(1)
    val rows = ((count + columns - 1) / columns).coerceAtLeast(1)
    private val cellsPerRow = count / rows
    private val widerRows = count % rows // The first rows that hold one additional cell

    fun rowOf(index: Int): Int {
        val inWiderRows = widerRows * (cellsPerRow + 1)
        return if (index < inWiderRows) index / (cellsPerRow + 1)
        else widerRows + (index - inWiderRows) / cellsPerRow
    }

    fun columnsIn(row: Int): Int = if (row < widerRows) cellsPerRow + 1 else cellsPerRow

    fun columnOf(index: Int): Int {
        val row = rowOf(index)
        val firstIndex = row * cellsPerRow + minOf(row, widerRows)
        return index - firstIndex
    }
}
