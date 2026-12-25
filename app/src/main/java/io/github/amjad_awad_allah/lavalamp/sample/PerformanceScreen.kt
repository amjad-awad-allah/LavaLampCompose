package io.github.amjad_awad_allah.lavalamp.sample

import android.app.Activity
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaCard
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaQuality
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

private enum class Scenario(val label: String, val quality: LavaQuality?) {
    HIGH("Lamp, high", LavaQuality.HIGH),
    MEDIUM("Lamp, medium", LavaQuality.MEDIUM),
    LOW("Lamp, low", LavaQuality.LOW),
    CARDS("10 cards, scrolling", null)
}

/** Shows every quality level for a few seconds and reports what it cost on this device. */
@Composable
fun PerformanceScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val activity = LocalActivity.current
    var running by remember { mutableStateOf<Scenario?>(null) }
    val results = remember { mutableStateListOf<String>() }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when (val scenario = running) {
            null -> {}
            Scenario.CARDS -> ScrollingCards()
            else -> LavaLamp(sensorReactive = false, quality = scenario.quality ?: LavaQuality.AUTO)
        }
        Column(
            Modifier.safeDrawingPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            if (running == null) {
                TextButton(onClick = onBack) { Text("Back") }
                Text(
                    "Takes about a minute. Unplug the charger, turn off battery saver, and do not touch the screen.",
                    color = Color.White
                )
                Button(onClick = { results.clear(); running = Scenario.HIGH }) { Text("Start") }
                if (results.isNotEmpty()) {
                    Text(
                        "${Build.MODEL}, Android ${Build.VERSION.RELEASE}\n\n" + results.joinToString("\n\n"),
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp
                    )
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

    LaunchedEffect(running) {
        val scenario = running ?: return@LaunchedEffect
        if (activity == null) return@LaunchedEffect
        delay(3000) // Let the new picture and the battery reading settle
        results += "${scenario.label}\n${measure(activity)}"
        running = Scenario.entries.getOrNull(scenario.ordinal + 1)
    }
}

@Composable
private fun ScrollingCards() {
    val list = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Low enough for about ten to be visible at once
        items(60) { index ->
            LavaCard(Modifier.fillMaxWidth().height(72.dp)) { color -> Text("Card $index", color = color) }
        }
    }
    LaunchedEffect(list) {
        var distance = 1500f
        while (isActive) {
            list.animateScrollBy(distance)
            distance = -distance
        }
    }
}

/** Watches the frames of the window for ten seconds. */
private suspend fun measure(activity: Activity): String {
    val totals = mutableListOf<Long>()
    val gpu = mutableListOf<Long>()
    val currents = mutableListOf<Long>()
    val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        // The object is reused, so the numbers are read right away
        totals += metrics.getMetric(FrameMetrics.TOTAL_DURATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) gpu += metrics.getMetric(FrameMetrics.GPU_DURATION)
    }
    val battery = activity.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val seconds = 10
    activity.window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper()))
    try {
        repeat(seconds) {
            delay(1000)
            currents += abs(battery.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW))
        }
    } finally {
        activity.window.removeOnFrameMetricsAvailableListener(listener)
    }
    if (totals.isEmpty()) return "no frames"
    totals.sort()
    return buildString {
        append("frames/s ${totals.size / seconds}\n")
        append("frame ms %.1f, slowest 5%% %.1f".format(totals.average() / 1e6, totals[totals.size * 95 / 100] / 1e6))
        if (gpu.isNotEmpty()) append("\ngpu ms   %.1f".format(gpu.average() / 1e6))
        // Some devices report milliamperes instead of the documented microamperes
        val current = currents.average().let { if (it > 20_000) it / 1000 else it }
        append("\nbattery  %.0f mA".format(current))
    }
}
