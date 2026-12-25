package io.github.amjad_awad_allah.lavalamp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** How much work the device puts into drawing the liquid. */
enum class LavaQuality {
    /**
     * [HIGH] as long as the device keeps up. Changes to [MEDIUM] when frames are late again and again or the device
     * gets warm, and to [LOW] in battery saver mode or when the device is hot.
     */
    AUTO,

    /** Full resolution and light effects, at up to the requested frame rate. */
    HIGH,

    /** The liquid is drawn at half the width and height, at up to 60 frames per second. */
    MEDIUM,

    /** Like [MEDIUM], but without light and refraction, and at up to 30 frames per second. */
    LOW
}

/** Highest frame rate of a level, whatever the caller asks for. */
internal val LavaQuality.maxFps: Int
    get() = when (this) {
        LavaQuality.AUTO, LavaQuality.HIGH -> Int.MAX_VALUE
        LavaQuality.MEDIUM -> 60
        LavaQuality.LOW -> 30
    }

/** Resolution of the liquid relative to the screen. */
internal val LavaQuality.renderScale: Float
    get() = if (this == LavaQuality.MEDIUM || this == LavaQuality.LOW) 0.5f else 1f

/**
 * Picks the level for [LavaQuality.AUTO]. Goes down within seconds but up slowly, and ever more slowly if the higher
 * level keeps failing, so that the picture does not alternate between two levels.
 */
internal class LavaQualityGovernor {
    var level by mutableStateOf(LavaQuality.HIGH)
        private set

    var isPowerSaving = false
        set(value) {
            field = value
            update()
        }

    /** One of the `PowerManager.THERMAL_STATUS_*` constants. */
    var thermalStatus = 0
        set(value) {
            field = value
            update()
        }

    private var isLagging = false
    private var lastFrameNanos = 0L
    private var frames = 0
    private var lateFrames = 0
    private var lateWindows = 0
    private var retryAtNanos = 0L
    private var retrySeconds = FIRST_RETRY_SECONDS

    /** Registers a display frame that was requested right after the one before. */
    fun onFrame(frameTimeNanos: Long) {
        if (isLagging) {
            if (frameTimeNanos >= retryAtNanos) {
                isLagging = false
                forgetFrames()
                update()
            }
            return
        }
        val last = lastFrameNanos
        lastFrameNanos = frameTimeNanos
        if (last == 0L || level != LavaQuality.HIGH) return

        frames++
        if (frameTimeNanos - last > LATE_NANOS) lateFrames++
        if (frames < WINDOW_FRAMES) return

        lateWindows = if (lateFrames >= WINDOW_FRAMES * LATE_SHARE) lateWindows + 1 else 0
        frames = 0
        lateFrames = 0
        if (lateWindows >= LATE_WINDOWS) {
            isLagging = true
            retryAtNanos = frameTimeNanos + retrySeconds * 1_000_000_000L
            retrySeconds = (retrySeconds * 2).coerceAtMost(LAST_RETRY_SECONDS)
            update()
        }
    }

    /** The next frame does not follow directly on the last one, so the time between them says nothing. */
    fun onGap() {
        lastFrameNanos = 0L
    }

    private fun forgetFrames() {
        lastFrameNanos = 0L
        frames = 0
        lateFrames = 0
        lateWindows = 0
    }

    private fun update() {
        level = when {
            isPowerSaving || thermalStatus >= THERMAL_SEVERE -> LavaQuality.LOW
            isLagging || thermalStatus >= THERMAL_MODERATE -> LavaQuality.MEDIUM
            else -> LavaQuality.HIGH
        }
    }

    companion object {
        // Same values as in PowerManager, which only has them since API 29
        private const val THERMAL_MODERATE = 2
        private const val THERMAL_SEVERE = 3

        /** 1.5 frames at 60 Hz. Faster displays are not held to a higher standard. */
        private const val LATE_NANOS = 25_000_000L
        const val WINDOW_FRAMES = 60
        private const val LATE_SHARE = 0.2f
        private const val LATE_WINDOWS = 2
        const val FIRST_RETRY_SECONDS = 30L
        private const val LAST_RETRY_SECONDS = 480L
    }
}

/**
 * Tells all governors about battery saver mode and heat. They share one registration with the system, which takes too
 * long to repeat for every card that scrolls into a list. Main thread only.
 */
internal object LavaDeviceStatus {
    private val governors = mutableListOf<LavaQualityGovernor>()
    private var isPowerSaving = false
    private var thermalStatus = 0
    private var unregister: () -> Unit = {}

    fun add(governor: LavaQualityGovernor, context: Context) {
        if (governors.isEmpty()) unregister = register(context.applicationContext)
        governors += governor
        governor.isPowerSaving = isPowerSaving
        governor.thermalStatus = thermalStatus
    }

    fun remove(governor: LavaQualityGovernor) {
        governors -= governor
        if (governors.isEmpty()) unregister()
    }

    private fun register(context: Context): () -> Unit {
        // Not available in previews
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return {}

        fun readPowerSaving() {
            isPowerSaving = power.isPowerSaveMode
            governors.forEach { it.isPowerSaving = isPowerSaving }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = readPowerSaving()
        }
        context.registerReceiver(receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        readPowerSaving()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return { context.unregisterReceiver(receiver) }
        // Reports the current status right away, and is called on the main thread
        val listener = PowerManager.OnThermalStatusChangedListener { status ->
            thermalStatus = status
            governors.forEach { it.thermalStatus = status }
        }
        power.addThermalStatusListener(listener)
        return {
            context.unregisterReceiver(receiver)
            power.removeThermalStatusListener(listener)
        }
    }
}

/** A governor that knows about battery saver mode and heat for as long as it is part of the composition. */
@Composable
internal fun rememberLavaQualityGovernor(isActive: Boolean): LavaQualityGovernor {
    val context = LocalContext.current
    val governor = remember { LavaQualityGovernor() }
    DisposableEffect(isActive) {
        if (isActive) LavaDeviceStatus.add(governor, context)
        onDispose { if (isActive) LavaDeviceStatus.remove(governor) }
    }
    return governor
}
