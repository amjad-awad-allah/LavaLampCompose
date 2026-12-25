package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaCard
import io.github.amjad_awad_allah.lavalamp.LavaCardDefaults
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaLoadingIndicator
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class Palette(val label: String, val style: LavaLampStyle?) {
    THEME("App theme", null), CYBERPUNK("Cyberpunk", LavaLampStyle.CYBERPUNK), VOLCANIC("Volcanic", LavaLampStyle.VOLCANIC)
}

/** The basic components in the colors of a dark or light theme. */
@Composable
fun ComponentsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var isLight by remember { mutableStateOf(false) }
    var isCalm by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(Palette.THEME) }

    DarkSystemBarIcons(isLight)
    MaterialTheme(colorScheme = if (isLight) lightColorScheme() else SampleColors) {
        val scheme = MaterialTheme.colorScheme
        val palette = selected.style?.colors ?: listOf(scheme.primary, scheme.tertiary, scheme.secondary)

        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.navigationBarsPadding()) {
                ScreenHeader("Button, Card, and Loading", "Tap them, or change their colors", onBack)
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Section("Button") { Buttons(palette, isCalm) }
                    Section("Card") { Cards(palette, isCalm) }
                    Section("Loading indicator") { LoadingIndicators(palette, isCalm) }
                    Section("Settings") {
                        ChipChoice("Colors", Palette.entries, selected, nameOf = { it.label }) { selected = it }
                        LabeledSwitch("Light theme", isLight, palette, isCalm) { isLight = it }
                        LabeledSwitch("Reduced motion", isCalm, palette, isCalm) { isCalm = it }
                    }
                }
            }
        }
    }
}

/** The other screens are dark and need light icons, so those come back when this one leaves. */
@Composable
private fun DarkSystemBarIcons(isOn: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, isOn) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = isOn
        controller.isAppearanceLightNavigationBars = isOn
        onDispose {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }
}

@Composable
private fun Cards(palette: List<Color>, isCalm: Boolean) {
    val colors = remember(palette) { LavaCardDefaults.colors(palette) }
    LavaCard(Modifier.fillMaxWidth(), colors = colors, reducedMotion = isCalm) { color ->
        Text("Balance", color = color)
        Text("$ 1,240.00", color = color, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))
        Text("Updated a minute ago", color = color, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LoadingIndicators(palette: List<Color>, isCalm: Boolean) {
    var progress by remember { mutableFloatStateOf(0.4f) }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        for (size in listOf(24.dp, 48.dp, 80.dp)) {
            LavaLoadingIndicator(Modifier.size(size), colors = palette, reducedMotion = isCalm)
        }
        LavaLoadingIndicator(progress = { progress }, Modifier.size(80.dp), colors = palette, reducedMotion = isCalm)
    }
    LabeledSlider(
        label = "Progress of the last one",
        value = progress,
        range = 0f..1f,
        valueText = "${(progress * 100).roundToInt()} %",
        colors = palette,
        reducedMotion = isCalm
    ) { progress = it }
}

@Composable
private fun Buttons(palette: List<Color>, isCalm: Boolean) {
    val colors = remember(palette) { LavaButtonDefaults.colors(palette) }
    var clicks by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    LaunchedEffect(isSaving) {
        if (isSaving) {
            delay(2500)
            isSaving = false
        }
    }

    LavaButton(onClick = { clicks++ }, Modifier.fillMaxWidth(), colors = colors, reducedMotion = isCalm) { color ->
        Text("Clicked $clicks times", color = color)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LavaButton(
            onClick = { isSaving = true },
            enabled = !isSaving,
            shape = RoundedCornerShape(16.dp),
            colors = colors,
            reducedMotion = isCalm
        ) { color -> Text(if (isSaving) "Saving" else "Save", color = color) }
        if (isSaving) LavaLoadingIndicator(Modifier.size(32.dp), colors = palette, reducedMotion = isCalm)
        LavaButton(onClick = {}, enabled = false, colors = colors) { color -> Text("Disabled", color = color) }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(4.dp))
    Text(title, style = MaterialTheme.typography.titleMedium)
    content()
}
