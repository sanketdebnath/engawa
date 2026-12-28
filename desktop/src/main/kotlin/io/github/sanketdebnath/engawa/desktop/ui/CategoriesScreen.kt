package io.github.sanketdebnath.engawa.desktop.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.desktop.Library
import io.github.sanketdebnath.engawa.desktop.Page
import io.github.sanketdebnath.engawa.desktop.Panel
import io.github.sanketdebnath.engawa.desktop.WindowState
import io.github.sanketdebnath.engawa.desktop.resources.back
import io.github.sanketdebnath.engawa.desktop.resources.categories
import io.github.sanketdebnath.engawa.favourites.ui.categories.CategoriesGrid
import io.github.sanketdebnath.engawa.favourites.ui.categories.CategoriesListener
import io.github.sanketdebnath.engawa.favourites.ui.categories.FavouritesCategoriesViewModel
import io.github.sanketdebnath.engawa.favourites.ui.categories.edit.CategoryEditContent
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import io.github.sanketdebnath.engawa.list.ui.model.LoadingState
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.create_category
import org.jetbrains.compose.resources.stringResource
import io.github.sanketdebnath.engawa.desktop.resources.Res as DesktopRes

/** All categories with their covers, where they are made, changed and put in order. */
@Composable
fun CategoriesScreen(page: Page.Categories, library: Library, state: WindowState) {
	val model = page.models.viewModel("categories") { library.categoriesViewModel() }
	val content by model.content.collectAsState()
	val listener = remember(model, state) { CategoriesActions(model, state) }
	Column(Modifier.fillMaxSize().padding(start = RailWidth + 28.dp, top = TitleBarHeight + 16.dp, end = 36.dp)) {
		PageHeader(stringResource(DesktopRes.string.categories), state)
		if (content.firstOrNull() !is LoadingState && content.firstOrNull() !is EmptyState) {
			CategoriesGrid(
				content = content,
				listener = listener,
				minTileWidth = 260.dp,
				contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
				modifier = Modifier.fillMaxSize(),
			)
		}
	}
	(content.firstOrNull() as? EmptyState)?.let { empty ->
		EmptyDeck(empty.copy(action = Res.string.create_category), listener::onCreateCategory)
	}
}

/** The way back and the name of a page that lies over a section. */
@Composable
fun PageHeader(title: String, state: WindowState, tools: @Composable () -> Unit = {}) {
	Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		RoundButton(
			Icons.ArrowBack, stringResource(DesktopRes.string.back), { state.goBack() }, Modifier.offset(x = (-12).dp),
		)
		Text(
			title,
			Modifier.weight(1f).semantics { heading() },
			style = MaterialTheme.typography.headlineLarge,
		)
		tools()
	}
}

private class CategoriesActions(
	private val model: FavouritesCategoriesViewModel,
	private val state: WindowState,
) : CategoriesListener {

	override fun onBack() {
		state.goBack()
	}

	override fun onOpen(category: FavouriteCategory?) = state.openCategory(category?.id ?: NO_ID)

	override fun onEdit(category: FavouriteCategory) {
		state.panel = Panel.Category(category.id)
	}

	override fun onCreateCategory() {
		state.panel = Panel.Category(id = null)
	}

	override fun onShowAll(isVisible: Boolean) = model.setAllCategoriesVisible(isVisible)

	override fun onReorder(items: List<ListModel>) = model.saveOrder(items)

	override fun onSetVisible(ids: Set<Long>, isVisible: Boolean) = model.setIsVisible(ids, isVisible)

	override fun onDelete(ids: Set<Long>) = model.deleteCategories(ids)
}

@Composable
fun BoxScope.CategoryPanel(panel: Panel.Category, library: Library, state: WindowState) {
	val model = screenViewModel(panel) { library.categoryEditViewModel(panel.id) }
	val category by model.category.collectAsState()
	val close = { state.panel = panel.from }
	SidePanel(category?.title ?: stringResource(Res.string.create_category), close) {
		Box(Modifier.weight(1f)) {
			CategoryEditContent(model, PanelPadding, onDone = close, Modifier.fillMaxSize())
		}
	}
}
