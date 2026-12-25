package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val hasRoom = maxHeight > 600.dp
        // Fills the whole screen. Everything else lies on top and lets the finger through.
        LavaSplitChoice(
            choice = choice,
            onChoose = { choice = it },
            modifier = Modifier.fillMaxSize(),
            start = { color ->
                if (hasRoom) Spacer(Modifier.height(100.dp)) // Below the caller
                CallIcon(color)
                Text(
                    text = if (choice == null) "Answer" else "%d:%02d".format(seconds / 60, seconds % 60),
                    color = color,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            end = { color ->
                if (hasRoom) Spacer(Modifier.height(100.dp))
                CallIcon(color, Modifier.rotate(135f))
                Text(if (choice == null) "Decline" else "Declined", color = color, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        )
        Column(
            modifier = Modifier.statusBarsPadding().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ScreenHeader(
                title = "Incoming Call",
                instruction = "Pull green into red to answer, or red into green to decline",
                onBack = onBack,
                modifier = Modifier.consumeWindowInsets(WindowInsets.statusBars).clip(RoundedCornerShape(36.dp)).background(Shade)
            )
            if (hasRoom) {
                Spacer(Modifier.height(32.dp))
                Avatar()
            }
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.clip(RoundedCornerShape(28.dp)).background(Shade).padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Lina", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = when (choice) {
                        null -> "is calling you"
                        LavaSplitSide.START -> "Connected"
                        LavaSplitSide.END -> "Call declined"
                    },
                    color = Color.White.copy(0.8f)
                )
            }
        }
        if (choice != null) {
            TextButton(
                onClick = { choice = null },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
                colors = ButtonDefaults.textButtonColors(containerColor = Shade, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
            ) { Text("Ring again") }
        }
    }
}

/** Behind white text, which has to stay readable on both liquids. */
private val Shade = Color(0xFF100C1C).copy(alpha = 0.72f)

@Composable
private fun CallIcon(color: Color, modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ic_call), contentDescription = null, tint = color, modifier = modifier.size(40.dp))
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Avatar() {
    Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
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
