package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import coil3.compose.AsyncImage
import io.github.sanketdebnath.engawa.core.ui.compose.LocalCoverLoader
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.network.imageRequest
import io.github.sanketdebnath.engawa.desktop.resources.nothing_found
import io.github.sanketdebnath.engawa.desktop.resources.search_manga
import io.github.sanketdebnath.engawa.explore.ui.cardColor
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ErrorState
import io.github.sanketdebnath.engawa.list.ui.model.MangaListModel
import io.github.sanketdebnath.engawa.tracker.ui.feed.FeedState
import io.github.sanketdebnath.engawa.tracker.ui.feed.model.FeedItem
import io.github.sanketdebnath.engawa.tracker.ui.feed.toFeedState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.deck_load_failed
import io.github.sanketdebnath.engawa.ui.resources.deck_new_count
import io.github.sanketdebnath.engawa.ui.resources.feed_check_now
import io.github.sanketdebnath.engawa.ui.resources.ic_refresh
import io.github.sanketdebnath.engawa.ui.resources.ic_updated
import io.github.sanketdebnath.engawa.ui.resources.new_chapters
import io.github.sanketdebnath.engawa.ui.resources.updated
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koitharu.kotatsu.parsers.model.Manga
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

private val CardGap = 16.dp
private val MinimumCardWidth = 340.dp
private val CardCorner = 40.dp

/** Dark enough for white text on a white cover. */
private val CardTint = ColorFilter.tint(Color(0xFF707070), BlendMode.Modulate)

/** What came out lately: the newest as cards, and the log of all checks below. */
@Composable
fun FeedScreen(library: Library, models: ViewModelStore, state: WindowState) {
	val feed = models.viewModel("feed") { library.feedViewModel() }
	val content by feed.content.collectAsState()
	val isChecking by feed.isRunning.collectAsState()
	val shown = remember(content) { content.toFeedState() }
	val manga = remember(shown) {
		(shown.updated.map { it.manga } + shown.groups.flatMap { group -> group.items.map(FeedItem::manga) })
			.distinctBy(Manga::id)
	}
	val items by produceState(emptyList<MangaListModel>(), manga) { value = library.listModels(manga) }
	val query = state.query.trim()
	val choose = { id: Long ->
		state.chosen[Section.FEED] = id
		state.isPaneOpen = true
	}
	DeckScreen(
		items = if (query.isEmpty()) items else items.filter { it.title.contains(query, ignoreCase = true) },
		chosen = state.chosen[Section.FEED],
		cards = models.viewModel("cards") { library.cardViewModel() },
		library = library,
		state = state,
		onChoose = { choose(it.id) },
		onNearEnd = {},
		emptyContent = {
			val message = shown.message
			when {
				query.isNotEmpty() -> Notice(stringResource(DesktopRes.string.nothing_found, query), text = null)
				message is ErrorState -> Notice(stringResource(Res.string.deck_load_failed), failureText(message.exception))
				message is EmptyState && manga.isEmpty() -> EmptyDeck(message, onAction = feed::update)
			}
		},
		body = if (query.isNotEmpty()) {
			null
		} else {
			{ current ->
				FeedList(
					feed = shown,
					current = current,
					onNearEnd = feed::requestMoreItems,
					onCardClick = { choose(it.id) },
					onRowClick = {
						feed.onItemClick(it)
						choose(it.manga.id)
					},
				)
			}
		},
	) { tools ->
		DeckHeader(
			state = state,
			searchHint = stringResource(DesktopRes.string.search_manga).takeIf { manga.isNotEmpty() },
			tools = {
				RoundButton(
					vectorResource(Res.drawable.ic_refresh), stringResource(Res.string.feed_check_now), feed::update,
					isEnabled = !isChecking,
				)
				RoundButton(
					vectorResource(Res.drawable.ic_updated), stringResource(Res.string.updated),
					onClick = { state.open(Section.UPDATED) },
				)
				tools()
			},
		) {
			ScreenTitle(stringResource(Section.FEED.title))
		}
	}
}

@Composable
private fun FeedList(
	feed: FeedState,
	current: MangaListModel,
	onNearEnd: () -> Unit,
	onCardClick: (MangaListModel) -> Unit,
	onRowClick: (FeedItem) -> Unit,
) {
	val list = rememberLazyListState()
	val rowCount = feed.groups.sumOf { it.items.size }
	LaunchedEffect(list, rowCount) {
		snapshotFlow { list.layoutInfo.run { totalItemsCount - (visibleItemsInfo.lastOrNull()?.index ?: 0) } }
			.filter { it <= LOAD_AHEAD }
			.collect { onNearEnd() }
	}
	LazyColumn(
		modifier = Modifier.fillMaxSize().padding(top = 112.dp),
		state = list,
		contentPadding = PaddingValues(start = 28.dp, top = 10.dp, end = 28.dp, bottom = 28.dp),
	) {
		if (feed.updated.isNotEmpty()) {
			item(key = "updated") { NewestCards(feed.updated, current.id, onCardClick) }
		}
		feed.groups.forEachIndexed { groupIndex, group ->
			item(key = "header $groupIndex") { GroupTitle(group.header?.text().orEmpty()) }
			itemsIndexed(group.items, key = { _, item -> item.id }) { index, item ->
				FeedRow(
					item = item,
					isCurrent = item.manga.id == current.id,
					modifier = Modifier
						.padding(bottom = if (index == group.items.lastIndex) 22.dp else 3.dp)
						.clip(joinedShape(index, group.items.size)),
					onClick = { onRowClick(item) },
				)
			}
		}
	}
}

