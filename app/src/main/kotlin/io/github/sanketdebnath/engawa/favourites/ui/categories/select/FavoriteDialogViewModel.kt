package io.github.sanketdebnath.engawa.favourites.ui.categories.select

import androidx.collection.MutableLongIntMap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.model.FavouriteCategory
import io.github.sanketdebnath.engawa.core.model.ids
import io.github.sanketdebnath.engawa.core.model.parcelable.ParcelableManga
import io.github.sanketdebnath.engawa.core.nav.AppRouter
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.observeAsFlow
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.core.util.ext.require
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.domain.model.Cover
import io.github.sanketdebnath.engawa.favourites.ui.categories.select.model.KeepInCategory
import io.github.sanketdebnath.engawa.favourites.ui.categories.select.model.membershipOf
import javax.inject.Inject

@HiltViewModel
class FavoriteDialogViewModel @Inject constructor(
	savedStateHandle: SavedStateHandle,
	private val favouritesRepository: FavouritesRepository,
	settings: AppSettings,
) : BaseViewModel() {

	val manga = savedStateHandle.require<List<ParcelableManga>>(AppRouter.KEY_MANGA_LIST).map {
		it.manga
	}

	private val refreshTrigger = MutableStateFlow(Any())

	/** Null until the categories are loaded. */
	val categories: StateFlow<List<KeepInCategory>?> = combine(
		favouritesRepository.observeCategoriesWithCovers(),
		refreshTrigger,
		settings.observeAsFlow(AppSettings.KEY_TRACKER_ENABLED) { isTrackerEnabled },
	) { categories, _, isTrackerEnabled ->
		mapCategories(categories, isTrackerEnabled)
	}.withErrorHandling()
		.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, null)

	fun setChecked(categoryId: Long, isChecked: Boolean) {
		launchJob(Dispatchers.Default) {
			if (isChecked) {
				favouritesRepository.addToCategory(categoryId, manga)
			} else {
				favouritesRepository.removeFromCategory(categoryId, manga.ids())
			}
			refreshTrigger.value = Any()
		}
	}

	private suspend fun mapCategories(
		categories: Map<FavouriteCategory, List<Cover>>,
		isTrackerEnabled: Boolean,
	): List<KeepInCategory> {
		val includedCounts = MutableLongIntMap(categories.size)
		for (m in manga) {
			for (id in favouritesRepository.getCategoriesIds(m.id)) {
				includedCounts[id] = includedCounts.getOrDefault(id, 0) + 1
			}
		}
		return categories.map { (category, covers) ->
			KeepInCategory(
				category = category,
				covers = covers,
				state = membershipOf(includedCounts.getOrDefault(category.id, 0), manga.size),
				isTracked = isTrackerEnabled && category.isTrackingEnabled,
			)
		}
	}
}
