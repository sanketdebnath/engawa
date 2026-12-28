package io.github.sanketdebnath.engawa.library.ui

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import io.github.sanketdebnath.engawa.R
import io.github.sanketdebnath.engawa.core.model.getTitle
import io.github.sanketdebnath.engawa.core.model.isNsfw
import io.github.sanketdebnath.engawa.core.nav.router
import io.github.sanketdebnath.engawa.core.ui.model.titleRes
import io.github.sanketdebnath.engawa.core.ui.util.ReversibleAction
import io.github.sanketdebnath.engawa.core.ui.widgets.ChipsView
import io.github.sanketdebnath.engawa.core.util.ext.call
import io.github.sanketdebnath.engawa.filter.data.PersistableFilter
import io.github.sanketdebnath.engawa.filter.ui.FilterCoordinator
import io.github.sanketdebnath.engawa.filter.ui.FilterHeaderProducer
import io.github.sanketdebnath.engawa.filter.ui.sheet.UsualOrders
import io.github.sanketdebnath.engawa.list.ui.model.EmptyState
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Demographic
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaState
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.YEAR_UNKNOWN
import io.github.sanketdebnath.engawa.remotelist.ui.RemoteListViewModel
import io.github.sanketdebnath.engawa.remotelist.ui.globalSearch
import io.github.sanketdebnath.engawa.search.domain.MangaSearchRepository
import io.github.sanketdebnath.engawa.search.ui.MangaListActivity
import io.github.sanketdebnath.engawa.ui.resources.Res
import io.github.sanketdebnath.engawa.ui.resources.filter_search_warning
import io.github.sanketdebnath.engawa.ui.resources.ic_clear_all
import io.github.sanketdebnath.engawa.ui.resources.ic_search
import io.github.sanketdebnath.engawa.ui.resources.ic_sort_desc
import org.jetbrains.compose.resources.stringResource as sharedString
import java.util.Locale
import javax.inject.Inject

private const val STATE_SEARCH = "is_search_open"

/** A list that can be searched, ordered and filtered in place: what a source offers, or what is on this device. */
abstract class FilterableLibraryFragment : LibraryFragment(), FilterCoordinator.Owner {

	@Inject
	lateinit var searchRepository: MangaSearchRepository

	private var isSearchOpen by mutableStateOf(false)

	protected abstract override val viewModel: RemoteListViewModel

	override val filterCoordinator: FilterCoordinator
		get() = viewModel.filterCoordinator

