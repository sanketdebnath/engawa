# Multiplatform plan

Date: 2026-12-26. Status: approved by the owner on the same day, except for the rows marked "Open" below.

- Step 1 is done: Engawa uses the parser fork `sanketdebnath/engawa-parsers`.
- Step 2: the tablet layouts are done. The cause of the freeze in the settings has not been found.
- Step 3: `:desktop` runs on Windows with its own database, lists the sources and shows the library. CI builds it on Windows and Linux.
- Step 4 is built: browse a source, open a manga and read a chapter. Sources that need a browser say so. The website check moved to `:core`, while desktop has its own network client and connection to the parsers. Reading was tried with real websites, but not yet in the real window.
- The other desktop screens are drawn and approved. The [phases](#phases) that build them were confirmed by the owner on 2026-12-27.

Goal: everything Kotatsu could do on Android, Engawa does on Android, Windows and Linux, from code its owner controls.
What Engawa depends on today is listed in [architecture and discrepancies](architecture-and-discrepancies.md).

## Repositories

| Repository | Content | When |
|---|---|---|
| `engawa` | The apps and all code they share | Exists |
| `engawa-parsers` | The code that reads manga websites, forked from `Kotatsu-Redo/kotatsu-parsers-redo` | Exists, in use |
| Sync server | A copy of the maintained server, or a new one | Only after the decision about sync |

The other archived repositories of Kotatsu are not taken over. Engawa either does not use them, or replaces them: its
own page engine and the desktop reader are meant to replace `subsampling-scale-image-view`.

## Parsers

**Why fork.** Engawa cannot work without the parsers, and another group decides whether they stay available. The fork is
insurance. It follows that group while it is active, which it is, with at least 100 commits a month. If it stops,
repairs go on in the fork, first for the sources that are actually read.

**Which one.** The maintained fork. The archived original has none of its 1,155 later commits.

**Package name.** The owner decided on 2026-12-27 that `org.koitharu.kotatsu.parsers` is to be phased out, but
later and as work of its own. The maintained repository is alive, and every repair taken over from it would then have to
be translated to the new name first.

**No conversion needed.** The library is plain Kotlin for the JVM. The same file serves Android, Windows and Linux.

### How Engawa gets it: JitPack

[JitPack](https://jitpack.io) builds a library from a public GitHub repository when an app first asks for it. Engawa
already gets the parsers this way, and the library already has the `jitpack.yml` this needs. No account, token or
publishing workflow is needed.

What changes in Engawa is one entry in `gradle/libs.versions.toml`:

```toml
parsers = "<tag>"
manga-parsers = { module = "com.github.sanketdebnath:engawa-parsers", version.ref = "parsers" }
```

To take over newer repairs:

1. Merge the maintained repository into the fork and read the changes. This code runs inside the app.
2. Create a tag in the fork. Never move an existing tag.
3. Put the tag into `gradle/libs.versions.toml` and let the first build wait for JitPack.
4. Run the tests and open a few sources in the app.

The workflows that came with the library publish parser updates for download at runtime. Engawa does not use them, so
they stay off in the fork.

JitPack itself remains an outside service. If it fails, the fork can be built on the same computer and included in the
Gradle build directly. That has not been tried yet.

## Modules in `engawa`

| Module | Content | State |
|---|---|---|
| `:core` | Database, models and rules, for Android and the JVM | Exists. To grow by the network, the connection to the parsers, downloads, settings, trackers and backups |
| `:ui` | Theme, components and screens in Compose Multiplatform | Exists since phase 1, with the texts, the icons and Statistics |
| `:app` | Android: activities, widgets, notifications, background jobs, app lock | Exists. To shrink as code moves out |
| `:desktop` | Windows and Linux: window, menus, keyboard, packaging | Exists. Its theme and components move to `:ui` in phase 1, its screens from phase 3 on |

One desktop module covers both systems, because both run on the JVM.

The Android screens cannot be shared as they are. They use Compose, but 175 of their files take texts or icons from
Android resources, and Android activities and fragments hold them. They move to `:ui` one at a time, and the Android app
has to keep working after each move.

## What Android gives that desktop needs a replacement for

| On Android | On desktop | State |
|---|---|---|
| WebView, for sources that need a browser and for website checks | An embedded browser, or no support for those sources at first | Open. The largest risk |
| WorkManager, for downloads and new chapter checks | Jobs while the app is open. Later an entry in the system tray | Proposed |
| Settings storage | A file in the user's folder, behind the same interface | Proposed |
| Keystore, for tracker tokens | The credential storage of each system | Open |
| Hilt | The desktop app connects the parts itself. Android keeps Hilt | Proposed |
| Links that open the app, for tracker sign-in | A page on the same computer that receives the answer | Open. Needs Engawa's own registrations |
| Widgets | None | Left out |

## Steps

Each step ends with something that runs, and Android is tested in the emulator every time.

1. **Parser fork.** Tag the fork and point Engawa at it. Done when the Android app reads from several sources
   with it and all tests pass.
2. **Finish what is open on Android.** Merge the name changes, repair the tablet layouts and find the cause of the
   freeze in the settings. The desktop screens build on the tablet layouts.
3. **First desktop window.** `:desktop` opens the database and lists the sources. Done when it runs on Windows and CI
   builds it on Windows and Linux.
4. **Reading on desktop.** Move the network and the connection to the parsers to `:core`. Browse a source, open a manga
   and read a chapter, with mouse and keyboard. Sources that need a browser say so.

Steps 5 to 7 were split into the phases below on 2026-12-27. Linux keeps building in CI, but its installer and the check
on a real system wait until Windows is finished.

## Phases

**What is shared and what is not.** Theme, components, icons, texts, screen state and logic exist once. The arrangement
of a screen exists up to three times: phone, tablet and desktop. The phone and tablet arrangements are the ones that
exist today. Desktop follows its approved boards.

**Checkpoint for every phase.** A phase is finished only when all of this passes:

- All tests, the Android debug build and the desktop build.
- Each moved screen next to its board: on the emulator as phone and as tablet, and in the real window on Windows.
- Android behaves as before.
- The copies in `:app` and `:desktop` that the shared code replaces are deleted.
- One commit series is pushed, and `ui-inventory.md` is up to date.

**State on 2026-12-28.** Phases 0 to 4 are done, phase 5 is next.

- Phase 3: History, Favourites, Feed, Updated, Suggestions and Bookmarks use the same view models on Android and Windows.
  On device moves with phase 5, because its list shares the filter with the lists of the sources.
- Phase 4: Windows has the full page of a manga with its four tabs, its menu, sharing, categories and their editor,
  "Make it yours" and the large cover, on the view models of Android. Downloads and tracking come there with phase 8.
- Tests, lint, the device tests and the signed release build passed after each phase. The packaged Windows app was opened
  on a sample library, but the new parts were only clicked in drawn windows, not with a real mouse.

How phase 2 shares code, for the phases after it:

- Repositories live in `:core` with plain constructors. What belongs to a platform is passed in as a function or a
  flow. Hilt builds them in `RepositoriesModule` of `:app`.
- A view model lives in `:ui` as an open class. Android adds a subclass with `@HiltViewModel` and nothing else, desktop
  creates the class through `screenViewModel`.
- `:app:lintDebug` does not look into the shared modules. `:core:lintAndroidMain` and `:ui:lintAndroidMain` do, and they
  are the only check for calls that Android 7 lacks. CI runs them.

Texts and icons stay in `app/src/main/res`, and the build of `:ui` converts them, so each exists
once. A file must not have the same package and name in two modules, because the Android app then crashes. A test looks
for that.

| Phase | Content | Extra check |
|---|---|---|
| 0. Baseline | Signed release build, device tests, merge the tablet and desktop work | Release app starts as phone and as tablet |
| 1. Shared interface module | `:ui` with theme, font, icons, basic components and texts, proven with one small screen (Statistics) | The same screen runs on phone, tablet and Windows. Decides how the 1,482 texts and 75 translations are shared while widgets and notifications still need them on Android |
| 2. Shared foundation | Settings storage, screen state, navigation, network, connection to the parsers, and the repositories for history, favourites and sources in `:core` | Desktop reads a real website with the shared code, and its own copy is gone |
| 3. Library | Deck, grid, History, Favourites, Feed, On device, Suggestions, Bookmarks, empty and error states | A manga added on one screen appears on the others |
| 4. Details | Card back, full page, chapters, pages, related manga, categories, edit | A chapter opens from every tab |
| 5. Explore and search | Sources, catalogue, list of a source, filter, search in all sources, move to another source | Three real sources searched on each device |
| 6. Reader | One shared page engine: single, two pages, strip, right to left. Bookmarks, options, colour correction | Speed measured against the old engine on the release build. Then the old engine and `subsampling-scale-image-view` can go |
| 7. Settings | All settings pages and their search | Every setting changed on desktop has an effect there |
| 8. Background work and accounts | Downloads, new chapters, backup and restore, trackers, app lock | A backup from Android opens on Windows, and the other way round |
| 9. Remove what is left of Kotatsu | Old views, unused texts and layouts, single activity, libraries nobody needs | The list below is empty |
| 10. Windows package | Installer, icon, start menu, tray | Installed, used and removed on Windows |

The order follows what most screens need. Of 217 Android files with Compose code, 178 use Android resources. Of 78 view
models, 63 share one base class and 39 read the settings. Moving screens before phases 1 and 2 would mean moving them
twice.

### When no Kotatsu interface is left

- No layout file, `ViewBinding`, `RecyclerView` or preference screen except for the exceptions below.
- `reader/ui/pager` is deleted.
- Nothing depends on `com.github.KotatsuApp`.
- `org.koitharu.kotatsu` appears only as the package of the parser library.

These stay on purpose: widgets, which Android draws itself. The browser and web sign-ins, which show websites. The
licence, the credits and the sentence that Engawa is a fork of Kotatsu. Old `kotatsu://` links, database names and backup
names that keep existing data readable. Tracker sign-in addresses, until Engawa is registered with each service.

## Open decisions

- Whether the old page engine may go after the comparison on the emulator, or only after the owner has tried the new one
  on a real phone. The recorded decision is the second.

Later: the sync server, the domain for share links and the registrations with trackers and Discord.
