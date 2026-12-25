package io.github.sanketdebnath.engawa.details.ui.dialog

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.MangaSource
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaSource
import io.github.sanketdebnath.engawa.search.domain.SearchKind

/** Finds more manga by an author. */
@AndroidEntryPoint
class AuthorSheet : ComposeSheet() {

	private val viewModel by viewModels<LibraryMatchesViewModel>()
	private lateinit var author: String
	private lateinit var source: MangaSource

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		author = checkNotNull(requireArguments().getString(AppRouter.KEY_QUERY))
		source = MangaSource(requireArguments().getString(AppRouter.KEY_SOURCE))
	}

	@Composable
	override fun Content() {
		val matches by viewModel.matches.collectAsStateWithLifecycle()
		SearchChoices(
			title = author,
			source = source,
			matches = matches,
			matchesText = R.plurals.sheet_author_in_library,
			onSourceClick = {
				router.openList(source, MangaListFilter(author = author), null)
				dismiss()
			},
			onEverywhereClick = {
				router.openSearch(author, SearchKind.AUTHOR)
				dismiss()
			},
		)
	}

	companion object {

		fun create(author: String, source: MangaSource) = AuthorSheet().withArgs(3) {
			putString(AppRouter.KEY_QUERY, author)
			putString(AppRouter.KEY_SOURCE, source.name)
			putSerializable(AppRouter.KEY_KIND, SearchKind.AUTHOR)
		}
	}
}
