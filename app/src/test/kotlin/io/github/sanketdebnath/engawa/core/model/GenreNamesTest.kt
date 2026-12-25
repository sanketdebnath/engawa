package io.github.sanketdebnath.engawa.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.parsers.model.MangaTag

class GenreNamesTest {

	@Test
	fun `a genre under two keys is listed once`() {
		val tags = setOf(
			MangaTag(title = "Comedy", key = "comedy", source = UnknownMangaSource),
			MangaTag(title = "Comedy", key = "/directory/comedy", source = UnknownMangaSource),
			MangaTag(title = "comedy ", key = "3", source = UnknownMangaSource),
			MangaTag(title = "Romance", key = "romance", source = UnknownMangaSource),
		)
		assertEquals(listOf("comedy", "romance"), tags.distinctByTitle().map { it.key })
	}
}
