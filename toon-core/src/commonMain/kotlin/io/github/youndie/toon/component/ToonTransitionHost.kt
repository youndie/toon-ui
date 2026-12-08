package io.github.youndie.toon.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.youndie.toon.InternalToonApi
import io.github.youndie.toon.draw.ToonLayer
import io.github.youndie.toon.draw.ToonRadii
import io.github.youndie.toon.draw.ToonScene
import io.github.youndie.toon.draw.ToonSegments
import io.github.youndie.toon.draw.drawScene
import io.github.youndie.toon.draw.inDp
import io.github.youndie.toon.draw.sizeDp
import io.github.youndie.toon.fx.drawToonIris
import io.github.youndie.toon.fx.toonHoleOutline
import io.github.youndie.toon.fx.toonIrisAt
import io.github.youndie.toon.fx.toonStarsScene
import io.github.youndie.toon.motion.toonSpring
import io.github.youndie.toon.theme.Toon
import io.github.youndie.toon.tokens.ToonColors
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

// The three screen transitions of the v1 page (B-44), ported from the engine's `pushAt`, `irisAt` and
// `holeScene`: a host the library owns, which takes the old and the new screen as composables and
// is tied to no navigation library (research D2). The engine draws `miniScreen` stand-ins; here the
// screens are whatever the caller composes, so only the motion is the engine's.

/** How a [ToonTransitionHost] goes from one screen to the next. */
public enum class ToonTransition {
    /** The old screen leans 6 dp the wrong way and leaves left with a smear; the new one flies in from the right. */
    Push,

    /** The FX 6 iris: closes on the tapped control, holds on ink, opens on the new scene. */
    Scene,

    /** The tapped card bursts through the screen: its cracked silhouette grows until the new screen fills it. */
    Hole,
}

/**
 * Shows [content] for [target], and when [target] changes plays [transition] from the old screen to
 * the new one over the whole of its box, which it clips. [origin] is the tapped element in dp within
 * the box: the iris closes on its centre and the hole bursts from it, growing until it covers the
 * box. Without one, the page's own places: the iris on a point 46 dp above the bottom middle, the hole
 * from the second card. Each screen keeps its state across the transition: the old one does not start
 * over when it begins to leave, nor the new one when it has arrived (B-57).
 */
@Composable
public fun <S> ToonTransitionHost(
    target: S,
    modifier: Modifier = Modifier,
    transition: ToonTransition = ToonTransition.Push,
    origin: Rect? = null,
    content: @Composable (S) -> Unit,
) {
    val reduce = Toon.reduceMotion
    val state = remember { ToonTransitionState(target) }
    // The switch and its frames in one effect: a new target cancels the one playing and starts its own.
    LaunchedEffect(target) {
        state.go(target, transition)
        while (state.running()) withFrameMillis { state.tick(it) }
    }
    // One movable composition per screen, so a screen moving between the frame's slots keeps its state.
    val body = rememberUpdatedState(content)
    val screens = remember { ToonScreens(body) }
    val age = state.age()
    val from = state.from?.takeIf { age != null }
    screens.retain(state.current, from)
    ToonTransitionFrame(
        state.kind,
        age,
        reduce,
        origin,
        modifier,
        from = from?.let(screens::get),
        to = screens[state.current],
    )
}

/**
 * The host's screens, one movable composition each, kept for as long as the host remembers this:
 * a screen's composition lives while it is the current one or the one leaving, and a screen that
 * left is composed anew when it comes back. A map rather than a `remember` per screen because which
 * screens there are changes with the target, and a composable cannot remember a varying set.
 */
private class ToonScreens<S>(
    private val body: State<@Composable (S) -> Unit>,
) {
    private val made = mutableMapOf<S, @Composable () -> Unit>()

    fun retain(
        current: S,
        from: S?,
    ) {
        made.keys.retainAll(setOf(current, from))
    }

    operator fun get(screen: S): @Composable () -> Unit =
        made.getOrPut(screen) { movableContentOf { body.value(screen) } }
}

