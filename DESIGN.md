---
name: Engawa
description: A manga reader where one cover fills the screen and turns over in your hand.
colors:
  ink-ground: "#14110d"
  ink-surface: "#1f1a14"
  ink-raised: "#2b251c"
  ink-selected: "#3d3528"
  paper-text: "#e9e2d3"
  ash-text: "#aca393"
  vermilion: "#e0623f"
  on-vermilion: "#14110d"
  paper-ground: "#f1ecdf"
  paper-surface: "#faf6ec"
  paper-raised: "#e4dcc8"
  paper-selected: "#d3c9b0"
  ink-text: "#1c1812"
  dust-text: "#5a5246"
  vermilion-light: "#a93a24"
  on-vermilion-light: "#faf6ec"
typography:
  figure:
    fontFamily: "Roboto Flex"
    fontSize: "62px"
    fontWeight: 790
    lineHeight: 1.03
    letterSpacing: "-0.035em"
    fontVariation: "'wdth' 116"
  title-large:
    fontFamily: "Roboto Flex"
    fontSize: "25px"
    fontWeight: 760
    lineHeight: 1.16
    letterSpacing: "-0.01em"
    fontVariation: "'wdth' 112"
  screen-title:
    fontFamily: "Roboto Flex"
    fontSize: "24px"
    fontWeight: 720
    lineHeight: 1.2
    fontVariation: "'wdth' 112"
  section:
    fontFamily: "Roboto Flex"
    fontSize: "16px"
    fontWeight: 700
    lineHeight: 1.31
  row-title:
    fontFamily: "Roboto Flex"
    fontSize: "16px"
    fontWeight: 620
    lineHeight: 1.31
  body:
    fontFamily: "Roboto Flex"
    fontSize: "16px"
    fontWeight: 400
    lineHeight: 1.5
  support:
    fontFamily: "Roboto Flex"
    fontSize: "14px"
    fontWeight: 400
    lineHeight: 1.36
  action:
    fontFamily: "Roboto Flex"
    fontSize: "18px"
    fontWeight: 720
rounded:
  joined: "10px"
  selected: "24px"
  group: "26px"
  panel: "32px"
  sheet: "38px"
  card: "40px"
spacing:
  joined-gap: "3px"
  card-gap: "12px"
  screen-edge: "16px"
  section-gap: "22px"
  touch: "48px"
components:
  button-primary:
    backgroundColor: "{colors.vermilion}"
    textColor: "{colors.on-vermilion}"
    typography: "{typography.action}"
    rounded: "{rounded.panel}"
    height: "64px"
  button-tonal:
    backgroundColor: "{colors.ink-selected}"
    textColor: "{colors.paper-text}"
    height: "56px"
  deck-card:
    rounded: "{rounded.card}"
    width: "274px"
    height: "392px"
  deck-card-back:
    backgroundColor: "{colors.ink-surface}"
    rounded: "{rounded.card}"
    width: "274px"
    height: "392px"
  row:
    backgroundColor: "{colors.ink-surface}"
    textColor: "{colors.paper-text}"
    padding: "11px 16px"
  segment-selected:
    backgroundColor: "{colors.paper-text}"
    textColor: "{colors.ink-ground}"
    rounded: "{rounded.selected}"
    height: "48px"
---

# Design System: Engawa

Approved by the owner on 2026-12-22, from mockups. It describes the design to build, not finished code. Pixel values are dp on Android, and text sizes are sp.

## Overview

**North star: the card in your hand.** One cover fills the screen. Turn it over and its chapters are on the back. The same gesture works on a manga and on a source.

- Covers bring the colour. The interface stays in ink and paper.
- Screens lead with a cover, a colour or a large number, then rows.
- Components are Material 3 Expressive. The palette is shared with Mira, but Mira's flat, square components are not.

Behaviour is specified in `docs/deck-brief.md`.

## Colors

| Role | Dark | Light | Material role |
|---|---|---|---|
| Ground | ink-ground | paper-ground | surface |
| Rows, panels, sheets | ink-surface | paper-surface | surfaceContainerLow |
| Controls at rest | ink-raised | paper-raised | surfaceContainerHigh |
| Tonal buttons, current item | ink-selected | paper-selected | secondaryContainer |
| Text | paper-text | ink-text | onSurface |
| Supporting text | ash-text | dust-text | onSurfaceVariant |
| Next action | vermilion | vermilion-light | primary |

- **One orange thing.** Vermilion marks the next action. Do not use it for selection, switches, progress or decoration.
- **Selection is ink on paper, reversed.** Selected segments, switches and chips use the text colour as their fill.
- **Covers tint the ground.** Behind the Deck, the current cover is blurred by 60 and shown at 42% opacity. Behind sources, the source colour does the same.
- Source and genre tiles have their own fixed colours, with white text.
- A source that is not working loses its colour.

