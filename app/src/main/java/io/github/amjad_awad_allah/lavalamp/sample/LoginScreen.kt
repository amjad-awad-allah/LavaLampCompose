package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaGravity
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaLoadingIndicator
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState
import kotlinx.coroutines.delay

private enum class SignIn { FORM, LOADING, DONE }

private val Night = Color(0xFF07101C)
private val SignedOutColors = LavaLampColors(listOf(Color(0xFF00ACC1), Color(0xFF3949AB), Color(0xFF7E57C2)), Night)
private val SignedInColors = LavaLampColors(listOf(Color(0xFF00C853), Color(0xFF00BFA5), Color(0xFF64DD17)), Color(0xFF05170F))

/** A form that the liquid flows around, also while the keyboard moves it. Nothing typed here leaves the screen. */
@Composable
fun LoginScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var step by rememberSaveable { mutableStateOf(SignIn.FORM) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var cardBounds by remember { mutableStateOf(Rect.Zero) }
    var backBounds by remember { mutableStateOf(Rect.Zero) }
    val lava = rememberLavaLampState()

    LaunchedEffect(step) {
        if (step == SignIn.LOADING) {
            delay(2200)
            password = ""
            lava.shake()
            step = SignIn.DONE
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF4DD0E1), surface = Color(0xFF101A2B))) {
        Box(Modifier.fillMaxSize().background(Night)) {
            LavaLamp(
                modifier = Modifier.fillMaxSize(),
                blobCount = 14,
                speed = 0.7f,
                gravityMode = LavaGravity.ZERO_GRAVITY,
                colors = if (step == SignIn.DONE) SignedInColors else SignedOutColors,
                // The lamp fills the window, so bounds in the window are also bounds in the lamp
                obstacles = remember(cardBounds, backBounds) { listOf(cardBounds, backBounds).filterNot(Rect::isEmpty) },
                state = lava
            )
            Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
                ScreenHeader(
                    title = "Sign In",
                    subtitle = "The liquid flows around the form",
                    onBack = onBack,
                    backModifier = Modifier.onGloballyPositioned { backBounds = it.boundsInRoot() }
                )
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier
                            .padding(horizontal = 44.dp, vertical = 8.dp)
                            .widthIn(max = 400.dp)
                            .onGloballyPositioned { cardBounds = it.boundsInRoot() },
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, Color.White.copy(0.12f))
                    ) {
                        AnimatedContent(step == SignIn.DONE, label = "card") { isDone ->
                            Column(
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (isDone) {
                                    Welcome(email.substringBefore('@')) { step = SignIn.FORM }
                                } else {
                                    Form(
                                        email = email,
                                        onEmailChange = { email = it },
                                        password = password,
                                        onPasswordChange = { password = it },
                                        isLoading = step == SignIn.LOADING,
                                        onSubmit = { step = SignIn.LOADING }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Form(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isLoading: Boolean,
    onSubmit: () -> Unit
) {
    val focus = LocalFocusManager.current
    var showsErrors by remember { mutableStateOf(false) }
    val isEmailValid = email.substringBefore('@').isNotBlank() && email.substringAfter('@', "").isNotBlank()
    val submit = {
        if (isLoading) {
            // Not disabled instead, which would fade the loading indicator as well
        } else if (isEmailValid && password.isNotEmpty()) {
            focus.clearFocus()
            onSubmit()
        } else {
            showsErrors = true
        }
    }

    Text("Welcome back", style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email") },
        isError = showsErrors && !isEmailValid,
        supportingText = if (showsErrors && !isEmailValid) ({ Text("Enter an address such as name@example.com") }) else null,
        enabled = !isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text("Password") },
        isError = showsErrors && password.isEmpty(),
        supportingText = if (showsErrors && password.isEmpty()) ({ Text("Any password works in this demo") }) else null,
        enabled = !isLoading,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        modifier = Modifier.fillMaxWidth()
    )
    LavaButton(
        onClick = submit,
        colors = LavaButtonDefaults.colors(SignedOutColors.blobs, content = Color.White),
        modifier = Modifier.fillMaxWidth()
    ) { color ->
        if (isLoading) LavaLoadingIndicator(Modifier.size(24.dp), colors = listOf(color)) else Text("Sign in", color = color)
    }
}

@Composable
private fun Welcome(name: String, onSignOut: () -> Unit) {
    Text("Hello, $name", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text("The liquid took on new colors and a shake to celebrate.", textAlign = TextAlign.Center)
    TextButton(onClick = onSignOut) { Text("Sign out") }
}
