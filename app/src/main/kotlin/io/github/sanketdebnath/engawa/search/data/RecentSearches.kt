package io.github.sanketdebnath.engawa.search.data

import android.app.SearchManager
import android.content.Context
import android.database.Cursor
import io.github.sanketdebnath.engawa.search.domain.SearchHistory
import io.github.sanketdebnath.engawa.search.ui.MangaSuggestionsProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** The searches that Android itself keeps for an app. */
class RecentSearches(private val context: Context) : SearchHistory {

	private val suggestions = MangaSuggestionsProvider.createSuggestions(context)

	override suspend fun find(query: String, limit: Int): List<String> = withContext(Dispatchers.IO) {
		buildList {
			query("${SearchManager.SUGGEST_COLUMN_QUERY} LIKE ?", "%$query%", "date DESC")?.use { cursor ->
				val column = cursor.getColumnIndexOrThrow(SearchManager.SUGGEST_COLUMN_QUERY)
				while (size < limit && currentCoroutineContext().isActive && cursor.moveToNext()) {
					add(cursor.getString(column))
				}
			}
		}
	}

	override fun save(query: String) = suggestions.saveRecentQuery(query, null)

	override suspend fun delete(query: String) {
		withContext(Dispatchers.IO) {
			context.contentResolver.delete(MangaSuggestionsProvider.URI, "display1 = ?", arrayOf(query))
		}
	}

	override suspend fun clear() = withContext(Dispatchers.IO) { suggestions.clearHistory() }

	override suspend fun count(): Int = withContext(Dispatchers.IO) {
		query(selection = null, argument = null, order = null)?.use { it.count } ?: 0
	}

	private fun query(selection: String?, argument: String?, order: String?): Cursor? = context.contentResolver.query(
		MangaSuggestionsProvider.QUERY_URI,
		arrayOf(SearchManager.SUGGEST_COLUMN_QUERY),
		selection,
		// The provider reads the first argument even without a selection
		arrayOf(argument),
		order,
	)
}
