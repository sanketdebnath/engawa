# UI ideas from Kotatsu and Engawa, for Mira

Written 2026-12-23. A list of interface ideas that Mira could reuse.

- **Kotatsu** items come from the original code on `devel`. They were read in code, not seen in a running app.
- **Engawa** items come from the approved design in `DESIGN.md` and `docs/deck-brief.md`. Some are built, but smoothness has not been proven on a real phone.
- "For Mira" lines are suggestions. Mira's own code was not opened for this document, so some may already exist there.

Mira is square, flat, ruled ink on paper. Take the behaviour from here, not the rounded shapes, glass or blur.

## Best candidates

1. Errors that offer the one action that fixes them.
2. Undo after every removal.
3. A cover that turns over to show details.
4. A choice of what progress means.
5. One result per title, with its sources underneath.
6. Saved filters.

## Lists and library

| Idea | From | How it works | For Mira |
|---|---|---|---|
| Three list modes | Kotatsu | List, detailed list and grid, with a grid size slider | Any library view |
| Progress in your terms | Kotatsu | A cover shows percent read, percent left, chapters read, chapters left, or nothing | Episodes or chapters watched, or left |
| Group headings follow the sort | Kotatsu | Sorting by progress gives Completed, Reading and Planned headings. Sorting by last read groups by date | Fits a tracker's status lists |
| Quick filters | Kotatsu | A row of chips above the list: on device, completed, new chapters, favourites, genre | One-tap narrowing |
| Many sort orders | Kotatsu | Includes unread, new chapters, last read, and read long ago | "Read long ago" finds forgotten titles |
| Undo | Kotatsu | Removing something shows a message with undo | Every status change or removal |
| Useful empty states | Kotatsu | Different text for "nothing here yet" and "your filters hide everything", the second with a reset button | Every list |
| Deck and grid | Engawa | One large cover leads. A button switches to a grid | Currently watching or reading |
| Turning card | Engawa | Tap the cover to turn it over. Chapters and About are on the back, at exactly the same size | Status, score and notes on the back |
| Cover-tinted ground | Engawa | The current cover, blurred, colours the background | Only if it suits Mira's flat paper |
| Small covers with a dot | Engawa | A strip jumps between titles. A dot marks new chapters | New episodes |

With hundreds of titles a deck is slow to swipe. Keep the grid and search one tap away.

## Search and filters

| Idea | From | How it works | For Mira |
|---|---|---|---|
| Mixed suggestions | Kotatsu | Recent searches, genres, authors, sources and titles appear together. The user picks which kinds show | Titles, people, studios |
| Search by kind | Kotatsu | Simple, title, author or genre | Same |
| Saved filters | Kotatsu | A filter can be named, renamed and deleted | Seasonal or genre views |
| Genres in and out | Kotatsu | A genre can be required or excluded | Same |
| Own library first | Engawa | Typing looks in saved titles before going online | Avoids adding a title twice |
| One entry per title | Engawa | A title found in several places shows once, with the places underneath | Several databases, one entry |
| Random title | Kotatsu | Opens a random title from a source | "Pick something from my plan list" |

## Details

| Idea | From | How it works | For Mira |
|---|---|---|---|
| Time estimate | Kotatsu | Shows the estimated reading time beside the progress | Hours left in a series |
| Own title and cover | Kotatsu | The user can override a title, cover or rating | Same |
| Continue button with choices | Kotatsu | The main button continues. Its menu offers incognito, forget progress and download | Main button adds one episode, menu holds the rest |
| Select a range | Kotatsu | Pick two chapters to select everything between | Mark episodes 5 to 12 as watched |
| Long lists as a grid | Kotatsu | Chapters can be shown as numbered tiles, or reversed | Long-running series |
| Say why | Engawa | A suggestion explains why it was made | Recommendations |

## Errors and long tasks

| Idea | From | How it works |
|---|---|---|
| The error carries its fix | Kotatsu | Sign-in needed gives Sign in. A blocked site gives the check. A bad proxy opens its settings. A missing page opens the browser. An unsupported source offers alternatives |
| Clean-up shows sizes | Kotatsu | Storage is split by type, and each type is cleared separately |
| Test button | Kotatsu | Proxy settings can be tested before they are trusted |
| Moving asks first | Kotatsu | Moving a title to another source shows the difference in chapter count before confirming |

## Settings and personal choices

- **Navigation is chosen by the user.** Eight sections are available, up to five sit in the bar, and labels can be hidden. (Kotatsu, kept in Engawa)
- **Settings have their own search.** (Kotatsu)
- **On, off or ask.** Some choices, such as using mobile data, have a third option that asks each time. (Kotatsu)
- **Private by degrees.** Screenshots can be allowed, blocked for adult titles, blocked in incognito, or always blocked. Incognito can be switched on for adult titles only. App lock is separate. (Kotatsu)
- **Statistics by period.** Day, week, month, three months or all time, with category filters. Tapping a chart segment opens that title's own statistics. (Kotatsu)

## Reader

These matter only if Mira ever shows pages.

- Nine tap zones, each assigned an action by the user, shown as a coloured map. (Kotatsu)
- Read mode is guessed for each title. The app measures one page about 30% into a chapter, and treats tall pages as a webtoon. The answer is remembered. (Kotatsu)
- Controls hide together after 4 seconds and return on a tap. (Engawa)
- Colour correction shows before and after side by side. (Kotatsu)

## Rules worth sharing

These are from Engawa's design, and the palette already comes from Mira.

- One orange item per screen: the next action. Never use it for selection or progress.
- Selection reverses ink and paper.
- Lead with a cover, a colour or a large number before any plain list.
- Page and chapter numbers use tabular figures, so they do not jump.
- Touch targets are at least 48 dp and text contrast is at least 4.5:1.
- With reduced motion, a card changes sides without turning.
- No cherry blossoms, torii gates or rising-sun rays.
