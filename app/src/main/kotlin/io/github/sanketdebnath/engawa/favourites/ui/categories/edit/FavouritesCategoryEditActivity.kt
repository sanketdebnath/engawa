package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.sanketdebnath.engawa.core.ui.compose.ComposeActivity
import io.github.sanketdebnath.engawa.core.util.ext.getDisplayMessage
import io.github.sanketdebnath.engawa.core.util.ext.observe
import io.github.sanketdebnath.engawa.core.util.ext.observeEvent
import io.github.sanketdebnath.engawa.core.util.ext.sortedByOrdinal
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder

@AndroidEntryPoint
class FavouritesCategoryEditActivity : ComposeActivity() {

	private val viewModel by viewModels<FavouritesCategoryEditViewModel>()
	private val sortOrders = ListSortOrder.FAVORITES.sortedByOrdinal()
	private var error by mutableStateOf<Throwable?>(null)

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		// Without this the window pans, and the keyboard size does not reach the screen on older versions
		@Suppress("DEPRECATION")
		window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
		setScreen {
			val category by viewModel.category.collectAsStateWithLifecycle()
			val isTrackerAvailable by viewModel.isTrackerEnabled.collectAsStateWithLifecycle()
			val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
			val covers by viewModel.covers.collectAsStateWithLifecycle()
			CategoryEditScreen(
				category = category,
				covers = covers,
				onDelete = viewModel::delete,
				sortOrders = sortOrders,
				isTrackerAvailable = isTrackerAvailable,
				isLoading = isLoading,
				error = error?.getDisplayMessage(LocalResources.current),
				onBack = { finishAfterTransition() },
				onSave = ::save,
			)
		}
		viewModel.onSaved.observeEvent(this) { finishAfterTransition() }
		viewModel.onError.observeEvent(this) { error = it }
		viewModel.isLoading.observe(this) { if (it) error = null }
	}

	private fun save(form: CategoryForm) = viewModel.save(
		title = form.name.trim(),
		sortOrder = form.sortOrder,
		isTrackerEnabled = form.isTrackerEnabled,
		isVisibleOnShelf = form.isVisibleOnShelf,
	)

	companion object {

		const val NO_ID = -1L
	}
}
