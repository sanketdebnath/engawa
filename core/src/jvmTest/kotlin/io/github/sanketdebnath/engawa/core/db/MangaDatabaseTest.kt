package io.github.sanketdebnath.engawa.core.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import io.github.sanketdebnath.engawa.core.db.entity.MangaEntity
import io.github.sanketdebnath.engawa.core.db.entity.MangaSourceEntity
import io.github.sanketdebnath.engawa.core.db.entity.toEntity
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.favourites.data.FavouriteEntity
import io.github.sanketdebnath.engawa.history.data.HistoryEntity
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption.Macro
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.stats.data.StatsEntity
import io.github.sanketdebnath.engawa.suggestions.data.SuggestionEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackEntity
import io.github.sanketdebnath.engawa.tracker.data.TrackLogEntity
import java.io.File

class MangaDatabaseTest {

	@get:Rule
	val folder = TemporaryFolder()

	private val file by lazy { File(folder.root, "test-db") }
	private val db by lazy { MangaDatabase(file, FIRST_CATEGORY) }
	private val tag = MangaTag("Drama", "drama", MangaSource("LOCAL"))

	@After
	fun tearDown() = db.close()

	@Test
	fun newDatabaseHasFirstCategory() = runTest {
		val category = db.getFavouriteCategoriesDao().findAll().single()
		assertEquals(FIRST_CATEGORY, category.title)
		assertTrue(category.isVisibleInLibrary && category.track)
	}

	@Test
	fun opensDatabaseOfInstalledApp() = runTest {
		createFromSchema()
		assertEquals("Kept", db.getMangaDao().find(1L)?.manga?.title)
		assertTrue(db.getFavouriteCategoriesDao().findAll().isEmpty())
	}

	@Test
	fun historyIsSortedAndFiltered() = runTest {
		fill()
		val dao = db.getHistoryDao()
		suspend fun ids(order: ListSortOrder, vararg options: ListFilterOption) =
			dao.observeAll(order, options.toSet(), limit = 10).first().map { it.manga.id }

		ListSortOrder.HISTORY.forEach { assertEquals(it.name, setOf(1L, 2L), ids(it).toSet()) }
		assertEquals(listOf(2L, 1L), ids(ListSortOrder.LAST_READ))
		assertEquals(listOf(1L, 2L), ids(ListSortOrder.LONG_AGO_READ))
		assertEquals(listOf(1L), ids(ListSortOrder.LAST_READ, ListFilterOption.Tag(tag)))
		assertEquals(listOf(1L), ids(ListSortOrder.LAST_READ, Macro.FAVORITE))
		assertEquals(listOf(2L), ids(ListSortOrder.LAST_READ, ListFilterOption.NOT_FAVORITE))
		assertEquals(listOf(1L), ids(ListSortOrder.LAST_READ, ListFilterOption.SFW))
		assertEquals(listOf(2L), ids(ListSortOrder.LAST_READ, Macro.COMPLETED))
		assertEquals(listOf(1L), ids(ListSortOrder.LAST_READ, Macro.NEW_CHAPTERS))
		assertEquals(listOf(1L), ids(ListSortOrder.LAST_READ, ListFilterOption.Favorite(1L, FIRST_CATEGORY)))
		assertEquals(emptyList<Long>(), ids(ListSortOrder.LAST_READ, ListFilterOption.Downloaded))
		assertEquals(listOf(2L), ids(ListSortOrder.LAST_READ, ListFilterOption.Source(QuotedSource)))
	}

	@Test
	fun favouritesAreSortedAndFiltered() = runTest {
		fill()
		val dao = db.getFavouritesDao()
		ListSortOrder.FAVORITES.forEach { order ->
			assertEquals(order.name, 1L, dao.observeAll(order, emptySet(), limit = 10).first().single().manga.id)
			assertEquals(order.name, "cover1", dao.findCovers(categoryId = 1L, order).single().url)
			assertEquals(order.name, "cover1", dao.findCovers(order, limit = 5).single().url)
		}
		assertEquals(emptyList<Any>(), dao.findCovers(categoryId = 2L, ListSortOrder.NEWEST))
		assertEquals(emptyList<Any>(), dao.findCovers(ListSortOrder.NEWEST, limit = 0))
		assertEquals(1, dao.observeAll(1L, ListSortOrder.NEWEST, setOf(ListFilterOption.SFW), 10).first().size)
	}

