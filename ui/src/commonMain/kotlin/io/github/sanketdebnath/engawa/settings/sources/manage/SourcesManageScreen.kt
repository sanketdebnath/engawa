package io.github.sanketdebnath.engawa.settings.sources.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.sanketdebnath.engawa.core.ui.compose.ActionRow
import io.github.sanketdebnath.engawa.core.ui.compose.Corners
import io.github.sanketdebnath.engawa.core.ui.compose.SectionTitle
import io.github.sanketdebnath.engawa.core.ui.compose.TonalButton
import io.github.sanketdebnath.engawa.explore.data.SourcesSortOrder
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.settings.sources.model.SourceConfigItem
import io.github.sanketdebnath.engawa.settings.sources.model.SourcesManageState
import io.github.sanketdebnath.engawa.settings.sources.model.moved
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.arrange_empty_hint
import io.github.sanketdebnath.engawa.ui.resources.arrange_hint
import io.github.sanketdebnath.engawa.ui.resources.arrange_last_used
import io.github.sanketdebnath.engawa.ui.resources.arrange_order
import io.github.sanketdebnath.engawa.ui.resources.arrange_own_order
import io.github.sanketdebnath.engawa.ui.resources.arrange_popular
import io.github.sanketdebnath.engawa.ui.resources.by_name
import io.github.sanketdebnath.engawa.ui.resources.close
import io.github.sanketdebnath.engawa.ui.resources.ic_add
import io.github.sanketdebnath.engawa.ui.resources.ic_check_circle
import io.github.sanketdebnath.engawa.ui.resources.ic_close
import io.github.sanketdebnath.engawa.ui.resources.no_manga_sources
import io.github.sanketdebnath.engawa.ui.resources.nothing_found
import io.github.sanketdebnath.engawa.ui.resources.source_add_many
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koitharu.kotatsu.parsers.model.MangaSource

private const val DRAGGED_TILT = -3f
private const val DRAGGED_SCALE = 1.04f

interface SourcesManageListener {

	fun onOpenCatalogue()

	fun onTipClose()

	fun onOrderClick(order: SourcesSortOrder)

	fun onReordered(items: List<SourceConfigItem>)

	fun onMove(source: MangaSource, offset: Int)

	fun onMoveToTop(source: MangaSource)

	fun onPinClick(item: SourceConfigItem)

	fun onSettingsClick(source: MangaSource)

	fun onShortcutClick(source: MangaSource)

	fun onRemoveClick(source: MangaSource)
}

/**
 * @param state null while loading
 * @param tileWidth the least that a card gets
 */
@Composable
fun SourcesManageScreen(
	state: SourcesManageState?,
	covers: Map<String, List<String>>,
	tileWidth: Dp,
	sidePadding: Dp,
	bottomPadding: Dp,
	canCreateShortcut: Boolean,
	canOpenSettings: Boolean,
	listener: SourcesManageListener,
) {
	Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
		if (state == null) {
			LoadingMark(Modifier.fillMaxSize())
		} else {
			SourcesGrid(state, covers, tileWidth, sidePadding, bottomPadding, canCreateShortcut, canOpenSettings, listener)
		}
	}
}

