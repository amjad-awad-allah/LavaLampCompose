package io.github.amjad_awad_allah.lavalamp

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Three times the buoyancy force: tipping the device can turn the flow around, but not fling the liquid. It lasts
 * until [LavaTiltFilter] has taken on the new posture, after which gravityMode decides again.
 */
private const val MAX_VERTICAL_TILT_FORCE = 330f

/** Strength of the attraction between neighboring blobs. */
private const val COHESION = 0.12f

/** Three times the +/-40 convection force applied to micro-particles. */
private const val MAX_PARTICLE_VERTICAL_TILT_FORCE = 120f

/** Everything the simulation needs to know from the caller. Replaced as a whole whenever a parameter changes. */
internal data class LavaSimulationConfig(
    val blobScale: Float = 1f,
    val speed: Float = 1f,
    val flowIntensity: Float = 0.5f,
    val interactive: Boolean = true,
    val gravityMode: LavaGravity = LavaGravity.UP,
    val containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    val physics: LavaPhysicsConfig = LavaPhysicsConfig(),
    /** In pixels. */
    val obstacles: List<Rect> = emptyList(),
    val fluidImage: ImageBitmap? = null,
    val imageRestorationStrength: Float = 0.05f,
    val tiltDeformation: Boolean = true,
    val audioInfluence: Float = 0f,
    val audioBands: List<Float> = emptyList(),
    val particlesEnabled: Boolean = false,
    val colorMixing: Boolean = false,
    val colorMixingRate: Float = 0.5f,
    val reducedMotion: Boolean = false
)

/**
 * The liquid itself: blobs, particles, and the forces between them. Knows nothing about composition, frame
 * scheduling, or drawing. All calls must come from the main thread.
 */
internal class LavaSimulation(var config: LavaSimulationConfig = LavaSimulationConfig()) {

    /** Snapshot list, so that drawing notices blobs that split or merge. */
    val blobs = mutableStateListOf<LavaBlob>()
    val particles = mutableStateListOf<LavaParticle>()

    /** Shown in place of the blobs while there is a fluid image. */
    val imageWarp = LavaImageWarp()

    val touch = LavaTouchHolder()
    val sensors = LavaSensorHolder()

    /** Simulated seconds. Reading it while drawing redraws on every step. */
    var time by mutableFloatStateOf(0f)
        private set

    /** Changes when a still picture has to be drawn again although [time] stands still. */
    var revision by mutableIntStateOf(0)
        private set

    /** Set to a new one whenever the size or density of the container changes. */
    var chamber = LavaChamber(0f, 0f)

    private var previousTouch: Offset? = null
    private var dropletReleasedInGesture = false // At most one droplet is pinched off per touch gesture

    /** What [restart] goes back to. */
    private var initialCount = 0
    private var colors: List<Color> = listOf(Color.White)

    private var fadeColors: List<Color>? = null
    private var fadeSeconds = 0f

    // Values of the current step, shared by the functions below
    private var delta = 0f
    private var stepScale = 1f
    private var stepDamping = 0f
    private var stepForceWeight = 0f
    private var stepImpulseWeight = 0f
    private var touchVelocity = Offset.Zero
    private var scaleOscillation = 0f

    /** Replaces all blobs. They get a position in the first step that knows the container size. */
    fun populateBlobs(count: Int, colors: List<Color>) {
        initialCount = count
        this.colors = colors
        fadeColors = null
        blobs.clear()
        repeat(count) { index -> blobs.add(newBlob(index, colors[index % colors.size])) }
    }

    /** Starts over with the number of blobs from the last [populateBlobs] and the current colors. */
    fun restart() = populateBlobs(initialCount, colors)

    /** Adds a blob at the given place in pixels, unless there are too many or an image is shown instead of them. */
    fun addBlob(at: Offset, color: Color?) {
        if (blobs.size >= LavaLampState.MAX_BLOBS || config.fluidImage != null) return
        val index = blobs.size
        val place = chamber.toUnits(at)
        blobs.add(newBlob(index, color ?: colors[index % colors.size]).apply { x = place.x; y = place.y })
    }

    /** Between 19 and 30 dp, before [blobScale]. */
    private fun newBlob(index: Int, color: Color) =
        LavaBlob(color = color, baseRadius = Random.nextFloat() * 32f + 58f, imageIndex = index)

