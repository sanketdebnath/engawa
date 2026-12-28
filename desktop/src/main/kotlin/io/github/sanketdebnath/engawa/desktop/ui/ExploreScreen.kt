package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import io.github.sanketdebnath.engawa.core.model.unwrap
import io.github.sanketdebnath.engawa.core.ui.compose.OnEvent
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Section
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.Res
import io.github.sanketdebnath.engawa.desktop.resources.explore
import io.github.sanketdebnath.engawa.desktop.resources.show_more
import io.github.sanketdebnath.engawa.explore.ui.SourceDeckItem
import io.github.sanketdebnath.engawa.explore.ui.SourceFront
import io.github.sanketdebnath.engawa.explore.ui.SourceMark
import io.github.sanketdebnath.engawa.explore.ui.SourceTile
import io.github.sanketdebnath.engawa.explore.ui.caption
import io.github.sanketdebnath.engawa.explore.ui.color
import io.github.sanketdebnath.engawa.explore.ui.title
import io.github.sanketdebnath.engawa.library.ui.LibraryMenu
import io.github.sanketdebnath.engawa.library.ui.LibraryMenuItem
import io.github.sanketdebnath.engawa.ui.resources.bookmarks
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_bookmark
import io.github.sanketdebnath.engawa.ui.resources.ic_reorder_handle
import io.github.sanketdebnath.engawa.ui.resources.ic_suggestion
import io.github.sanketdebnath.engawa.ui.resources.search_all_sources
import io.github.sanketdebnath.engawa.ui.resources.source_add_many
import io.github.sanketdebnath.engawa.ui.resources.source_arrange
import io.github.sanketdebnath.engawa.ui.resources.source_browse
import io.github.sanketdebnath.engawa.ui.resources.source_open_catalogue
import io.github.sanketdebnath.engawa.ui.resources.suggestions
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as SharedRes

/** How much of the colour of a source shows on the ground. */
private const val GLOW_ALPHA = 0.32f

private val TileCorner = 32.dp

/** The added sources, and as the last one the way to more of them. */
@Composable
fun ExploreScreen(library: Library, models: ViewModelStore, state: WindowState) {
	val model = models.viewModel("explore") { library.discovery.exploreViewModel() }
	OnEvent(model.onOpenManga) { state.openPage(Page.Details(it)) }
	val loaded by model.items.collectAsState()
	val items = loaded ?: return
	val current = items.find { it.key == state.chosenSource } ?: items.first()
	val open = { item: SourceDeckItem ->
		when (item) {
			is SourceDeckItem.Source -> state.openPage(Page.Source(item.card.source.unwrap()))
			is SourceDeckItem.Add -> state.openPage(Page.Catalogue())
		}
	}
	BoxWithConstraints(Modifier.fillMaxSize()) {
		val hasPane = maxWidth >= RoomForPane
		val paneRoom = if (hasPane) PaneWidth + PaneMargin else 0.dp
		val glow = Brush.radialGradient(listOf(current.color().copy(alpha = GLOW_ALPHA), Color.Transparent))
		Box(Modifier.fillMaxSize().padding(end = paneRoom).background(glow))
		Box(Modifier.fillMaxSize().padding(start = RailWidth, end = paneRoom)) {
			if (state.isGrid) {
				SourceGrid(items, current) { item ->
					// Without a pane there is nothing to see about a tile that is only chosen
					if (!hasPane || item == current || item is SourceDeckItem.Add) open(item)
					state.chosenSource = item.key
				}
			} else {
				SourceDeck(items, current, state, isCompact = !hasPane) { open(current) }
			}
			DeckHeader(
				state = state,
				searchHint = null,
				tools = {
					// Only the way to the search, which has a page of its own
					SearchField(
						query = "",
						placeholder = stringResource(SharedRes.string.search_all_sources),
						requests = state.searchRequests,
						onQueryChange = {},
						onFocusChange = { if (it) state.openPage(Page.Search()) },
						modifier = Modifier.width(264.dp),
					)
					DeckTools(state, hasLayoutButton = true, hasDetailsButton = !hasPane && !state.isPaneOpen)
				},
			) {
				Text(
					stringResource(Res.string.explore),
					Modifier.semantics { heading() },
					style = MaterialTheme.typography.headlineLarge,
				)
				Box(Modifier.weight(1f)) { PlacesMenu(state) }
			}
			Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)) { Messages(model.onActionDone, model.onError) }
		}
		if (hasPane || state.isPaneOpen) {
			SourcePane(
				item = current,
				model = model,
				library = library,
				state = state,
				onClose = { state.isPaneOpen = false }.takeUnless { hasPane },
				modifier = Modifier
					.align(Alignment.TopEnd)
					.padding(top = TitleBarHeight + 8.dp, end = PaneMargin, bottom = PaneMargin)
					.width(PaneWidth)
					.fillMaxHeight(),
			)
		}
	}
}

