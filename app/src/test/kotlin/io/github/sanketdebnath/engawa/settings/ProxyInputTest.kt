package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProxyInputTest {

	@Test
	fun portMustBeInRangeOrEmpty() {
		assertTrue(isValidProxyPort(""))
		assertTrue(isValidProxyPort(" 8080 "))
		assertFalse(isValidProxyPort("0"))
		assertFalse(isValidProxyPort("65536"))
		assertFalse(isValidProxyPort("80a"))
	}
}
