# Kotatsu name inventory

Date: 2026-12-23. Scope: the Engawa repository, excluding `build/`, `.gradle/`, `.claude/` and `.git/`. Search terms (case-insensitive): `kotatsu`, `koitharu`, `KotatsuApp`, `Kotatsu-Redo`, `nv95`. Counts come from search scripts unless marked "not checked". The tables show the state on that date.

## Status, 2026-12-27

Update this list with every rename. A new search of the code found no name left that Engawa can change by itself. The
rest waits for a registration, a server, a domain or the parser fork.

- **Done:** the code package, now `io.github.sanketdebnath.engawa`, with the namespace, the application class, the intent actions and the keep rules. Backups, cookies, settings and the database hold no class names, so they are unaffected. Home screen widgets placed with an earlier build have to be placed again. No version was published before the change.
- **Done earlier:** the launcher icon and the start screen, the English app text, the Gradle project name, and the two Portuguese strings that held a Weblate link. `engawa://` opens manga, the About page and the sync settings, and Engawa creates only `engawa://` links. `kotatsu://` links keep working.
- **Done in pull request 19:** the translations, the theme, style and colour names, and the internal Kitsu links. The database file is now `engawa-db`, and an existing `kotatsu-db` is moved on the first start. The name of the Telegram bot is read from `local.properties` next to its token.
- **Done on 2026-12-27:** the entry for the old parser repository in the Android Studio settings, and the store texts and all 24 store screenshots in English, Russian and Vietnamese. The store icon already matched the launcher icon.
- **Stays until Engawa has its own registration:** the tracker client IDs, the `kotatsu://` redirects of AniList, MyAnimeList and Shikimori, the Discord application and the Shikimori user agent. Shikimori expects the user agent to be the name of the registered application, so it changes together with the client ID.
- **Stays until there is a replacement:** the sync server and the `kotatsu.app` share links.
- **Planned separately:** the package inside the parser fork `engawa-parsers`, and the issue templates that send source problems to `kotatsu-parsers-redo`. See [architecture and discrepancies](architecture-and-discrepancies.md).
- **Stays:** licence and credits, `.bk.zip`, `app.kotatsu.parser.PROVIDE_MANGA`, `kotatsu://` links that others saved, the old database name in the code that moves it, and `kotatsu_test.bak`, a real Kotatsu backup that the restore test reads.

Secret values were not written into this file. Where a secret is listed, only the location and the kind are given.

## 1. What users can see

| Place | What it is | User can see it | Effect of renaming |
|---|---|---|---|
| `app/src/main/res/values/strings.xml` lines 132, 331, 640, 699, 700, 806, 834, 837, 886 | 9 lines (10 matches) still say Kotatsu: protect summary, error text with a `kotatsu://about` link, backup file message, two plugin errors, Telegram bot summary, "link to manga in Kotatsu", Discord status text | Yes | Text edits only. The `kotatsu://about` link must follow the scheme rename (see section 3). |
| `app/src/main/res/values-*/strings.xml` | 59 translated locale folders have a `strings.xml`. 34 of them still mention Kotatsu, with 237 matches. Largest: values-vi 14, values-ja 13, values-es 11, values-pl 9 and others. | Yes | Text edits in each translation. Translators would need to redo these in Weblate. |
| `app/src/main/res/values-pt/strings.xml` lines 834-835 | Keys `reader_navigation_inverted` and its summary hold a Weblate URL instead of text | Yes (pt users) | Not a name issue. It is a broken translation and should be fixed on its own. |
| `app/src/main/res/xml/pref_about.xml` line 28 | Uses `url_github`, which points to Engawa's own repo (`constants.xml` line 3) | Yes | Already Engawa. No change. |
| `app/src/main/res/values/strings.xml` line 3 | `app_name` = Engawa. Launcher name and notification titles use it. | Yes | Already Engawa. |
| `metadata/en-US/full_description.txt` line 1, `metadata/ru/full_description.txt` line 1, `metadata/vi/full_description.txt` line 1 | Store text: "based on Kotatsu" (credit line) | Yes, in the store | Text edit. Keep the credit (see section 6). |
| `metadata/*/images/` | Store screenshots. All 24 showed Kotatsu's old design. | Yes, in the store | Replaced on 2026-12-27 with screenshots of Engawa. |
| `README.md` lines 4, 20, 22, 23, 25, 26, 28, 34, 36, 37, 38, 39, 40, 76, 79 | 15 lines. Mostly the "What changed from Kotatsu" section, the licence, and credits. | Yes, on GitHub | Text edits. Lines 76 and 79 are licence and credit, keep them. |
| `CONTRIBUTING.md` lines 4, 8, 11, 13, 32 | 5 lines. Line 13 says to keep the `org.koitharu.kotatsu` package names. | Contributors only | Text edits. |
| `PRODUCT.md` lines 11, 15, 44, 50 | 4 lines | No (owner doc) | Text edits. |
| `docs/ui-ideas-for-mira.md` (31 lines) and `docs/ui-inventory.md` line 3 | Design notes that mention Kotatsu as the origin | No | Text edits, optional. |
| `.github/ISSUE_TEMPLATE/config.yml` lines 4-5, `report_bug.yml` line 65 | Links to the `kotatsu-parsers-redo` issue tracker | Users who open issues | Keep. It is a library link (section 5). |
| `app/src/main/kotlin/.../scrobbling/discord/...` strings at `strings.xml` 886 | Discord status text "Reading manga on Kotatsu" | Yes, in Discord | Text edit. |
| `app/src/main/res/values/strings.xml` line 806 | "Open chat with Kotatsu Backup Bot" | Yes | Text edit, and see the Telegram bot in section 4. |
| Widgets: `res/xml/widget_recent.xml`, `res/xml/widget_shelf.xml` | Config activity class names. Widget labels not checked. | Partly | Class renames affect widgets (section 3). |
| Notifications | Notification titles use `app_name`. Not every notification string was checked. | Yes | Not checked in full. |
| Launcher icon | Not checked. `constants.xml` line 17 points the icon URL at Engawa's repo. | Yes | Not checked. |

