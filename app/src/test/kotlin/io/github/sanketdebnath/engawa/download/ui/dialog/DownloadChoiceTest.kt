package io.github.sanketdebnath.engawa.download.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import org.koitharu.kotatsu.parsers.model.MangaChapter

class DownloadChoiceTest {

	@Test
	fun countsGrowAndEndWithTheMaximum() {
		assertEquals(emptyList<Int>(), chapterCounts(0))
		assertEquals(listOf(1), chapterCounts(1))
		assertEquals(listOf(1, 5), chapterCounts(5))
		assertEquals(listOf(1, 5, 10, 15, 20, 33), chapterCounts(33))
	}

	@Test
	fun barsShowWhereTheChosenChaptersAre() {
		val chapters = List(6) { chapter(it + 1L, "en") } + chapter(100, "fr")
		val chosen = ChosenChapters(chapters, setOf(3L, 4L))
		assertEquals(2, chosen.count)
		assertEquals("3" to "4", chosen.range)
		assertEquals(
			listOf(ChapterBar.BEFORE, ChapterBar.CHOSEN, ChapterBar.AFTER),
			chosen.toBars(maxBars = 3),
		)
	}

	@Test
	fun wholeMangaIsAllChosen() {
		val chosen = ChosenChapters(List(5) { chapter(it + 1L, null) }, ids = null)
		assertEquals(5, chosen.count)
		assertEquals(List(5) { ChapterBar.CHOSEN }, chosen.toBars(maxBars = 10))
	}

	@Test
	fun nothingChosenHasNoRange() {
		val chosen = ChosenChapters(listOf(chapter(1, null)), emptySet())
		assertNull(chosen.range)
		assertEquals(emptyList<ChapterBar>(), chosen.toBars(maxBars = 10))
	}

	@Test
	fun startsWithTheFirstChoiceThatYieldsChapters() {
		assertEquals(DownloadChoice.NEXT, defaultChoice(mapOf(DownloadChoice.NEXT to 5)))
		// The history chapter is gone, so nothing counts as unread
		assertEquals(
			DownloadChoice.FIRST,
			defaultChoice(mapOf(DownloadChoice.NEXT to 0, DownloadChoice.FIRST to 5)),
		)
		assertEquals(DownloadChoice.WHOLE, defaultChoice(emptyMap()))
	}

	private fun chapter(id: Long, branch: String?) = MangaChapter(
		id = id,
		title = null,
		number = id.toFloat(),
		volume = 0,
		url = "",
		scanlator = null,
		uploadDate = 0L,
		branch = branch,
		source = UnknownMangaSource,
	)
}
