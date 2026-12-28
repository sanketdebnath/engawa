package io.github.sanketdebnath.engawa.search.ui.suggestion

import androidx.compose.runtime.Stable
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.search.domain.SearchKind
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.MangaTag

/** Where the choices in the search lead. */
@Stable
interface SearchNavigator {

	/** Opens a pasted link, or searches every source. */
	fun submit(query: String, kind: SearchKind = SearchKind.SIMPLE)

	fun openManga(manga: MangaListModel)

	fun openGenre(tag: MangaTag)

	fun openSource(source: MangaSource)
}
