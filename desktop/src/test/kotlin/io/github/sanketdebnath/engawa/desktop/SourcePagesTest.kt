package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.desktop.network.BrowserRequiredException
import io.github.sanketdebnath.engawa.desktop.ui.viewModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListViewModel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.SortOrder
import java.io.File
import java.net.SocketTimeoutException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class SourcePagesTest : WindowTest() {

	private val mangaDex
		get() = library.sources.first { it.name == "MANGADEX" }

	private val Page.Source.list: RemoteListViewModel
		get() = models.viewModel("list") { error("The screen was never drawn") }

	private fun open(page: Page) = WindowState().apply {
		open(Section.EXPLORE)
		openPage(page)
	}

	@Test
	fun sourceShowsItsManga() {
		val page = Page.Source(mangaDex).apply { chosen = 102L }
		val state = open(page)
		draw("source", state)
		draw("source-menu", state) { click(345f, 80f) }
		state.query = "ferry"
		draw("source-search", state)
		assertEquals("ferry", page.list.filterCoordinator.query.value)
	}

	@Test
	fun sourceSaysWhyItFails() {
		runBlocking { database.fillWithSamples() }
		web.failure = SocketTimeoutException()
		draw("source-broken", open(Page.Source(mangaDex)))
		web.failure = BrowserRequiredException()
		draw("source-browser", open(Page.Source(mangaDex)))
	}

	@Test
	fun filterNarrowsTheListDown() {
		runBlocking { database.fillWithSamples() }
		val drama = MangaTag("Drama", "Drama", mangaDex)
		val page = Page.Source(mangaDex, MangaListFilter(tags = setOf(drama)))
		val state = open(page).apply { isGrid = true }
		draw("source-filtered", state)
		val filter = page.list.filterCoordinator
		assertEquals(setOf(drama), filter.snapshot().listFilter.tags)
		filter.setSortOrder(SortOrder.NEWEST)
		state.panel = Panel.Filter(filter)
		draw("filter", state)
		draw("filter-small", state, width = 900, height = 600)
		filter.saveCurrentFilter("Quiet ones")
		draw("filter-saved", state)
		assertEquals(listOf("Quiet ones"), filter.savedFilters.value.availableItems.map { it.name })
		state.openPage(Page.Genres(filter))
		draw("genres", state)
		state.query = "sci"
		draw("genres-search", state)
		state.closePage()
		assertEquals(page, state.page)
	}

	@Test
	fun savedMangaIsListedAndDeleted() {
		val state = WindowState().apply { open(Section.ON_DEVICE) }
		draw("on-device-empty", state)
		val file = File(folder.root, "manga/Low Tide.cbz")
		file.parentFile.mkdirs()
		ZipOutputStream(file.outputStream()).use { zip ->
			zip.putNextEntry(ZipEntry("001.png"))
			zip.write(byteArrayOf(1))
		}
		draw("on-device", state)
		assertTrue(file.exists())
		runBlocking {
			val list = library.discovery.onDeviceViewModel()
			val saved = withTimeout(10_000) {
				list.content.mapNotNull { rows -> rows.firstNotNullOfOrNull { it as? MangaListModel } }.first()
			}
			list.delete(setOf(saved.id))
			withTimeout(10_000) { list.onMangaRemoved.filterNotNull().first() }
		}
		assertFalse(file.exists())
	}
}
