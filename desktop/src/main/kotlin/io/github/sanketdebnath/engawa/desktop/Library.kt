package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.Immutable
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.MangaEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaPrefsEntity
import io.github.sanketdebnath.engawa.core.db.entity.TagEntity
import io.github.sanketdebnath.engawa.core.db.entity.toEntities
import io.github.sanketdebnath.engawa.core.db.entity.toEntity
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.db.entity.toMangaChapters
import io.github.sanketdebnath.engawa.core.db.entity.toMangaTags
import io.github.sanketdebnath.engawa.core.parser.builtInParsers
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.favourites.data.FavouriteEntity
import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.stats.domain.StatsCollector
import io.github.sanketdebnath.engawa.stats.ui.StatsCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.util.Locale

private const val APP_VERSION = 1

@Immutable
data class LibraryManga(
	val manga: Manga,
	val history: HistoryEntity?,
	val newChapters: Int,
	val isFavourite: Boolean,
) {

	val id: Long
		get() = manga.id

	val isFinished: Boolean
		get() = history != null && newChapters == 0 && ReadingProgress.isCompleted(history.percent)
}

/** What the window shows from the database. */
class Library(private val database: MangaDatabase) {

	val stats = StatsRepository(database)

	/** Not tied to the reader, whose last page is still being counted when it closes. */
	val statsCollector = StatsCollector(database, CoroutineScope(SupervisorJob()), isEnabled = { true })

	val categories: Flow<List<StatsCategory>> = database.getFavouriteCategoriesDao().observeAll()
		.map { categories -> categories.map { StatsCategory(it.categoryId.toLong(), it.title) } }

	private val favouriteEntries = database.getFavouritesDao()
		.observeAll(categoryId = 0L, ListSortOrder.NEWEST, filterOptions = emptySet(), limit = Int.MAX_VALUE)

	private val newChapters = database.getTracksDao().observeAll()
		.map { tracks -> tracks.associate { it.track.mangaId to it.track.newChapters } }

	val history: Flow<List<LibraryManga>> =
		combine(database.getHistoryDao().observeAll(), favouriteEntries, newChapters) { history, favourites, new ->
			val favouriteIds = favourites.mapTo(HashSet()) { it.manga.id }
			history.map { entry ->
				val id = entry.manga.id
				libraryManga(entry.manga, entry.tags, entry.history, new[id] ?: 0, id in favouriteIds)
			}
		}

	val favourites: Flow<List<LibraryManga>> =
		combine(database.getHistoryDao().observeAll(), favouriteEntries, newChapters) { history, favourites, new ->
			val historyById = history.associate { it.manga.id to it.history }
			favourites.map { entry ->
				val id = entry.manga.id
				libraryManga(entry.manga, entry.tags, historyById[id], new[id] ?: 0, isFavourite = true)
			}
		}

	/** Novels are left out, because Engawa reads pictures only. */
	val sources: List<ParserMangaSource> = builtInParsers.sources
		.filterNot { it.isBroken || it.contentType == ContentType.NOVEL || it.contentType == ContentType.BOOK }
		.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

	val addedSources: Flow<Set<String>> = database.getSourcesDao().observeAll()
		.map { sources -> sources.filter { it.isEnabled }.mapTo(HashSet()) { it.source } }

	/** Everything read or kept, by the name of the source it comes from. */
	val mangaBySource: Flow<Map<String, List<Manga>>> = combine(history, favourites) { history, favourites ->
		(history + favourites).map { it.manga }.distinctBy { it.id }.groupBy { it.source.name }
	}

	suspend fun setAdded(source: ParserMangaSource, isAdded: Boolean) =
		database.getSourcesDao().setEnabled(source.name, isAdded, APP_VERSION)

	/** The stored chapters of one translation. */
	suspend fun chapters(manga: LibraryManga): List<MangaChapter> =
		chaptersOfOneBranch(database.getChaptersDao().findAll(manga.id).toMangaChapters(), manga.history?.chapterId)

