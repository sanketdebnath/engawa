# Architecture and discrepancies

Date: 2026-12-25, section 5 updated on 2026-12-27. Update it when an entry is settled.

Engawa looks like one self-contained repository, but it is not. The app is one repository. The code that reads manga
websites, the page image view and the sync server come from others, and several accounts at outside services still
belong to Kotatsu.

## 1. The repositories of Kotatsu

The organisation [KotatsuApp](https://github.com/orgs/KotatsuApp/repositories) has 13 repositories. All are archived.

| Repository | What it is | Relation to Engawa |
|---|---|---|
| `Kotatsu` | The Android app | Engawa is a fork of it |
| `kotatsu-parsers` | The code that reads each manga website | Not used. Engawa uses the maintained fork, see section 2 |
| `subsampling-scale-image-view` | The zoomable page view | Used, pinned to a commit |
| `kotatsu-syncserver` | The server behind sync | Engawa's default server is Kotatsu's own copy of it |
| `website` | The site at `kotatsu.app` | Share links from Engawa still point there |
| `plugin-sdk` | Tools for separate parser apps | Not used. Engawa accepts such apps, see section 4 |
| `kotatsu-dl`, `kotatsu-dl-gui` | Downloaders for the command line and the desktop | Not used. They run the parser library without Android, so they are examples for the desktop app |
| `build-sdk`, `developer-portal`, `kotatsuapp.github.io`, `Emanon`, `Emanon-GO` | Build setup, old pages, Discord bots | Not used |

A separate group, [Kotatsu-Redo](https://github.com/Kotatsu-Redo), continues some of them: its own app, the parsers, the
sync server and a new server for social features and source statistics. Engawa takes only the parsers from it, through
its own fork.

## 2. What Engawa is built from

| Part | Where it lives | Who controls it |
|---|---|---|
| `:app`, the Android app (869 Kotlin files) | This repository | Engawa |
| `:core`, the database and logic without Android code (121 shared Kotlin files) | This repository, also builds for desktop | Engawa |
| Website parsers, `engawa-parsers` 2026.12.28, which is `kotatsu-parsers-redo` `e3c7c00ce8` and one repair of MangaBat | `sanketdebnath` | Engawa. Repairs come from Kotatsu-Redo, which is active |
| Page view, `subsampling-scale-image-view` at `376930523c` | KotatsuApp | Nobody, archived |
| Discord status, `KizzyRPC` at `ad8f2e32eb` | `dead8309` | One person, last change June 2025 |
| Disk cache, `disk-lru-cache` 1.8 | `solkin` | One person |
| Background job viewer, `WorkInspector` 1.2, in debug builds only | `Koitharu` | One person, last change December 2024 |

The last five come through JitPack, which builds them from their GitHub repositories. If one of those repositories or
JitPack disappears, a computer without a copy in its cache can no longer build Engawa. All other libraries come from
Google and Maven Central.

## 3. Discrepancies in ownership

| # | Expected | Actual | What settles it |
|---|---|---|---|
| 1 | Engawa contains its sources | They are a library that another group maintains. 361 files in `:app` and `:core` use its package `org.koitharu.kotatsu.parsers` | Decision A |
| 2 | Nothing depends on archived code | The page view is archived | Fork it. The new page engine and the desktop reader may also remove the need for it, which has not been checked |
| 3 | Sync works | The default server is `sync.kotatsu.app`. It did not answer from the development computer | Decision B |
| 4 | Trackers and Discord belong to Engawa | The AniList, MyAnimeList, Shikimori, Kitsu and Discord IDs are Kotatsu's. If those registrations end, sign-in stops for everyone | The owner registers Engawa with each service |
| 5 | Share links lead to Engawa | They are `https://kotatsu.app/manga` links. The site did not answer either | Decision C |
| 6 | Telegram backup works in any build | A build needs its own bot. Its name and token come from `local.properties` and are empty by default | Create a bot, or remove the feature |

## 4. Discrepancies in the name

The code package, themes, translations, database file and Engawa's own links no longer say Kotatsu. These places still do:

- The package and address of the parser library (decision A).
- Links that begin with `kotatsu://` or `https://kotatsu.app`, and `app.kotatsu.parser.PROVIDE_MANGA`, the name that
  separate parser apps answer to. They are accepted so that old links and those apps keep working.
- The sign-in addresses of AniList, MyAnimeList and Shikimori, and the Shikimori user agent. They have to match the
  registrations in entry 4.
- The licence and credit lines, which have to stay.

The full list is in [kotatsu-name-inventory.md](kotatsu-name-inventory.md).

## 5. Discrepancies between plan and product

| # | Planned | Actual |
|---|---|---|
| 1 | Android, Windows and Linux | Android has the full app. `:desktop` shows the library, browses sources and reads, tried on Windows only. It has no settings, downloads, trackers or installer yet. The [plan](multiplatform-plan.md) was approved on 2026-12-26 |
| 2 | Shared logic is free of Android | The database and part of the logic are. Downloads, settings storage, sync and trackers are still in `:app`. The network and the connection to the parsers exist twice, in `:app` and in `:desktop` |
| 3 | The redesign covers tablets | Since 2026-12-26 it does. Only History has a drawing at that size. The other screens follow the layout rules in `DESIGN.md`, and the owner has not seen them yet |
| 4 | The app is stable | At tablet size the settings stopped responding once, while waiting for the graphics system. Whether the app or the emulator caused it is not known. It did not happen again on 2026-12-26, when every page of the settings overview was opened at that size |
| 5 | 1.0.0 can be downloaded | No version has been published |
| 6 | Only Compose screens | Every screen is drawn in Compose, but activities, fragments and 28 layout files of the old view system still hold them. Desktop cannot use those |
| 7 | One page engine | Both are included. The old one stays until the new one is confirmed on a real phone |
| 8 | All sources work | About six need a browser feature that Engawa does not have, and WeebDex failed when it was tried. Lunar Manga opens no chapters: the site moved to `lunarx.cz` and its reader page no longer holds the data the parser looks for (2026-12-28). The maintained repository has no repair yet |

## 6. Decisions for the owner

- **A. Parsers.** Decided: `sanketdebnath/engawa-parsers`, a fork of the maintained repository, delivered through
  JitPack. Engawa has used it since 2026-12-26. Still open is whether the code inside keeps its
  package name. Keeping it lets later repairs merge directly. Renaming it means that every later repair has to be
  translated. The [plan](multiplatform-plan.md) proposes to keep it.
- **B. Sync.** Run a copy of the maintained sync server, write a new one, or remove sync.
- **C. Share links.** Choose a domain for Engawa, or share the address of the manga at its source.