@Composable
private fun SourcesGrid(
	state: SourcesManageState,
	covers: Map<String, List<String>>,
	tileWidth: Dp,
	sidePadding: Dp,
	bottomPadding: Dp,
	canCreateShortcut: Boolean,
	canOpenSettings: Boolean,
	listener: SourcesManageListener,
) {
	val gridState = rememberLazyGridState()
	// The order under the finger. It stays after the drop until the database has caught up.
	var draft by remember { mutableStateOf<List<SourceConfigItem>?>(null) }
	val items = draft ?: state.items
	val reorderState = rememberGridReorderState(gridState) { from, to ->
		val latestItems = draft ?: state.items
		val moved = latestItems.moved(latestItems.indexOfKey(from), latestItems.indexOfKey(to))
		if (moved != null) {
			draft = moved
		}
		moved != null
	}
	LaunchedEffect(state.items) {
		if (reorderState.draggedKey == null) {
			draft = null
		}
	}
	LazyVerticalGrid(
		columns = GridCells.Adaptive(tileWidth),
		modifier = Modifier
			.fillMaxSize()
			.padding(horizontal = sidePadding)
			.reorderable(
				state = reorderState,
				canDrag = { key -> state.canReorder && items.indexOfKey(key) >= 0 },
				onDrop = { draft?.let(listener::onReordered) },
			),
		state = gridState,
		contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(10.dp),
		userScrollEnabled = reorderState.draggedKey == null,
	) {
		if (state.isTipShown) {
			wideItem("tip") { ReorderTip(listener::onTipClose) }
		}
		if (items.isEmpty()) {
			wideItem("empty") { NoSources(state, listener::onOpenCatalogue) }
		}
		itemsIndexed(items, key = { _, item -> item.source.name }, contentType = { _, _ -> "source" }) { index, item ->
			val isDragged = reorderState.draggedKey == item.source.name
			ArrangeCard(
				item = item,
				covers = covers[item.source.name].orEmpty(),
				canMoveEarlier = state.canReorder && items.moved(index, index - 1) != null,
				canMoveLater = state.canReorder && items.moved(index, index + 1) != null,
				canReorder = state.canReorder,
				canRemove = state.canRemove,
				canCreateShortcut = canCreateShortcut,
				canOpenSettings = canOpenSettings,
				listener = listener,
				modifier = if (isDragged) {
					Modifier
						.zIndex(1f)
						.graphicsLayer {
							val offset = reorderState.draggedOffset()
							translationX = offset.x
							translationY = offset.y
							rotationZ = DRAGGED_TILT
							scaleX = DRAGGED_SCALE
							scaleY = DRAGGED_SCALE
						}
						.shadow(18.dp, ArrangeCardShape)
				} else {
					Modifier.animateItem()
				},
			)
		}
		if (!state.isSearch) {
			wideItem("order") { OrderSection(state.order, listener::onOrderClick) }
		}
	}
}

private fun List<SourceConfigItem>.indexOfKey(key: Any): Int = indexOfFirst { it.source.name == key }

private fun LazyGridScope.wideItem(key: String, content: @Composable () -> Unit) {
	// The colon keeps these apart from source names
	item(key = ":$key", span = { GridItemSpan(maxLineSpan) }, contentType = key) { content() }
}

@Composable
private fun ReorderTip(onClose: () -> Unit) {
	Row(
		modifier = Modifier.padding(bottom = 12.dp),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			text = stringResource(Res.string.arrange_hint),
			modifier = Modifier.weight(1f),
			style = MaterialTheme.typography.bodyLarge,
			color = MaterialTheme.colorScheme.onSurfaceVariant,
		)
		HeaderButton(Res.drawable.ic_close, stringResource(Res.string.close), onClick = onClose)
	}
}

@Composable
private fun NoSources(state: SourcesManageState, onOpenCatalogue: () -> Unit) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.padding(vertical = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp),
	) {
		Text(
			text = stringResource(if (state.isSearch) Res.string.nothing_found else Res.string.no_manga_sources),
			style = MaterialTheme.typography.headlineSmall,
			textAlign = TextAlign.Center,
		)
		if (!state.isSearch && state.canRemove) {
			Text(
				text = stringResource(Res.string.arrange_empty_hint),
				style = MaterialTheme.typography.bodyLarge,
				color = MaterialTheme.colorScheme.onSurfaceVariant,
				textAlign = TextAlign.Center,
			)
			TonalButton(
				title = stringResource(Res.string.source_add_many),
				onClick = onOpenCatalogue,
				icon = painterResource(Res.drawable.ic_add),
			)
		}
	}
}

@Composable
private fun OrderSection(current: SourcesSortOrder, onClick: (SourcesSortOrder) -> Unit) {
	Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
		SectionTitle(stringResource(Res.string.arrange_order), Modifier.padding(bottom = 7.dp))
		OrderChoices.forEachIndexed { index, order ->
			val isSelected = order == current
			ActionRow(
				title = stringResource(order.plainTitle()),
				corners = Corners.column(index, OrderChoices.size, 26.dp),
				onClick = { onClick(order) },
				modifier = Modifier.semantics { selected = isSelected },
				color = MaterialTheme.colorScheme.surfaceContainerLow,
				trailing = {
					if (isSelected) {
						Icon(painterResource(Res.drawable.ic_check_circle), contentDescription = null)
					}
				},
			)
		}
	}
}

private val OrderChoices = listOf(
	SourcesSortOrder.MANUAL,
	SourcesSortOrder.LAST_USED,
	SourcesSortOrder.ALPHABETIC,
	SourcesSortOrder.POPULARITY,
)

private fun SourcesSortOrder.plainTitle(): StringResource = when (this) {
	SourcesSortOrder.MANUAL -> Res.string.arrange_own_order
	SourcesSortOrder.LAST_USED -> Res.string.arrange_last_used
	SourcesSortOrder.ALPHABETIC -> Res.string.by_name
	SourcesSortOrder.POPULARITY -> Res.string.arrange_popular
}
