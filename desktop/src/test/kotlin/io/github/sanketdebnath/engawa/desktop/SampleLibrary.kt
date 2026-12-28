package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.bookmarks.data.BookmarkEntity
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.entity.toEntities
import io.github.sanketdebnath.engawa.core.db.entity.toEntity
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.parser.EmptyMangaRepository
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.desktop.network.Sources
import io.github.sanketdebnath.engawa.favourites.data.FavouriteEntity
import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.stats.data.StatsEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackLogEntity
import kotlinx.coroutines.runBlocking
import okio.IOException
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaListFilterOptions
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import java.io.File
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.ZoneId

/** The invented manga of the design boards. */
private class Sample(
	val cover: String,
	val title: String,
	val author: String,
	val genre: String,
	val chapter: Int,
	val chapterCount: Int,
	val page: Int,
	val newChapters: Int = 0,
)

private val Samples = listOf(
	Sample("lantern", "Paper Lantern District", "Jun Okabe", "Historical", 88, 90, 1, newChapters = 3),
	Sample("bus", "Night Bus 47", "Sora Kitade", "Mystery", 15, 31, 6),
	Sample("ferry", "The Last Ferry to Oki", "Haru Minase", "Drama", 43, 61, 14),
	Sample("moth", "Moth and Lamp", "Yui Aramaki", "Gothic", 7, 24, 20),
	Sample("map", "The Cartographer’s Daughter", "Ren Ishiwata", "Adventure", 102, 104, 1, newChapters = 3),
	Sample("kitchen", "Kitchen at World’s End", "Mei Tanigawa", "Food", 19, 19, 1, newChapters = 1),
	Sample("snow", "Snow Line", "Kaito Hoshi", "Survival", 36, 36, 26),
	Sample("tide", "Low Tide", "Nao Fujimori", "Short stories", 12, 12, 18),
	Sample("garden", "Static Garden", "Emi Kurose", "Science fiction", 52, 52, 24),
)

private val ChapterNames = listOf(
	"Four hours", "Borrowed umbrella", "Low cloud", "Salt on the glass", "The north stair", "Second harbour",
	"A light, twice", "Nobody waits", "Rope and tin", "Letters, unsent", "Fog signal", "The keeper",
)

/** Fills a folder that the window can be opened with, by `--data=folder`. */
fun main(arguments: Array<String>) {
	val folder = File(arguments.single()).apply { mkdirs() }
	val database = openLibrary(folder)
	runBlocking {
		database.fillWithSamples()
		database.fillWithUpdates()
		database.fillWithReading()
		database.fillWithBookmarks()
	}
	database.close()
	openSettings(folder).isStatsEnabled = true
}

/** @param copies more than one makes a library that does not load at once */
suspend fun MangaDatabase.fillWithSamples(copies: Int = 1) {
	val category = getFavouriteCategoriesDao().findAll().first().categoryId.toLong()
	List(copies) { Samples }.flatten().forEachIndexed { index, sample ->
		val manga = sample.toManga(index + 1L)
		val chapters = sample.chapters()
		val isFinished = sample.chapter == sample.chapterCount && sample.newChapters == 0
		val tags = manga.tags.map { it.toEntity() }
		getTagsDao().upsert(tags)
		getMangaDao().upsert(manga.toEntity(), tags)
		getChaptersDao().replaceAll(manga.id, chapters.withIndex().toEntities(manga.id))
		getHistoryDao().upsert(
			HistoryEntity(
				mangaId = manga.id,
				createdAt = 1L,
				updatedAt = 1_798_000_000_000L - index,
				chapterId = sample.chapter.toLong(),
				page = sample.page - 1,
				scroll = 0f,
				percent = if (isFinished) 1f else sample.chapter / sample.chapterCount.toFloat(),
				deletedAt = 0L,
				chaptersCount = sample.chapterCount,
			),
		)
		getTracksDao().upsert(
			TrackEntity(manga.id, sample.chapterCount.toLong(), sample.newChapters, 1L, 1L, TrackEntity.RESULT_NONE, null),
		)
		if (index % 2 == 0) {
			getFavouritesDao().insert(FavouriteEntity(manga.id, category, index, false, 1L + index, 0L))
		}
	}
}

/** What the last checks for new chapters found, the newest first. */
suspend fun MangaDatabase.fillWithUpdates() {
	val found = listOf(1L to 3, 6L to 1, 5L to 3, 3L to 1, 2L to 1, 4L to 1)
	val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
	found.forEachIndexed { index, (mangaId, count) ->
		getTrackLogsDao().insert(
			TrackLogEntity(
				mangaId = mangaId,
				chapters = List(count) { "Chapter $it" }.joinToString("\n"),
				createdAt = today.minusDays(index / 2L).toInstant().toEpochMilli() - index,
				isUnread = index < 2,
			),
		)
	}
}

