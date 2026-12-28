package io.github.sanketdebnath.engawa.search.ui.multi

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.model.displayTitle
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import io.github.sanketdebnath.engawa.search.domain.SearchKind

/** What one place answered. The history and favourites have a [titleRes] instead of a source. */
@Immutable
data class SourceResult(
	val titleRes: StringResource?,
	val source: MangaSource,
	val listFilter: MangaListFilter?,
	val sortOrder: SortOrder?,
	val list: List<MangaListModel>,
	val error: Throwable?,
) {

	val key: String
		get() = "${titleRes?.key}/${source.name}"

	@Composable
	fun displayTitle(): String = if (titleRes != null) stringResource(titleRes) else source.displayTitle()
}

/** @param manga what [result] found first. Empty when all of it is shown elsewhere. */
@Immutable
data class ResultGroup(
	val result: SourceResult,
	val manga: List<MergedManga>,
)

/** @param chapters how many chapters are stored on the device, or null if that is not known */
@Immutable
data class MangaVersion(
	val item: MangaListModel,
	val chapters: Int?,
	val isRead: Boolean,
)

@Immutable
data class SearchResultsState(
	val best: MergedManga? = null,
	val bestVersions: List<MangaVersion> = emptyList(),
	val groups: List<ResultGroup> = emptyList(),
	val failed: List<SourceResult> = emptyList(),
	val manga: List<MergedManga> = emptyList(),
	val isLoading: Boolean = true,
	val canSearchDisabled: Boolean = false,
)

/** Shows every manga once: as the best match, or under the first place that found it. */
fun arrangeResults(results: List<SourceResult>, query: String, kind: SearchKind): SearchResultsState {
	val answers = results.distinctBy { it.key }
	val merged = mergeSameManga(answers.flatMap { it.list })
	val best = when (kind) {
		SearchKind.SIMPLE,
		SearchKind.TITLE -> merged.findBestMatch(query)

		// The query is not a title here, so no title can match it
		SearchKind.AUTHOR,
		SearchKind.TAG -> null
	}
	val mergedById = merged.associateBy { it.id }
	val shownIds = HashSet<Long>(merged.size)
	best?.let { shownIds.add(it.id) }
	return SearchResultsState(
		best = best,
		groups = answers.filter { it.list.isNotEmpty() }.map { result ->
			ResultGroup(result, result.list.mapNotNull { mergedById[it.id] }.filter { shownIds.add(it.id) })
		},
		failed = answers.filter { it.error != null },
		manga = if (best == null) merged else listOf(best) + (merged - best),
	)
}
