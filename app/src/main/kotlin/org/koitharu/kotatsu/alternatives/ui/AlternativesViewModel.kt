package org.koitharu.kotatsu.alternatives.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import org.koitharu.kotatsu.alternatives.domain.AlternativesUseCase
import org.koitharu.kotatsu.alternatives.domain.MigrateUseCase
import org.koitharu.kotatsu.core.model.chaptersCount
import org.koitharu.kotatsu.core.model.parcelable.ParcelableManga
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.parser.MangaRepository
import org.koitharu.kotatsu.core.prefs.ListMode
import org.koitharu.kotatsu.core.ui.BaseViewModel
import org.koitharu.kotatsu.core.util.ext.MutableEventFlow
import org.koitharu.kotatsu.core.util.ext.append
import org.koitharu.kotatsu.core.util.ext.call
import org.koitharu.kotatsu.core.util.ext.require
import org.koitharu.kotatsu.history.data.HistoryRepository
import org.koitharu.kotatsu.list.domain.MangaListMapper
import org.koitharu.kotatsu.list.ui.model.MangaGridModel
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.util.suspendlazy.getOrDefault
import org.koitharu.kotatsu.parsers.util.suspendlazy.suspendLazy
import javax.inject.Inject

@HiltViewModel
class AlternativesViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val mangaRepositoryFactory: MangaRepository.Factory,
	private val alternativesUseCase: AlternativesUseCase,
	private val migrateUseCase: MigrateUseCase,
	private val mangaListMapper: MangaListMapper,
	private val historyRepository: HistoryRepository,
) : BaseViewModel() {

	val manga = savedStateHandle.require<ParcelableManga>(AppRouter.KEY_MANGA).manga

	private val includeDisabledSources = MutableStateFlow(false)
	private val isMoving = MutableStateFlow(false)
	private val current = MutableStateFlow<MangaAlternativeModel?>(null)
	private val results = MutableStateFlow<List<MangaAlternativeModel>>(emptyList())

	private val place = MutableStateFlow<ReadingPlace?>(null)

	private var migrationJob: Job? = null
	private var searchJob: Job? = null

	private val mangaDetails = suspendLazy {
		mangaRepositoryFactory.create(manga.source).getDetails(manga)
	}

	val onMigrated = MutableEventFlow<Manga>()

	val state: StateFlow<AlternativesState> = combine(
		current,
		results,
		isLoading,
		isMoving,
		includeDisabledSources,
	) { current, results, isLoading, isMoving, isDisabledIncluded ->
		AlternativesState(
			current = current,
			// Sources can return one manga twice, and the list needs unique keys
			results = results.distinctBy { it.manga.id },
			isLoading = isLoading,
			isMoving = isMoving,
			canSearchMore = !isDisabledIncluded,
		)
	}.combine(place) { state, place ->
		state.copy(place = place)
	}.stateIn(
		viewModelScope + Dispatchers.Default,
		SharingStarted.Eagerly,
		AlternativesState(
			current = null,
			results = emptyList(),
			isLoading = true,
			isMoving = false,
			canSearchMore = false,
		),
	)

	init {
		doSearch(throughDisabledSources = false)
	}

	fun retry() {
		searchJob?.cancel()
		results.value = emptyList()
		includeDisabledSources.value = false
		doSearch(throughDisabledSources = false)
	}

	fun continueSearch() {
		if (includeDisabledSources.value) {
			return
		}
		val prevJob = searchJob
		searchJob = launchLoadingJob(Dispatchers.Default) {
			includeDisabledSources.value = true
			prevJob?.join()
			doSearch(throughDisabledSources = true)
		}
	}

	fun migrate(target: Manga) {
		if (migrationJob?.isActive == true) {
			return
		}
		migrationJob = launchLoadingJob(Dispatchers.Default) {
			isMoving.value = true
			try {
				migrateUseCase(manga, target)
				onMigrated.call(target)
			} finally {
				isMoving.value = false
			}
		}
	}

	private fun doSearch(throughDisabledSources: Boolean) {
		val prevJob = searchJob
		searchJob = launchLoadingJob(Dispatchers.Default) {
			prevJob?.cancelAndJoin()
			if (current.value == null) {
				current.value = manga.toModel(manga.chaptersCount())
			}
			val ref = mangaDetails.getOrDefault(manga)
			val refCount = ref.chaptersCount()
			val history = historyRepository.getOne(ref)
			val refPlace = history?.let { h -> ref.findChapter(h.chapterId)?.let { ReadingPlace(it, h.page + 1) } }
			place.value = refPlace
			current.value = ref.toModel(refCount).copy(hasPlace = refPlace != null)
			val refChapters = ref.longestBranch()
			alternativesUseCase.invoke(ref, throughDisabledSources)
				.collect { result ->
					results.append(
						result.toModel(refCount).copy(
							missing = missingChapters(refChapters, result.longestBranch()),
							hasPlace = refPlace != null && result.hasChapterOf(refPlace),
						),
					)
				}
		}
	}

	private suspend fun Manga.toModel(referenceChapters: Int) = MangaAlternativeModel(
		mangaModel = mangaListMapper.toListModel(this, ListMode.GRID) as MangaGridModel,
		referenceChapters = referenceChapters,
	)
}
