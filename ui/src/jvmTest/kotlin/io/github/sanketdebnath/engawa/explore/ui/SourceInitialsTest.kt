package io.github.sanketdebnath.engawa.explore.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceInitialsTest {

	@Test
	fun `sources that start alike look different`() {
		assertEquals("MFi", sourceInitials("MangaFire"))
		assertEquals("MFr", sourceInitials("MangaFreak"))
		assertEquals("MPl", sourceInitials("MANGA Plus"))
		assertEquals("3He", sourceInitials("3Hentai"))
	}

	@Test
	fun `a plain word gives two letters and the language does not count`() {
		assertEquals("Ba", sourceInitials("BATO"))
		assertEquals("X", sourceInitials("X"))
		assertEquals("WDe", sourceInitials("WeebDex (English)"))
		assertEquals("", sourceInitials("..."))
	}
}