    /** Fades all blobs from the color they have now to the given ones, within [RECOLOR_SECONDS]. */
    fun recolorBlobs(colors: List<Color>) {
        this.colors = colors
        blobs.forEach { it.fadeTo = null }
        val isUnchanged = blobs.withIndex().all { (index, blob) -> blob.color == colors[index % colors.size] }
        fadeColors = if (isUnchanged) null else colors
        fadeSeconds = 0f
    }

    /**
     * Brings a paused simulation up to date without moving it: new blobs get a place, and a color fade ends at once.
     */
    fun settleStill() {
        fadeSeconds = RECOLOR_SECONDS
        step(0f)
        revision++
    }

    /** Replaces all micro-particles, scattering them inside [area]. */
    fun populateParticles(count: Int, area: LavaChamber) {
        particles.clear()
        if (area.width <= 0f || area.height <= 0f) return
        repeat(count) {
            particles.add(
                LavaParticle(
                    x = area.centerX + (Random.nextFloat() - 0.5f) * area.lampWidth * 0.7f,
                    y = area.glassTop + Random.nextFloat() * area.lampHeight
                )
            )
        }
    }

    /** Forgets the gesture in progress. Called when the frame loop starts again after a pause. */
    fun onLoopStarted() {
        previousTouch = null
        dropletReleasedInGesture = false
    }

    /** Advances the liquid by [realDelta] seconds of real time. */
    fun step(realDelta: Float) {
        val baseSpeed = if (config.reducedMotion) config.speed * 0.25f else config.speed
        val audioLevel = LavaPhysicsMath.peakBand(config.audioBands)
        delta = realDelta * baseSpeed * (0.4f + config.flowIntensity * 1.6f) * (1f + config.audioInfluence * audioLevel * 1.5f)

        // Forces and damping are tuned per 1/60 s step; rescale them to the actual step length
        val physics = config.physics
        stepScale = realDelta * 60f
        stepDamping = LavaPhysicsMath.scaleDamping(physics.damping, stepScale)
        stepForceWeight = LavaPhysicsMath.scaleForceWeight(physics.smoothingWeight, physics.damping, stepScale)
        stepImpulseWeight = physics.smoothingWeight * stepScale
        time += delta

        fadeBlobColors(realDelta)

        val currentTouch = readTouch(realDelta)
        if (chamber.width <= 0f || chamber.height <= 0f) return // Not measured yet

        scaleOscillation = if (config.reducedMotion) 0f else 0.12f

        val image = config.fluidImage
        if (image != null) {
            moveImage(image, realDelta, currentTouch)
        } else {
            applyShake()
            regroupSplitBlobs(realDelta)
            applyTouch(currentTouch)
            applyBlobInteractions()
            moveBlobs(currentTouch)
        }
        moveParticles()
    }

    private fun moveImage(image: ImageBitmap, realDelta: Float, currentTouch: Offset?) {
        imageWarp.resize(chamber.imageBounds(image, config.containerMode))
        if (sensors.shakeTriggered) {
            sensors.shakeTriggered = false
            if (!config.reducedMotion) imageWarp.shake(config.physics.shakeInfluence)
        }
        val canTilt = config.tiltDeformation && !config.reducedMotion
        imageWarp.step(
            seconds = realDelta * config.speed,
            touch = currentTouch.takeIf { config.interactive },
            touchInfluence = config.physics.touchInfluence,
            strength = config.imageRestorationStrength,
            tilt = if (canTilt) Offset(sensors.tiltX, sensors.tiltY) * IMAGE_TILT_FORCE else Offset.Zero,
            isCalm = config.reducedMotion
        )
    }

    private fun fadeBlobColors(realDelta: Float) {
        val colors = fadeColors ?: return
        fadeSeconds += realDelta
        val progress = (fadeSeconds / RECOLOR_SECONDS).coerceAtMost(1f)
        val fraction = FastOutSlowInEasing.transform(progress)
        for (i in 0 until blobs.size) {
            val blob = blobs[i]
            // Also reached by droplets that split off during the fade
            val target = blob.fadeTo ?: colors[i % colors.size].also {
                blob.fadeFrom = blob.color
                blob.fadeTo = it
            }
            blob.color = lerp(blob.fadeFrom, target, fraction)
        }
        if (progress == 1f) fadeColors = null
    }

