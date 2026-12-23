package org.koitharu.kotatsu.details.ui.dialog

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.parcelable.ParcelableMangaTags
import org.koitharu.kotatsu.core.nav.AppRouter
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeSheet
import org.koitharu.kotatsu.core.util.ext.requireParcelable
import org.koitharu.kotatsu.core.util.ext.withArgs
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.search.domain.SearchKind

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
