package io.github.sanketdebnath.engawa.settings.sources.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.TestMangaSource
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource

class SourceConfigItemTest {

	private val pinned = SourceConfigItem(LocalMangaSource, isPinned = true)
	private val first = SourceConfigItem(TestMangaSource, isPinned = false)
	private val second = SourceConfigItem(UnknownMangaSource, isPinned = false)
	private val items = listOf(pinned, first, second)

	@Test
	fun `a source moves among its own kind`() {
		assertEquals(listOf(pinned, second, first), items.moved(1, 2))
		assertEquals(listOf(pinned, second, first), items.moved(2, 1))
	}

	@Test
	fun `a move past a pinned source or the end is refused`() {
		assertNull(items.moved(1, 0))
		assertNull(items.moved(0, 1))
		assertNull(items.moved(2, 3))
		assertNull(items.moved(-1, 1))
		assertNull(items.moved(1, 1))
	}
}
