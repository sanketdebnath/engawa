package io.github.sanketdebnath.engawa.core.network.cookies

import okhttp3.Cookie
import okio.Buffer
import okio.ByteString.Companion.decodeBase64
import java.io.ObjectInputStream
import java.io.ObjectOutputStream


data class CookieWrapper(
	val cookie: Cookie,
) {

	constructor(encodedString: String) : this(
		ObjectInputStream(Buffer().write(requireNotNull(encodedString.decodeBase64())).inputStream()).use {
			val name = it.readUTF()
			val value = it.readUTF()
			val expiresAt = it.readLong()
			val domain = it.readUTF()
			val path = it.readUTF()
			val secure = it.readBoolean()
			val httpOnly = it.readBoolean()
			val persistent = it.readBoolean()
			val hostOnly = it.readBoolean()
			Cookie.Builder().also { c ->
				c.name(name)
				c.value(value)
				if (persistent) {
					c.expiresAt(expiresAt)
				}
				if (hostOnly) {
					c.hostOnlyDomain(domain)
				} else {
					c.domain(domain)
				}
				c.path(path)
				if (secure) {
					c.secure()
				}
				if (httpOnly) {
					c.httpOnly()
				}
			}.build()
		},
	)

	fun encode(): String {
		val output = Buffer()
		ObjectOutputStream(output.outputStream()).use {
			it.writeUTF(cookie.name)
			it.writeUTF(cookie.value)
			it.writeLong(cookie.expiresAt)
			it.writeUTF(cookie.domain)
			it.writeUTF(cookie.path)
			it.writeBoolean(cookie.secure)
			it.writeBoolean(cookie.httpOnly)
			it.writeBoolean(cookie.persistent)
			it.writeBoolean(cookie.hostOnly)
		}
		return output.readByteString().base64()
	}

	fun isExpired() = cookie.expiresAt < System.currentTimeMillis()

	fun key(): String {
		return (if (cookie.secure) "https" else "http") + "://" + cookie.domain + cookie.path + "|" + cookie.name
	}
}
