package io.github.amjad_awad_allah.lavalamp

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.awaitCancellation

/**
 * Feeds device tilt and shakes into [sensors] while [enabled] and the app is resumed. The listener writes to a plain
 * holder instead of Compose state, so that sensor ticks (~50 Hz) do not cause recompositions.
 */
@Composable
internal fun LavaSensorEffect(enabled: Boolean, sensors: LavaSensorHolder) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    LaunchedEffect(enabled, lifecycleOwner, view) {
        if (!enabled) {
            sensors.tiltX = 0f
            sensors.tiltY = 0f
            sensors.shakeTriggered = false
            return@LaunchedEffect
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return@LaunchedEffect
        val tiltFilter = LavaTiltFilter()
        val listener = object : SensorEventListener {
            var lastX = 0f
            var lastY = 0f
            var lastZ = 0f
            var lastUpdate = System.currentTimeMillis()

            override fun onSensorChanged(event: SensorEvent?) {
                if (event != null) {
                    val currentTime = System.currentTimeMillis()
                    val diffTime = currentTime - lastUpdate
                    if (diffTime > 90) { // Throttle calculations to avoid overhead
                        lastUpdate = currentTime
                        val x = event.values[0]
                        val y = event.values[1]
                        val z = event.values[2]

                        if (lastX != 0f) {
                            val deltaX = x - lastX
                            val deltaY = y - lastY
                            val deltaZ = z - lastZ
                            // Calculate total acceleration delta (jerk)
                            val acceleration = kotlin.math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ)

                            // Threshold of 13.5f represents a clear, active shake of the handset
                            if (acceleration > 13.5f) {
                                sensors.shakeTriggered = true
                            }
                        }
                        lastX = x
                        lastY = y
                        lastZ = z
                    }

                    tiltFilter.update(
                        x = event.values[0],
                        y = event.values[1],
                        displayRotation = view.display?.rotation ?: Surface.ROTATION_0,
                        timestampNanos = event.timestamp
                    )
                    sensors.tiltX = tiltFilter.tiltX
                    sensors.tiltY = tiltFilter.tiltY
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        // SENSOR_DELAY_UI (~60ms) is sufficient for tilt; saves significant battery vs SENSOR_DELAY_GAME.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                tiltFilter.reset()
                sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                awaitCancellation()
            } finally {
                sensorManager.unregisterListener(listener)
                sensors.tiltX = 0f
                sensors.tiltY = 0f
                sensors.shakeTriggered = false
            }
        }
    }
}
