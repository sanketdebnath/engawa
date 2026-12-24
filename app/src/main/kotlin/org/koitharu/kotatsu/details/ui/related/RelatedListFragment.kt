package org.koitharu.kotatsu.details.ui.related

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.model.genreNames
import org.koitharu.kotatsu.library.ui.LibraryAction
import org.koitharu.kotatsu.library.ui.LibraryFragment
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.list.ui.config.ListConfigSection
import org.koitharu.kotatsu.list.ui.model.MangaListModel

@AndroidEntryPoint
class RelatedListFragment : LibraryFragment() {

	override val viewModel by viewModels<RelatedListViewModel>()
	override val actions = listOf(LibraryAction.FAVOURITE, LibraryAction.DOWNLOAD, LibraryAction.SHARE)
	override val listConfigSection = ListConfigSection.General
	override val isExploreOffered = false
	override val isRefreshable = true

	@Composable
	override fun title() = stringResource(R.string.browse_related)

	@Composable
	override fun sectionMenu() = emptyList<LibraryMenuItem>()

	/** Says why the manga is here, as far as its genres tell. */
	@Composable
	override fun caption(item: MangaListModel): String? {
		val shared = viewModel.sharedGenres(item.manga)
		return when (shared.size) {
			0 -> item.manga.genreNames.take(3).joinToString().ifEmpty { null }
			1 -> stringResource(R.string.browse_shares, shared[0])
			else -> stringResource(R.string.browse_shares_two, shared[0], shared[1])
		}
	}

	override fun onLoadMore() = Unit

	override fun onRemove(items: List<MangaListModel>) = Unit
}
