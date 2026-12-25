package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Liquid neck between a parent blob and the daughter droplet pulled out of it by a finger.
 *
 * Every connected pair is handled exactly once per step, from the parent's side, so that the roles of
 * parent (stays) and daughter (is flung or re-absorbed) can never be swapped.
 */
internal object LavaTether {
    /** Daughter radius relative to its parent. */
    const val DAUGHTER_RADIUS_RATIO = 0.65f

    /** Neck length, relative to the parent radius, at which the neck snaps. */
    const val PINCH_OFF_RATIO = 2.3f

    /** Blobs at or below this radius are never divided further (also applies to shake splitting). */
    const val MIN_SPLITTABLE_RADIUS = 45f

    private const val MERGE_RATIO = 0.65f
    private const val SPRING_IMPULSE = 2.7f

    /** Creates a droplet at the finger, connected to [parent]. The caller adds it to the simulation. */
    fun spawnDaughter(parent: LavaBlob, touch: Offset, touchVelocity: Offset, touchInfluence: Float): LavaBlob {
        val daughter = LavaBlob(
            color = parent.color,
            baseRadius = parent.baseRadius * DAUGHTER_RADIUS_RATIO,
            x = touch.x,
            y = touch.y,
            vx = touchVelocity.x * 0.2f * touchInfluence,
            vy = touchVelocity.y * 0.2f * touchInfluence,
            imageIndex = parent.imageIndex,
            connectedBlobId = parent.id,
            isAttachedToFinger = true
        )
        daughter.isDaughter = true
        parent.connectedBlobId = daughter.id
        return daughter
    }

    /**
     * Advances all connected pairs: spring force, pinch-off, and re-merging after release.
     * @param isTouching whether a finger is currently down.
     * @param stepScale length of this step relative to the reference 1/60 s step.
     * @return true if a droplet was pinched off in this step.
     */
    fun step(
        blobs: MutableList<LavaBlob>,
        isTouching: Boolean,
        touchVelocity: Offset,
        touchInfluence: Float,
        stepScale: Float = 1f
    ): Boolean {
        var pinchedOff = false
        // This spring is stiff: longer steps would make it overshoot instead of pulling faster
        val springImpulse = SPRING_IMPULSE * stepScale.coerceAtMost(2f)
        var merged: LavaBlob? = null

        for (i in 0 until blobs.size) {
            val blob = blobs[i]
            if (blob.connectedBlobId == -1) continue
            val partner = findById(blobs, blob.connectedBlobId)
            if (partner == null) {
                // The partner no longer exists (e.g. it was split by a shake).
                disconnect(blob)
                continue
            }
            if (blob.isDaughter) continue // Handled from the parent's side

            val parent = blob
            val daughter = partner
            val dx = daughter.x - parent.x
            val dy = daughter.y - parent.y
            val dist = hypot(dx, dy)

            // Viscous spring (surface tension) pulling both ends together
            val stretch = dist - parent.baseRadius * 0.15f
            if (dist > 5f && stretch > 0f) {
                val fx = (dx / dist) * stretch * springImpulse
                val fy = (dy / dist) * stretch * springImpulse
                parent.vx += fx
                parent.vy += fy
                daughter.vx -= fx
                daughter.vy -= fy
            }

            if (dist > parent.baseRadius * PINCH_OFF_RATIO && parent.baseRadius > MIN_SPLITTABLE_RADIUS) {
                disconnect(parent)
                disconnect(daughter)
                daughter.isAttachedToFinger = false
                parent.snapRecoilTime = 0f
                daughter.snapRecoilTime = 0f
                parent.growTo = -1f
                // The droplet takes its liquid with it, so the total amount of liquid stays constant.
                parent.baseRadius = sqrt(
                    (parent.baseRadius * parent.baseRadius - daughter.baseRadius * daughter.baseRadius)
                        .coerceAtLeast(0f)
                )
                if (isTouching) {
                    // Fling the droplet with the finger's velocity
                    daughter.vx = touchVelocity.x * 0.7f * touchInfluence
                    daughter.vy = touchVelocity.y * 0.7f * touchInfluence
                }
                pinchedOff = true
            } else if (!isTouching && merged == null && dist < parent.baseRadius * MERGE_RATIO) {
                // Released before the neck snapped: the droplet is re-absorbed by its parent
                disconnect(parent)
                merged = daughter
            }
        }

        if (merged != null) blobs.remove(merged)
        return pinchedOff
    }

    private fun disconnect(blob: LavaBlob) {
        blob.connectedBlobId = -1
        blob.isDaughter = false
    }

    private fun findById(blobs: List<LavaBlob>, id: Int): LavaBlob? {
        for (i in 0 until blobs.size) {
            if (blobs[i].id == id) return blobs[i]
        }
        return null
    }
}
