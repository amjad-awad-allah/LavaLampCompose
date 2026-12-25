package io.github.amjad_awad_allah.lavalamp.sample

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaGlassStyle
import io.github.amjad_awad_allah.lavalamp.LavaGravity
import io.github.amjad_awad_allah.lavalamp.LavaLampState
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaPhysicsConfig
import io.github.amjad_awad_allah.lavalamp.LavaQuality
import io.github.amjad_awad_allah.lavalamp.LavaShaderConfig
import io.github.amjad_awad_allah.lavalamp.LavaViscosity
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class Topic(val label: String) { PRESETS("Presets"), LIQUID("Liquid"), MOTION("Motion"), LOOK("Look"), ACTIONS("Actions") }

@Composable
fun LampDesignerScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var settings by remember { mutableStateOf(LampPreset.CLASSIC.settings) }
    var topic by remember { mutableStateOf(Topic.PRESETS) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val lava = rememberLavaLampState()

    // The controls sit below the lamp instead of on it, so that every change can be seen
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Lamp Designer", "Shape a lamp, then copy its code", onBack)
        LavaLamp(settings, Modifier.fillMaxWidth().weight(1f).clipToBounds().onSizeChanged { size = it }, lava)
        TabRow(selectedTabIndex = topic.ordinal) {
            for (option in Topic.entries) {
                Tab(
                    selected = topic == option,
                    onClick = { topic = option }
                ) {
                    // Without the side padding of the text parameter, which leaves too little room on a narrow screen
                    Text(option.label, Modifier.padding(vertical = 14.dp), fontSize = 13.sp, maxLines = 1, softWrap = false)
                }
            }
        }
        // Each topic starts at its top
        key(topic) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.7f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (topic) {
                    Topic.PRESETS -> Presets(settings) { settings = it }
                    Topic.LIQUID -> LiquidControls(settings) { settings = it }
                    Topic.MOTION -> MotionControls(settings) { settings = it }
                    Topic.LOOK -> LookControls(settings) { settings = it }
                    Topic.ACTIONS -> Actions(lava, size)
                }
            }
        }
        CopyCodeButton(settings, Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth())
    }
}

