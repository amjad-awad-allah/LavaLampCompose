package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaLogo

private enum class Icon(@param:DrawableRes val drawable: Int, val colors: List<Color>) {
    HEART(R.drawable.ic_heart, listOf(Color(0xFFFF4F8B), Color(0xFFFF8A5C), Color(0xFFB455FF), Color(0xFFFF5C7A))),
    STAR(R.drawable.ic_star, listOf(Color(0xFFFFC94D), Color(0xFFFF8F4D), Color(0xFFFF5C9A), Color(0xFFFFB03A))),
    DROP(R.drawable.ic_drop, listOf(Color(0xFF3CC8F0), Color(0xFF4F7DFF), Color(0xFF4FE0C0), Color(0xFF7C5CFF))),
    BOLT(R.drawable.ic_bolt, listOf(Color(0xFF7C5CFF), Color(0xFFFF5C9A), Color(0xFFFFA35C), Color(0xFF3CC8F0)))
}

/** An icon that drifting drops form and leave again. */
@Composable
fun LogoScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var icon by remember { mutableStateOf(Icon.HEART) }
    var isFormed by remember { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ScreenHeader("Liquid Logo", "Pick an icon, then tap it to melt or form it", onBack)
            LavaLogo(
                painter = painterResource(icon.drawable),
                contentDescription = icon.readableName(),
                isFormed = isFormed,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .toggleable(isFormed, remember { MutableInteractionSource() }, indication = null) { isFormed = it }
                    .padding(40.dp),
                colors = icon.colors
            )
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
                ChipChoice("Icon", Icon.entries, icon) {
                    icon = it
                    isFormed = true
                }
            }
        }
    }
}
