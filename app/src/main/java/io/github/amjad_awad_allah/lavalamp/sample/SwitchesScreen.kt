package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaNavigationBar
import io.github.amjad_awad_allah.lavalamp.LavaNavigationBarDefaults
import kotlin.math.roundToInt

private val Speeds = listOf("Still", "Slow", "Medium", "Fast")

@Stable
private class Room(val emoji: String, val name: String, val colors: List<Color>, isOn: Boolean, brightness: Float) {
    var isOn by mutableStateOf(isOn)
    var brightness by mutableFloatStateOf(brightness)
    var speed by mutableFloatStateOf(1f)
}

/** The lamps of a home, each with its own colors: a navigation bar for the rooms, switches, and sliders. */
@Composable
fun SwitchesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val rooms = remember {
        listOf(
            Room("🛋️", "Living", listOf(Color(0xFFFF4F8B), Color(0xFF7C4DFF), Color(0xFF00E5FF)), isOn = true, brightness = 0.8f),
            Room("🍳", "Kitchen", listOf(Color(0xFFFF9100), Color(0xFFFF3D00), Color(0xFFFFD740)), isOn = true, brightness = 0.5f),
            Room("🛏️", "Bedroom", listOf(Color(0xFF7986FF), Color(0xFF3D5AFE), Color(0xFFB388FF)), isOn = false, brightness = 0.3f),
            Room("🌿", "Garden", listOf(Color(0xFF00E676), Color(0xFF00897B), Color(0xFFC6FF00)), isOn = true, brightness = 1f)
        )
    }
    var selected by remember { mutableIntStateOf(0) }
    val room = rooms[selected]

    Surface(Modifier.fillMaxSize()) {
        Column {
            ScreenHeader("Switches and Sliders", "Pick a room, then set its lamp", onBack)
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Another room has other controls, so nothing should flow from the values of the last one
                key(room) {
                    RoomLamp(room)
                    LabeledSwitch("Lamp", room.isOn, room.colors) { room.isOn = it }
                    LabeledSlider(
                        label = "Brightness",
                        value = room.brightness,
                        range = 0f..1f,
                        valueText = "${(room.brightness * 100).roundToInt()} %",
                        enabled = room.isOn,
                        colors = room.colors
                    ) { room.brightness = it }
                    LabeledSlider(
                        label = "Movement",
                        value = room.speed,
                        range = 0f..Speeds.lastIndex.toFloat(),
                        valueText = Speeds[room.speed.roundToInt()],
                        enabled = room.isOn,
                        steps = Speeds.size - 2,
                        colors = room.colors
                    ) { room.speed = it }
                }
            }
            LavaNavigationBar(
                selectedIndex = selected,
                itemCount = rooms.size,
                onItemClick = { selected = it },
                colors = LavaNavigationBarDefaults.colors(room.colors),
                contentPadding = WindowInsets.navigationBars.asPaddingValues()
            ) { index, contentColor ->
                Text(rooms[index].emoji, fontSize = 20.sp)
                Text(rooms[index].name, color = contentColor, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RoomLamp(room: Room) {
    LavaLamp(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(28.dp))
            .graphicsLayer { alpha = if (room.isOn) 0.25f + 0.75f * room.brightness else 0.08f },
        blobCount = 6,
        speed = room.speed * 0.5f,
        containerMode = LavaContainerMode.AMBIENT_BACKGROUND,
        colors = LavaLampColors(blobs = room.colors, background = Color(0xFF1B1B2B))
    )
}
