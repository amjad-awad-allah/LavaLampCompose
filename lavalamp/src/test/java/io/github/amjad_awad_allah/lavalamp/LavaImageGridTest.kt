package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaImageGridTest {

    @Test
    fun everyCountCoversTheImageExactlyOnce() {
        for (count in 1..150) {
            val grid = LavaImageGrid(count)
            val cells = (0 until count).map { grid.rowOf(it) to grid.columnOf(it) }
            assertEquals("count=$count has overlapping cells", count, cells.toSet().size)
            for (row in 0 until grid.rows) {
                val columns = cells.filter { it.first == row }.map { it.second }.sorted()
                assertTrue("count=$count row=$row is empty", columns.isNotEmpty())
                assertEquals("count=$count row=$row", (0 until grid.columnsIn(row)).toList(), columns)
            }
        }
    }

    @Test
    fun completeGridsStayRegular() {
        val grid = LavaImageGrid(36)
        assertEquals(6, grid.rows)
        assertTrue((0 until 6).all { grid.columnsIn(it) == 6 })
        assertEquals(1, grid.rowOf(7))
        assertEquals(1, grid.columnOf(7))
    }

    @Test
    fun anEmptySimulationIsAccepted() {
        assertEquals(1, LavaImageGrid(0).rows)
    }
}
