package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaPinField
import kotlinx.coroutines.delay

private const val RIGHT_PIN = "1234"
private const val SENT_CODE = "482913"

/** A lock screen with its own number keys, and a one-time code that is typed with the keyboard of the system. */
@Composable
fun PinScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var isLock by remember { mutableStateOf(true) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.navigationBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenHeader("PIN Lock", if (isLock) "Tap the digits, and a drop falls for each" else "Type the code from the message", onBack)
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoChip("Lock screen", active = isLock) { isLock = true }
                DemoChip("One-time code", active = !isLock) { isLock = false }
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), // No side padding: six cells need the width of a narrow screen
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isLock) Lock() else OneTimeCode()
            }
        }
    }
}

@Composable
private fun Lock() {
    var pin by remember { mutableStateOf("") }
    val isWrong = pin.length == RIGHT_PIN.length && pin != RIGHT_PIN
    val isOpen = pin == RIGHT_PIN
    LaunchedEffect(isWrong) {
        if (isWrong) {
            delay(1200) // Long enough to see what happened
            pin = ""
        }
    }

    Intro(
        emoji = if (isOpen) "🔓" else "🔒",
        title = if (isOpen) "Unlocked" else "Enter your PIN",
        text = when {
            isOpen -> "Welcome back"
            isWrong -> "Wrong PIN, try again"
            else -> "For this demo it is $RIGHT_PIN"
        },
        textColor = if (isWrong) Color(0xFFFF8A80) else Color.White.copy(0.7f)
    )
    LavaPinField(
        value = pin,
        onValueChange = {},
        modifier = Modifier.semantics { contentDescription = "PIN" },
        readOnly = true,
        isError = isWrong
    )
    Spacer(Modifier.height(if (isShortScreen()) 12.dp else 28.dp))
    // The keys keep their place when the lock is open, so that nothing jumps
    Box(contentAlignment = Alignment.Center) {
        NumberKeys(
            isEnabled = !isOpen && !isWrong,
            onDigit = { if (pin.length < RIGHT_PIN.length) pin += it },
            onDelete = { pin = pin.dropLast(1) },
            modifier = Modifier.alpha(if (isOpen) 0f else 1f)
        )
        if (isOpen) TextButton(onClick = { pin = "" }) { Text("Lock again", fontSize = 18.sp) }
    }
}

@Composable
private fun OneTimeCode() {
    var code by remember { mutableStateOf("") }
    val isWrong = code.length == SENT_CODE.length && code != SENT_CODE
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Intro(
        emoji = "✉️",
        title = "Check your messages",
        text = when {
            code == SENT_CODE -> "That is right"
            isWrong -> "That is not the code"
            else -> "Enter the 6 digits: $SENT_CODE"
        },
        textColor = if (isWrong) Color(0xFFFF8A80) else Color.White.copy(0.7f)
    )
    LavaPinField(
        value = code,
        onValueChange = { code = it },
        modifier = Modifier.focusRequester(focus).semantics { contentDescription = "One-time code" },
        length = SENT_CODE.length,
        isError = isWrong,
        showDigits = true,
        colors = listOf(Color(0xFF00E676), Color(0xFF00E5FF), Color(0xFFB388FF))
    )
    Spacer(Modifier.height(16.dp))
    Row {
        TextButton(onClick = { code = SENT_CODE }) { Text("Fill in") }
        TextButton(onClick = { code = "" }) { Text("Clear") }
    }
}

@Composable
private fun Intro(emoji: String, title: String, text: String, textColor: Color) {
    if (!isShortScreen()) {
        Box(Modifier.size(64.dp).background(Color.White.copy(0.08f), CircleShape), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 28.sp)
        }
        Spacer(Modifier.height(16.dp))
    }
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(4.dp))
    Text(
        text = text,
        color = textColor,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 20.dp).semantics { liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun NumberKeys(isEnabled: Boolean, onDigit: (Int) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    // Number keys have the same order in every language
    val gap = if (isShortScreen()) 8.dp else 12.dp
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in listOf(1..3, 4..6, 7..9)) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    for (digit in row) NumberKey("$digit", isEnabled) { onDigit(digit) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Spacer(Modifier.size(keySize()))
                NumberKey("0", isEnabled) { onDigit(0) }
                NumberKey("⌫", isEnabled, Modifier.semantics { contentDescription = "Delete" }, onDelete)
            }
        }
    }
}

@Composable
private fun NumberKey(label: String, isEnabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(keySize())
            .clip(CircleShape)
            .background(Color.White.copy(0.08f))
            .clickable(enabled = isEnabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 26.sp, fontWeight = FontWeight.Medium)
    }
}

/** Then all keys only fit without scrolling if they are smaller. */
@Composable
private fun isShortScreen() = LocalConfiguration.current.screenHeightDp < 700

@Composable
private fun keySize() = if (isShortScreen()) 54.dp else 68.dp
