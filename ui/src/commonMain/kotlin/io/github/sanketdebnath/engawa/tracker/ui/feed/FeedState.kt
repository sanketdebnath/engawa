package io.github.sanketdebnath.engawa.tracker.ui.feed

import androidx.compose.runtime.Immutable
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.ListHeader
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.list.ui.model.QuickFilter
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.UpdatedMangaHeader

@Immutable
data class FeedGroup(
	val header: ListHeader?,
	val items: List<FeedItem>,
)

/** @param message what to show instead of the log: loading, empty or an error */
@Immutable
data class FeedState(
	val filters: List<ChipsView.ChipModel>,
	val updated: List<MangaListModel>,
	val groups: List<FeedGroup>,
	val message: ListModel?,
)

fun List<ListModel>.toFeedState(): FeedState {
	val groups = ArrayList<FeedGroup>()
	var header: ListHeader? = null
	var items = ArrayList<FeedItem>()
	fun closeGroup() {
		if (items.isNotEmpty()) {
			groups += FeedGroup(header, items)
			items = ArrayList()
		}
	}
	for (model in this) {
		when (model) {
			is ListHeader -> {
				closeGroup()
				header = model
			}

			is FeedItem -> items += model
		}
	}
	closeGroup()
	return FeedState(
		filters = firstNotNullOfOrNull { it as? QuickFilter }?.items.orEmpty(),
		updated = firstNotNullOfOrNull { it as? UpdatedMangaHeader }?.list.orEmpty().distinctBy { it.id },
		groups = groups,
		message = firstOrNull { it is LoadingState || it is EmptyState || it is ErrorState },
	)
}
