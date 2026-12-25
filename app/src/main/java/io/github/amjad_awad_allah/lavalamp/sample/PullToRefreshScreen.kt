package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaLampStyle
import io.github.amjad_awad_allah.lavalamp.LavaPullToRefresh
import kotlinx.coroutines.delay

private val Senders = listOf("Lina", "Omar", "Maya", "Sami", "Nour", "Karim", "Hala", "Ziad")
private val Subjects = listOf("Photos from the weekend", "Lunch on Thursday?", "New sketches", "Re: Train tickets", "The song you asked for")

/** An inbox that gets two new messages each time it is pulled down. */
@Composable
fun PullToRefreshScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var isRefreshing by remember { mutableStateOf(false) }
    var messageCount by remember { mutableIntStateOf(12) }
    val list = rememberLazyListState()
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            delay(2500) // Stands in for the server
            messageCount += 2
            isRefreshing = false
            list.scrollToItem(0)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.navigationBarsPadding()) {
                ScreenHeader("Pull to Refresh", "Pull the list down, then let go", onBack)
                // The same without a gesture
                TextButton(onClick = { isRefreshing = true }, Modifier.align(Alignment.End), enabled = !isRefreshing) {
                    Text("Refresh")
                }
                LavaPullToRefresh(isRefreshing, onRefresh = { isRefreshing = true }, Modifier.weight(1f)) {
                    LazyColumn(Modifier.fillMaxSize(), list) {
                        items(List(messageCount) { messageCount - it }, key = { it }) { Message(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(number: Int) {
    val style = LavaLampStyle.entries[number % LavaLampStyle.entries.size]
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp).background(Brush.linearGradient(style.colors), CircleShape))
        Column {
            Text(Senders[number % Senders.size], style = MaterialTheme.typography.titleMedium)
            Text(Subjects[number % Subjects.size], style = MaterialTheme.typography.bodyMedium)
        }
    }
}
