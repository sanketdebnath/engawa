package io.github.sanketdebnath.engawa.favourites.ui.categories.edit

import androidx.lifecycle.viewModelScope
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.MutableEventFlow
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus

private const val FAN_SIZE = 3

/** @param categoryId null for a new one */
open class FavouritesCategoryEditViewModel(
	private val categoryId: Long?,
	private val repository: FavouritesRepository,
	private val settings: AppSettings,
) : BaseViewModel() {

	val onSaved = MutableEventFlow<Unit>()
	val category = MutableStateFlow<FavouriteCategory?>(null)
	val covers = MutableStateFlow<List<Cover>>(emptyList())

	val isTrackerEnabled = flow {
		emit(settings.isTrackerEnabled && AppSettings.TRACK_FAVOURITES in settings.trackSources)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, false)

	init {
		launchLoadingJob(Dispatchers.Default) {
			if (categoryId != null) {
				val loaded = repository.getCategory(categoryId)
				category.value = loaded
				covers.value = repository.getCategoryCovers(loaded, FAN_SIZE)
			}
		}
	}

	/** A new category has nothing to delete. */
	fun delete() {
		if (categoryId == null) {
			return
		}
		launchLoadingJob(Dispatchers.Default) {
			repository.removeCategories(setOf(categoryId))
			onSaved.call(Unit)
		}
	}

	fun save(form: CategoryForm) {
		launchLoadingJob(Dispatchers.Default) {
			val title = form.name.trim()
			check(title.isNotEmpty())
			if (categoryId == null) {
				repository.createCategory(title, form.sortOrder, form.isTrackerEnabled, form.isVisibleOnShelf)
			} else {
				repository.updateCategory(
					categoryId, title, form.sortOrder, form.isTrackerEnabled, form.isVisibleOnShelf,
				)
			}
			onSaved.call(Unit)
		}
	}
}
