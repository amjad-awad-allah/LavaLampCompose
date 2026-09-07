package com.example.lavalamp

/**
 * Pure mathematical equations and geometry calculations extracted from the LavaLamp physics engine.
 * Marked as internal to guarantee zero change to the public API surface while enabling direct unit testing.
 */
internal object LavaPhysicsMath {

    /**
     * Calculates the SPH volumetric overlap repulsion force vector between two liquid blobs.
     * When distance < minDist (where minDist = radiusI + radiusJ), returns the repulsive force vector (fx, fy).
     * Returns Pair(0f, 0f) if distance >= minDist or distance <= 0f.
     */
    fun calculateSphRepulsionForce(
        dx: Float,
        dy: Float,
        dist: Float,
        minDist: Float,
        softRepulsion: Float
    ): Pair<Float, Float> {
        if (dist >= minDist || dist <= 0f) return Pair(0f, 0f)
        val overlapRatio = (minDist - dist) / minDist
        val pushForce = overlapRatio * softRepulsion * 4f
        val fx = (dx / dist) * pushForce
        val fy = (dy / dist) * pushForce
        return Pair(fx, fy)
    }

    /**
     * Calculates the SPH surface tension / cohesion attraction force vector between two liquid blobs.
     * Operates when minDist <= dist < interactionRadius (where interactionRadius = minDist * 1.6f).
     */
    fun calculateSphCohesionForce(
        dx: Float,
        dy: Float,
        dist: Float,
        minDist: Float,
        interactionRadius: Float
    ): Pair<Float, Float> {
        if (dist < minDist || dist >= interactionRadius || dist <= 0f) return Pair(0f, 0f)
        val gap = dist - minDist
        val maxGap = interactionRadius - minDist
        if (maxGap <= 0f) return Pair(0f, 0f)
        val pullFactor = 1f - (gap / maxGap)
        val pullForce = pullFactor * 350f
        val fx = (dx / dist) * pullForce
        val fy = (dy / dist) * pullForce
        return Pair(fx, fy)
    }

    /**
     * Calculates Hooke's spring restoration force vector for fluid images.
     * Restores a displaced blob towards its original rest coordinate (originalX, originalY).
     */
    fun calculateSpringRestorationForce(
        currentX: Float,
        currentY: Float,
        originalX: Float,
        originalY: Float,
        restorationStrength: Float
    ): Pair<Float, Float> {
        val rx = originalX - currentX
        val ry = originalY - currentY
        val fx = rx * restorationStrength * 160f
        val fy = ry * restorationStrength * 160f
        return Pair(fx, fy)
    }

    /**
     * Clamps velocity to maxSpeed (380f) preserving direction vector.
     */
    fun clampSpeed(vx: Float, vy: Float, maxSpeed: Float = 380f): Pair<Float, Float> {
        val currentSpeed = kotlin.math.hypot(vx, vy)
        return if (currentSpeed > maxSpeed && currentSpeed > 0f) {
            Pair((vx / currentSpeed) * maxSpeed, (vy / currentSpeed) * maxSpeed)
        } else {
            Pair(vx, vy)
        }
    }

    /**
     * Calculates the active tapered glass width for a given vertical coordinate inside the bottle.
     * Geometry taper: 60% width at top (progress 0), 100% width at bottom (progress 1).
     */
    fun calculateActiveGlassWidth(
        y: Float,
        glassTop: Float,
        lampHeight: Float,
        lampWidth: Float
    ): Float {
        val relativeHeightProgress = (y - glassTop) / lampHeight
        return lampWidth * (0.6f + relativeHeightProgress * 0.4f)
    }

    /**
     * Calculates AABB obstacle ejection and velocity reflection when a blob center is inside a rectangle.
     * Finds closest edge among (left, right, top, bottom), ejects position by radius,
     * and reflects normal velocity with 0.5 damping factor.
     */
    data class ObstacleEjectionResult(
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float
    )

    fun resolveAabbInsideCollision(
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float
    ): ObstacleEjectionResult {
        val dl = x - rectLeft
        val dr = rectRight - x
        val dt = y - rectTop
        val db = rectBottom - y
        val minDistance = minOf(dl, dr, dt, db)
        return when (minDistance) {
            dl -> ObstacleEjectionResult(
                x = rectLeft - radius,
                y = y,
                vx = -kotlin.math.abs(vx) * 0.5f,
                vy = vy
            )
            dr -> ObstacleEjectionResult(
                x = rectRight + radius,
                y = y,
                vx = kotlin.math.abs(vx) * 0.5f,
                vy = vy
            )
            dt -> ObstacleEjectionResult(
                x = x,
                y = rectTop - radius,
                vx = vx,
                vy = -kotlin.math.abs(vy) * 0.5f
            )
            else -> ObstacleEjectionResult(
                x = x,
                y = rectBottom + radius,
                vx = vx,
                vy = kotlin.math.abs(vy) * 0.5f
            )
        }
    }

    /**
     * Unwraps and interpolates circular hue angles in degrees [0..360) for HSV color lerping.
     * Prevents rainbow sweeping across the entire circle when crossing the 0°/360° boundary.
     */
    fun interpolateHue(hue1: Float, hue2: Float, fraction: Float): Float {
        var h1 = hue1
        var h2 = hue2
        val diff = h2 - h1
        if (diff > 180f) {
            h1 += 360f
        } else if (diff < -180f) {
            h2 += 360f
        }
        return ((h1 + (h2 - h1) * fraction) % 360f + 360f) % 360f
    }

    /**
     * Integrates velocity with damping and acceleration inputs.
     */
    fun integrateVelocity(
        currentVelocity: Float,
        inputForce: Float,
        damping: Float,
        smoothingWeight: Float
    ): Float {
        return currentVelocity * damping + inputForce * smoothingWeight
    }
}
