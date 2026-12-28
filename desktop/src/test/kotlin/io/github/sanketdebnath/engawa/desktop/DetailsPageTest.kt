package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerButton
import io.github.sanketdebnath.engawa.core.model.appUrl
import io.github.sanketdebnath.engawa.desktop.ui.viewModel
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.net.URI
import java.net.URLDecoder

class DetailsPageTest : WindowTest() {

	private val state = WindowState()

	@Before
	fun fill() = runBlocking {
		database.fillWithSamples()
		database.fillWithBookmarks()
	}

	@Test
	fun chaptersOpenTheReader() {
		val page = openFerry()
		draw("details-chapters", state)
		draw("details-chapters-light", state, isDark = false)
		draw("details-chapters-small", state, width = 900, height = 600)
		page.isReadShown = true
		draw("details-chapters-read", state)
		draw("details-chapter-menu", state) { click(760f, 560f, PointerButton.Secondary) }
		draw("details-chapter-opened", state) { click(760f, 500f) }
		assertEquals(44L, state.reader?.chapter?.id)
		assertTrue(state.goBack())
		assertNull(state.reader)
		assertEquals(page, state.page)
	}

	@Test
	fun mainButtonGoesOnWhereTheReaderStopped() {
		openFerry()
		draw("details-continued", state) { click(300f, 632f) }
		val reader = checkNotNull(state.reader)
		assertEquals(43L to 13, reader.chapter.id to reader.page)
	}

	@Test
	fun pagesOpenTheReader() {
		openFerry().tab = DetailsTab.PAGES
		draw("details-pages", state)
		draw("details-page-opened", state) { click(740f, 560f) }
		val reader = checkNotNull(state.reader)
		assertEquals(43L to 1, reader.chapter.id to reader.page)
	}

	@Test
	fun bookmarksOpenTheReaderIncognito() {
		openFerry().tab = DetailsTab.BOOKMARKS
		draw("details-bookmarks", state)
		draw("details-bookmark-opened", state) { click(600f, 560f) }
		assertEquals(true, state.reader?.isIncognito)
	}

	@Test
	fun relatedMangaOpenTheirOwnPage() {
		val first = openFerry().apply { tab = DetailsTab.RELATED }
		draw("details-related", state)
		draw("details-related-opened", state) { click(600f, 560f) }
		assertEquals("Paper Lantern District", (state.page as Page.Details).manga.title)
		assertTrue(state.goBack())
		assertEquals(first, state.page)
		state.openPage(Page.Related(first.manga))
		draw("related", state)
		state.isGrid = true
		draw("related-grid", state)
		assertTrue(state.goBack())
		assertEquals(first, state.page)
	}

	@Test
	fun searchFindsAChapterAndEscapeClosesIt() {
		val page = openFerry()
		draw("details-search", state) {
			assertTrue(state.onKey(Key.F, isCtrlPressed = true))
			page.chapterQuery = "keeper"
		}
		assertTrue(state.goBack())
		assertNull(page.chapterQuery)
		assertEquals(page, state.page)
		assertFalse(state.onKey(Key.G, isCtrlPressed = false))
		assertTrue(state.goBack())
		assertNull(state.page)
	}

	@Test
	fun menuOffersTheRest() {
		openFerry()
		draw("details-menu", state) { click(385f, 706f) }
	}

	@Test
	fun genreLeadsToMoreOfItOnTheWebsite() {
		val page = openFerry()
		draw("details-genre", state) { click(550f, 212f) }
		val genre = page.manga.tags.single()
		assertEquals(Panel.Genre(genre), state.panel)
		draw("details-genre-website", state) { click(1190f, 336f) }
		assertNull(state.panel)
		assertEquals(genre.title, state.source?.filterName)
		assertTrue(state.source?.items.orEmpty().let { list -> list.isNotEmpty() && list.all { genre in it.tags } })
	}

	@Test
	fun panelsLieOverTheDetails() {
		runBlocking { database.fillWithReading() }
		val page = openFerry()
		state.panel = Panel.Author(page.manga.authors.first(), page.manga.source)
		draw("details-author", state)
		state.panel = Panel.Share(page.manga)
		draw("details-share", state)
		draw("details-share-small", state, isDark = false, width = 900, height = 600)
		state.panel = Panel.MangaStats(page.manga)
		draw("details-statistics", state)
		assertTrue(state.page === page)
	}

	@Test
	fun coverFillsTheWindow() {
		val page = openFerry()
		draw("details-cover-opened", state) { click(300f, 300f) }
		assertTrue(state.page is Page.Cover)
		draw("cover", state)
		assertTrue(state.goBack())
		assertEquals(page, state.page)
	}

	@Test
	fun mangaGetsANameAndAPageAsItsCover() {
		val page = openFerry()
		draw("details-loaded", state)
		val details = page.models.viewModel<DetailsViewModel>("details") { error("The page has not made it") }
		val original = checkNotNull(details.mangaDetails.value).withoutOverride()
		val edit = Page.Edit(details, original).also(state::openPage)
		draw("edit", state)
		draw("edit-light-small", state, isDark = false, width = 900, height = 600)
		draw("edit-pick", state) { click(890f, 212f) }
		assertTrue(state.page is Page.PickPage)
		draw("pick-page", state)
		draw("pick-page-chosen", state) { click(440f, 400f) }
		assertEquals(edit, state.page)
		edit.name = "The night boat"
		draw("edit-changed", state)
		draw("edit-saved", state) { click(692f, 570f) }
		assertEquals(page, state.page)
		draw("details-edited", state)
		val changed = checkNotNull(details.mangaDetails.value)
		assertEquals("The night boat", changed.toManga().title)
		assertEquals(original.title, changed.withoutOverride().title)
		assertEquals(File(folder.root, "covers"), File(changed.coverUrl!!).parentFile)
	}

	@Test
	fun linkForTheAppKeepsEverySign() {
		val manga = openFerry().manga.copy(title = "Ferry & Oki + 1", url = "/title/3?a=b#c")
		val query = URI(manga.appUrl).rawQuery.split('&').associate { part ->
			part.substringBefore('=') to URLDecoder.decode(part.substringAfter('='), Charsets.UTF_8)
		}
		assertEquals(mapOf("source" to manga.source.name, "name" to manga.title, "url" to manga.url), query)
	}

	private fun openFerry(): Page.Details {
		val manga = runBlocking { library.search(Section.HISTORY, "ferry").single().manga }
		return Page.Details(manga).also(state::openPage)
	}
}
