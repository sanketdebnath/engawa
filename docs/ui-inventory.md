# Engawa UI status

Date: 2026-12-24. Update this file with every pull request that changes a screen. The inventory of Kotatsu's screens and the research from before the redesign are in the git history of this file.

All 123 approved mockup boards have been compared with the code that draws them. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

## Built in Compose

- **Main sections:** History, Favourites, On device, Explore, Feed, Updated, Suggestions and Bookmarks, as Deck and grid.
- **Finding manga:** search, search in all sources, source catalogues, filters, genres, list options, related manga, alternatives, welcome.
- **Details:** the turning card, the full page, chapters, pages, tracking, download, edit, share, statistics of one manga.
- **Reader:** page engine for all read modes, bars, info line, messages, zoom and auto-scroll buttons, loading, chapter end, colour correction, tap zones.
- **Library tools:** categories, downloads, import, statistics, pickers.
- **Settings:** all pages, search, sources and folders.
- **System:** app lock, sign-in screens, updates, error details, all pop-up dialogs.
- **Tablets:** navigation rail and details pane.

## Still Android views, on purpose

| Where | Why |
|---|---|
| Old page engine (`reader/ui/pager`) | Stays behind a switch until the owner has confirmed the new one on a real phone |
| Shelf and Recent widgets | Home screens only accept RemoteViews |
| Browser, Cloudflare check, web sign-ins | They show a WebView |
| Activity layouts | Only hold fragments and Compose views |
| A few preference widgets | Used by settings pages built on the preference library |

## Drawn on a board, but not built

These need data or a feature that the app does not have. They wait for the discussion on new features.

- Favourites: the number of manga in each category.
- Suggestions: why a manga is suggested.
- Explore: a card for a broken source, and "Do the check" on a source card.
- A source that fails: "Find the same manga elsewhere".
- A preview of a source before it is added.
- Offline: a state of its own with "Read what is saved".
- Genres: covers on the tiles.
- List options: a switch for quick filters.
- Welcome: a strip of covers.

## Not checked yet

- The shelf widget on a home screen, widgets on Android 7, and the new notification icons.
- Real sign-ins to trackers, a real download, an import, a restore and the Cloudflare check.
- Smoothness on a real phone.

## Open decisions

- Which five sections the navigation bar shows by default.
- A launcher icon and start screen of Engawa's own.
