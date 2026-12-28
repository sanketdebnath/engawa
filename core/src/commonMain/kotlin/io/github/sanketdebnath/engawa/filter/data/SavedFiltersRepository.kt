package io.github.sanketdebnath.engawa.filter.data

import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val FILTER_PREFIX = "__pf_"

/** @param storeOf the settings of a source, which hold its filters too */
class SavedFiltersRepository(private val storeOf: (MangaSource) -> KeyValueStore) {

	fun observeAll(source: MangaSource): Flow<List<PersistableFilter>> = storeOf(source).changes
		.onStart { emit(null) }
		.map { getAll(source) }
		.distinctUntilChanged()
		.flowOn(Dispatchers.Default)

	suspend fun getAll(source: MangaSource): List<PersistableFilter> = withContext(Dispatchers.Default) {
		val store = storeOf(source)
		store.all.keys.filter { it.startsWith(FILTER_PREFIX) }.mapNotNull { store.load(it) }
	}

	suspend fun save(source: MangaSource, name: String, filter: MangaListFilter) =
		save(PersistableFilter(name = name, source = source, filter = filter))

	suspend fun save(filter: PersistableFilter) = withContext(Dispatchers.Default) {
		val json = Json.encodeToString(filter)
		storeOf(filter.source).edit { putString(key(filter.id), json) }
	}

	suspend fun rename(source: MangaSource, id: Int, newName: String) = withContext(Dispatchers.Default) {
		val store = storeOf(source)
		val renamed = store.load(key(id))?.copy(name = newName) ?: return@withContext
		val json = Json.encodeToString(renamed)
		store.edit {
			remove(key(id))
			putString(key(renamed.id), json)
		}
	}

	suspend fun delete(source: MangaSource, id: Int) = withContext(Dispatchers.Default) {
		storeOf(source).edit { remove(key(id)) }
	}

	private fun KeyValueStore.load(key: String): PersistableFilter? {
		val json = getString(key, null) ?: return null
		return try {
			Json.decodeFromString<PersistableFilter>(json)
		} catch (e: SerializationException) {
			e.printStackTraceDebug()
			null
		}
	}

	private fun key(id: Int) = FILTER_PREFIX + id
}
