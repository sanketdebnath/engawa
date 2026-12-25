package io.github.sanketdebnath.engawa.details.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter

class ChapterRepeatsTest {

	@Test
	fun chapterListedTwiceComesUpOnce() {
		val manga = Manga(
			id = 1,
			title = "Title",
			altTitles = emptySet(),
			url = "/1",
			publicUrl = "https://example.org/1",
			rating = 0f,
			contentRating = null,
			coverUrl = null,
			tags = emptySet(),
			state = null,
			authors = emptySet(),
			source = UnknownMangaSource,
			chapters = listOf(chapter(1), chapter(2), chapter(1)),
		)
		val chapters = MangaDetails(manga).mapChapters(
			currentChapterId = 0,
			newCount = 0,
			branch = null,
			bookmarks = emptyList(),
			isGrid = false,
			isDownloadedOnly = false,
		)
		assertEquals(listOf(1L, 2L), chapters.map { it.chapter.id })
	}

	private fun chapter(id: Long) = MangaChapter(
		id = id,
		title = null,
		number = id.toFloat(),
		volume = 0,
		url = "",
		scanlator = null,
		uploadDate = 0L,
		branch = null,
		source = UnknownMangaSource,
	)
}
