package io.github.sanketdebnath.engawa.core.ui.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class CardFlingTest {

	@Test
	fun `a fling moves one card however long the drag was`() {
		for (position in listOf(2.1f, 2.5f, 2.93f, 3f, 3.02f, 3.4f)) {
			assertEquals("at $position", 3, findTargetCard(position, start = 2, direction = 1))
		}
		for (position in listOf(1.9f, 1.07f, 1f, 0.98f)) {
			assertEquals("at $position", 1, findTargetCard(position, start = 2, direction = -1))
		}
	}

	@Test
	fun `without a fling the nearest card wins`() {
		assertEquals(2, findTargetCard(2.4f, start = 2, direction = 0))
		assertEquals(3, findTargetCard(2.6f, start = 2, direction = 0))
	}

	@Test
	fun `a fling back during a drag returns to the card before it`() {
		assertEquals(2, findTargetCard(2.6f, start = 2, direction = -1))
	}
}