@Composable
private fun GroupTitle(text: String) = Text(
	text,
	Modifier.padding(start = 2.dp, bottom = 12.dp).semantics { heading() },
	style = MaterialTheme.typography.titleSmall,
)

/** As many as fit side by side. All of them are behind the button in the header. */
@Composable
private fun NewestCards(items: List<MangaListModel>, currentId: Long, onClick: (MangaListModel) -> Unit) {
	Column(Modifier.padding(bottom = 22.dp)) {
		val total = items.sumOf { it.counter }
		GroupTitle(
			if (total > 0) pluralStringResource(Res.plurals.new_chapters, total, total) else stringResource(Res.string.updated),
		)
		BoxWithConstraints {
			val count = ((maxWidth + CardGap) / (MinimumCardWidth + CardGap)).toInt().coerceAtLeast(1)
			Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
				for (index in 0 until count) {
					val item = items.getOrNull(index)
					Box(Modifier.weight(1f)) {
						if (item != null) {
							NewestCard(item, isCurrent = item.id == currentId) { onClick(item) }
						}
					}
				}
			}
		}
	}
}

/** Its ground is the cover itself, out of focus. */
@Composable
private fun NewestCard(item: MangaListModel, isCurrent: Boolean, onClick: () -> Unit) {
	val manga = item.toMangaWithOverride()
	MangaMenu(item.manga) {
		Box(
			Modifier
				.fillMaxWidth()
				.height(250.dp)
				.then(if (isCurrent) Modifier.chosenRing(MaterialTheme.colorScheme.onSurface, CardCorner) else Modifier)
				.clip(RoundedCornerShape(CardCorner))
				.background(item.manga.source.cardColor())
				.clickable(role = Role.Button, onClick = onClick)
				.semantics { selected = isCurrent },
		) {
			AsyncImage(
				model = remember(manga.coverUrl) { imageRequest(manga.coverUrl, manga.source) },
				contentDescription = null,
				imageLoader = LocalCoverLoader.current,
				modifier = Modifier.matchParentSize().scale(1.4f).blur(48.dp),
				colorFilter = CardTint,
				contentScale = ContentScale.Crop,
			)
			Row(
				Modifier.padding(18.dp),
				horizontalArrangement = Arrangement.spacedBy(18.dp),
				verticalAlignment = Alignment.CenterVertically,
			) {
				Cover(manga, Modifier.size(149.dp, 214.dp).clip(RoundedCornerShape(24.dp)), hasTitle = false)
				Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
					Text(
						item.title,
						color = Color.White,
						style = MaterialTheme.typography.titleLarge,
						maxLines = 4,
						overflow = TextOverflow.Ellipsis,
					)
					if (item.counter > 0) {
						Text(
							stringResource(Res.string.deck_new_count, item.counter),
							color = Color.White,
							style = MaterialTheme.typography.bodyLarge,
						)
					}
				}
			}
		}
	}
}

@Composable
private fun FeedRow(item: FeedItem, isCurrent: Boolean, modifier: Modifier, onClick: () -> Unit) {
	val colors = MaterialTheme.colorScheme
	MangaMenu(item.manga) {
		Row(
			modifier
				.fillMaxWidth()
				.height(84.dp)
				.background(if (isCurrent) colors.surfaceContainerHighest else colors.surfaceContainerLow)
				.clickable(role = Role.Button, onClick = onClick)
				.semantics { selected = isCurrent }
				.padding(start = 12.dp, top = 10.dp, end = 18.dp, bottom = 10.dp),
			horizontalArrangement = Arrangement.spacedBy(16.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Cover(
				item.toMangaWithOverride(),
				Modifier.size(44.dp, 64.dp).clip(RoundedCornerShape(14.dp)),
				hasTitle = false,
			)
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(
					item.title,
					style = MaterialTheme.typography.labelLarge,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				Text(
					pluralStringResource(Res.plurals.new_chapters, item.count, item.count),
					color = colors.onSurfaceVariant,
					style = MaterialTheme.typography.bodyMedium,
				)
			}
			if (item.isNew) {
				Box(Modifier.size(10.dp).background(colors.onSurface, CircleShape))
			}
			Icon(Icons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
		}
	}
}
