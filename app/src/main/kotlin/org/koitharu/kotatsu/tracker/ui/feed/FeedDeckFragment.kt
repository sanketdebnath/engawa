package org.koitharu.kotatsu.tracker.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.R
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.library.ui.LibraryMenuItem
import org.koitharu.kotatsu.library.ui.SectionFragment
import org.koitharu.kotatsu.list.domain.ListFilterOption
import org.koitharu.kotatsu.list.ui.model.MangaListModel
import org.koitharu.kotatsu.tracker.ui.feed.model.FeedItem

@AndroidEntryPoint
class FeedDeckFragment : SectionFragment(), FeedListener {

	private val viewModel by viewModels<FeedViewModel>()

	@Composable
	override fun Section() {
		val content by viewModel.content.collectAsStateWithLifecycle()
		val isRunning by viewModel.isRunning.collectAsStateWithLifecycle()
		val isHeaderEnabled by viewModel.isHeaderEnabled.collectAsStateWithLifecycle()
		EventEffects(viewModel.onError, viewModel.onActionDone)
		FeedScreen(
			content = content,
			isRefreshing = isRunning,
			menu = listOf(
				LibraryMenuItem(stringResource(R.string.feed_check_now), R.drawable.ic_sync) { viewModel.update() },
				LibraryMenuItem(stringResource(R.string.feed_show_covers), R.drawable.ic_images, isHeaderEnabled) {
					viewModel.setHeaderEnabled(!isHeaderEnabled)
				},
				LibraryMenuItem(stringResource(R.string.clear_feed), R.drawable.ic_clear_all) {
					FeedMenuProvider(requireView(), viewModel).showClearFeedDialog()
				},
				LibraryMenuItem(stringResource(R.string.updated), R.drawable.ic_updated) { router.openMangaUpdates() },
			) + commonMenu(),
			scrollToStart = scrollToStartRequests,
			listener = this,
		)
	}

	override fun onRefresh() = viewModel.update()

	override fun onLoadMore() = viewModel.requestMoreItems()

	override fun onFilterClick(option: ListFilterOption) = viewModel.toggleFilterOption(option)

	override fun onReadClick(item: MangaListModel) = router.openReader(item.toMangaWithOverride())

	override fun onDetailsClick(item: MangaListModel) = router.openDetails(item.toMangaWithOverride())

	override fun onItemClick(item: FeedItem) {
		viewModel.onItemClick(item)
		router.openDetails(item.toMangaWithOverride())
	}
}
