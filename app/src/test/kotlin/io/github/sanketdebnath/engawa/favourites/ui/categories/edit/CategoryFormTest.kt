package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder

class CategoryFormTest {

	@Test
	fun newCategoryStartsTrackedShownAndNewestFirst() {
		val form = categoryForm(null, null, null, null, null)
		assertEquals(ListSortOrder.NEWEST, form.sortOrder)
		assertTrue(form.isTrackerEnabled)
		assertTrue(form.isVisibleOnShelf)
		assertFalse(form.isValid)
	}

	@Test
	fun changesWinOverDefaults() {
		val form = categoryForm(null, "  ", ListSortOrder.ALPHABETIC, false, false)
		assertEquals(ListSortOrder.ALPHABETIC, form.sortOrder)
		assertFalse(form.isTrackerEnabled)
		assertFalse(form.isVisibleOnShelf)
		assertFalse(form.isValid)
	}
}