/** Marked pages in two manga. */
suspend fun MangaDatabase.fillWithBookmarks() {
	val marks = listOf(Triple(3L, 43L, 13), Triple(3L, 43L, 8), Triple(3L, 44L, 0), Triple(2L, 15L, 19), Triple(2L, 15L, 3))
	marks.forEachIndexed { index, (mangaId, chapterId, page) ->
		getBookmarksDao().insert(
			BookmarkEntity(
				mangaId = mangaId,
				pageId = 1000L + index,
				chapterId = chapterId,
				page = page,
				scroll = 0,
				imageUrl = Samples[page % Samples.size].coverPath,
				createdAt = System.currentTimeMillis() - index * 60_000L,
				percent = index / 10f,
			),
		)
	}
}

/** The week of the design board, today at the end. */
suspend fun MangaDatabase.fillWithReading() {
	val minutes = listOf(23, 5, 43, 96, 77, 36, 60)
	val shares = listOf(3L to 26, 5L to 22, 1L to 19, 2L to 13, 4L to 11, 6L to 9)
	val today = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
	minutes.forEachIndexed { day, total ->
		val start = today.minusDays(minutes.lastIndex - day.toLong()).toInstant().toEpochMilli()
		for ((mangaId, percent) in shares) {
			getStatsDao().upsert(StatsEntity(mangaId, startedAt = start, duration = total * percent * 600L, pages = 12))
		}
	}
}

/** A website that has the same manga. Every page is a cover. */
class SampleSources(private val failure: IOException? = null, private val failingPage: Int? = null) : Sources {

	override fun repository(source: MangaSource): MangaRepository = object : EmptyMangaRepository(source) {

		override suspend fun getFilterOptions() = MangaListFilterOptions()

		override suspend fun getList(offset: Int, order: SortOrder?, filter: MangaListFilter?) =
			Samples.mapIndexed { index, sample -> sample.toManga(100L + index) }

		override suspend fun getRelated(seed: Manga) = getList(0, null, null).filter { it.title != seed.title }

		override suspend fun getPages(chapter: MangaChapter) = pages(chapter)
	}

	override fun sortOrders(source: ParserMangaSource) = setOf(SortOrder.POPULARITY, SortOrder.NEWEST)

	override fun canSearch(source: ParserMangaSource) = true

	override fun domain(source: ParserMangaSource) = "example.org"

	override suspend fun list(
		source: ParserMangaSource,
		offset: Int,
		order: SortOrder,
		filter: MangaListFilter,
	): List<Manga> {
		failure?.let { throw it }
		return Samples.mapIndexed { index, sample -> sample.toManga(100L + index) }
			.filter { filter.tags.isEmpty() || it.tags.any { tag -> tag in filter.tags } }
			.drop(offset)
	}

	override suspend fun details(manga: Manga, isFresh: Boolean): Manga {
		val sample = Samples.first { it.title == manga.title }
		return manga.copy(
			description = "<p>A ferry crosses <b>once</b> a day.</p><p>Someone always waits.</p>",
			chapters = sample.chapters(),
		)
	}

	override suspend fun pages(chapter: MangaChapter): List<MangaPage> {
		failure?.let { throw it }
		return List(PAGE_COUNT) { index ->
			MangaPage(index.toLong(), Samples[index % Samples.size].coverPath, null, chapter.source)
		}
	}

	override suspend fun pageUrl(page: MangaPage): String {
		if (page.id == failingPage?.toLong()) {
			throw SocketTimeoutException()
		}
		return page.url
	}

	companion object {
		const val PAGE_COUNT = 32
	}
}

private val Sample.coverPath: String
	get() = File(javaClass.getResource("/covers/$cover.svg")!!.toURI()).absolutePath

private fun Sample.toManga(id: Long): Manga {
	val source = MangaSource("MANGADEX")
	return Manga(
		id = id,
		title = title,
		altTitles = emptySet(),
		url = "/$cover",
		publicUrl = "https://example.org/$cover",
		rating = -1f,
		contentRating = ContentRating.SAFE,
		coverUrl = coverPath,
		tags = setOf(MangaTag(genre, genre, source)),
		state = null,
		authors = setOf(author),
		source = source,
	)
}

private fun Sample.chapters() = (1..chapterCount).map { number ->
	val day = LocalDate.of(2026, 12, 19).minusWeeks((chapterCount - number).toLong())
	MangaChapter(
		id = number.toLong(),
		title = ChapterNames[(number + 5) % ChapterNames.size],
		number = number.toFloat(),
		volume = 0,
		url = "/$cover/$number",
		scanlator = null,
		uploadDate = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
		branch = null,
		source = MangaSource("MANGADEX"),
	)
}
