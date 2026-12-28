package io.github.sanketdebnath.engawa.desktop

import androidx.compose.ui.input.key.Key
import io.github.sanketdebnath.engawa.desktop.ui.model
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcesCatalogViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

private const val ADD_CARD = "add"

class ExplorePagesTest : WindowTest() {

	private fun openExplore(chosen: String): WindowState {
		runBlocking {
			database.fillWithSamples()
			for (source in library.sources.filter { it.name in setOf("MANGADEX", "WEEBCENTRAL", "MANGAPILL", "COMICK_FUN") }) {
				library.setAdded(source, true)
			}
		}
		return WindowState(settings).apply {
			open(Section.EXPLORE)
			chosenSource = chosen
		}
	}

	@Test
	fun newLibraryLeadsToTheCatalogue() {
		val empty = draw("history-empty", WindowState())
		val state = WindowState().apply { open(Section.EXPLORE) }
		assertNotEquals(empty.toList(), draw("explore-empty", state).toList())
		assertEquals(ADD_CARD, state.chosenSource)
	}

	@Test
	fun addedSourcesAreADeckOrAGrid() {
		val state = openExplore("MANGADEX")
		draw("explore", state)
		draw("explore-light", state, isDark = false)
		draw("explore-small", state, width = 900, height = 600)
		state.isPaneOpen = true
		draw("explore-small-pane", state, width = 900, height = 600)
		state.isPaneOpen = false
		state.onKey(Key.G, isCtrlPressed = false)
		assertEquals(true to false, settings.isSourcesGridMode to settings.isLibraryGrid)
		draw("explore-grid", state)
		draw("explore-grid-small", state, width = 900, height = 600)
	}

	@Test
	fun gridChoosesFirstAndThenOpens() {
		val state = openExplore("MANGADEX").apply { isGrid = true }
		draw("explore-grid-click", state) { click(250f, 250f) }
		val chosen = state.chosenSource
		assertNotEquals("MANGADEX", chosen)
		assertEquals(null, state.page)
		draw("explore-grid-open", state) { click(250f, 250f) }
		assertEquals(chosen, (state.page as Page.Source).source.name)
	}

	@Test
	fun lastCardLeadsToTheCatalogueAndTheOrder() {
		val state = openExplore(ADD_CARD)
		draw("explore-add", state)
		val page = Page.Arrange()
		state.openPage(page)
		draw("arrange", state)
		draw("arrange-small", state, width = 900, height = 600)
		state.query = "dex"
		draw("arrange-search", state)
	}

	@Test
	fun catalogueIsSearchedAndNarrowedDown() {
		val state = openExplore(ADD_CARD)
		val page = Page.Catalogue()
		state.openPage(page)
		draw("catalogue", state)
		draw("catalogue-small", state, width = 900, height = 600)
		state.panel = Panel.CatalogueFilter(page.model(library))
		draw("catalogue-filter", state)
		state.panel = null
		state.query = "mangadex"
		draw("catalogue-search", state)
		state.query = "no source has this name"
		draw("catalogue-none", state)
	}

	@Test
	fun sourceIsLookedIntoBeforeItIsAdded() {
		val state = openExplore(ADD_CARD)
		val catalogue = Page.Catalogue()
		state.openPage(catalogue)
		val model = catalogue.model(library)
		val sites = runBlocking { withTimeout(10_000) { model.content.filterNotNull().first() } }.sections.flatMap { it.sites }
		val site = sites.first { site -> site.versions.size > 1 && site.versions.none { it.isAdded } }
		val version = site.versionFor("en")
		state.openPage(Page.LookInside(model, site, version))
		draw("look-inside", state)
		draw("look-inside-small", state, width = 900, height = 600)
		assertFalse(isAdded(model, version.source.name))
		model.setAdded(version.source, true)
		draw("look-inside-added", state)
		assertTrue(isAdded(model, version.source.name))
		web.failure = UnknownHostException()
		state.openPage(Page.LookInside(model, site, site.versions.first { it != version }))
		draw("look-inside-offline", state)
	}

	private fun isAdded(model: SourcesCatalogViewModel, name: String): Boolean = model.content.value?.sections.orEmpty()
		.flatMap { it.sites }.flatMap { it.versions }.first { it.source.name == name }.isAdded
}
