# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

One user: the owner, who reads manga and liked Kotatsu. This is a hobby project, not a product for an audience.

## Product Purpose

Engawa continues Kotatsu, which was discontinued in November 2025, as the owner's own manga reader. It belongs to a personal suite of replacements for discontinued apps. Success means the owner can keep reading, with better design and new features, without depending on an abandoned project.

## Positioning

Engawa is for reading. Its companion app, Mira, is for tracking and uses MyAnimeList.

## Operating Context

- Manga comes from online sources and from files on the device.
- Reading modes: standard, right-to-left, vertical, webtoon and two-page.
- The full screen inventory is in `docs/ui-inventory.md`.

## Capabilities and Constraints

- Android first, in Kotlin. Windows and Linux come later, so shared logic stays free of Android code.
- Desktop (Windows and Linux) is being built. It keeps the Android look, shows the Deck beside the details, reads two pages in the same window, and works by keyboard, wheel and right-click. The boards are on canvas page 10 and approved. The window shows the library, browses sources and reads chapters. Settings, downloads, trackers and an installer are missing.
- Performance matters a lot, above all page turns and cover grids.
- All eight main sections stay available, and the user chooses which ones the navigation bar shows.
- Suggestions, reading statistics, AniList, Kitsu, Shikimori, MyAnimeList, Discord status and device sync all stay.
- The reader is rebuilt, page engine included. The existing engine stays until the new one matches it.
- Glass effects are limited to bars and sheets, never over scrolling pages, and can be switched off.
- Undecided: the sync server, how Engawa and Mira connect, and the default navigation sections.

## Brand Commitments

- Name: Engawa.
- Material 3 Expressive, coloured with Mira's ink, paper and vermilion.

## Evidence on Hand

- The store screenshots in `metadata/`, in English, Russian and Vietnamese. They were taken from the running app on 2026-12-27, on Android 17 at phone and tablet size.
- The launcher icon shows two cards of the Deck. It was drawn on 2026-12-24 and the owner has not confirmed it yet.

## Product Principles

1. Reading comes first. The interface gives way to the page.
2. Keep Kotatsu's abilities while replacing its look.
3. Speed is a design requirement.
4. Related to Mira, without copying its components.
