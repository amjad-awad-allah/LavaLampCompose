package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** [uses] names the composables of the library that the screen is about. */
private class Demo(val screen: Screen, val emoji: String, val title: String, val description: String, val uses: String? = null)

private class Section(val title: String, val description: String, val accent: Color, val demos: List<Demo>)

private val Sections = listOf(
    Section(
        "Example screens", "What liquid can look like in a finished app", Color(0xFFFF6FA3),
        listOf(
            Demo(Screen.MUSIC, "🎵", "Music Player", "The background moves with the song and has the colors of its cover"),
            Demo(Screen.LOGIN, "🔐", "Sign In", "Liquid flows around the form while you type"),
            Demo(Screen.INCOMING_CALL, "📞", "Incoming Call", "Answer or decline by pulling one liquid into the other", "LavaSplitChoice"),
            Demo(Screen.PIN, "🔢", "PIN Lock", "Each digit is a drop, and a wrong PIN shakes them", "LavaPinField")
        )
    ),
    Section(
        "Components", "Ready-made parts for your own screens", Color(0xFFB79CFF),
        listOf(
            Demo(Screen.COMPONENTS, "🧩", "Button, Card, and Loading", "The basic parts, in colors you choose", "LavaButton, LavaCard, LavaLoadingIndicator"),
            Demo(Screen.SWITCHES, "🎛️", "Switches and Sliders", "Control the lamps in four rooms", "LavaSwitch, LavaSlider, LavaNavigationBar"),
            Demo(Screen.FLOATING_MENU, "➕", "Floating Menu", "One button that splits into a drop for each action", "LavaFloatingMenu"),
            Demo(Screen.PULL_TO_REFRESH, "💧", "Pull to Refresh", "Pull a drop off the edge of a list to reload it", "LavaPullToRefresh"),
            Demo(Screen.TRANSITION, "🌊", "Screen Transition", "Liquid covers one screen and uncovers the next", "LavaTransition"),
            Demo(Screen.LOGO, "✨", "Liquid Logo", "Drops gather to form an icon, and melt again", "LavaLogo")
        )
    ),
    Section(
        "Make your own", "Try out the liquid itself", Color(0xFF4DD0C0),
        listOf(
            Demo(Screen.LAMP_DESIGNER, "🎨", "Lamp Designer", "Change colors, movement, and light, then copy the code", "LavaLamp"),
            Demo(Screen.LIQUID_IMAGES, "🖼️", "Liquid Images", "Let your own images float and melt, or bend a picture", "LavaMode.Png, LavaFluidImage"),
            Demo(Screen.PERFORMANCE, "⏱️", "Performance Test", "Measure how smoothly the liquid runs on this phone")
        )
    )
)

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E1236), MaterialTheme.colorScheme.background))),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = insets.calculateTopPadding() + 20.dp,
            bottom = insets.calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Title() }
        item { PresetLamp() }
        for (section in Sections) section(section, onNavigate)
    }
}

private fun LazyListScope.section(section: Section, onNavigate: (Screen) -> Unit) {
    item {
        Column(Modifier.padding(top = 24.dp)) {
            Text(
                text = section.title,
                color = section.accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(section.description, color = Color.White.copy(0.7f), fontSize = 13.sp)
        }
    }
    items(section.demos) { demo -> NavCard(demo, section.accent) { onNavigate(demo.screen) } }
}

@Composable
private fun Title() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp))) {
            // Launchers also show only the middle two thirds of these layers
            for (layer in listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground)) {
                Image(painterResource(layer), contentDescription = null, modifier = Modifier.fillMaxSize().scale(1.5f))
            }
        }
        Column {
            Text("LavaLamp", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text("Living liquid for Jetpack Compose", color = Color.White.copy(0.7f), fontSize = 13.sp)
        }
    }
}

/** One lamp that changes its character, so that the presets can be compared in the same place. */
@Composable
private fun PresetLamp() {
    var preset by rememberSaveable { mutableStateOf(LampPreset.CLASSIC) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LavaLamp(preset.settings, Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(28.dp)))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (option in LampPreset.entries) {
                DemoChip(option.label, active = preset == option) { preset = option }
            }
        }
        Text(preset.description, color = Color.White.copy(0.7f), fontSize = 13.sp)
    }
}

@Composable
private fun NavCard(demo: Demo, accent: Color, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, accent.copy(0.3f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(demo.emoji, fontSize = 22.sp)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(demo.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(demo.description, color = Color.White.copy(0.7f), fontSize = 13.sp, lineHeight = 17.sp)
            if (demo.uses != null) {
                Text(demo.uses, color = accent, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        Text("›", color = accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
    }
}
