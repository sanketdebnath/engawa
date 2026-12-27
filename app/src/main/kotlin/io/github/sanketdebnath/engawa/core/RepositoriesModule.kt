package io.github.sanketdebnath.engawa.core

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.Reusable
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.sanketdebnath.engawa.BuildConfig
import io.github.sanketdebnath.engawa.bookmarks.domain.BookmarksRepository
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.os.AppShortcutManager
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.parser.external.observeExternalSources
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.PreferencesStore
import io.github.sanketdebnath.engawa.details.domain.DetailsInteractor
import io.github.sanketdebnath.engawa.details.domain.ProgressUpdateUseCase
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.LocalFavoritesObserver
import io.github.sanketdebnath.engawa.history.data.HistoryLocalObserver
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.history.domain.MarkAsReadUseCase
import io.github.sanketdebnath.engawa.list.domain.MangaListMapper
import io.github.sanketdebnath.engawa.local.data.LocalMangaRepository
import io.github.sanketdebnath.engawa.local.data.LocalStorageChanges
import io.github.sanketdebnath.engawa.local.data.LocalStorageManager
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndex
import io.github.sanketdebnath.engawa.local.domain.MangaLock
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.tryScrobble
import io.github.sanketdebnath.engawa.suggestions.domain.SuggestionRepository
import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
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
		localObserver: HistoryLocalObserver,
		newChaptersUseCase: Provider<CheckNewChaptersUseCase>,
	) = HistoryRepository(
		db = db,
		settings = settings,
		mangaRepository = mangaRepository,
		observeDownloaded = localObserver::observeAll,
		onRead = { manga, chapterId ->
			newChaptersUseCase.get()(manga, chapterId)
			scrobblers.forEach { it.tryScrobble(manga, chapterId) }
		},
	)

	@Provides
	@Reusable
	fun provideFavouritesRepository(db: MangaDatabase, localObserver: LocalFavoritesObserver) =
		FavouritesRepository(db) { categoryId, order, filterOptions, limit ->
			if (categoryId == null) {
				localObserver.observeAll(order, filterOptions, limit)
			} else {
				localObserver.observeAll(categoryId, order, filterOptions, limit)
			}
		}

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
	fun provideSuggestionRepository(db: MangaDatabase) = SuggestionRepository(db)

	@Provides
	fun provideMarkAsReadUseCase(historyRepository: HistoryRepository, factory: MangaRepository.Factory) =
		MarkAsReadUseCase(historyRepository, factory)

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
