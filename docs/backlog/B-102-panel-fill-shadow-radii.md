---
id: B-102
title: "ToonPanel takes the sheet's options: a fill, a shadow, radii, and no rim"
status: done
priority: P1
size: S
stage: stage-5-desktop
epic: feature-components
blocked_by: [B-89]
---

# B-102 — ToonPanel takes the sheet's options: a fill, a shadow, radii, and no rim

This came from pisar on 2026-12-16 (its B-51 and B-49). The desktop design calls the extension's `sheet` with
options as well as with a seed. Its banners are filled with `chipSelected` with a 3 dp shadow, and the
recording's silence banner with the warning colour. The settings snippet card is `surface2`. Onboarding's
icon tile is a 56 dp body with its own radii and no rim, and its step dots are 12 dp bodies with no shadow.
`ToonPanel` took only a seed, so pisar had no way to draw any of them (research D14 there: a component the
kit lacks is the kit's to add).

- **The decision:** `ToonPanel` takes `fill` (the theme's paper when unspecified), `shadow` (the theme's
  one step deeper when unspecified; zero draws none), `radii` (before the theme's radius scale;
  `ToonPanelRadii` is the sheet's `[20, 14, 24, 16]`) and `rim` (the engine's `noRim`). The defaults draw
  what it drew before. The internal `toonPanelScene` already took the first three; `rim` is new there.
- **Rejected:** a separate body primitive for the tile and the dots. The panel is the engine's `sheet`,
  which is `body` with options. A dot's own insets and wobble (`ins`, `amp`, `step`) stay the theme's:
  at 12 dp that is a residual for pisar to measure, not a parameter the kit needs yet.
- **ABI:** the composable's JVM and klib signatures change. Source that calls it still compiles, and a
  consumer built against `0.1.0.52` or earlier is rebuilt against the new snapshot.
- AC: the options draw exactly `toonPanelScene` with them, in all three themes. The body is the given
  fill. No rim and no shadow leave those layers out. The defaults draw what the panel drew before, and
  no golden is re-recorded. Mutants that ignore the fill or the rim are caught.
- Anchors: `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonPanel.kt`

## Findings (2026-12-16)

- **Built:** `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonPanel.kt`.
- **Tests:** `ToonPanelTest`. One test checks that the options draw the design's sheet and that the
  defaults draw what the panel drew before: a chip fill with a 3 dp shadow, a warning tile without a rim,
  and a primary dot without a shadow, against the scene pixel for pixel in three themes, and with the
  defaults equal to spelling them out. Another checks that no rim and no shadow leave those layers out.
  The rim is drawn only by Ink & Gouache Night. The existing panel tests, frames and goldens are
  unchanged.
- **Mutants:** the fill ignored, and the rim always drawn. Both are caught.
