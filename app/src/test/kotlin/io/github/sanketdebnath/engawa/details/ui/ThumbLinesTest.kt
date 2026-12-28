package io.github.sanketdebnath.engawa.details.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PageThumbnail
import io.github.sanketdebnath.engawa.details.ui.pager.pages.ThumbRow
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbLines
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

class ThumbLinesTest {

	@Test
	fun eachChapterStartsALineOfItsOwn() {
		val rows = listOf(header("a"), page(1), page(2), page(3), header("b"), page(4), page(5))
		val lines = rows.toThumbLines(columns = 2).map { line -> line.map { it.key } }
		assertEquals(listOf(listOf("a"), listOf("1", "2"), listOf("3"), listOf("b"), listOf("4", "5")), lines)
	}

	@Test
	fun pagesWithoutAHeaderFillTheLines() {
		assertEquals(listOf(2, 1), listOf(page(1), page(2), page(3)).toThumbLines(columns = 2).map { it.size })
		assertEquals(emptyList<List<ThumbRow>>(), emptyList<ThumbRow>().toThumbLines(columns = 2))
	}

	private fun header(key: String) = ThumbRow.Header(key, ListHeader(key))

	private fun page(index: Int) = ThumbRow.Page(
		key = index.toString(),
		thumbnail = PageThumbnail(
			isCurrent = false,
			page = ReaderPage(
				id = index.toLong(),
				url = "",
				preview = null,
				chapterId = 1L,
				index = index,
				source = UnknownMangaSource,
			),
		),
	)
}
