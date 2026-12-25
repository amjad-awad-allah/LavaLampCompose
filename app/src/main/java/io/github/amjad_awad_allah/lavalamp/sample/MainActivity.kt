package io.github.amjad_awad_allah.lavalamp.sample

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaAppearance
import io.github.amjad_awad_allah.lavalamp.LavaAudio
import io.github.amjad_awad_allah.lavalamp.LavaColorMixing
import io.github.amjad_awad_allah.lavalamp.LavaContainerMode
import io.github.amjad_awad_allah.lavalamp.LavaGlassStyle
import io.github.amjad_awad_allah.lavalamp.LavaGravity
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaLoadingIndicator
import io.github.amjad_awad_allah.lavalamp.LavaMode
import io.github.amjad_awad_allah.lavalamp.LavaParticles
import io.github.amjad_awad_allah.lavalamp.LavaPhysics
import io.github.amjad_awad_allah.lavalamp.LavaPhysicsConfig
import io.github.amjad_awad_allah.lavalamp.LavaShaderConfig
import io.github.amjad_awad_allah.lavalamp.LavaViscosity
import io.github.amjad_awad_allah.lavalamp.rememberLavaLampState

enum class Screen {
    HOME, MUSIC, LOGIN, INCOMING_CALL, PIN, COMPONENTS, TRANSITION, PULL_TO_REFRESH, CONTROLS, FLOATING_MENU, PERFORMANCE, SANDBOX, SPLASH, CUSTOM_OBJECTS, IMAGE_WARP, COLOR_BLEND_DEMO, CINEMATIC
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nearly all screens are dark, whatever the system theme is
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent { MaterialTheme { SampleApp() } }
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
                Screen.TRANSITION -> TransitionScreen(onBack)
                Screen.PULL_TO_REFRESH -> PullToRefreshScreen(onBack)
                Screen.CONTROLS -> LiquidControlsScreen(onBack)
                Screen.FLOATING_MENU -> FloatingMenuScreen(onBack)
                Screen.PERFORMANCE -> PerformanceScreen(onBack)
                Screen.SANDBOX -> SandboxScreen(onBack)
                Screen.SPLASH -> SplashDemoScreen(onBack)
                Screen.CUSTOM_OBJECTS -> CustomObjectsScreen(onBack)
                Screen.IMAGE_WARP -> ImageWarpScreen(onBack)
                Screen.COLOR_BLEND_DEMO -> ColorBlendDemoScreen(onBack)
                Screen.CINEMATIC -> CinematicShowcaseScreen(onBack)
            }
        }
    }
}

// =======================================================================
// SPLASH SCREEN DEMO
// =======================================================================
@Composable
fun SplashDemoScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val splashImages = remember {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val b1 = BitmapFactory.decodeResource(context.resources, R.drawable.img1, opts)
        if (b1 != null) listOf(b1.asImageBitmap()) else emptyList()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060410))) {

        // The image IS the fluid — large blobs, no bottle
        if (splashImages.isNotEmpty()) {
            LavaLamp(
                modifier = Modifier.fillMaxSize(),
                blobCount = 3, // Few large blobs so image is clearly visible
                blobScale = 2.0f,
                speed = 0.7f,
                physics = LavaPhysics(
                    flowIntensity = 0.5f,
                    forces = LavaPhysicsConfig(
                        softRepulsion = 80f,
                        touchInfluence = 1.5f,
                        shakeInfluence = 1.5f
                    )
                ),
                containerMode = LavaContainerMode.AMBIENT_BACKGROUND,
                mode = LavaMode.Png(splashImages)
            )
        }

        ShowcaseHeader(
            title = "Splash Screen",
            subtitle = "Logo becomes the fluid itself",
            onBack = onBack
        )

        // Bottom hint
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding().padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LavaLoadingIndicator()
            Text("Touch to interact • Shake to split", color = Color.White.copy(0.6f), fontSize = 12.sp)
        }


    }
}

