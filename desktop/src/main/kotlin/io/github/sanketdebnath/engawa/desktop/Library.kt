package io.github.sanketdebnath.engawa.desktop

import coil3.ImageLoader
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.bookmarks.ui.AllBookmarksViewModel
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.FileStore
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.desktop.network.SavedAndWebSources
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.desktop.network.isOnline
import io.github.sanketdebnath.engawa.desktop.network.storeCover
import io.github.sanketdebnath.engawa.desktop.ui.plainText
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.DetailsLoader
import io.github.sanketdebnath.engawa.details.domain.ProgressUpdateUseCase
import io.github.sanketdebnath.engawa.details.domain.ReadingTimeUseCase
import io.github.sanketdebnath.engawa.details.domain.RelatedMangaUseCase
import io.github.sanketdebnath.engawa.details.ui.DetailsViewModel
import io.github.sanketdebnath.engawa.details.ui.dialog.LibraryMatchesViewModel
import io.github.sanketdebnath.engawa.details.ui.dialog.ShareViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.bookmarks.BookmarksViewModel
import io.github.sanketdebnath.engawa.details.ui.pager.pages.PagesViewModel
import io.github.sanketdebnath.engawa.details.ui.related.RelatedListViewModel
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavoritesListQuickFilter
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.LocalFavoritesObserver
import io.github.sanketdebnath.engawa.favourites.ui.categories.FavouritesCategoriesViewModel
import io.github.sanketdebnath.engawa.favourites.ui.categories.edit.FavouritesCategoryEditViewModel
import io.github.sanketdebnath.engawa.favourites.ui.categories.select.FavoriteDialogViewModel
import io.github.sanketdebnath.engawa.favourites.ui.list.FavouritesListViewModel
import io.github.sanketdebnath.engawa.history.data.HistoryLocalObserver
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.HistoryListQuickFilter
import io.github.sanketdebnath.engawa.history.domain.MarkAsReadUseCase
import io.github.sanketdebnath.engawa.history.ui.HistoryListViewModel
import io.github.sanketdebnath.engawa.library.ui.DeckCardViewModel
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigViewModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorage
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.MangaLock
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.reader.domain.ChaptersLoader
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import io.github.sanketdebnath.engawa.settings.override.OverrideConfigViewModel
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.stats.domain.StatsCollector
import io.github.sanketdebnath.engawa.stats.ui.StatsViewModel
import io.github.sanketdebnath.engawa.stats.ui.sheet.MangaStatsViewModel
import io.github.sanketdebnath.engawa.suggestions.domain.FindSuggestionsUseCase
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionsListQuickFilter
import io.github.sanketdebnath.engawa.suggestions.ui.SuggestionsViewModel
import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
import io.github.sanketdebnath.engawa.tracker.domain.GetTracksUseCase
import io.github.sanketdebnath.engawa.tracker.domain.TrackingRepository
import io.github.sanketdebnath.engawa.tracker.domain.UpdatesListQuickFilter
import io.github.sanketdebnath.engawa.tracker.ui.feed.FeedViewModel
import io.github.sanketdebnath.engawa.tracker.ui.updates.UpdatesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.io.File

private const val APP_VERSION = 1

/** Turning past a cover should not load what nobody stops to look at. */
private const val TURNING_PAUSE_MS = 300L

/**
 * What the window shows from the database and does with it. Stands in for the dependency graph of the Android app.
 *
 * @param web answers for what is not stored
 * @param folder holds the downloads and what is known about them
 */
