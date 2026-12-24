# Engawa UI status

Date: 2026-12-24. Update this file with every pull request that changes a screen. Colours, type and shapes are in `DESIGN.md`, behaviour is in `deck-brief.md`.

Every screen is in Compose and in Engawa's colours and shapes. Many do not yet show what their approved board shows.

**State:** *Good* matches its board apart from details. *Partly* has parts missing. *Shell* has the right frame, but Kotatsu's content and words.
**Checked:** *seen* means the running app was compared with the board or the design. *Read* means only the code was compared.

| Screen | State | Still missing or wrong | Needs | Checked |
|---|---|---|---|---|
| History, Favourites, On device | Good | Number of manga in each category. A cover that fails to load leaves an empty dark card | Data, layout | Seen |
| Updated, Suggestions, Bookmarks | Partly | Why a manga is suggested | Data | Read |
| Explore | Partly | "None yet" stands below visible covers. No card for a broken source, no "Do the check" | Fix, data | Seen |
| Feed | Good | Its empty state is generic: a magnifier and "It's kind of empty here..." | Wording | Seen, empty only |
| Search | Partly | Genre tiles show dark empty shapes instead of covers | Data | Seen |
| Search in all sources, related | Good | Error text of a failed source | Wording | Read |
| Source catalogue and its grid | Partly | Preview before adding. "Find the same manga elsewhere" when it fails | Data | Read |
| Filter, genres | Good | Covers on genre tiles. Long names break at large font | Data, layout | Filter seen |
| List options | Partly | Ten order chips instead of four. No quick filters switch | Layout | Seen |
| Welcome | Good | Strip of covers | Data | Read |
| Turning card, full Details page | Good | Short tracker label ("MAL 42 of 61") | Wording | Seen |
| Details menu | Good | Files, statistics, tracking and delete tiles were not visible for an online manga | Check | Seen |
| Download sheet | Partly | Starts at every chapter instead of the next 5. No size, no counts, shows a raw folder path | Data, layout | Seen |
| Downloads | Partly | Chapter and page of the running one, changing the order, "Free up space", play button | Data, layout | Read |
| Tracking | Partly | Plus and minus for the chapter, total, score in one row | Data, layout | Read |
| Edit details, cover viewer, share | Partly | Joined rating row, share button on the cover, sending files | Layout, data | Read |
| Statistics of one manga | Partly | Time as the headline, weekday bars, four figures | Data | Read |
| Alternatives | Partly | Compact result card, "You are at 43" | Layout | Read |
| Categories, category editor | Partly | Editor as a sheet with a cover fan and delete | Layout | Categories seen |
| Statistics | Partly | Without data it shows a generic empty card. Weekday bars | Data, wording | Seen, empty only |
| Import, page picker | Good | Shorter wording | Wording | Read |
| Reader | Good | Page number in loading and error texts | Wording | Seen |
| Chapter end | Partly | Blurred cover, reading time, whether the next one is on the device | Data, layout | Read |
| Settings overview | Shell | Generic icons and feature names instead of live figures and pictures. Long titles | Data, wording | Seen |
| Reader settings | Shell | Page preview at the top, "Behind the page" as a row of choices, plain words | Layout, wording | Seen |
| Appearance, lists | Shell | Preview of the theme and of covers, plain words | Layout, wording | Appearance seen |
| Sources settings | Partly | Group "When a source has trouble", "Hide sources that stop working", plain words | Data, wording | Seen |
| New chapters | Shell | Card with the last check, covers and "Check now" | Data, wording | Seen |
| Notifications settings, update log | Shell | Sample notification, log grouped by check | Data | Read |
| Downloads settings | Shell | "840 MB on this phone" with covers and free space | Data, wording | Seen |
| Storage and network | Partly | Biggest manga, free space, plain words | Data, wording | Seen |
| Tracking and services | Shell | Coloured card of the connected tracker with its covers, coloured logos | Layout, data | Seen |
| Backup and restore | Shell | "Safe since 20 December", the list of backups, counts when restoring | Data, wording | Backup seen |
| Suggestions and Discord settings | Shell | The genres they come from, preview of what friends see | Data | Read |
| Privacy, app lock | Partly | Setup on one screen, blurred cover behind the lock | Layout | Privacy seen |
| Main screen settings | Good | Plain words | Wording | Seen |
| Sign-ins (Kitsu, sync, Discord) | Partly | Sync as one form | Layout | Kitsu seen |
| Tracker account | Partly | Library manga that are not tracked | Data | Read |
| About, changelog, update | Partly | Headline and feature rows | Data | About seen |
| Dialogs | Good | Freed space, kept reading position, error headline | Data, wording | Seen |
| Notifications | Partly | "Read" and "Mark as read" | Layout | Read |
| Widgets | Good | Never seen on a home screen | Check | Read |
| Tablet | Good | Seen only as a phone in landscape in this check | Check | Partly |
| Launcher icon, start screen | Shell | Still Kotatsu's cat | Artwork | Seen |

## Still Android views, on purpose

The old page engine stays behind a switch until the owner has confirmed the new one on a real phone. Widgets, the browser and the web sign-ins cannot be Compose.

## Not checked yet

Real sign-ins to trackers, an import, a restore, the Cloudflare check, widgets on Android 7 and smoothness on a real phone.

## Open decision

Which five sections the navigation bar shows by default.
