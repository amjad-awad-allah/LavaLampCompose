package io.github.amjad_awad_allah.lavalamp.sample

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaFluidImage
import io.github.amjad_awad_allah.lavalamp.LavaGravity
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaMode
import io.github.amjad_awad_allah.lavalamp.LavaPhysics
import io.github.amjad_awad_allah.lavalamp.LavaPhysicsConfig
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState

private enum class Shape(@DrawableRes val image: Int) { STAR(R.drawable.img2), LOGO(R.drawable.img1) }

private enum class Picture(val song: DemoSong?) {
    SUNSET(DemoSong.NEON_TIDE), EMBERS(DemoSong.EMBER_ROAD), MOUNTAINS(DemoSong.GLACIER), LOGO(null)
}

/** The two things liquid can do with an image: blobs in its shape, or one picture that bends as a whole. */
@Composable
fun LiquidImagesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var isBending by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            title = "Liquid Images",
            instruction = if (isBending) "Swipe over the picture to bend it" else "Drag the images, or shake them apart",
            onBack = onBack
        )
        Row(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DemoChip("Floating images", active = !isBending) { isBending = false }
            DemoChip("Bending picture", active = isBending) { isBending = true }
        }
        if (isBending) BendingPicture() else FloatingImages()
    }
}

@Composable
private fun ColumnScope.FloatingImages() {
    var shape by remember { mutableStateOf(Shape.STAR) }
    val image = rememberImage(shape.image)
    val lava = rememberLavaLampState()

    LavaLamp(
        modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
        blobCount = 2,
        blobScale = 3f,
        speed = 0.45f,
        gravityMode = LavaGravity.ZERO_GRAVITY, // So few images would often be out of sight if they rose
        physics = LavaPhysics(
            forces = LavaPhysicsConfig(softRepulsion = 140f, touchInfluence = 2f, shakeInfluence = 2f)
        ),
        mode = remember(image) { LavaMode.Png(listOf(image)) },
        state = lava
    )
    Controls {
        ChipChoice("Image", Shape.entries, shape) { shape = it }
        Button(onClick = lava::shake, modifier = Modifier.fillMaxWidth()) { Text("Shake") }
    }
}

@Composable
private fun ColumnScope.BendingPicture() {
    var picture by remember { mutableStateOf(Picture.SUNSET) }
    var restoration by remember { mutableFloatStateOf(0.04f) }
    var tilts by remember { mutableStateOf(true) }
    val lava = rememberLavaLampState()
    val logo = rememberImage(R.drawable.img1)
    val image = remember(picture) { picture.song?.drawCover() ?: logo }

    LavaLamp(
        modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
        image = LavaFluidImage(image, restorationStrength = restoration, tiltDeformation = tilts),
        state = lava
    )
    Controls {
        ChipChoice("Picture", Picture.entries, picture) { picture = it }
        LabeledSlider("How fast it returns to its shape", restoration, 0f..0.2f) { restoration = it }
        LabeledSwitch("Bend when the phone is tilted or shaken", tilts) { tilts = it }
        Button(onClick = lava::reset, modifier = Modifier.fillMaxWidth()) { Text("Reset picture") }
    }
}

@Composable
private fun Controls(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
private fun rememberImage(@DrawableRes id: Int): ImageBitmap {
    val resources = LocalContext.current.resources
    return remember(id) {
        BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false }).asImageBitmap()
    }
}
