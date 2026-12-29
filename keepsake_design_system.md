---
name: "Keepsake — Calm Obsidian Tonal (StoryPad × shadcn/ui)"
description: "Minimal, calm, offline-first Material 3 dark design system pairing a quiet archival dot-matrix canvas with flat tonal charcoal surfaces, 1dp hairline borders, editorial serif/sans/mono typography, and restrained burnt terracotta accents."
---

## Overview

Keepsake is an offline-first private journaling, quick notes, event countdown, habit tracking, and focus companion for Android. The design system combines **StoryPad**'s quiet continuous timeline and distraction-free writing canvas with **shadcn/ui**'s strict tokens, flat tonal surfaces, and crisp `1dp` hairline borders — zero heavy blurs, zero loud drop glows, zero decorative clutter.

## Colors

The palette stays strictly anchored in four core values:

- **Matte Black (`#000000`):** Full-bleed canvas behind the quiet archival dot-matrix grid.
- **Card Surface (`#131211` at `95%` alpha):** Calm, flat tonal surface for cards, grouped settings lists, and sheets.
- **Dock Surface (`#111110` at `96%` alpha):** Slim floating bottom navigation capsule.
- **Hairline Border (`#F4F3EE` at `8%` alpha):** Ultra-crisp flat `1dp` border separating surfaces (`10%` on the bottom dock, `#B34F2B` only for active selection / focus).
- **Bone (`#F4F3EE`):** Primary reading text, active navigation icons, and editorial serif headings.
- **Warm Gray (`#B1ADA1`):** Secondary metadata, muted labels, and the quiet ambient dot matrix (`~11%` opacity with gentle radial touch ripple).
- **Terracotta (`#B34F2B`):** Primary accent reserved strictly for high-signal items — active today badges, the flat rounded center Search button, primary Save/FAB actions, habit streak completions, and search match highlights.

## Typography & Re-Anchored Text Scale

100% offline/system-bundled pairing:
- **Serif (`FontFamily.Serif`):** Screen greetings, story/note titles, and large display numerals (tightened negative letter-spacing).
- **Sans (`FontFamily.SansSerif`):** Crisp body copy (`~1.5x` line height) and UI controls.
- **Mono (`FontFamily.Monospace`, `fontFeatureSettings = "tnum"`):** Tabular timers, countdowns, dates, timestamps, and counts.

App-wide `text_scale` setting (persisted in `settings`, adjustable live in **Profile → Preferences**):
- **`small` = `1.00f`** *(default baseline)*
- **`medium` = `1.12f`** *(noticeably larger)*
- **`large` = `1.25f`** *(comfortably large)*

Single-line UI controls (`SegmentedPill`, `KeepsakeBottomBar` labels, chips, headers) enforce `maxLines = 1`, `softWrap = false`, and `TextOverflow.Ellipsis` with flexible `weight(1f)` sizing so layouts never clip or wrap awkwardly at `Large (1.25f)`.

## Radius Tokens (`ui/theme/Tokens.kt`)

```yaml
radius:
  sm: 8dp     # calendar day highlights, small checkboxes
  md: 12dp    # search input, bottom sheet inputs, center Search button
  lg: 16dp    # story cards, note cards, grouped settings/habit cards
  xl: 24dp    # large modal surfaces
  full: 9999dp # pills, chips, floating bottom dock, FABs
```

## Layout & Screen Identity

- **Journal / Stories (`HomeScreen`):** Continuous `1dp` left vertical rail (`#F4F3EE` at `10%` alpha) connecting month pills and fixed-height (`152dp`) story cards with memoized live formatted previews. Unified fixed spacing constants apply identically in both empty and populated states:
  - `StoryToStoryGap = 12dp`
  - `MonthSectionGap = 148dp`
- **Notes (`NotesScreen`):** Opens in **2-column Square Grid** layout by default (with a compact header toggle to switch to **List** view). Flat hairline cards display Title at top, interactive checkboxes / formatted preview in the middle, and tabular **time added** pinned bottom-left.
- **Entry Editor (`EntryEditorScreen`):** StoryPad zen canvas — borderless title and body, live WYSIWYG `RichTextDocument` spans (`Bold`, `Italic`, `Underline`, `Strikethrough`, lists, blockquotes), explicit top-right checkmark (**✓**) Save button, hidden-by-default attachment strip inside the bottom toolbar. Story toolbar omits Checklist/H1/H2; Note editor keeps only lists, interactive checklists, and Undo/Redo (no metadata clutter).
- **Events & Calendar (`EventsScreen`):** Expandable Week ↔ Full Month calendar card with flat `8dp` rounded-square highlights and tiny dot markers. Tapping an empty date opens the `70%` dark `ModalBottomSheet` pre-filled with that date.
- **Focus (`FocusScreen`):** Minimal Pomodoro ring card + **Habits** grouped in a single hairline-divided card (`Card` + `HorizontalDivider`).
- **Bottom Navigation Bar (`KeepsakeBottomBar`):** Slim `58dp` floating dock (`#111110` 96%, `1dp` `#F4F3EE` 10% border), bone active state, and flat rounded `#B34F2B` center Search button with zero outer glow.

## Motion

Subtle, calm, tactile feedback:
- `Modifier.pressScale(0.985f)` spring compression (`dampingRatio = 0.7f, stiffness = 400f`, non-consuming).
- Quiet `~11%` dot-matrix archival background with smooth `~760ms` radial touch ripple on `PointerEventPass.Initial` (zero allocations inside `onDraw`).