	@Test
	fun feedAndSuggestionsAreFiltered() = runTest {
		fill()
		val options = setOf(ListFilterOption.Tag(tag), ListFilterOption.SFW)
		assertEquals(1L, db.getTracksDao().observeUpdatedManga(10, options).first().single().manga.id)
		assertEquals(1L, db.getTrackLogsDao().observeAll(10, options).first().single().manga.id)
		assertEquals(1L, db.getSuggestionDao().observeAll(10, options).first().single().manga.id)
	}

	@Test
	fun sourcesAreSorted() = runTest {
		val dao = db.getSourcesDao()
		dao.setEnabled("B", isEnabled = true, appVersion = 7)
		dao.setEnabled("A", isEnabled = false, appVersion = 7)
		SourcesSortOrder.entries.forEach { order ->
			assertEquals(order.name, listOf("B"), dao.findAll(enabledOnly = true, order).map(MangaSourceEntity::source))
		}
		val all = dao.observeAll(enabledOnly = false, SourcesSortOrder.ALPHABETIC).first()
		assertEquals(listOf("A" to 7, "B" to 7), all.map { it.source to it.addedIn })
	}

	@Test
	fun statsAreSummedByManga() = runTest {
		fill()
		val dao = db.getStatsDao()
		val durations = dao.getDurationStats(fromDate = 0L, isNsfw = false, favouriteCategories = setOf(1L))
		assertEquals(mapOf(1L to 30L), durations.mapKeys { it.key.id })
		assertEquals(2, dao.findVisibleSince(fromDate = 0L, favouriteCategories = setOf(1L)).size)
	}

	private suspend fun fill() {
		db.getTagsDao().upsert(listOf(tag.toEntity()))
		db.getMangaDao().upsert(manga(1L, "LOCAL", isNsfw = false), listOf(tag.toEntity()))
		db.getMangaDao().upsert(manga(2L, QuotedSource.name, isNsfw = true), emptyList())
		db.getHistoryDao().upsert(listOf(history(1L, percent = 0.5f), history(2L, percent = 1f)))
		db.getFavouritesDao().insert(FavouriteEntity(1L, 1L, sortKey = 0, isPinned = false, createdAt = 1L, deletedAt = 0L))
		db.getTracksDao().upsert(TrackEntity(1L, 1L, newChapters = 2, 1L, 1L, TrackEntity.RESULT_HAS_UPDATE, null))
		db.getTrackLogsDao().insert(TrackLogEntity(mangaId = 1L, chapters = "1", createdAt = 1L, isUnread = true))
		db.getSuggestionDao().upsert(SuggestionEntity(1L, relevance = 1f))
		db.getStatsDao().upsert(StatsEntity(1L, startedAt = 1L, duration = 10L, pages = 1))
		db.getStatsDao().upsert(StatsEntity(1L, startedAt = 2L, duration = 20L, pages = 1))
	}

	private fun manga(id: Long, source: String, isNsfw: Boolean) = MangaEntity(
		id = id,
		title = "Manga $id",
		altTitles = null,
		url = "url$id",
		publicUrl = "url$id",
		rating = -1f,
		isNsfw = isNsfw,
		contentRating = null,
		coverUrl = "cover$id",
		largeCoverUrl = null,
		state = null,
		authors = null,
		source = source,
	)

	private fun history(id: Long, percent: Float) = HistoryEntity(
		mangaId = id,
		createdAt = id,
		updatedAt = id,
		chapterId = 1L,
		page = 0,
		scroll = 0f,
		percent = percent,
		deletedAt = 0L,
		chaptersCount = 1,
	)

	/** Lays the database out as the released app does, by the schema that was saved with it. */
	private fun createFromSchema() {
		val schema = JSONObject(File("schemas/${MangaDatabase::class.qualifiedName}/$DATABASE_VERSION.json").readText())
			.getJSONObject("database")
		val tables = schema.getJSONArray("entities").map { it as JSONObject }.flatMap { table ->
			val statements = listOf(table) + table.optJSONArray("indices")?.map { it as JSONObject }.orEmpty()
			statements.map { it.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")) }
		}
		val setup = schema.getJSONArray("setupQueries").map(Any::toString)
		val manga = "INSERT INTO manga (manga_id, title, url, public_url, rating, nsfw, cover_url, source) " +
			"VALUES (1, 'Kept', '', '', 0, 0, '', 'LOCAL')"
		BundledSQLiteDriver().open(file.path).use { connection ->
			(tables + setup + manga + "PRAGMA user_version = $DATABASE_VERSION").forEach(connection::execSQL)
		}
	}

	private object QuotedSource : MangaSource {
		override val name = "It's a source"
	}

	private companion object {

		const val FIRST_CATEGORY = "Read later"
	}
}
