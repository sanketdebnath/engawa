package io.github.sanketdebnath.engawa.core.db

import androidx.room.Database
import androidx.room.RoomDatabase
import io.github.sanketdebnath.engawa.bookmarks.data.BookmarkEntity
import io.github.sanketdebnath.engawa.bookmarks.data.BookmarksDao
import io.github.sanketdebnath.engawa.core.db.dao.ChaptersDao
import io.github.sanketdebnath.engawa.core.db.dao.MangaDao
import io.github.sanketdebnath.engawa.core.db.dao.MangaSourcesDao
import io.github.sanketdebnath.engawa.core.db.dao.PreferencesDao
import io.github.sanketdebnath.engawa.core.db.dao.TagsDao
import io.github.sanketdebnath.engawa.core.db.dao.TrackLogsDao
import io.github.sanketdebnath.engawa.core.db.entity.ChapterEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaPrefsEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaSourceEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaTagsEntity
import io.github.sanketdebnath.engawa.core.db.entity.TagEntity
import io.github.sanketdebnath.engawa.favourites.data.FavouriteCategoriesDao
import io.github.sanketdebnath.engawa.favourites.data.FavouriteCategoryEntity
import io.github.sanketdebnath.engawa.favourites.data.FavouriteEntity
import io.github.sanketdebnath.engawa.favourites.data.FavouritesDao
import io.github.sanketdebnath.engawa.history.data.HistoryDao
import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndexDao
import io.github.sanketdebnath.engawa.local.data.index.LocalMangaIndexEntity
import io.github.sanketdebnath.engawa.scrobbling.common.data.ScrobblingDao
import io.github.sanketdebnath.engawa.scrobbling.common.data.ScrobblingEntity
import io.github.sanketdebnath.engawa.stats.data.StatsDao
import io.github.sanketdebnath.engawa.stats.data.StatsEntity
import io.github.sanketdebnath.engawa.suggestions.data.SuggestionDao
import io.github.sanketdebnath.engawa.suggestions.data.SuggestionEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackLogEntity
import io.github.sanketdebnath.engawa.tracker.data.TracksDao

const val DATABASE_VERSION = 27

@Database(
	entities = [
		MangaEntity::class, TagEntity::class, HistoryEntity::class, MangaTagsEntity::class, ChapterEntity::class,
		FavouriteCategoryEntity::class, FavouriteEntity::class, MangaPrefsEntity::class, TrackEntity::class,
		TrackLogEntity::class, SuggestionEntity::class, BookmarkEntity::class, ScrobblingEntity::class,
		MangaSourceEntity::class, StatsEntity::class, LocalMangaIndexEntity::class,
	],
	version = DATABASE_VERSION,
)
abstract class MangaDatabase : RoomDatabase() {

	abstract fun getHistoryDao(): HistoryDao

	abstract fun getTagsDao(): TagsDao

	abstract fun getMangaDao(): MangaDao

	abstract fun getFavouritesDao(): FavouritesDao

	abstract fun getPreferencesDao(): PreferencesDao

	abstract fun getFavouriteCategoriesDao(): FavouriteCategoriesDao

	abstract fun getTracksDao(): TracksDao

	abstract fun getTrackLogsDao(): TrackLogsDao

	abstract fun getSuggestionDao(): SuggestionDao

	abstract fun getBookmarksDao(): BookmarksDao

	abstract fun getScrobblingDao(): ScrobblingDao

	abstract fun getSourcesDao(): MangaSourcesDao

	abstract fun getStatsDao(): StatsDao

	abstract fun getLocalMangaIndexDao(): LocalMangaIndexDao

	abstract fun getChaptersDao(): ChaptersDao
}
