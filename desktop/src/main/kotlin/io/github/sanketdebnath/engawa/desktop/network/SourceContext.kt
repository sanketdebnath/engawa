package io.github.sanketdebnath.engawa.desktop.network

import io.github.sanketdebnath.engawa.core.exceptions.InteractiveActionRequiredException
import io.github.sanketdebnath.engawa.core.parser.builtInParsers
import io.github.sanketdebnath.engawa.core.prefs.FileStore
import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.prefs.SourceSettings
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.IOException
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.ParsersBundle
import org.koitharu.kotatsu.parsers.bitmap.Bitmap
import org.koitharu.kotatsu.parsers.config.MangaSourceConfig
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.network.UserAgents
import org.koitharu.kotatsu.parsers.util.map
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Some sites block clients that pose as a browser, so the app says what it is. */
private const val APP_USER_AGENT = "Engawa (Desktop)"

/** The source runs a script of its website, and there is no browser inside the desktop version. */
class BrowserRequiredException : IOException("This source needs a browser")

/**
 * What the parsers need from the system they run on.
 *
 * @param settingsFolder keeps one file for each source whose settings were changed
 */
class SourceContext(
	override val httpClient: OkHttpClient,
	private val settingsFolder: File,
) : MangaLoaderContext() {

	private val stores = ConcurrentHashMap<String, KeyValueStore>()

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

	fun storeOf(source: MangaSource): KeyValueStore = stores.computeIfAbsent(SourceSettings.storeName(source)) { name ->
		FileStore(File(settingsFolder, "$name.json"))
	}

	override fun getConfig(source: MangaSource): MangaSourceConfig = SourceSettings(storeOf(source), APP_USER_AGENT)

	override fun redrawImageResponse(response: Response, redraw: (image: Bitmap) -> Bitmap): Response =
		response.map { body ->
			SourceBitmap.decode(body.bytes()).use { original ->
				// Some parsers hand the picture back as it is
				(redraw(original) as SourceBitmap).use { it.toPng() }.toResponseBody("image/png".toMediaType())
			}
		}

	override fun createBitmap(width: Int, height: Int): Bitmap = SourceBitmap.create(width, height)
}
