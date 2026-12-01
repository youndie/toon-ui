package io.github.youndie.toon.parity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.toon.component.ToonSearchField
import io.github.youndie.toon.theme.ToonTheme
import io.github.youndie.toon.tokens.ToonTokens
import io.github.youndie.toon.tokens.brightCel
import io.github.youndie.toon.tokens.inkGouacheLight
import io.github.youndie.toon.tokens.inkGouacheNight
import io.github.youndie.viddik.annotations.ViddikScreenshot

// B-100: the key hint's plate grows to its text. The design's «⌘K» on its 34 dp plate over a Windows
// consumer's «Ctrl+K» on a wider one, at the design's 276 dp, on the theme's stage. Goldens only:
// the design draws «⌘K» alone, which the extension's frames hold.

private const val PAD = 16
private const val GAP = 12
private const val W = 276 + 2 * PAD
private const val H = 2 * 40 + GAP + 2 * PAD

@Composable
private fun KeyHintCell(tokens: ToonTokens) {
    ToonTheme(tokens) {
        Column(
            Modifier.size(W.dp, H.dp).background(tokens.colors.stage).padding(PAD.dp),
            verticalArrangement = Arrangement.spacedBy(GAP.dp),
        ) {
            ToonSearchField("", {}, "Поиск по созвонам", keyHint = "⌘K")
            ToonSearchField("", {}, "Поиск по созвонам", keyHint = "Ctrl+K")
        }
    }
}

@ViddikScreenshot(group = "SearchField", name = "KeyHint_InkGouacheLight", width = W, height = H)
@Composable
fun SearchFieldKeyHintInkGouacheLight() = KeyHintCell(inkGouacheLight)

@ViddikScreenshot(group = "SearchField", name = "KeyHint_InkGouacheNight", width = W, height = H)
@Composable
fun SearchFieldKeyHintInkGouacheNight() = KeyHintCell(inkGouacheNight)

@ViddikScreenshot(group = "SearchField", name = "KeyHint_BrightCel", width = W, height = H)
@Composable
fun SearchFieldKeyHintBrightCel() = KeyHintCell(brightCel)
