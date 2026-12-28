package io.github.sanketdebnath.engawa.favourites.ui.categories

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.favourites.ui.categories.adapter.CategoryListModel
import io.github.sanketdebnath.engawa.library.ui.EmptyDeck
import io.github.sanketdebnath.engawa.library.ui.HeaderButton
import io.github.sanketdebnath.engawa.library.ui.LoadingMark
import io.github.sanketdebnath.engawa.library.ui.hasRoomForPane
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.settings.sources.catalog.ConfirmDialog
import io.github.sanketdebnath.engawa.settings.sources.catalog.SourceScreen
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.create_category

@Composable
internal fun CategoriesScreen(content: List<ListModel>, listener: CategoriesListener) {
	var selection by rememberSaveable { mutableStateOf(emptyList<Long>()) }
	val selected = remember(content, selection) {
		content.filterIsInstance<CategoryListModel>().filter { it.category.id in selection }
	}
	val isSelecting = selected.isNotEmpty()
	var isDeleteAsked by rememberSaveable { mutableStateOf(false) }
	BackHandler(enabled = isSelecting) { selection = emptyList() }

	SourceScreen(
		title = if (isSelecting) {
			stringResource(R.string.deck_selected_count, selected.size)
		} else {
			stringResource(R.string.categories)
		},
		onBack = { if (isSelecting) selection = emptyList() else listener.onBack() },
		actions = {
			if (isSelecting) {
				val ids = selected.mapTo(HashSet()) { it.category.id }
				val visibility = selected.map { it.category.isVisibleInLibrary }
				if (canShowCategories(visibility)) {
					HeaderButton(R.drawable.ic_eye, stringResource(R.string.show)) {
						listener.onSetVisible(ids, true)
						selection = emptyList()
					}
				}
				if (canHideCategories(visibility)) {
					HeaderButton(R.drawable.ic_eye_off, stringResource(R.string.hide)) {
						listener.onSetVisible(ids, false)
						selection = emptyList()
					}
				}
				HeaderButton(R.drawable.ic_delete, stringResource(R.string.remove)) { isDeleteAsked = true }
			}
		},
	) {
		val empty = content.firstOrNull() as? EmptyState
		when {
			content.firstOrNull() is LoadingState -> LoadingMark(Modifier.fillMaxSize())

			empty != null -> EmptyDeck(
				state = EmptyState(
					textPrimary = empty.textPrimary,
					textSecondary = empty.textSecondary,
					action = Res.string.create_category,
				),
				firstCoverAction = null,
				onAction = listener::onCreateCategory,
			)

			else -> {
				val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
				val isTablet = LocalConfiguration.current.let { hasRoomForPane(it.screenWidthDp, it.screenHeightDp) }
				CategoriesGrid(
					content = content,
					listener = listener,
					minTileWidth = if (isTablet) 260.dp else 150.dp,
					contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset + 16.dp),
					modifier = Modifier
						.fillMaxSize()
						.padding(horizontal = 16.dp),
					selection = selection,
					isSelecting = isSelecting,
					onToggle = { selection = if (it in selection) selection - it else selection + it },
				)
			}
		}
	}
	if (isDeleteAsked && isSelecting) {
		ConfirmDialog(
			title = stringResource(R.string.remove_category),
			text = stringResource(R.string.categories_delete_confirm),
			action = stringResource(R.string.remove),
			onConfirm = {
				isDeleteAsked = false
				listener.onDelete(selected.mapTo(HashSet()) { it.category.id })
				selection = emptyList()
			},
			onDismiss = { isDeleteAsked = false },
		)
	}
}