    /** Updates [touchVelocity] and returns the finger position, or null if there is none. */
    private fun readTouch(realDelta: Float): Offset? {
        val currentTouch = if (touch.isPressed && touch.touchX != -1f && touch.touchY != -1f) {
            chamber.toUnits(Offset(touch.touchX, touch.touchY))
        } else {
            null
        }
        val previous = previousTouch
        touchVelocity = if (currentTouch != null && previous != null && realDelta > 0) {
            (currentTouch - previous) / realDelta
        } else {
            Offset.Zero
        }
        previousTouch = currentTouch
        if (currentTouch == null) dropletReleasedInGesture = false
        return currentTouch
    }

    /** Scale of all blobs, including what the size of the container asks for. */
    val blobScale: Float
        get() = config.blobScale * chamber.blobFactor

    /** Radius including the slow breathing. */
    private fun breathingRadius(blob: LavaBlob): Float =
        blob.baseRadius * blobScale * (1f + scaleOscillation * sin(time * blob.scaleSpeed + blob.scalePhase))

    /** Shaking emulsifies the liquid: large blobs split in two, small ones are thrown around. */
    private fun applyShake() {
        if (!sensors.shakeTriggered) return
        sensors.shakeTriggered = false
        if (config.reducedMotion) return

        val influence = config.physics.shakeInfluence
        val halves = mutableListOf<LavaBlob>()
        for (i in 0 until blobs.size) {
            val blob = blobs[i]
            if (blob.x == -1f) continue
            blob.splitGroup?.secondsApart = 0f
            if (blob.baseRadius > LavaTether.MIN_SPLITTABLE_RADIUS) {
                val group = blob.splitGroup ?: LavaSplitGroup(blob.baseRadius)
                // Thrown to the left and to the right
                for (side in intArrayOf(-1, 1)) {
                    halves += LavaBlob(
                        color = blob.color,
                        baseRadius = blob.baseRadius * SPLIT_RATIO,
                        x = blob.x,
                        y = blob.y,
                        vx = side * (180f + Random.nextFloat() * 120f) * influence,
                        vy = blob.vy + (Random.nextFloat() - 0.5f) * 120f * influence,
                        imageIndex = blob.imageIndex
                    ).also { it.splitGroup = group }
                }
            } else {
                blob.vx += (Random.nextFloat() - 0.5f) * 450f * influence
                blob.vy += (Random.nextFloat() - 0.5f) * 450f * influence
            }
        }
        if (halves.isNotEmpty()) {
            blobs.removeAll { it.x != -1f && it.baseRadius > LavaTether.MIN_SPLITTABLE_RADIUS }
            blobs.addAll(halves)
        }
    }

    /**
     * Lets the parts of a blob that was split by a shake find each other again after a while and melt together, so
     * that the next shake has something to split.
     */
    private fun regroupSplitBlobs(realDelta: Float) {
        for (i in 0 until blobs.size) {
            val blob = blobs[i]
            if (blob.growTo != -1f) {
                blob.baseRadius += (blob.growTo - blob.baseRadius) * (1f - LavaPhysicsMath.scaleDamping(0.9f, stepScale))
                if (blob.growTo - blob.baseRadius < 0.5f) {
                    blob.baseRadius = blob.growTo
                    blob.growTo = -1f
                }
            }
        }

        var i = 0
        while (i < blobs.size) {
            val blob = blobs[i]
            val group = blob.splitGroup
            val other = if (group == null) null else nearestOfGroup(blob, group)
            if (group != null && other == null) blob.splitGroup = null // Complete again
            // Counted once for each group, by its first blob
            if (group != null && blobs.first { it.splitGroup === group || it === blob } === blob) group.secondsApart += realDelta
            if (group == null || other == null || group.secondsApart < SPLIT_SECONDS || blob.connectedBlobId != -1) {
                i++
                continue
            }

            val dx = other.x - blob.x
            val dy = other.y - blob.y
            val dist = hypot(dx, dy)
            if (dist < maxOf(blob.baseRadius, other.baseRadius) * MERGE_DISTANCE) {
                merge(blob, other, group)
                if (blobs.indexOf(other) < i) i-- // What follows has moved up
                blobs.remove(other)
            } else {
                // Swims towards the other part, slowing down when it arrives
                val pace = (dist * 2.5f).coerceAtMost(REGROUP_SPEED) / dist
                val turn = 1f - LavaPhysicsMath.scaleDamping(0.9f, stepScale)
                blob.vx += (dx * pace - blob.vx) * turn
                blob.vy += (dy * pace - blob.vy) * turn
            }
            i++
        }
    }

