package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaSplitChoice
import io.github.amjad_awad_allah.lavalamp.LavaSplitSide
import kotlinx.coroutines.delay

/** A call that is answered by pulling a drop of the green liquid into the red one, and declined the other way round. */
@Composable
fun IncomingCallScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var choice by remember { mutableStateOf<LavaSplitSide?>(null) }
    var seconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(choice) {
        seconds = 0
        while (choice == LavaSplitSide.START) {
            delay(1000)
            seconds++
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF100C1C)) {
            Column(Modifier.navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                ScreenHeader("Incoming Call", "Drag one liquid into the other", onBack)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Avatar()
                    Spacer(Modifier.height(20.dp))
                    Text("Lina", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = when (choice) {
                            null -> "is calling you"
                            LavaSplitSide.START -> "Connected"
                            LavaSplitSide.END -> "Call declined"
                        },
                        color = Color.White.copy(0.7f)
                    )
                    // Always there, so that nothing moves when the call is over
                    TextButton(onClick = { choice = null }, enabled = choice != null) { Text("Ring again") }
                }
                LavaSplitChoice(
                    choice = choice,
                    onChoose = { choice = it },
                    modifier = Modifier.padding(16.dp).fillMaxWidth().height(320.dp).clip(RoundedCornerShape(36.dp)),
                    start = { color ->
                        CallIcon(color)
                        Text(
                            text = if (choice == null) "Answer" else "%d:%02d".format(seconds / 60, seconds % 60),
                            color = color,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    end = { color ->
                        CallIcon(color, Modifier.rotate(135f))
                        Text(if (choice == null) "Decline" else "Declined", color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                )
            }
        }
    }
}

@Composable
private fun CallIcon(color: Color, modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ic_call), contentDescription = null, tint = color, modifier = modifier.size(40.dp))
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Avatar() {
    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        LavaLamp(
            modifier = Modifier.fillMaxSize().clip(CircleShape),
            blobCount = 5,
            speed = 0.6f,
            containerMode = LavaContainerMode.AMBIENT_BACKGROUND,
            colors = LavaLampColors(
                blobs = listOf(Color(0xFF7C4DFF), Color(0xFFFF4F8B), Color(0xFF29B6F6)),
                background = Color(0xFF231A3D)
            )
        )
        Text("L", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Bold)
    }
}
