package io.github.sanketdebnath.engawa.history.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GenreCoversTest {

	@Test
	fun `every genre gets a cover and the least used come first`() {
		val covers = listOf(
			GenreCover("Drama", "a", "S"),
			GenreCover("Action", "a", "S"),
			GenreCover("action", "b", "S"),
			GenreCover("Action", "c", "S"),
			GenreCover("Horror", "a", "S"),
		).toGenreCovers()

		assertEquals(
			mapOf("drama" to listOf("a"), "action" to listOf("b", "c"), "horror" to listOf("a")),
			covers.mapValues { (_, list) -> list.map { it.url } },
		)
	}
}
