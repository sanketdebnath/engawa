package io.github.sanketdebnath.engawa.core

import android.content.Context
import coil3.request.CachePolicy
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.alternatives.domain.AlternativesUseCase
import io.github.sanketdebnath.engawa.alternatives.domain.MigrateUseCase
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.os.NetworkState
import io.github.sanketdebnath.engawa.core.parser.CachingMangaRepository
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.external.observeExternalSources
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.PreferencesStore
import io.github.sanketdebnath.engawa.core.prefs.SavedFiltersRepository
import io.github.sanketdebnath.engawa.core.util.ext.processLifecycleScope
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.ProgressUpdateUseCase
import io.github.sanketdebnath.engawa.details.domain.ReadingTimeUseCase
import io.github.sanketdebnath.engawa.details.domain.RelatedMangaUseCase
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.explore.domain.ExploreRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.LocalFavoritesObserver
import io.github.sanketdebnath.engawa.history.data.HistoryLocalObserver
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.HistoryUpdateUseCase
import io.github.sanketdebnath.engawa.history.domain.MarkAsReadUseCase
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import io.github.sanketdebnath.engawa.local.domain.DeleteLocalMangaUseCase
import io.github.sanketdebnath.engawa.local.domain.MangaLock
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.reader.domain.ChaptersLoader
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.moveTracking
import io.github.sanketdebnath.engawa.scrobbling.common.domain.tryScrobble
import io.github.sanketdebnath.engawa.search.data.RecentSearches
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import io.github.sanketdebnath.engawa.search.domain.SearchV2Helper
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
import io.github.sanketdebnath.engawa.tracker.domain.GetTracksUseCase
import io.github.sanketdebnath.engawa.tracker.domain.TrackingRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoriesModule {

	@Provides
	@Reusable
	fun provideMangaDataRepository(db: MangaDatabase, shortcuts: Provider<AppShortcutManager>) =
		MangaDataRepository(db) { shortcuts.get().getMangaShortcuts() }

	@Provides
	@Reusable
	fun provideHistoryRepository(
		db: MangaDatabase,
		settings: AppSettings,
		mangaRepository: MangaDataRepository,
		scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
		localIndex: LocalMangaIndex,
		newChaptersUseCase: Provider<CheckNewChaptersUseCase>,
	) = HistoryRepository(
		db = db,
		settings = settings,
		mangaRepository = mangaRepository,
		observeDownloaded = HistoryLocalObserver(localIndex, db)::observeAll,
		onRead = { manga, chapterId ->
			newChaptersUseCase.get()(manga, chapterId)
			scrobblers.forEach { it.tryScrobble(manga, chapterId) }
		},
	)

	@Provides
	@Reusable
	fun provideFavouritesRepository(db: MangaDatabase, localIndex: LocalMangaIndex) =
		FavouritesRepository(db, LocalFavoritesObserver(localIndex, db)::observeAll)

	@Provides
	@Reusable
	fun provideBookmarksRepository(db: MangaDatabase) = BookmarksRepository(db)

	@Provides
	@Singleton
	fun provideMangaSourcesRepository(
		@ApplicationContext context: Context,
		db: MangaDatabase,
		settings: AppSettings,
	) = createMangaSourcesRepository(context, db, settings)

	@Provides
	@Singleton
	fun provideLocalMangaIndex(
		@ApplicationContext context: Context,
		db: MangaDatabase,
		mangaRepository: MangaDataRepository,
		localRepository: Provider<LocalMangaRepository>,
	) = LocalMangaIndex(
		mangaDataRepository = mangaRepository,
		db = db,
		store = PreferencesStore(context.getSharedPreferences("_local_index", Context.MODE_PRIVATE)),
		findAll = { localRepository.get().getRawListAsFlow() },
	)

	@Provides
	@Singleton
	fun provideMangaLock() = MangaLock()

	@Provides
	@Singleton
	fun provideLocalMangaRepository(
		storage: LocalStorageManager,
		index: LocalMangaIndex,
		@LocalStorageChanges changes: MutableSharedFlow<LocalManga?>,
		settings: AppSettings,
		lock: MangaLock,
	) = LocalMangaRepository(storage, index, changes, settings, lock)

	@Provides
	@Reusable
	fun provideTrackingRepository(
		db: MangaDatabase,
		settings: AppSettings,
		updateProgress: Provider<ProgressUpdateUseCase>,
	) = TrackingRepository(db, settings) { updateProgress.get()(it) }

	@Provides
	@Singleton
	fun provideCheckNewChaptersUseCase(
		repository: TrackingRepository,
		historyRepository: HistoryRepository,
		localMangaRepository: LocalMangaRepository,
		factory: MangaRepository.Factory,
	) = CheckNewChaptersUseCase(
		repository = repository,
		historyRepository = historyRepository,
		localMangaRepository = localMangaRepository,
		fetchDetails = { manga ->
			val source = factory.create(manga.source)
			if (source is CachingMangaRepository) {
				source.getDetails(manga, CachePolicy.WRITE_ONLY)
			} else {
				source.getDetails(manga)
			}
		},
	)

	@Provides
	fun provideProgressUpdateUseCase(
		db: MangaDatabase,
		localMangaRepository: LocalMangaRepository,
		networkState: NetworkState,
		factory: MangaRepository.Factory,
	) = ProgressUpdateUseCase(
		database = db,
		localMangaRepository = localMangaRepository,
		isOnline = { networkState.value },
		fetchDetails = { factory.create(it.source).getDetails(it) },
		fetchPages = { factory.create(it.source).getPages(it) },
	)

	@Provides
	fun provideGetTracksUseCase(repository: TrackingRepository) = GetTracksUseCase(repository)

	@Provides
	fun provideSuggestionRepository(db: MangaDatabase) = SuggestionRepository(db)

	@Provides
	fun provideMarkAsReadUseCase(historyRepository: HistoryRepository, factory: MangaRepository.Factory) =
		MarkAsReadUseCase(
			historyRepository = historyRepository,
			fetchDetails = { factory.create(it.source).getDetails(it) },
			fetchPages = { factory.create(it.source).getPages(it) },
		)

	@Provides
	fun provideHistoryUpdateUseCase(historyRepository: HistoryRepository) =
		HistoryUpdateUseCase(historyRepository, processLifecycleScope)

	@Provides
	@Reusable
	fun provideMangaListMapper(
		settings: AppSettings,
		trackingRepository: TrackingRepository,
		historyRepository: HistoryRepository,
		favouritesRepository: FavouritesRepository,
		localMangaIndex: LocalMangaIndex,
		dataRepository: MangaDataRepository,
	) = MangaListMapper(
		settings = settings,
		trackingRepository = trackingRepository,
		historyRepository = historyRepository,
		favouritesRepository = favouritesRepository,
		localMangaIndex = localMangaIndex,
		dataRepository = dataRepository,
	)

	@Provides
	fun provideDetailsInteractor(
		historyRepository: HistoryRepository,
		favouritesRepository: FavouritesRepository,
		localMangaRepository: LocalMangaRepository,
		trackingRepository: TrackingRepository,
		settings: AppSettings,
		scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
	) = DetailsInteractor(
		historyRepository = historyRepository,
		favouritesRepository = favouritesRepository,
		localMangaRepository = localMangaRepository,
		trackingRepository = trackingRepository,
		settings = settings,
		observeTracking = { mangaId ->
			combine(scrobblers.map { it.observeScrobblingInfo(mangaId) }) { it.filterNotNull() }
		},
	)

	@Provides
	fun provideDeleteLocalMangaUseCase(localRepository: LocalMangaRepository, historyRepository: HistoryRepository) =
		DeleteLocalMangaUseCase(localRepository, historyRepository)

	@Provides
	fun provideReadingTimeUseCase(settings: AppSettings, statsRepository: StatsRepository) =
		ReadingTimeUseCase(settings, statsRepository)

	@Provides
	fun provideRelatedMangaUseCase(factory: MangaRepository.Factory) = RelatedMangaUseCase(factory::create)

	@Provides
	fun provideChaptersLoader(factory: MangaRepository.Factory) = ChaptersLoader(factory::create)

	@Provides
	@Reusable
	fun provideSavedFiltersRepository(@ApplicationContext context: Context) = SavedFiltersRepository(context)

	@Provides
	@Reusable
	fun provideMangaSearchRepository(
		@ApplicationContext context: Context,
		db: MangaDatabase,
		sourcesRepository: MangaSourcesRepository,
		settings: AppSettings,
	) = MangaSearchRepository(db, sourcesRepository, settings, RecentSearches(context))

	@Provides
	fun provideSearchHelper(
		factory: MangaRepository.Factory,
		dataRepository: MangaDataRepository,
		settings: AppSettings,
	) = SearchV2Helper(factory::create, dataRepository, settings)

	@Provides
	fun provideExploreRepository(
		settings: AppSettings,
		sourcesRepository: MangaSourcesRepository,
		historyRepository: HistoryRepository,
		factory: MangaRepository.Factory,
	) = ExploreRepository(settings, sourcesRepository, historyRepository, factory::create)

	@Provides
	fun provideAlternativesUseCase(
		sourcesRepository: MangaSourcesRepository,
		searchHelper: SearchV2Helper,
		factory: MangaRepository.Factory,
	) = AlternativesUseCase(sourcesRepository, searchHelper, factory::create)

	@Provides
	fun provideMigrateUseCase(
		factory: MangaRepository.Factory,
		mangaDataRepository: MangaDataRepository,
		db: MangaDatabase,
		progressUpdateUseCase: ProgressUpdateUseCase,
		scrobblers: Set<@JvmSuppressWildcards Scrobbler>,
	) = MigrateUseCase(
		fetchDetails = { factory.create(it.source).getDetails(it) },
		mangaDataRepository = mangaDataRepository,
		database = db,
		progressUpdateUseCase = progressUpdateUseCase,
		moveTracking = scrobblers::moveTracking,
	)

	/** For the backup agent too, which runs without the dependency graph. */
	fun createMangaSourcesRepository(context: Context, db: MangaDatabase, settings: AppSettings) =
		MangaSourcesRepository(
			db = db,
			settings = settings,
			versionCode = BuildConfig.VERSION_CODE,
			// Listed in backup_rules.xml and backup_content.xml, which keep browsing traces out of backups
			covers = PreferencesStore(context.getSharedPreferences("_source_covers", Context.MODE_PRIVATE)),
			externalSources = context.observeExternalSources(),
		)
}
