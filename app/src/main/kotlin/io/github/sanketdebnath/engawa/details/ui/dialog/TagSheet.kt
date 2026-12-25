package io.github.sanketdebnath.engawa.details.ui.dialog

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableMangaTags
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeSheet
import io.github.sanketdebnath.engawa.core.util.ext.requireParcelable
import io.github.sanketdebnath.engawa.core.util.ext.withArgs
import org.koitharu.kotatsu.parsers.model.MangaTag
import io.github.sanketdebnath.engawa.search.domain.SearchKind

/** Finds more manga with a genre. Its name comes from the source, so it is only ever shown as plain text. */
@AndroidEntryPoint
class TagSheet : ComposeSheet() {

	private val viewModel by viewModels<LibraryMatchesViewModel>()
	private lateinit var genre: MangaTag

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		genre = requireArguments().requireParcelable<ParcelableMangaTags>(KEY_TAG).tags.first()
	}

	@Composable
	override fun Content() {
		val matches by viewModel.matches.collectAsStateWithLifecycle()
		SearchChoices(
			title = genre.title,
			source = genre.source,
			matches = matches,
			matchesText = R.plurals.sheet_genre_in_library,
			onSourceClick = {
				router.openList(genre)
				dismiss()
			},
			onEverywhereClick = {
				router.openSearch(genre.title, SearchKind.TAG)
				dismiss()
			},
		)
	}

	companion object {

		private const val KEY_TAG = "tag"

		fun create(tag: MangaTag) = TagSheet().withArgs(3) {
			putParcelable(KEY_TAG, ParcelableMangaTags(setOf(tag)))
			putString(AppRouter.KEY_QUERY, tag.title)
			putSerializable(AppRouter.KEY_KIND, SearchKind.TAG)
		}
	}
}
