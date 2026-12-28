# Engawa UI status

Date: 2026-12-28. Update this file with every pull request that changes a screen. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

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

Every screen has a tablet board on canvas page 11 (119 boards) since 2026-12-26. The owner approved the one of History and has not seen the others yet. All of this was looked at on 2026-12-26 on Android 17, at 2560 by 1600 with 320 dpi.

After the boards were drawn, the app was compared with them and changed where it differed. The table says which screens were compared. All of this follows boards that the owner has not approved yet, apart from History.

What changed in the app:

- Settings pages have two columns. A note stays in the column of the group it is about.
- Details has a large cover with all actions below it, and tabs for chapters, pages, bookmarks and related manga. The setting "Details opens on" decides which tab opens.
- Sheets are cards with a margin, and their button is at the bottom.
- The start of search has the recent searches and sources beside the genres.
- The list of a source and "More like this" show the chosen manga at the side. The filter opens as a sheet.
- Welcome and the genres fill the window.
- An empty section or an error has its text beside the card.
- Statistics has the time and its chart on the left, the covers and their list on the right. Since 2026-12-27 the chart and the covers have the size of the board.
- Downloads that run or need an answer stand beside the ones that are waiting or done.
- "Move to another source" has several columns, and "Make it yours" has its fields beside the cover.
- Folders stand beside each other, the proxy page keeps its fields in one column, and the cover viewer has its buttons at the side.
- The cards of the source catalogue, of "Arrange sources" and of the categories are wider, and the search of the catalogue is beside its heading.
- Explore shows the source beside the Deck, with its facts and options below each other. A source with sign-in is asked for the account name after a second beside the Deck, which used to happen only when its card was turned. A failure is not reported there.
- Texts that say "phone" say "tablet" on a wide device.
- The names in the rail no longer split at double text size.

These differences are left:

- The grid of Explore has no pane, because a tap there opens the source and that must stay so.
- The grid of History starts with an empty pane that asks to choose a manga. It can be closed.
- In the pane, the date of a chapter is below its name. The board has it at the right.
- Choosing pages is a button with a label. The board has an icon.
- The reader also shows small pictures of the pages above its slider.
- The reader options have no picture server and rotation is only a switch. A line says that the read mode is remembered.
- The language of the source catalogue is an icon beside the heading. The board has a button with the name of the language.

- Folders is a page of its own. The board shows it beside the settings overview.
- The cover viewer has a plain background. The board has the blurred cover.
- The fields of the proxy page are narrower than on the board, and buttons at the bottom of a settings page are centred.

Not compared with their boards: tracking of one manga and tracker accounts, sign-in pages, app lock, notifications and the website check. Most of them need an account or cannot be captured, because they are protected against screenshots. They follow the same rules and were looked at earlier.

| Screen | State |
|---|---|
| History | Done, matches its board |
| Favourites, Explore, Feed, On device | Compared with their boards |
| Suggestions, Bookmarks | Designed by rule and seen |
| Details and its menu, download, page and category sheets, edit, move to another source, "More like this" | Compared with their boards |
| Search and its results, the list of a source with its filter and genres | Compared with their boards |
| Settings overview with its reader, appearance, sources, main screen, privacy, storage and backup pages, categories, import, list options, source catalogue, downloads | Compared with their boards |
| Statistics, welcome, empty library, a source that does not answer | Compared with their boards |
| Folders, arrange sources, settings of one source, proxy, free up space, back up by itself, tracking and services, browser, cover viewer, statistics sheet of one manga | Compared with their boards |
| Reader with real pages, reader options | Compared with their boards |
| App lock and its setup, sync sign-in | Designed by rule and seen. For the two lock pages the protection against screenshots was lifted in a local build |
| Tracker account, error details | Designed by rule and seen with sample data in a local build |
| Restoring a backup, website check | Designed by rule and seen. A real backup was brought back, and a real check was opened but not solved |

An upright tablet and a split window have no boards of their own. After these changes, welcome, empty History, the list of a source with its filter and genres, Details with its download sheet, the start of search and categories were seen on an upright tablet, and empty History and Details in a split size. Details was also seen in light and with text at 200%. Black was only seen before these changes.

## Desktop

Every screen has a board on canvas page 10 (104 boards). The owner approved them on 2026-12-26. The module `:desktop` draws the first of them, from its own database.