This is the only palette, in light and dark. AMOLED is the dark palette on a pure black ground. There are no other colour themes and no wallpaper colours.

## Typography

Roboto Flex is the only family. Titles use its width axis at 108 to 118. Body text stays at normal width.

- Large figures, such as time read or space to clear, use `figure`.
- Page counts and chapter numbers use tabular figures.
- Cover text is part of the artwork, never interface text.
- Buttons and labels use sentence case.

## Layout

- Phone design size is 390 by 844. The Deck card is 274 by 392, centred, with a 12 gap, so the next card shows at the edge.
- From the top: screen title, card, name and progress, action button, small covers, navigation bar.
- Lists switch between Deck and a three-column grid. Sources use two columns.
- Tablets use a navigation rail, with the Deck beside a details pane. In Explore the pane shows what the back of the source card tells. Without a manga or source to show there is no pane.
- Where the window is too low for the full rail, such as on a phone on its side, the rail is compact and names only the open section.
- On a wide window, pages with two kinds of content (details, statistics, search results, settings) put them side by side. An upright or split window gets one column. The groups of a settings page fill two columns of about the same height once the page is 680 wide, also on an upright tablet.
- Buttons that stand alone are at most `MaxActionsWidth` wide and centred. Buttons in a list are as wide as its cards.
- On a tablet on its side, sheets are cards at the right with a margin of 20, a close button, and their button at the bottom. Welcome and the genres fill the window instead. On phones and upright tablets sheets come from below.
- On a wide window, empty pages and errors have their text beside the card.
- Where the blurred cover ends beside a rail or pane, it fades out. In dark mode it is dimmed.
- In settings, the tile of the open page is lighter, and a page beside the overview has no back arrow of its own.
- The action button stays in the same place on every Deck.

## Elevation & Depth

- Rows and panels are flat. Tone separates them.
- **Glass** is only for floating bars, buttons over images and sheets. The blur is 22. Its fill is 62% over the app and 84% over pages and covers.
- With glass off, or where blur is not supported, the same surfaces are solid.
- Never place glass over scrolling pages as decoration.

## Shapes

- **Joined groups:** items sit 3 apart. Outer corners are 26 and inner corners are 10.
- Rows that scroll sideways run to the edge of the screen, not to the margin (`reachIntoMargins`).
- **Selected items get rounder.** Pressed items get tighter, to 12.
- Cards are 40, sheets 38 and panels 32.
- Fanned covers show what is inside a source or category. Side covers tilt 11 degrees.

## Components

- **Deck card:** tap to turn. The turn takes about 550 ms with a slight overshoot. Front and back are exactly the same size. The next card is shown at 92%.
- **Card back, manga:** Chapters and About, plus an icon that opens the full page.
- **Card back, source:** About and Options, plus a pin.
- **Action row:** the orange button, joined to one tonal button that turns the card.
- **Buttons that cannot be used yet:** a control at rest with supporting text, never a faded orange. In a dialog, which is already grey, they have no fill.
- **Small covers:** 48 wide touch areas. A dot marks new chapters.
- **Navigation bar:** a floating glass pill, 64 high. Only the open section shows its name.
- **Reader controls:** a glass bar on the right and page thumbnails below. They hide together after 4 seconds.
- **Rows:** at least 60 high.
- **Progress:** a wavy line while something is active.
- **Empty and error states:** an outlined or grey card in the Deck's place, with one clear action.
- **Form actions:** a solid bar at the bottom with the shape of the glass one. Nothing passes below it, so there is nothing to blur.
- **Source marks:** two initials and a small letter on the colour of the source, such as MFi for MangaFire, because most names start alike.
- **Launcher icon:** two cards of the Deck on ink, the front one vermilion. The start screen fans them out.

### Large text

- Titles, tabs and buttons shrink before they are cut or a word is split (`shrinkToFit`). Titles below covers keep their size and are cut after two lines, but shrink rather than split a word (`keepWordsWhole`). Deck titles use up to two lines at a fixed height, so the Deck does not move.
- A label and its value stack from 130% on (`FactRow`).
- Badges and marks are pictures and keep their size.

### Words

- British English: favourites, colour, catalogue. "Mobile data", not "cellular". "Sign in", not "log in".
- The highlighted answer is the one that is easy to take back.

## Do's and Don'ts

Do:

- Keep every touch target at 48 or more and text contrast at 4.5:1 or more.
- Give the card turn a plain switch when the system removes animations.
- Say why a manga was suggested, and what to do when something fails.
- Show working sources first.

Don't:

- Don't start a screen with a plain list when a cover, preview or figure can lead.
- Don't use more than one orange button on a screen.
- Don't put controls over a page while someone is reading.
- Don't show the same site once per language.
- Don't use cherry blossoms, torii gates or rising-sun rays.

## Not settled

- Blur and card-turn performance have only been seen in mockups. Measure both on Android before relying on them.
- The sample covers and titles in the mockups are placeholders.
