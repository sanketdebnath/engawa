package io.github.sanketdebnath.engawa.favourites.ui.categories

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.favourites.ui.categories.adapter.AllCategoriesListModel
import io.github.sanketdebnath.engawa.favourites.ui.categories.adapter.CategoryListModel
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.settings.sources.manage.GridReorderState
import io.github.sanketdebnath.engawa.settings.sources.manage.rememberGridReorderState
import io.github.sanketdebnath.engawa.ui.resources.all_favourites
import io.github.sanketdebnath.engawa.ui.resources.check_for_new_chapters
import io.github.sanketdebnath.engawa.ui.resources.edit
import io.github.sanketdebnath.engawa.ui.resources.hide
import io.github.sanketdebnath.engawa.ui.resources.ic_edit
import io.github.sanketdebnath.engawa.ui.resources.ic_eye
import io.github.sanketdebnath.engawa.ui.resources.ic_eye_off
import io.github.sanketdebnath.engawa.ui.resources.ic_notification
import io.github.sanketdebnath.engawa.ui.resources.ic_reorder_handle
import io.github.sanketdebnath.engawa.ui.resources.reorder
import io.github.sanketdebnath.engawa.ui.resources.show
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.ui.resources.Res as R

interface CategoriesListener {

	fun onBack()

	/** @param category null for all favourites */
	fun onOpen(category: FavouriteCategory?)

	fun onEdit(category: FavouriteCategory)

	fun onCreateCategory()

	fun onShowAll(isVisible: Boolean)

	fun onReorder(items: List<ListModel>)

	fun onSetVisible(ids: Set<Long>, isVisible: Boolean)

	fun onDelete(ids: Set<Long>)
}

private val ListModel.categoryId: Long?
	get() = (this as? CategoryListModel)?.category?.id

/**
 * The categories as tiles with their covers, which can be dragged into another order.
 *
 * @param modifier holds the side padding, because the reorder state needs a grid without any in its content padding
 * @param onToggle selects a category, or is null where several cannot be changed at once
 */
@Composable
fun CategoriesGrid(
	content: List<ListModel>,
	listener: CategoriesListener,
	minTileWidth: Dp,
	contentPadding: PaddingValues,
	modifier: Modifier = Modifier,
	selection: List<Long> = emptyList(),
	isSelecting: Boolean = false,
	onToggle: ((Long) -> Unit)? = null,
) {
	// Follows the finger until the new order is stored and comes back as content
	var ordered by remember(content) { mutableStateOf(content) }
	val gridState = rememberLazyGridState()
	val reorder = rememberGridReorderState(gridState) { fromKey, toKey ->
		val moved = moveCategory(ordered, fromKey, toKey) { it.categoryId }
		if (moved != null) {
			ordered = moved
		}
		moved != null
	}
	LazyVerticalGrid(
		columns = GridCells.Adaptive(minTileWidth),
		state = gridState,
		modifier = modifier,
		contentPadding = contentPadding,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
		verticalArrangement = Arrangement.spacedBy(10.dp),
	) {
		items(ordered, key = { it.categoryId ?: it.javaClass.name }) { item ->
			when (item) {
				is AllCategoriesListModel -> AllCategoriesTile(item, isSelecting, listener)

				is CategoryListModel -> DraggableCategoryTile(
					item = item,
					isSelected = item.category.id in selection,
					isSelecting = isSelecting,
					reorder = reorder,
					gridState = gridState,
					onClick = {
						if (isSelecting) onToggle?.invoke(item.category.id) else listener.onOpen(item.category)
					},
					onLongClick = onToggle?.let { toggle -> { toggle(item.category.id) } },
					onEdit = { listener.onEdit(item.category) },
					onDrop = { listener.onReorder(ordered) },
				)

				else -> Unit
			}
		}
		if (!isSelecting) {
			item(key = "create") { NewCategoryTile(listener::onCreateCategory) }
		}
	}
}

@Composable
private fun AllCategoriesTile(item: AllCategoriesListModel, isSelecting: Boolean, listener: CategoriesListener) {
	CategoryTile(
		title = stringResource(R.string.all_favourites),
		mangaCount = item.mangaCount,
		covers = item.covers,
		isSelected = false,
		onClick = { if (!isSelecting) listener.onOpen(null) },
		corner = if (isSelecting) {
			null
		} else {
			{
				HeaderButton(
					icon = if (item.isVisible) R.drawable.ic_eye else R.drawable.ic_eye_off,
					label = stringResource(if (item.isVisible) R.string.hide else R.string.show),
				) { listener.onShowAll(!item.isVisible) }
			}
		},
	)
}

@Composable
private fun LazyGridItemScope.DraggableCategoryTile(
	item: CategoryListModel,
	isSelected: Boolean,
	isSelecting: Boolean,
	reorder: GridReorderState,
	gridState: LazyGridState,
	onClick: () -> Unit,
	onLongClick: (() -> Unit)?,
	onEdit: () -> Unit,
	onDrop: () -> Unit,
) {
	val id = item.category.id
	val isDragged = reorder.draggedKey == id
	val marks = buildList {
		if (item.category.isTrackingEnabled) {
			add(TileMark(R.drawable.ic_notification, stringResource(R.string.check_for_new_chapters)))
		}
		if (!item.category.isVisibleInLibrary) {
			add(TileMark(R.drawable.ic_eye_off, stringResource(R.string.hide)))
		}
	}
	CategoryTile(
		title = item.category.title,
		mangaCount = item.mangaCount,
		covers = item.covers,
		isSelected = isSelected,
		onClick = onClick,
		onLongClick = onLongClick,
		marks = marks,
		modifier = if (isDragged) {
			Modifier
				.zIndex(1f)
				.graphicsLayer {
					val offset = reorder.draggedOffset()
					translationX = offset.x
					translationY = offset.y
				}
		} else {
			Modifier.animateItem()
		},
		corner = if (isSelecting) {
			null
		} else {
			{ HeaderButton(R.drawable.ic_edit, stringResource(R.string.edit), onClick = onEdit) }
		},
		handle = if (isSelecting) {
			null
		} else {
			{ DragHandle(id, reorder, gridState, onDrop) }
		},
	)
}

/** Drags at once, so that holding the rest of the tile is left for selecting. */
@Composable
private fun DragHandle(id: Long, reorder: GridReorderState, gridState: LazyGridState, onDrop: () -> Unit) {
	val latestOnDrop by rememberUpdatedState(onDrop)
	Box(
		modifier = Modifier
			.size(48.dp)
			.pointerInput(id, reorder) {
				val finish = {
					if (reorder.draggedKey != null) {
						reorder.onEnd()
						latestOnDrop()
					}
				}
				detectDragGestures(
					onDragStart = {
						val layout = gridState.layoutInfo
						val tile = layout.visibleItemsInfo.find { it.key == id }
						if (tile != null) {
							val center = Offset(
								x = tile.offset.x + tile.size.width / 2f,
								y = tile.offset.y + tile.size.height / 2f - layout.viewportStartOffset,
							)
							reorder.onStart(center) { it == id }
						}
					},
					onDragEnd = finish,
					onDragCancel = finish,
					onDrag = { change, delta ->
						change.consume()
						reorder.onDrag(delta)
					},
				)
			},
		contentAlignment = Alignment.Center,
	) {
		Icon(painterResource(R.drawable.ic_reorder_handle), contentDescription = stringResource(R.string.reorder))
	}
}
