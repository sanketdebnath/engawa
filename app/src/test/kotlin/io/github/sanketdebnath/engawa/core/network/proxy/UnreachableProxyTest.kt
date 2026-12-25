package io.github.sanketdebnath.engawa.core.network.proxy

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI

class UnreachableProxyTest {

	/** A selector that threw made OkHttp try again until the memory was full. */
	@Test(timeout = 30_000)
	fun `a request fails once and does not go around the proxy`() {
		val client = OkHttpClient.Builder()
			.proxySelector(
				object : ProxySelector() {
					override fun select(uri: URI?): List<Proxy> = listOf(UnreachableProxy)
					override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
				},
			)
			.build()
		assertThrows(IOException::class.java) {
			client.newCall(Request.Builder().url("https://example.com").build()).execute()
		}
	}
}