## 2. Names in code

| Place | What it is | User can see it | Effect of renaming |
|---|---|---|---|
| Package `org.koitharu.kotatsu` | 1090 Kotlin files under `app/src`, all in this package. 1044 are in `src/main`. The rest are in `debug`, `release`, `nightly`, `androidTest` and `test`. | No | Large mechanical change. Every file, import and manifest reference changes. Room migrations and Parcelable classes follow the package. |
| `app/build.gradle` line 19 | `namespace = 'org.koitharu.kotatsu'` | No | Change with the package. Generated `BuildConfig` and `R` move too. |
| `app/build.gradle` line 22 | `applicationId = 'io.github.sanketdebnath.engawa'` | Yes (install identity) | Already Engawa. |
| `app/build.gradle` line 27 | Test runner `org.koitharu.kotatsu.HiltTestRunner` | No | Change with the package. |
| `app/build.gradle` line 110 | Opt-in name `org.koitharu.kotatsu.parsers.InternalParsersApi` | No | Library name. Keep (section 5). |
| `app/build.gradle` lines 51, 61 | Debug and nightly suffixes `.debug` and `.nightly` | Yes (install) | Already Engawa's id base. |
| `app/src/main/AndroidManifest.xml` | 72 lines name the package (activities, services, receivers, providers) | No | Each class name changes. Components and widgets need a check (section 3). |
| Application class | Manifest line 45 names `org.koitharu.kotatsu.KotatsuApp`. The class exists only in `src/debug`, `src/release` and `src/nightly` (`KotatsuApp.kt`). The main source set has `BaseApp.kt:28` instead. | No | Rename the class in three source sets and the manifest line. |
| Themes and styles | `Base.Theme.Kotatsu` (`themes.xml` line 5), `Theme.Kotatsu` (line 80, used by manifest line 62), `ThemeOverlay.Kotatsu` (line 83), `ThemeOverlay.Kotatsu.Amoled` (86), `Theme.Kotatsu.AppWidgetContainer` (90) and about 46 other style names with Kotatsu in `values/*.xml` | No | Compile-time only. Layouts that reference them change too. No user migration. |
| Colour names `kotatsu_*` | `values/colors_kotatsu.xml`, `values-night/colors_kotatsu.xml`, used in `fast_scroller.xml` lines 57 and 66 and in themes | No | Compile-time. No migration. |
| Resource XML | About 68 resource XML files name the package: 44 layouts, 15 preference or widget XML files, 9 theme or colour files | No | Find and replace with the package change. |
| `app/proguard-rules.pro` lines 19, 20, 22, 23, 24 | Keep rules for classes in the package | No | Must change in the same commit. Missing rules break release builds. |
| `app/schemas/` | 8 exported Room schema JSON files | No | Not checked whether the JSON stores class names. Room only uses table names. |
| `core/db/migrations/` | 27 Room migration classes (`Migration1To2` to `Migration26To27`, plus `Migration24To23`) | No | Class names change with the package. Room does not store them. |
| Kotlin code lines outside imports | 41 lines in 29 files mention Kotatsu. 21 of them are inside string literals (intent actions, URLs, the backup file name). | Some | Each literal needs its own check (sections 3 and 4). |
| `app/libs/` | Only `.gitkeep` | No | None. |

