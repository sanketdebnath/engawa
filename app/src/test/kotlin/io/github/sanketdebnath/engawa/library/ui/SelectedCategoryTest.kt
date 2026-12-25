package io.github.sanketdebnath.engawa.library.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectedCategoryTest {

	@Test
	fun `a category that is still listed stays selected`() {
		assertEquals(2L, selectedCategory(listOf(1L, 2L), 2L))
	}

	@Test
	fun `a deleted or hidden category gives way to the first one`() {
		assertEquals(1L, selectedCategory(listOf(1L, 2L), 3L))
	}

	@Test
	fun `nothing changes before the list is loaded`() {
		assertEquals(3L, selectedCategory(emptyList(), 3L))
	}
}
