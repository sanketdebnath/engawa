package io.github.sanketdebnath.engawa.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.sanketdebnath.engawa.desktop.network.Sources
import okio.IOException
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder

/** The manga of one website, loaded part by part. */
class SourceList(val source: ParserMangaSource, private val sources: Sources) {

	val orders: List<SortOrder> = sources.sortOrders(source).sorted()
	val canSearch: Boolean = sources.canSearch(source)
	val domain: String = sources.domain(source)

	var order by mutableStateOf(if (SortOrder.POPULARITY in orders) SortOrder.POPULARITY else orders.first())
	var chosen by mutableStateOf<Long?>(null)

	/** Null until the first answer. */
	var items by mutableStateOf<List<Manga>?>(null)
		private set
	var error by mutableStateOf<IOException?>(null)
		private set

	private val details = HashMap<Long, Manga>()
	private var request: Pair<SortOrder, String>? = null
	private var isComplete = false
	private var isLoading = false

	/** Loads the first part, unless this very list is there already. */
	suspend fun show(query: String) {
		val wanted = order to query.trim()
		if (request == wanted && items != null) {
			return
		}
		request = wanted
		items = null
		isComplete = false
		// The request for the list before was cancelled or has lost its place
		isLoading = false
		loadMore()
	}

	suspend fun loadMore() {
		val current = request
		if (isLoading || isComplete || current == null) {
			return
		}
		isLoading = true
		error = null
		val known = items.orEmpty()
		try {
			val loaded = sources.list(source, known.size, current.first, current.second)
			if (request !== current) {
				return
			}
			val all = (known + loaded).distinctBy { it.id }
			// Some websites answer with their last page again and again
			isComplete = all.size == known.size
			items = all
		} catch (e: IOException) {
			if (request === current) {
				error = e
			}
		} finally {
			if (request === current) {
				isLoading = false
			}
		}
	}

	suspend fun details(manga: Manga): Manga = details[manga.id]
		?: sources.details(manga).also { details[manga.id] = it }
}
