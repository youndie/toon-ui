package io.github.youndie.toon.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.youndie.toon.draw.inDp
import io.github.youndie.toon.theme.Toon
import io.github.youndie.toon.theme.ToonText
import io.github.youndie.toon.tokens.ToonTypeSpec

/**
 * A word that acts, as the desktop design writes one in running text: [text] with a wavy underline
 * [underline] in colour, 2 dp thick and 5 dp under the baseline, as Chrome draws `text-decoration-style:
 * wavy` (the same line as [ToonTranscriptTurn]'s naming link). Its box is at least 48 dp tall, the words
 * centred, so a pointer or a finger finds it; the hand shows over it. [color] and [underline] default to
 * the theme's text and primary; a link on a coloured panel passes the ink for both.
 */
@Composable
public fun ToonLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    spec: ToonTypeSpec = ToonLinkSpec,
    color: Color = Color.Unspecified,
    underline: Color = Color.Unspecified,
    enabled: Boolean = true,
) {
    val c = Toon.colors
    val ink = color.takeOrElse { c.text }
    val line = underline.takeOrElse { c.primary }
    val act by rememberUpdatedState(onClick)
    val density = LocalDensity.current.density
    // The words' baseline and width in the box, in dp, once they are placed.
    var words by remember { mutableStateOf<ToonTurnLink?>(null) }
    Box(
        modifier
            .heightIn(min = 48.dp)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier)
            .semantics {
                role = Role.Button
                if (!enabled) disabled()
                onClick {
                    if (enabled) act()
                    enabled
                }
            }.pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    awaitFirstDown()
                    if (waitForUpOrCancellation() != null) act()
                }
            }.drawWithCache {
                val path = words?.let { toonWavyUnderline(it.x, it.y, it.w) }
                onDrawBehind {
                    if (path != null) inDp { drawPath(path, line, style = Stroke(width = LINK_UNDERLINE)) }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        var baseline by remember { mutableStateOf(0f) }
        ToonText(
            text,
            spec,
            Modifier.onPlaced {
                val at = it.positionInParent()
                words = ToonTurnLink(at.x / density, (at.y + baseline) / density, it.size.width / density)
            },
            color = ink,
            maxLines = 1,
            softWrap = false,
            onTextLayout = { baseline = it.firstBaseline },
        )
    }
}

/** The design's link: 14 dp, weight 700, as in running text. */
public val ToonLinkSpec: ToonTypeSpec = ToonTypeSpec(14f, 16.8f, 700, display = false)
