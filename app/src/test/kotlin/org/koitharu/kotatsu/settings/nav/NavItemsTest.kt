package org.koitharu.kotatsu.settings.nav

import org.junit.Assert.assertEquals
import org.junit.Test
import org.koitharu.kotatsu.core.prefs.NavItem

class NavItemsTest {

	@Test
	fun `removing a section keeps the others in order`() {
		val items = listOf(NavItem.HISTORY, NavItem.FEED, NavItem.LOCAL)
		assertEquals(listOf(NavItem.HISTORY, NavItem.LOCAL), withoutNavItem(items, NavItem.FEED))
	}

	@Test
	fun `removing the last section leaves Explore`() {
		assertEquals(listOf(NavItem.EXPLORE), withoutNavItem(listOf(NavItem.FEED), NavItem.FEED))
	}
}
