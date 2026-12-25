package io.github.sanketdebnath.engawa.tracker.ui.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.FastScroller
import io.github.sanketdebnath.engawa.core.ui.compose.PressableSurface
import io.github.sanketdebnath.engawa.core.ui.compose.glassSource
import io.github.sanketdebnath.engawa.core.ui.compose.hidesMainBar
import io.github.sanketdebnath.engawa.library.ui.Cover
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.FailedDeck
import io.github.sanketdebnath.engawa.library.ui.FilterChips
import io.github.sanketdebnath.engawa.library.ui.HeaderListener
import io.github.sanketdebnath.engawa.library.ui.LibraryHeader
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.list.domain.ListFilterOption
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem

private const val LOAD_MORE_DISTANCE = 6

interface FeedListener : HeaderListener {

	fun onRefresh()

	fun onLoadMore()

	fun onFilterClick(option: ListFilterOption)

	fun onReadClick(item: MangaListModel)

	fun onDetailsClick(item: MangaListModel)

	fun onItemClick(item: FeedItem)
}

@Composable
fun FeedScreen(
	content: List<ListModel>,
	isRefreshing: Boolean,
	menu: List<LibraryMenuItem>,
	scrollToStart: Flow<Unit>,
	listener: FeedListener,
) {
	val state = remember(content) { content.toFeedState() }
	val listState = rememberLazyListState()
	LaunchedEffect(scrollToStart) { scrollToStart.collect { listState.animateScrollToItem(0) } }
	LaunchedEffect(listState, state) {
		snapshotFlow {
			val layout = listState.layoutInfo
			(layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - LOAD_MORE_DISTANCE
		}.distinctUntilChanged().collect { isNearEnd -> if (isNearEnd) listener.onLoadMore() }
	}
	val insets = WindowInsets.systemBars.asPaddingValues()
	val direction = LocalLayoutDirection.current
	Surface(
		Modifier
			.fillMaxSize()
			.glassSource(),
		color = MaterialTheme.colorScheme.surface,
	) {
		Column(
			Modifier.padding(
				start = insets.calculateStartPadding(direction),
				end = insets.calculateEndPadding(direction),
				top = insets.calculateTopPadding(),
			),
		) {
			LibraryHeader(stringResource(R.string.feed), menu, isGrid = null, listener)
			PullToRefreshBox(isRefreshing, listener::onRefresh, Modifier.fillMaxSize()) {
				val context = LocalContext.current
				val contentPadding = PaddingValues(top = 4.dp, bottom = insets.calculateBottomPadding() + 16.dp)
				LazyColumn(
					modifier = Modifier
						.fillMaxSize()
						.hidesMainBar(listState),
					state = listState,
					contentPadding = contentPadding,
				) {
					if (state.filters.isNotEmpty()) {
						item(key = "filters") {
							FilterChips(
								filters = state.filters,
								onClick = listener::onFilterClick,
								modifier = Modifier.padding(bottom = 20.dp),
								contentPadding = PaddingValues(horizontal = 16.dp),
							)
						}
					}
					if (state.updated.isNotEmpty()) {
						item(key = "updated") { UpdatedCovers(state.updated, listener) }
					}
					for ((groupIndex, group) in state.groups.withIndex()) {
						item(key = "header$groupIndex") {
							Text(
								text = group.header?.getText(LocalContext.current)?.toString().orEmpty(),
								modifier = Modifier
									.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp)
									.semantics { heading() },
								style = MaterialTheme.typography.titleSmall,
							)
						}
						itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
							val isLast = index == group.items.lastIndex
							FeedRow(
								item = item,
								corners = Corners.column(index, group.items.size, 26.dp),
								modifier = Modifier.padding(
									start = 16.dp,
									end = 16.dp,
									bottom = if (isLast) 20.dp else 3.dp,
								),
							) { listener.onItemClick(item) }
						}
					}
					state.message?.let { message ->
						item(key = "message") {
							Box(Modifier.fillParentMaxHeight(if (state.updated.isEmpty()) 0.8f else 0.6f)) {
								when (message) {
									is ErrorState -> FailedDeck(message, onRetry = listener::onRefresh)
									is EmptyState -> EmptyDeck(message, firstCoverAction = null, onAction = listener::onRefresh)
									else -> LoadingMark(Modifier.fillMaxSize())
								}
							}
						}
					}
				}
				FastScroller(listState, contentPadding) { _, key ->
					state.groups.find { group -> group.items.any { it.id == key } }?.header?.getText(context)?.toString()
				}
			}
		}
	}
}

