package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val ControlAccent = Color(0xFF66BB6A)
val ControlColors = darkColorScheme(primary = ControlAccent, onPrimary = Color.Black)

@Composable
fun <T : Enum<T>> ChipChoice(
    label: String,
    options: List<T>,
    selected: T,
    nameOf: (T) -> String = { it.name.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase) },
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ControlLabel(label)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in options) {
                DemoChip(nameOf(option), active = option == selected, activeColor = Color(0xFF2E7D32)) { onSelect(option) }
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    decimals: Int = 2,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ControlLabel(label)
            Text("%.${decimals}f".format(value), color = ControlAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value, onChange, Modifier.semantics { contentDescription = label }, valueRange = range)
    }
}

@Composable
fun LabeledSwitch(label: String, isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(isOn, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ControlLabel(label)
        Switch(checked = isOn, onCheckedChange = null)
    }
}

@Composable
private fun ControlLabel(text: String) = Text(text, color = Color.White.copy(0.8f), fontSize = 13.sp)
