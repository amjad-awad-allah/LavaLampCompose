package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaLoadingIndicator
import kotlinx.coroutines.delay

/** The ready-made components of 2.7 in the colors of a light or dark theme. */
@Composable
fun ComponentsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val startsDark = isSystemInDarkTheme()
    var isDark by remember { mutableStateOf(startsDark) }
    var isCalm by remember { mutableStateOf(false) }
    // null follows the theme
    var style by remember { mutableStateOf<LavaLampStyle?>(null) }

    MaterialTheme(colorScheme = if (isDark) darkColorScheme() else lightColorScheme()) {
        val scheme = MaterialTheme.colorScheme
        val palette = style?.colors ?: listOf(scheme.primary, scheme.tertiary, scheme.secondary)

        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = onBack) { Text("Back") }
                Toggle("Dark theme", isDark) { isDark = it }
                Toggle("Reduced motion", isCalm) { isCalm = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (option in listOf(null, LavaLampStyle.CYBERPUNK, LavaLampStyle.VOLCANIC)) {
                        FilterChip(
                            selected = style == option,
                            onClick = { style = option },
                            label = { Text(option?.name?.lowercase()?.replaceFirstChar(Char::uppercase) ?: "Theme") }
                        )
                    }
                }

                Section("Theme colors") {
                    LavaLamp(
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(24.dp)),
                        blobCount = 6,
                        speed = 0.6f,
                        containerMode = LavaContainerMode.AMBIENT_BACKGROUND,
                        reducedMotion = isCalm,
                        colors = LavaLampColors(blobs = palette, background = scheme.surfaceVariant)
                    )
                }
                Section("Loading indicator") { LoadingIndicators(palette, isCalm) }
                Section("Button") { Buttons(palette, isCalm) }
            }
        }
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
    Slider(value = progress, onValueChange = { progress = it })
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
private fun Toggle(label: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = isOn, onCheckedChange = onChange)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(4.dp))
    Text(title, style = MaterialTheme.typography.titleMedium)
    content()
}
