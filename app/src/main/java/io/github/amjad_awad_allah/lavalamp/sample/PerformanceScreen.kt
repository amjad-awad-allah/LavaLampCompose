package io.github.amjad_awad_allah.lavalamp.sample

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaCard
import io.github.amjad_awad_allah.lavalamp.LavaCardDefaults
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaQuality
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class Scenario(val label: String) {
    PAUSED("Lamp, paused"),
    HIGH("Lamp, high"),
    MEDIUM("Lamp, medium"),
    LOW("Lamp, low"),
    CARDS("Cards"),
    PLAIN_SCROLLING("Plain cards, scrolling"),
    SCROLLING("Cards, scrolling")
}

/** Everything is measured twice, in mirrored order, so that a phone that gets warmer does not favor one of them. */
private val Schedule = Scenario.entries + Scenario.entries.reversed()

private const val SETTLE_MILLIS = 3000L
private const val MEASURE_SECONDS = 10

/** What was seen of one scenario, over all its runs. */
private class Measurement {
    var seconds = 0
    val refreshes = HashSet<Long>()
    val totals = mutableListOf<Long>()
    val gpu = mutableListOf<Long>()
    val ui = mutableListOf<Long>()
    var refreshRate = 0f
    val currents = mutableListOf<Long>()
}

/** Shows every quality level for a few seconds and reports what it cost on this device. */
@Composable
fun PerformanceScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val activity = LocalActivity.current
    var step by remember { mutableIntStateOf(-1) }
    val running = Schedule.getOrNull(step)
    var report by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        when (running) {
            null -> {}
            Scenario.CARDS -> key(step) { Cards(isScrolling = false) }
            Scenario.PLAIN_SCROLLING -> key(step) { Cards(isScrolling = true, isPlain = true) }
            Scenario.SCROLLING -> key(step) { Cards(isScrolling = true) }
            else -> key(step) {
                LavaLamp(
                    sensorReactive = false,
                    quality = when (running) {
                        Scenario.MEDIUM -> LavaQuality.MEDIUM
                        Scenario.LOW -> LavaQuality.LOW
                        else -> LavaQuality.HIGH
                    },
                    state = rememberLavaLampState(initiallyPaused = running == Scenario.PAUSED)
                )
            }
        }
        if (running == null) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenHeader("Performance Test", "Press Start and wait three minutes", onBack)
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("The test shows lamps and scrolling lists by itself, and reports the results here after three minutes.")
                    Text("Before you start, unplug the charger and turn off battery saver. Do not touch the screen until it is done.")
                    Button(onClick = { step = 0 }, Modifier.fillMaxWidth()) { Text(if (report.isEmpty()) "Start" else "Start again") }
                    if (report.isNotEmpty()) {
                        Text("More frames per second are better. Fewer milliseconds and milliamperes are better.")
                        Text(report, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    // The test takes longer than many screen timeouts
    val view = LocalView.current
    DisposableEffect(view, running != null) {
        view.keepScreenOn = running != null
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(running != null) {
        if (running == null || activity == null) return@LaunchedEffect
        val measurements = Scenario.entries.associateWith { Measurement() }
        for (index in Schedule.indices) {
            step = index
            delay(SETTLE_MILLIS)
            measure(activity, measurements.getValue(Schedule[index]))
        }
        val isDebuggable = activity.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        report = "${Build.MODEL}, Android ${Build.VERSION.RELEASE}, ${if (isDebuggable) "debug build (slower)" else "release build"}\n\n" +
            measurements.entries.joinToString("\n\n") { (scenario, measurement) -> "${scenario.label}\n${measurement.describe()}" }
        step = -1
    }
}

@Composable
private fun Cards(isScrolling: Boolean, isPlain: Boolean = false) {
    val list = rememberLazyListState()
    val density = LocalDensity.current
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Low enough for about ten to be visible at once
        items(60) { index ->
            val modifier = Modifier.fillMaxWidth().height(72.dp)
            if (isPlain) {
                Box(modifier.clip(LavaCardDefaults.Shape).background(Color.DarkGray).padding(LavaCardDefaults.ContentPadding)) {
                    Text("Card $index", color = Color.White)
                }
            } else {
                LavaCard(modifier) { color -> Text("Card $index", color = color) }
            }
        }
    }
    LaunchedEffect(list, isScrolling) {
        // At a constant speed, so that every refresh of the display needs a new frame
        var distance = with(density) { 2000.dp.toPx() }
        while (isScrolling) {
            list.animateScrollBy(distance, tween(durationMillis = 2000, easing = LinearEasing))
            distance = -distance
        }
    }
}

/** The part of a frame that runs on the main thread, where compositions happen. */
private val UiWork = listOf(
    FrameMetrics.INPUT_HANDLING_DURATION,
    FrameMetrics.ANIMATION_DURATION,
    FrameMetrics.LAYOUT_MEASURE_DURATION,
    FrameMetrics.DRAW_DURATION
)

/** Adds what the window does in the next seconds to [result]. */
private suspend fun measure(activity: Activity, result: Measurement) {
    val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        // Some devices report a frame twice. The object is reused, so the numbers are read right away.
        val isNew = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            result.refreshes.add(metrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP))
        if (isNew) {
            result.totals += metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            result.ui += UiWork.sumOf { metrics.getMetric(it) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) result.gpu += metrics.getMetric(FrameMetrics.GPU_DURATION)
        }
    }
    val battery = activity.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    activity.window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper()))
    try {
        repeat(MEASURE_SECONDS * 4) {
            delay(250)
            val current = battery.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            if (current != Long.MIN_VALUE) result.currents += abs(current) // Otherwise not supported
        }
    } finally {
        activity.window.removeOnFrameMetricsAvailableListener(listener)
    }
    result.seconds += MEASURE_SECONDS
    result.refreshRate = activity.window.decorView.display?.refreshRate ?: 0f
}

private fun Measurement.describe(): String = buildString {
    append("frames/s %.0f of %.0f".format(totals.size / seconds.toFloat(), refreshRate))
    if (totals.isNotEmpty()) {
        append("\nframe ms ${totals.averageAndSlowest()}")
        append("\nmain thread ms ${ui.averageAndSlowest()}")
    }
    if (gpu.isNotEmpty()) {
        append("\ngpu ms per frame %.1f, per second %.0f".format(gpu.average() / 1e6, gpu.sum() / 1e6 / seconds))
    }
    // Some devices report milliamperes instead of the documented microamperes. The median ignores short peaks.
    if (currents.isEmpty()) return@buildString
    currents.sort()
    val current = currents[currents.size / 2].let { if (it > 20_000) it / 1000 else it }
    append("\nbattery $current mA")
}

private fun List<Long>.averageAndSlowest(): String =
    "%.1f, slowest 5%% %.1f".format(average() / 1e6, sorted()[size * 95 / 100] / 1e6)
