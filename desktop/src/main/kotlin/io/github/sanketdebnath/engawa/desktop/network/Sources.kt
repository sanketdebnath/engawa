package io.github.sanketdebnath.engawa.desktop.network

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ImageRequest
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.network.CacheLimitInterceptor
import io.github.sanketdebnath.engawa.core.network.CloudFlareInterceptor
import io.github.sanketdebnath.engawa.core.network.CommonHeaders
import io.github.sanketdebnath.engawa.core.network.GZipInterceptor
import io.github.sanketdebnath.engawa.core.network.RateLimitInterceptor
import io.github.sanketdebnath.engawa.core.parser.withNumbersFromTitles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okio.IOException
import okio.Path.Companion.toOkioPath
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import java.io.File
import java.net.IDN
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

private const val HTTP_CACHE_SIZE = 50L * 1024 * 1024
private const val IMAGE_CACHE_SIZE = 512L * 1024 * 1024

/** Reads the websites the manga comes from. */
interface Sources {

	fun sortOrders(source: ParserMangaSource): Set<SortOrder>

	fun canSearch(source: ParserMangaSource): Boolean

	fun domain(source: ParserMangaSource): String

	suspend fun list(source: ParserMangaSource, offset: Int, order: SortOrder, query: String): List<Manga>

	suspend fun details(manga: Manga): Manga

	suspend fun pages(chapter: MangaChapter): List<MangaPage>

	suspend fun pageUrl(page: MangaPage): String
}

/** @param cacheFolder may be emptied at any time */
class WebSources(cacheFolder: File) : Sources {

	private val parsers = ConcurrentHashMap<ParserMangaSource, MangaParser>()

	private val client = OkHttpClient.Builder()
		.connectTimeout(20, TimeUnit.SECONDS)
		.readTimeout(60, TimeUnit.SECONDS)
		.writeTimeout(20, TimeUnit.SECONDS)
		.cookieJar(MemoryCookieJar())
		// Some manga sites and image hosts are still http-only
		.connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS, ConnectionSpec.CLEARTEXT))
		.cache(Cache(File(cacheFolder, "http"), HTTP_CACHE_SIZE))
		.addInterceptor(GZipInterceptor())
		.addInterceptor(CloudFlareInterceptor())
		.addInterceptor(RateLimitInterceptor())
		.addNetworkInterceptor(CacheLimitInterceptor())
		.addInterceptor(SourceInterceptor(::parserOf))
		.build()

	private val context = SourceContext(client)

	val images: ImageLoader = ImageLoader.Builder(PlatformContext.INSTANCE)
		.components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
		.diskCache {
			DiskCache.Builder()
				.directory(File(cacheFolder, "images").toOkioPath())
				.maxSizeBytes(IMAGE_CACHE_SIZE)
				.build()
		}
		.build()

	override fun sortOrders(source: ParserMangaSource): Set<SortOrder> = parserOf(source).availableSortOrders

	override fun canSearch(source: ParserMangaSource): Boolean = parserOf(source).filterCapabilities.isSearchSupported

	override fun domain(source: ParserMangaSource): String = IDN.toASCII(parserOf(source).domain)

	override suspend fun list(source: ParserMangaSource, offset: Int, order: SortOrder, query: String): List<Manga> =
		onSource(source) { getList(offset, order, MangaListFilter(query = query.trim().ifEmpty { null })) }

	override suspend fun details(manga: Manga): Manga = onSource(manga.source) {
		getDetails(manga).let { it.copy(chapters = it.chapters?.withNumbersFromTitles()) }
	}

	override suspend fun pages(chapter: MangaChapter): List<MangaPage> = onSource(chapter.source) { getPages(chapter) }

	override suspend fun pageUrl(page: MangaPage): String = onSource(page.source) {
		getPageUrl(page).also { if (it.isEmpty()) throw IOException("The page has no address") }
	}

	private suspend fun <T> onSource(source: MangaSource, block: suspend MangaParser.() -> T): T {
		if (source !is ParserMangaSource) {
			throw IOException("Unknown source ${source.name}")
		}
		return withContext(Dispatchers.IO) {
			try {
				parserOf(source).block()
			} catch (e: CancellationException) {
				throw e
			} catch (e: IOException) {
				throw e
			} catch (e: Exception) {
				// A parser fails in any way it likes when its website has changed
				throw IOException("${source.title} answered with something unexpected", e)
			}
		}
	}

	private fun parserOf(source: ParserMangaSource): MangaParser =
		parsers.computeIfAbsent(source) { context.newParserInstance(it) }
}

/** A picture of a website often arrives only with the headers of that website. */
fun imageRequest(url: String?, source: MangaSource): ImageRequest = ImageRequest.Builder(PlatformContext.INSTANCE)
	.data(url)
	.httpHeaders(NetworkHeaders.Builder().set(CommonHeaders.MANGA_SOURCE, source.name).build())
	.build()

/** Adds what a website expects, and lets its parser change the answer. */
private class SourceInterceptor(private val parserOf: (ParserMangaSource) -> MangaParser) : Interceptor {

	override fun intercept(chain: Interceptor.Chain): Response {
		val request = chain.request()
		val source = request.tag(MangaSource::class.java)
			?: request.header(CommonHeaders.MANGA_SOURCE)?.let { MangaSource(it) }
		val parser = (source as? ParserMangaSource)?.let(parserOf)
		val headers = request.headers.newBuilder().removeAll(CommonHeaders.MANGA_SOURCE)
		if (parser != null) {
			for ((name, value) in parser.getRequestHeaders()) {
				if (headers[name] == null) {
					headers[name] = value
				}
			}
			if (headers[CommonHeaders.REFERER] == null) {
				headers[CommonHeaders.REFERER] = "https://${IDN.toASCII(parser.domain)}/"
			}
		}
		val complete = request.newBuilder().headers(headers.build()).build()
		return if (parser == null) chain.proceed(complete) else parser.answer(ChainWith(chain, complete))
	}

	private fun MangaParser.answer(chain: Interceptor.Chain): Response = try {
		intercept(chain)
	} catch (e: IOException) {
		throw e
	} catch (e: Exception) {
		// OkHttp only survives this kind of error
		throw IOException("The parser failed: ${e.message}", e)
	}

	private class ChainWith(chain: Interceptor.Chain, private val request: Request) : Interceptor.Chain by chain {

		override fun request(): Request = request
	}
}