| Screen | State |
|---|---|
| History and Favourites as a Deck beside the details, as covers in a grid or in rows, empty, and in a small window | Built and compared. The rows have no board, they are the ones of the tablet |
| Feed, manga with new chapters, Suggestions, Bookmarks | Built and compared |
| Selected covers with their actions, the menu of a right-click, list options, "Keep it in", marking as read | Built and compared, drawn without a window |
| Explore with the added sources, adding sources with its languages and kinds, looking inside before adding, arranging them | Built and compared, drawn without a window |
| The manga of a source with their order, filter, genres and a search, a source that does not answer or needs a browser | Built and compared, drawn without a window |
| Search in all sources: its start, typing, results as an overview and as a Deck, the versions of one manga, nothing found | Built and compared, drawn without a window |
| Moving a manga to another source | Built and compared, drawn without a window |
| On device, bringing in files and folders | Built and compared, drawn without a window. The dialogs of Windows for choosing a file and a folder were not tried |
| Reader with one or two pages or a strip, its controls, chapter list, chapter end and errors | Built and compared |
| Statistics | Built from the same code as on Android and compared, drawn without a window. In the real window only its place in the navigation was seen |
| Title bar of the window | Built and used on Windows at 125% scaling: minimise, maximise beside the taskbar, full screen with `F11` |
| Full page of a manga with chapters, pages, bookmarks and related manga, its menu, deleting its files | Built and compared, drawn without a window |
| Categories and their editor | Built and compared, drawn without a window |
| Share, author, genre and the reading time of one manga, as panels at the right | Built and compared, drawn without a window |
| "Make it yours", choosing a page as the cover, the cover in the whole window | Built and compared, drawn without a window. The dialogs of Windows for opening and saving a file, and copying a picture, were not tried |
| Settings | Not built |

Used in the real window with a sample library: arrow keys, wheel, `G`, sections, right-click. Not checked: moving and resizing the window with the mouse, a second monitor, Linux.

Tried with real websites on 2026-12-27, drawn without a window. MangaDex, Weeb Central and MangaPill were opened, read, and found again in History. Asura Scans and Flame Comics also gave a list, details, pages and a search. Mangakakalot answered with error 404, MangaReader with 522, MangaFire with something its parser did not expect, and the first manga of Dynasty Scans had no chapters. Reading real websites in the real window has not been tried, and neither has a website check.

What differs from the boards on purpose, until later steps of the [plan](multiplatform-plan.md):

- Settings is not in the navigation, because nothing stands behind it yet.
- Suggestions are turned on by a button on their empty page, because there are no settings for them yet. They are looked for only when asked.
- The Feed has no quick filters. New chapters are looked for only when asked.
- While covers are selected, the filters stay below the bar, so that the covers do not move. "Copy links" stands for Share, and Download is missing. The bar is 52 dp high instead of 60 for the same reason.
- The menu of a manga also has its website and the link. "Download" is missing.
- The full page has no download and no tracking yet. The headings between its pages name the chapter without its number.
- Categories cannot be selected several at a time.
- "Make it yours" keeps the choice to follow the source for the rating, as on Android. "Original cover" only appears when the cover was changed.
- The share button beside the large cover copies the picture.
- The list options also have more orders behind a button, as on Android.
- "New" stands behind new chapters, as on Android. A bookmark in a chapter is not marked there.
- Statistics stands at the bottom of the navigation until Settings exists, which is where the board opens it from. A click on a manga there shows it in History. Reading time is counted once statistics are turned on there, as on Android. A window in the background does not count.
- The search box of a section or a source looks there only, and leads to the search in all sources. That one has no button for all genres, no filter for languages and does not say how many sources have answered. A source that failed is a row with a button instead of a pane of its own. A pasted link is searched as text.
- The marks of the sources on the best match are plain, because the card already has the colour of the first one.
- A folder to bring in is chosen in the dialog of Java, which looks older than the one of Windows.
- A source has no settings and no sign-in. Its pane in Explore offers clearing the cookies and removing it.
- The page of a broken source keeps the search box and the grid button, so that the search can be changed.
- The heart adds to the first category or removes from all of them. Others are chosen through the menu.
- The number of pages is missing, because the database does not store it.
- Which translation opens first follows the language of the system. The full page can change it.
- The reader cannot add bookmarks and has no automatic scroll, no preview at the slider and no "Surprise me". Its controls are solid and not glass.
- The chapter list of the reader is headed with the name of the manga.
- Buttons for a backup and downloads are missing.
- In a small window the search stays a box, and the button for the details sits at the top and not beside Continue.
- The wave shows how many chapters are read, not how far the open chapter is.

`./gradlew :desktop:test` writes a picture of every built screen to `desktop/build/screens`. `./gradlew :desktop:sampleLibrary --args=<folder>` and then `./gradlew :desktop:run --args=--data=<folder>` open the window with sample manga.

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