/** How long each transition plays, as the v1 page gives it: push 450 ms, scene 600, hole 460. */
internal fun toonTransitionMs(kind: ToonTransition): Float =
    when (kind) {
        ToonTransition.Push -> 450f
        ToonTransition.Scene -> 600f
        ToonTransition.Hole -> 460f
    }

/** Under reduce motion every transition is the page's `cross-fade 120`. */
private const val REDUCED_FADE_MS = 120f

/** The host's clock: which screen is shown, which it came from, and how long ago. */
@Stable
internal class ToonTransitionState<S>(
    initial: S,
) {
    var nowMs by mutableLongStateOf(0L)
    var starts by mutableStateOf(0)
    var current by mutableStateOf(initial)
    var from by mutableStateOf<S?>(null)
    var kind by mutableStateOf(ToonTransition.Push)
    private var at: Long? = null

    fun go(
        to: S,
        how: ToonTransition,
    ) {
        if (to == current) return
        from = current
        current = to
        kind = how
        at = PENDING_START
        starts++
    }

    fun tick(now: Long) {
        nowMs = now
        if (at == PENDING_START) at = now
    }

    /** Milliseconds into the transition, or null once it has played. */
    fun age(): Float? =
        nowMs
            .let { now -> at?.let { if (it == PENDING_START) 0f else (now - it).toFloat() } }
            ?.takeIf { it < toonTransitionMs(kind) }

    fun running(): Boolean = age() != null
}

private const val PENDING_START = -1L

/** The engine's `pushAt` at [t] ms over a screen [w] dp wide: the old screen's offset and smear, the new one's offset. */
internal data class ToonPushMotion(
    val ax: Float,
    val asx: Float,
    val bx: Float,
)

/** The engine's `pushAt`: leans 6 dp for 60 ms, leaves with ease-in in 180 and a 1.35× smear; the new screen springs in from 90. */
internal fun toonPushAt(
    t: Float,
    w: Float,
): ToonPushMotion {
    var ax = 0f
    var asx = 1f
    if (t < 60) {
        ax = 6 * t / 60
    } else {
        val u = c01((t - 60) / 180)
        ax = 6 - (w + 6) * u * u
        asx = 1 + .35f * sin(PI.toFloat() * u)
    }
    return ToonPushMotion(ax, asx, if (t < 90) w else w * toonSpring((t - 90) / 1000, .74f, 24f))
}

/** The hole transition at [t] ms: how much the silhouette has grown, and the new screen's opacity. */
internal data class ToonHoleMotion(
    val scale: Float,
    val newOp: Float,
)

/**
 * The engine's `holeScene` motion: the silhouette holds 15 % of 380 ms, then grows ×10 ease-in 2.2 —
 * ×[grow] + 1 where the box needs more to be covered (B-57); the new screen fades in from 380 in 80.
 */
internal fun toonHoleAt(
    t: Float,
    grow: Float = HOLE_GROW,
): ToonHoleMotion {
    val u = c01(t / 380)
    val e = if (u < .15f) 0f else ((u - .15f) / .85f).pow(2.2f)
    return ToonHoleMotion(1 + e * grow, if (t >= 380) c01((t - 380) / 80) else 0f)
}

/** The hole has grown over the whole box when the new screen starts to fade in. */
private const val HOLE_COVERED_MS = 380f

/** The engine's growth: ×10, enough for the 180 × 320 screen of the page. */
private const val HOLE_GROW = 9f

/** How far past the box's edge the grown silhouette reaches, beyond its teeth (B-57). */
private const val HOLE_REACH = 8f

/**
 * How much the hole grows from the card [x], [y], [w], [h] to cover a box [boxW] × [boxH]: the
 * engine's ×10, or as much more as the farthest edge of the box needs (B-57). The engine's page
 * never needs more; a larger box, or a card off its centre, does.
 */
