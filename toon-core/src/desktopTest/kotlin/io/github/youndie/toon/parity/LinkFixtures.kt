package io.github.youndie.toon.parity

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.toon.component.ToonLink
import io.github.youndie.toon.component.ToonPanel
import io.github.youndie.toon.draw.ToonRadii
import io.github.youndie.toon.theme.ToonText
import io.github.youndie.toon.theme.ToonTheme
import io.github.youndie.toon.tokens.ToonTokens
import io.github.youndie.toon.tokens.ToonTypeSpec
import io.github.youndie.toon.tokens.brightCel
import io.github.youndie.toon.tokens.inkGouacheLight
import io.github.youndie.toon.tokens.inkGouacheNight
import io.github.youndie.viddik.annotations.ViddikScreenshot

// B-103: the link has no cell of its own in the design; it is the wavy decoration the desktop screens
// write in running text. Its goldens are its own (research D13): on the stage in the theme's colours, and
// on a chipSelected banner in ink, as pisar's Meeting banners call it.

@Composable
private fun LinkCell(tokens: ToonTokens) {
    ToonTheme(tokens) {
        val c = tokens.colors
        Row(
            Modifier.fillMaxSize().background(c.stage).padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            ToonLink("Дать имя", {})
            ToonPanel(fill = c.chipSelected, shadow = 3.dp, radii = ToonRadii(10f, 14f, 9f, 13f)) {
                Row(
                    Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ToonText("2 голоса без имени.", ToonTypeSpec(15f, 18f, 700, display = false), color = c.ink)
                    ToonLink(
                        "Дать имена",
                        {},
                        spec = ToonTypeSpec(15f, 18f, 800, display = false),
                        color = c.ink,
                        underline = c.ink,
                    )
                }
            }
        }
    }
}

@ViddikScreenshot(group = "Link", name = "Default_InkGouacheLight", width = 520, height = 96)
@Composable
fun LinkInkGouacheLight() = LinkCell(inkGouacheLight)

@ViddikScreenshot(group = "Link", name = "Default_InkGouacheNight", width = 520, height = 96)
@Composable
fun LinkInkGouacheNight() = LinkCell(inkGouacheNight)

@ViddikScreenshot(group = "Link", name = "Default_BrightCel", width = 520, height = 96)
@Composable
fun LinkBrightCel() = LinkCell(brightCel)
