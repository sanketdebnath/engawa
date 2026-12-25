package io.github.sanketdebnath.engawa.settings.about

import org.junit.Assert.assertEquals
import org.junit.Test

class ReleaseNotesTest {

	@Test
	fun `the headline is not repeated in the notes`() {
		val notes = "# Meet the Deck\r\n\r\nOne cover at a time.\n## Fixes\n- One"
		assertEquals("Meet the Deck", releaseHeadline(notes))
		assertEquals("One cover at a time.\n## Fixes\n- One", releaseBody(notes))
	}

	@Test
	fun `notes that start with text keep all of it`() {
		assertEquals("Text\n# Later", releaseBody("Text\n# Later"))
		assertEquals("", releaseBody("# Only a headline"))
	}
}
