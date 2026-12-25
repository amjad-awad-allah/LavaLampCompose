package io.github.amjad_awad_allah.lavalamp

import kotlin.math.pow

/**
 * Pure mathematical equations, velocity integration, and geometry calculations extracted from the LavaLamp physics engine.
 * Marked as internal to guarantee zero change to the public API surface while enabling direct unit testing
 * and zero-allocation high-performance execution on the rendering thread.
 */
internal object LavaPhysicsMath {

    /**
     * Calculates the SPH volumetric overlap repulsion scalar push force.
     * Formula: overlapRatio * softRepulsion * 4f, where overlapRatio = (minDist - dist) / minDist.
     * Returns 0f if dist >= minDist or dist <= 0f.
     */
    fun calculateSphRepulsionPushForce(
        dist: Float,
        minDist: Float,
        softRepulsion: Float
    ): Float {
        if (dist >= minDist || dist <= 0f) return 0f
        val overlapRatio = (minDist - dist) / minDist
        return overlapRatio * softRepulsion * 4f
    }

    /**
     * Calculates the SPH volumetric overlap repulsion force vector between two liquid blobs.
     */
    fun calculateSphRepulsionForce(
        dx: Float,
        dy: Float,
        dist: Float,
        minDist: Float,
        softRepulsion: Float
    ): Pair<Float, Float> {
        val pushForce = calculateSphRepulsionPushForce(dist, minDist, softRepulsion)
        if (pushForce == 0f || dist <= 0f) return Pair(0f, 0f)
        val fx = (dx / dist) * pushForce
        val fy = (dy / dist) * pushForce
        return Pair(fx, fy)
    }

    /**
     * Calculates the SPH surface tension / cohesion attraction scalar pull force.
     * Formula: (1f - gap / maxGap) * 350f, where gap = dist - minDist and maxGap = interactionRadius - minDist.
     * Returns 0f if dist < minDist or dist >= interactionRadius or dist <= 0f.
     */
    fun calculateSphCohesionPullForce(
        dist: Float,
        minDist: Float,
        interactionRadius: Float
    ): Float {
        if (dist < minDist || dist >= interactionRadius || dist <= 0f) return 0f
        val gap = dist - minDist
        val maxGap = interactionRadius - minDist
        if (maxGap <= 0f) return 0f
        val pullFactor = 1f - (gap / maxGap)
        return pullFactor * 350f
    }

    /**
     * Calculates the SPH surface tension / cohesion attraction force vector between two liquid blobs.
     */
    fun calculateSphCohesionForce(
        dx: Float,
        dy: Float,
        dist: Float,
        minDist: Float,
        interactionRadius: Float
    ): Pair<Float, Float> {
        val pullForce = calculateSphCohesionPullForce(dist, minDist, interactionRadius)
        if (pullForce == 0f || dist <= 0f) return Pair(0f, 0f)
        val fx = (dx / dist) * pullForce
        val fy = (dy / dist) * pullForce
        return Pair(fx, fy)
    }

    /**
     * Calculates Hooke's spring restoration force scalar for a single displacement axis.
     * Formula: displacement * restorationStrength * 160f.
     */
    fun calculateSpringRestorationForce(
        displacement: Float,
        restorationStrength: Float
    ): Float {
        return displacement * restorationStrength * 160f
    }

    /**
     * Calculates Hooke's spring restoration force vector for fluid images.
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
        val fx = calculateSpringRestorationForce(rx, restorationStrength)
        val fy = calculateSpringRestorationForce(ry, restorationStrength)
        return Pair(fx, fy)
    }

    /**
     * Clamps a single velocity component if total speed exceeds maxSpeed (380f).
     * Formula: (velocityComponent / currentSpeed) * maxSpeed.
     */
    fun clampComponentSpeed(
        velocityComponent: Float,
        currentSpeed: Float,
        maxSpeed: Float = 380f
    ): Float {
        return if (currentSpeed > maxSpeed && currentSpeed > 0f) {
            (velocityComponent / currentSpeed) * maxSpeed
        } else {
            velocityComponent
        }
    }

