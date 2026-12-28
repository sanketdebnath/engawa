package io.github.sanketdebnath.engawa.desktop.network

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.sanketdebnath.engawa.core.cache.MemoryContentCache
import io.github.sanketdebnath.engawa.core.image.MangaSourceHeaderInterceptor
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.network.CommonHeadersInterceptor
import io.github.sanketdebnath.engawa.core.network.baseHttpClient
import io.github.sanketdebnath.engawa.core.network.cookies.PreferencesCookieJar
import io.github.sanketdebnath.engawa.core.network.forManga
import io.github.sanketdebnath.engawa.core.network.proxy.ProxyProvider
import io.github.sanketdebnath.engawa.core.parser.CachingMangaRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.MirrorSwitcher
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.FileStore
import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.util.ext.mangaSourceExtra
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okio.IOException
import okio.Path.Companion.toOkioPath
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

private const val HTTP_CACHE_SIZE = 50L * 1024 * 1024
private const val IMAGE_CACHE_SIZE = 512L * 1024 * 1024
private const val NANOS_IN_MILLI = 1_000_000L

/** Reads the websites the manga comes from. */
interface Sources {

	/** Fails in any way the parser likes, unlike the other functions here. */
	fun repository(source: MangaSource): MangaRepository

	/** Where the settings of a source are kept. */
	fun storeOf(source: MangaSource): KeyValueStore

	/** @param isFresh asks the website even if it answered lately */
	suspend fun details(manga: Manga, isFresh: Boolean = false): Manga

	suspend fun pages(chapter: MangaChapter): List<MangaPage>

	suspend fun pageUrl(page: MangaPage): String

	/** Makes the website of [source] forget the reader. */
	suspend fun clearCookies(source: MangaSource)
}

/** Turns every failure of a parser into one that the window can show. */
class WebSources(folder: File, settings: AppSettings) : Sources {

	/** May be emptied at any time. */
	private val cacheFolder = File(folder, "cache")

	private val cookies = PreferencesCookieJar(FileStore(File(folder, "cookies.json")))
	private val client: OkHttpClient = baseHttpClient(
		cache = Cache(File(cacheFolder, "http"), HTTP_CACHE_SIZE),
		cookieJar = cookies,
		settings = settings,
		proxyProvider = ProxyProvider(settings),
	).build().forManga(CommonHeadersInterceptor(::repositories, ::context))

	private val context = SourceContext(client, File(folder, "sources"))

	private val repositories: MangaRepository.Factory = MangaRepository.Factory(
		loaderContext = context,
		contentCache = MemoryContentCache(
			scope = CoroutineScope(SupervisorJob()),
			isLowRam = false,
			uptime = { System.nanoTime() / NANOS_IN_MILLI },
		),
		mirrorSwitcher = MirrorSwitcher(settings, client),
	)

	val images: ImageLoader = ImageLoader.Builder(PlatformContext.INSTANCE)
		.components {
			add(OkHttpNetworkFetcherFactory(callFactory = { client }))
			add(MangaSourceHeaderInterceptor())
			add(ArchiveImages.Factory)
		}
		.diskCache {
			DiskCache.Builder()
				.directory(File(cacheFolder, "images").toOkioPath())
				.maxSizeBytes(IMAGE_CACHE_SIZE)
				.build()
		}
		.build()

	override fun repository(source: MangaSource): MangaRepository = repositories.create(source)

	override fun storeOf(source: MangaSource): KeyValueStore = context.storeOf(source)

	override suspend fun details(manga: Manga, isFresh: Boolean): Manga = onSource(manga.source) {
		if (isFresh && this is CachingMangaRepository) getDetails(manga, CachePolicy.WRITE_ONLY) else getDetails(manga)
	}

	override suspend fun pages(chapter: MangaChapter): List<MangaPage> = onSource(chapter.source) { getPages(chapter) }

	override suspend fun pageUrl(page: MangaPage): String = onSource(page.source) { getPageUrl(page) }

	override suspend fun clearCookies(source: MangaSource) = withContext(Dispatchers.IO) {
		(repositories.create(source) as? ParserMangaRepository)?.let {
			cookies.removeCookies(HttpUrl.Builder().scheme("https").host(it.domain).build(), null)
		} ?: Unit
	}

	private suspend fun <T> onSource(source: MangaSource, block: suspend MangaRepository.() -> T): T {
		if (source !is ParserMangaSource) {
			throw IOException("Unknown source ${source.name}")
		}
		return withContext(Dispatchers.IO) {
			try {
				repositories.create(source).block()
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
}

/** Reads what is [saved] on this computer from its files, and everything else from the [web]. */
class SavedAndWebSources(private val web: Sources, private val saved: MangaRepository) : Sources by web {

	override fun repository(source: MangaSource): MangaRepository =
		if (source == LocalMangaSource) saved else web.repository(source)

	override suspend fun details(manga: Manga, isFresh: Boolean): Manga =
		if (manga.source == LocalMangaSource) saved.getDetails(manga) else web.details(manga, isFresh)

	override suspend fun pages(chapter: MangaChapter): List<MangaPage> =
		if (chapter.source == LocalMangaSource) saved.getPages(chapter) else web.pages(chapter)

	override suspend fun pageUrl(page: MangaPage): String =
		if (page.source == LocalMangaSource) saved.getPageUrl(page) else web.pageUrl(page)
}

fun imageRequest(url: String?, source: MangaSource): ImageRequest = ImageRequest.Builder(PlatformContext.INSTANCE)
	.data(url)
	.mangaSourceExtra(source)
	.build()
