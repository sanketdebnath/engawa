package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.alternatives.ui.AlternativesViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.UnknownHostException

class MovePageTest : WindowTest() {

	private fun openMove(): WindowState {
		val own = runBlocking {
			database.fillWithSamples()
			for (source in library.sources.filter { it.name in setOf("WEEBCENTRAL", "MANGAPILL", "COMICK_FUN") }) {
				library.setAdded(source, true)
			}
			mangaOf("MANGADEX").copy(id = FERRY)
		}
		return WindowState(settings).apply {
			openPage(Page.Details(own))
			openPage(Page.Move(own))
		}
	}

	private suspend fun mangaOf(source: String) =
		web.repository(library.sources.first { it.name == source }).getList(0, null, null)[FERRY.toInt() - 1]

	@Test
	fun otherSourcesAreOffered() {
		val state = openMove()
		val found = draw("move", state)
		draw("move-light", state, isDark = false)
		draw("move-small", state, width = 900, height = 600)
		assertNotEquals(found.toList(), draw("move-dialog", state) { click(908f, 345f) }.toList())
		val manga = (state.page as Page.Move).manga
		web.failure = UnknownHostException()
		state.closePage()
		state.openPage(Page.Move(manga))
		draw("move-none", state)
	}

	@Test
	fun movedMangaKeepsItsPlaceAndReplacesTheOldPage() {
		val state = openMove()
		val target = runBlocking { mangaOf("WEEBCENTRAL") }
		draw("move-done", state) {
			((state.page as Page.Move).models["move"] as AlternativesViewModel).migrate(target)
		}
		assertEquals(target.id, (state.page as Page.Details).manga.id)
		state.goBack()
		assertNull(state.page)
		runBlocking {
			assertNull(database.getHistoryDao().find(FERRY))
			assertEquals(13, database.getHistoryDao().find(target.id)?.page)
		}
	}
}
