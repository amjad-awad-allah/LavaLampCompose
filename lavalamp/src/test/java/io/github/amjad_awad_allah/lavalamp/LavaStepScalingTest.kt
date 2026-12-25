package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Test

class LavaStepScalingTest {

    private fun velocityAfterOneSecond(fps: Int, damping: Float, force: Float): Float {
        val stepScale = 60f / fps
        val stepDamping = LavaPhysicsMath.scaleDamping(damping, stepScale)
        val stepWeight = LavaPhysicsMath.scaleForceWeight(0.05f, damping, stepScale)
        var velocity = 200f
        repeat(fps) { velocity = LavaPhysicsMath.integrateVelocity(velocity, force, stepDamping, stepWeight) }
        return velocity
    }

    @Test
    fun velocityDoesNotDependOnTheFrameRate() {
        for (damping in listOf(0.5f, 0.95f, 0.99f, 1f)) {
            val reference = velocityAfterOneSecond(60, damping, -110f)
            for (fps in listOf(15, 30, 90, 120)) {
                assertEquals("damping=$damping fps=$fps", reference, velocityAfterOneSecond(fps, damping, -110f), 0.1f)
            }
        }
    }

    @Test
    fun theReferenceStepKeepsTheConfiguredValues() {
        assertEquals(0.95f, LavaPhysicsMath.scaleDamping(0.95f, 1f), 0.00001f)
        assertEquals(0.05f, LavaPhysicsMath.scaleForceWeight(0.05f, 0.95f, 1f), 0.00001f)
        assertEquals(0.05f, LavaPhysicsMath.scaleForceWeight(0.05f, 0f, 1f), 0.00001f)
    }

    @Test
    fun blobsWiderThanTheGlassRestInTheMiddle() {
        assertEquals(50f, LavaPhysicsMath.clampBetweenWalls(20f, min = 60f, max = 40f), 0f)
        assertEquals(50f, LavaPhysicsMath.clampBetweenWalls(90f, min = 60f, max = 40f), 0f)
        assertEquals(40f, LavaPhysicsMath.clampBetweenWalls(20f, min = 40f, max = 60f), 0f)
        assertEquals(45f, LavaPhysicsMath.clampBetweenWalls(45f, min = 40f, max = 60f), 0f)
    }

    @Test
    fun peakBandIgnoresMissingAudio() {
        assertEquals(0f, LavaPhysicsMath.peakBand(emptyList()), 0f)
        assertEquals(0.7f, LavaPhysicsMath.peakBand(listOf(0.2f, 0.7f, 0.1f)), 0f)
        assertEquals(1f, LavaPhysicsMath.peakBand(listOf(3f)), 0f)
    }
}
