package io.github.sanketdebnath.engawa.tracker.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.fragment.app.viewModels
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.library.ui.FeedHiltViewModel
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.SectionFragment
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.clear_feed
import io.github.sanketdebnath.engawa.ui.resources.feed_check_now
import io.github.sanketdebnath.engawa.ui.resources.feed_show_covers
import io.github.sanketdebnath.engawa.ui.resources.ic_clear_all
import io.github.sanketdebnath.engawa.ui.resources.ic_images
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_updated
import io.github.sanketdebnath.engawa.ui.resources.updated
import org.jetbrains.compose.resources.stringResource

@AndroidEntryPoint
class FeedDeckFragment : SectionFragment(), FeedListener {

	private val viewModel by viewModels<FeedHiltViewModel>()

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
				LibraryMenuItem(stringResource(Res.string.feed_check_now), Res.drawable.ic_refresh) { viewModel.update() },
				LibraryMenuItem(stringResource(Res.string.feed_show_covers), Res.drawable.ic_images, isHeaderEnabled) {
					viewModel.setHeaderEnabled(!isHeaderEnabled)
				},
				LibraryMenuItem(stringResource(Res.string.clear_feed), Res.drawable.ic_clear_all) {
					requireContext().confirmClearFeed(viewModel)
				},
				LibraryMenuItem(stringResource(Res.string.updated), Res.drawable.ic_updated){ router.openMangaUpdates() },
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
