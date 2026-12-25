package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaTransition
import io.github.amjad_awad_allah.lavalamp.LavaTransitionDirection

private class Drink(val name: String, val description: String, val price: String, val style: LavaLampStyle)

private val Drinks = listOf(
    Drink("Hibiscus Cooler", "Hibiscus, lime, and ginger over crushed ice.", "$ 4.50", LavaLampStyle.CYBERPUNK),
    Drink("Blood Orange", "Pressed blood orange with a pinch of chili.", "$ 5.20", LavaLampStyle.VOLCANIC),
    Drink("Blue Lagoon", "Butterfly pea flower, lemonade, and mint.", "$ 4.90", LavaLampStyle.DEEP_OCEAN),
    Drink("Cloud Soda", "Raspberry, vanilla, and sparkling water.", "$ 4.20", LavaLampStyle.COTTON_CANDY)
)

/** A small menu whose pages flow into each other: liquid rises when a page opens and falls on the way back. */
@Composable
fun TransitionScreen(onBack: () -> Unit) {
    var opened by remember { mutableStateOf<Drink?>(null) }
    // Kept while going back, so that the liquid has the same colors in both directions
    var style by remember { mutableStateOf(LavaLampStyle.CYBERPUNK) }
    var isCalm by remember { mutableStateOf(false) }
    BackHandler { if (opened != null) opened = null else onBack() }

    MaterialTheme(colorScheme = darkColorScheme()) {
        LavaTransition(
            targetState = opened,
            modifier = Modifier.fillMaxSize(),
            colors = style.colors,
            direction = if (opened == null) LavaTransitionDirection.DOWN else LavaTransitionDirection.UP,
            reducedMotion = isCalm
        ) { drink ->
            Surface(Modifier.fillMaxSize()) {
                if (drink == null) {
                    Menu(isCalm, { isCalm = it }, onBack) {
                        style = it.style
                        opened = it
                    }
                } else {
                    Details(drink) { opened = null }
                }
            }
        }
    }
}

@Composable
private fun Menu(isCalm: Boolean, onCalmChange: (Boolean) -> Unit, onBack: () -> Unit, onOpen: (Drink) -> Unit) {
    Column {
        ScreenHeader("Screen Transition", "Open a drink, then go back", onBack)
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Menu", style = MaterialTheme.typography.headlineLarge)
            for (drink in Drinks) {
                Card(onClick = { onOpen(drink) }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(48.dp).background(Brush.linearGradient(drink.style.colors), CircleShape))
                        Column(Modifier.weight(1f)) {
                            Text(drink.name, style = MaterialTheme.typography.titleMedium)
                            Text(drink.price, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reduced motion", Modifier.weight(1f))
                Switch(checked = isCalm, onCheckedChange = onCalmChange)
            }
        }
    }
}

@Composable
private fun Details(drink: Drink, onClose: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(320.dp).background(Brush.linearGradient(drink.style.colors)))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(drink.name, style = MaterialTheme.typography.headlineLarge)
            Text(drink.price, style = MaterialTheme.typography.titleLarge)
            Text(drink.description, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            val colors = remember(drink) { LavaButtonDefaults.colors(drink.style.colors) }
            LavaButton(onClick = onClose, Modifier.fillMaxWidth(), colors = colors) { color ->
                Text("Back to the menu", color = color)
            }
        }
    }
}
