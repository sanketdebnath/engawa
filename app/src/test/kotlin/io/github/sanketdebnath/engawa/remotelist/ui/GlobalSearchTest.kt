package io.github.sanketdebnath.engawa.remotelist.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.search.domain.SearchKind

class GlobalSearchTest {

	private val drama = MangaTag(title = "Drama", key = "drama", source = UnknownMangaSource)
	private val food = MangaTag(title = "Food", key = "food", source = UnknownMangaSource)

	@Test
	fun `one thing can be looked for everywhere`() {
		assertEquals("cat" to SearchKind.SIMPLE, MangaListFilter(query = "cat").globalSearch())
		assertEquals("Someone" to SearchKind.AUTHOR, MangaListFilter(author = "Someone").globalSearch())
		assertEquals("Drama" to SearchKind.TAG, MangaListFilter(tags = setOf(drama)).globalSearch())
	}

	@Test
	fun `nothing or several things cannot`() {
		assertNull(MangaListFilter.EMPTY.globalSearch())
		assertNull(MangaListFilter(tags = setOf(drama, food)).globalSearch())
		assertNull(MangaListFilter(query = "cat", tags = setOf(drama)).globalSearch())
	}
}
