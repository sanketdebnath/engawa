package io.github.sanketdebnath.engawa.filter.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.filter.ui.sheet.yearOrUnknown
import io.github.sanketdebnath.engawa.filter.ui.tags.TagTitleComparator
import io.github.sanketdebnath.engawa.filter.ui.tags.mergeTags
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.YEAR_UNKNOWN

class GenreChoiceTest {

	@Test
	fun `taps go through every choice the source supports`() {
		assertEquals(GenreChoice.INCLUDED, GenreChoice.ANY.next(canExclude = true))
		assertEquals(GenreChoice.EXCLUDED, GenreChoice.INCLUDED.next(canExclude = true))
		assertEquals(GenreChoice.ANY, GenreChoice.EXCLUDED.next(canExclude = true))
		assertEquals(GenreChoice.ANY, GenreChoice.INCLUDED.next(canExclude = false))
	}

	@Test
	fun `choice is read from the filter`() {
		val filter = MangaListFilter(tags = setOf(tag("Drama")), tagsExclude = setOf(tag("Horror")))
		assertEquals(GenreChoice.INCLUDED, filter.choiceOf(tag("Drama")))
		assertEquals(GenreChoice.EXCLUDED, filter.choiceOf(tag("Horror")))
		assertEquals(GenreChoice.ANY, filter.choiceOf(tag("Food")))
	}

	@Test
	fun `genres are sorted and the one from the source wins`() {
		val fromSource = tag("Drama")
		val merged = mergeTags(
			available = listOf(tag("Food"), fromSource),
			cached = listOf(tag("Drama", key = "old"), tag("Action")),
			comparator = TagTitleComparator(null),
		)
		assertEquals(listOf(tag("Action"), fromSource, tag("Food")), merged)
	}

	@Test
	fun `open end of a year slider means any year`() {
		assertEquals(YEAR_UNKNOWN, yearOrUnknown(1900, openEnd = 1900))
		assertEquals(2008, yearOrUnknown(2008, openEnd = 1900))
	}

	private fun tag(title: String, key: String = title) = MangaTag(title = title, key = key, source = UnknownMangaSource)
}