internal fun toonHoleGrow(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    boxW: Float,
    boxH: Float,
): Float {
    val cx = x + w / 2
    val cy = y + h / 2
    val across = (max(cx, boxW - cx) + HOLE_REACH) / (w / 2)
    val down = (max(cy, boxH - cy) + HOLE_REACH) / (h / 2)
    return max(HOLE_GROW, max(across, down) - 1)
}

private fun c01(v: Float) = max(0f, min(1f, v))

/** The page's tapped card for the hole: the second of three, 14 dp in, 82 down, 46 tall. */
private val HOLE_CARD_RADII = ToonRadii(10f, 7f, 11f, 8f)

/** The hole [t] ms in: its paper [edge] and the [cut] the new screen shows through, points in dp. */
internal class ToonHoleCut(
    val edge: FloatArray,
    val cut: FloatArray,
)

/**
 * The hole [t] ms in from the card [x], [y], [w], [h]: the engine's `hole` silhouette at 0.05 grown
 * about the card's centre by [grow] (see [toonHoleGrow]), or null before it opens and once it covers
 * the box at 380 ms. The engine fills the cut with the surface and fades the new screen in over it
 * from 380; here the new screen shows through the cut as it grows (B-57).
 */
internal fun toonHoleCut(
    t: Float,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    grow: Float = HOLE_GROW,
): ToonHoleCut? {
    if (t <= 0 || t >= HOLE_COVERED_MS) return null
    val cx = x + w / 2
    val cy = y + h / 2
    val k = toonHoleAt(t, grow).scale
    val outline = toonHoleOutline(.05f, x, y, w, h, HOLE_CARD_RADII, 5)

    fun grown(p: FloatArray) = FloatArray(p.size) { if (it % 2 == 0) cx + (p[it] - cx) * k else cy + (p[it] - cy) * k }
    return ToonHoleCut(grown(outline.edge), grown(outline.ink))
}

/** The hole's paper edge, under the new screen showing through its cut. */
@OptIn(InternalToonApi::class)
internal fun toonHoleEdgeScene(
    colors: ToonColors,
    cut: ToonHoleCut,
): ToonScene = ToonScene(listOf(ToonLayer(cut.edge, ToonSegments.Line, true, colors.holeEdge)), emptyList())

/** The stars of the impact over the card at [x], [y], [w] wide, [t] ms in, as the engine's `holeScene` has them. */
internal fun toonHoleStarsScene(
    colors: ToonColors,
    t: Float,
    x: Float,
    y: Float,
    w: Float,
): ToonScene = if (t <= 0 || t >= 420) ToonScene.Empty else toonStarsScene(colors, t / 380, x + w / 2, y, 30f)

/** A closed polygon of points in dp as a shape, for clipping a screen to the hole. */
private class ToonPolygonShape(
    private val points: FloatArray,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline =
        Outline.Generic(
            Path().apply {
                val d = density.density
                moveTo(points[0] * d, points[1] * d)
                for (i in 2 until points.size step 2) lineTo(points[i] * d, points[i + 1] * d)
                close()
            },
        )
}

/**
 * One frame of a transition [ageMs] in (null: none playing), between [from] and [to] over the whole
 * box: the host's drawing, and what a fixture freezes at a page timestamp.
 */
@Composable
internal fun ToonTransitionFrame(
    kind: ToonTransition,
    ageMs: Float?,
    reduceMotion: Boolean,
    origin: Rect?,
    modifier: Modifier = Modifier,
    from: (@Composable () -> Unit)?,
    to: @Composable () -> Unit,
) {
    val colors = Toon.tokens.colors
    val density = LocalDensity.current.density
    BoxWithConstraints(modifier.clipToBounds()) {
        val layers =
            if (ageMs == null || from == null) {
                ToonFrameLayers()
            } else {
                toonFrameLayers(kind, ageMs, reduceMotion, origin, maxWidth.value, maxHeight.value, density, colors)
            }
        // Each screen is called at one place whatever plays, only its layer changing: a slot called
        // from two branches is two places, and a screen that is not movable starts over between them.
        val fromLayer = layers.from
        if (fromLayer != null && from != null) Box(fromLayer) { from() }
        layers.under?.let { Canvas(Modifier.fillMaxSize(), onDraw = it) }
        Box(layers.to) { to() }
        layers.over?.let { Canvas(Modifier.fillMaxSize(), onDraw = it) }
    }
}

