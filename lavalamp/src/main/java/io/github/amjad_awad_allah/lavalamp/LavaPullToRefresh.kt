package io.github.amjad_awad_allah.lavalamp

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext

/** Default values of [LavaPullToRefresh]. */
object LavaPullToRefreshDefaults {
    /** Colors used when none are given. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors
}

/**
 * Lets the user pull a list down to refresh it: a drop of liquid stretches from the top edge until it comes off. Once
 * let go, it splits into droplets that circle while [isRefreshing], and is swallowed by the edge afterwards.
 *
 * ```
 * LavaPullToRefresh(isRefreshing = model.isLoading, onRefresh = model::reload) {
 *     LazyColumn(Modifier.fillMaxSize()) { … }
 * }
 * ```
 *
 * The content makes room for the liquid by moving down, so whatever is behind this component shows in the gap. The
 * user can push the gap away while refreshing. Pulling needs a pointer: offer another way to refresh as well, such as
 * a menu item, for people who use a keyboard.
 *
 * @param isRefreshing Whether the content is being refreshed. The liquid also appears if this becomes true without a
 * pull.
 * @param onRefresh Called when the user lets go after pulling far enough, at most once for each pull and never while
 * refreshing. Set [isRefreshing] to true from here. Otherwise the liquid goes back at once.
 * @param modifier Size and place of the content.
 * @param enabled When false, the content cannot be pulled.
 * @param colors The first one colors the drop, the others the edge and the droplets. Must not be empty.
 * @param reducedMotion Keeps the droplets together and the content from bouncing, for users who are sensitive to
 * motion. If animations are turned off in the system settings, nothing moves on its own.
 * @param content Must scroll vertically to be pulled, for example a `LazyColumn` that fills the size.
 */
@Composable
fun LavaPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: List<Color> = LavaPullToRefreshDefaults.Colors,
    reducedMotion: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    require(colors.isNotEmpty()) { "LavaPullToRefresh: colors must not be empty" }
    val density = LocalDensity.current.density
    val connection = remember { LavaPullConnection() }
    val isCalm by rememberUpdatedState(reducedMotion)
    SideEffect {
        connection.density = density
        connection.isEnabled = enabled
        connection.isRefreshing = isRefreshing
        connection.onRefresh = onRefresh
    }

    LaunchedEffect(isRefreshing) { connection.isPushedAway = false }
    // Every grab or release takes over from the motion before it. Nothing runs in between.
    LaunchedEffect(isRefreshing, connection.gesture) {
        connection.motion.settle(
            target = {
                when {
                    connection.isHeld -> null
                    isRefreshing && !connection.isPushedAway -> LavaPullMotion.REST
                    else -> 0f
                }
            },
            isRefreshing = isRefreshing,
            isCalm = { isCalm }
        )
    }

    Box(modifier.clipToBounds().nestedScroll(connection), propagateMinConstraints = true) {
        Box(
            modifier = Modifier.pulledBy(connection.motion),
            propagateMinConstraints = true,
            content = content
        )
        if (isRefreshing || connection.motion.isVisible) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.TopCenter) {
                Liquid(
                    motion = connection.motion,
                    colors = colors,
                    isCalm = reducedMotion,
                    modifier = if (isRefreshing) Modifier.progressSemantics() else Modifier
                )
            }
        }
    }
}

/**
 * Moves the content down by the offset of [motion]. While held, only the picture follows the finger: if the content
 * itself moved, it would take away the distance that it measures the finger's way with. It catches up on release, so
 * that touches while refreshing arrive where they should.
 */
private fun Modifier.pulledBy(motion: LavaPullMotion) = this
    .graphicsLayer {
        @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
        translationY = motion.placedOffset * density
    }
    .drawWithContent {
        @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
        translate(top = (motion.offset - motion.placedOffset) * density) { this@drawWithContent.drawContent() }
    }
    .graphicsLayer()

/** Turns what the content does not need of a scroll into a pull. */
private class LavaPullConnection : NestedScrollConnection {
    val motion = LavaPullMotion()
    var density = 1f
    var isEnabled = true
    var isRefreshing = false
    var onRefresh: () -> Unit = {}

