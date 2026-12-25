package io.github.amjad_awad_allah.lavalamp.sample

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.amjad_awad_allah.lavalamp.LavaAudio
import io.github.amjad_awad_allah.lavalamp.LavaAudioProcessor
import io.github.amjad_awad_allah.lavalamp.LavaButton
import io.github.amjad_awad_allah.lavalamp.LavaButtonDefaults
import io.github.amjad_awad_allah.lavalamp.LavaLamp
import io.github.amjad_awad_allah.lavalamp.LavaLampColors
import io.github.amjad_awad_allah.lavalamp.LavaParticles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val Silence = listOf(0f, 0f, 0f)

/** A player whose background takes its colors from the cover and moves with the music, or with the microphone. */
@Composable
fun MusicPlayerScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var song by rememberSaveable { mutableStateOf(DemoSong.NEON_TIDE) }
    var isPlaying by remember { mutableStateOf(false) }
    var usesMicrophone by remember { mutableStateOf(false) }
    var isMicrophoneDenied by remember { mutableStateOf(false) }

    val levels = remember { mutableStateOf(Silence) }
    val progress = remember { mutableFloatStateOf(0f) }
    PlaySong(song, isPlaying, levels, progress)
    if (usesMicrophone) ListenToMicrophone(levels)

    val context = LocalContext.current
    fun listen() {
        isPlaying = false
        usesMicrophone = true
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        isMicrophoneDenied = !isGranted
        if (isGranted) listen()
    }
    fun play(next: DemoSong) {
        usesMicrophone = false
        isPlaying = true
        song = next
    }

    val cover = remember(song) { song.drawCover() }
    val colors = remember(cover) { cover.lavaColors() }
    var coverBounds by remember { mutableStateOf(Rect.Zero) }

    Box(Modifier.fillMaxSize()) {
        MusicLamp(colors, levels, coverBounds)
        // Keeps the text readable wherever the liquid flows
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 0.8f to Color.Black.copy(0.55f))))

        Column(Modifier.fillMaxSize().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            ScreenHeader("Music Player", "Colors from the cover, motion from the beat", onBack)
            Box(Modifier.weight(1f).padding(horizontal = 72.dp, vertical = 16.dp), contentAlignment = Alignment.Center) {
                Crossfade(cover, label = "cover") { image ->
                    Image(
                        bitmap = image,
                        contentDescription = "Cover of ${song.title}",
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .aspectRatio(1f)
                            .onGloballyPositioned { coverBounds = it.boundsInRoot() }
                            .shadow(24.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                    )
                }
            }
            Column(
                modifier = Modifier.widthIn(max = 480.dp).padding(start = 28.dp, end = 28.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(song.title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(song.artist, color = Color.White.copy(0.75f), fontSize = 15.sp)
                }
                LinearProgressIndicator(
                    progress = { progress.floatValue },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    trackColor = Color.White.copy(0.2f),
                    drawStopIndicator = {}
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    SkipButton("Previous song", isForward = false) { play(song.neighbor(-1)) }
                    LavaButton(
                        onClick = { if (isPlaying) isPlaying = false else play(song) },
                        modifier = Modifier.size(76.dp).semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                        colors = remember(colors) { LavaButtonDefaults.colors(colors.blobs) },
                        contentPadding = PaddingValues(0.dp)
                    ) { color -> PlayIcon(isPlaying, color) }
                    SkipButton("Next song", isForward = true) { play(song.neighbor(1)) }
                }
                DemoChip(if (usesMicrophone) "Listening to your room" else "Use the microphone instead", active = usesMicrophone) {
                    when {
                        usesMicrophone -> usesMicrophone = false
                        context.mayRecord() -> listen()
                        else -> permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                if (isMicrophoneDenied) {
                    Text(
                        "Without the permission the liquid can only follow the songs. You can allow the microphone in the app settings.",
                        color = Color.White.copy(0.75f), fontSize = 12.sp, textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/** On its own, so that a change of [levels] recomposes the lamp only. */
@Composable
private fun MusicLamp(colors: LavaLampColors, levels: State<List<Float>>, coverBounds: Rect) {
    LavaLamp(
        modifier = Modifier.fillMaxSize(),
        blobCount = 16,
        blobScale = 1.15f,
        speed = 0.8f,
        colors = colors,
        audio = LavaAudio(levels.value),
        particles = LavaParticles(count = 50),
        // Flows around the cover instead of hiding behind it. The lamp fills the window, so the bounds fit.
        obstacles = remember(coverBounds) { if (coverBounds.isEmpty) emptyList() else listOf(coverBounds) }
    )
}

/** Plays [song] while [isPlaying] and the app is in front, and reports its loudness and position. */
@Composable
private fun PlaySong(
    song: DemoSong,
    isPlaying: Boolean,
    levels: MutableState<List<Float>>,
    progress: MutableFloatState
) {
    val player by produceState<LoopPlayer?>(null, song) {
        value = null
        progress.floatValue = 0f
        val created = LoopPlayer(withContext(Dispatchers.Default) { song.render() })
        value = created
        awaitDispose { created.release() }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(player, isPlaying, lifecycleOwner) {
        val current = player ?: return@LaunchedEffect
        if (!isPlaying) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            current.play()
            try {
                while (true) {
                    val seconds = current.positionSeconds
                    levels.value = current.loop.levelsAt(seconds)
                    progress.floatValue = seconds / current.loop.seconds
                    delay((SongLoop.LEVEL_STEP_SECONDS * 1000).toLong())
                }
            } finally {
                current.pause()
                levels.value = Silence
            }
        }
    }
}

@Composable
private fun ListenToMicrophone(levels: MutableState<List<Float>>) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        val processor = LavaAudioProcessor(context)
        processor.onSpectrumUpdated = { bass, mids, highs, _ -> levels.value = listOf(bass, mids, highs) }
        // Only while the app is in front, so that the recording indicator does not stay on
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            processor.start()
            try {
                awaitCancellation()
            } finally {
                processor.stop()
                levels.value = Silence
            }
        }
    }
}

/** Repeats a [SongLoop] until it is paused. */
private class LoopPlayer(val loop: SongLoop) {
    private var isReleased = false
    private val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setSampleRate(SongLoop.SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(loop.samples.size * Short.SIZE_BYTES)
        .build()
        .apply {
            write(loop.samples, 0, loop.samples.size)
            setLoopPoints(0, loop.samples.size, -1)
        }

    /** False once released, or if the device could not provide the memory for the sound. */
    private val isUsable: Boolean get() = !isReleased && track.state == AudioTrack.STATE_INITIALIZED

    val positionSeconds: Float
        get() = if (!isUsable) 0f else track.playbackHeadPosition.mod(loop.samples.size) / SongLoop.SAMPLE_RATE.toFloat()

    fun play() {
        if (isUsable) track.play()
    }

    fun pause() {
        if (isUsable) track.pause()
    }

    fun release() {
        isReleased = true
        track.release()
    }
}

private fun DemoSong.neighbor(offset: Int) = DemoSong.entries[(ordinal + offset).mod(DemoSong.entries.size)]

private fun Context.mayRecord() =
    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

@Composable
private fun PlayIcon(isPlaying: Boolean, color: Color) {
    Canvas(Modifier.size(28.dp)) {
        if (isPlaying) {
            val bar = size.copy(width = size.width * 0.28f)
            drawRect(color, topLeft = center.copy(x = size.width * 0.12f, y = 0f), size = bar)
            drawRect(color, topLeft = center.copy(x = size.width * 0.6f, y = 0f), size = bar)
        } else {
            drawPath(triangle(from = size.width * 0.16f, to = size.width, height = size.height), color)
        }
    }
}

@Composable
private fun SkipButton(description: String, isForward: Boolean, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(56.dp).clip(CircleShape).semantics { contentDescription = description }) {
        Canvas(Modifier.size(22.dp)) {
            scale(scaleX = if (isForward) 1f else -1f, scaleY = 1f) {
                drawPath(triangle(from = 0f, to = size.width * 0.8f, height = size.height), Color.White)
                drawRect(Color.White, topLeft = center.copy(x = size.width * 0.84f, y = 0f), size = size.copy(width = size.width * 0.16f))
            }
        }
    }
}

private fun triangle(from: Float, to: Float, height: Float) = Path().apply {
    moveTo(from, 0f)
    lineTo(to, height / 2f)
    lineTo(from, height)
    close()
}
