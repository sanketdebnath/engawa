package org.koitharu.kotatsu.stats.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class StatsChartTest {

	@Test
	fun findsSegmentClockwiseFromThreeOClockAndIgnoresHoleAndOutside() {
		val shares = listOf(0.25f, 0.75f)
		assertEquals(0, segmentAt(dx = 5f, dy = 5f, radius = 10f, shares = shares))
		assertEquals(1, segmentAt(dx = -5f, dy = 5f, radius = 10f, shares = shares))
		assertEquals(1, segmentAt(dx = 5f, dy = -5f, radius = 10f, shares = shares))
		assertEquals(-1, segmentAt(dx = 1f, dy = 1f, radius = 10f, shares = shares))
		assertEquals(-1, segmentAt(dx = 9f, dy = 9f, radius = 10f, shares = shares))
	}
}
