package io.github.sanketdebnath.engawa.favourites.ui.categories

import android.os.Bundle
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.sanketdebnath.engawa.core.exceptions.resolve.SnackbarErrorObserver
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.list.ui.model.ListModel
import javax.inject.Inject

@AndroidEntryPoint
class FavouriteCategoriesActivity : ComposeActivity(), CategoriesListener {

	private val viewModel by viewModels<FavouritesCategoriesHiltViewModel>()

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

@HiltViewModel
class FavouritesCategoriesHiltViewModel @Inject constructor(
	repository: FavouritesRepository,
	settings: AppSettings,
) : FavouritesCategoriesViewModel(repository, settings)