    private fun nearestOfGroup(blob: LavaBlob, group: LavaSplitGroup): LavaBlob? {
        var nearest: LavaBlob? = null
        var least = Float.MAX_VALUE
        for (i in 0 until blobs.size) {
            val other = blobs[i]
            if (other === blob || other.splitGroup !== group || other.connectedBlobId != -1) continue
            val dist = hypot(other.x - blob.x, other.y - blob.y)
            if (dist < least) {
                least = dist
                nearest = other
            }
        }
        return nearest
    }

    /** Makes [blob] as large as before the split, or as much of it as both parts hold. [other] can go afterwards. */
    private fun merge(blob: LavaBlob, other: LavaBlob, group: LavaSplitGroup) {
        val radius = maxOf(blob.baseRadius, blob.growTo)
        val otherRadius = maxOf(other.baseRadius, other.growTo)
        val area = (radius * radius + otherRadius * otherRadius) / (2f * SPLIT_RATIO * SPLIT_RATIO)
        val share = otherRadius * otherRadius / (radius * radius + otherRadius * otherRadius)
        blob.x += (other.x - blob.x) * share
        blob.y += (other.y - blob.y) * share
        blob.vx += (other.vx - blob.vx) * share
        blob.vy += (other.vy - blob.vy) * share
        blob.growTo = sqrt(area).coerceAtMost(group.radius)
        blob.baseRadius = maxOf(blob.baseRadius, other.baseRadius)
    }

    /** Viscous necking, pinch-off, and re-merging of the liquid under the finger. */
    private fun applyTouch(currentTouch: Offset?) {
        if (config.interactive) {
            if (currentTouch != null) {
                // Standard lava lamp: elastic daughter blob spawning
                var hasAttachedFinger = false
                val blobsCount = blobs.size
                for (i in 0 until blobsCount) {
                    if (blobs[i].isAttachedToFinger) {
                        hasAttachedFinger = true
                        break
                    }
                }
                if (!hasAttachedFinger && !dropletReleasedInGesture) {
                    for (i in 0 until blobsCount) {
                        val parent = blobs[i]
                        if (parent.x != -1f && parent.connectedBlobId == -1 && !parent.isAttachedToFinger) {
                            val dx = currentTouch.x - parent.x
                            val dy = currentTouch.y - parent.y
                            val dist = hypot(dx, dy)
                            val stretchThreshold = parent.baseRadius * 1.4f
                            if (dist < stretchThreshold) {
                                blobs.add(
                                    LavaTether.spawnDaughter(
                                        parent = parent,
                                        touch = currentTouch,
                                        touchVelocity = touchVelocity,
                                        touchInfluence = config.physics.touchInfluence
                                    )
                                )
                                break // Initiate only one stretching droplet per touch frame
                            }
                        }
                    }
                }

                // Move all attached blobs directly
                for (i in 0 until blobs.size) {
                    val b = blobs[i]
                    if (b.isAttachedToFinger) {
                        val lag = LavaPhysicsMath.scaleDamping(0.72f, stepScale)
                        b.x = b.x * lag + currentTouch.x * (1f - lag)
                        b.y = b.y * lag + currentTouch.y * (1f - lag)
                        b.vx = touchVelocity.x * config.physics.touchInfluence
                        b.vy = touchVelocity.y * config.physics.touchInfluence
                    }
                }
            } else {
                // If touch is released, clear all finger attachments
                val blobsCount = blobs.size
                for (i in 0 until blobsCount) {
                    blobs[i].isAttachedToFinger = false
                }
            }

            // Process spring dynamics
            val pinchedOff = LavaTether.step(
                blobs = blobs,
                isTouching = currentTouch != null,
                touchVelocity = touchVelocity,
                touchInfluence = config.physics.touchInfluence,
                stepScale = stepScale
            )
            if (pinchedOff) dropletReleasedInGesture = true
        }
    }

