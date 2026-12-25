package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Internal modifier that tracks pointer coordinates and press state into [LavaTouchHolder]
 * without causing recompositions on high-frequency drag events.
 */
internal fun Modifier.lavaTouchDetector(
    enabled: Boolean,
    touchHolder: LavaTouchHolder
): Modifier = if (enabled) {
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown()
                touchHolder.touchX = down.position.x
                touchHolder.touchY = down.position.y
                touchHolder.isPressed = true
                try {
                    // Follow the finger that started the gesture, even if others join or leave
                    do {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                        if (change != null) {
                            touchHolder.touchX = change.position.x
                            touchHolder.touchY = change.position.y
                        }
                    } while (change != null && change.pressed)
                } finally {
                    // Also reached when the detector is removed mid-gesture
                    touchHolder.isPressed = false
                    touchHolder.touchX = -1f
                    touchHolder.touchY = -1f
                }
            }
        }
    }
} else {
    this
}
