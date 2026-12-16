---
id: B-103
title: "ToonLink: a word that acts, with the design's wavy underline"
status: done
priority: P1
size: S
stage: stage-5-desktop
epic: feature-components
blocked_by: []
---

# B-103 — ToonLink: a word that acts, with the design's wavy underline

This came from pisar on 2026-12-16 (its B-51). The banners over its transcript hold three actions written
as words: «Отменить» after each voice a profile named, and «Дать имена». The design writes each as running
text with `text-decoration-style: wavy`, 2 px thick, 5 px under the baseline, in ink on the `chipSelected`
banner. The kit drew that line only inside `ToonTranscriptTurn`, for its naming link, and kept it private.
pisar had no way to draw one (research D14 there: a component the kit lacks is the kit's to add).

- **The decision:** a public `ToonLink(text, onClick, …)` draws the words with `ToonTranscriptTurn`'s own
  underline: the same path, now `internal`, and the same numbers. `color` and `underline` default to the
  theme's text and primary, as the turn draws it; a link on a coloured panel passes the ink for both.
  `spec` defaults to the turn's link, 14 dp at 700. The box is at least 48 dp tall with the words centred
  (research §1.6), and the hand shows over it. A disabled link does nothing.
- **Rejected:** an `AnnotatedString` with `TextDecoration.Underline`. Compose has no wavy decoration, and
  the straight line would differ from the turn's link next to it.
- **No design cell.** The link is a decoration the desktop screens write in running text, not a component
  of the design, so it is held to its own goldens (research D13): `Link_Default_*`, on the stage in the
  theme's colours and on a banner in ink.
- **ABI:** new functions only (`ToonLink`, `ToonLinkSpec`).
- AC: the underline is 5 dp under the words' baseline and as wide as they are, at density 2. A click acts
  and a disabled link does not. The box is at least 48 dp. Mutants that place the line in px, drop the wave,
  drop the 48 dp, or let a disabled link act are caught.
- Anchors: `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonLink.kt`

## Findings (2026-12-16)

- **Built:** `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonLink.kt`. It uses
  `toonWavyUnderline` and the `LINK_*` constants of `ToonTranscriptTurn.kt`, now `internal`.
- **Tests:** `ToonLinkTest`, two tests. One checks the click, the disabled link and the 48 dp box. The other
  checks the underline at density 2: in its colour, 4–6.5 dp under the words, as wide as the words within
  2 dp, and waving.
- **Mutants:** six were caught. They were: the baseline in px, the width in px, the line shifted 12 dp, a
  straight line, no 48 dp box, and a disabled link that acts. The width mutant first survived: the test
  frame's tag sat after its padding, so the capture was clipped to the link's own box. The tag now comes
  before the padding.
- **Goldens:** `Link_Default_InkGouacheLight`, `_InkGouacheNight`, `_BrightCel`, recorded on this Mac and
  looked at.
