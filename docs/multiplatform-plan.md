# Multiplatform plan

Date: 2026-12-26. Status: approved by the owner on the same day, except for the rows marked "Open" below.

- Step 1 is done: Engawa uses the parser fork `sanketdebnath/engawa-parsers`.
- Step 2: the tablet layouts are done. The cause of the freeze in the settings has not been found.
- Step 3: `:desktop` runs on Windows with its own database, lists the sources and shows the library. CI builds it on Windows and Linux.
- Step 4 is built: browse a source, open a manga and read a chapter. Sources that need a browser say so. The website check moved to `:core`, while desktop has its own network client and connection to the parsers. Reading was tried with real websites, but not yet in the real window.
- The desktop screens of step 5 are drawn and approved.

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

**Package name.** Proposed: keep `org.koitharu.kotatsu.parsers`. Readers never see it, and repairs then merge without
conflicts over names.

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
| `:ui` | Theme, components and screens in Compose Multiplatform | New |
| `:app` | Android: activities, widgets, notifications, background jobs, app lock | Exists. To shrink as code moves out |
| `:desktop` | Windows and Linux: window, menus, keyboard, packaging | Exists. Its theme and screens move to `:ui` in step 5 |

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
5. **Shared screens.** Move theme, components and screens to `:ui`, in this
   order: library, details, search, reader, settings.
6. **Everything else.** Downloads, new chapters, backup and restore, trackers, statistics, suggestions, and sync if it
   is kept.
7. **Packages.** Installers for Windows and Linux, and the check on a real Linux system.

A backup made on Android has to open on desktop from step 6 on, and the other way round.

## Decisions before step 1

- Whether the package name inside the fork stays. Proposed: yes.

Later: the sync server, the domain for share links and the registrations with trackers and Discord.
