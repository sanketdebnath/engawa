package io.github.sanketdebnath.engawa.library.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_start_reading

class DetailsPaneLayoutTest {

	@Test
	fun `a pane needs a wide window that is not short`() {
		assertTrue(hasRoomForPane(1280, 800))
		assertTrue(hasRoomForPane(840, 1200))
		assertFalse(hasRoomForPane(800, 1280))
		assertFalse(hasRoomForPane(915, 412))
	}

	@Test
	fun `the pane stays between its narrowest and widest`() {
		assertEquals(320, paneWidthDp(840))
		assertEquals(470, paneWidthDp(1280))
		assertEquals(470, paneWidthDp(2000))
	}

	@Test
	fun `the pane follows the Deck, or the cover tapped in the grid`() {
		val ids = listOf(5L, 6L, 7L)
		assertEquals(1, paneIndex(ids, isGrid = false, tappedId = 7L, currentPage = 1))
		assertEquals(-1, paneIndex(emptyList(), isGrid = false, tappedId = 7L, currentPage = 0))
		assertEquals(2, paneIndex(ids, isGrid = true, tappedId = 7L, currentPage = 0))
		assertEquals(-1, paneIndex(ids, isGrid = true, tappedId = NO_SELECTION, currentPage = 0))
	}

	@Test
	fun `the read button says where reading stands`() {
		assertEquals(Res.string.deck_start_reading, deckReadLabel(null))
	}
}
