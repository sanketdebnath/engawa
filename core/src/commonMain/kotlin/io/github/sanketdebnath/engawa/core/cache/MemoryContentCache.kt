package io.github.sanketdebnath.engawa.core.cache

import kotlinx.coroutines.CoroutineScope
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.MangaSource
import java.util.concurrent.TimeUnit

/**
 * @param scope outlives every screen, so that a page that was left early is ready when it is opened again
 * @param uptime in milliseconds, unaffected by changes of the clock
 */
class MemoryContentCache(
	val scope: CoroutineScope,
	isLowRam: Boolean,
	uptime: () -> Long,
) {

	private val detailsCache =
		ExpiringLruCache<SafeDeferred<Manga>>(if (isLowRam) 1 else 4, 5, TimeUnit.MINUTES, uptime)
	private val pagesCache =
		ExpiringLruCache<SafeDeferred<List<MangaPage>>>(if (isLowRam) 1 else 4, 10, TimeUnit.MINUTES, uptime)
	private val relatedMangaCache =
		ExpiringLruCache<SafeDeferred<List<Manga>>>(if (isLowRam) 1 else 3, 10, TimeUnit.MINUTES, uptime)

	suspend fun getDetails(source: MangaSource, url: String): Manga? {
		return detailsCache[Key(source, url)]?.awaitOrNull()
	}

	fun putDetails(source: MangaSource, url: String, details: SafeDeferred<Manga>) {
		detailsCache[Key(source, url)] = details
	}

	suspend fun getPages(source: MangaSource, url: String): List<MangaPage>? {
		return pagesCache[Key(source, url)]?.awaitOrNull()
	}

	fun putPages(source: MangaSource, url: String, pages: SafeDeferred<List<MangaPage>>) {
		pagesCache[Key(source, url)] = pages
	}

	suspend fun getRelatedManga(source: MangaSource, url: String): List<Manga>? {
		return relatedMangaCache[Key(source, url)]?.awaitOrNull()
	}

	fun putRelatedManga(source: MangaSource, url: String, related: SafeDeferred<List<Manga>>) {
		relatedMangaCache[Key(source, url)] = related
	}

	fun clear(source: MangaSource) = forEachCache { it.removeAll(source) }

	fun clear() = forEachCache { it.clear() }

	fun trimToOne() = forEachCache { it.trimToSize(1) }

	fun trimToHalf() = forEachCache { it.trimToSize(it.maxSize / 2) }

	private inline fun forEachCache(action: (ExpiringLruCache<*>) -> Unit) {
		action(detailsCache)
		action(pagesCache)
		action(relatedMangaCache)
	}

	data class Key(
		val source: MangaSource,
		val url: String,
	)
}
