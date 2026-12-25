package io.github.sanketdebnath.engawa.settings.userdata.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class ClearableBytesTest {

	@Test
	fun countsOnlySelectedAndKnownSizes() {
		val sizes = mapOf("pages" to 10L, "thumbs" to 5L, "http" to -1L)
		assertEquals(10L, clearableBytes(listOf("pages", "http", "history"), sizes))
		assertEquals(0L, clearableBytes(emptyList(), sizes))
	}
}
