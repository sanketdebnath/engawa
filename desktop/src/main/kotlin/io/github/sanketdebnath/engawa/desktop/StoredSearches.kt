package io.github.sanketdebnath.engawa.desktop

import io.github.sanketdebnath.engawa.core.prefs.KeyValueStore
import io.github.sanketdebnath.engawa.search.domain.SearchHistory

private const val KEY_SEARCHES = "searches"

/** As many as Android keeps for an app. */
private const val MAX_COUNT = 250

/** The last searches, one per line. */
class StoredSearches(private val store: KeyValueStore) : SearchHistory {

	private val all: List<String>
		get() = store.getString(KEY_SEARCHES, null)?.lines().orEmpty()

	override suspend fun find(query: String, limit: Int): List<String> =
		all.filter { it.contains(query, ignoreCase = true) }.take(limit)

	@Synchronized
	override fun save(query: String) {
		val line = query.lines().joinToString(" ").trim()
		if (line.isNotEmpty()) write(listOf(line) + (all - line))
	}

	override suspend fun delete(query: String) = remove(query)

	override suspend fun clear() = write(emptyList())

	override suspend fun count(): Int = all.size

	@Synchronized
	private fun remove(query: String) = write(all - query)

	private fun write(searches: List<String>) = store.edit {
		putString(KEY_SEARCHES, searches.take(MAX_COUNT).joinToString("\n").ifEmpty { null })
	}
}
