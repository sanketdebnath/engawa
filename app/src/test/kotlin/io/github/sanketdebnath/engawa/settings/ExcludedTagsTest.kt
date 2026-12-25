package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class ExcludedTagsTest {

	@Test
	fun completesOnlyTheGenreBeingTyped() {
		assertEquals("Hor", lastTag("Drama, Hor"))
		assertEquals("", lastTag("Drama, "))
		assertEquals("Drama, Horror, ", completeTag("Drama, Hor", "Horror"))
		assertEquals("Horror, ", completeTag("Ho", "Horror"))
	}
}