// =======================================================================
// CUSTOM PNG OBJECTS DEMO
// =======================================================================
@Composable
fun CustomObjectsScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lava = rememberLavaLampState()
    val customImages = remember {
        val opts = BitmapFactory.Options().apply { inScaled = false }

        val b2 = BitmapFactory.decodeResource(context.resources, R.drawable.img2, opts)
        listOfNotNull(b2?.asImageBitmap())
    }

    Column(
        modifier = Modifier.fillMaxSize().background(LavaLampStyle.CYBERPUNK.backgroundColor),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ScreenHeader("Custom PNG Objects", "Your images become the fluid", onBack)
        LavaLamp(
            modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
            blobCount = 2,
            blobScale = 3f,
            speed = 0.45f,
            gravityMode = LavaGravity.ZERO_GRAVITY, // So few images would often be out of sight if they rose
            physics = LavaPhysics(
                forces = LavaPhysicsConfig(softRepulsion = 140f, touchInfluence = 2f, shakeInfluence = 2f)
            ),
            mode = LavaMode.Png(customImages),
            state = lava
        )
        Text(
            "Drag to separate. Shake to split, then watch the pieces melt together again.",
            color = Color.White.copy(0.75f), fontSize = 13.sp, textAlign = TextAlign.Center,
            modifier = Modifier.padding(start = 40.dp, end = 40.dp, top = 12.dp)
        )
        Button(onClick = lava::shake, modifier = Modifier.navigationBarsPadding().padding(vertical = 16.dp)) { Text("Shake") }
    }
}

// =======================================================================
// SHARED: Unified Header & Back Button
// =======================================================================
@Composable
fun BoxScope.ShowcaseHeader(title: String, subtitle: String, onBack: () -> Unit) {
    ScreenHeader(title, subtitle, onBack, Modifier.align(Alignment.TopCenter))
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backModifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(0.5f)),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            modifier = backModifier.size(48.dp).semantics { contentDescription = "Back" }
        ) {
            Text("←", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clearAndSetSemantics {})
        }

        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text(subtitle, color = Color.White.copy(0.7f), fontSize = 12.sp, textAlign = TextAlign.Center)
        }

        Spacer(modifier = Modifier.size(48.dp)) // As wide as the back button, to keep the title centered
    }
}

