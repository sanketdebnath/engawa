package org.koitharu.kotatsu.favourites.ui.categories

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import org.koitharu.kotatsu.core.exceptions.resolve.SnackbarErrorObserver
import org.koitharu.kotatsu.core.model.FavouriteCategory
import org.koitharu.kotatsu.core.nav.router
import org.koitharu.kotatsu.core.ui.compose.ComposeActivity
import org.koitharu.kotatsu.core.util.ext.observeEvent
import org.koitharu.kotatsu.list.ui.model.ListModel

@AndroidEntryPoint
class FavouriteCategoriesActivity : ComposeActivity(), CategoriesListener {

	private val viewModel by viewModels<FavouritesCategoriesViewModel>()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setScreen {
			val content by viewModel.content.collectAsStateWithLifecycle()
			CategoriesScreen(content, this)
		}
		viewModel.onError.observeEvent(this, SnackbarErrorObserver(snackbarHost, null))
	}

	override fun onBack() = onBackPressedDispatcher.onBackPressed()

	override fun onOpen(category: FavouriteCategory?) {
		if (category == null) {
			router.openFavorites()
		} else {
			router.openFavorites(category)
		}
	}

	override fun onEdit(category: FavouriteCategory) = router.openFavoriteCategoryEdit(category.id)

	override fun onCreateCategory() = router.openFavoriteCategoryCreate()

	override fun onShowAll(isVisible: Boolean) = viewModel.setAllCategoriesVisible(isVisible)

	override fun onReorder(items: List<ListModel>) = viewModel.saveOrder(items)

	override fun onSetVisible(ids: Set<Long>, isVisible: Boolean) = viewModel.setIsVisible(ids, isVisible)

	override fun onDelete(ids: Set<Long>) = viewModel.deleteCategories(ids)
}
