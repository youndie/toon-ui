---
id: B-104
title: "What kaputt's mutants say about five recent fixes"
status: open
priority: P3
size: S
stage: stage-5-desktop
blocked_by: []
---

# B-104 — What kaputt's mutants say about five recent fixes

`toon-core` mutates through sborka's `io.github.youndie.sborka.mutation` convention (kaputt, youndie/kaputt#5). To see
what it finds, the lines of five recent fixes were replayed on `desktop` on 2026-12-21:

```bash
./gradlew --no-configuration-cache :toon-core:mutationTest -Pmutation.targets=desktop -Pmutation.since=c5536e4~1 \
  "-Pmutation.target=*ToonSearchField.kt,*ToonSidebar.kt,*ToonTitleCard.kt,*ToonStage.kt,*ToonNavigationDrawer.kt,*ToonHover.kt"
```

195 mutants on lines changed since `c5536e4~1` in those files: 158 killed, 1 timed out, 36 survived (6 never executed),
in 103 s on an M1 (the instrumented baseline: 31 s). Counted on the lines each fix wrote (`git blame`):

| fix | killed | timed out | survived |
|---|---|---|---|
| `26729f0` a long title card sub wraps (B-99) | 107 | 1 | 28 |
| `8c2df15` the key hint plate fits its text (B-100) | 28 | 0 | 6 |
| `a695a61` the stage samples its tile off the lines between texels | 16 | 0 | 2 |
| `358e47d` a crowded placeholder ends in an ellipsis (B-101) | — | — | — |
| `c5536e4` a closed drawer passes clicks (B-94) | — | — | — |

`358e47d` and `c5536e4` changed only `@Composable` bodies, which kaputt does not mutate (its README, "Limitations"):
their behaviour stays checked by their own tests, and no mutant says how well.

## Holes — a behaviour no test pins

1. **Three lines stay at 14.** `:341`, `SUB_MAX_LINES` 3 → 2: a sub that wraps to exactly three lines would be set
   smaller; no test wraps one to exactly three.
2. **The ellipsis at the floor.** `ellipsized` (`:388–398`) and the floor branch (`:344–353`) are reached, but what they
   return is not asserted: the words joined without spaces (`:344`, `:393`), whole-word cutting (`:392`, `n` from
   `size - 1` changed or `-` → `+`), the letter loop (`:397`), a lone word wider than the room left uncut (`:348`
   negated, `:353`), and double spaces kept as empty words (`:371`, `:391`). A test that feeds a sub of four or more
   lines at a room where 12 is too large, and reads the third line, kills most of them.
3. **The empty card's floor.** `:586`, `EMPTY_PLAQUE` 260 → 259 or 261 in `toonTitleWordRoom`: no test measures an
   empty card narrower than its plaque.
4. **A long hint's plate.** `ToonSearchField.kt:237`, `KBD_PAD` 7 → 6 in `toonSearchFieldKeyHintWidth`: «Ctrl+K»'s plate
   2 dp narrower passes `ToonSearchFieldTest`, which checks that the text stands inside the plate, not by how much.

## Equivalent — or as good as

- `ToonSearchField.kt:224`, the default `kbdW = if (focus) 0f else KBD_W` (4 mutants): the one production caller
  (`:105`) passes `kbdW`, so the default is never read outside tests.
- `ToonTitleCard.kt:337`, an empty sub's size 14 → 13 or 15: with no lines the card is not `wrapped` (`:532`), so the
  size is never read.
- `ToonSearchField.kt:290`, `o.kbdW > 0f` → `> 1f`: the plate is 0 or at least the design's 34.
- **Equality boundaries** — `<=` → `<` at `ToonTitleCard.kt:341` (two), `:348`, `:373`, `:390`, `:394`: they differ only
  when a measured width equals the room exactly.
- `ToonStage.kt:87–88`, `STAGE_TILE_SHIFT` 0.125 → 1.125 in the rect's size: the tile is drawn one pixel further past
  the bottom-right edge of the box it covers. Equivalent where the stage is clipped to its box; nothing here checks
  that it is.

## Done when

Holes 1–4 each have a test that kills its mutants (rerun the command above, narrowed with `-Pmutation.target`), or the
behaviour is declared as intended here with the reason.