	/** Adds what the reader has done with manga that come from a website. */
	fun withProgress(items: List<Manga>): Flow<List<LibraryManga>> =
		combine(database.getHistoryDao().observeAll(), favouriteEntries, newChapters) { history, favourites, new ->
			val historyById = history.associate { it.manga.id to it.history }
			val favouriteIds = favourites.mapTo(HashSet()) { it.manga.id }
			items.map { LibraryManga(it, historyById[it.id], new[it.id] ?: 0, it.id in favouriteIds) }
		}

	/** The stored chapters stay where the manga comes without any. */
	suspend fun store(manga: Manga) {
		database.useWriterConnection { connection ->
			connection.immediateTransaction {
				val tags = manga.tags.toEntities()
				database.getTagsDao().upsert(tags)
				database.getMangaDao().upsert(manga.toEntity(), tags)
				manga.chapters?.let {
					database.getChaptersDao().replaceAll(manga.id, it.withIndex().toEntities(manga.id))
				}
			}
		}
	}

	/** Puts a manga into the first category, or takes it out of all of them. */
	suspend fun setFavourite(manga: Manga, isFavourite: Boolean) {
		val favourites = database.getFavouritesDao()
		if (!isFavourite) {
			favourites.delete(manga.id)
			return
		}
		store(manga)
		favourites.insert(
			FavouriteEntity(
				mangaId = manga.id,
				categoryId = database.getFavouriteCategoriesDao().findAll().first().categoryId.toLong(),
				sortKey = 0,
				isPinned = false,
				createdAt = System.currentTimeMillis(),
				deletedAt = 0L,
			),
		)
	}

	suspend fun readerMode(manga: Manga): ReaderMode? =
		database.getPreferencesDao().find(manga.id)?.let { ReaderMode.valueOf(it.mode) }

	/** The manga has to be stored. */
	suspend fun saveReaderMode(manga: Manga, mode: ReaderMode) {
		val preferences = database.getPreferencesDao()
		val entity = preferences.find(manga.id) ?: MangaPrefsEntity(
			mangaId = manga.id,
			mode = mode.id,
			cfBrightness = 0f,
			cfContrast = 0f,
			cfInvert = false,
			cfGrayscale = false,
			cfBookEffect = false,
			titleOverride = null,
			coverUrlOverride = null,
			contentRatingOverride = null,
		)
		preferences.upsert(entity.copy(mode = mode.id))
	}

	/** The manga has to be stored. */
	suspend fun saveProgress(reader: ReaderState) {
		val now = System.currentTimeMillis()
		database.getHistoryDao().upsert(
			HistoryEntity(
				mangaId = reader.manga.id,
				createdAt = now,
				updatedAt = now,
				chapterId = reader.chapter.id,
				page = reader.shown.first,
				scroll = 0f,
				percent = reader.progress,
				deletedAt = 0L,
				chaptersCount = reader.chapters.size,
			),
		)
	}
}

/** The translation being read, or else the longest one, in the reader's language if there is any. */
internal fun chaptersOfOneBranch(
	chapters: List<MangaChapter>,
	currentId: Long?,
	locale: Locale = Locale.getDefault(),
): List<MangaChapter> {
	val branches = chapters.groupBy { it.branch }
	chapters.find { it.id == currentId }?.let { return branches.getValue(it.branch) }
	// Sources name a translation in its own language
	val language = locale.getDisplayLanguage(locale)
	val readable = branches.filterKeys { it?.contains(language, ignoreCase = true) == true }
	return readable.ifEmpty { branches }.values.maxByOrNull { it.size }.orEmpty()
}

private fun libraryManga(
	manga: MangaEntity,
	tags: List<TagEntity>,
	history: HistoryEntity?,
	newChapters: Int,
	isFavourite: Boolean,
) = LibraryManga(manga.toManga(tags.toMangaTags(), chapters = null), history, newChapters, isFavourite)
