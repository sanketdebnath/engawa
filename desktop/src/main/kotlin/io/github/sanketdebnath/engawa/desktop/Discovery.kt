package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.alternatives.domain.AlternativesUseCase
import io.github.sanketdebnath.engawa.alternatives.domain.MigrateUseCase
import io.github.sanketdebnath.engawa.alternatives.ui.AlternativesViewModel
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.model.LocalMangaSource
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.ParserMangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.details.domain.ProgressUpdateUseCase
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import io.github.sanketdebnath.engawa.explore.ui.SourceDeckViewModel
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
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
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.search.domain.SearchV2Helper
import io.github.sanketdebnath.engawa.search.ui.multi.SearchViewModel
import io.github.sanketdebnath.engawa.search.ui.suggestion.SearchSuggestionViewModel
import io.github.sanketdebnath.engawa.settings.sources.catalog.CatalogSource
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcePreview
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourcesCatalogViewModel
import io.github.sanketdebnath.engawa.settings.sources.catalog.loadPreview
import io.github.sanketdebnath.engawa.settings.sources.catalog.systemLocale
import io.github.sanketdebnath.engawa.settings.sources.catalog.toSites
import io.github.sanketdebnath.engawa.settings.sources.manage.SourcesManageViewModel
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource

/** Finds manga: in one source, in all of them and among the files on this computer. */
class Discovery(
	private val database: MangaDatabase,
	private val settings: AppSettings,
	private val websites: Sources,
	private val sourcesRepository: MangaSourcesRepository,
	private val history: HistoryRepository,
	private val mangaData: MangaDataRepository,
	private val listMapper: MangaListMapper,
	private val suggestions: SuggestionRepository,
	private val localManga: LocalMangaRepository,
	private val localChanges: SharedFlow<LocalManga?>,
	private val favourites: FavouritesRepository,
	private val updateProgress: ProgressUpdateUseCase,
	searchHistory: SearchHistory,
) {

	private val explore = ExploreRepository(settings, sourcesRepository, history, websites::repository)
	private val search = MangaSearchRepository(database, sourcesRepository, settings, searchHistory)
	private val searchHelper = SearchV2Helper(websites::repository, mangaData, settings)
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

	fun exploreViewModel() = SourceDeckViewModel(
		sourcesRepository = sourcesRepository,
		exploreRepository = explore,
		openSource = websites::repository,
		settings = settings,
		suggestionRepository = suggestions,
		// The window cannot do website checks yet
		findCheck = { null },
	)

	/** Opening the catalogue counts as having seen the new sources. */
	fun catalogueViewModel() = SourcesCatalogViewModel(sourcesRepository, settings)

	fun arrangeViewModel() = SourcesManageViewModel(settings, sourcesRepository)

	/** The language of the system, if there are sources in it, and how many sites work in it. */
	suspend fun sitesInOwnLanguage(): Pair<String?, Int> {
		val locale = sourcesRepository.systemLocale()
		val working = sourcesRepository.queryParserSources(
			isDisabledOnly = false,
			isNewOnly = false,
			excludeBroken = true,
			types = emptySet(),
			query = null,
			locale = null,
			sortOrder = null,
		)
		return locale to working.map { CatalogSource(it, isAdded = false) }.toSites(locale).size
	}

	suspend fun previewOf(source: MangaSource): SourcePreview =
		withContext(Dispatchers.Default) { websites.repository(source).loadPreview() }

	fun websiteOf(source: MangaSource): String? =
		(websites.repository(source) as? ParserMangaRepository)?.let { "https://${it.domain}" }

	suspend fun clearCookies(source: MangaSource) = websites.clearCookies(source)

	fun suggestionViewModel() = SearchSuggestionViewModel(search, settings, sourcesRepository, history, listMapper)

	/** Looks in every source. */
	fun searchViewModel(query: String, kind: SearchKind) = SearchViewModel(
		query = query,
		kind = kind,
		mangaListMapper = listMapper,
		searchHelper = searchHelper,
		sourcesRepository = sourcesRepository,
		historyRepository = history,
		favouritesRepository = favourites,
		mangaDataRepository = mangaData,
	)

	/** Looks for [manga] in the other sources and moves it there. */
	fun alternativesViewModel(manga: Manga) = AlternativesViewModel(
		manga = manga,
		fetchDetails = { websites.details(it) },
		alternativesUseCase = AlternativesUseCase(sourcesRepository, searchHelper, websites::repository),
		migrateUseCase = MigrateUseCase(
			fetchDetails = { websites.details(it) },
			mangaDataRepository = mangaData,
			database = database,
			progressUpdateUseCase = updateProgress,
			// The window has no trackers yet
			moveTracking = { _, _, _ -> },
		),
		mangaListMapper = listMapper,
		historyRepository = history,
	)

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
