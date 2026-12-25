package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaPinField
import kotlinx.coroutines.delay

private const val RIGHT_PIN = "1234"

/** A lock that opens with 1234, and a one-time code that shows its digits. */
@Composable
fun PinScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var pin by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val isWrong = pin.length == RIGHT_PIN.length && pin != RIGHT_PIN
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(isWrong) {
        if (isWrong) {
            delay(1200) // Long enough to see what happened
            pin = ""
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.navigationBarsPadding().imePadding()) {
                ScreenHeader("PIN Lock", "The PIN is $RIGHT_PIN", onBack)
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when {
                            isWrong -> "Wrong PIN"
                            pin == RIGHT_PIN -> "Unlocked"
                            else -> "Enter your PIN"
                        },
                        color = if (isWrong) Color(0xFFFF8A80) else Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.align(Alignment.CenterHorizontally).semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    LavaPinField(
                        value = pin,
                        onValueChange = { if (!isWrong) pin = it },
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .focusRequester(focus)
                            .semantics { contentDescription = "PIN" },
                        isError = isWrong
                    )
                    // Always there, so that nothing moves
                    TextButton(onClick = { pin = "" }, Modifier.align(Alignment.CenterHorizontally), enabled = pin == RIGHT_PIN) {
                        Text("Lock again")
                    }
                    Text(
                        text = "One-time code",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    LavaPinField(
                        value = code,
                        onValueChange = { code = it },
                        modifier = Modifier.align(Alignment.CenterHorizontally).semantics { contentDescription = "One-time code" },
                        length = 6,
                        showDigits = true,
                        colors = listOf(Color(0xFF00E676), Color(0xFF00E5FF), Color(0xFFB388FF))
                    )
                }
            }
        }
    }
}
