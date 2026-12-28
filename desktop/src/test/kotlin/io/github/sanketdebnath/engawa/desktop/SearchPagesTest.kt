package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPagesTest : WindowTest() {

	private fun openSearch(query: String = "", kind: SearchKind = SearchKind.SIMPLE): WindowState {
		runBlocking {
			database.fillWithSamples()
			for (source in library.sources.filter { it.name in setOf("MANGADEX", "WEEBCENTRAL", "MANGAPILL", "COMICK_FUN") }) {
				library.setAdded(source, true)
			}
		}
		return WindowState(settings).apply {
			open(Section.EXPLORE)
			openPage(Page.Search(query, kind))
		}
	}

	private val WindowState.search: Page.Search
		get() = page as Page.Search

	@Test
	fun recentSearchesStandBesideTheGenres() {
		val state = openSearch("lantern")
		draw("search-lantern", state)
		state.search.ask("Haru Minase", SearchKind.AUTHOR)
		draw("search-author", state)
		state.search.query = ""
		var isFocused = false
		draw("search-start", state) { isFocused = state.isSearchFocused }
		assertTrue("The field has the keyboard at once", isFocused)
		draw("search-start-light", state, isDark = false)
		draw("search-start-small", state, width = 900, height = 600)
	}

	@Test
	fun typingShowsTheOwnMangaFirst() {
		val state = openSearch()
		state.search.query = "la"
		draw("search-typed", state)
		assertNull(state.search.question)
		draw("search-typed-small", state, width = 900, height = 600)
		state.search.query = "umbrella"
		draw("search-typed-none", state)
	}

	@Test
	fun everySourceAnswersInOneOverview() {
		web.silentSource = "MANGAPILL"
		val state = openSearch("la")
		val overview = draw("search-results", state)
		draw("search-results-light", state, isDark = false)
		draw("search-results-small", state, width = 900, height = 600)
		state.isPaneOpen = true
		draw("search-results-small-pane", state, width = 900, height = 600)
		state.isPaneOpen = true
		state.goBack()
		assertEquals("la" to SearchKind.SIMPLE, state.search.question)
		state.onKey(Key.G, isCtrlPressed = false)
		assertNotEquals(overview.toList(), draw("search-deck", state).toList())
		state.onKey(Key.DirectionRight, isCtrlPressed = false)
		assertEquals("The library keeps its own layout", false, settings.isLibraryGrid)
	}

	@Test
	fun escapeClearsTheSearchAndThenLeavesIt() {
		val state = openSearch("ferry")
		state.goBack()
		assertEquals("", state.query)
		state.goBack()
		assertNull(state.page)
	}

	@Test
	fun librarySearchLeadsToAllSources() {
		val state = openSearch()
		state.open(Section.HISTORY)
		state.query = "st"
		draw("history-found", state)
		state.query = "umbrella"
		draw("history-none", state)
		state.openPage(Page.Search("umbrella"))
		draw("search-none", state)
	}

	@Test
	fun exploreFieldOpensTheSearch() {
		val state = openSearch()
		state.closePage()
		draw("explore-search", state) { state.searchRequests.tryEmit(Unit) }
		assertTrue(state.page is Page.Search)
	}
}
