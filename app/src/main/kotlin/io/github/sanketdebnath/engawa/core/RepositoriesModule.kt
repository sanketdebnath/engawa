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
import io.github.sanketdebnath.engawa.core.parser.external.observeExternalSources
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.PreferencesStore
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.LocalFavoritesObserver
import io.github.sanketdebnath.engawa.history.data.HistoryLocalObserver
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.scrobbling.common.domain.Scrobbler
import io.github.sanketdebnath.engawa.scrobbling.common.domain.tryScrobble
import io.github.sanketdebnath.engawa.tracker.domain.CheckNewChaptersUseCase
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
