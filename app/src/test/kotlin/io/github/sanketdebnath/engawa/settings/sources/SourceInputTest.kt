package io.github.sanketdebnath.engawa.settings.sources

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceInputTest {

	@Test
	fun userAgentMustBeAHeaderValue() {
		assertTrue(isValidUserAgent(""))
		assertTrue(isValidUserAgent("Engawa/1.0 (Android)"))
		assertFalse(isValidUserAgent("Engawa\nCookie: a"))
	}
}
