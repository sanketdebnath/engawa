package io.github.sanketdebnath.engawa.desktop.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.UncheckedIOException
import java.net.DatagramSocket
import java.net.InetSocketAddress

/** Reserved for documentation, so nobody has it. */
private const val ANY_ADDRESS = "192.0.2.1"

/** Whether the system knows a way out. Choosing a target for datagrams asks it, but sends nothing. */
suspend fun isOnline(): Boolean = withContext(Dispatchers.IO) {
	try {
		DatagramSocket().use {
			it.connect(InetSocketAddress(ANY_ADDRESS, 9))
			!it.localAddress.isAnyLocalAddress
		}
	} catch (_: IOException) {
		false
	} catch (_: UncheckedIOException) {
		false
	}
}
