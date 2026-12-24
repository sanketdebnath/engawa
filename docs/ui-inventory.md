# Engawa UI status

Date: 2026-12-24. Update this file with every pull request that changes a screen. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

A screen is **done** only when the running app was put next to its approved board and matches it, with real data. **Built** means it runs but was not compared yet. **Open** means parts of the board are missing.

## Settings

| Screen | State | Differs from the board on purpose |
|---|---|---|
| Overview | Done | Statistics shows bars only when reading time is recorded |
| Reader, controls, screen | Done | Five backgrounds instead of three. "Zoomed" instead of "Original", because it enlarges |
| Webtoon and memory | Built | Has the switch for the page engine |
| Appearance | Done | Light, dark and black instead of the wallpaper palette |
| Lists and covers | Done | |
| Main screen | Done | Keeps the remove buttons and the Continue button setting |
| Privacy | Done | Four screenshot choices |
| App lock and its setup | Built | Setting, unlocking, a wrong password and turning it off work. Android does not allow pictures of these. The backdrop is a few pixels of the last cover, never of an adult one |
| Sources | Done | No switch for broken sources, because they are always hidden. A sentence says so |
| New chapters | Done | The real choices are by hand, less often, normal and more often |
| Check log | Done | Grouped by day, because only the last check of each manga is stored |
| Categories to check | Done | |
| Notifications | Open | This page only exists below Android 8. Above it the system page opens |
| Downloads | Done | "One CBZ" and "CBZ per chapter" instead of a folder |
| Folders | Done | |
| Storage and network | Done | |
| Free up space | Done | Also counts chapters |
| Tracking and services | Done | Without a connected account. The card of a connected tracker is built |
| Tracker account | Built | Needs a real sign-in |
| Backup | Done | Without a backup. The list of backups is built |
| Back up by itself | Done | Six intervals |
| Restore | Built | Needs a real backup file |
| Suggestions | Done | |
| Discord | Done | "Watching", because that is what Discord shows |
| Sign-ins for sync, Kitsu and Discord | Built | Not compared, and they need real accounts |
| About, what is new, update | Built | No version has been released yet |

## Everything else

| Screen | State | Notes |
|---|---|---|
| History, Favorites, On device, Feed | Done | With their empty states and the number of manga in each category |
| Covers that are slow or cannot be loaded | Done | A plain jacket in the colour of the source with the title, and a retry button on large covers. Not on a board, asked for by the owner |
| Turning card, Details, its menu | Done | Files of a saved manga can be deleted from the menu |
| Reader, chapter end, page error | Done | Offline pages load by themselves once there is a connection |
| Explore | Done | The cards for a broken source and for a website check were only seen with sample data |
| Source list, offline | Done | The notice for a source that is not added yet was not seen |
| Search, filter, genres, list options | Done | Genre tiles show one cover where the library has one, else a letter |
| Add sources, languages | Done | Languages keep their order, yours first, and are not sorted by count |
| Download sheet, downloads | Done | The queue cannot be reordered. A stopped download was not seen |
| Alternatives, move, delete, files | Done | |
| Tracking sheet | Built | Matches the board with sample data. Picking an entry needs a real account |
| Statistics, one manga's statistics | Done | Five periods instead of four |
| Categories, category editor, Keep it in | Done | The editor is a full screen instead of a sheet |
| Edit details, cover viewer, share, import, page picker | Done | The back arrow of the page picker was black on black. The fix was not seen on the emulator yet |
| Selection, welcome | Done | Welcome has no covers, because there are none at the first start |
| New chapter notification | Done | "Mark as read" only moves the place of a reader who had nothing else left |
| Suggestions, Bookmarks | Built | Only the empty states were seen |
| Updated | Built | Not compared |
| Recent widget | Done | |
| Shelf widget | Built | Not seen on a home screen |
| Tablet | Done | History, Details and settings |
| Launcher icon, start screen | Open | Still Kotatsu's cat. Part of the rename |

## Still Android views, on purpose

The old page engine stays behind a switch until the owner has confirmed the new one on a real phone. Widgets, the browser and the web sign-ins cannot be Compose.

## Not checked yet

Real sign-ins to trackers, an import, a restore, the Cloudflare check, widgets on Android 7 and smoothness on a real phone.

## Open decision

Which five sections the navigation bar shows by default.
