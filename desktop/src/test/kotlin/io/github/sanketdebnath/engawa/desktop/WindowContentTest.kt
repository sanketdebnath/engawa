package io.github.sanketdebnath.engawa.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import coil3.ImageLoader
import coil3.PlatformContext
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.desktop.network.BrowserRequiredException
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.ui.EngawaTheme
import io.github.sanketdebnath.engawa.desktop.ui.TitleBar
import io.github.sanketdebnath.engawa.desktop.ui.WindowContent
import io.github.sanketdebnath.engawa.desktop.ui.windowTitle
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.tracker.data.TrackEntity
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koitharu.kotatsu.parsers.model.SortOrder
import java.io.File
import java.net.SocketTimeoutException
import java.util.Locale
import kotlin.coroutines.ContinuationInterceptor

private const val FRAME_NANOS = 16_666_667L
private const val FRAME_COUNT = 150

/** Draws the whole window without opening one. The pictures land in `build/screens`, to lay beside the boards. */
class WindowContentTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val locale = Locale.getDefault()
	private val database by lazy { MangaDatabase(File(folder.root, "test.db"), "Read later") }
	private val settings by lazy { openSettings(folder.root).apply { isStatsEnabled = true } }
	private val library by lazy { Library(database, settings, SampleSources(), folder.root) }

	@Before
	fun setUp() = Locale.setDefault(Locale.UK)

	@After
	fun tearDown() {
		database.close()
		Locale.setDefault(locale)
	}

	@Test
	fun deckShowsTheMangaChosenBefore() {
		runBlocking {
			database.fillWithSamples()
			database.fillWithBookmarks()
		}
		val state = WindowState().apply { chosen[Section.HISTORY] = FERRY }
		draw("history-dark", state)
		assertEquals(FERRY, state.chosen[Section.HISTORY])
		draw("history-light", state, isDark = false)
		draw("history-small", state, width = 900, height = 600)
		state.isPaneOpen = true
		draw("history-small-pane", state, width = 900, height = 600)
	}

	@Test
	fun arrowKeysMoveTheDeck() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { chosen[Section.HISTORY] = FERRY }
		draw("history-moved", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals(FERRY + 1, state.chosen[Section.HISTORY])
	}

	@Test
	fun gridAndSearch() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { isGrid = true }
		draw("history-grid", state)
		state.query = "tide"
		draw("history-search", state)
		state.query = "nothing like this"
		draw("history-nothing-found", state)
	}

	@Test
	fun coversAreSelectedAndEscapeEndsIt() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply {
			isGrid = true
			select(FERRY)
			select(FERRY + 1)
		}
		draw("selection", state)
		draw("selection-small", state, width = 900, height = 600)
		assertEquals(setOf(FERRY, FERRY + 1), state.selectedIds)
		assertTrue(state.goBack())
		assertTrue(state.selectedIds.isEmpty())
		state.keeping = runBlocking { library.search(Section.HISTORY, "ferry") }.map { it.manga }
		draw("keep-in", state)
		draw("keep-in-small", state, isDark = false, width = 900, height = 600)
		draw("keep-in-closed", state) { assertTrue(state.goBack()) }
		assertTrue(state.keeping.isEmpty())
	}

	@Test
	fun selectedMangaAreMarkedAsReadAfterAQuestion() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply {
			isGrid = true
			select(FERRY)
			isPaneOpen = true
		}
		draw("selection-small-pane", state, isDark = false, width = 900, height = 600)
		draw("selection-mark-read", state) { click(1180f, 460f) }
		assertEquals(setOf(FERRY), state.selectedIds)
	}

	@Test
	fun rightClickOpensTheMenu() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { isGrid = true }
		draw("menu", state) { click(620f, 380f, PointerButton.Secondary) }
		draw("menu-light", state, isDark = false) { click(620f, 380f, PointerButton.Secondary) }
		state.isGrid = false
		draw("menu-deck", state) { click(520f, 380f, PointerButton.Secondary) }
	}

	@Test
	fun listOptionsChangeTheLayout() {
		runBlocking { database.fillWithSamples() }
		settings.isLibraryGrid = true
		val state = WindowState(settings)
		assertTrue(state.isGrid)
		draw("list-options", state) { click(836f, 80f) }
		draw("list-options-small", state, isDark = false, width = 900, height = 600) { click(736f, 80f) }
		draw("list-options-deck", state) {
			click(836f, 80f)
			render(FRAME_COUNT * FRAME_NANOS / 2)
			click(560f, 280f)
		}
		assertEquals(false to false, state.isGrid to settings.isLibraryGrid)
		state.isGrid = true
		settings.historyListMode = ListMode.LIST
		draw("history-list", state)
		settings.historyListMode = ListMode.DETAILED_LIST
		draw("history-details", state)
	}

	@Test
	fun listLoadsMoreUntilItReachesTheChosenManga() {
		runBlocking { database.fillWithSamples(copies = 5) }
		val state = WindowState().apply { showInHistory(40L) }
		draw("history-long", state)
		assertEquals(40L, state.chosen[Section.HISTORY])
		state.showInHistory(16L)
		draw("history-long-moved", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals(17L, state.chosen[Section.HISTORY])
	}

	@Test
	fun nextMangaTakesThePlaceOfARemovedOne() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { chosen[Section.HISTORY] = FERRY }
		draw("history-removed", state) { runBlocking { database.getHistoryDao().delete(FERRY) } }
		assertEquals(FERRY + 1, state.chosen[Section.HISTORY])
	}

	@Test
	fun filtersNarrowTheHistory() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { isGrid = true }
		draw("history-filtered", state) { click(420f, 140f) }
		state.isGrid = false
		draw("history-filtered-deck", state) {
			state.isGrid = true
			click(420f, 140f)
			state.isGrid = false
		}
	}

	@Test
	fun feedAndUpdated() {
		runBlocking {
			database.fillWithSamples()
			database.fillWithUpdates()
		}
		val state = WindowState().apply { open(Section.FEED) }
		draw("feed", state) { click(400f, 635f) }
		assertEquals(6L, state.chosen[Section.FEED])
		draw("feed-light", state, isDark = false)
		draw("feed-small", WindowState().apply { open(Section.FEED) }, width = 760, height = 560)
		state.open(Section.UPDATED)
		draw("updated", state)
		assertTrue(state.goBack())
		assertEquals(Section.FEED, state.section)
	}

	@Test
	fun checkPutsNewChaptersIntoTheFeed() {
		draw("feed-empty", WindowState().apply { open(Section.FEED) })
		runBlocking {
			database.fillWithSamples()
			database.getTracksDao().upsert(TrackEntity(FERRY, 59L, 0, 1L, 1L, TrackEntity.RESULT_NONE, null))
			val feed = library.feedViewModel()
			feed.update()
			val found = withTimeout(10_000) {
				feed.content.first { list -> list.any { it is FeedItem } }.filterIsInstance<FeedItem>().single()
			}
			assertEquals(FERRY to 2, found.manga.id to found.count)
		}
	}

	@Test
	fun suggestionsAreFoundAndSayWhy() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { open(Section.SUGGESTIONS) }
		draw("suggestions-off", state)
		runBlocking {
			library.setAdded(mangaDex, true)
			val list = library.suggestionsViewModel()
			list.updateSuggestions()
			withTimeout(10_000) { list.content.first { rows -> rows.any { it is MangaListModel } } }
		}
		assertTrue(settings.isSuggestionsEnabled)
		draw("suggestions", state)
		draw("explore-menu", state.apply { open(Section.EXPLORE) }) { click(260f, 80f) }
	}

	@Test
	fun bookmarksOpenTheirPageAndCanBeRemoved() {
		val state = WindowState().apply { open(Section.BOOKMARKS) }
		draw("bookmarks-empty", state)
		runBlocking {
			database.fillWithSamples()
			database.fillWithBookmarks()
		}
		draw("bookmarks", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals("3/1001", state.chosenBookmark)
		draw("bookmarks-light", state, isDark = false)
		draw("bookmarks-small", state, width = 900, height = 600)
		draw("bookmarks-removed", state) { click(1364f, 777f) }
		assertEquals("3/1002", state.chosenBookmark)
		assertEquals(null, runBlocking { database.getBookmarksDao().find(1001L) })
		draw("bookmark-opened", state) { click(1150f, 777f) }
		val reader = checkNotNull(state.reader)
		assertEquals(44L to true, reader.chapter.id to reader.isIncognito)
		draw("reader-incognito", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals(43L, runBlocking { database.getHistoryDao().find(FERRY) }?.chapterId)
		assertTrue(runBlocking { database.getStatsDao().findAll(FERRY) }.isEmpty())
	}

	@Test
	fun favourites() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { open(Section.FAVOURITES) }
		draw("favourites", state)
		state.isGrid = true
		draw("favourites-menu", state) { click(326f, 80f) }
		state.showCategory(1L)
		draw("favourites-category", state)
	}

	@Test
	fun newLibraryIsEmptyAndListsTheSources() {
		val empty = draw("history-empty", WindowState())
		val sources = draw("sources", WindowState().apply { open(Section.EXPLORE) })
		assertNotEquals(empty.toList(), sources.toList())
	}

	@Test
	fun exploreShowsTheAddedSources() {
		runBlocking {
			database.fillWithSamples()
			for (source in library.sources.filter { it.name in setOf("MANGADEX", "WEEBCENTRAL", "MANGAPILL", "COMICK_FUN") }) {
				library.setAdded(source, true)
			}
		}
		val state = WindowState().apply {
			open(Section.EXPLORE)
			chosenSource = "MANGADEX"
		}
		draw("explore", state)
		draw("explore-small", state, width = 900, height = 600)
		state.addSources()
		draw("sources-add", state)
	}

	@Test
	fun sourceShowsItsManga() {
		val state = WindowState().apply { open(Section.EXPLORE) }
		state.openSource(SourceList(mangaDex, SampleSources()).apply { chosen = 102L })
		draw("source", state)
		state.query = "ferry"
		draw("source-search", state)
	}

	@Test
	fun sourceSaysWhyItFails() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { open(Section.EXPLORE) }
		state.openSource(SourceList(mangaDex, SampleSources(SocketTimeoutException())))
		draw("source-broken", state)
		state.openSource(SourceList(mangaDex, SampleSources(BrowserRequiredException())))
		draw("source-browser", state)
	}

	@Test
	fun statistics() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState().apply { openStatistics() }
		settings.isStatsEnabled = false
		draw("statistics-off", state)
		settings.isStatsEnabled = true
		draw("statistics-empty", state)
		runBlocking { database.fillWithReading() }
		draw("statistics", state)
		draw("statistics-light", state, isDark = false)
		draw("statistics-small", state, width = 900, height = 600)
		assertTrue(state.goBack())
		assertEquals(false, state.isStatisticsOpen)
	}

	@Test
	fun statisticsOpenFromTheRailAndLeadToTheManga() {
		runBlocking {
			database.fillWithSamples()
			database.fillWithReading()
		}
		val state = WindowState()
		draw("statistics-opened", state) { click(48f, 843f) }
		assertTrue(state.isStatisticsOpen)
		draw("statistics-left", state) { click(860f, 300f) }
		assertEquals(false, state.isStatisticsOpen)
		assertEquals(Section.HISTORY to FERRY, state.section to state.chosen[Section.HISTORY])
	}

	@Test
	fun readingIsCounted() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState()
		readFerry(state, page = 13)
		draw("reader-counted", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals(1, runBlocking { database.getStatsDao().findAll(FERRY) }.single().pages)
	}

	@Test
	fun readerKeepsThePlace() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState()
		val reader = readFerry(state, page = 13)
		draw("reader", state) { state.onKey(Key.DirectionRight, isCtrlPressed = false) }
		assertEquals(15..16, reader.shown)
		val saved = runBlocking { database.getHistoryDao().find(FERRY) }
		assertEquals(43L to 15, saved?.chapterId to saved?.page)
		assertEquals((42 + 17f / SampleSources.PAGE_COUNT) / 61, saved?.percent ?: 0f, 0.0001f)
		reader.isChapterListOpen = true
		draw("reader-chapters", state)
	}

	@Test
	fun readerStatesAndModes() {
		runBlocking { database.fillWithSamples() }
		val state = WindowState()
		readFerry(state, page = 13)
		draw("reader-page-error", state, sources = SampleSources(failingPage = 14))
		readFerry(state, page = 13)
		draw("reader-chapter-error", state, sources = SampleSources(SocketTimeoutException()))
		readFerry(state, page = 31).chooseMode(ReaderMode.STANDARD)
		draw("reader-end", state) { state.onKey(Key.PageDown, isCtrlPressed = false) }
		val strip = readFerry(state, page = 5).apply { chooseMode(ReaderMode.WEBTOON) }
		draw("reader-strip", state) { state.onKey(Key.PageDown, isCtrlPressed = false) }
		assertTrue("${strip.page}", strip.page > 5)
		assertEquals(ReaderMode.WEBTOON, runBlocking { library.readerMode(strip.manga) })
	}

	@Test
	fun mangaOfAWebsiteIsStoredWhenItIsRead() {
		val sources = SampleSources()
		val state = WindowState()
		val manga = runBlocking { sources.details(sources.list(mangaDex, 2, SortOrder.POPULARITY, "").first()) }
		state.read(ReaderState(manga, manga.chapters.orEmpty(), startChapterId = 1L, startPage = 0))
		draw("reader-first", state)
		runBlocking {
			assertEquals(listOf(manga.id), library.search(Section.HISTORY, "ferry").map { it.id })
			assertEquals(61, database.getChaptersDao().findAll(manga.id).size)
			library.setFavourite(manga, true)
			assertEquals(listOf(manga.id), library.search(Section.FAVOURITES, "minase").map { it.id })
			library.setFavourite(manga, false)
			assertTrue(library.search(Section.FAVOURITES, "ferry").isEmpty())
		}
	}

	private fun ImageComposeScene.click(x: Float, y: Float, button: PointerButton = PointerButton.Primary) {
		val pressed = PointerButtons(
			isPrimaryPressed = button == PointerButton.Primary,
			isSecondaryPressed = button == PointerButton.Secondary,
		)
		sendPointerEvent(PointerEventType.Move, Offset(x, y))
		sendPointerEvent(PointerEventType.Press, Offset(x, y), buttons = pressed, button = button)
		sendPointerEvent(PointerEventType.Release, Offset(x, y), buttons = PointerButtons(), button = button)
	}

	private val mangaDex
		get() = library.sources.first { it.name == "MANGADEX" }

	private fun readFerry(state: WindowState, page: Int): ReaderState = runBlocking {
		val manga = SampleSources().details(library.search(Section.HISTORY, "ferry").single().manga)
		ReaderState(manga, manga.chapters.orEmpty(), startChapterId = 43L, startPage = page).also(state::read)
	}

	private fun draw(
		name: String,
		state: WindowState,
		sources: Sources = SampleSources(),
		isDark: Boolean = true,
		width: Int = 1440,
		height: Int = 900,
		halfway: ImageComposeScene.() -> Unit = {},
	): ByteArray = runBlocking {
		val covers = ImageLoader(PlatformContext.INSTANCE)
		// Without a real dispatcher, reading a text blocks the thread that would deliver it
		val dispatcher = checkNotNull(coroutineContext[ContinuationInterceptor])
		val scene = ImageComposeScene(width, height, coroutineContext = dispatcher) {
			EngawaTheme(covers, isDark) {
				Box {
					WindowContent(library, sources, state)
					TitleBar(windowTitle(state), false, {}, {}, {}, dragArea = { modifier, content -> Box(modifier) { content() } })
				}
			}
		}
		try {
			var image: Image? = null
			repeat(FRAME_COUNT) { frame ->
				if (frame == FRAME_COUNT / 2) {
					scene.halfway()
				}
				image?.close()
				image = scene.render(frame * FRAME_NANOS)
				// The database and the covers answer from other threads
				delay(8)
			}
			val png = checkNotNull(image?.encodeToData(EncodedImageFormat.PNG)).bytes
			File("build/screens").apply { mkdirs() }.resolve("$name.png").writeBytes(png)
			assertTrue(png.isNotEmpty())
			png
		} finally {
			scene.close()
		}
	}

	private companion object {
		const val FERRY = 3L
	}
}
