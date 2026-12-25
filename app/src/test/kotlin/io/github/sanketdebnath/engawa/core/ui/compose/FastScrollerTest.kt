package io.github.sanketdebnath.engawa.core.ui.compose

import org.junit.Assert.assertEquals
import org.junit.Test

class FastScrollerTest {

	@Test
	fun positionAndTargetAgree() {
		assertEquals(0f, scrollFraction(firstIndex = 0, visibleCount = 10, totalCount = 110), 0f)
		assertEquals(0.5f, scrollFraction(firstIndex = 50, visibleCount = 10, totalCount = 110), 0f)
		assertEquals(50, scrollTarget(0.5f, visibleCount = 10, totalCount = 110))
	}

	@Test
	fun endReachesTheLastItem() {
		assertEquals(109, scrollTarget(1f, visibleCount = 10, totalCount = 110))
	}

	@Test
	fun listsThatFitOrAreEmptyStayInRange() {
		assertEquals(0f, scrollFraction(firstIndex = 0, visibleCount = 5, totalCount = 5), 0f)
		assertEquals(0, scrollTarget(0.7f, visibleCount = 5, totalCount = 3))
		assertEquals(0, scrollTarget(1f, visibleCount = 0, totalCount = 0))
	}
}
