package io.github.sanketdebnath.engawa.search.ui.multi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.list.ui.model.MangaCompactListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.history
import org.jetbrains.compose.resources.StringResource

class MergedMangaTest {

	@Test
	fun `same title from different sources is one manga`() {
		val merged = mergeSameManga(
			listOf(
				manga(1, "The Last Ferry to Oki", "a", "Haru Minase"),
				manga(2, "Low Tide", "a"),
				manga(3, "the last ferry – to Oki", "b", "HARU MINASE"),
			),
		)
		assertEquals(listOf(listOf(1L, 3L), listOf(2L)), merged.ids())
	}

	@Test
	fun `different authors are never merged, even through a version without one`() {
		val versions = listOf(manga(1, "Home", "a", "X"), manga(2, "Home", "b"), manga(3, "Home", "c", "Y"))
		for (order in listOf(listOf(0, 1, 2), listOf(1, 0, 2), listOf(1, 2, 0), listOf(2, 1, 0), listOf(0, 2, 1))) {
			val merged = mergeSameManga(order.map { versions[it] })
			assertEquals(3, merged.sumOf { it.versions.size })
			assertTrue(merged.none { group -> group.versions.map { it.id }.containsAll(listOf(1L, 3L)) })
		}
	}

	@Test
	fun `one shared author is enough`() {
		val merged = mergeSameManga(listOf(manga(1, "Home", "a", "X", "Y"), manga(2, "Home", "b", "Y")))
		assertEquals(listOf(listOf(1L, 2L)), merged.ids())
	}

	@Test
	fun `one source keeps its manga apart`() {
		val merged = mergeSameManga(listOf(manga(1, "Home", "a"), manga(2, "Home", "a"), manga(3, "Home", "b")))
		assertEquals(listOf(listOf(1L, 3L), listOf(2L)), merged.ids())
	}

	@Test
	fun `repeated ids are dropped`() {
		assertEquals(listOf(listOf(1L)), mergeSameManga(listOf(manga(1, "Home", "a"), manga(1, "Home", "a"))).ids())
	}

	@Test
	fun `titles that differ in meaningful marks stay apart`() {
		val titles = listOf("K-On!", "K-On!!", "かき", "がき", "...", "???", "…")
		val merged = mergeSameManga(titles.mapIndexed { index, title -> manga(index.toLong(), title, "source$index") })
		assertEquals(titles.size, merged.size)
	}

	@Test
	fun `best match is the closest title that contains the query`() {
		val merged = mergeSameManga(
			listOf(manga(1, "Fern", "a"), manga(2, "The Last Ferry to Oki", "a"), manga(3, "Ferry Girl", "a")),
		)
		assertEquals(3L, merged.findBestMatch("ferry")?.id)
		assertNull(merged.findBestMatch("umbrella"))
		assertNull(merged.findBestMatch(" - "))
	}

	@Test
	fun `every manga is arranged once`() {
		val history = result("", listOf(manga(1, "Ferry", "a")), titleRes = Res.string.history)
		val first = result("a",listOf(manga(1, "Ferry", "a"), manga(2, "Ferry Girl", "a")))
		val second = result("b",listOf(manga(3, "Ferry", "b")))
		val silent = result("c",emptyList(), IllegalStateException())
		val state = arrangeResults(listOf(history, first, second, silent), "ferry", SearchKind.SIMPLE)
		assertEquals(listOf(1L, 3L), state.best?.versions?.map { it.id })
		val groupedIds = state.groups.map { group -> group.manga.map { it.id } }
		assertEquals(listOf(emptyList(), listOf(2L), emptyList()), groupedIds)
		assertEquals(listOf(silent), state.failed)
		assertEquals(listOf(1L, 2L), state.manga.map { it.id })
	}

	private fun List<MergedManga>.ids() = map { merged -> merged.versions.map { it.id } }

	private fun result(
		source: String,
		list: List<MangaListModel>,
		error: Throwable? = null,
		titleRes: StringResource? = null,
	) = SourceResult(titleRes, TestSource(source), null, null, list, error)

	private fun manga(id: Long, title: String, source: String, vararg authors: String) = MangaCompactListModel(
		manga = Manga(
			id = id,
			title = title,
			altTitles = emptySet(),
			url = "/$id",
			publicUrl = "https://example.org/$id",
			rating = 0f,
			contentRating = null,
			coverUrl = null,
			tags = emptySet(),
			state = null,
			authors = authors.toSet(),
			source = TestSource(source),
		),
		override = null,
		subtitle = "",
		counter = 0,
	)

	private data class TestSource(override val name: String) : MangaSource
}
