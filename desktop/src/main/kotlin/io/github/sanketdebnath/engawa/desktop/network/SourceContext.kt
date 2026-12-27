package io.github.sanketdebnath.engawa.desktop.network

import io.github.sanketdebnath.engawa.core.exceptions.InteractiveActionRequiredException
import io.github.sanketdebnath.engawa.core.parser.builtInParsers
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.IOException
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.ParsersBundle
import org.koitharu.kotatsu.parsers.bitmap.Bitmap
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.config.MangaSourceConfig
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.network.UserAgents
import org.koitharu.kotatsu.parsers.util.map

/** Some sites block clients that pose as a browser, so the app says what it is. */
private const val APP_USER_AGENT = "Engawa (Desktop)"

/** The source runs a script of its website, and there is no browser inside the desktop version. */
class BrowserRequiredException : IOException("This source needs a browser")

/** What the parsers need from the system they run on. */
class SourceContext(override val httpClient: OkHttpClient) : MangaLoaderContext() {

	override val cookieJar: CookieJar
		get() = httpClient.cookieJar

	override val parsers: ParsersBundle
		get() = builtInParsers

	@Deprecated("Provide a base url")
	override suspend fun evaluateJs(script: String): String? = throw BrowserRequiredException()

	override suspend fun evaluateJs(baseUrl: String, script: String, timeout: Long): String? =
		throw BrowserRequiredException()

	override fun requestBrowserAction(parser: MangaParser, url: String): Nothing =
		throw InteractiveActionRequiredException(parser.source, url)

	override fun getDefaultUserAgent(): String = UserAgents.FIREFOX_DESKTOP

	override fun getConfig(source: MangaSource): MangaSourceConfig = DefaultConfig

	override fun redrawImageResponse(response: Response, redraw: (image: Bitmap) -> Bitmap): Response =
		response.map { body ->
			SourceBitmap.decode(body.bytes()).use { original ->
				// Some parsers hand the picture back as it is
				(redraw(original) as SourceBitmap).use { it.toPng() }.toResponseBody("image/png".toMediaType())
			}
		}

	override fun createBitmap(width: Int, height: Int): Bitmap = SourceBitmap.create(width, height)
}

/** The settings of a source do not exist on desktop yet. */
private object DefaultConfig : MangaSourceConfig {

	@Suppress("UNCHECKED_CAST")
	override fun <T> get(key: ConfigKey<T>): T {
		val value = key.defaultValue
		return if (key is ConfigKey.UserAgent && value == UserAgents.KOTATSU) APP_USER_AGENT as T else value
	}
}

/** Cookies last as long as the window is open. Sign-ins, which would need more, do not exist yet. */
class MemoryCookieJar : CookieJar {

	private val cookies = ArrayList<Cookie>()

	override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
		cookies.removeAll { it.expiresAt <= System.currentTimeMillis() }
		cookies.filter { it.matches(url) }
	}

	override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) = synchronized(this.cookies) {
		for (cookie in cookies) {
			this.cookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
			this.cookies += cookie
		}
	}
}
