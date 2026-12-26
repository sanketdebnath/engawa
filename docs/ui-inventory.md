# Engawa UI status

Date: 2026-12-26. Update this file with every pull request that changes a screen. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

A screen is **done** only when the running app was put next to its approved board and matches it. **Done, sample data** means the same, but the page was filled with made-up entries, because the real ones need an account or a published version. All of it was seen on Android 17.

On 2026-12-25 every screen was compared a second time, including the pages with sample data, app lock, notifications, the loading deck, error details and both widgets on a home screen.

## Settings

| Screen | State | Differs from the board on purpose |
|---|---|---|
| Overview, settings search | Done | Statistics shows bars only when reading time is recorded. Search results open the page and have no switches of their own |
| Reader, controls, screen, tap zones | Done | Five backgrounds instead of three. "Zoomed" instead of "Original", because it enlarges. The preview has the shape of the phone. Tap zones keep "Disable all" and lie over the last read cover |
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
| Sign-ins for sync, Kitsu and Discord | Done | Not used with real accounts. The sync server is changed in a sheet. Progress is sent "as you read", not "when you finish a chapter", because trackers get the chapter when it is opened |
| About | Done | |
| Update | Done, sample data | |
| What is new | Done | Says that notes will appear, until a version is released |

## Everything else

| Screen | State | Notes |
|---|---|---|
| History, Favourites, On device, Feed | Done | With their empty states and the number of manga in each category |
| Covers that are slow or cannot be loaded | Done | A plain jacket in the colour of the source with the title, and a retry button on large covers. Not on a board, asked for by the owner |
| Turning card, Details, its menu, genre sheet | Done | Files of a saved manga can be deleted from the menu |
| Reader, its options, chapter end, page error, loading | Done | Offline pages load by themselves once there is a connection. When the whole chapter cannot be opened, a dialog offers "Try again". Strips have a slider instead of small pages. "Rotate" shows only while the phone does not rotate by itself |
| Two pages, reader on its side | Done | The buttons lie in a row at the top and the page slider stays, both in one slim line. The board has a column and no slider |
| Explore | Done | The cards for a broken source and for a website check were only seen with sample data. In search results both were seen with real sources |
| Source list, not answering, not added yet, offline | Done | Technical messages of a source are put in plain words. "Find the same manga elsewhere" shows only after a search, because it needs a title. All manga of a source can be moved from its card |
| Search, filter, genres, list options | Done | Genre tiles show two covers where the library has them, else a letter |
| Add sources, languages, look inside a source | Done | Languages keep their order, yours first, and are not sorted by count |
| Download sheet, downloads | Done | The queue cannot be reordered. Running, paused and waiting were seen with a real download, the stopped card with a made-up one |
| Alternatives, move, delete, files | Done | Files is a sheet instead of a dialog and also shows the path |
| Tracking sheet, which one is it | Done, sample data | |
| Statistics, one manga's statistics | Done | Five periods instead of four |
| Categories, category editor, Keep it in | Done | The editor is a full screen instead of a sheet |
| Edit details, cover viewer, share, import, page picker | Done | |
| Error details | Done | A sheet instead of a dialog, because it can offer an update |
| Browser, source sign-in, website check | Done | Sign-in and check show the address of the page with a lock, and have no button for another browser, because the source would not notice what is done there. A real check opened from a search passed by itself, closed, and the source left the list of those that did not answer |
| "More like this" as a list, colour correction | Done | The options of the list are behind the arrow next to its title. No reasons under the titles, because sources give none |
| Author sheet, settings of one source, choice of browser | Done | The boards are on page 9 of the canvas, approved on 2026-12-25. The app has "Reset" for a changed web address. Groups that a source has no settings for are left out |
| Selection, welcome | Done | Welcome has no covers, because there are none at the first start |
| New chapter notification | Done | "Mark as read" only moves the place of a reader who had nothing else left |
| Suggestions, Bookmarks, Updated | Done | |
| Recent and shelf widgets, their setup | Done | Both were placed on a home screen. Without a background they show only covers |
| Tablet | See "Tablets" below | |
| Short messages at the bottom | Done | Not on a board. Round like the other groups, with the action in the colour of the text |
| Launcher icon, start screen | Placeholder | No board draws an icon. The owner designs it, two cards of the Deck stand in until then |

## Tablets

Only History has a tablet board. The other screens were designed from their phone board and the layout rules in `DESIGN.md`. The owner has not seen them yet. All of this was looked at on 2026-12-26 on Android 17, at 2560 by 1600 with 320 dpi.

