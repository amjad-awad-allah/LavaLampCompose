package io.github.amjad_awad_allah.lavalamp

/**
 * Internal holder for non-Compose, high-frequency physics inputs.
 * Updates from sensor callbacks write here without triggering recomposition.
 */
internal class LavaSensorHolder {
    @Volatile var tiltX: Float = 0f
    @Volatile var tiltY: Float = 0f
    @Volatile var shakeTriggered: Boolean = false
}

/**
 * Internal holder for non-Compose touch coordinate and interaction inputs. Positions are in pixels.
 */
internal class LavaTouchHolder {
    @Volatile var touchX: Float = -1f
    @Volatile var touchY: Float = -1f
    @Volatile var isPressed: Boolean = false
}
