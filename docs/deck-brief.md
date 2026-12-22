# Deck: design brief

Chosen and approved by the owner on 2026-12-22, for all 123 mockup screens. It replaces the Queue and Timeline ideas. Colours, type and shapes are in `DESIGN.md`.

## Job

One reader, often at night and one-handed, wants to get back into a manga in seconds. The cover is what they recognise first, so the cover leads.

## Direction

- One large cover fills the screen, over a ground tinted by that cover.
- The orange button continues reading. Orange marks only the next action.
- Tapping the cover turns it over in place. The back is exactly the size of the cover and holds two sides: Chapters and About.
- The expand icon on the back opens the full Details page.
- Small covers along the bottom jump between titles. A dot marks new chapters.

## Decided behaviour

- **Deck and grid:** every screen that lists manga opens as the Deck and has a button that switches to the grid. This covers History, Favourites, On device, Updated, Suggestions, source catalogues, related manga and search results.
- **Cover tap:** turns the cover over. It does not start reading.
- **Reader controls:** the side bar and the page thumbnails show and hide together. They are hidden while reading. A tap in the middle of the page brings them back, and they hide again on their own.
- **Sources are cards too:** Explore opens as a deck of sources. Each card shows covers from that source and turns over for its details and options.
- **Catalogue:** the pinned library lists 1,405 sources and marks 390 as not working. Show working sources in the reader's language first, hide the broken ones, and show a site once even when it has many language versions.
- **Search across sources:** a manga found on several sources appears once, with its sources underneath.
- **No inherited lists:** screens use covers, colour and previews before plain rows. Every existing option stays reachable, in plainer words.
- **Navigation:** up to five of the eight sections in a floating glass bar, chosen by the owner in settings.

## Rules

- Material 3 Expressive components, Roboto Flex, large rounded shapes, springy motion.
- Mira's ink, paper and vermilion palette, dark and light.
- Glass only on floating bars, buttons and sheets. A setting turns it off. Text on glass over a page uses the denser glass.
- Touch targets are at least 48 dp. Text contrast is at least 4.5:1.
- With reduced motion, the card changes sides without turning.
- Where rows remain, such as chapters and switches, they are grouped with large outer corners and small inner ones.

## Known risks

- With hundreds of titles the Deck is slow to swipe, so the grid button and search must always be one tap away.
- The turning card needs testing on a real phone for smoothness.
- Source cards need covers. They come from the last visit, so a new source needs a plain card until it has been opened once.
- Blur cost has to be measured before glass is used on many bars at once.

## Still open

- The replacement sync server.
- How Engawa and Mira connect.
- Whether the 11 Kotatsu colour themes may go. The mockups keep only Engawa and wallpaper colours.
- Which five sections show by default. The mockups use History, Favourites, Explore, Feed and On device.