## 3. Names stored on devices or used by other apps

| Name | Where | Who uses it | Migration needed to rename? |
|---|---|---|---|
| `app.kotatsu.parser.PROVIDE_MANGA` | Manifest line 40, `explore/data/MangaSourcesRepository.kt` line 386 | Other apps (Kotatsu-style parser plugins) that query Engawa for sources | Yes. This is a contract with other apps. Keep it, or declare both names during a transition. |
| Deep link scheme `kotatsu:` and host `kotatsu.app` | Manifest lines 90, 99, 101, 154, 235; `core/parser/MangaLinkResolver.kt` lines 29, 121; `strings.xml` line 331; `res/xml/pref_sync_header.xml` line 9 (`kotatsu://sync-settings`) | Links saved in bookmarks, browsers and shared messages | Yes. Keep the old scheme and host as aliases in the manifest. |
| Deep link scheme `kotatsu+kitsu:` | Manifest line 254 | Kitsu login | Yes. See the next row. |
| OAuth redirect URIs | `scrobbling/anilist/data/AniListRepository.kt` line 31 (`kotatsu://anilist-auth`), `scrobbling/mal/data/MALRepository.kt` line 29 (`kotatsu://mal-auth`), `scrobbling/shikimori/data/ShikimoriRepository.kt` line 31 (`kotatsu://shikimori-auth`), `scrobbling/kitsu/data/KitsuRepository.kt` line 44 (`kotatsu+kitsu://auth`), `scrobbling/kitsu/ui/KitsuAuthActivity.kt` line 106 (`kotatsu://kitsu-auth?code=`) | Login with each tracker service | Yes, and it is not only a code change. Each service registers the redirect URI for its app. Changing the scheme means registering new redirect URIs at AniList, MAL, Shikimori and Kitsu, and keeping the old ones working until then. |
| Intent and broadcast actions | `core/exceptions/resolve/CaptchaHandler.kt` lines 286 and 289 (`org.koitharu.kotatsu.CAPTCHA`, `CAPTCHA_DISCARD`, also manifest line 411); `download/ui/worker/PausingReceiver.kt` lines 33-36 (`download.PAUSE`, `RESUME`, `SKIP`, `SKIP_ALL`); `suggestions/ui/SuggestionsWorker.kt` line 463 (`SUGGESTIONS`); `tracker/work/TrackerNotificationHelper.kt` line 198 (`NEW_CHAPTERS`) | Internal. Used by notification buttons. | Only for notifications that are already on screen when the app updates. Otherwise no migration. Not checked in detail. |
| Content providers | Authorities `${applicationId}.MangaSuggestionsProvider`, `${applicationId}.files`, `${applicationId}.androidx-startup` (manifest lines 373, 377, 398) | Internal | None. They already use the Engawa application id. |
| Sync authorities | `constants.xml` lines 13 and 14: `io.github.sanketdebnath.engawa.history` and `...favourites` | Android sync framework | None. Already Engawa. |
| Sync account type | `constants.xml` line 4: `io.github.sanketdebnath.engawa.sync` | Android Accounts list on the device | None. Already Engawa. Changing it would orphan existing sync accounts. |
| Notification channel ids | `auto_fix` (`AutoFixService.kt` line 190), `backup_restore` (`BaseBackupRestoreService.kt` line 123), `captcha` (`CaptchaHandler.kt` line 284), `importing` (`ImportService.kt` line 158), `local_processing` (`LocalChaptersRemoveService.kt` line 105), `storage_cleanup` (`LocalStorageCleanupWorker.kt` line 108), `suggestion_worker` and `suggestions` (`SuggestionsWorker.kt` lines 461-462), `track_worker` (`TrackWorker.kt` line 337), `tracker_chapters` (`TrackerNotificationHelper.kt` line 196), legacy `tracking` (line 203, deleted on start). Download channel ids in `DownloadNotificationFactory.kt` were not checked. | Users, in the system notification settings | None of the ids contain the word Kotatsu, so the package rename does not touch them. Renaming any id resets that channel's user settings. |
| WorkManager worker classes | Name search found 4 worker classes: `DownloadWorker`, `LocalStorageCleanupWorker`, `SuggestionsWorker`, `TrackWorker`. Not checked for others. | Internal, plus scheduled periodic work | Yes, if the class or package changes. WorkManager stores the class name. Scheduled work for tracker and suggestions would fail, so cancel and re-enqueue on the first run after the update. |
| Shortcut ids | `core/os/AppShortcutManager.kt` lines 158 and 186: manga id and source name | Pinned launcher shortcuts | None. No Kotatsu name in them. |
| Shared preference file names | `cookies` (`PreferencesCookieJar.kt` line 14), `tap_grid` (`reader/data/TapGridSettings.kt` line 89), `_local_index` (`local/data/index/LocalMangaIndex.kt` line 113), `_source_covers` (`explore/data/SourceCoversStore.kt` line 18), `appwidget_<class simple name>_<id>` (`core/prefs/AppWidgetConfig.kt` line 17), service name for each tracker (`scrobbling/common/data/ScrobblerStorage.kt` line 17). The default preference file follows the application id. | Internal | None for the file names. The widget key uses the class simple name, so renaming a widget config class orphans its saved settings. |
| Database file name | `core/db/MangaDatabase.kt` line 148: `"kotatsu-db"` | Internal, inside the app's data folder | Renaming the file needs a copy step for anyone who already has Engawa data. Simplest option is to keep the name. |
| Backup file name | `backups/domain/BackupUtils.kt` lines 36-40: file name is the app name in lower case with underscores, plus `_<date>.bk.zip`. So new backups are `engawa_<date>.bk.zip`. | Users, in their file storage | Renaming the suffix `.bk.zip` (checked in `AppBackupAgent.kt` line 72) breaks restore of every older backup. Keep the suffix. `strings.xml` line 640 still says "Kotatsu backup file" as text. |
| Android auto-backup | Manifest line 47: `android:backupAgent="org.koitharu.kotatsu.backups.domain.AppBackupAgent"` | Android's backup service | The agent class name changes with the package. Cloud backup is keyed to the application id, so it is not affected while `applicationId` stays Engawa's. |
| Widget providers | `widget.shelf.ShelfWidgetProvider` and `widget.recent.RecentWidgetProvider` (manifest lines 415, 426), with their config activities | Users' home screen | Yes. Launchers keep widgets bound to the class name. Renaming removes them, and users must add them again. |
| Application id | `build.gradle` line 22 | Installed app identity | Already Engawa. Changing it would install a separate app. |

