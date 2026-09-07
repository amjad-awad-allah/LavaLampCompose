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
                do {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        touchHolder.touchX = change.position.x
                        touchHolder.touchY = change.position.y
                    }
                } while (event.changes.any { it.pressed })
                touchHolder.isPressed = false
                touchHolder.touchX = -1f
                touchHolder.touchY = -1f
            }
        }
    }
} else {
    this
}