	override val isExploreOffered = false

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		isSearchOpen = savedInstanceState?.getBoolean(STATE_SEARCH) ?: false
	}

	override fun onSaveInstanceState(outState: Bundle) {
		super.onSaveInstanceState(outState)
		outState.putBoolean(STATE_SEARCH, isSearchOpen)
	}

	@Composable
	override fun place(): PlaceHeader? {
		if (libraryHost != null) {
			return null
		}
		val snapshot by filterSnapshot()
		return PlaceHeader(
			onBack = ::goBack,
			subtitle = sharedString(snapshot.sortOrder.titleRes),
			onSearch = if (filterCoordinator.capabilities.isSearchSupported) {
				{ isSearchOpen = true }
			} else {
				null
			},
			onFilter = if (isFilterBeside()) null else ::showFilter,
			isFiltered = snapshot.listFilter.hasNonSearchOptions(),
		)
	}

	@Composable
	override fun header(): (@Composable () -> Unit)? {
		if (libraryHost != null || !isSearchOpen) {
			return null
		}
		return {
			SearchHeader(
				initialQuery = filterCoordinator.snapshot().listFilter.query.orEmpty(),
				hint = stringResource(R.string.browse_search_in, viewModel.source.getTitle(LocalContext.current)),
				isIncognito = settings.isIncognitoModeEnabled(viewModel.source.isNsfw()),
				onSearch = ::onSearch,
				onClose = { isSearchOpen = false },
			)
		}
	}

	@Composable
	override fun filterChips(): List<ChipsView.ChipModel>? {
		if (libraryHost != null) {
			return null
		}
		val chips by remember {
			FilterHeaderProducer(searchRepository).observeHeader(filterCoordinator)
				.map { it.chips.toList() }
				.flowOn(Dispatchers.Default)
		}.collectAsStateWithLifecycle(emptyList())
		return chips
	}

	@Composable
	override fun listKey(): Any? = filterSnapshot().value.toString()

	/** The orders to choose from, and what can be done with the filter that is in effect. */
	@Composable
	protected fun filterMenu(): List<LibraryMenuItem> {
		val orders by filterCoordinator.sortOrder.collectAsStateWithLifecycle()
		val filter = filterSnapshot().value.listFilter
		val offered = orders.availableItems.filter { it in UsualOrders || it in orders.selectedItems }
		return offered.map { order ->
			LibraryMenuItem(sharedString(order.titleRes), isSelected = order in orders.selectedItems) {
				filterCoordinator.setSortOrder(order)
			}
		} + listOfNotNull(
			// The filter has them all
			LibraryMenuItem(stringResource(R.string.list_more_orders), Res.drawable.ic_sort_desc, onClick = ::showFilter)
				.takeIf { offered.size < orders.availableItems.size && !isFilterBeside() },
			LibraryMenuItem(stringResource(R.string.browse_search_everywhere), Res.drawable.ic_search, onClick = ::onFooterClick)
				.takeIf { filter.globalSearch() != null },
			LibraryMenuItem(stringResource(R.string.reset_filter), Res.drawable.ic_clear_all) { filterCoordinator.reset() }
				.takeIf { filter.isNotEmpty() },
		)
	}

	@Composable
	private fun filterSnapshot(): State<FilterCoordinator.Snapshot> =
		remember { filterCoordinator.observe() }.collectAsStateWithLifecycle(filterCoordinator.snapshot())

	private fun isFilterBeside() = (activity as? MangaListActivity)?.isFilterBeside == true

	private fun showFilter() {
		// On wide screens the filter has its own place beside the list
		if ((activity as? MangaListActivity)?.hidePreview() != true) {
			router.showFilterSheet()
		}
	}

	private fun onSearch(query: String) {
		isSearchOpen = false
		val filter = filterCoordinator
		val previous = filter.snapshot().listFilter
		if (
			query.isNotBlank() &&
			!filter.capabilities.isSearchWithFiltersSupported &&
			previous.hasNonSearchOptions()
		) {
			filter.set(MangaListFilter(query = query.trim()))
			viewModel.onActionDone.call(ReversibleAction(Res.string.filter_search_warning) { filter.set(previous) })
		} else {
			filter.setQuery(query)
		}
	}

	override fun onChipClick(chip: ChipsView.ChipModel) {
		val filter = filterCoordinator
		when (val data = chip.data) {
			is MangaTag -> filter.toggleTag(data, !chip.isChecked)
			is PersistableFilter -> if (chip.isChecked) filter.reset() else filter.setAdjusted(data.filter)
			is String -> if (data == filter.snapshot().listFilter.author) {
				filter.setAuthor(null)
			} else {
				filter.setQuery(null)
			}

			is ContentRating -> filter.toggleContentRating(data, false)
			is Demographic -> filter.toggleDemographic(data, false)
			is ContentType -> filter.toggleContentType(data, false)
			is MangaState -> filter.toggleState(data, false)
			is Locale -> filter.setLocale(null)
			is Int -> filter.setYear(YEAR_UNKNOWN)
			is IntRange -> filter.setYearRange(YEAR_UNKNOWN, YEAR_UNKNOWN)
			null -> router.showTagsCatalogSheet(excludeMode = false)
			else -> super.onChipClick(chip)
		}
	}

	override fun onFooterClick() {
		val (query, kind) = filterCoordinator.snapshot().listFilter.globalSearch() ?: return
		router.openSearch(query, kind)
	}

	override fun onEmptyActionClick(state: EmptyState) {
		if (filterCoordinator.isFilterApplied) {
			filterCoordinator.reset()
		} else {
			super.onEmptyActionClick(state)
		}
	}
}
