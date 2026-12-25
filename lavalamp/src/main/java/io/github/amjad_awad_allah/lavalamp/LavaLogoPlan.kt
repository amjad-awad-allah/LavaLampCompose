package io.github.amjad_awad_allah.lavalamp

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Circles that together have about the shape of a picture. All lengths are in widths or heights of the picture,
 * whichever is longer.
 *
 * @param aspect width of the picture divided by its height.
 */
internal data class LavaLogoPlan(val aspect: Float, val circles: List<Circle>) {
    /**
     * @param radius of the largest circle around this place that fits into the shape.
     * @param reach how far this circle has to grow for all circles to cover the whole shape.
     */
    data class Circle(val x: Float, val y: Float, val radius: Float, val reach: Float)

    /** Radius of blobs that all have the same size and together as much liquid as the shape. */
    val evenRadius: Float = if (circles.isEmpty()) 0f else sqrt(circles.sumOf { (it.radius * it.radius).toDouble() }.toFloat() / circles.size)

    companion object {
        /** Longer side of the grid that the shape is measured on. */
        const val GRID = 96

        /** Of a circle, that no other circle has its center in. */
        private const val OWN_PART = 0.8f

        /** Finds up to [count] circles, the largest first. [isInside] tells whether the shape covers a cell of the grid. */
        fun of(width: Int, height: Int, count: Int, isInside: (x: Int, y: Int) -> Boolean): LavaLogoPlan {
            val scale = 1f / max(width, height)
            val aspect = width / height.toFloat()
            val inside = BooleanArray(width * height) { isInside(it % width, it / width) }
            val depth = distancesToOutside(inside, width, height)
            val free = inside.copyOf()
            val centers = mutableListOf<Int>()
            while (centers.size < count) {
                // Where the most of the shape is not covered yet, and there as deep inside the shape as possible
                val room = distancesToOutside(free, width, height)
                val best = room.indices.maxByOrNull { if (room[it] == 0f) 0f else room[it] + depth[it] * 0.5f } ?: break
                if (room[best] == 0f) break
                centers += best
                val own = max(depth[best] * OWN_PART, 1f)
                forEachCellAround(best, own, width, height) { free[it] = false }
            }

            val reaches = FloatArray(centers.size)
            for (cell in inside.indices) {
                if (!inside[cell] || centers.isEmpty()) continue
                val nearest = centers.indices.minBy { distance(cell, centers[it], width) - depth[centers[it]] }
                reaches[nearest] = max(reaches[nearest], distance(cell, centers[nearest], width) + 1f)
            }
            return LavaLogoPlan(aspect, centers.mapIndexed { i, cell ->
                Circle((cell % width + 0.5f) * scale, (cell / width + 0.5f) * scale, depth[cell] * scale, reaches[i] * scale)
            })
        }

        private fun distance(a: Int, b: Int, width: Int): Float {
            val dx = (a % width - b % width).toFloat()
            val dy = (a / width - b / width).toFloat()
            return sqrt(dx * dx + dy * dy)
        }

        private inline fun forEachCellAround(cell: Int, radius: Float, width: Int, height: Int, action: (Int) -> Unit) {
            val reach = radius.toInt()
            for (y in max(0, cell / width - reach)..min(height - 1, cell / width + reach)) {
                for (x in max(0, cell % width - reach)..min(width - 1, cell % width + reach)) {
                    val other = y * width + x
                    if (distance(cell, other, width) <= radius) action(other)
                }
            }
        }

        /** Distance of every cell to the closest one that is not [inside]. Everything around the grid is outside. */
        private fun distancesToOutside(inside: BooleanArray, width: Int, height: Int): FloatArray {
            // Exact squared distances, first along the columns, then along the rows
            val columns = FloatArray(width * height)
            for (x in 0 until width) {
                var distance = 0
                for (y in 0 until height) {
                    distance = if (inside[y * width + x]) distance + 1 else 0
                    columns[y * width + x] = distance.toFloat()
                }
                distance = 0
                for (y in height - 1 downTo 0) {
                    distance = if (inside[y * width + x]) distance + 1 else 0
                    columns[y * width + x] = min(columns[y * width + x], distance.toFloat())
                }
            }
            return FloatArray(width * height) { cell ->
                val x = cell % width
                val row = cell - x
                var best = columns[cell] * columns[cell]
                var step = 1
                while (step * step < best) {
                    val left = if (x - step >= 0) columns[row + x - step] else 0f
                    val right = if (x + step < width) columns[row + x + step] else 0f
                    val side = min(left, right)
                    best = min(best, step * step + side * side)
                    step++
                }
                sqrt(best)
            }
        }
    }
}