    /** SPH-like interaction: repulsion keeps the volume, attraction acts as surface tension. */
    private fun applyBlobInteractions() {
        val activeCount = blobs.size
        for (i in 0 until activeCount) {
            val blobI = blobs[i]
            if (blobI.x == -1f) continue
            val radiusI = breathingRadius(blobI)

            for (j in i + 1 until activeCount) {
                val blobJ = blobs[j]
                if (blobJ.x == -1f) continue
                // Parts of one blob would keep each other from melting together
                if (blobI.splitGroup?.let { it === blobJ.splitGroup && it.secondsApart >= SPLIT_SECONDS } == true) continue
                val radiusJ = breathingRadius(blobJ)

                val dx = blobJ.x - blobI.x
                val dy = blobJ.y - blobI.y

                // Cheap squared-distance prune before sqrt: skip pairs clearly out of interaction range.
                val minDist = radiusI + radiusJ
                val interactionRadius = minDist * 1.6f
                val sqDist = dx * dx + dy * dy
                val sqInteraction = interactionRadius * interactionRadius
                if (sqDist >= sqInteraction || sqDist <= 1f) continue

                val dist = sqrt(sqDist)
                if (dist < minDist) {
                    // Volumetric Overlap Repulsion (prevent collapse)
                    val pushForce = LavaPhysicsMath.calculateSphRepulsionPushForce(
                        dist = dist,
                        minDist = minDist,
                        softRepulsion = config.physics.softRepulsion
                    )
                    val fx = (dx / dist) * pushForce
                    val fy = (dy / dist) * pushForce

                    blobI.vx -= fx * stepImpulseWeight
                    blobI.vy -= fy * stepImpulseWeight
                    blobJ.vx += fx * stepImpulseWeight
                    blobJ.vy += fy * stepImpulseWeight
                } else {
                    // Surface Tension / Cohesion Attraction
                    // Weaker than the wandering of the blobs. They would gather in one lump for good otherwise.
                    val pullForce = COHESION * LavaPhysicsMath.calculateSphCohesionPullForce(
                        dist = dist,
                        minDist = minDist,
                        interactionRadius = interactionRadius
                    )
                    val fx = (dx / dist) * pullForce
                    val fy = (dy / dist) * pullForce

                    blobI.vx += fx * stepImpulseWeight
                    blobI.vy += fy * stepImpulseWeight
                    blobJ.vx -= fx * stepImpulseWeight
                    blobJ.vy -= fy * stepImpulseWeight
                }

                // Physical Color Mixing
                if (config.colorMixing && fadeColors == null && dist < interactionRadius) {
                    val mixRate = (config.colorMixingRate * delta * 2f).coerceIn(0f, 1f)
                    val mixedColor = blendColorsHSV(blobI.color, blobJ.color, 0.5f)
                    blobI.color = lerpColorHSV(blobI.color, mixedColor, mixRate)
                    blobJ.color = lerpColorHSV(blobJ.color, mixedColor, mixRate)
                }
            }
        }
    }

