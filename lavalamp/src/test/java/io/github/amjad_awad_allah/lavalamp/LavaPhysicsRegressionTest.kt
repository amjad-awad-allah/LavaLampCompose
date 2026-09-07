package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Regression protection test suite for LavaLamp mathematical and physics behavior.
 * Protects numerical formulas, constants, boundary conditions, and geometric models against regression.
 */
class LavaPhysicsRegressionTest {

    private val floatTolerance = 0.0001f

    // ------------------------------------------------------------------------
    // 1. Vector Calculations & Velocity Clamping
    // ------------------------------------------------------------------------

    @Test
    fun testVelocityIntegrationWithDampingAndAcceleration() {
        val currentVx = 10f
        val inputForceX = 50f
        val damping = 0.95f
        val smoothingWeight = 0.05f

        // newVx = currentVx * damping + inputForceX * smoothingWeight
        // 10 * 0.95 + 50 * 0.05 = 9.5 + 2.5 = 12.0
        val integratedVx = LavaPhysicsMath.integrateVelocity(currentVx, inputForceX, damping, smoothingWeight)
        assertEquals(12.0f, integratedVx, floatTolerance)
    }

    @Test
    fun testSpeedClampingPreservesDirectionWhenExceedingMaxSpeed() {
        val maxSpeed = 380f
        // Vector with length = 500 (exceeds maxSpeed of 380)
        val vx = 300f
        val vy = 400f
        val initialSpeed = hypot(vx, vy)
        assertEquals(500f, initialSpeed, floatTolerance)

        val (clampedVx, clampedVy) = LavaPhysicsMath.clampSpeed(vx, vy, maxSpeed)
        val resultingSpeed = hypot(clampedVx, clampedVy)

        // Speed must equal exactly maxSpeed
        assertEquals(maxSpeed, resultingSpeed, 0.01f)
        // Direction must remain preserved (vx/vy ratio must remain identical)
        assertEquals(vx / vy, clampedVx / clampedVy, floatTolerance)
        // Scaled coordinates: 300 * (380 / 500) = 228.0, 400 * (380 / 500) = 304.0
        assertEquals(228.0f, clampedVx, 0.01f)
        assertEquals(304.0f, clampedVy, 0.01f)
    }

