package io.github.sanketdebnath.engawa.settings

import io.github.sanketdebnath.engawa.settings.compose.secondColumnStart
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsColumnsTest {

	@Test
	fun `both columns get about the same height`() {
		assertEquals(3, secondColumnStart(listOf(100, 100, 100, 100, 200), gap = 20))
		assertEquals(1, secondColumnStart(listOf(500, 100, 100), gap = 20))
	}

	@Test
	fun `a single block stays in the first column`() {
		assertEquals(1, secondColumnStart(listOf(300), gap = 20))
	}

	@Test
	fun `a page without blocks has nothing to split`() {
		assertEquals(0, secondColumnStart(emptyList(), gap = 20))
	}
}
