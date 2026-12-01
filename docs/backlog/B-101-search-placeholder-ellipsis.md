---
id: B-101
title: "ToonSearchField: a placeholder crowded by a wide key hint ends in an ellipsis"
status: done
priority: P1
size: XS
stage: stage-5-desktop
epic: feature-components
blocked_by: [B-100]
---

# B-101 — ToonSearchField: a placeholder crowded by a wide key hint ends in an ellipsis

A follow-up to [B-100](B-100-search-key-hint-grows.md), from pisar on Windows with toon-core `0.1.0.51`. At the
narrowest window (960 × 600) its sidebar's field is about 230 dp. There «Ctrl+K»'s wider plate leaves «Поиск по
созвонам» too little room. The placeholder was clipped at the input's end (B-71), so it drew «Поиск по созвона» with
the «м» cut in half and no ellipsis. With «⌘K» or at 1280 wide it fitted.

- **The decision:** the placeholder takes the input's room (the design's `iw`, which since B-100 follows the
  measured plate) as its width and ends in an ellipsis there. The kit's single-line labels already do this through
  `ToonLabel.maxWidth`. The kit has no fade for text.
- **Rejected:**
  - keeping the clip, which cuts a letter wherever the room ends;
  - narrowing the plate, which brings back B-100's hint on the plate's border;
  - letting the placeholder run under the plate, as the design's HTML does, since the value stops at the input's end.

- AC: «Поиск по созвонам» with «Ctrl+K» in a 230 dp field ends in an ellipsis short of the plate, in every theme. A
  placeholder that fits does not move, and no existing golden is re-recorded. A mutant keeping the clip is caught.
- Anchors: `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonSearchField.kt`

## Findings (2026-12-01)

- **Built.** `toonSearchFieldPlaceholder` takes the room and sets it as the label's `maxWidth`. The draw no longer
  clips. A placeholder that fits is laid out as before, and no golden moved (`viddikRecord` wrote only the three new
  ones).
- **Test:** `a narrow field ends its placeholder in an ellipsis short of a wide hint's plate` takes a 230 dp field
  with «Ctrl+K» in Ink & Gouache Light. The input ends at 165 dp (38 + 2 + 125), and the placeholder's ink stops before
  it, within 12 dp. The test reads the drawn pixels: the last 6 px of ink span at most 3 rows, which is the ellipsis's
  dot. A cut letter spans the x-height.
- **Goldens:** `SearchField/KeyHintNarrow_InkGouacheLight`, `…Night` and `…BrightCel`, 262 × 72. Each shows «Поиск по
  созво…» with clear space before the «Ctrl+K» plate. I looked at all three.
- **Mutants:**
  - no width on the placeholder: the narrow test fails (ink to 172 px past 165), and so does `a long placeholder
    stops where the value would` (ink to 275 px);
  - the 0.1.0.51 clip restored: the narrow test fails (rows 17..25 at the end, a letter), and the three
    `KeyHintNarrow` goldens fail (0.42–0.56 % of pixels).
