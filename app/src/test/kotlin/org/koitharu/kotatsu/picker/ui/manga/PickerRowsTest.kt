package org.koitharu.kotatsu.picker.ui.manga

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.core.model.UnknownMangaSource
import org.koitharu.kotatsu.list.ui.model.ListHeader
import org.koitharu.kotatsu.list.ui.model.MangaCompactListModel
import org.koitharu.kotatsu.parsers.model.Manga

class PickerRowsTest {

	@Test
	fun `a title is kept in every section and keys stay unique`() {
		val rows = listOf(ListHeader("History"), manga(1), manga(1), ListHeader("Later"), manga(1)).toPickerRows()
		assertEquals(listOf("header1", "1/1", "header2", "2/1"), rows.map { it.key })
	}

	private fun manga(id: Long) = MangaCompactListModel(
		manga = Manga(
			id = id,
			title = "Title $id",
			altTitles = emptySet(),
			url = "/$id",
			publicUrl = "https://example.org/$id",
			rating = 0f,
			contentRating = null,
			coverUrl = null,
			tags = emptySet(),
			state = null,
			authors = emptySet(),
			source = UnknownMangaSource,
		),
		override = null,
		subtitle = "",
		counter = 0,
	)
}
