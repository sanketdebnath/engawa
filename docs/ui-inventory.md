# Engawa UI status

Date: 2026-12-24. Update this file with every pull request that changes a screen. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

A screen is **done** only when the running app was put next to its approved board and matches it. **Done, sample data** means the same, but the page was filled with made-up entries, because the real ones need an account or a published version. All of it was seen on Android 17.

## Settings

| Screen | State | Differs from the board on purpose |
|---|---|---|
| Overview, settings search | Done | Statistics shows bars only when reading time is recorded |
| Reader, controls, screen, tap zones | Done | Five backgrounds instead of three. "Zoomed" instead of "Original", because it enlarges |
| Webtoon and memory | Done | Has the switch for the page engine |
| Appearance | Done | Light, dark and black instead of the wallpaper palette |
| Lists and covers | Done | |
| Main screen, sections | Done | Keeps the remove buttons and the Continue button setting |
| Privacy | Done | Four screenshot choices |
| App lock and its setup | Done | The backdrop is a few pixels of the last cover, never of an adult one. Android does not allow pictures of these pages, so a test took them |
| Sources, manage sources | Done | No switch for broken sources, because they are always hidden. A sentence says so |
| New chapters, check log, categories to check | Done | The real choices are by hand, less often, normal and more often |
| Notifications | Done | Only opens below Android 8, above it the system page does. A test opened it on Android 17. The preview shows the manga read last |
| Downloads, folders, folder picker | Done | "One CBZ" and "CBZ per chapter" instead of a folder. A tap on a folder chooses it, so there is no Done button |
| Storage and network, proxy | Done | |
| Free up space | Done | Also counts chapters |
| Tracking and services | Done | |
| Tracker account | Done, sample data | Grouped by status, with stars |
| Backup, back up by itself, restore | Done | Six intervals. A real backup was saved and brought back |
| Suggestions | Done | |
| Discord | Done | "Watching", because that is what Discord shows. A key can also be typed in |
| Sign-ins for sync, Kitsu and Discord | Done | Not used with real accounts. The sync server is changed in a sheet |
| About | Done | |
| Update | Done, sample data | |
| What is new | Done | Says that notes will appear, until a version is released |

## Everything else

| Screen | State | Notes |
|---|---|---|
| History, Favourites, On device, Feed | Done | With their empty states and the number of manga in each category |
| Covers that are slow or cannot be loaded | Done | A plain jacket in the colour of the source with the title, and a retry button on large covers. Not on a board, asked for by the owner |
| Turning card, Details, its menu, genre sheet | Done | Files of a saved manga can be deleted from the menu |
| Reader, its options, chapter end, page error, loading | Done | Offline pages load by themselves once there is a connection |
| Two pages, reader on its side | Done | The buttons lie in a row at the top and the page slider stays, both in one slim line. The board has a column and no slider |
| Explore | Done | The cards for a broken source and for a website check were only seen with sample data |
| Source list, not answering, not added yet, offline | Done | Technical messages of a source are put in plain words |
| Search, filter, genres, list options | Done | Genre tiles show one cover where the library has one, else a letter |
| Add sources, languages, look inside a source | Done | Languages keep their order, yours first, and are not sorted by count |
| Download sheet, downloads | Done | The queue cannot be reordered. Running, paused and waiting were seen with a real download, the stopped card with a made-up one |
| Alternatives, move, delete, files | Done | |
| Tracking sheet, which one is it | Done, sample data | |
| Statistics, one manga's statistics | Done | Five periods instead of four |
| Categories, category editor, Keep it in | Done | The editor is a full screen instead of a sheet |
| Edit details, cover viewer, share, import, page picker | Done | |
| Error details | Done | A sheet instead of a dialog, because it can offer an update |
| Browser, source sign-in, website check | Done | A real website check was not met |
| Selection, welcome | Done | Welcome has no covers, because there are none at the first start |
| New chapter notification | Done | "Mark as read" only moves the place of a reader who had nothing else left |
| Suggestions, Bookmarks, Updated | Done | |
| Recent and shelf widgets, their setup | Done | Both were placed on a home screen |
| Tablet | Done | History, Details and settings |
| Launcher icon, start screen | Done | No board draws an icon. Two cards of the Deck, one in vermilion, drawn for this app and not yet confirmed by the owner |

## Design critique

A critique with the impeccable method on 2026-12-24 gave 33 of 40. All its issues were fixed and looked at again on the emulator, at normal and at double text size: sources have two-letter marks, long titles shrink and use two lines, facts stack with large text, "Allow once" is the highlighted answer about mobile data, and the English is British throughout. The screens that use the changed parts were put next to their boards once more after that.

## Still Android views, on purpose

The old page engine stays behind a switch until the owner has confirmed the new one on a real phone. Widgets, the browser and the web sign-ins cannot be Compose.

## Not checked yet

Real sign-ins to trackers, Kitsu, sync and Discord, a real website check, notification sounds and widgets below Android 8, and smoothness on a real phone.

## Open decisions

- Which five sections the navigation bar shows by default.
- Whether the new icon stays.
- Whether adult sources should come first in the catalogue. They do now, because the list is alphabetical.
