package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.MangaEntity
import io.github.sanketdebnath.engawa.core.db.entity.TagEntity
import io.github.sanketdebnath.engawa.core.db.entity.toManga
import io.github.sanketdebnath.engawa.core.db.entity.toMangaTags
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.prefs.ReaderMode
import io.github.sanketdebnath.engawa.explore.data.MangaSourcesRepository
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.list.domain.ReadingProgress
import io.github.sanketdebnath.engawa.stats.data.StatsRepository
import io.github.sanketdebnath.engawa.stats.domain.StatsCollector
import io.github.sanketdebnath.engawa.stats.ui.StatsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
class Library(private val database: MangaDatabase, private val settings: AppSettings, sourceCovers: KeyValueStore) {

	private val stats = StatsRepository(database)
	private val mangaData = MangaDataRepository(database)
	private val historyRepository = HistoryRepository(database, settings, mangaData)
	private val favouritesRepository = FavouritesRepository(database)
	private val sourcesRepository = MangaSourcesRepository(database, settings, APP_VERSION, sourceCovers)

	/** Not tied to the reader, whose last page is still being counted when it closes. */
	val statsCollector = StatsCollector(database, CoroutineScope(SupervisorJob()), isEnabled = settings::isStatsEnabled)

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

	val sources: List<ParserMangaSource> =
		sourcesRepository.allMangaSources.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })

	val addedSources: Flow<Set<String>> = sourcesRepository.observeAll()
		.map { sources -> sources.mapNotNullTo(HashSet()) { (source, isAdded) -> source.name.takeIf { isAdded } } }

	/** Everything read or kept, by the name of the source it comes from. */
	val mangaBySource: Flow<Map<String, List<Manga>>> = combine(history, favourites) { history, favourites ->
		(history + favourites).map { it.manga }.distinctBy { it.id }.groupBy { it.source.name }
	}

	fun statsViewModel() = StatsViewModel(stats, settings, favouritesRepository)

	suspend fun setAdded(source: ParserMangaSource, isAdded: Boolean) {
		sourcesRepository.setSourcesEnabled(listOf(source), isAdded)
	}

	/** The stored chapters of one translation. */
	suspend fun chapters(manga: LibraryManga): List<MangaChapter> =
		chaptersOfOneBranch(mangaData.withStoredChapters(manga.manga).chapters.orEmpty(), manga.history?.chapterId)

	/** Adds what the reader has done with manga that come from a website. */
	fun withProgress(items: List<Manga>): Flow<List<LibraryManga>> =
		combine(database.getHistoryDao().observeAll(), favouriteEntries, newChapters) { history, favourites, new ->
			val historyById = history.associate { it.manga.id to it.history }
			val favouriteIds = favourites.mapTo(HashSet()) { it.manga.id }
			items.map { LibraryManga(it, historyById[it.id], new[it.id] ?: 0, it.id in favouriteIds) }
		}

	/** The stored chapters stay where the manga comes without any. */
	suspend fun store(manga: Manga) = mangaData.storeManga(manga, replaceExisting = true)

	/** Puts a manga into the first category, or takes it out of all of them. */
	suspend fun setFavourite(manga: Manga, isFavourite: Boolean) {
		if (isFavourite) {
			store(manga)
			favouritesRepository.addToCategory(favouritesRepository.observeCategories().first().first().id, listOf(manga))
		} else {
			favouritesRepository.removeFromFavourites(listOf(manga.id))
		}
	}

	suspend fun readerMode(manga: Manga): ReaderMode? = mangaData.getReaderMode(manga.id)

	suspend fun saveReaderMode(manga: Manga, mode: ReaderMode) = mangaData.saveReaderMode(manga, mode)

	suspend fun saveProgress(reader: ReaderState) = historyRepository.addOrUpdate(
		manga = mangaData.withStoredChapters(reader.manga),
		chapterId = reader.chapter.id,
		page = reader.shown.first,
		scroll = 0,
		percent = reader.progress,
		force = false,
	)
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
