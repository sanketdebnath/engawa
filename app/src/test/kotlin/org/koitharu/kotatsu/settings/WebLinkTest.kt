package org.koitharu.kotatsu.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koitharu.kotatsu.settings.about.isWebLink

class WebLinkTest {

	@Test
	fun onlyHttpAndHttpsOpen() {
		assertTrue(isWebLink("https://github.com/"))
		assertTrue(isWebLink("HTTP://example.org"))
		assertFalse(isWebLink("intent://scan/#Intent;end"))
		assertFalse(isWebLink("javascript:alert(1)"))
		assertFalse(isWebLink("file:///sdcard/a"))
	}
}
