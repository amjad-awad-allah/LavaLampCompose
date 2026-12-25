package io.github.amjad_awad_allah.lavalamp.sample

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaFluidImage
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState

private enum class Picture(val label: String, val song: DemoSong?) {
    SUNSET("Sunset", DemoSong.NEON_TIDE),
    EMBERS("Embers", DemoSong.EMBER_ROAD),
    MOUNTAINS("Mountains", DemoSong.GLACIER),
    LOGO("Logo", null)
}

@Composable
fun ImageWarpScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var picture by remember { mutableStateOf(Picture.SUNSET) }
    var restoration by remember { mutableFloatStateOf(0.04f) }
    var tilts by remember { mutableStateOf(true) }
    val lava = rememberLavaLampState()
    val resources = LocalContext.current.resources
    val bitmap: ImageBitmap = remember(picture) {
        picture.song?.drawCover() ?: BitmapFactory.decodeResource(
            resources, R.drawable.img1, BitmapFactory.Options().apply { inScaled = false }
        ).asImageBitmap()
    }

    MaterialTheme(colorScheme = ControlColors) {
        Column(Modifier.fillMaxSize().background(Color(0xFF06060E))) {
            ScreenHeader("Liquid Image Warp", "Swipe, tilt, or shake the image", onBack)
            LavaLamp(
                modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                image = LavaFluidImage(bitmap, restorationStrength = restoration, tiltDeformation = tilts),
                state = lava
            )
            Column(
                modifier = Modifier.navigationBarsPadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipChoice("Image", Picture.entries, picture, nameOf = { it.label }) { picture = it }
                LabeledSlider("Swing back into shape", restoration, 0f..0.2f) { restoration = it }
                LabeledSwitch("Tilt and shake", tilts) { tilts = it }
                Button(onClick = lava::reset, modifier = Modifier.fillMaxWidth()) { Text("Reset image") }
            }
        }
    }
}
