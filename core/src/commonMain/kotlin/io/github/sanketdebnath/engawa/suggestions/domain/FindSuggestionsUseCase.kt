package io.github.sanketdebnath.engawa.suggestions.domain

import io.github.sanketdebnath.engawa.core.model.distinctById
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.parser.MangaRepository
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.util.ext.printStackTraceDebug
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.history.data.HistoryRepository
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.SortOrder
import org.koitharu.kotatsu.parsers.util.almostEquals
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import kotlin.math.pow

/**
 * Replaces the stored suggestions by manga that share genres with what was read and kept last.
 *
 * @param getSources where to look, in this order
 * @param onSourceFailed told why a source is left out
 */
class FindSuggestionsUseCase(
	private val suggestionRepository: SuggestionRepository,
	private val historyRepository: HistoryRepository,
	private val favouritesRepository: FavouritesRepository,
	private val settings: AppSettings,
	private val openSource: (MangaSource) -> MangaRepository,
	private val getSources: suspend () -> List<MangaSource>,
	private val onSourceFailed: suspend (Throwable) -> Unit = {},
) {

	/** What is stored now, or null if there was nothing to go by and the old suggestions stay. */
	suspend operator fun invoke(): List<MangaSuggestion>? {
		val seed = (historyRepository.getList(0, 20) + favouritesRepository.getLastManga(20)).distinctById()
		val sources = getSources()
		if (seed.isEmpty() || sources.isEmpty()) {
			return null
		}
		val blacklist = tagsBlacklist()
		val tags = seed.flatMap { it.tags.map { x -> x.title } }
			.groupingBy { it }.eachCount().entries
			.sortedByDescending { it.value }
			.take(MAX_TAGS)
			.map { it.key }
		val semaphore = Semaphore(MAX_PARALLELISM)
		val suggestions = channelFlow {
			for (source in sources) {
				if (source.isNsfw() && (settings.isSuggestionsExcludeNsfw || settings.isNsfwContentDisabled)) {
					continue
				}
				launch {
					semaphore.withPermit {
						send(getList(source, tags, blacklist))
					}
				}
			}
		}.transform { list -> list.forEach { emit(it) } }
			.take(MAX_RAW_RESULTS)
			.map { manga -> MangaSuggestion(manga, computeRelevance(manga.tags, tags)) }
			.toList()
			.sortedBy { it.relevance }
			.take(MAX_RESULTS)
		suggestionRepository.replace(suggestions)
		return suggestions
	}

	fun tagsBlacklist() = TagsBlacklist(settings.suggestionsTagsBlacklist, TAG_EQ_THRESHOLD)

	private suspend fun getList(
		source: MangaSource,
		tags: List<String>,
		blacklist: TagsBlacklist,
	): List<Manga> = runCatchingCancellable {
		val repository = openSource(source)
		val availableOrders = repository.sortOrders
		val order = preferredSortOrders.first { it in availableOrders }
		val availableTags = repository.getFilterOptions().availableTags
		val tag = tags.firstNotNullOfOrNull { title ->
			availableTags.find { x -> x !in blacklist && x.title.almostEquals(title, TAG_EQ_THRESHOLD) }
		}
		val list = repository.getList(
			offset = 0,
			order = order,
			filter = MangaListFilter(tags = setOfNotNull(tag)),
		).toMutableList()
		if (settings.isSuggestionsExcludeNsfw) {
			list.removeAll { it.isNsfw() }
		}
		if (blacklist.isNotEmpty()) {
			list.removeAll { manga -> manga in blacklist }
		}
		list.shuffle()
		list.take(MAX_SOURCE_RESULTS)
	}.onFailure { e ->
		onSourceFailed(e)
		e.printStackTraceDebug()
	}.getOrDefault(emptyList())

	/** From 0 to 1. */
	private fun computeRelevance(mangaTags: Set<MangaTag>, allTags: List<String>): Float {
		val maxWeight = (allTags.size + allTags.size + 1 - mangaTags.size) * mangaTags.size / 2.0
		val weight = mangaTags.sumOf { tag ->
			val index = allTags.indexOfFirst { it.almostEquals(tag.title, TAG_EQ_THRESHOLD) }
			if (index < 0) 0 else allTags.size - index
		}
		return (weight / maxWeight).pow(2.0).toFloat()
	}

	private companion object {

		const val MAX_TAGS = 10
		const val MAX_RESULTS = 160
		const val MAX_PARALLELISM = 3
		const val MAX_SOURCE_RESULTS = 20
		const val MAX_RAW_RESULTS = 280
		const val TAG_EQ_THRESHOLD = 0.4f

		val preferredSortOrders = listOf(
			SortOrder.UPDATED,
			SortOrder.NEWEST,
			SortOrder.POPULARITY,
			SortOrder.RATING,
		)
	}
}