    private fun moveBlobs(currentTouch: Offset?) {
        for (i in 0 until blobs.size) {
            val blob = blobs[i]
            // Progress snap recoil oscillation time
            if (blob.snapRecoilTime != -1f) {
                blob.snapRecoilTime += delta
                if (blob.snapRecoilTime > 1.0f) {
                    blob.snapRecoilTime = -1f
                }
            }

            // Initialize inside the bottle coordinates
            if (blob.x == -1f) {
                if (config.containerMode == LavaContainerMode.GLASS_BOTTLE) {
                    // Fully random position across entire glass width and height
                    blob.x = chamber.centerX + (Random.nextFloat() - 0.5f) * (chamber.lampWidth * 0.7f)
                    blob.y = chamber.glassTop + Random.nextFloat() * chamber.lampHeight
                } else {
                    blob.x = Random.nextFloat() * chamber.width
                    blob.y = Random.nextFloat() * chamber.height
                }
            }

            // A. Vertical Buoyancy / Gravity force
            var verticalBuoyancy = when (config.gravityMode) {
                LavaGravity.UP -> -110f
                LavaGravity.DOWN -> 110f
                LavaGravity.ZERO_GRAVITY -> 0f
            }
            verticalBuoyancy *= blob.lift
            if (config.containerMode == LavaContainerMode.GLASS_BOTTLE) {
                circulate(blob)
                verticalBuoyancy *= blob.warmth
            }

            // Every blob wanders on a path of its own. Sines whose periods do not match never repeat visibly.
            var horizontalDrift = 0f
            if (!config.reducedMotion) {
                horizontalDrift = wander(blob.phaseX, blob.scaleSpeed) * 95f
                verticalBuoyancy += wander(blob.scalePhase + 2f, blob.scaleSpeed) * 60f
            }

            // B. Viscous Accelerometer Tilt. Vertical slosh is capped in relation to the buoyancy it has to overcome.
            var tiltForceX = sensors.tiltX * 12f
            var tiltForceY = (sensors.tiltY * 8f).coerceIn(-MAX_VERTICAL_TILT_FORCE, MAX_VERTICAL_TILT_FORCE)
            if (config.reducedMotion) {
                tiltForceX = 0f
                tiltForceY = 0f
            }

            // C. Viscous Touch Magnet & Drag Force (Physical attraction and swipe momentum)
            var touchForceX = 0f
            var touchForceY = 0f
            var dragForceX = 0f
            var dragForceY = 0f
            if (config.interactive) {
                currentTouch?.let { touch ->
                    val dx = touch.x - blob.x
                    val dy = touch.y - blob.y
                    val dist = hypot(dx, dy)

                    // 1. Soft Magnetic Attraction (Pulls liquid gently to look viscous, not violent)
                    val influenceRadius = chamber.lampWidth * 1.3f
                    if (dist < influenceRadius && dist > 5f) {
                        val pullFactor = (1f - dist / influenceRadius)
                        val strength = pullFactor * 160f * config.physics.touchInfluence
                        touchForceX = (dx / dist) * strength
                        touchForceY = (dy / dist) * strength
                        // Buoyancy fades near the finger. It would win against the pull otherwise, and liquid above
                        // the finger would float away from it.
                        verticalBuoyancy *= (1f - pullFactor * 4f * config.physics.touchInfluence).coerceIn(0f, 1f)
                    }

                    // 2. Strong Swipe Momentum (Fluid flow created by finger drag)
                    val dragRadius = chamber.lampWidth * 1.2f
                    if (dist < dragRadius && touchVelocity != Offset.Zero) {
                        val dragFactor = (1f - dist / dragRadius)
                        dragForceX = touchVelocity.x * dragFactor * 0.45f * config.physics.touchInfluence
                        dragForceY = touchVelocity.y * dragFactor * 0.45f * config.physics.touchInfluence
                    }
                }
            }

            // D. Apply high-viscosity fluid drag (adjustable damping and smoothing weights from physicsConfig)
            val vxInput = horizontalDrift + tiltForceX + touchForceX + dragForceX
            val vyInput = verticalBuoyancy + tiltForceY + touchForceY + dragForceY

            blob.vx = LavaPhysicsMath.integrateVelocity(blob.vx, vxInput, stepDamping, stepForceWeight)
            blob.vy = LavaPhysicsMath.integrateVelocity(blob.vy, vyInput, stepDamping, stepForceWeight)

            // Speed Clamping (Viscosity Limit to prevent liquid from disintegrating or scattering)
            val maxSpeed = 380f
            val currentSpeed = hypot(blob.vx, blob.vy)
            if (currentSpeed > maxSpeed) {
                blob.vx = LavaPhysicsMath.clampComponentSpeed(blob.vx, currentSpeed, maxSpeed)
                blob.vy = LavaPhysicsMath.clampComponentSpeed(blob.vy, currentSpeed, maxSpeed)
            }

            // E. Update positions
            blob.x += blob.vx * delta
            blob.y += blob.vy * delta

            // F. Dynamic breathing size (scaled by blobScale)
            val currentRadius = breathingRadius(blob)

            deflectFromObstacles(blob, currentRadius)
            keepInsideContainer(blob, currentRadius)
        }
    }

    /** Smooth random force from -1 to 1 that differs from blob to blob. */
    private fun wander(phase: Float, pace: Float): Float =
        0.6f * sin(time * (0.35f + pace) + phase) + 0.4f * sin(time * (0.9f + pace * 1.7f) + phase * 2.3f)

