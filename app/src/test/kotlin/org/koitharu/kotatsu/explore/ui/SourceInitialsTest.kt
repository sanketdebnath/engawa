package org.koitharu.kotatsu.explore.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceInitialsTest {

	@Test
	fun `sources that start alike look different`() {
		assertEquals("MD", sourceInitials("MangaDex"))
		assertEquals("MT", sourceInitials("MangaTop"))
		assertEquals("MP", sourceInitials("MANGA Plus"))
		assertEquals("3H", sourceInitials("3Hentai"))
	}

	@Test
	fun `a plain word gives one letter and the language does not count`() {
		assertEquals("B", sourceInitials("BATO"))
		assertEquals("WD", sourceInitials("WeebDex (English)"))
		assertEquals("", sourceInitials("..."))
	}
}
