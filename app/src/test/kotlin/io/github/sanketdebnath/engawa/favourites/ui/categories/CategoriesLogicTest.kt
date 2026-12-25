package io.github.sanketdebnath.engawa.favourites.ui.categories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoriesLogicTest {

	@Test
	fun movesOnlyBetweenCategories() {
		val items = listOf<Any>("all", 1L, 2L, 3L)
		assertEquals(listOf<Any>("all", 2L, 3L, 1L), moveCategory(items, 1L, 3L) { it as? Long })
		assertNull(moveCategory(items, 1L, "all") { it as? Long })
		assertNull(moveCategory(items, 2L, 2L) { it as? Long })
	}

	@Test
	fun mixedSelectionOffersNeitherShowNorHide() {
		assertFalse(canShowCategories(listOf(true, false)))
		assertFalse(canHideCategories(listOf(true, false)))
		assertTrue(canShowCategories(listOf(false)))
		assertTrue(canHideCategories(listOf(true)))
	}
}
