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
| App lock and its setup | Built | Android does not allow pictures of these. The backdrop is a few pixels of the last cover, never of an adult one |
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
| Sign-ins for sync, Kitsu and Discord | Built | Need real accounts |
| About, what is new, update | Built | No version has been released yet |

## Everything else

| Screen | State | Missing |
|---|---|---|
| History, Favourites, On device, Feed | Done | Empty states and the number of manga in each category |
| Turning card, Details | Done | Short labels |
| Reader | Done | |
| Chapter end, page error, page loading | Built | |
| New chapter notifications | Built | "Read" and "Mark as read" were added |
| Updated, Suggestions, Bookmarks | Open | Why a manga is suggested |
| Explore and source lists | Open | Broken sources, website check, looking elsewhere |
| Search, filter, genres, list options | Open | Covers on tiles, fewer orders |
| Download sheet, downloads | Open | Next 5, sizes, what runs now |
| Tracking, alternatives, move, delete | Open | Score row, chapter totals, freed space |
| Statistics, one manga's statistics | Open | Time as the headline, weekday bars |
| Categories, category editor | Open | Cover fan and delete in the editor |
| Edit details, cover viewer, share, import | Open | Rating row, share buttons |
| Recent widget | Done | |
| Shelf widget | Built | Not seen on a home screen |
| Tablet | Built | Settings were seen in landscape |
| Launcher icon, start screen | Open | Still Kotatsu's cat. Part of the rename |

## Still Android views, on purpose

The old page engine stays behind a switch until the owner has confirmed the new one on a real phone. Widgets, the browser and the web sign-ins cannot be Compose.

## Not checked yet

Real sign-ins to trackers, an import, a restore, the Cloudflare check, widgets on Android 7 and smoothness on a real phone.

## Open decision

Which five sections the navigation bar shows by default.