    @Test
    fun testSpeedClampingLeavesSubMaxSpeedUnmodified() {
        val vx = 100f
        val vy = 150f
        val (clampedVx, clampedVy) = LavaPhysicsMath.clampSpeed(vx, vy, 380f)
        assertEquals(vx, clampedVx, floatTolerance)
        assertEquals(vy, clampedVy, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 2. Quadratic SPH Soft Repulsion & Cohesion Forces
    // ------------------------------------------------------------------------

    @Test
    fun testSphRepulsionCalculatesExactQuadraticForceWhenOverlapping() {
        val radiusI = 50f
        val radiusJ = 50f
        val minDist = radiusI + radiusJ // 100f
        val softRepulsion = 120f

        // Blobs separated along X by 60f (distance = 60f < minDist 100f)
        val dx = 60f
        val dy = 0f
        val dist = 60f

        // overlapRatio = (100 - 60) / 100 = 0.4
        // pushForce = overlapRatio * softRepulsion * 4f = 0.4 * 120 * 4 = 192.0
        // fx = (dx / dist) * pushForce = (60 / 60) * 192 = 192.0
        val (fx, fy) = LavaPhysicsMath.calculateSphRepulsionForce(dx, dy, dist, minDist, softRepulsion)
        assertEquals(192.0f, fx, floatTolerance)
        assertEquals(0.0f, fy, floatTolerance)
    }

    @Test
    fun testSphRepulsionReturnsZeroWhenDistanceEqualsOrExceedsMinDist() {
        val minDist = 100f
        val softRepulsion = 120f

        // Exactly at contact radius
        val (fxAtBoundary, fyAtBoundary) = LavaPhysicsMath.calculateSphRepulsionForce(100f, 0f, 100f, minDist, softRepulsion)
        assertEquals(0f, fxAtBoundary, floatTolerance)
        assertEquals(0f, fyAtBoundary, floatTolerance)

        // Outside contact radius
        val (fxOutside, fyOutside) = LavaPhysicsMath.calculateSphRepulsionForce(150f, 0f, 150f, minDist, softRepulsion)
        assertEquals(0f, fxOutside, floatTolerance)
        assertEquals(0f, fyOutside, floatTolerance)
    }

    @Test
    fun testSphCohesionAttractionWithinInteractionRadius() {
        val minDist = 100f
        val interactionRadius = minDist * 1.6f // 160f
        val dist = 130f // Midway in cohesion zone: gap = 30f, maxGap = 60f
        val dx = 130f
        val dy = 0f

        // gap = 130 - 100 = 30f
        // maxGap = 160 - 100 = 60f
        // pullFactor = 1 - (30 / 60) = 0.5f
        // pullForce = 0.5 * 350f = 175.0f
        val (fx, fy) = LavaPhysicsMath.calculateSphCohesionForce(dx, dy, dist, minDist, interactionRadius)
        assertEquals(175.0f, fx, floatTolerance)
        assertEquals(0.0f, fy, floatTolerance)
    }

    @Test
    fun testSphCohesionReturnsZeroOutsideInteractionRadius() {
        val minDist = 100f
        val interactionRadius = 160f
        val (fx, fy) = LavaPhysicsMath.calculateSphCohesionForce(165f, 0f, 165f, minDist, interactionRadius)
        assertEquals(0f, fx, floatTolerance)
        assertEquals(0f, fy, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 3. Tapered Bottle Container Geometry
    // ------------------------------------------------------------------------

    @Test
    fun testTaperedBottleWidthProgressiveGeometry() {
        val lampWidth = 400f
        val lampHeight = 800f
        val glassTop = 100f

        // 1. Top of bottle: relativeHeightProgress = 0.0 -> activeWidth = 400 * 0.6 = 240.0
        val widthAtTop = LavaPhysicsMath.calculateActiveGlassWidth(
            y = glassTop,
            glassTop = glassTop,
            lampHeight = lampHeight,
            lampWidth = lampWidth
        )
        assertEquals(240.0f, widthAtTop, floatTolerance)

        // 2. Midpoint of bottle: relativeHeightProgress = 0.5 -> activeWidth = 400 * (0.6 + 0.2) = 320.0
        val widthAtMid = LavaPhysicsMath.calculateActiveGlassWidth(
            y = glassTop + lampHeight * 0.5f,
            glassTop = glassTop,
            lampHeight = lampHeight,
            lampWidth = lampWidth
        )
        assertEquals(320.0f, widthAtMid, floatTolerance)

        // 3. Bottom of bottle: relativeHeightProgress = 1.0 -> activeWidth = 400 * (0.6 + 0.4) = 400.0
        val widthAtBottom = LavaPhysicsMath.calculateActiveGlassWidth(
            y = glassTop + lampHeight,
            glassTop = glassTop,
            lampHeight = lampHeight,
            lampWidth = lampWidth
        )
        assertEquals(400.0f, widthAtBottom, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 4. AABB Obstacle Collision Response (0.5 Velocity Damping)
    // ------------------------------------------------------------------------

    @Test
    fun testAabbObstacleCollisionEjectionToLeftEdgeWithHalfDamping() {
        // Rectangle from (100, 100) to (300, 300)
        // Blob center at (110, 200) -> closest to left edge (dl = 10, dr = 190, dt = 100, db = 100)
        val radius = 20f
        val initialVx = 40f
        val initialVy = 10f

        val result = LavaPhysicsMath.resolveAabbInsideCollision(
            x = 110f,
            y = 200f,
            vx = initialVx,
            vy = initialVy,
            radius = radius,
            rectLeft = 100f,
            rectTop = 100f,
            rectRight = 300f,
            rectBottom = 300f
        )

        // Ejected to left: x = rectLeft - radius = 100 - 20 = 80
        assertEquals(80.0f, result.x, floatTolerance)
        assertEquals(200.0f, result.y, floatTolerance)
        // Reflected with 0.5 damping factor: vx = -abs(initialVx) * 0.5 = -20.0
        assertEquals(-20.0f, result.vx, floatTolerance)
        // Tangential velocity preserved
        assertEquals(initialVy, result.vy, floatTolerance)
    }

    @Test
    fun testAabbObstacleCollisionEjectionToBottomEdgeWithHalfDamping() {
        // Rectangle from (100, 100) to (300, 300)
        // Blob center at (200, 290) -> closest to bottom edge (db = 10)
        val radius = 25f
        val initialVx = -15f
        val initialVy = -60f

        val result = LavaPhysicsMath.resolveAabbInsideCollision(
            x = 200f,
            y = 290f,
            vx = initialVx,
            vy = initialVy,
            radius = radius,
            rectLeft = 100f,
            rectTop = 100f,
            rectRight = 300f,
            rectBottom = 300f
        )

        // Ejected to bottom: y = rectBottom + radius = 300 + 25 = 325
        assertEquals(200.0f, result.x, floatTolerance)
        assertEquals(325.0f, result.y, floatTolerance)
        // Reflected with 0.5 damping factor: vy = abs(initialVy) * 0.5 = 30.0
        assertEquals(30.0f, result.vy, floatTolerance)
        assertEquals(initialVx, result.vx, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 5. Hooke-Style Restoration for Fluid Images
    // ------------------------------------------------------------------------

    @Test
    fun testHookeSpringRestorationForcePullsTowardOriginalCoordinate() {
        val originalX = 150f
        val originalY = 200f
        val currentX = 100f // Displaced left by 50f
        val currentY = 250f // Displaced down by 50f
        val restorationStrength = 0.05f

        // rx = originalX - currentX = 150 - 100 = 50f
        // ry = originalY - currentY = 200 - 250 = -50f
        // fx = rx * restorationStrength * 160f = 50 * 0.05 * 160 = 400.0
        // fy = ry * restorationStrength * 160f = -50 * 0.05 * 160 = -400.0
        val (fx, fy) = LavaPhysicsMath.calculateSpringRestorationForce(
            currentX = currentX,
            currentY = currentY,
            originalX = originalX,
            originalY = originalY,
            restorationStrength = restorationStrength
        )

        assertEquals(400.0f, fx, floatTolerance)
        assertEquals(-400.0f, fy, floatTolerance)
    }

    @Test
    fun testHookeSpringRestorationIsZeroAtRestPosition() {
        val (fx, fy) = LavaPhysicsMath.calculateSpringRestorationForce(
            currentX = 100f,
            currentY = 100f,
            originalX = 100f,
            originalY = 100f,
            restorationStrength = 0.05f
        )
        assertEquals(0.0f, fx, floatTolerance)
        assertEquals(0.0f, fy, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 6. Circular Hue Interpolation & Phase Unwrapping
    // ------------------------------------------------------------------------

    @Test
    fun testHueInterpolationStandardForward() {
        // Standard angle interpolation: halfway between 100° and 140° is 120°
        val interpolated = LavaPhysicsMath.interpolateHue(100f, 140f, 0.5f)
        assertEquals(120.0f, interpolated, floatTolerance)
    }

    @Test
    fun testHueInterpolationUnwrapsAcrossZeroDegreeBoundaryForward() {
        // From 350° (red) to 10° (red-orange) across the 0° boundary.
        // Direct difference = 10 - 350 = -340° < -180°, so unwrapped h2 = 10 + 360 = 370°
        // Halfway point: 350 + (370 - 350) * 0.5 = 360° = 0°
        val halfway = LavaPhysicsMath.interpolateHue(350f, 10f, 0.5f)
        assertEquals(0.0f, halfway, floatTolerance)

        // Quarterway point: 350 + 20 * 0.25 = 355°
        val quarterway = LavaPhysicsMath.interpolateHue(350f, 10f, 0.25f)
        assertEquals(355.0f, quarterway, floatTolerance)

        // Three-quarter point: 350 + 20 * 0.75 = 365° = 5°
        val threeQuarterway = LavaPhysicsMath.interpolateHue(350f, 10f, 0.75f)
        assertEquals(5.0f, threeQuarterway, floatTolerance)
    }

    @Test
    fun testHueInterpolationUnwrapsAcrossZeroDegreeBoundaryBackward() {
        // From 10° to 350° backward across 0°.
        // Direct diff = 350 - 10 = 340° > 180°, so unwrapped h1 = 10 + 360 = 370°
        // Halfway point: 370 + (350 - 370) * 0.5 = 360° = 0°
        val halfway = LavaPhysicsMath.interpolateHue(10f, 350f, 0.5f)
        assertEquals(0.0f, halfway, floatTolerance)
    }

    // ------------------------------------------------------------------------
    // 7. Configuration Models & Preset Palettes Integrity
    // ------------------------------------------------------------------------

    @Test
    fun testAllPresetStylesHaveValidColorPalettes() {
        for (style in LavaLampStyle.values()) {
            assertTrue("Style ${style.name} must have at least 3 distinct colors", style.colors.size >= 3)
            // Color values must be valid
            for (color in style.colors) {
                assertTrue("Alpha must be 1.0f", color.alpha == 1.0f)
            }
        }
    }

    @Test
    fun testDefaultPhysicsConfigPreservesEstablishedConstants() {
        val config = LavaPhysicsConfig()
        assertEquals(0.95f, config.damping, floatTolerance)
        assertEquals(120f, config.softRepulsion, floatTolerance)
        assertEquals(0.05f, config.smoothingWeight, floatTolerance)
        assertEquals(1.0f, config.touchInfluence, floatTolerance)
        assertEquals(1.0f, config.shakeInfluence, floatTolerance)
    }

    @Test
    fun testDefaultShaderConfigPreservesEstablishedConstants() {
        val config = LavaShaderConfig()
        assertTrue(config.enabled)
        assertEquals(12f, config.refractionStrength, floatTolerance)
        assertEquals(0.75f, config.specularIntensity, floatTolerance)
        assertEquals(25f, config.specularPower, floatTolerance)
        assertEquals(0.5f, config.lightDirectionX, floatTolerance)
        assertEquals(-0.5f, config.lightDirectionY, floatTolerance)
    }
}