## 4. Services that belong to Kotatsu

Client ids and secrets are listed by location and kind only. Their values are not in this file.

| Service | Place | Kind | Notes |
|---|---|---|---|
| AniList client id | `constants.xml` line 8 (resource `anilist_clientId`), used in `AniListRepository.kt` line 47 | Client id | Registered for Kotatsu (README line 38). Needs re-registering for Engawa. |
| AniList client secret | `constants.xml` line 9 (`anilist_clientSecret`), used in `AniListRepository.kt` line 48 | Client secret | Same as above. |
| MyAnimeList client id | `constants.xml` line 10 (`mal_clientId`), used in `MALRepository.kt` line 41 | Client id | Same as above. |
| Kitsu client id | `constants.xml` line 11 (`kitsu_clientId`), used in `KitsuRepository.kt` line 41 | Client id | Same as above. |
| Kitsu client secret | `constants.xml` line 12 (`kitsu_clientSecret`), used in `KitsuRepository.kt` line 42 | Client secret | Same as above. |
| Shikimori client id | `constants.xml` line 6 (`shikimori_clientId`), used in `ShikimoriRepository.kt` line 43 | Client id | Same as above. |
| Shikimori client secret | `constants.xml` line 7 (`shikimori_clientSecret`), used in `ShikimoriRepository.kt` line 44 | Client secret | Same as above. |
| Discord application id | `constants.xml` line 16 (`discord_app_id`), used in `DiscordRepository.kt` line 34 | Application id | README line 38 says it is registered for Kotatsu. Not checked on the Discord side. |
| Sync server | `constants.xml` line 41 (`sync_url_list`): `https://sync.kotatsu.app` | Server address | README line 39 says it is Kotatsu's and may be offline. Not tested in this check. |
| Telegram backup bot name | `constants.xml` line 15 (`tg_backup_bot_name`): `kotatsu_backup_bot` | Bot username | Shown to users in `strings.xml` line 806. Not checked who owns the bot. |
| Telegram links | `backups/ui/periodical/TelegramBackupUploader.kt` line 62 (`t.me` link) | Public link | Opens the bot above. |
| Telegram bot token | Read in `TelegramBackupUploader.kt` line 31, defined in `app/build.gradle` line 33 | Bot token (secret) | Not checked whether the value is in the repo. |
| Translation site | `res/values-pt/strings.xml` lines 834-835 (Weblate `kotatsu` project URL) | Public link | Two pt strings contain it. See section 1. Other locales not checked. |
| Shikimori user agent | `scrobbling/shikimori/data/ShikimoriInterceptor.kt` line 12: `"Kotatsu"` | Sent to Shikimori on each request | Changing it changes what Shikimori sees. |
| Share link domain | `core/model/Manga.kt` line 133: `https://kotatsu.app/manga` | Public share link | Context not checked. Renaming needs a domain Engawa controls. |
| Update check | `core/github/AppUpdateRepository.kt` line 41, repo from `constants.xml` line 5 (`github_updates_repo`): `sanketdebnath/engawa` | Engawa's own repo | Already Engawa. No change. |
| App repo URL | `constants.xml` line 3 (`url_github`) | Engawa's own repo | Already Engawa. |
| Crash report address | Not found. `ErrorReporterReceiver.kt` only posts a local notification. Searches for `mailto`, ACRA and Sentry found nothing. | None | Not checked beyond those searches. |
| About screen credits | `pref_about.xml` lines 19 and 28 checked. Other credit text not checked. | Yes | Not checked in full. |

