package io.github.sanketdebnath.engawa.tracker.work

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import org.koitharu.kotatsu.parsers.model.MangaChapter

class CaughtUpTest {

	private val chapters = (1L..10L).map { chapter(it, "en") } + (11L..14L).map { chapter(it, "fr") }

	@Test
	fun onlyNewChaptersAreLeft() {
		assertTrue(isCaughtUp(chapters, currentId = 8, newCount = 2))
		assertTrue(isCaughtUp(chapters, currentId = 10, newCount = 0))
	}

	@Test
	fun readerFurtherBackKeepsThePlace() {
		assertFalse(isCaughtUp(chapters, currentId = 7, newCount = 2))
		assertFalse(isCaughtUp(chapters, currentId = 99, newCount = 2))
	}

	@Test
	fun otherTranslationsDoNotCount() {
		assertTrue(isCaughtUp(chapters, currentId = 13, newCount = 1))
		assertFalse(isCaughtUp(chapters, currentId = 11, newCount = 1))
	}

	private fun chapter(id: Long, branch: String) = MangaChapter(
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
