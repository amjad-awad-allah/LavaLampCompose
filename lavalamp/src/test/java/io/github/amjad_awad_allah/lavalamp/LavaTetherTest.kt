package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaTetherTest {
    private fun parent(radius: Float = 80f) = LavaBlob(color = Color.Red, baseRadius = radius, x = 500f, y = 500f)

    private fun pair(radius: Float, distance: Float): Pair<MutableList<LavaBlob>, LavaBlob> {
        val parent = parent(radius)
        val daughter = LavaTether.spawnDaughter(parent, Offset(500f + distance, 500f), Offset.Zero, 1f)
        return mutableListOf(parent, daughter) to daughter
    }

    private fun step(blobs: MutableList<LavaBlob>, touching: Boolean, velocity: Offset = Offset.Zero) =
        LavaTether.step(blobs, touching, velocity, touchInfluence = 1f)

    @Test
    fun releasingATapNeverShrinksTheParent() {
        // Both close to the center and near the merge threshold, in either list order
        for (distance in listOf(0f, 10f, 30f, 50f)) {
            for (reversed in listOf(false, true)) {
                val (blobs, _) = pair(80f, distance)
                val parent = blobs[0]
                if (reversed) blobs.reverse()
                step(blobs, touching = false)
                assertEquals("distance=$distance", 1, blobs.size)
                assertSame(parent, blobs[0])
                assertEquals(80f, parent.baseRadius, 0f)
                assertEquals(-1, parent.connectedBlobId)
            }
        }
    }

    @Test
    fun neckHoldsUpToTheDocumentedPinchOffDistance() {
        val (blobs, daughter) = pair(80f, 80f * 2.29f)
        assertFalse(step(blobs, touching = true))
        assertEquals(daughter.id, blobs[0].connectedBlobId)
    }

    @Test
    fun pinchOffFlingsTheDaughterAndFreesIt() {
        val (blobs, daughter) = pair(80f, 80f * 2.31f)
        val parent = blobs[0]
        assertTrue(step(blobs, touching = true, velocity = Offset(1000f, 0f)))

        assertEquals(700f, daughter.vx, 0.001f)
        assertFalse(daughter.isAttachedToFinger)
        assertFalse(daughter.isDaughter)
        assertEquals(-1, daughter.connectedBlobId)
        assertEquals(-1, parent.connectedBlobId)
        assertTrue("The parent must not receive the fling", parent.vx < 700f)
        assertEquals(2, blobs.size)
    }

    @Test
    fun pinchOffConservesTheAmountOfLiquid() {
        val (blobs, _) = pair(80f, 400f)
        step(blobs, touching = true)
        assertEquals(80f * 80f, blobs.sumOf { (it.baseRadius * it.baseRadius).toDouble() }.toFloat(), 1f)
    }

    @Test
    fun smallBlobsStretchButDoNotDivideFurther() {
        val (blobs, daughter) = pair(LavaTether.MIN_SPLITTABLE_RADIUS, 1000f)
        assertFalse(step(blobs, touching = true))
        assertEquals(daughter.id, blobs[0].connectedBlobId)
    }

    @Test
    fun losingThePartnerFreesTheRemainingBlob() {
        for (survivorIndex in 0..1) {
            val (blobs, _) = pair(80f, 50f)
            val survivor = blobs[survivorIndex]
            val remaining = mutableListOf(survivor)
            step(remaining, touching = true)
            assertEquals(-1, survivor.connectedBlobId)
            assertFalse(survivor.isDaughter)
        }
    }

    @Test
    fun springPullsBothEndsTogetherWithEqualForce() {
        val (blobs, daughter) = pair(80f, 100f)
        step(blobs, touching = true)
        assertTrue(blobs[0].vx > 0f)
        assertEquals(-blobs[0].vx, daughter.vx, 0.001f)
    }
}