@Composable
private fun SourceDeck(
	items: List<SourceDeckItem>,
	current: SourceDeckItem,
	state: WindowState,
	isCompact: Boolean,
	onOpen: () -> Unit,
) {
	val titles = items.associateWith { it.title() }
	CardDeck(
		items = items,
		current = current,
		keyOf = { it.key },
		titleOf = { titles[it].orEmpty() },
		steps = state.steps,
		isCompact = isCompact,
		onChoose = { state.chosenSource = it.key },
		onOpen = onOpen,
		card = { item, modifier ->
			BoxWithConstraints(modifier) { SourceFront(item, maxWidth * 0.43f, Modifier.fillMaxSize()) }
		},
		thumbnail = { item, isCurrent -> Thumbnail(item, isCurrent) },
	) {
		if (!isCompact) {
			Text(current.title(), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
		}
		Text(
			current.caption(),
			color = MaterialTheme.colorScheme.onSurfaceVariant,
			style = MaterialTheme.typography.bodyLarge,
			maxLines = 1,
		)
		PrimaryButton(
			when (current) {
				is SourceDeckItem.Source -> stringResource(SharedRes.string.source_browse, current.title())
				is SourceDeckItem.Add -> stringResource(SharedRes.string.source_open_catalogue)
			},
			onOpen,
			Modifier.fillMaxWidth(),
		)
	}
}

@Composable
private fun SourceGrid(items: List<SourceDeckItem>, current: SourceDeckItem, onClick: (SourceDeckItem) -> Unit) =
	LazyVerticalGrid(
		columns = GridCells.Adaptive(220.dp),
		modifier = Modifier.fillMaxSize().padding(top = TitleBarHeight + 72.dp),
		// The ring around the chosen source needs room
		contentPadding = PaddingValues(start = 28.dp, top = 12.dp, end = 28.dp, bottom = 28.dp),
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		items(items, key = { it.key }) { item ->
			val isCurrent = item == current
			val ring = if (isCurrent) Modifier.chosenRing(MaterialTheme.colorScheme.onSurface, TileCorner) else Modifier
			SourceTile(
				item = item,
				isSelected = false,
				onClick = { onClick(item) },
				onLongClick = null,
				modifier = ring.semantics { selected = isCurrent },
				height = 244.dp,
				coverWidth = 96.dp,
			)
		}
	}

@Composable
private fun Thumbnail(item: SourceDeckItem, isCurrent: Boolean) {
	val size = if (isCurrent) 38.dp else 36.dp
	val modifier = if (isCurrent) {
		Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(17.dp)).padding(5.dp)
	} else {
		Modifier.alpha(0.8f)
	}
	when (item) {
		is SourceDeckItem.Source -> SourceMark(item.card.source, size, modifier, background = item.color())
		is SourceDeckItem.Add -> Box(
			modifier.size(size).background(item.color(), RoundedCornerShape(size * 0.36f)),
			contentAlignment = Alignment.Center,
		) {
			Icon(Icons.Add, contentDescription = null, tint = Color.White)
		}
	}
}

/** What else can be explored besides the sources, and what can be done with all of them. */
@Composable
private fun PlacesMenu(state: WindowState) {
	var isOpen by remember { mutableStateOf(false) }
	RoundButton(Icons.ExpandMore, stringResource(Res.string.show_more), onClick = { isOpen = true })
	LibraryMenu(
		items = listOf(
			LibraryMenuItem(stringResource(SharedRes.string.suggestions), SharedRes.drawable.ic_suggestion) {
				state.open(Section.SUGGESTIONS)
			},
			LibraryMenuItem(stringResource(SharedRes.string.bookmarks), SharedRes.drawable.ic_bookmark) {
				state.open(Section.BOOKMARKS)
			},
			LibraryMenuItem(stringResource(SharedRes.string.source_add_many), SharedRes.drawable.ic_add) {
				state.openPage(Page.Catalogue())
			},
			LibraryMenuItem(stringResource(SharedRes.string.source_arrange), SharedRes.drawable.ic_reorder_handle) {
				state.openPage(Page.Arrange())
			},
		),
		isOpen = isOpen,
		onDismiss = { isOpen = false },
	)
}
