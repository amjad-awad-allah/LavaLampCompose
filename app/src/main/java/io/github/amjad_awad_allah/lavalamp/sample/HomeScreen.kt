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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Demo(val screen: Screen, val emoji: String, val title: String, val description: String, val accent: Color)

private val InRealApps = listOf(
    Demo(Screen.MUSIC, "🎵", "Music Player", "Takes its colors from the cover and moves with the beat", Color(0xFFFF4F8B)),
    Demo(Screen.LOGIN, "🔐", "Sign In", "Liquid flows around the form, and the button loads", Color(0xFF00BCD4)),
    Demo(Screen.INCOMING_CALL, "📞", "Incoming Call", "Two liquids that meet when the call is answered", Color(0xFF00C853)),
    Demo(Screen.PIN, "🔢", "PIN Lock", "A drop falls with each digit, and a wrong code shakes them", Color(0xFFB388FF))
)

private val Components = listOf(
    Demo(Screen.COMPONENTS, "🧩", "Ready-Made Components", "Loading indicator, button, card, theme colors, and control from code", Color(0xFF7C4DFF)),
    Demo(Screen.TRANSITION, "🌊", "Screen Transition", "Liquid covers one screen and uncovers the next", Color(0xFF29B6F6)),
    Demo(Screen.PULL_TO_REFRESH, "💧", "Pull to Refresh", "Pull a drop off the edge of a list to reload it", Color(0xFFFFB300)),
    Demo(Screen.CONTROLS, "🎛️", "Liquid Controls", "Switch, slider, and navigation bar for the lamps of a home", Color(0xFFFF4F8B)),
    Demo(Screen.FLOATING_MENU, "➕", "Floating Menu", "A button that splits into a drop for each action", Color(0xFFAD7CF0)),
    Demo(Screen.PERFORMANCE, "⏱️", "Performance Test", "Measures what each quality level costs on this phone", Color(0xFF26A69A))
)

private val Features = listOf(
    Demo(Screen.SANDBOX, "⚙️", "Physics Sandbox", "Tune a lamp and copy its code into your app", Color(0xFF4CAF50)),
    Demo(Screen.SPLASH, "🎬", "Splash Screen", "A logo that becomes the liquid", Color(0xFF8A2BE2)),
    Demo(Screen.CUSTOM_OBJECTS, "🔮", "Custom PNG Objects", "Your own images, melting and floating", Color(0xFFE91E63)),
    Demo(Screen.IMAGE_WARP, "🎨", "Liquid Image Warp", "Smear an image and watch it restore itself", Color(0xFF00FFCC)),
    Demo(Screen.COLOR_BLEND_DEMO, "🌈", "Color Blending", "Blobs that take on each other's color", Color(0xFFE040FB)),
    Demo(Screen.CINEMATIC, "🎥", "Cinematic Showcase", "A clean full-screen lamp for screen recordings", Color(0xFFFF3366))
)

@Composable
fun HomeScreen(onNavigate: (Screen) -> Unit) {
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A0F2E), Color(0xFF08050F)))),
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
        section("In a real app", InRealApps, onNavigate)
        section("Components", Components, onNavigate)
        section("Features", Features, onNavigate)
    }
}

private fun LazyListScope.section(title: String, demos: List<Demo>, onNavigate: (Screen) -> Unit) {
    item {
        Text(
            text = title,
            color = Color.White.copy(0.7f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 20.dp).semantics { heading() }
        )
    }
    items(demos.size) { index -> NavCard(demos[index]) { onNavigate(demos[index].screen) } }
}

@Composable
private fun Title() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Image(painterResource(R.drawable.logo), contentDescription = null, modifier = Modifier.size(56.dp))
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
        LavaLamp(preset.settings, Modifier.fillMaxWidth().height(380.dp).clip(RoundedCornerShape(28.dp)))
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
private fun NavCard(demo: Demo, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A1A2E)),
        border = BorderStroke(1.dp, demo.accent.copy(0.3f)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(demo.accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(demo.emoji, fontSize = 22.sp)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(demo.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(demo.description, color = Color.White.copy(0.65f), fontSize = 12.sp, lineHeight = 16.sp)
        }
        Text("›", color = demo.accent, fontSize = 24.sp, fontWeight = FontWeight.Black)
    }
}
