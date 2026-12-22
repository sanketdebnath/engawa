# Engawa UI inventory and redesign notes

Drawn from the code on `security-hardening`, 2026-12-22. The screens were read in code and in Kotatsu's old store screenshots, not on a running build.

The "Proposal" column is a suggestion until the owner confirms it.

## Decided by the owner, 2026-12-22

- **Look:** Material 3 Expressive components and glass bars, in Mira's ink, paper and vermilion.
- **Navigation:** stays configurable, with all eight sections available.
- **Features:** suggestions, statistics, all trackers, Discord and sync all stay.
- **Reader:** full rebuild, page engine included. The old engine stays until the new one matches it on page-turn speed, memory and all six read modes.

## Size of the job

| Surface | Count |
|---|---|
| Activities | 37 |
| Layout files | 151 |
| Preference pages | 20 |
| Menu files (toolbars, selection modes, popups) | 42 |
| Files that build an alert dialog | 40 |
| Files that build a notification | 13 |
| Home screen widgets | 2 |
| Compose files today | 0 |

## Main destinations

The bar can be configured from eight sections. Material allows three to five.

| Section | What it does | Proposal |
|---|---|---|
| History | Recently read, grouped by date, with quick filters | Keep as a section |
| Favourites | Saved manga in category tabs | Keep as a section |
| On device | Downloaded and imported manga | Keep as a section |
| Explore | Sources, shortcuts, a suggestion strip | Keep as a section |
| Feed | Log of new chapters | Keep as a section |
| Updated | Manga that have new chapters | Keep as a section |
| Suggestions | Recommendations from reading history | Keep as a section |
| Bookmarks | Saved pages | Keep as a section |

The bar shows at most five sections at once. Which ones appear by default is still open.

## Finding manga

| Surface | Contents | Proposal |
|---|---|---|
| Search overlay | Recent queries, tags, sources, manga matches | Keep |
| Search results | One query across all sources | Keep |
| Source list | One source's catalogue, with a filter header | Keep |
| Filter sheet | Order, saved filters, languages, genres in and out, author, type, state, rating, demographic, years | Keep, regroup |
| Tag catalogue sheet | Full genre list | Merge into the filter sheet |
| List options sheet | Compact, detailed or grid; size; sort; grouping | Keep |
| Preview pane | Details beside the list on wide screens | Keep, as an adaptive pane |
| Related manga | Full list from Details | Keep |
| Alternatives | Same manga on other sources, and migration | Keep |
| Sources catalogue | Add or remove sources | Keep |
| Welcome sheet | First-run language and source choice | Redesign as onboarding |

## Details

| Surface | Contents | Proposal |
|---|---|---|
| Details | Cover, titles, facts, progress, description, tags, tracking, related | Redesign first after Library |
| Chapters, pages and bookmarks sheet | Three tabs over Details and Reader, with the Read split button | Keep; chapters should be visible sooner |
| Favourite dialog | Choose categories | Convert to a sheet |
| Download dialog | Chapter range, format, destination | Convert to a sheet |
| Tracking sheets | Link a tracker entry; edit status and score | Keep |
| Edit details | Custom title, cover and rating | Keep |
| Manga statistics sheet | Reading time for one title | Keep |
| Local info dialog | Size and path on disk | Merge into Details |
| Cover viewer | Full-screen image | Keep |

## Reader

| Surface | Contents | Proposal |
|---|---|---|
| Page renderers | Standard, right-to-left, vertical, webtoon, double, double reversed | Rebuild in Compose |
| Top and bottom bars | Title, page slider, previous and next, up to six actions | Redesign |
| Info bar, toasts, zoom buttons, auto-scroll control | Overlays | Redesign |
| Reader options sheet | Read mode, two-page layout, rotation, auto-scroll, colour, image server | Redesign |
| Colour correction | Brightness, contrast, greyscale, with a before and after | Keep |
| Tap zones | Nine-zone action grid | Keep |

## Library management

