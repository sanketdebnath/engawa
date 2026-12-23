package org.koitharu.kotatsu.details.ui.pager

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.core.model.UnknownMangaSource
import org.koitharu.kotatsu.details.ui.model.ChapterListItem
import org.koitharu.kotatsu.details.ui.pager.chapters.toChapterSheetRows
import org.koitharu.kotatsu.details.ui.toLines
import org.koitharu.kotatsu.list.ui.model.ListHeader
import org.koitharu.kotatsu.parsers.model.MangaChapter

class ChapterListTest {

	@Test
	fun gridLinesEndAtVolumeHeaders() {
		val rows = listOf(chapter(1), chapter(2), chapter(3), ListHeader("Volume 2"), chapter(4)).toChapterSheetRows()
		assertEquals(listOf(2, 1, 1, 1), rows.toLines(columns = 2).map { it.size })
		assertEquals(5, rows.toLines(columns = 1).size)
	}

	@Test
	fun swipeTowardsTheStartOpensTheNextTab() {
		assertEquals(1, swipeStep(-100f, threshold = 50f, isRtl = false))
		assertEquals(-1, swipeStep(-100f, threshold = 50f, isRtl = true))
		assertEquals(0, swipeStep(20f, threshold = 50f, isRtl = false))
	}

	private fun chapter(id: Long) = ChapterListItem(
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
		flags = 0,
	)
}
