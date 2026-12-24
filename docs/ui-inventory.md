# Engawa UI status

Date: 2026-12-24. Update this file with every pull request that changes a screen. The inventory of Kotatsu's screens and the research from before the redesign are in the git history of this file.

Every screen is in Compose and in Engawa's design, but not every part that the approved boards show is built. The boards were compared with the code by reading, not by measuring pixels. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

## Built in Compose

- **Main sections:** History, Favourites, On device, Explore, Feed, Updated, Suggestions and Bookmarks, as Deck and grid.
- **Finding manga:** search, search in all sources, source catalogues, filters, genres, list options, related manga, alternatives, welcome.
- **Details:** the turning card, the full page, chapters, pages, tracking, download, edit, share, statistics of one manga.
- **Reader:** page engine for all read modes, bars, info line, messages, zoom and auto-scroll buttons, loading, chapter end, colour correction, tap zones.
- **Library tools:** categories, downloads, import, statistics, pickers.
- **Settings:** all pages, search, sources and folders.
- **System:** app lock, sign-in screens, updates, error details, all pop-up dialogs.
- **Tablets:** navigation rail and details pane.

## Pending: wording

Many settings, dialogs and notifications still use Kotatsu's words where the boards have plainer ones, such as "Reader actions" for "Tap zones", "Scale mode" for page size or "Disable NSFW" for "Hide adult manga". The behaviour is the same. Changing the English text leaves the 59 translations as they are.

## Pending: layout, no new data needed

- Reader settings: background as a row of choices instead of a dialog.
- App lock: a blurred cover behind it, and both password fields on one screen during setup.
- Sync sign-in: one form instead of two steps.
- Notifications: "Read" and "Mark as read" on new chapters.
- Page errors and loading: the page number in the text.
- Chapter end: a blurred cover behind it.
- Error details: a headline in plain words.
- Details: short labels on the favourite and tracker buttons ("MAL 42 of 61").
- Alternatives: the compact result card, and "You are at 43" below the chapter strips.
- Source catalogue filter: languages first. Sources settings: a group "When a source has trouble".
- Tracking: the score in one row of ten. Edit details: the rating as one joined row.
- Cover viewer: a share button.
- Category editor: a sheet with the category's name, a fan of its covers and a delete button.
- Downloads: the headers "Up next" and "Ready to read", and a play button on finished rows.
- Statistics and picking a page: small differences in order, title and corners.

## Pending: parts that show the reader's own data

The boards draw these, but the app has to collect the data first.

- Settings overview: live state on the tiles, such as "386 MB can be cleared".
- Reader settings and list settings: a preview of a page and of covers.
- Storage and downloads: the biggest manga, free space, manga for each folder.
- New chapters: when the last check ran and what it found, with "Check now". The update log grouped by check, with "Retry".
- Notifications settings: a sample notification.
- Suggestions: the genres they come from, and why a manga is suggested.
- Discord: a preview of what friends see.
- Backup: the date of the last one, the list of files, and counts for each part when restoring.
- Tracker account: library manga that are not tracked yet.
- Move and delete dialogs: the kept reading position and the freed space.
- Chapter end: reading time and whether the next chapter is on the device.
- Update and changelog: headline and feature rows, which need structured release notes.
- Favourites and new-chapter categories: the number of manga in each category.
- Explore: a card for a broken source, "Do the check" on a source card, and "Find the same manga elsewhere" for a source that fails.
- A preview of a source before it is added.
- Offline: a state of its own with "Read what is saved".
- Genres: covers on the tiles. Welcome: a strip of covers.
- List options: a switch for quick filters.
- Download: the expected size, and the number of chapters on each choice.
- Downloads: chapter and page of the running download, changing the order of the queue, "Free up space".
- Tracking: plus and minus for the chapter, and the total. Picking an entry: kind, author and year.
- Statistics: bars for each weekday, and four figures for one manga, such as chapters read and time left.
- Share: sending the downloaded files.
- Sources: "Hide sources that stop working".

## Still Android views, on purpose

| Where | Why |
|---|---|
| Old page engine (`reader/ui/pager`) | Stays behind a switch until the owner has confirmed the new one on a real phone |
| Shelf and Recent widgets | Home screens only accept RemoteViews |
| Browser, Cloudflare check, web sign-ins | They show a WebView |
| Activity layouts | Only hold fragments and Compose views |
| A few preference widgets | Used by settings pages built on the preference library |

## Not checked yet

- The shelf widget on a home screen, widgets on Android 7, and the new notification icons.
- Real sign-ins to trackers, an import, a restore and the Cloudflare check.
- Smoothness on a real phone.

## Open decisions

- Which five sections the navigation bar shows by default.
- A launcher icon and start screen of Engawa's own.