@Composable
private fun CopyCodeButton(settings: LampSettings, modifier: Modifier) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf<LampSettings?>(null) }
    LaunchedEffect(copied) {
        delay(2500)
        copied = null
    }
    Button(
        onClick = {
            clipboard.setText(AnnotatedString(settings.toKotlin()))
            copied = settings
        },
        modifier = modifier
    ) {
        Text(if (copied == settings) "Copied" else "Copy code", fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Presets(settings: LampSettings, onChange: (LampSettings) -> Unit) {
    for (preset in LampPreset.entries) {
        val isSelected = settings == preset.settings
        Surface(
            selected = isSelected,
            onClick = { onChange(preset.settings) },
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(0.25f) else Color.White.copy(0.06f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(preset.label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(preset.description, color = Color.White.copy(0.65f), fontSize = 12.sp)
            }
        }
    }
}

/** What an app can do with a lamp that is on screen, through its state. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(lava: LavaLampState, size: IntSize) {
    Text("Your app can do this at any time with rememberLavaLampState()", color = LocalContentColor.current.copy(0.85f), fontSize = 14.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DemoChip(if (lava.isPaused) "Resume" else "Pause", active = lava.isPaused) { if (it) lava.pause() else lava.resume() }
        DemoChip("Add a blob", active = false) { lava.addBlob(Offset(size.width / 2f, size.height / 2f)) }
        DemoChip("Shake", active = false) { lava.shake() }
        DemoChip("Start over", active = false) { lava.reset() }
    }
}

@Composable
private fun LiquidControls(settings: LampSettings, onChange: (LampSettings) -> Unit) {
    val appearance = settings.appearance
    ChipChoice("Viscosity", LavaViscosity.entries, appearance.viscosity) { onChange(settings.copy(appearance = appearance.copy(viscosity = it))) }
    LabeledSlider("Blobs", settings.blobCount.toFloat(), 1f..30f, "%.0f".format(settings.blobCount.toFloat())) { onChange(settings.copy(blobCount = it.roundToInt())) }
    LabeledSlider("Blob size", settings.blobScale, 0.5f..2.5f) { onChange(settings.copy(blobScale = it)) }
    LabeledSwitch("Mix colors on touch", settings.mixesColors) { onChange(settings.copy(mixesColors = it)) }
    LabeledSwitch("Glowing dust", settings.hasParticles) { onChange(settings.copy(hasParticles = it)) }
}

@Composable
private fun MotionControls(settings: LampSettings, onChange: (LampSettings) -> Unit) {
    val physics = settings.physics
    val forces = physics.forces
    fun change(forces: LavaPhysicsConfig) = onChange(settings.copy(physics = physics.copy(forces = forces)))

    ChipChoice("Gravity", LavaGravity.entries, settings.gravityMode) { onChange(settings.copy(gravityMode = it)) }
    LabeledSlider("Speed", settings.speed, 0f..3f) { onChange(settings.copy(speed = it)) }
    LabeledSlider("Flow", physics.flowIntensity, 0f..1f) { onChange(settings.copy(physics = physics.copy(flowIntensity = it))) }
    LabeledSlider("Pulse", physics.pulseSpeed, 0f..5f) { onChange(settings.copy(physics = physics.copy(pulseSpeed = it))) }
    LabeledSwitch("Touch", settings.interactive) { onChange(settings.copy(interactive = it)) }
    if (settings.interactive) LabeledSlider("Touch strength", forces.touchInfluence, 0f..3f) { change(forces.copy(touchInfluence = it)) }
    LabeledSwitch("Tilt and shake", settings.sensorReactive) { onChange(settings.copy(sensorReactive = it)) }
    if (settings.sensorReactive) LabeledSlider("Shake strength", forces.shakeInfluence, 0f..3f) { change(forces.copy(shakeInfluence = it)) }
    LabeledSlider("Damping", forces.damping, 0.8f..1f) { change(forces.copy(damping = it)) }
    LabeledSlider("Repulsion", forces.softRepulsion, 0f..300f, "%.0f".format(forces.softRepulsion)) { change(forces.copy(softRepulsion = it.roundToInt().toFloat())) }
}

@Composable
private fun LookControls(settings: LampSettings, onChange: (LampSettings) -> Unit) {
    val appearance = settings.appearance
    val shader = appearance.shader
    val isBottle = settings.containerMode == LavaContainerMode.GLASS_BOTTLE
    fun change(shader: LavaShaderConfig) = onChange(settings.copy(appearance = appearance.copy(shader = shader)))

    ChipChoice("Colors", LavaLampStyle.entries, settings.style) { onChange(settings.copy(style = it)) }
    ChipChoice("Container", LavaContainerMode.entries, settings.containerMode) { onChange(settings.copy(containerMode = it)) }
    if (isBottle) {
        ChipChoice("Glass", LavaGlassStyle.entries, appearance.glassStyle) { onChange(settings.copy(appearance = appearance.copy(glassStyle = it))) }
        if (appearance.glassStyle == LavaGlassStyle.REALISTIC_3D) {
            LabeledSwitch("Grain on the glass", appearance.noiseOverlay) { onChange(settings.copy(appearance = appearance.copy(noiseOverlay = it))) }
        }
    }
    ChipChoice("Quality", LavaQuality.entries, settings.quality) { onChange(settings.copy(quality = it)) }
    LabeledSlider("Rotation", appearance.rotation, 0f..180f, "%.0f".format(appearance.rotation)) { onChange(settings.copy(appearance = appearance.copy(rotation = it.roundToInt().toFloat()))) }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Text("Light on the liquid needs Android 13", color = Color.White.copy(0.65f), fontSize = 12.sp)
        return
    }
    LabeledSwitch("Light on the liquid", shader.enabled) { change(shader.copy(enabled = it)) }
    if (shader.enabled) {
        LabeledSlider("Refraction", shader.refractionStrength, 0f..30f) { change(shader.copy(refractionStrength = it)) }
        LabeledSlider("Shine", shader.specularIntensity, 0f..2f) { change(shader.copy(specularIntensity = it)) }
        LabeledSlider("Sharpness of the shine", shader.specularPower, 5f..100f, "%.0f".format(shader.specularPower)) { change(shader.copy(specularPower = it.roundToInt().toFloat())) }
        LabeledSlider("Light from left or right", shader.lightDirectionX, -2f..2f) { change(shader.copy(lightDirectionX = it)) }
        LabeledSlider("Light from above or below", shader.lightDirectionY, -2f..2f) { change(shader.copy(lightDirectionY = it)) }
    }
}