@Composable
private fun UpdatedCovers(items: List<MangaListModel>, listener: FeedListener) {
	val total = items.sumOf { it.counter }
	Column(
		modifier = Modifier.padding(bottom = 24.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Text(
			text = if (total > 0) {
				pluralStringResource(R.plurals.new_chapters, total, total)
			} else {
				stringResource(R.string.updated)
			},
			modifier = Modifier
				.padding(horizontal = 20.dp)
				.semantics { heading() },
			style = MaterialTheme.typography.titleSmall.copy(fontSize = 20.sp, lineHeight = 24.sp),
		)
		LazyRow(
			contentPadding = PaddingValues(horizontal = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			items(items, key = { it.id }) { item ->
				UpdatedCover(
					item = item,
					onClick = { listener.onReadClick(item) },
					onLongClick = { listener.onDetailsClick(item) },
				)
			}
		}
	}
}

@Composable
private fun UpdatedCover(item: MangaListModel, onClick: () -> Unit, onLongClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	val label = stringResource(R.string.feed_read, item.title)
	Column(
		modifier = Modifier.width(214.dp),
		verticalArrangement = Arrangement.spacedBy(10.dp),
	) {
		PressableSurface(
			onClick = onClick,
			corners = Corners(36.dp),
			color = colors.surfaceContainerHigh,
			onLongClick = onLongClick,
			onLongClickLabel = stringResource(R.string.details),
			modifier = Modifier
				.size(214.dp, 306.dp)
				.semantics { contentDescription = label },
		) {
			Box {
				Cover(item, Modifier.fillMaxSize())
				Surface(
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.padding(10.dp)
						.fillMaxWidth()
						.height(48.dp),
					shape = CircleShape,
					color = colors.surfaceContainerLow.copy(alpha = 0.84f),
					contentColor = colors.onSurface,
				) {
					Row(
						horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
						verticalAlignment = Alignment.CenterVertically,
					) {
						Icon(painterResource(R.drawable.ic_play), contentDescription = null)
						Text(
							text = if (item.counter > 0) {
								stringResource(R.string.deck_new_count, item.counter)
							} else {
								stringResource(R.string.read)
							},
							style = MaterialTheme.typography.labelLarge,
						)
					}
				}
			}
		}
		Text(
			text = item.title,
			modifier = Modifier.padding(start = 6.dp),
			style = MaterialTheme.typography.titleSmall,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

@Composable
private fun FeedRow(item: FeedItem, corners: Corners, modifier: Modifier, onClick: () -> Unit) {
	PressableSurface(
		onClick = onClick,
		corners = corners,
		color = MaterialTheme.colorScheme.surfaceContainerLow,
		contentColor = MaterialTheme.colorScheme.onSurface,
		modifier = modifier.fillMaxWidth(),
	) {
		Row(
			modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
			horizontalArrangement = Arrangement.spacedBy(14.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				manga = item.manga,
				coverUrl = item.imageUrl,
				modifier = Modifier
					.size(50.dp, 70.dp)
					.clip(RoundedCornerShape(18.dp)),
			)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(
					text = item.title,
					style = MaterialTheme.typography.titleSmall,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					text = pluralStringResource(R.plurals.new_chapters, item.count, item.count),
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
				)
			}
			if (item.isNew) {
				Surface(Modifier.size(10.dp), shape = CircleShape, color = MaterialTheme.colorScheme.onSurface) {}
			}
		}
	}
}
