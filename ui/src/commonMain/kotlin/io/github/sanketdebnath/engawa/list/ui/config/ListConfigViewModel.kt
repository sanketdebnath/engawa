package io.github.sanketdebnath.engawa.list.ui.config

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus
import io.github.sanketdebnath.engawa.core.prefs.AppSettings
import io.github.sanketdebnath.engawa.core.prefs.ListMode
import io.github.sanketdebnath.engawa.core.ui.BaseViewModel
import io.github.sanketdebnath.engawa.favourites.domain.FavouritesRepository
import io.github.sanketdebnath.engawa.favourites.ui.list.NO_ID
import io.github.sanketdebnath.engawa.list.domain.ListSortOrder
import io.github.sanketdebnath.engawa.ui.resources.browse_look_deck
import io.github.sanketdebnath.engawa.ui.resources.browse_look_list
import io.github.sanketdebnath.engawa.ui.resources.details
import io.github.sanketdebnath.engawa.ui.resources.grid
import org.jetbrains.compose.resources.StringResource
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import io.github.sanketdebnath.engawa.ui.resources.Res as R

/** How a list shows its manga. The Deck is shared by all lists, the other looks are kept for each section. */
enum class ListLook(val title: StringResource, val mode: ListMode?) {

	DECK(R.string.browse_look_deck, null),
	GRID(R.string.grid, ListMode.GRID),
	LIST(R.string.browse_look_list, ListMode.LIST),
	DETAILS(R.string.details, ListMode.DETAILED_LIST),
}

/**
 * @param sortOrder null when the list has no order of its own, or while it is loading
 * @param isGrouped null when the list cannot be grouped
 * @param isQuickFilter null for lists without quick filters
 */
data class ListConfigState(
	val look: ListLook,
	val gridSize: Int,
	val sortOrder: ListSortOrder?,
	val isGrouped: Boolean?,
	val isGroupingAvailable: Boolean,
	val isQuickFilter: Boolean?,
)

open class ListConfigViewModel(
	private val section: ListConfigSection,
	private val settings: AppSettings,
	private val favouritesRepository: FavouritesRepository,
) : BaseViewModel() {

	private val categoryOrder = MutableStateFlow<ListSortOrder?>(null)

	/** Empty when there is nothing to choose. */
	val sortOrders: List<ListSortOrder> = when (section) {
		is ListConfigSection.Favorites -> ListSortOrder.FAVORITES
		ListConfigSection.History -> ListSortOrder.HISTORY
		// Suggestions are always sorted by relevance
		ListConfigSection.Suggestions,
		ListConfigSection.General,
		ListConfigSection.Updated -> emptySet()
	}.sortedBy { it.ordinal }

	val state: StateFlow<ListConfigState> = combine(
		settings.observeChanges().onStart { emit(null) },
		categoryOrder,
	) { _, order ->
		readState(order)
	}.stateIn(viewModelScope + Dispatchers.Default, SharingStarted.Eagerly, readState(null))

	init {
		if (section is ListConfigSection.Favorites && section.categoryId != NO_ID) {
			launchJob(Dispatchers.Default) {
				categoryOrder.value = runCatchingCancellable {
					favouritesRepository.getCategory(section.categoryId).order
				}.getOrElse {
					settings.allFavoritesSortOrder
				}
			}
		}
	}

	fun setLook(look: ListLook) {
		settings.isLibraryGrid = look != ListLook.DECK
		val mode = look.mode ?: return
		when (section) {
			is ListConfigSection.Favorites -> settings.favoritesListMode = mode
			ListConfigSection.History -> settings.historyListMode = mode
			ListConfigSection.Suggestions -> settings.suggestionsListMode = mode
			ListConfigSection.Updated,
			ListConfigSection.General -> settings.listMode = mode
		}
	}

	fun setGridSize(size: Int) {
		if (size != settings.gridSize) {
			settings.gridSize = size
		}
	}

	fun setGrouped(isGrouped: Boolean) {
		when (section) {
			ListConfigSection.History -> settings.isHistoryGroupingEnabled = isGrouped
			ListConfigSection.Updated -> settings.isUpdatedGroupingEnabled = isGrouped
			is ListConfigSection.Favorites,
			ListConfigSection.Suggestions,
			ListConfigSection.General -> Unit
		}
	}

	fun setQuickFilter(isEnabled: Boolean) {
		settings.isQuickFilterEnabled = isEnabled
	}

	fun setSortOrder(order: ListSortOrder) {
		when (section) {
			is ListConfigSection.Favorites -> if (section.categoryId == NO_ID) {
				settings.allFavoritesSortOrder = order
			} else {
				categoryOrder.value = order
				launchJob(Dispatchers.Default) {
					favouritesRepository.setCategoryOrder(section.categoryId, order)
				}
			}

			ListConfigSection.History -> settings.historySortOrder = order
			ListConfigSection.Suggestions,
			ListConfigSection.General,
			ListConfigSection.Updated -> Unit
		}
	}

	private fun readState(categoryOrder: ListSortOrder?): ListConfigState {
		val mode = when (section) {
			is ListConfigSection.Favorites -> settings.favoritesListMode
			ListConfigSection.History -> settings.historyListMode
			ListConfigSection.Suggestions -> settings.suggestionsListMode
			ListConfigSection.General,
			ListConfigSection.Updated -> settings.listMode
		}
		return ListConfigState(
			look = if (settings.isLibraryGrid) ListLook.entries.first { it.mode == mode } else ListLook.DECK,
			gridSize = settings.gridSize,
			sortOrder = when (section) {
				is ListConfigSection.Favorites -> if (section.categoryId == NO_ID) {
					settings.allFavoritesSortOrder
				} else {
					categoryOrder
				}

				ListConfigSection.History -> settings.historySortOrder
				ListConfigSection.Suggestions,
				ListConfigSection.General,
				ListConfigSection.Updated -> null
			},
			isGrouped = when (section) {
				ListConfigSection.History -> settings.isHistoryGroupingEnabled
				ListConfigSection.Updated -> settings.isUpdatedGroupingEnabled
				is ListConfigSection.Favorites,
				ListConfigSection.Suggestions,
				ListConfigSection.General -> null
			},
			isGroupingAvailable = section != ListConfigSection.History || settings.historySortOrder.isGroupingSupported(),
			isQuickFilter = settings.isQuickFilterEnabled.takeIf { section != ListConfigSection.General },
		)
	}
}