    /** Whether the finger moves the content right now. */
    var isHeld = false
        private set

    /** The user has closed the gap while refreshing, and does not want it back. */
    var isPushedAway = false

    /** Changes when the finger takes hold or lets go. */
    var gesture by mutableIntStateOf(0)
        private set

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        // The content only scrolls up once the gap is closed
        if (source == NestedScrollSource.UserInput && available.y < 0f && motion.offset > 0f) drag(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.y > 0f && isEnabled) drag(available.y) else Offset.Zero

    private fun drag(distance: Float): Offset {
        if (!isHeld) {
            isHeld = true
            motion.hold()
            gesture++
        }
        return Offset(0f, motion.drag(distance / density, isRefreshing) * density)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!isHeld) return Velocity.Zero
        isHeld = false
        motion.release()
        gesture++
        if (isRefreshing) {
            isPushedAway = motion.offset < LavaPullMotion.REST / 2f
            return Velocity.Zero
        }
        val isPulled = motion.offset > 0f
        if (motion.isArmed && isEnabled) onRefresh()
        return if (isPulled) available else Velocity.Zero
    }
}

/** Runs until nothing moves anymore. [target] is null while the finger holds the content. */
private suspend fun LavaPullMotion.settle(target: () -> Float?, isRefreshing: Boolean, isCalm: () -> Boolean) {
    val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
    if (timeScale == 0f) {
        snapTo(target() ?: offset, isRefreshing)
        return
    }
    var last = withFrameNanos { it }
    var rests = false
    var isLooping = false
    val onFrame = { now: Long ->
        val seconds = (now - last) / 1_000_000_000f / timeScale
        last = now
        rests = step(seconds, target(), isRefreshing, isCalm())
        isLooping = isRefreshing && hasArrived
    }
    while (!rests) {
        // Tells UI tests not to wait for the end of the loop
        if (isLooping) withInfiniteAnimationFrameNanos(onFrame) else withFrameNanos(onFrame)
    }
}

@Composable
private fun Liquid(motion: LavaPullMotion, colors: List<Color>, isCalm: Boolean, modifier: Modifier) {
    val brushes = remember(colors) { List(LavaLoadingMotion.BLOB_COUNT) { LavaRenderer.blobBrush(colors[it % colors.size]) } }
    val effects = remember { LavaEffectCache(PullLight) }
    Box(
        modifier
            .size(LavaPullMotion.WIDTH.dp, LavaPullMotion.HEIGHT.dp)
            .graphicsLayer {
                // Nothing to melt while the gap is closed
                renderEffect = if (motion.isVisible) effects.forBlobRadius(LavaPullMotion.MELT_RADIUS * density) else null
                clip = true
            }
            .drawBehind {
                @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                if (motion.offset <= 0f) return@drawBehind
                val middle = size.width / 2f
                fun blob(index: Int, x: Float, y: Float, radius: Float) {
                    if (radius > 0f) drawBlob(brushes[index], middle + x * density, y * density, radius * density)
                }
                blob(1, -LavaPullMotion.POOL_SPREAD, LavaPullMotion.POOL_Y, motion.poolRadius * 0.8f)
                blob(2, LavaPullMotion.POOL_SPREAD, LavaPullMotion.POOL_Y, motion.poolRadius * 0.8f)
                blob(0, 0f, LavaPullMotion.POOL_Y, motion.poolRadius)
                blob(0, 0f, motion.dropY * 0.55f, motion.neckRadius)
                for (i in 0 until LavaLoadingMotion.BLOB_COUNT - 1) {
                    blob(i + 1, motion.dropletX(i, isCalm), motion.dropY + motion.dropletY(i, isCalm), motion.dropletRadius)
                }
                blob(0, 0f, motion.dropY, motion.dropRadius)
            }
    )
}

/** Softer light than on a lamp, so that small shapes keep their color. */
private val PullLight = LavaShaderConfig(specularIntensity = 0.35f)
