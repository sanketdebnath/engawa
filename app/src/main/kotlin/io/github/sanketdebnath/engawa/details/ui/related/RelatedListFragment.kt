package io.github.sanketdebnath.engawa.details.ui.related

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.genreNames
import io.github.sanketdebnath.engawa.library.ui.LibraryAction
import io.github.sanketdebnath.engawa.library.ui.LibraryFragment
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.list.ui.config.ListConfigSection
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel

@AndroidEntryPoint
class RelatedListFragment : LibraryFragment() {

	override val viewModel by viewModels<RelatedListHiltViewModel>()
	override val actions = listOf(LibraryAction.FAVOURITE, LibraryAction.DOWNLOAD, LibraryAction.SHARE)
	override val listConfigSection = ListConfigSection.General
	override val isExploreOffered = false
	override val isRefreshable = true
	override val hasDetailsPane = true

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