## 5. Libraries that keep the name

| Item | Place | Notes |
|---|---|---|
| `com.github.Kotatsu-Redo:kotatsu-parsers-redo` | `gradle/libs.versions.toml` line 124 (version ref `parsers`) | Library coordinate. Keep. |
| Package `org.koitharu.kotatsu.parsers` | Imported by 343 app source files (count) | Lives inside the library. A find-and-replace of the app package must skip it. |
| Source pinning | `CLAUDE.local.md` line 67 says sources are pinned to a commit of the parsers repo | Not in git. |
| Parser links in docs and templates | `.github/ISSUE_TEMPLATE/config.yml` lines 4-5, `report_bug.yml` line 65, `CONTRIBUTING.md` line 32, `README.md` line 28 | Keep. |
| Maven repo for the IDE | `.idea/jarRepositories.xml` line 42: `maven.pkg.github.com/nv95/kotatsu-parsers` | IDE config. Not checked whether the build uses it. |

## 6. Must stay: licence and credit

- `LICENSE` is the GNU General Public License v3 (621 lines, text starts "GNU GENERAL PUBLIC LICENSE, Version 3, 29 June 2007").
- `README.md` line 76 says Engawa is under GPL v3, the same licence as Kotatsu. Line 79 says copyright for the original work belongs to the Kotatsu contributors. Keep both.
- `README.md` line 23 names the upstream start point, commit `34f6e5232`. `CONTRIBUTING.md` line 11 keeps the `devel` branch as the untouched upstream.
- `CONTRIBUTING.md` line 13 says to keep the `org.koitharu.kotatsu` package names for patch history.
- Copyright headers in source files: not checked.
- Credit text in the store descriptions (section 1) and in the About screen (not checked in full).

## Suggested order of work for a later rename

Written on 2026-12-23. Steps 1, 4, 5 and 7 and the database part of step 3 are done, see the status at the top.

1. Decide the package question first, since CONTRIBUTING line 13 says to keep it. A package rename touches all 1090 files, the manifest, the proguard rules and the namespace.
2. Before renaming any scheme or redirect URI, re-register the OAuth apps at AniList, MAL, Shikimori and Kitsu, and keep the `kotatsu` scheme as an alias.
3. Keep `app.kotatsu.parser.PROVIDE_MANGA`, the `kotatsu-db` file name and the `.bk.zip` backup suffix, or ship a copy step for each.
4. Cancel and re-enqueue WorkManager jobs on the first run after a worker class rename.
5. Replace the user text: 9 lines in `values/strings.xml`, 237 matches in 34 translation folders, store text, README and the Discord status text. Fix the pt Weblate link bug while there.
6. Replace the services that are still Kotatsu's: Discord application id, sync server, Telegram bot, Shikimori user agent and share link domain.
7. Update the proguard keep rules, the manifest and the debug, release and nightly `KotatsuApp` classes in the same commit.
8. Leave the `org.koitharu.kotatsu.parsers` package, the library coordinates, `LICENSE` and the credit lines alone.

## Not checked

- Notification strings in full, launcher icon artwork, widget labels, the About screen beyond its links, Room schema JSON contents, the Discord application owner, the Telegram bot owner, and the sync server (not tested).
- Every worker class (only four matched the name search), and download channel ids.
- Whether the build uses the IDE's maven repository.