/**
 * What one frame draws, bottom to top: the old screen's layer (null: the old screen is not shown),
 * a drawing over it, the new screen's layer, and a drawing over both.
 */
private class ToonFrameLayers(
    val from: Modifier? = null,
    val under: (DrawScope.() -> Unit)? = null,
    val to: Modifier = Modifier,
    val over: (DrawScope.() -> Unit)? = null,
)

/** The layers of [kind] [t] ms in over a box [w] × [h] dp, [density] pixels to the dp. */
private fun toonFrameLayers(
    kind: ToonTransition,
    t: Float,
    reduceMotion: Boolean,
    origin: Rect?,
    w: Float,
    h: Float,
    density: Float,
    colors: ToonColors,
): ToonFrameLayers {
    if (reduceMotion) {
        val f = min(1f, t / REDUCED_FADE_MS)
        return ToonFrameLayers(
            from = Modifier.fillMaxSize().graphicsLayer { alpha = 1 - f },
            to = Modifier.fillMaxSize().graphicsLayer { alpha = f },
        )
    }
    return when (kind) {
        ToonTransition.Push -> {
            val a = toonPushAt(t, w)
            // The engine's `translate(ax) scaleAbout(W, H/2)`: the old screen smeared from its right edge.
            ToonFrameLayers(
                from =
                    Modifier.fillMaxSize().graphicsLayer {
                        translationX = a.ax * density
                        scaleX = a.asx
                        transformOrigin = TransformOrigin(1f, .5f)
                    },
                to = Modifier.fillMaxSize().graphicsLayer { translationX = a.bx * density },
            )
        }

        ToonTransition.Scene -> {
            val a = toonIrisAt(t)
            val cx = origin?.center?.x ?: (w / 2)
            val cy = origin?.center?.y ?: (h - 46)
            // Both screens stay composed; the iris shows the old one until it has closed.
            ToonFrameLayers(
                from = Modifier.fillMaxSize().graphicsLayer { alpha = if (a.scene == 0) 1f else 0f },
                to = Modifier.fillMaxSize().graphicsLayer { alpha = if (a.scene == 1) 1f else 0f },
                over = { inDp { drawToonIris(colors, a.k, sizeDp.width, sizeDp.height, cx, cy) } },
            )
        }

        ToonTransition.Hole -> {
            val card = origin ?: Rect(14f, 82f, 14f + (w - 28), 82f + 46)
            val grow = toonHoleGrow(card.left, card.top, card.width, card.height, w, h)
            val cut = toonHoleCut(t, card.left, card.top, card.width, card.height, grow)
            // The new screen shows through the cut, and whole once the hole has covered the box (B-57).
            val covered = t >= HOLE_COVERED_MS
            ToonFrameLayers(
                from = Modifier.fillMaxSize().graphicsLayer { alpha = if (covered) 0f else 1f },
                under = {
                    inDp {
                        cut?.let { drawScene(toonHoleEdgeScene(colors, it)) }
                    }
                },
                to =
                    Modifier.fillMaxSize().graphicsLayer {
                        alpha = if (covered || cut != null) 1f else 0f
                        if (cut != null) {
                            clip = true
                            shape = ToonPolygonShape(cut.cut)
                        }
                    },
                over = { inDp { drawScene(toonHoleStarsScene(colors, t, card.left, card.top, card.width)) } },
            )
        }
    }
}
