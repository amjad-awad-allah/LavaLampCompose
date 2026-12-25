package io.github.amjad_awad_allah.lavalamp.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

enum class Screen {
    HOME,
    MUSIC, LOGIN, INCOMING_CALL, PIN,
    COMPONENTS, SWITCHES, FLOATING_MENU, PULL_TO_REFRESH, TRANSITION, LOGO,
    LAMP_DESIGNER, LIQUID_IMAGES, PERFORMANCE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The screens are dark, whatever the system theme is
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            MaterialTheme(SampleColors) {
                Surface(Modifier.fillMaxSize()) { SampleApp() }
            }
        }
    }
}

@Composable
fun SampleApp() {
    var currentScreen by rememberSaveable { mutableStateOf(Screen.HOME) }
    // Keeps the scroll position of the home screen while a demo is open
    val savedScreens = rememberSaveableStateHolder()

    Crossfade(targetState = currentScreen, label = "nav") { screen ->
        val onBack = {
            currentScreen = Screen.HOME
            savedScreens.removeState(screen) // Demos start afresh the next time
        }
        savedScreens.SaveableStateProvider(screen) {
            when (screen) {
                Screen.HOME -> HomeScreen { currentScreen = it }
                Screen.MUSIC -> MusicPlayerScreen(onBack)
                Screen.LOGIN -> LoginScreen(onBack)
                Screen.INCOMING_CALL -> IncomingCallScreen(onBack)
                Screen.PIN -> PinScreen(onBack)
                Screen.COMPONENTS -> ComponentsScreen(onBack)
                Screen.SWITCHES -> SwitchesScreen(onBack)
                Screen.FLOATING_MENU -> FloatingMenuScreen(onBack)
                Screen.PULL_TO_REFRESH -> PullToRefreshScreen(onBack)
                Screen.TRANSITION -> TransitionScreen(onBack)
                Screen.LOGO -> LogoScreen(onBack)
                Screen.LAMP_DESIGNER -> LampDesignerScreen(onBack)
                Screen.LIQUID_IMAGES -> LiquidImagesScreen(onBack)
                Screen.PERFORMANCE -> PerformanceScreen(onBack)
            }
        }
    }
}
