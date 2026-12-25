package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaSlider
import io.github.amjad_awad_allah.lavalamp.LavaSwitch

/** The look that all screens share. */
val SampleColors = darkColorScheme(
    primary = Color(0xFFB79CFF),
    onPrimary = Color(0xFF21104A),
    background = Color(0xFF110D1C),
    onBackground = Color(0xFFF1ECFA),
    surface = Color(0xFF110D1C),
    onSurface = Color(0xFFF1ECFA),
    onSurfaceVariant = Color(0xFFE0D8EE),
    surfaceVariant = Color(0xFF241D36),
    surfaceContainerHighest = Color(0xFF241D36)
)

private val SelectedChip = Color(0xFF6D3FE0)
private val ControlLiquid = listOf(Color(0xFFB79CFF), Color(0xFF6D3FE0))

/** What a screen is called and what to do there. */
@Composable
fun ScreenHeader(
    title: String,
    instruction: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backModifier: Modifier = Modifier
) {
    val color = LocalContentColor.current
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = backModifier
                .size(48.dp)
                .clip(CircleShape)
                .background(color.copy(0.12f))
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center
        ) {
            Text("←", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clearAndSetSemantics {})
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
            Text(instruction, color = color.copy(0.75f), fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.size(48.dp)) // As wide as the back button, to keep the title centered
    }
}

@Composable
fun DemoChip(text: String, active: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        selected = active,
        onClick = { onToggle(!active) },
        shape = RoundedCornerShape(20.dp),
        color = if (active) SelectedChip else Color(0xFF1C162B).copy(alpha = 0.85f),
        contentColor = Color.White,
        border = BorderStroke(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.2f)),
        modifier = Modifier.height(42.dp)
    ) {
        Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(text, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

@Composable
fun <T> ChipChoice(label: String, options: List<T>, selected: T, nameOf: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ControlLabel(label)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in options) DemoChip(nameOf(option), active = option == selected) { onSelect(option) }
        }
    }
}

@Composable
fun <T : Enum<T>> ChipChoice(label: String, options: List<T>, selected: T, onSelect: (T) -> Unit) =
    ChipChoice(label, options, selected, { it.readableName() }, onSelect)

fun Enum<*>.readableName(): String = name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase).replace("2d", "2D").replace("3d", "3D")

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String = "%.2f".format(value),
    enabled: Boolean = true,
    steps: Int = 0,
    colors: List<Color> = ControlLiquid,
    reducedMotion: Boolean = false,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ControlLabel(label, Modifier.weight(1f))
            Text(valueText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        LavaSlider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
            enabled = enabled,
            valueRange = range,
            steps = steps,
            colors = colors,
            reducedMotion = reducedMotion
        )
    }
}

/** The whole row is the switch, so that it is easy to hit and is read out with its label. */
@Composable
fun LabeledSwitch(
    label: String,
    isOn: Boolean,
    colors: List<Color> = ControlLiquid,
    reducedMotion: Boolean = false,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ControlLabel(label, Modifier.weight(1f))
        LavaSwitch(checked = isOn, onCheckedChange = null, colors = colors, reducedMotion = reducedMotion)
    }
}

@Composable
private fun ControlLabel(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = LocalContentColor.current.copy(0.85f), fontSize = 14.sp)
