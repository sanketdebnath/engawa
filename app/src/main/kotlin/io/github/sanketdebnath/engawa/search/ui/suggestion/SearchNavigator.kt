package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.runtime.Stable
import androidx.core.net.toUri
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.parser.MangaLinkResolver
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.search.domain.SearchKind

/** Where the choices in the search overlay lead. */
@Stable
class SearchNavigator(
	private val router: AppRouter,
	private val viewModel: SearchSuggestionViewModel,
	private val onClose: () -> Unit,
) {

	/** Opens a pasted link, or searches every source. */
	fun submit(query: String, kind: SearchKind = SearchKind.SIMPLE) {
		if (query.isBlank()) {
			return
		}
		if (kind == SearchKind.SIMPLE && MangaLinkResolver.isValidLink(query)) {
			router.openDetails(query.toUri())
		} else {
			router.openSearch(query, kind)
			viewModel.saveQuery(query)
		}
		onClose()
	}

	// These keep the overlay open, so that going back returns to the results

	fun openManga(manga: MangaListModel) = router.openDetails(manga.toMangaWithOverride())

	fun openGenre(tag: MangaTag) = router.openSearch(tag.title, SearchKind.TAG)

	fun openSource(source: MangaSource) = router.openList(source, null, null)
}
