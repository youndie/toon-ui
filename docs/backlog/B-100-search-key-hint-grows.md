---
id: B-100
title: "ToonSearchField: the key hint's plate grows to its text, and the sidebar's field takes a caller's focus"
status: done
priority: P1
size: XS
stage: stage-5-desktop
epic: feature-components
blocked_by: [B-71]
---

# B-100 — ToonSearchField: the key hint's plate grows to its text, and the sidebar's field takes a caller's focus

A request from pisar, which runs on Windows since 2026-12-01 and words its shortcut hints for the host: it passes
`keyHint = "Ctrl+K"` to `ToonSidebar` and `"Ctrl+F"` to `ToonSearchField`. The plate [B-71](B-71-search-field.md) ported
is the design's `kbdW: 34` whatever `kbd` says, so «Ctrl+K» (12, bold) stood on the plate's border on Windows 11.

- **The decision** (the owner's, 2026-12-01): fix it in the kit, not in the consumer. The plate grows to its text, and
  34 dp stays its least width, so the design's «⌘K» does not move.
- **Rejected:** the consumer shortening its hint, or drawing its own; a plate fixed wider for every hint, which moves
  the design's cells.

- **The same consumer's second request** (pisar B-73): bind the shortcut the hint names, which needs a way to focus the
  sidebar's field. `ToonSidebar` gave the caller none.

- AC: «Ctrl+K» inside its plate with clear space on both sides, in every theme; «⌘K» on the design's 34 dp; no existing
  golden re-recorded; a mutant fixing the plate at 34 is caught. `ToonSidebar` passes its `keyHint` through, so it is
  covered by the same change.
- AC (focus): a caller's `FocusRequester` focuses the sidebar's search field; when none is given nothing changes and no
  golden moves; a mutant that does not apply it is caught.
- Anchors: `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonSearchField.kt`, `toon-core/src/commonMain/kotlin/io/github/youndie/toon/component/ToonSidebar.kt`

## Findings (2026-12-01)

- **Built.** `toonSearchFieldKeyHintWidth` measures the hint in its own style and adds 7 dp a side, never under 34 dp and
  never past what leaves the input its start (the field's width less 38, 9 and 7 dp). The plate's outline
  (`ToonSearchFieldLook.kbdW`, the engine's own `kbdW` option), the hint's centre and the input's room (the design's
  `iw`, now the plate plus 16 dp) all read that width. No cell of the design moves, so nothing is listed in
  `ToonDepartures`; the engine-frame test now passes the cell's `kbdW` through instead of comparing it with 34.
- **Every number designed here (D13):**
  | What | Value | Why |
  |---|---|---|
  | padding a side | 7 dp | «⌘K» measures at most 20 dp in every theme's face, so 7 a side keeps the design's 34 |
  | least width | 34 dp | the design's plate |
  | most width | field − 54 dp | the input keeps its 38 dp start and the 7 dp before the plate |
- **Measured** (`the hint's plate grows…`, density 1, at 276 dp): «⌘K» 34 dp in all three themes; «Ctrl+K» 51 dp
  (Ink & Gouache) and 49 dp (Bright Cel); «Ctrl+F» 50 / 49; «Ctrl+Shift+F» 84 / 80. The hint's ink stands 6.9–7.9 dp
  clear of the plate's outline on either side, centred to under 0.5 dp.
- **Goldens** `SearchField/KeyHint_InkGouacheLight`, `…Night`, `…BrightCel`: «⌘K» over «Ctrl+K», 308 × 124; looked at.
  No other golden moved (`viddikRecord` wrote only these three).
- **Mutants**, each caught by `the hint's plate grows…`: the plate fixed at 34 (also the three `KeyHint` goldens, 2 %
  of pixels each, and `a hint as wide as the field…`); the outline at 34 with the label measured; the label's centre
  at 34; the input's room at 34.
- **Focus.** `ToonSidebar(searchFocus: FocusRequester? = null)`, the last parameter, applied to the field's modifier.
  `ToonSearchField` needs no parameter: a `Modifier.focusRequester` in its `modifier` reaches the input, since the
  requester focuses the first focusable under it, and its KDoc says so. The test `the caller's searchFocus puts the
  caret in the search field` starts with focus on a row, requests the field and types into it. A mutant that leaves the
  requester off fails it (`assertIsFocused`). The ABI dump moves by the one parameter: the JVM name of `ToonSidebar`
  changes, so a consumer recompiles against this version.
