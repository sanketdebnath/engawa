package io.github.sanketdebnath.engawa.core

import org.junit.Assert.assertEquals
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.core.parser.withNumbersFromTitles
import org.koitharu.kotatsu.parsers.model.MangaChapter

class ChapterNumbersTest {

	@Test
	fun `a counted list takes the numbers of its titles`() {
		assertEquals(listOf(63f, 64f, 64.5f), numbers("Chapter 63", "Ch. 64: Rain", "chapter 64.5"))
	}

	@Test
	fun `a list with a title that has no number is left alone`() {
		assertEquals(listOf(1f, 2f), numbers("Chapter 63", "Epilogue"))
	}

	@Test
	fun `numbers that start again are left alone`() {
		assertEquals(listOf(1f, 2f, 3f), numbers("Chapter 1", "Chapter 2", "Chapter 1"))
	}

	@Test
	fun `a source that knows its numbers is left alone`() {
		val chapters = listOf(chapter(0, 10f, "Chapter 63"))
		assertEquals(chapters, chapters.withNumbersFromTitles())
	}

	private fun numbers(vararg titles: String) = titles
		.mapIndexed { index, title -> chapter(index, index + 1f, title) }
		.withNumbersFromTitles()
		.map { it.number }

	private fun chapter(id: Int, number: Float, title: String) = MangaChapter(
		id = id.toLong(),
		title = title,
		number = number,
		volume = 0,
		url = "",
		scanlator = null,
		uploadDate = 0,
		branch = null,
		source = UnknownMangaSource,
	)
}
