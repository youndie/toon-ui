package io.github.youndie.toon.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.youndie.toon.theme.ToonTheme
import io.github.youndie.toon.tokens.ToonTokens
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-103: the link's words, its wavy underline 5 dp under their baseline and as wide as they are, its
 * 48 dp box, and the click. Drawn at density 2, where an underline placed in pixels instead of dp lands
 * at half the depth and half the width.
 */
@OptIn(ExperimentalTestApi::class)
class ToonLinkTest {
    @Test
    fun `a click acts, a disabled link does not, and the box is at least 48 dp`() {
        var clicks = 0
        runComposeUiTest {
            setContent {
                ToonTheme {
                    ToonLink("Дать имена", { clicks++ }, Modifier.testTag("link"))
                }
            }
            onNodeWithTag("link").assertHeightIsAtLeast(48.dp).performClick()
            assertEquals(1, clicks)
        }
        runComposeUiTest {
            setContent { ToonTheme { ToonLink("Дать имена", { clicks++ }, Modifier.testTag("link"), enabled = false) } }
            onNodeWithTag("link").performClick()
            assertEquals(1, clicks, "a disabled link does nothing")
        }
    }

    @Test
    fun `the underline waves in its colour under the words, as wide as they are, at density 2`() {
        val line = Color(0xFF00C853)
        runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    ToonTheme {
                        // The tag before the padding: the frame holds 10 dp round the link, where a line too long shows.
                        Box(Modifier.testTag("frame").background(Color.White).padding(10.dp)) {
                            ToonLink("Отменить", {}, color = Color.Black, underline = line)
                        }
                    }
                }
            }
            val px = onNodeWithTag("frame").captureToImage().toPixelMap()

            fun isLine(
                x: Int,
                y: Int,
            ): Boolean {
                val p = px[x, y]
                return abs(p.red - line.red) < 0.2f && abs(p.green - line.green) < 0.2f &&
                    abs(p.blue - line.blue) < 0.2f
            }

            fun isInk(
                x: Int,
                y: Int,
            ): Boolean = px[x, y].let { it.red < 0.3f && it.green < 0.3f && it.blue < 0.3f }
            val lineRows = (0 until px.height).filter { y -> (0 until px.width).count { isLine(it, y) } > 0 }
            val lineCols = (0 until px.width).filter { x -> (0 until px.height).any { isLine(x, it) } }
            val inkRows = (0 until px.height).filter { y -> (0 until px.width).any { isInk(it, y) } }
            val inkCols = (0 until px.width).filter { x -> (0 until px.height).any { isInk(x, it) } }
            assertTrue(lineRows.isNotEmpty(), "no underline drawn")
            // The words' lowest ink is the baseline (no descenders in «Отменить»): the line's middle is
            // 5 dp under it, its wave 1.5 dp up and down and 2 dp thick, so it spans about 10 px here.
            val mid = (lineRows.first() + lineRows.last()) / 2f
            val depth = (mid - inkRows.last()) / 2f
            assertTrue(depth in 4f..6.5f, "the line's middle is $depth dp under the words")
            assertTrue(lineRows.size in 7..14, "the line spans ${lineRows.size} px")
            // As wide as the words, within a px of each end.
            assertTrue(
                abs(lineCols.first() - inkCols.first()) <= 4,
                "starts at ${lineCols.first()}, words at ${inkCols.first()}",
            )
            assertTrue(
                abs(lineCols.last() - inkCols.last()) <= 4,
                "ends at ${lineCols.last()}, words at ${inkCols.last()}",
            )
            // It waves: its top row is not one straight run.
            val top = (0 until px.width).count { isLine(it, lineRows.first()) }
            assertTrue(top < lineCols.size / 2, "a straight line, $top of ${lineCols.size} columns in its top row")
        }
    }
}