| Surface | Proposal |
|---|---|
| Categories list and category editor | Merge the editor into a sheet |
| Downloads queue | Keep |
| Import dialog | Keep |
| Statistics | Keep |
| Page image picker, manga picker | Keep, low priority |

## Settings

Twenty preference pages. Reader (27 keys) and Appearance (21 keys) are the largest.

| Group | Pages | Proposal |
|---|---|---|
| Appearance | Theme, list, details, main screen, privacy | Move app lock and screenshots to a Privacy page |
| Reader | Reader, tap zones | Group by task |
| Sources | Sources, manage, one source, source sign-in | Keep |
| Storage and network | Storage, folders, proxy, cleanup | Keep |
| Downloads | Downloads | Keep |
| New chapters | Tracker, notifications, categories sheet | Merge notifications in |
| Services | Tracker accounts, sync, Discord, suggestions, statistics | Keep all, regroup |
| Backup | Backup, scheduled backup, restore dialogs | Keep |
| About | About, update, changelog | Keep |
| Settings search | Search over all pages | Keep |

## Sign-in and system screens

- App lock, app lock setup. The keyboard covers Confirm on the setup screen, which the redesign must fix.
- In-app browser, Cloudflare check, source sign-in.
- Kitsu, Discord and sync sign-in. Sync needs a replacement server.
- Error details dialog, tracker debug screen.

## Surfaces that are not screens

- Empty, loading, error and footer states used by every list.
- Selection toolbars for history, favourites, local, remote, chapters, pages, bookmarks, downloads, sources, categories and updates.
- Tag, author, share and error dialogs built inside `AppRouter`.
- Notifications: downloads, new chapters, suggestions, backup and restore, import, auto-fix, captcha.
- Two widgets, Shelf and Recent. They use RemoteViews, so app Compose components cannot be reused there.

## Research findings

**Material 3 Expressive.** Compose Material 3 1.5.0 is stable, released with Compose 1.13 on 2026-11-18. Most Expressive components are now stable. Compose 1.13 needs Kotlin 2.2 and compileSdk 37.1. The repo is on compileSdk 36, minSdk 23 and AGP 8.13. The per-component stability list came from a summary of the release page and must be checked against the API before use.

**Glass.** Blur was not part of Material 3 Expressive for apps as of January 2026, so glass would be Engawa's own layer. The new Compose 1.13 blur is shown on an element's own content. Its behind-the-window blur covers dialogs and popups. Glass on bars therefore needs a library such as Haze. Haze 2.3.0 needs API 24 and compileSdk 37.1.

**Glass during migration.** Not settled: whether Haze can blur the existing RecyclerView screens. Its readme says a SurfaceView cannot be captured, and its documentation pages failed to load. Test this in a small spike before promising glass on a half-migrated screen.

**Other readers.** Neko 3.0.0 redesigned its library and used Expressive components everywhere except the reader. The Mihon and Komikku release notes that were read do not mention Expressive.

**Mira.** Mira uses flat, square, ruled ink on paper: no radius, blur, shadow or gradient. It states that it is not a Material 3 imitation, so its component style conflicts with Material 3 Expressive and glass. These parts can carry over:

- the ink, paper and vermilion palette, as a Material colour scheme;
- the rule that vermilion marks only the next action;
- icon kinship;
- bans on clichés such as cherry blossoms and torii gates.

## Before any building

1. Free disk space. C: has 14 GB free and the owner's floor for large work is 45 GB.
2. Update the build tools. Compose 1.13 depends on it.
3. Spike Haze over one existing screen.

Sources: [Compose November 2026](https://developer.android.com/blog/posts/jetpack-compose-november-2026-release), [Compose Material 3 releases](https://developer.android.com/jetpack/androidx/releases/compose-material3), [Haze changelog](https://chrisbanes.github.io/haze/latest/changelog/), [Haze readme](https://github.com/chrisbanes/haze), [Android 17 blur](https://9to5google.com/2026/01/25/android-17-blur/), [Neko 3.0.0](https://github.com/nekomangaorg/Neko/releases/tag/3.0.0).
