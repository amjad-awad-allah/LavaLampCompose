package io.github.amjad_awad_allah.lavalamp.sample

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.amjad_awad_allah.lavalamp.LavaFloatingMenu

private class Note(val emoji: String, val name: String)

private val Kinds = listOf(Note("📝", "Text note"), Note("📷", "Photo"), Note("🎤", "Voice memo"), Note("📍", "Place"))

/** A list of notes, with a button that offers the kinds to add. */
@Composable
fun FloatingMenuScreen(onBack: () -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    BackHandler { if (isOpen) isOpen = false else onBack() }
    val notes = remember { mutableStateListOf(Kinds[1], Kinds[0], Kinds[3]) }
    val turn by animateFloatAsState(if (isOpen) 135f else 0f, label = "menu icon")

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.navigationBarsPadding()) {
                ScreenHeader("Floating Menu", "Tap the button, then add a note", onBack)
                Box(Modifier.weight(1f)) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 96.dp)) {
                        itemsIndexed(notes) { index, note ->
                            Row(
                                modifier = Modifier.padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(note.emoji, fontSize = 26.sp)
                                Text("${note.name} ${notes.size - index}", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    LavaFloatingMenu(
                        isExpanded = isOpen,
                        onExpandedChange = { isOpen = it },
                        itemCount = Kinds.size,
                        onItemClick = { notes.add(0, Kinds[it]) },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                        item = { index, _ ->
                            Text(
                                text = Kinds[index].emoji,
                                fontSize = 20.sp,
                                modifier = Modifier.semantics { contentDescription = "Add ${Kinds[index].name}" }
                            )
                        }
                    ) { color ->
                        Text(
                            text = "+",
                            color = color,
                            fontSize = 34.sp,
                            modifier = Modifier.rotate(turn).semantics { contentDescription = "Add a note" }
                        )
                    }
                }
            }
        }
    }
}
