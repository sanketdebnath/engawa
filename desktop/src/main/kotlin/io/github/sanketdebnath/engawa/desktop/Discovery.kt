package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import io.github.sanketdebnath.engawa.filter.data.SavedFiltersRepository
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.tags.TagsCatalogViewModel
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.local.ui.LocalListViewModel
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListViewModel
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import io.github.sanketdebnath.engawa.search.domain.SearchHistory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharedFlow
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource

/** Finds manga: in one source, in all of them and among the files on this computer. */
class Discovery(
	database: MangaDatabase,
	private val settings: AppSettings,
	private val websites: Sources,
	private val sourcesRepository: MangaSourcesRepository,
	private val history: HistoryRepository,
	private val mangaData: MangaDataRepository,
	private val listMapper: MangaListMapper,
	private val localManga: LocalMangaRepository,
	private val localChanges: SharedFlow<LocalManga?>,
	searchHistory: SearchHistory,
) {

	private val explore = ExploreRepository(settings, sourcesRepository, history, websites::repository)
	private val search = MangaSearchRepository(database, sourcesRepository, settings, searchHistory)
	private val savedFilters = SavedFiltersRepository(websites::storeOf)

	/** @param filter what is looked for at first */
	fun sourceViewModel(source: MangaSource, filter: MangaListFilter): RemoteListViewModel =
		withFilter(websites.repository(source)) { repository, coordinator ->
			if (filter != MangaListFilter.EMPTY) coordinator.setAdjusted(filter)
			RemoteListViewModel(
				repository = repository,
				filterCoordinator = coordinator,
				settings = settings,
				mangaListMapper = listMapper,
				exploreRepository = explore,
				sourcesRepository = sourcesRepository,
				mangaDataRepository = mangaData,
				localStorageChanges = localChanges,
			)
		}

	fun onDeviceViewModel(): LocalListViewModel =
		withFilter(websites.repository(LocalMangaSource)) { repository, coordinator ->
			LocalListViewModel(
				repository = repository,
				filterCoordinator = coordinator,
				settings = settings,
				mangaListMapper = listMapper,
				deleteLocalMangaUseCase = DeleteLocalMangaUseCase(localManga, history),
				exploreRepository = explore,
				localStorageChanges = localChanges,
				sourcesRepository = sourcesRepository,
				mangaDataRepository = mangaData,
			)
		}

	fun genresViewModel(filter: FilterCoordinator) = TagsCatalogViewModel(filter, mangaData, history)

	private fun <T : RemoteListViewModel> withFilter(
		repository: MangaRepository,
		create: (MangaRepository, FilterCoordinator) -> T,
	): T {
		val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
		return create(repository, FilterCoordinator(repository, search, savedFilters, scope))
			.apply { addCloseable { scope.cancel() } }
	}
}
