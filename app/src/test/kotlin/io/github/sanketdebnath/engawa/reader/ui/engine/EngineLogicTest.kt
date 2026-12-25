package io.github.sanketdebnath.engawa.reader.ui.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.ZoomMode
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.reader.ui.pager.ReaderPage

class EngineLogicTest {

	@Test
	fun `every chapter ends with a card that shares its position with the last page`() {
		val spreads = (chapter(1, 2) + chapter(2, 1)).toSpreads(isDouble = false)

		assertEquals(listOf("1:0", "1:1", "end:1", "2:0", "end:2"), spreads.map { it.key })
		assertEquals(1, spreads.indexOfPage(1))
		assertEquals(3, spreads.indexOfPage(2))
	}

	@Test
	fun `pairs stay the same when an odd chapter is loaded before them`() {
		val alone = chapter(2, 4).toSpreads(isDouble = true).map { it.key }
		val together = (chapter(1, 3) + chapter(2, 4)).toSpreads(isDouble = true)

		assertEquals(alone, together.map { it.key }.takeLast(alone.size))
		assertEquals(listOf(2, 1, 1, 2, 2, 2), together.map { it.pages.size })
		assertEquals(4, together.indexOfPage(6))
	}

	@Test
	fun `keys are unique even if a chapter repeats a page`() {
		val pages = listOf(page(1, 0, id = 7), page(1, 1, id = 7))

		assertEquals(3, pages.toSpreads(isDouble = false).distinctBy { it.key }.size)
	}

	@Test
	fun `an image that fits leaves the drag to the pager`() {
		val axis = PageAxis(imageSize = 1000f, visibleSize = 1000f, center = 500f)

		assertFalse(axis.canMove(10f))
		assertFalse(axis.canMove(-10f))
	}

	@Test
	fun `a zoomed image moves until its edge`() {
		val atStart = PageAxis(imageSize = 1000f, visibleSize = 400f, center = 200f)

		assertFalse(atStart.canMove(10f))
		assertTrue(atStart.canMove(-10f))
		assertEquals(800f, atStart.clamp(5000f), 0f)
	}

	@Test
	fun `reading right to left starts at the right edge`() {
		val placement = placePage(1000, 2000, 3000, 2000, ZoomMode.FIT_HEIGHT, startsRight = true, isHalf = false)

		assertEquals(1f, placement.scale, 0f)
		assertEquals(3000f, placement.centerX, 0f)
	}

	@Test
	fun `half of a spread always shows the whole page`() {
		val placement = placePage(500, 1000, 1000, 1000, ZoomMode.KEEP_START, startsRight = false, isHalf = true)

		assertEquals(0.5f, placement.scale, 0f)
	}

	private fun chapter(id: Long, size: Int) = List(size) { page(id, it) }

	private fun page(chapterId: Long, index: Int, id: Long = chapterId * 100 + index) =
		ReaderPage(id, "url", null, chapterId, index, UnknownMangaSource)
}
