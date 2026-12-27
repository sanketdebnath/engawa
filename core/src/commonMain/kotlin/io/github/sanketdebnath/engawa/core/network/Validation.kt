package io.github.sanketdebnath.engawa.core.network

import okhttp3.HttpUrl

/** Accepts a host name that may be followed by a port. */
fun isValidDomain(value: String): Boolean = runCatching {
	require(value.isNotEmpty())
	val parts = value.split(':')
	require(parts.size <= 2)
	val urlBuilder = HttpUrl.Builder()
	urlBuilder.host(parts.first())
	if (parts.size == 2) {
		urlBuilder.port(parts[1].toInt())
	}
}.isSuccess

/** Drops the characters that make OkHttp refuse a header. */
fun String.sanitizeHeaderValue(): String = filter { it == '\t' || it in '\u0020'..'\u007e' }
