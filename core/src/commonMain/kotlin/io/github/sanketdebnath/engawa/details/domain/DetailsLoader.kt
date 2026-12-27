package io.github.sanketdebnath.engawa.details.domain

import io.github.sanketdebnath.engawa.core.model.isLocal
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.ui.model.MangaOverride
import io.github.sanketdebnath.engawa.details.data.MangaDetails
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable

/**
 * Emits what is stored about a manga first, then what its source answers.
 *
 * @param fetch asks the source, and with `force` ignores what it answered before
 * @param parseHtml turns the description of a website into text, or null if nothing is left of it
 * @param isOffline whether the network should be left alone for a manga that is on this device
 */
class DetailsLoader(
	private val mangaDataRepository: MangaDataRepository,
	private val localMangaRepository: LocalMangaRepository,
	private val fetch: suspend (Manga, force: Boolean) -> Manga,
	private val parseHtml: suspend (String, withImages: Boolean) -> CharSequence?,
	private val isOffline: () -> Boolean = { false },
) {

	operator fun invoke(seed: Manga, force: Boolean): Flow<MangaDetails> = flow {
		val manga = mangaDataRepository.withStoredChapters(seed)
		val override = mangaDataRepository.getOverride(manga.id)
		emit(
			MangaDetails(
				manga = manga,
				localManga = null,
				override = override,
				description = manga.description?.let { parseHtml(it, false) },
				isLoaded = false,
			),
		)
		if (manga.isLocal) {
			loadLocal(manga, override, force)
		} else {
			loadRemote(manga, override, force)
		}
	}.distinctUntilChanged()
		.flowOn(Dispatchers.Default)

	/** Also looks for the manga at its source, and says nothing if that fails. */
	private suspend fun FlowCollector<MangaDetails>.loadLocal(manga: Manga, override: MangaOverride?, force: Boolean) {
		val skipNetworkLoad = !force && isOffline()
		val localDetails = localMangaRepository.getDetails(manga)
		emit(
			MangaDetails(
				manga = localDetails,
				localManga = null,
				override = override,
				description = localDetails.description?.let { parseHtml(it, false) },
				isLoaded = skipNetworkLoad,
			),
		)
		if (skipNetworkLoad) {
			return
		}
		val remoteManga = localMangaRepository.getRemoteManga(manga)
		if (remoteManga == null) {
			emit(
				MangaDetails(
					manga = localDetails,
					localManga = null,
					override = override,
					description = localDetails.description?.let { parseHtml(it, true) },
					isLoaded = true,
				),
			)
		} else {
			val remoteDetails = runCatchingCancellable { fetch(remoteManga, force) }.getOrNull()
			emit(
				MangaDetails(
					manga = remoteDetails ?: remoteManga,
					localManga = LocalManga(localDetails),
					override = override,
					description = (remoteDetails ?: localDetails).description?.let { parseHtml(it, true) },
					isLoaded = true,
				),
			)
			if (remoteDetails != null) {
				mangaDataRepository.updateChapters(remoteDetails)
			}
		}
	}

	/** A copy on this device is emitted before the source is known to have failed. */
	private suspend fun FlowCollector<MangaDetails>.loadRemote(
		manga: Manga,
		override: MangaOverride?,
		force: Boolean,
	) = coroutineScope {
		val remoteDeferred = async {
			runCatchingCancellable { fetch(manga, force) }
		}
		val localManga = localMangaRepository.findSavedManga(manga, withDetails = true)
		if (localManga != null) {
			emit(
				MangaDetails(
					manga = manga,
					localManga = localManga,
					override = override,
					description = localManga.manga.description?.let { parseHtml(it, true) },
					isLoaded = false,
				),
			)
		}
		val remoteDetails = remoteDeferred.await().getOrThrow()
		emit(
			MangaDetails(
				manga = remoteDetails,
				localManga = localManga,
				override = override,
				description = (remoteDetails.description ?: localManga?.manga?.description)?.let { parseHtml(it, true) },
				isLoaded = true,
			),
		)
		mangaDataRepository.updateChapters(remoteDetails)
	}
}
