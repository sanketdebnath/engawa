package io.github.sanketdebnath.engawa.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageAddressTest {

	@Test
	fun `the host is the real one`() {
		assertEquals(PageAddress("example.org", true), pageAddressOf("https://example.org/login?next=other.org"))
		assertEquals(PageAddress("evil.example", true), pageAddressOf("https://good.example@evil.example/login"))
		assertEquals(PageAddress("evil.example", true), pageAddressOf("https:\\\\evil.example\\good.example"))
		assertEquals(PageAddress("xn--pple-43d.com", true), pageAddressOf("https://\u0430pple.com"))
	}

	@Test
	fun `anything but https is not secure`() {
		assertEquals(PageAddress("example.org", false), pageAddressOf("http://example.org"))
		assertEquals(PageAddress("example.org:8080", false), pageAddressOf("http://example.org:8080/"))
		assertEquals(PageAddress("data:", false), pageAddressOf("data:text/html,https://example.org"))
	}

	@Test
	fun `nothing is shown before a page opens`() {
		assertNull(pageAddressOf(null))
		assertNull(pageAddressOf(""))
		assertNull(pageAddressOf("about:blank"))
	}
}
