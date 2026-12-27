package io.github.sanketdebnath.engawa.library.ui

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.MangaIntent
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.DetailsLoadUseCase
import io.github.sanketdebnath.engawa.favourites.domain.FavoritesListQuickFilter
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.ui.list.FavouritesListViewModel
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.HistoryListQuickFilter
import io.github.sanketdebnath.engawa.history.domain.MarkAsReadUseCase
import io.github.sanketdebnath.engawa.history.ui.HistoryListViewModel
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionsListQuickFilter
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsViewModel
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsWorker
import io.github.sanketdebnath.engawa.tracker.domain.TrackingRepository
import io.github.sanketdebnath.engawa.tracker.domain.UpdatesListQuickFilter
import io.github.sanketdebnath.engawa.tracker.ui.feed.FeedViewModel
import io.github.sanketdebnath.engawa.tracker.ui.updates.UpdatesViewModel
import io.github.sanketdebnath.engawa.tracker.work.TrackWorker
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject

@HiltViewModel
class HistoryListHiltViewModel @Inject constructor(
	repository: HistoryRepository,
	settings: AppSettings,
	mapper: MangaListMapper,
	markAsRead: MarkAsReadUseCase,
	networkState: NetworkState,
	mangaRepository: MangaDataRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<@JvmSuppressWildcards LocalManga?>,
) : HistoryListViewModel(
	repository = repository,
	settings = settings,
	mangaListMapper = mapper,
	markAsReadUseCase = markAsRead,
	quickFilter = HistoryListQuickFilter(settings, repository, networkState.value),
	mangaDataRepository = mangaRepository,
	localStorageChanges = localStorageChanges,
)

@HiltViewModel
class FavouritesListHiltViewModel private constructor(
	categoryId: Long,
	repository: FavouritesRepository,
	settings: AppSettings,
	mapper: MangaListMapper,
	markAsRead: MarkAsReadUseCase,
	networkState: NetworkState,
	mangaRepository: MangaDataRepository,
	localStorageChanges: SharedFlow<LocalManga?>,
) : FavouritesListViewModel(
	categoryId = categoryId,
	repository = repository,
	mangaListMapper = mapper,
	markAsReadUseCase = markAsRead,
	quickFilter = FavoritesListQuickFilter(categoryId, settings, repository, networkState.value),
	settings = settings,
	mangaDataRepository = mangaRepository,
	localStorageChanges = localStorageChanges,
) {

	@Inject
	constructor(
		savedStateHandle: SavedStateHandle,
		repository: FavouritesRepository,
		settings: AppSettings,
		mapper: MangaListMapper,
		markAsRead: MarkAsReadUseCase,
		networkState: NetworkState,
		mangaRepository: MangaDataRepository,
		@LocalStorageChanges localStorageChanges: SharedFlow<@JvmSuppressWildcards LocalManga?>,
	) : this(
		categoryId = savedStateHandle[AppRouter.KEY_ID] ?: NO_ID,
		repository = repository,
		settings = settings,
		mapper = mapper,
		markAsRead = markAsRead,
		networkState = networkState,
		mangaRepository = mangaRepository,
		localStorageChanges = localStorageChanges,
	)
}

@HiltViewModel
class DeckCardHiltViewModel @Inject constructor(
	historyRepository: HistoryRepository,
	mangaRepository: MangaDataRepository,
	localMangaRepository: LocalMangaRepository,
	loadDetails: DetailsLoadUseCase,
	interactor: DetailsInteractor,
) : DeckCardViewModel(
	historyRepository = historyRepository,
	mangaDataRepository = mangaRepository,
	localMangaRepository = localMangaRepository,
	fetchDetails = { loadDetails(MangaIntent.of(it), force = false) },
	interactor = interactor,
)

@HiltViewModel
class FeedHiltViewModel@Inject constructor(
	settings: AppSettings,
	repository: TrackingRepository,
	scheduler: TrackWorker.Scheduler,
	mapper: MangaListMapper,
	favouritesRepository: FavouritesRepository,
) : FeedViewModel(
	settings = settings,
	repository = repository,
	checkNow = scheduler::startNow,
	isChecking = scheduler.observeIsRunning(),
	mangaListMapper = mapper,
	quickFilter = UpdatesListQuickFilter(favouritesRepository, settings),
)

@HiltViewModel
class UpdatesHiltViewModel @Inject constructor(
	favouritesRepository: FavouritesRepository,
	repository: TrackingRepository,
	settings: AppSettings,
	mapper: MangaListMapper,
	scheduler: TrackWorker.Scheduler,
	mangaRepository: MangaDataRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<@JvmSuppressWildcards LocalManga?>,
) : UpdatesViewModel(
	repository = repository,
	settings = settings,
	mangaListMapper = mapper,
	quickFilter = UpdatesListQuickFilter(favouritesRepository, settings),
	startCheck = scheduler::startNow,
	mangaDataRepository = mangaRepository,
	localStorageChanges = localStorageChanges,
)

@HiltViewModel
class SuggestionsHiltViewModel @Inject constructor(
	repository: SuggestionRepository,
	historyRepository: HistoryRepository,
	settings: AppSettings,
	mapper: MangaListMapper,
	scheduler: SuggestionsWorker.Scheduler,
	mangaRepository: MangaDataRepository,
	@LocalStorageChanges localStorageChanges: SharedFlow<@JvmSuppressWildcards LocalManga?>,
) : SuggestionsViewModel(
	repository = repository,
	historyRepository = historyRepository,
	settings = settings,
	mangaListMapper = mapper,
	quickFilter = SuggestionsListQuickFilter(settings, repository),
	findSuggestions = scheduler::startNow,
	mangaDataRepository = mangaRepository,
	localStorageChanges = localStorageChanges,
)
