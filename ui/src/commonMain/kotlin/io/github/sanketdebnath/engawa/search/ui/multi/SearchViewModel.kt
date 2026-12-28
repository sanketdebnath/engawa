package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.model.UnknownMangaSource
import io.github.sanketdebnath.engawa.core.model.chaptersCount
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.append
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.core.util.ext.toLocale
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.domain.SearchV2Helper
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.favourites
import io.github.sanketdebnath.engawa.ui.resources.history
import org.jetbrains.compose.resources.StringResource
import java.util.Locale

private const val MAX_PARALLELISM = 4

open class SearchViewModel(
	val query: String,
	val kind: SearchKind,
	private val mangaListMapper: MangaListMapper,
	private val searchHelper: SearchV2Helper,
	private val sourcesRepository: MangaSourcesRepository,
	private val historyRepository: HistoryRepository,
	private val favouritesRepository: FavouritesRepository,
	private val mangaDataRepository: MangaDataRepository,
) : BaseViewModel() {

	private val includeDisabledSources = MutableStateFlow(false)
	private val pinnedOnly = MutableStateFlow(false)
	private val hideEmpty = MutableStateFlow(false)
	private val results = MutableStateFlow<List<SourceResult>>(emptyList())

	/** Loading alone does not tell a search that has not begun from one that was over before anyone looked. */
	private val hasFinished = MutableStateFlow(false)

	val isPinnedOnly: StateFlow<Boolean> = pinnedOnly.asStateFlow()
	val isEmptyHidden: StateFlow<Boolean> = hideEmpty.asStateFlow()

	private var searchJob: Job? = null
	private val retryJobs = ArrayList<Job>()

	val content: StateFlow<SearchResultsState> = combine(
		results,
		combine(isLoading, hasFinished) { loading, finished -> loading || !finished },
		includeDisabledSources,
		hideEmpty,
		pinnedOnly,
	) { list, loading, includeDisabled, isEmptyHidden, isPinnedOnly ->
		arrangeResults(
			results = if (isEmptyHidden) list.filter { it.list.isNotEmpty() } else list,
			query = query,
			kind = kind,
		).copy(
			isLoading = loading,
			canSearchDisabled = !loading && !includeDisabled && !isPinnedOnly,
		)
	}.conflate().map { state ->
		state.copy(bestVersions = state.best?.versions.orEmpty().map { toVersion(it) })
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, SearchResultsState())

	init {
		doSearch()
	}

	fun retry() {
		searchJob?.cancel()
		retryJobs.forEach { it.cancel() }
		retryJobs.clear()
		results.value = emptyList()
		includeDisabledSources.value = false
		doSearch()
	}

	/** Asks only the place that did not answer. */
	fun retry(failed: SourceResult) {
		results.update { list -> list.filterNot { it.key == failed.key } }
		retryJobs += launchLoadingJob(Dispatchers.Default) {
			appendResult(
				when {
					failed.titleRes == Res.string.history -> searchHistory()
					failed.titleRes == Res.string.favourites -> searchFavorites()
					failed.source == LocalMangaSource -> searchLocal()
					else -> searchSource(failed.source)
				},
			)
		}
	}

	fun setPinnedOnly(value: Boolean) {
		if (pinnedOnly.value != value) {
			pinnedOnly.value = value
			retry()
		}
	}

	fun setHideEmpty(value: Boolean) {
		hideEmpty.value = value
	}

	fun continueSearch() {
		if (includeDisabledSources.value) {
			return
		}
		val prevJob = searchJob
		searchJob = launchLoadingJob(Dispatchers.Default) {
			includeDisabledSources.value = true
			prevJob?.join()
			val sources = if (pinnedOnly.value) {
				emptyList()
			} else {
				sourcesRepository.getDisabledSources()
					.sortedByDescending { it.priority() }
			}
			searchSources(sources)
		}
	}

	private fun doSearch() {
		val prevJob = searchJob
		searchJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			hasFinished.value = false
			try {
				appendResult(searchHistory())
				appendResult(searchFavorites())
				appendResult(searchLocal())
				val sources = if (pinnedOnly.value) {
					sourcesRepository.getPinnedSources().toList()
				} else {
					sourcesRepository.getEnabledSources()
				}
				searchSources(sources)
			} finally {
				hasFinished.value = true
			}
		}
	}

	private suspend fun searchSources(sources: List<MangaSource>) = coroutineScope {
		val semaphore = Semaphore(MAX_PARALLELISM)
		sources.map { source ->
			launch {
				semaphore.withPermit {
					appendResult(searchSource(source))
				}
			}
		}.joinAll()
	}

	/** Sources do not say how many chapters they have, so only what earlier visits stored is known. */
	private suspend fun toVersion(item: MangaListModel): MangaVersion {
		val stored = if (item.manga.chapters == null) {
			runCatchingCancellable { mangaDataRepository.findMangaById(item.id, withChapters = true) }.getOrNull()
		} else {
			item.manga
		}
		return MangaVersion(
			item = item,
			chapters = stored?.chaptersCount()?.takeIf { it > 0 },
			isRead = runCatchingCancellable { historyRepository.observeOne(item.id).first() }.getOrNull() != null,
		)
	}

	private suspend fun searchSource(source: MangaSource): SourceResult? = runCatchingCancellable {
		searchHelper(source, query, kind)
	}.fold(
		onSuccess = { result ->
			if (result == null || result.manga.isEmpty()) {
				null
			} else {
				SourceResult(
					titleRes = null,
					source = source,
					listFilter = result.listFilter,
					sortOrder = result.sortOrder,
					list = mangaListMapper.toListModelList(manga = result.manga, mode = ListMode.GRID),
					error = null,
				)
			}
		},
		onFailure = { error ->
			error.printStackTraceDebug()
			if (source is ParserMangaSource && source.isBroken) {
				null
			} else {
				failedResult(null, source, error)
			}
		},
	)

	private suspend fun searchHistory(): SourceResult? = searchLibrary(Res.string.history, MangaListMapper.DEFAULTS) {
		historyRepository.search(query, kind, Int.MAX_VALUE)
	}

	private suspend fun searchFavorites(): SourceResult? =
		searchLibrary(Res.string.favourites, MangaListMapper.NO_FAVORITE) {
			favouritesRepository.search(query, kind, Int.MAX_VALUE)
		}

	private suspend fun searchLibrary(
		titleRes: StringResource,
		flags: Int,
		search: suspend () -> List<Manga>,
	): SourceResult? = runCatchingCancellable {
		search()
	}.fold(
		onSuccess = { result ->
			if (result.isNotEmpty()) {
				SourceResult(
					titleRes = titleRes,
					source = UnknownMangaSource,
					listFilter = null,
					sortOrder = null,
					list = mangaListMapper.toListModelList(manga = result, mode = ListMode.GRID, flags = flags),
					error = null,
				)
			} else {
				null
			}
		},
		onFailure = { error -> failedResult(titleRes,UnknownMangaSource, error) },
	)

	private suspend fun searchLocal(): SourceResult? = runCatchingCancellable {
		searchHelper(LocalMangaSource, query, kind)
	}.fold(
		onSuccess = { result ->
			if (result != null && result.manga.isNotEmpty()) {
				SourceResult(
					titleRes = null,
					source = LocalMangaSource,
					listFilter = result.listFilter,
					sortOrder = result.sortOrder,
					list = mangaListMapper.toListModelList(
						manga = result.manga,
						mode = ListMode.GRID,
						flags = MangaListMapper.NO_SAVED,
					),
					error = null,
				)
			} else {
				null
			}
		},
		onFailure = { error -> failedResult(null,LocalMangaSource, error) },
	)

	private fun failedResult(titleRes: StringResource?,source: MangaSource, error: Throwable) = SourceResult(
		titleRes = titleRes,
		source = source,
		listFilter = null,
		sortOrder = null,
		list = emptyList(),
		error = error,
	)

	private fun appendResult(item: SourceResult?) {
		if (item != null) {
			results.append(item)
		}
	}

	private fun MangaSource.priority(): Int {
		var res = 0
		if (this is ParserMangaSource) {
			if (locale.toLocale() == Locale.getDefault()) res += 2
		}
		return res
	}
}