class Library(
	private val database: MangaDatabase,
	private val settings: AppSettings,
	web: Sources,
	folder: File,
) {

	private val covers = File(folder, "covers")
	private val stats = StatsRepository(database)
	private val mangaData = MangaDataRepository(database)
	private val localChanges = MutableSharedFlow<LocalManga?>()
	private val localIndex: LocalMangaIndex =
		LocalMangaIndex(mangaData, database, FileStore(File(folder, "local_index.json"))) { localManga.getRawListAsFlow() }
	private val localManga: LocalMangaRepository =
		LocalMangaRepository(MangaFolder(File(folder, "manga")), localIndex, localChanges, settings, MangaLock())
	private val websites = withSaved(web)
	private val history:HistoryRepository = HistoryRepository(
		database, settings, mangaData, HistoryLocalObserver(localIndex, database)::observeAll,
		onRead = { manga, chapterId -> checkNewChapters(manga, chapterId) },
	)
	private val favourites = FavouritesRepository(database, LocalFavoritesObserver(localIndex, database)::observeAll)
	private val updateProgress = ProgressUpdateUseCase(database, localManga, { websites.details(it) }, websites::pages)
	private val tracking = TrackingRepository(database, settings) { updateProgress(it) }
	private val checkNewChapters: CheckNewChaptersUseCase =
		CheckNewChaptersUseCase(tracking, history, localManga) { websites.details(it, isFresh = true) }

	/** Work that goes on when its screen is closed. */
	private val background = CoroutineScope(SupervisorJob() + Dispatchers.Default)
	private val chapterCheck = BackgroundTask(background) { checkAll(GetTracksUseCase(tracking), checkNewChapters) }
	private val sourcesRepository =
		MangaSourcesRepository(database, settings, APP_VERSION, FileStore(File(folder, "source_covers.json")))
	private val bookmarks = BookmarksRepository(database)
	private val suggestions = SuggestionRepository(database)
	private val findSuggestions = FindSuggestionsUseCase(
		suggestionRepository = suggestions,
		historyRepository = history,
		favouritesRepository = favourites,
		settings = settings,
		openSource = websites::repository,
		getSources = { sourcesRepository.getEnabledSources().shuffled() },
	)
	private val suggestionSearch = BackgroundTask(background) { findSuggestions() }
	val isFindingSuggestions: StateFlow<Boolean> = suggestionSearch.isRunning
	private val listMapper = MangaListMapper(settings, tracking, history, favourites, localIndex, mangaData)
	val discovery = Discovery(
		database = database,
		settings = settings,
		websites = websites,
		sourcesRepository = sourcesRepository,
		history = history,
		mangaData = mangaData,
		listMapper = listMapper,
		localManga = localManga,
		localChanges = localChanges,
		searchHistory = StoredSearches(FileStore(File(folder, "searches.json"))),
	)
	private val markAsRead =MarkAsReadUseCase(history, { websites.details(it) }, websites::pages)
	private val detailsLoader = DetailsLoader(
		mangaDataRepository = mangaData,
		localMangaRepository = localManga,
		fetch = { manga, isForced ->
			delay(TURNING_PAUSE_MS)
			websites.details(manga, isForced)
		},
		parseHtml = { html, _ -> plainText(html).ifEmpty { null } },
	)

	private val interactor = DetailsInteractor(
		historyRepository = history,
		favouritesRepository = favourites,
		localMangaRepository = localManga,
		trackingRepository = tracking,
		settings = settings,
		observeTracking = { flowOf(emptyList()) },
	)

	/** Not tied to the reader, whose last page is still being counted when it closes. */
	val statsCollector = StatsCollector(database, background, isEnabled = settings::isStatsEnabled)

	val sources: List<ParserMangaSource> =
		sourcesRepository.allMangaSources.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

	val addedSources: Flow<Set<String>> = sourcesRepository.observeAll()
		.map { sources -> sources.mapNotNullTo(HashSet()) { (source, isAdded) -> source.name.takeIf { isAdded } } }

	/** Everything read or kept, by the name of the source it comes from. */
	val mangaBySource: Flow<Map<String, List<Manga>>> = combine(
		history.observeAll(),
		favourites.observeAll(ListSortOrder.NEWEST, filterOptions = emptySet(), limit = Int.MAX_VALUE),
	) { read, kept -> (read + kept).distinctBy { it.id }.groupBy { it.source.name } }

	val categories: Flow<List<FavouriteCategory>> = favourites.observeCategoriesForLibrary()
	val categorySizes: Flow<Map<Long, Int>> = favourites.observeCategorySizes()
	val favouriteCount: Flow<Int> = favourites.observeMangaCount()

	/** [web], and the files on this computer. */
	fun withSaved(web: Sources): Sources = SavedAndWebSources(web, localManga)

	/** How many manga can be read without a connection, or null while there is one. */
	suspend fun savedWhileOffline(): Int? = if (isOnline()) null else localIndex.count()

	fun statsViewModel() =StatsViewModel(stats, settings, favourites)

	fun historyViewModel() = HistoryListViewModel(
		repository = history,
		settings = settings,
		mangaListMapper = listMapper,
		markAsReadUseCase = markAsRead,
		quickFilter = HistoryListQuickFilter(settings, history, isOnline = true),
		mangaDataRepository = mangaData,
		localStorageChanges = localChanges,
	)

	fun favouritesViewModel(categoryId: Long) = FavouritesListViewModel(
		categoryId = categoryId,
		repository = favourites,
		mangaListMapper = listMapper,
		markAsReadUseCase = markAsRead,
		quickFilter = FavoritesListQuickFilter(categoryId, settings, favourites, isOnline = true),
		settings = settings,
		mangaDataRepository = mangaData,
		localStorageChanges = localChanges,
	)

	fun feedViewModel() = FeedViewModel(
		settings = settings,
		repository = tracking,
		checkNow = chapterCheck::start,
		isChecking = chapterCheck.isRunning,
		mangaListMapper = listMapper,
		quickFilter = UpdatesListQuickFilter(favourites, settings),
	)

	fun updatesViewModel() = UpdatesViewModel(
		repository = tracking,
		settings = settings,
		mangaListMapper = listMapper,
		quickFilter = UpdatesListQuickFilter(favourites, settings),
		startCheck = chapterCheck::start,
		mangaDataRepository = mangaData,
		localStorageChanges = localChanges,
	)

	fun suggestionsViewModel() = SuggestionsViewModel(
		repository = suggestions,
		historyRepository = history,
		settings = settings,
		mangaListMapper = listMapper,
		quickFilter = SuggestionsListQuickFilter(settings, suggestions),
		findSuggestions = {
			settings.isSuggestionsEnabled = true
			suggestionSearch.start()
		},
		mangaDataRepository = mangaData,
		localStorageChanges = localChanges,
	)

	fun bookmarksViewModel() = AllBookmarksViewModel(bookmarks, mangaData)

	fun listConfigViewModel(section: ListConfigSection) = ListConfigViewModel(section, settings, favourites)

	fun favoriteDialogViewModel(manga: List<Manga>) = FavoriteDialogViewModel(manga, favourites, settings)

	fun categoriesViewModel() = FavouritesCategoriesViewModel(favourites, settings)

	/** @param id null for a new category */
	fun categoryEditViewModel(id: Long?) = FavouritesCategoryEditViewModel(id, favourites, settings)

	fun matchesViewModel(name: String, kind: SearchKind) = LibraryMatchesViewModel(name, kind, favourites, history)

	fun shareViewModel(manga: Manga) = ShareViewModel(manga, localManga)

	fun mangaStatsViewModel(manga: Manga) = MangaStatsViewModel(manga, stats, history, settings)

	/** @param images loads the picture that is chosen as the cover */
	fun overrideViewModel(manga: Manga, images: ImageLoader) =
		OverrideConfigViewModel(manga, mangaData) { images.storeCover(it, manga.source, covers) }

	fun cardViewModel() = DeckCardViewModel(
		historyRepository = history,
		mangaDataRepository = mangaData,
		localMangaRepository = localManga,
		fetchDetails = { detailsLoader(it, force = false) },
		interactor = interactor,
	)

	fun detailsViewModel(manga: Manga) = DetailsViewModel(
		seed = manga,
		mangaId = manga.id,
		loadDetails = { isForced -> detailsLoader(manga, isForced) },
		historyRepository = history,
		bookmarksRepository = bookmarks,
		settings = settings,
		localStorageChanges = localChanges,
		// Nothing asks for it until the window can download
		startDownload = { _, _, _ -> },
		interactor = interactor,
		deleteLocalMangaUseCase = DeleteLocalMangaUseCase(localManga, history),
		relatedMangaUseCase = RelatedMangaUseCase(websites::repository),
		mangaListMapper = listMapper,
		progressUpdateUseCase = updateProgress,
		readingTimeUseCase = ReadingTimeUseCase(settings, stats),
		statsRepository = stats,
	)

	fun pagesViewModel() = PagesViewModel(ChaptersLoader(websites::repository), settings)

	fun bookmarksOfMangaViewModel() = BookmarksViewModel(bookmarks, settings)

	fun relatedViewModel(manga: Manga) = RelatedListViewModel(
		seed = manga,
		repository = websites.repository(manga.source),
		settings = settings,
		mangaListMapper = listMapper,
		mangaDataRepository = mangaData,
		localStorageChanges = localChanges,
	)

	/** How large the pages of a chapter are shown, in percent. */
	var pageSize: Int by settings::gridSizePages

	/** Adds what the reader has done with manga that come from a website. */
	suspend fun listModels(manga: List<Manga>, mode: ListMode = ListMode.GRID): List<MangaListModel> =
		listMapper.toListModelList(manga, mode)

	/** Looks through all of the history or the favourites, whether the window has loaded it yet or not. */
	suspend fun search(section: Section, query: String, mode: ListMode = ListMode.GRID): List<MangaListModel> {
		val found = listOf(SearchKind.TITLE, SearchKind.AUTHOR).flatMap { kind ->
			when (section) {
				Section.HISTORY -> history.search(query, kind, Int.MAX_VALUE)
				Section.FAVOURITES -> favourites.search(query, kind, Int.MAX_VALUE)
				else -> error("$section is searched by its list")
			}
		}
		return listModels(found.distinctBy { it.id }, mode)
	}

	suspend fun setAdded(source: ParserMangaSource, isAdded: Boolean) {
		sourcesRepository.setSourcesEnabled(listOf(source), isAdded)
	}

	/** The stored chapters stay where the manga comes without any. */
	suspend fun store(manga: Manga) = mangaData.storeManga(manga, replaceExisting = true)

	fun observeFavourite(mangaId: Long): Flow<Boolean> = favourites.observeCategoriesIds(mangaId).map { it.isNotEmpty() }

	/**
	 * Puts a manga into the first category, or takes it out of all of them.
	 *
	 * @return false when there is no category to put it in
	 */
	suspend fun setFavourite(manga: Manga, isFavourite: Boolean): Boolean {
		if (isFavourite) {
			val category = favourites.observeCategories().first().firstOrNull() ?: return false
			store(manga)
			favourites.addToCategory(category.id, listOf(manga))
		} else {
			favourites.removeFromFavourites(listOf(manga.id))
		}
		return true
	}

	suspend fun readerMode(manga: Manga): ReaderMode? = mangaData.getReaderMode(manga.id)

	suspend fun saveReaderMode(manga: Manga, mode: ReaderMode) = mangaData.saveReaderMode(manga, mode)

	suspend fun saveProgress(reader: ReaderState) = history.addOrUpdate(
		manga = mangaData.withStoredChapters(reader.manga),
		chapterId = reader.chapter.id,
		page = reader.shown.first,
		scroll = 0,
		percent = reader.progress,
		force = false,
	)
}

/** The only place for downloads so far. */
private class MangaFolder(private val folder: File) : LocalStorage {

	override suspend fun getReadableDirs(): List<File> = listOf(folder).filter { it.isDirectory }

	override suspend fun getWriteableDirs(): List<File> = listOf(folder)

	override suspend fun getDefaultWriteableDir(): File = folder
}
