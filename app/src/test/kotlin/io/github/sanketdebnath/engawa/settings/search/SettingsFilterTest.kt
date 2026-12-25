package io.github.sanketdebnath.engawa.settings.search

import androidx.fragment.app.Fragment
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsFilterTest {

	private val volume = item("reader_volume_buttons", "Turn pages with volume buttons")
	private val theme = item("theme", "Theme")

	@Test
	fun `a closed search finds nothing`() {
		assertEquals(emptyList<SettingsItem>(), filterSettings(listOf(volume, theme), null))
	}

	@Test
	fun `titles are matched without regard to case and listed once`() {
		assertEquals(listOf(volume), filterSettings(listOf(volume, theme, volume.copy()), "VOLUME"))
		assertEquals(listOf(volume, theme), filterSettings(listOf(volume, theme), ""))
	}

	private fun item(key: String, title: String) = SettingsItem(key, title, emptyList(), Fragment::class.java)
}
