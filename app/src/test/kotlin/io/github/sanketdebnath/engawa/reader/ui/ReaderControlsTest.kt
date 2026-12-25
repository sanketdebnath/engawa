package io.github.sanketdebnath.engawa.reader.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ReaderControlsTest {

	@Test
	fun `slider position survives a round trip through the speed`() {
		for (speed in listOf(MIN_AUTO_SCROLL_SPEED, 0.001f, 0.25f, 0.97f)) {
			assertEquals(speed, autoScrollSpeed(autoScrollPosition(speed)), 0.0001f)
		}
	}

	@Test
	fun `speed that was never set starts at the slowest position`() {
		assertEquals(autoScrollPosition(MIN_AUTO_SCROLL_SPEED), autoScrollPosition(0f), 0f)
	}

	@Test
	fun `faster scrolling turns pages sooner`() {
		assertEquals(10_000L, pageSwitchDelayAt(0f))
		assertEquals(5_000L, pageSwitchDelayAt(0.5f))
	}

	@Test
	fun `page strip shows as many neighbours as fit, up to three`() {
		assertEquals(0, neighbourCount(slots = 0))
		assertEquals(2, neighbourCount(slots = 6))
		assertEquals(3, neighbourCount(slots = 7))
		assertEquals(3, neighbourCount(slots = 20))
	}
}