| Screen | State |
|---|---|
| History | Done, matches its board |
| Favourites, Explore, Feed, On device, Suggestions, Bookmarks | Designed by rule and seen |
| Details and its menu, download, page, category and statistics sheets, edit, move to another source | Designed by rule and seen |
| Search and its results, the list of a source with its filter | Designed by rule and seen |
| Every page of the settings overview, categories, folders, arrange sources, import, downloads (empty) | Designed by rule and seen |
| Statistics, welcome, empty library | Designed by rule and seen |
| Reader with real pages, read mode panel | Seen, needs nothing of its own |
| App lock and its setup, sync sign-in, proxy, back up by itself, browser, cover viewer, a source without a connection | Designed by rule and seen. For the two lock pages the protection against screenshots was lifted in a local build |
| Tracker account, error details | Designed by rule and seen with sample data in a local build |
| Restoring a backup, website check | Designed by rule and seen. A real backup was brought back, and a real check was opened but not solved |

History, Explore, Details and settings were also seen on an upright tablet, in two split sizes, in light, dark and black, or with text at 150%.

## Design critique

A critique with the impeccable method on 2026-12-24 gave 33 of 40. All its issues were fixed and looked at again on the emulator, at normal and at double text size: sources have two-letter marks, long titles shrink and use two lines, facts stack with large text, "Allow once" is the highlighted answer about mobile data, and the English is British throughout. The screens that use the changed parts were put next to their boards once more after that.

A second critique on 2026-12-25 gave 35 of 40. Its issues are fixed too and were looked at again on the emulator:

- Large text no longer splits a word or cuts a label. Long manga titles are still cut after two lines.
- The shelf widget shows its name, the cover of "Recent" sits in its place, and the setup of each widget previews that widget.
- Buttons that cannot be used yet are grey with readable text instead of dark orange.
- Welcome comes before the question about notifications, and only sources that were opened count as recent.
- Source marks have a third, small letter, so far fewer sources look the same. With over 1,300 sources a few still do, and the name stands next to the mark wherever a choice is made.
- The navigation bar shows the name of the open section at every text size.
- Chips, genres and related covers run to the edge of the screen, and covers fade out behind the buttons of Android.

A third critique on the same day looked at more screens, among them slow and blocked websites. The app earned 33 of 40 as found and 35 after the fixes. Its issues are fixed and were looked at again:

- A chapter that took too long to open could only be closed. It can be tried again now.
- Long words, mostly in Russian titles, were split on covers without a picture and on genre tiles. They stay whole now.
- A website check was still called a captcha in search results and notifications. The button says "Open" instead of "Solve".
- "Clear all" stood lower than the title next to it, and "Yellowish background" carried its explanation in brackets.
- A chapter could load for ten seconds before anything was said. After four seconds the reader now says that it takes longer than usual.

One remark stays as it is, because the approved boards draw it that way: the navigation bar names only the open section. TalkBack reads the names of all of them. The owner chose this over a bar with all five names on 2026-12-25.

Drawing the boards that were missing showed more, fixed on the same day:

- The settings of one source had no colour or titles, showed the technical name of a browser, and had a switch that said the opposite of the same one in Explore.
- Choices in dialogs had the colour of the dialog, so only the chosen one had a visible shape.
- The notification about a website check never came when the check could not be passed in the background, and the search for new chapters or suggestions stopped with it. It comes now, and was seen for one and for two sources.

A last walk through the app next to its boards, in dark, light and black, found three more, also fixed:

- Some sources give the same genre under two keys, and Details listed it twice.
- "Which one is it" was headed "An error occurred" when only the sign-in was missing.
- Choices in a row had different heights when one name took two lines.

The pages that need an account, a published version or a first start were not opened again on that walk. They keep their result from earlier the same day.

A fourth critique on 2026-12-26 looked at tablets and at both widgets and gave 36 of 40 after its fixes. The largest fault had nothing to do with tablets: the shelf widget said "No favourites yet" for minutes when the website of a cover did not answer. All covers of a widget now share six seconds of network time. If a dead website uses them up, later covers that are not on the device yet stay blank until the app has shown them once. Its last three small points are fixed as well: a phone on its side gets a compact navigation rail, the filter button of a source is gone while the filter is open beside the list, and "Move to another source" counts the sources it has searched.

## Still Android views, on purpose

The old page engine stays behind a switch until the owner has confirmed the new one on a real phone. Widgets, the browser and the web sign-ins cannot be Compose.

## Not checked yet

Real sign-ins to trackers, Kitsu, sync and Discord, a website check that has to be solved by hand, notification sounds and widgets below Android 8, and smoothness on a real phone.

## Open decisions

For the redesign itself only the launcher icon, which the owner designs.

The others are for the planning phase after the redesign, together with the sync server and the tracker and Discord registrations.

- Which five sections the navigation bar shows by default.
- Whether adult sources should come first in the catalogue. They do now, because the list is alphabetical.
