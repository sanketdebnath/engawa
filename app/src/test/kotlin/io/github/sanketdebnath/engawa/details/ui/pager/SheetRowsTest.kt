package io.github.sanketdebnath.engawa.details.ui.pager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.ChapterSheetRow
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.actionsFor
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.selectRange
import io.github.sanketdebnath.engawa.details.ui.pager.chapters.toChapterSheetRows
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PageThumbnail
import io.github.sanketdebnath.engawa.details.ui.pager.pages.toThumbRows
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import org.koitharu.kotatsu.parsers.model.MangaChapter
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

class SheetRowsTest {

	private val chapters = listOf(chapter(1, isDownloaded = true), chapter(2), chapter(3), chapter(4))

	@Test
	fun chaptersAreGroupedBetweenHeadersWithoutRepeats() {
		val list = listOf<ListModel>(ListHeader("1")) + chapters.take(2) + ListHeader("2") + chapters.drop(1)
		val rows = list.toChapterSheetRows()
		val groups = rows.filterIsInstance<ChapterSheetRow.Chapter>().map { it.index to it.groupSize }
		assertEquals(listOf(0 to 2, 1 to 2, 0 to 2, 1 to 2), groups)
		assertEquals(rows.size, rows.distinctBy { it.key }.size)
	}

	@Test
	fun mixedSelectionCanNeitherBeDownloadedNorDeleted() {
		val actions = chapters.actionsFor(setOf(1L, 2L))
		assertFalse(actions.canDownload)
		assertFalse(actions.canDelete)
		assertFalse(actions.canSelectRange)
		assertTrue(chapters.actionsFor(setOf(1L)).canDelete)
		assertTrue(chapters.actionsFor(setOf(2L)).canMarkCurrent)
	}

	@Test
	fun rangeFillsTheGapsAndKeepsHiddenChapters() {
		assertTrue(chapters.actionsFor(setOf(1L, 4L)).canSelectRange)
		assertEquals(setOf(1L, 2L, 3L, 4L, 99L), chapters.selectRange(setOf(1L, 4L, 99L)))
	}

	@Test
	fun pagesKeepTheirKeysWhenEarlierOnesAreLoaded() {
		val later = listOf<ListModel>(ListHeader("b"), page(2, 0), page(2, 1), page(2, 1))
		val keys = later.toThumbRows().map { it.key }
		assertEquals(3, keys.size)
		val all = (listOf<ListModel>(ListHeader("a"), page(1, 0)) + later).toThumbRows().map { it.key }
		assertEquals(keys, all.takeLast(3))
	}

	private fun page(chapterId: Long, index: Int) = PageThumbnail(
		isCurrent = false,
		page = ReaderPage(
			id = index.toLong(),
			url = "",
			preview = null,
			chapterId = chapterId,
			index = index,
			source = UnknownMangaSource,
		),
	)

	private fun chapter(id: Long, isDownloaded: Boolean = false) = ChapterListItem(
		chapter = MangaChapter(
			id = id,
			title = null,
			number = id.toFloat(),
			volume = 0,
			url = "",
			scanlator = null,
			uploadDate = 0L,
			branch = null,
			source = UnknownMangaSource,
		),
		flags = if (isDownloaded) ChapterListItem.FLAG_DOWNLOADED else 0,
	)
}