// =======================================================================
// CINEMATIC SHOWCASE SCREEN
// =======================================================================
@Composable
fun CinematicShowcaseScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    
    // Toggles for big visual impacts
    var viscosityMode by remember { mutableStateOf(LavaViscosity.STANDARD) }
    var gravityDown by remember { mutableStateOf(false) }
    var zeroGravity by remember { mutableStateOf(false) }
    var neonDust by remember { mutableStateOf(false) }
    var audioReact by remember { mutableStateOf(false) }
    var currentStyle by remember { mutableStateOf(LavaLampStyle.CYBERPUNK) }
    var isGlassBottle by remember { mutableStateOf(false) }

    // Synthetic beat, so that the audio reaction can be shown without the microphone
    val demoBeat by produceState(emptyList<Float>(), audioReact) {
        value = emptyList()
        var tick = 0
        while (audioReact) {
            val beat = (tick % 10) / 10f // One beat every 500 ms
            value = listOf(1f - beat, (1f - beat) * 0.5f, if (tick % 5 == 0) 0.6f else 0.2f)
            tick++
            kotlinx.coroutines.delay(50)
        }
    }

    // Derived properties
    val actualGravity = when {
        zeroGravity -> LavaGravity.ZERO_GRAVITY
        gravityDown -> LavaGravity.DOWN
        else -> LavaGravity.UP
    }
    
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF04020A))) {
        LavaLamp(
            modifier = Modifier.fillMaxSize(),
            blobCount = if (viscosityMode == LavaViscosity.WATER) 14 else 6,
            speed = if (zeroGravity) 0.15f else (if (viscosityMode == LavaViscosity.WATER) 1.5f else 0.8f),
            appearance = LavaAppearance(
                viscosity = viscosityMode,
                glassStyle = LavaGlassStyle.REALISTIC_3D,
                shader = LavaShaderConfig(
                    enabled = true,
                    refractionStrength = 15f,
                    specularIntensity = 1.0f,
                    specularPower = 35f
                )
            ),
            gravityMode = actualGravity,
            mode = LavaMode.Vector(currentStyle),
            particles = if (neonDust) LavaParticles(count = 90) else null,
            audio = LavaAudio(influence = if (audioReact) 1.2f else 0f, bands = demoBeat),
            containerMode = if (isGlassBottle) LavaContainerMode.GLASS_BOTTLE else LavaContainerMode.AMBIENT_BACKGROUND,
            physics = LavaPhysics(
                forces = LavaPhysicsConfig(
                    touchInfluence = 2.0f,
                    shakeInfluence = 1.5f,
                    softRepulsion = 120f
                )
            )
        )
        
        ShowcaseHeader(
            title = "LavaLamp Showcase",
            subtitle = "Quick visual feature tour",
            onBack = onBack
        )

        // Minimalist control panel for video recording
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { DemoChip("💧 Water", viscosityMode == LavaViscosity.WATER) { viscosityMode = if (it) LavaViscosity.WATER else LavaViscosity.STANDARD } }
            item { DemoChip("🍯 Honey", viscosityMode == LavaViscosity.THICK_HONEY) { viscosityMode = if (it) LavaViscosity.THICK_HONEY else LavaViscosity.STANDARD } }
            item { DemoChip("⬇️ Gravity Drop", gravityDown) { gravityDown = it; if(it) zeroGravity = false } }
            item { DemoChip("🌌 Zero-G", zeroGravity) { zeroGravity = it; if(it) gravityDown = false } }
            item { DemoChip("🎙️ Audio React", audioReact) { audioReact = it } }
            item { DemoChip("✨ Particles", neonDust) { neonDust = it } }
            item { DemoChip("🌊 Ocean Theme", currentStyle == LavaLampStyle.DEEP_OCEAN) { currentStyle = if (it) LavaLampStyle.DEEP_OCEAN else LavaLampStyle.CYBERPUNK } }
            item { DemoChip("🍾 Glass Bottle", isGlassBottle) { isGlassBottle = it } }
        }
    }
}

@Composable
fun DemoChip(text: String, active: Boolean, activeColor: Color = Color(0xFFD81B60), onToggle: (Boolean) -> Unit) {
    Surface(
        selected = active,
        onClick = { onToggle(!active) },
        shape = RoundedCornerShape(20.dp),
        color = if (active) activeColor else Color(0xFF161622).copy(alpha = 0.8f),
        border = BorderStroke(1.dp, if (active) Color.Transparent else Color.White.copy(alpha = 0.2f)),
        modifier = Modifier.height(42.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = text, 
                color = Color.White, 
                fontSize = 13.sp, 
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

// =======================================================================
// COLOR BLEND DEMO SCREEN
// =======================================================================
@Composable
fun ColorBlendDemoScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0818))) {
        LavaLamp(
            modifier = Modifier.fillMaxSize(),
            blobCount = 6,
            blobScale = 1.3f,
            speed = 1.0f,
            physics = LavaPhysics(
                flowIntensity = 0.6f,
                forces = LavaPhysicsConfig(
                    touchInfluence = 2.5f,
                    shakeInfluence = 2.0f
                )
            ),
            containerMode = LavaContainerMode.AMBIENT_BACKGROUND,
            interactive = true,
            colorMixing = LavaColorMixing(),
            mode = LavaMode.Vector(LavaLampStyle.CYBERPUNK)
        )

        ShowcaseHeader(
            title = "Color Blending",
            subtitle = "Additive fluid merging physics",
            onBack = onBack
        )

        // Bottom tip
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding().padding(bottom = 24.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(0.5f))
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                "👆 Drag liquids together to mix their colors!",
                color = Color.White.copy(0.75f), fontSize = 13.sp, textAlign = TextAlign.Center
            )
        }
    }
}
