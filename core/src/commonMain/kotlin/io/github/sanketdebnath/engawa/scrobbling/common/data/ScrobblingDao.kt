package io.github.sanketdebnath.engawa.scrobbling.common.data

import androidx.room.*
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import io.github.sanketdebnath.engawa.core.db.entity.MangaWithTags

/** How many chapters the history knows for a manga. */
class ChapterTotal(
	@ColumnInfo(name = "manga_id") val mangaId: Long,
	@ColumnInfo(name = "chapters") val chapters: Int,
)

@Dao
abstract class ScrobblingDao {

	@Query("SELECT * FROM scrobblings WHERE scrobbler = :scrobbler AND manga_id = :mangaId")
	abstract suspend fun find(scrobbler: Int, mangaId: Long): ScrobblingEntity?

	@Query("SELECT * FROM scrobblings WHERE scrobbler = :scrobbler AND manga_id = :mangaId")
	abstract fun observe(scrobbler: Int, mangaId: Long): Flow<ScrobblingEntity?>

	@Query("SELECT * FROM scrobblings WHERE scrobbler = :scrobbler")
	abstract fun observe(scrobbler: Int): Flow<List<ScrobblingEntity>>

	@Query("SELECT COUNT(DISTINCT manga_id) FROM scrobblings WHERE scrobbler = :scrobbler")
	abstract fun observeMangaCount(scrobbler: Int): Flow<Int>

	@Transaction
	@Query("SELECT manga.* FROM manga WHERE manga.manga_id IN (SELECT manga_id FROM scrobblings WHERE scrobbler = :scrobbler) LIMIT :limit")
	abstract fun observeTracked(scrobbler: Int, limit: Int): Flow<List<MangaWithTags>>

	/** Favourites and history without an entry here, read from the database so that it holds offline. */
	@Transaction
	@Query(
		"""SELECT manga.* FROM manga
		LEFT JOIN history ON history.manga_id = manga.manga_id AND history.deleted_at = 0
		WHERE (history.manga_id IS NOT NULL OR manga.manga_id IN (SELECT manga_id FROM favourites WHERE deleted_at = 0))
		AND manga.manga_id NOT IN (SELECT manga_id FROM scrobblings WHERE scrobbler = :scrobbler)
		ORDER BY history.updated_at DESC LIMIT :limit""",
	)
	abstract fun observeUntracked(scrobbler: Int, limit: Int): Flow<List<MangaWithTags>>

	@Query(
		"""SELECT manga_id, chapters FROM history
		WHERE deleted_at = 0 AND manga_id IN (SELECT manga_id FROM scrobblings WHERE scrobbler = :scrobbler)""",
	)
	abstract fun observeChapterTotals(scrobbler: Int): Flow<List<ChapterTotal>>

	@Upsert
	abstract suspend fun upsert(entity: ScrobblingEntity)

	@Query("DELETE FROM scrobblings WHERE scrobbler = :scrobbler AND manga_id = :mangaId")
	abstract suspend fun delete(scrobbler: Int, mangaId: Long)

	@Query("SELECT * FROM scrobblings ORDER BY scrobbler LIMIT :limit OFFSET :offset")
	protected abstract suspend fun findAll(offset: Int, limit: Int): List<ScrobblingEntity>

	fun dumpEnabled(): Flow<ScrobblingEntity> = flow {
		val window = 10
		var offset = 0
		while (currentCoroutineContext().isActive) {
			val list = findAll(offset, window)
			if (list.isEmpty()) {
				break
			}
			offset += window
			list.forEach { emit(it) }
		}
	}
}