    /**
     * Clamps velocity to maxSpeed (380f) preserving direction vector.
     */
    fun clampSpeed(vx: Float, vy: Float, maxSpeed: Float = 380f): Pair<Float, Float> {
        val currentSpeed = kotlin.math.hypot(vx, vy)
        return if (currentSpeed > maxSpeed && currentSpeed > 0f) {
            Pair(clampComponentSpeed(vx, currentSpeed, maxSpeed), clampComponentSpeed(vy, currentSpeed, maxSpeed))
        } else {
            Pair(vx, vy)
        }
    }

    /**
     * Calculates the active tapered glass width for a given vertical coordinate inside the bottle.
     * Geometry taper: 60% width at top (progress 0), 100% width at bottom (progress 1).
     * Formula: lampWidth * (0.6f + relativeHeightProgress * 0.4f), where relativeHeightProgress = (y - glassTop) / lampHeight.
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
     * Data holder for AABB obstacle collision resolution result.
     */
    data class ObstacleEjectionResult(
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float
    )

    /**
     * Calculates AABB obstacle ejection and velocity reflection when a point is inside a rectangle.
     * Finds closest edge among (left, right, top, bottom), ejects position by radius,
     * and reflects normal velocity with 0.5 damping factor.
     */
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
     * In-place zero-allocation resolution for a LavaBlob colliding inside an AABB obstacle.
     */
    fun resolveAabbInsideCollisionInPlace(
        blob: LavaBlob,
        currentRadius: Float,
        rectLeft: Float,
        rectTop: Float,
        rectRight: Float,
        rectBottom: Float
    ) {
        val dl = blob.x - rectLeft
        val dr = rectRight - blob.x
        val dt = blob.y - rectTop
        val db = rectBottom - blob.y
        val minDistance = minOf(dl, dr, dt, db)
        when (minDistance) {
            dl -> {
                blob.x = rectLeft - currentRadius
                blob.vx = -kotlin.math.abs(blob.vx) * 0.5f
            }
            dr -> {
                blob.x = rectRight + currentRadius
                blob.vx = kotlin.math.abs(blob.vx) * 0.5f
            }
            dt -> {
                blob.y = rectTop - currentRadius
                blob.vy = -kotlin.math.abs(blob.vy) * 0.5f
            }
            else -> {
                blob.y = rectBottom + currentRadius
                blob.vy = kotlin.math.abs(blob.vy) * 0.5f
            }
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
     * Formula: currentVelocity * damping + inputForce * smoothingWeight.
     */
    fun integrateVelocity(
        currentVelocity: Float,
        inputForce: Float,
        damping: Float,
        smoothingWeight: Float
    ): Float {
        return currentVelocity * damping + inputForce * smoothingWeight
    }

    /**
     * Damping to apply for a step that is [stepScale] times as long as the reference 1/60 s step.
     */
    fun scaleDamping(damping: Float, stepScale: Float): Float =
        damping.coerceAtLeast(0f).toDouble().pow(stepScale.toDouble()).toFloat()

    /**
     * Force weight matching [scaleDamping], so that velocity approaches the same value at the same pace
     * regardless of how many steps are taken per second.
     */
    fun scaleForceWeight(weight: Float, damping: Float, stepScale: Float): Float {
        val loss = 1f - damping.coerceAtLeast(0f)
        return if (kotlin.math.abs(loss) < 0.0001f) weight * stepScale
        else weight * (1f - scaleDamping(damping, stepScale)) / loss
    }

    /**
     * Keeps a coordinate between two walls. If the space is narrower than the blob itself (min > max),
     * the blob rests in the middle instead of bouncing between the walls on every frame.
     */
    fun clampBetweenWalls(position: Float, min: Float, max: Float): Float =
        if (min > max) (min + max) / 2f else position.coerceIn(min, max)

    /** Loudest band in [0..1], or 0 without audio input. */
    fun peakBand(bands: List<Float>): Float {
        var peak = 0f
        for (i in 0 until bands.size) {
            if (bands[i] > peak) peak = bands[i]
        }
        return peak.coerceAtMost(1f)
    }
}
