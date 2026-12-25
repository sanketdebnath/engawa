package io.github.sanketdebnath.engawa.details.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.details.ui.model.ChapterListItem
import org.koitharu.kotatsu.parsers.model.MangaChapter

class ChapterGroupsTest {

	private val chapters = listOf(chapter(1, isUnread = false), chapter(2, isUnread = false), chapter(3), chapter(4))

	@Test
	fun readChaptersFoldAwayAndComeBackNearestFirst() {
		val groups = chapters.toChapterGroups(isFinished = false)
		assertEquals(listOf(3L, 4L), groups.shown(isReadShown = false, isReversed = false).ids())
		assertEquals(listOf(3L, 4L, 2L, 1L), groups.shown(isReadShown = true, isReversed = false).ids())
	}

	@Test
	fun newestFirstKeepsTheNearestReadChapterOnTop() {
		val groups = chapters.asReversed().toChapterGroups(isFinished = false)
		assertEquals(listOf(4L, 3L, 2L, 1L), groups.shown(isReadShown = true, isReversed = true).ids())
	}

	@Test
	fun finishedMangaShowsEveryChapter() {
		val groups = chapters.toChapterGroups(isFinished = true)
		assertEquals(listOf(1L, 2L, 3L, 4L), groups.shown(isReadShown = false, isReversed = false).ids())
	}

	private fun List<ChapterListItem>.ids() = map { it.chapter.id }

	private fun chapter(id: Long, isUnread: Boolean = true) = ChapterListItem(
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
		flags = if (isUnread) ChapterListItem.FLAG_UNREAD else 0,
	)
}
