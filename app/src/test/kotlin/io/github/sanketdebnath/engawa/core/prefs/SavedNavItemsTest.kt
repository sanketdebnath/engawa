package io.github.sanketdebnath.engawa.core.prefs

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedNavItemsTest {

	@Test
	fun `sections beyond the limit of the bar are dropped`() {
		val saved = listOf("HISTORY", "FAVORITES", "LOCAL", "EXPLORE", "FEED", "BOOKMARKS")
		assertEquals(saved.take(5), parseNavItems(saved).map { it.name })
	}

	@Test
	fun `unknown and repeated names do not count towards the limit`() {
		val saved = listOf("GONE", "FEED", "FEED", "LOCAL")
		assertEquals(listOf(NavItem.FEED, NavItem.LOCAL), parseNavItems(saved))
	}

	@Test
	fun `nothing usable leaves Explore`() {
		assertEquals(listOf(NavItem.EXPLORE), parseNavItems(listOf("GONE")))
	}
}
