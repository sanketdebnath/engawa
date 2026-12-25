package io.github.sanketdebnath.engawa.stats.ui.sheet

import org.junit.Assert.assertEquals
import org.junit.Test

class AveragedBarsTest {

	@Test
	fun fewDaysStayAsTheyAre() {
		assertEquals(listOf(3, 0, 5), listOf(3, 0, 5).averagedInto(3))
	}

	@Test
	fun manyDaysShareBars() {
		assertEquals(listOf(2, 0, 7), listOf(3, 0, 0, 0, 7).averagedInto(3))
	}
}
