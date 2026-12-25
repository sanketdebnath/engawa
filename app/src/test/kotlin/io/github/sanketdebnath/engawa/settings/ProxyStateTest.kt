package io.github.sanketdebnath.engawa.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.Proxy

class ProxyStateTest {

	@Test
	fun directIsDisabledAndIncompleteIsInvalid() {
		assertEquals(ProxyState.DISABLED, proxyState(Proxy.Type.DIRECT, "host", 80))
		assertEquals(ProxyState.INVALID, proxyState(Proxy.Type.HTTP, null, 80))
		assertEquals(ProxyState.INVALID, proxyState(Proxy.Type.HTTP, "", 80))
		assertEquals(ProxyState.INVALID, proxyState(Proxy.Type.SOCKS, "host", 0))
		assertEquals(ProxyState.ACTIVE, proxyState(Proxy.Type.HTTP, "host", 80))
	}
}
