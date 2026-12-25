package io.github.sanketdebnath.engawa.browser

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Where the open page really comes from, so that people can check it before they type a password. */
data class PageAddress(
	val host: String,
	val isSecure: Boolean,
)

/**
 * Parsed as a browser would, which leaves out a name and password in front of the host. International names stay in
 * their ASCII form, because look-alike letters would hide a fake site. A page that is not from the web, such as
 * `data:`, has no host, so its scheme is shown instead. Null while nothing is open.
 */
fun pageAddressOf(url: String?): PageAddress? {
	if (url.isNullOrBlank() || url == "about:blank") {
		return null
	}
	val httpUrl = url.toHttpUrlOrNull()
		?: return PageAddress(host = url.substringBefore(':').take(MAX_SCHEME_LENGTH) + ":", isSecure = false)
	val port = if (httpUrl.port == HttpUrl.defaultPort(httpUrl.scheme)) "" else ":${httpUrl.port}"
	return PageAddress(host = httpUrl.host + port, isSecure = httpUrl.isHttps)
}

private const val MAX_SCHEME_LENGTH = 16
