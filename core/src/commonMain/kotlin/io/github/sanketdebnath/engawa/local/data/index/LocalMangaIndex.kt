package io.github.sanketdebnath.engawa.local.data.index

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.github.sanketdebnath.engawa.core.db.MangaDatabase
import io.github.sanketdebnath.engawa.core.db.inTransaction
import io.github.sanketdebnath.engawa.core.parser.MangaDataRepository
import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.local.data.input.LocalMangaParser
import io.github.sanketdebnath.engawa.local.domain.model.LocalManga
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import java.io.File

/** @param findAll reads every manga in the storage */
class LocalMangaIndex(
	private val mangaDataRepository: MangaDataRepository,
	private val db: MangaDatabase,
	private val store: KeyValueStore,
	private val findAll: () -> Flow<LocalManga>,
) : FlowCollector<LocalManga?> {

	private val mutex = Mutex()

	private var currentVersion: Int
		get() = store.getInt(KEY_VERSION, 0)
		set(value) = store.edit { putInt(KEY_VERSION, value) }

	override suspend fun emit(value: LocalManga?) {
		if (value != null) {
			put(value)
		}
	}

	suspend fun update() = mutex.withLock {
		db.inTransaction {
			val dao = db.getLocalMangaIndexDao()
			dao.clear()
			findAll().collect { upsert(it) }
		}
		currentVersion = VERSION
	}

	suspend fun updateIfRequired() {
		if (isUpdateRequired()) {
			update()
		}
	}

	suspend fun get(mangaId: Long, withDetails: Boolean): LocalManga? {
		updateIfRequired()
		var path = db.getLocalMangaIndexDao().findPath(mangaId)
		if (path == null && mutex.isLocked) { // wait for updating complete
			path = mutex.withLock { db.getLocalMangaIndexDao().findPath(mangaId) }
		}
		if (path == null) {
			return null
		}
		return runCatchingCancellable {
			LocalMangaParser(File(path)).getManga(withDetails)
		}.onFailure {
			it.printStackTraceDebug()
		}.getOrNull()
	}

	suspend fun count(): Int {
		updateIfRequired()
		return db.getLocalMangaIndexDao().count()
	}

	suspend operator fun contains(mangaId: Long): Boolean {
		return db.getLocalMangaIndexDao().findPath(mangaId) != null
	}

	suspend fun put(manga: LocalManga) = mutex.withLock {
		db.inTransaction {
			upsert(manga)
		}
	}

	suspend fun delete(mangaId: Long) {
		db.getLocalMangaIndexDao().delete(mangaId)
	}

	suspend fun getAvailableTags(skipNsfw: Boolean): List<String> {
		val dao = db.getLocalMangaIndexDao()
		return if (skipNsfw) {
			dao.findTags(isNsfw = false)
		} else {
			dao.findTags()
		}
	}

	private suspend fun upsert(manga: LocalManga) {
		mangaDataRepository.storeManga(manga.manga, replaceExisting = true)
		db.getLocalMangaIndexDao().upsert(manga.toEntity())
	}

	private fun LocalManga.toEntity() = LocalMangaIndexEntity(
		mangaId = manga.id,
		path = file.path,
	)

	private fun isUpdateRequired() = currentVersion < VERSION

	companion object {

		private const val KEY_VERSION = "ver"
		private const val VERSION = 1
	}
}