    /** Like wax in a real lamp: cools down at the end of the bottle that gravityMode sends it to, sinks, and warms up again. */
    private fun circulate(blob: LavaBlob) {
        val height = ((blob.y - chamber.glassTop) / chamber.lampHeight).coerceIn(0f, 1f)
        val progress = if (config.gravityMode == LavaGravity.DOWN) height else 1f - height
        val change = when {
            progress > 0.85f -> -0.5f
            progress < 0.15f -> 0.5f
            // Never hover halfway
            else -> if (blob.warmth >= 0f) 0.15f else -0.15f
        }
        blob.warmth = (blob.warmth + change * blob.lift * delta).coerceIn(-1f, 1f)
    }

    /** Slides a blob around the rectangular UI obstacles. */
    private fun deflectFromObstacles(blob: LavaBlob, currentRadius: Float) {
        val obstaclesCount = config.obstacles.size
        val obstaclePush = 1f - LavaPhysicsMath.scaleDamping(0.85f, stepScale)
        for (oIdx in 0 until obstaclesCount) {
            val rect = config.obstacles[oIdx]
            val topLeft = chamber.toUnits(rect.topLeft)
            val bottomRight = chamber.toUnits(rect.bottomRight)
            val closestX = blob.x.coerceIn(topLeft.x, bottomRight.x)
            val closestY = blob.y.coerceIn(topLeft.y, bottomRight.y)
            val dx = blob.x - closestX
            val dy = blob.y - closestY
            val dist = hypot(dx, dy)

            if (dist > 0.1f) {
                val contactRadius = currentRadius * 1.25f
                if (dist < contactRadius) {
                    val overlap = contactRadius - dist
                    // Push position slightly outside
                    blob.x += (dx / dist) * overlap * obstaclePush
                    blob.y += (dy / dist) * overlap * obstaclePush

                    // Apply deflection velocity normal to the obstacle surface
                    val pushForce = (overlap / contactRadius) * 550f
                    blob.vx += (dx / dist) * pushForce * stepImpulseWeight
                    blob.vy += (dy / dist) * pushForce * stepImpulseWeight
                }
            } else {
                // Blob center is inside the rectangle; eject it to the closest edge
                LavaPhysicsMath.resolveAabbInsideCollisionInPlace(
                    blob = blob,
                    currentRadius = currentRadius,
                    rectLeft = topLeft.x,
                    rectTop = topLeft.y,
                    rectRight = bottomRight.x,
                    rectBottom = bottomRight.y
                )
            }
        }
    }

    private fun keepInsideContainer(blob: LavaBlob, currentRadius: Float) {
        if (config.containerMode == LavaContainerMode.GLASS_BOTTLE) {
            // H. Strict horizontal boundary collision (Keep strictly within glass tapered width!)
            val activeGlassWidth = LavaPhysicsMath.calculateActiveGlassWidth(
                y = blob.y,
                glassTop = chamber.glassTop,
                lampHeight = chamber.lampHeight,
                lampWidth = chamber.lampWidth
            )

            val minX = chamber.centerX - activeGlassWidth / 2f + currentRadius
            val maxX = chamber.centerX + activeGlassWidth / 2f - currentRadius

            val boundedX = LavaPhysicsMath.clampBetweenWalls(blob.x, minX, maxX)
            if (boundedX != blob.x) {
                blob.x = boundedX
                blob.vx *= -0.15f
            }

            // I. Strict vertical bounds inside the glass tube
            if (blob.y < chamber.glassTop + currentRadius * 0.5f) {
                blob.y = chamber.glassTop + currentRadius * 0.5f
                blob.vy *= -0.2f
            } else if (blob.y > chamber.glassBottom - currentRadius * 0.5f) {
                blob.y = chamber.glassBottom - currentRadius * 0.5f
                blob.vy *= -0.2f
            }
        } else {
            // AMBIENT_BACKGROUND Bounds (Fullscreen wrap)
            if (blob.x < -currentRadius) blob.x = chamber.width + currentRadius
            else if (blob.x > chamber.width + currentRadius) blob.x = -currentRadius

            if (blob.y < -currentRadius * 2f) blob.y = chamber.height + currentRadius * 2f
            else if (blob.y > chamber.height + currentRadius * 2f) blob.y = -currentRadius * 2f
        }
    }

