package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaCard
import io.github.amjad_awad_allah.lavalamp.LavaCardDefaults
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaLoadingIndicator
import io.github.amjad_awad_allah.lavalamp.LavaQuality
import io.github.amjad_awad_allah.lavalamp.LavaSlider
import io.github.amjad_awad_allah.lavalamp.LavaSwitch
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState
import kotlinx.coroutines.delay

/** The ready-made components in the colors of a light or dark theme. */
@Composable
fun ComponentsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val startsDark = isSystemInDarkTheme()
    var isDark by remember { mutableStateOf(startsDark) }
    var isCalm by remember { mutableStateOf(false) }
    // null follows the theme
    var style by remember { mutableStateOf<LavaLampStyle?>(null) }

    DarkSystemBarIcons(!isDark)
    MaterialTheme(colorScheme = if (isDark) darkColorScheme() else lightColorScheme()) {
        val scheme = MaterialTheme.colorScheme
        val palette = style?.colors ?: listOf(scheme.primary, scheme.tertiary, scheme.secondary)

        Surface(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).safeDrawingPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(onClick = onBack) { Text("Back") }
                Toggle("Dark theme", isDark, palette) { isDark = it }
                Toggle("Reduced motion", isCalm, palette) { isCalm = it }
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
                Section("Control from code") { ControlledLamp(palette, isCalm) }
                Section("Card") { Cards(palette, isCalm) }
                Section("Loading indicator") { LoadingIndicators(palette, isCalm) }
                Section("Button") { Buttons(palette, isCalm) }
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
private fun ControlledLamp(palette: List<Color>, isCalm: Boolean) {
    val lava = rememberLavaLampState()
    val scheme = MaterialTheme.colorScheme
    var quality by remember { mutableStateOf(LavaQuality.AUTO) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    LavaLamp(
        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(24.dp)).onSizeChanged { size = it },
        blobCount = 5,
        reducedMotion = isCalm,
        colors = LavaLampColors(blobs = palette, background = scheme.surfaceVariant),
        quality = quality,
        state = lava
    )
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(
            onClick = { if (lava.isPaused) lava.resume() else lava.pause() },
            label = { Text(if (lava.isPaused) "Resume" else "Pause") }
        )
        AssistChip(onClick = { lava.addBlob(Offset(size.width / 2f, size.height / 2f)) }, label = { Text("Add blob") })
        AssistChip(onClick = lava::shake, label = { Text("Shake") })
        AssistChip(onClick = lava::reset, label = { Text("Reset") })
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in LavaQuality.entries) {
            FilterChip(
                selected = quality == option,
                onClick = { quality = option },
                label = { Text(option.name.lowercase().replaceFirstChar(Char::uppercase)) }
            )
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
    LavaSlider(
        value = progress,
        onValueChange = { progress = it },
        modifier = Modifier.semantics { contentDescription = "Progress" },
        colors = palette,
        reducedMotion = isCalm
    )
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
private fun Toggle(label: String, isOn: Boolean, palette: List<Color>, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.toggleable(isOn, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f))
        LavaSwitch(checked = isOn, onCheckedChange = null, colors = palette)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(4.dp))
    Text(title, style = MaterialTheme.typography.titleMedium)
    content()
}