    private fun moveParticles() {
        if (config.particlesEnabled && particles.isNotEmpty()) {
            val particlesCount = particles.size
            val blobsCount = if (config.fluidImage == null) blobs.size else 0
            val particleDrag = LavaPhysicsMath.scaleDamping(0.90f, stepScale)

            for (pIdx in 0 until particlesCount) {
                val p = particles[pIdx]
                // Convection flow (drifts up or down depending on gravityMode)
                val convectionForce = when (config.gravityMode) {
                    LavaGravity.UP -> -40f
                    LavaGravity.DOWN -> 40f
                    LavaGravity.ZERO_GRAVITY -> 0f
                }

                // Device tilt sloshing force on micro-dust
                val tiltForceX = if (config.reducedMotion) 0f else sensors.tiltX * 2.5f
                val tiltForceY = if (config.reducedMotion) 0f else sensors.tiltY
                    .coerceIn(-MAX_PARTICLE_VERTICAL_TILT_FORCE, MAX_PARTICLE_VERTICAL_TILT_FORCE)

                p.vx += tiltForceX * delta
                p.vy += (convectionForce + tiltForceY) * delta

                // Radial repulsion displacement from all floating lava blobs
                for (bIdx in 0 until blobsCount) {
                    val blob = blobs[bIdx]
                    if (blob.x == -1f) continue
                    val bRadius = breathingRadius(blob)
                    val dx = p.x - blob.x
                    val dy = p.y - blob.y

                    val sqDist = dx * dx + dy * dy
                    val influenceRadius = bRadius * 1.4f
                    val sqInfluence = influenceRadius * influenceRadius

                    if (sqDist < sqInfluence && sqDist > 1f) {
                        val dist = sqrt(sqDist)
                        val forceFactor = (1f - dist / influenceRadius)
                        // Soft physical displacement push normal to blob surface
                        val pushForce = forceFactor * 160f
                        p.vx += (dx / dist) * pushForce * delta
                        p.vy += (dy / dist) * pushForce * delta
                    }
                }

                // Apply liquid viscosity drag on particles
                p.vx *= particleDrag
                p.vy *= particleDrag

                // Apply position updates
                p.x += p.vx * delta
                p.y += p.vy * delta

                // Boundary wrapping for beautiful continuous particle drift
                if (config.containerMode == LavaContainerMode.GLASS_BOTTLE) {
                    val relativeHeightProgress = (p.y - chamber.glassTop) / chamber.lampHeight
                    val activeGlassWidth = chamber.lampWidth * (0.6f + relativeHeightProgress * 0.4f)
                    val minX = chamber.centerX - activeGlassWidth / 2f
                    val maxX = chamber.centerX + activeGlassWidth / 2f

                    if (p.x < minX) {
                        p.x = maxX - 2f
                        p.vx = -abs(p.vx) * 0.1f
                    } else if (p.x > maxX) {
                        p.x = minX + 2f
                        p.vx = abs(p.vx) * 0.1f
                    }

                    if (p.y < chamber.glassTop) {
                        p.y = chamber.glassBottom - 5f
                        p.x = chamber.centerX + (Random.nextFloat() - 0.5f) * chamber.lampWidth * 0.7f
                    } else if (p.y > chamber.glassBottom) {
                        p.y = chamber.glassTop + 5f
                        p.x = chamber.centerX + (Random.nextFloat() - 0.5f) * chamber.lampWidth * 0.5f
                    }
                } else {
                    // Fullscreen wrapping
                    if (p.x < 0f) p.x = chamber.width
                    else if (p.x > chamber.width) p.x = 0f

                    if (p.y < 0f) p.y = chamber.height
                    else if (p.y > chamber.height) p.y = 0f
                }
            }
        }
    }

    companion object {
        /** Real time a color change takes. */
        const val RECOLOR_SECONDS = 0.6f

        /** Real time that the parts of a shaken blob stay apart before they look for each other. */
        const val SPLIT_SECONDS = 1.6f

        /** Radius of each half relative to the whole. */
        private const val SPLIT_RATIO = 0.68f
        private const val MERGE_DISTANCE = 0.4f
        private const val REGROUP_SPEED = 260f
        private const val IMAGE_TILT_FORCE = 14f
    }
}
